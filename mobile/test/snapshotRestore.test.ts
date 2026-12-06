import { describe, expect, it } from 'vitest'
import { bytesSource, writeSnapshot, type SnapshotEntry } from '@/domain/snapshot'
import { recoverRestore, runRestore, throttleProgress, verifySnapshot, RESTORE_NAMES as N, type RestoreFs } from '@/domain/snapshotRestore'

const enc = (s: string) => new TextEncoder().encode(s)
const SQLITE = 'SQLite format 3\0 rest of db'
const entry = (path: string, text: string): SnapshotEntry => { const b = enc(text); return { path, size: b.length, source: bytesSource(b) } }

async function pack(entries: SnapshotEntry[]) {
  const parts: Uint8Array[] = []
  await writeSnapshot({ write: async (b) => { parts.push(b.slice()) } }, entries)
  const all = new Uint8Array(parts.reduce((n, p) => n + p.length, 0))
  let at = 0
  for (const p of parts) { all.set(p, at); at += p.length }
  return all
}
const goodSnapshot = (files = 2) => pack([
  entry('manifest.json', JSON.stringify({ app: 'Tomo', format: 1, createdAt: '2026-12-01T10:00:00Z', files, bytes: 6 })),
  entry('db.sqlite', SQLITE),
  entry('books/a/one.pdf', 'NEW1'),
  entry('books/b/two.epub', 'NEW2'),
])

class Crash extends Error {}

/** In-memory phone: files by path, a database state, and a way to "kill the app" after N operations. */
function makePhone(opts: { free?: number; crashAfter?: number; failOn?: string } = {}) {
  const files = new Map<string, string>()
  const st = { db: 'old', safety: false, ops: 0, crashAfter: opts.crashAfter ?? Infinity, free: opts.free ?? 1e12, failOn: opts.failOn ?? '' }
  const tick = (what: string) => {
    if (st.ops >= st.crashAfter) throw new Crash('killed')
    st.ops++
    if (st.failOn === what) throw new Error(`${what} failed`)
  }
  const under = (p: string) => [...files.keys()].filter((k) => k === p || k.startsWith(`${p}/`))
  const fs: RestoreFs = {
    exists: (p) => under(p).length > 0,
    remove: (p) => { tick('remove'); for (const k of under(p)) files.delete(k) },
    rename: (a, b) => {
      tick('rename')
      const src = under(a)
      if (!src.length) throw new Error('no such folder')
      if (under(b).length) throw new Error('target exists')
      for (const k of src) { files.set(b + k.slice(a.length), files.get(k) as string); files.delete(k) }
    },
    readText: async (p) => files.get(p) ?? null,
    writeText: async (p, t) => { tick('writeText'); files.set(p, t) },
    freeBytes: () => st.free,
    openWrite: async (p) => {
      tick('openWrite')
      files.set(p, '')
      return { write: async (b) => { tick('write'); files.set(p, (files.get(p) ?? '') + new TextDecoder().decode(b)) }, close: () => undefined }
    },
  }
  const hooks = {
    backupDb: async () => { tick('backupDb'); st.safety = true },
    checkDb: async (p: string) => (files.get(p) ?? '').startsWith('SQLite format 3\0'),
    installDb: async () => { tick('installDb'); st.db = 'new'; files.delete(N.restoredDb) },
    restoreSafetyDb: async () => { if (st.safety) st.db = 'old' },
  }
  files.set('books/x/old.pdf', 'OLD1')
  return { files, st, fs, hooks }
}

const run = async (ph: ReturnType<typeof makePhone>, bytes: Uint8Array, extra: { isCancelled?: () => boolean } = {}) =>
  runRestore({ fs: ph.fs, source: bytesSource(bytes), totalBytes: bytes.length, ...ph.hooks, ...extra })

const bookFiles = (ph: ReturnType<typeof makePhone>) => [...ph.files.keys()].filter((k) => k.startsWith('books/')).sort()
const untouched = (ph: ReturnType<typeof makePhone>) => {
  expect(bookFiles(ph)).toEqual(['books/x/old.pdf'])
  expect(ph.st.db).toBe('old')
}

