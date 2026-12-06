import { describe, expect, it } from 'vitest'
import { bytesSource, isSafeEntryPath, readSnapshot, SnapshotError, writeSnapshot, type SnapshotEntry } from '@/domain/snapshot'

const entry = (path: string, text: string | Uint8Array): SnapshotEntry => {
  const b = typeof text === 'string' ? new TextEncoder().encode(text) : text
  return { path, size: b.length, source: bytesSource(b) }
}
async function pack(entries: SnapshotEntry[]) {
  const parts: Uint8Array[] = []
  await writeSnapshot({ write: async (b) => { parts.push(b.slice()) } }, entries)
  const all = new Uint8Array(parts.reduce((n, p) => n + p.length, 0))
  let at = 0
  for (const p of parts) { all.set(p, at); at += p.length }
  return all
}
async function unpack(bytes: Uint8Array) {
  const out: Record<string, Uint8Array> = {}
  await readSnapshot(bytesSource(bytes), async (path, size, body) => {
    const buf = new Uint8Array(size); let at = 0
    for (;;) { const p = await body.read(size); if (!p.length) break; buf.set(p, at); at += p.length }
    out[path] = buf
  })
  return out
}

describe('snapshot container', () => {
  it('round-trips files of different sizes, including empty and binary and a name with spaces/unicode', async () => {
    const big = new Uint8Array(2_500_000).map((_, i) => i % 251)
    const packed = await pack([entry('db.sqlite', 'SQLite…'), entry('books/ab/book.pdf', big), entry('books/ab/empty.bin', ''), entry('books/ç d/cover.jpg', new Uint8Array([1, 2, 3]))])
    const out = await unpack(packed)
    expect(Object.keys(out)).toEqual(['db.sqlite', 'books/ab/book.pdf', 'books/ab/empty.bin', 'books/ç d/cover.jpg'])
    expect(Buffer.from(out['books/ab/book.pdf']).equals(Buffer.from(big))).toBe(true)
    expect(out['books/ab/empty.bin'].length).toBe(0)
    expect(Array.from(out['books/ç d/cover.jpg'])).toEqual([1, 2, 3])
  })

  it('an entry the handler ignores is skipped cleanly', async () => {
    const packed = await pack([entry('books/a', 'x'.repeat(3000)), entry('db.sqlite', 'DB')])
    const seen: string[] = []
    await readSnapshot(bytesSource(packed), async (p) => { seen.push(p) })
    expect(seen).toEqual(['books/a', 'db.sqlite'])
  })

  it('rejects a wrong file, a cut-off file and a snapshot with no end marker', async () => {
    await expect(unpack(new TextEncoder().encode('PK\u0003\u0004 not ours'))).rejects.toThrow(/not a Tomo snapshot/)
    await expect(unpack(new Uint8Array(0))).rejects.toThrow(/not a Tomo snapshot/)
    const packed = await pack([entry('db.sqlite', 'abcdefgh')])
    await expect(unpack(packed.slice(0, packed.length - 6))).rejects.toThrow(SnapshotError)
    await expect(unpack(packed.slice(0, packed.length - 4))).rejects.toThrow(/cut off/)
  })

  it('refuses path traversal and files outside books/', async () => {
    for (const bad of ['../x', 'books/../x', '/etc/passwd', 'books/', 'books//a', 'books/a\\b', 'other/a', 'books/a/']) expect(isSafeEntryPath(bad), bad).toBe(false)
    for (const ok of ['db.sqlite', 'manifest.json', 'books/library.json', 'books/id/book.m4a']) expect(isSafeEntryPath(ok), ok).toBe(true)
    await expect(unpack(await pack([entry('books/../evil', 'x')]))).rejects.toThrow(/unexpected file name/)
  })

  it('writing fails loudly if a file shrinks while being read', async () => {
    const e: SnapshotEntry = { path: 'books/a', size: 100, source: bytesSource(new Uint8Array(10)) }
    await expect(pack([e])).rejects.toThrow(/changed while/)
  })
})