describe('restore', () => {
  it('installs the books and database and leaves no leftovers', async () => {
    const ph = makePhone()
    const r = await run(ph, await goodSnapshot())
    expect(r).toEqual({ files: 2, bytes: 8 })
    expect(bookFiles(ph)).toEqual(['books/a/one.pdf', 'books/b/two.epub'])
    expect(ph.files.get('books/a/one.pdf')).toBe('NEW1')
    expect(ph.st.db).toBe('new')
    expect([...ph.files.keys()].filter((k) => k !== 'books/a/one.pdf' && !k.startsWith('books/'))).toEqual([])
  })

  it('restores a snapshot that has no book files (an empty library) instead of failing on the missing folder', async () => {
    const ph = makePhone()
    const snap = await pack([
      entry('manifest.json', JSON.stringify({ app: 'Tomo', format: 1, createdAt: '2026-12-01T10:00:00Z', files: 0, bytes: 0 })),
      entry('db.sqlite', SQLITE),
    ])
    expect(await run(ph, snap)).toEqual({ files: 0, bytes: 0 })
    expect(bookFiles(ph)).toEqual([])
    expect(ph.st.db).toBe('new')
    expect([...ph.files.keys()]).toEqual([])
  })

  it('rejects a file that is not a snapshot and changes nothing', async () => {
    const ph = makePhone()
    await expect(run(ph, enc('SQLite format 3\0 this is a plain db'))).rejects.toThrow(/not a Tomo snapshot/)
    untouched(ph)
    expect(ph.files.size).toBe(1)
  })

  it('rejects a cut-off snapshot at any length and changes nothing', async () => {
    const full = await goodSnapshot()
    for (let n = 0; n < full.length; n += 7) {
      const ph = makePhone()
      await expect(run(ph, full.slice(0, n))).rejects.toThrow()
      untouched(ph)
      expect(ph.files.size).toBe(1)
    }
  })

  it('rejects a snapshot without a database, a damaged database, or missing book files', async () => {
    const noDb = await pack([entry('books/a/one.pdf', 'x')])
    const badDb = await pack([entry('db.sqlite', 'not sqlite at all'), entry('books/a/one.pdf', 'x')])
    const short = await pack([entry('manifest.json', JSON.stringify({ files: 3 })), entry('db.sqlite', SQLITE), entry('books/a/one.pdf', 'x')])
    for (const [bytes, re] of [[noDb, /no database/], [badDb, /damaged/], [short, /incomplete/]] as const) {
      const ph = makePhone()
      await expect(run(ph, bytes)).rejects.toThrow(re)
      untouched(ph)
      expect(ph.files.size).toBe(1)
    }
  })

  it('stops before unpacking when free space is too low', async () => {
    const ph = makePhone({ free: 1000 })
    await expect(run(ph, await goodSnapshot())).rejects.toThrow(/free space/)
    untouched(ph)
    expect(ph.files.size).toBe(1)
  })

  it('a disk-full error while writing cleans up and keeps the old data', async () => {
    const ph = makePhone({ failOn: 'write' })
    await expect(run(ph, await goodSnapshot())).rejects.toThrow(/Nothing was changed/)
    untouched(ph)
    expect(ph.files.size).toBe(1)
  })

  it('cancelling mid-way keeps the old data', async () => {
    const ph = makePhone()
    let reads = 0
    await expect(run(ph, await goodSnapshot(), { isCancelled: () => ++reads > 6 })).rejects.toThrow(/Cancelled/)
    untouched(ph)
    expect(ph.files.size).toBe(1)
  })

  it.each(['backupDb', 'rename', 'installDb'])('a failing %s rolls the books and database back', async (what) => {
    const ph = makePhone({ failOn: what })
    await expect(run(ph, await goodSnapshot())).rejects.toThrow(`${what} failed`)
    untouched(ph)
    expect(ph.files.size).toBe(1)
  })

  it('works when there were no books before, and rolls back to none', async () => {
    const ph = makePhone()
    ph.files.clear()
    await run(ph, await goodSnapshot())
    expect(bookFiles(ph)).toHaveLength(2)
    const ph2 = makePhone({ failOn: 'installDb' })
    ph2.files.clear()
    await expect(run(ph2, await goodSnapshot())).rejects.toThrow()
    expect(ph2.files.size).toBe(0)
  })

  it('whatever instant the app is killed at, the next start leaves either all old or all new data', async () => {
    const snap = await goodSnapshot()
    let crashedAt = 0
    for (let n = 0; n < 60; n++) {
      const ph = makePhone({ crashAfter: n })
      let finished = false
      try { await run(ph, snap); finished = true } catch (e) { if (!(e instanceof Crash) && n >= 60) throw e }
      ph.st.crashAfter = Infinity // the app restarts
      await recoverRestore({ fs: ph.fs, restoreSafetyDb: ph.hooks.restoreSafetyDb })
      const names = [...ph.files.keys()].sort()
      expect(names.filter((k) => !k.startsWith('books/'))).toEqual([]) // no journal, staging or temp db left
      const isOld = bookFiles(ph).join() === 'books/x/old.pdf'
      const isNew = bookFiles(ph).join() === 'books/a/one.pdf,books/b/two.epub'
      expect(isOld || isNew, `crash point ${n}`).toBe(true)
      expect(ph.st.db, `crash point ${n}`).toBe(isOld ? 'old' : 'new')
      if (!finished) crashedAt++
    }
    expect(crashedAt).toBeGreaterThan(10)
  })

  it('recovery with no leftovers does nothing', async () => {
    const ph = makePhone()
    expect(await recoverRestore({ fs: ph.fs, restoreSafetyDb: ph.hooks.restoreSafetyDb })).toBe('clean')
    untouched(ph)
  })

  it('recovery puts back old books when killed between the two renames, with no journal', async () => {
    const ph = makePhone()
    ph.fs.rename('books', N.old)
    ph.files.set(`${N.staging}/a/one.pdf`, 'NEW1')
    expect(await recoverRestore({ fs: ph.fs, restoreSafetyDb: ph.hooks.restoreSafetyDb })).toBe('cleaned-up')
    untouched(ph)
    expect(ph.files.size).toBe(1)
  })
})

describe('verifySnapshot', () => {
  it('reports counts and date for a good snapshot', async () => {
    const r = await verifySnapshot(bytesSource(await goodSnapshot()))
    expect(r).toMatchObject({ files: 2, bytes: 8, createdAt: '2026-12-01T10:00:00Z', dbBytes: SQLITE.length })
  })
  it('rejects wrong, cut-off, db-less and damaged-db files', async () => {
    await expect(verifySnapshot(bytesSource(enc('hello world, not a snapshot')))).rejects.toThrow(/not a Tomo snapshot/)
    const full = await goodSnapshot()
    await expect(verifySnapshot(bytesSource(full.slice(0, full.length - 9)))).rejects.toThrow(/cut off/)
    await expect(verifySnapshot(bytesSource(await pack([entry('books/a/b', 'x')])))).rejects.toThrow(/no database/)
    await expect(verifySnapshot(bytesSource(await pack([entry('db.sqlite', 'garbage garbage garbage')])))).rejects.toThrow(/damaged/)
    await expect(verifySnapshot(bytesSource(await pack([entry('db.sqlite', 'tiny')])))).rejects.toThrow(/damaged/)
  })
  it('can be cancelled', async () => {
    await expect(verifySnapshot(bytesSource(await goodSnapshot()), { isCancelled: () => true })).rejects.toThrow(/Cancelled/)
  })
})

describe('throttleProgress', () => {
  it('passes at most one update per interval and flushes the last one', () => {
    let t = 0
    const seen: number[] = []
    const tick = throttleProgress((d) => seen.push(d), 250, () => t)
    for (let i = 1; i <= 100; i++) { t += 10; tick(i, 100) }
    tick.flush()
    expect(seen.length).toBeLessThan(6)
    expect(seen[seen.length - 1]).toBe(100)
    expect(seen[0]).toBe(1)
  })
})
