import {
  readSnapshot, SnapshotError, SNAPSHOT_BOOKS, SNAPSHOT_DB, SNAPSHOT_MANIFEST,
  type ByteSource,
} from '@/domain/snapshot'

/**
 * Restoring a snapshot, with every step that touches the phone's real data going through a small
 * file-system interface, so the rollback and crash recovery are tested with in-memory fakes.
 *
 * Order of events (the journal file records how far we got, so a killed app can be put right on the next start):
 *   1. unpack into books-restore/ and the restored database  -- real data untouched, a crash only leaves junk
 *   2. journal "swapping"  -> back up the current database -> journal "db-safe"
 *   3. books/ -> books-before-restore/, books-restore/ -> books/, install the database
 *   4. journal "committed" -> delete books-before-restore/ and the journal
 */

export const RESTORE_NAMES = {
  books: 'books',
  staging: 'books-restore',
  old: 'books-before-restore',
  journal: 'restore-journal.json',
  restoredDb: 'snapshot-restore.db',
} as const

/** Paths are relative to the app's document folder, using "/" separators. */
export interface RestoreFs {
  exists(path: string): boolean
  /** Deletes a file or a whole folder; does nothing if it is not there. */
  remove(path: string): void
  rename(from: string, to: string): void
  readText(path: string): Promise<string | null>
  writeText(path: string, text: string): Promise<void>
  /** Free bytes on the volume. */
  freeBytes(): number
  /** Creates the file (and any parent folders), replacing an existing one. */
  openWrite(path: string): Promise<{ write(bytes: Uint8Array): Promise<void>; close(): void }>
}

export class RestoreCancelled extends SnapshotError {
  constructor() { super('Cancelled. Nothing on this phone was changed.') }
}

export interface RestoreHooks {
  fs: RestoreFs
  source: ByteSource
  /** Size of the snapshot file, for the free-space check and progress. */
  totalBytes: number
  /** Copies the current database somewhere safe (the cache). */
  backupDb(): Promise<void>
  /** Checks the unpacked database (SQLite header). */
  checkDb(path: string): Promise<boolean>
  /** Replaces the live database with the unpacked one; rolls itself back to the safety copy if the new one is bad. */
  installDb(path: string): Promise<void>
  isCancelled?: () => boolean
  onProgress?: (done: number, total: number) => void
}

export interface RestoreResult { files: number; bytes: number }
type Phase = 'swapping' | 'db-safe' | 'committed'
const FREE_MARGIN = 64 * 1024 * 1024

const mb = (n: number) => Math.ceil(n / 1048576)
const message = (e: unknown) => (e instanceof Error ? e.message : String(e))

async function writeJournal(fs: RestoreFs, phase: Phase, hadBooks: boolean) {
  await fs.writeText(RESTORE_NAMES.journal, JSON.stringify({ phase, hadBooks }))
}

/** Wraps a low-level write failure in words a person understands. */
function friendlyWriteError(e: unknown, fs: RestoreFs): Error {
  if (e instanceof SnapshotError) return e
  const m = message(e)
  if (/ENOSPC|space|full|quota/i.test(m) || fs.freeBytes() < FREE_MARGIN / 4) {
    return new SnapshotError('This phone ran out of free space while restoring. Free some space and try again; nothing was changed.')
  }
  return new SnapshotError(`Could not write a restored file (${m}). Nothing was changed.`)
}

export async function runRestore(h: RestoreHooks): Promise<RestoreResult> {
  const { fs } = h
  const N = RESTORE_NAMES
  const cancelled = () => { if (h.isCancelled?.()) throw new RestoreCancelled() }
  const cleanScratch = () => { fs.remove(N.staging); fs.remove(N.restoredDb) }

  const need = h.totalBytes + FREE_MARGIN
  if (fs.freeBytes() < need) {
    throw new SnapshotError(`Not enough free space to restore: about ${mb(need)} MB is needed and ${mb(fs.freeBytes())} MB is free. Nothing was changed.`)
  }
  cleanScratch()

  let files = 0
  let bytes = 0
  let sawDb = false
  let manifestFiles: number | null = null
  let done = 0
  const total = h.totalBytes
  try {
    await readSnapshot(
      { read: async (max) => { cancelled(); const b = await h.source.read(max); done += b.length; return b } },
      async (path, size, body) => {
        cancelled()
        if (path === SNAPSHOT_MANIFEST) {
          const buf = new Uint8Array(size)
          let at = 0
          while (at < size) { const p = await body.read(size - at); buf.set(p, at); at += p.length }
          try { const m = JSON.parse(new TextDecoder().decode(buf)) as { files?: unknown }; if (typeof m.files === 'number') manifestFiles = m.files } catch { /* manifest is informational */ }
          return
        }
        let target: string
        if (path === SNAPSHOT_DB) { sawDb = true; target = N.restoredDb }
        else { target = `${N.staging}/${path.slice(SNAPSHOT_BOOKS.length)}`; files++; bytes += size }
        const out = await fs.openWrite(target)
        try {
          for (let left = size; left > 0;) {
            const b = await body.read(left)
            try { await out.write(b) } catch (e) { throw friendlyWriteError(e, fs) }
            left -= b.length
          }
        } finally { out.close() }
        h.onProgress?.(done, total)
      },
    )
    if (!sawDb) throw new SnapshotError('This snapshot has no database in it, so it cannot be restored.')
    if (manifestFiles !== null && manifestFiles !== files) throw new SnapshotError('The snapshot is incomplete (some book files are missing from it).')
    if (!(await h.checkDb(N.restoredDb))) throw new SnapshotError('The database inside this snapshot is damaged.')
    cancelled()
  } catch (e) {
    cleanScratch()
    throw e instanceof SnapshotError ? e : friendlyWriteError(e, fs)
  }

  // Point of no return starts here; the journal lets the next start undo a half-finished swap.
  const hadBooks = fs.exists(N.books)
  fs.remove(N.old)
  await writeJournal(fs, 'swapping', hadBooks)
  let booksMoved = false
  let stagedInPlace = false
  try {
    await h.backupDb()
    await writeJournal(fs, 'db-safe', hadBooks)
    if (hadBooks) { fs.rename(N.books, N.old); booksMoved = true }
    // a snapshot of a library with no books has no staging folder: the books folder is then simply gone (an empty library)
    if (fs.exists(N.staging)) fs.rename(N.staging, N.books)
    stagedInPlace = true
    await h.installDb(N.restoredDb)
    await writeJournal(fs, 'committed', hadBooks)
  } catch (e) {
    try {
      if (stagedInPlace) fs.remove(N.books)
      if (booksMoved) fs.rename(N.old, N.books)
      fs.remove(N.staging)
      fs.remove(N.restoredDb)
      fs.remove(N.journal) // only after the old books are back; otherwise recovery finishes the job
    } catch { /* leave the journal: recoverRestore completes the rollback on the next start */ }
    throw e
  }
  fs.remove(N.old)
  fs.remove(N.restoredDb)
  fs.remove(N.journal)
  return { files, bytes }
}

export interface RecoveryHooks {
  fs: RestoreFs
  /** Puts the pre-restore database copy back, if it exists and is intact. */
  restoreSafetyDb(): Promise<void>
}

export type RecoveryOutcome = 'clean' | 'cleaned-up' | 'rolled-back' | 'finished'

/**
 * Runs at app start. Leaves the phone either entirely on the old data or entirely on the new data,
 * and removes the leftover folders of an interrupted restore.
 */
export async function recoverRestore(h: RecoveryHooks): Promise<RecoveryOutcome> {
  const { fs } = h
  const N = RESTORE_NAMES
  const journalText = await fs.readText(N.journal).catch(() => null)
  const leftovers = fs.exists(N.staging) || fs.exists(N.old) || fs.exists(N.restoredDb)
  if (journalText === null && !leftovers) return 'clean'

  let phase: Phase | null = null
  if (journalText !== null) {
    try { const j = JSON.parse(journalText) as { phase?: unknown }; if (j.phase === 'swapping' || j.phase === 'db-safe' || j.phase === 'committed') phase = j.phase } catch { /* unreadable journal */ }
  }

  if (phase === 'committed') {
    fs.remove(N.old); fs.remove(N.staging); fs.remove(N.restoredDb); fs.remove(N.journal)
    return 'finished'
  }

  if (phase === 'swapping' || phase === 'db-safe') {
    // the new books may be in place and the database may or may not be replaced: go back to the old state
    let hadBooks = true
    try { hadBooks = (JSON.parse(journalText as string) as { hadBooks?: boolean }).hadBooks !== false } catch { /* assume yes */ }
    if (fs.exists(N.old)) { fs.remove(N.books); fs.rename(N.old, N.books) } // old books were moved aside
    else if (!hadBooks) fs.remove(N.books) // there were none before, so any books/ is the half-installed new set
    // else: the old books were never moved, books/ is still the old set
    fs.remove(N.staging); fs.remove(N.restoredDb)
    if (phase === 'db-safe') await h.restoreSafetyDb()
    fs.remove(N.journal)
    return 'rolled-back'
  }

  // no usable journal: only leftovers. Never swapped, or finished but not tidied.
  fs.remove(N.staging); fs.remove(N.restoredDb)
  if (fs.exists(N.old)) {
    if (fs.exists(N.books)) fs.remove(N.old)
    else fs.rename(N.old, N.books) // killed between the two renames: put the old books back
  }
  fs.remove(N.journal)
  return 'cleaned-up'
}

export interface SnapshotReport {
  files: number
  bytes: number
  dbBytes: number
  createdAt: string | null
  /** Count of book files the manifest promised, when it says. */
  manifestFiles: number | null
}

/**
 * Reads a whole snapshot without restoring it: checks the structure end to end (cut-off, wrong file,
 * unsafe names), the database header and that the file counts agree. Throws SnapshotError otherwise.
 */
export async function verifySnapshot(
  source: ByteSource,
  opts: { totalBytes?: number; isCancelled?: () => boolean; onProgress?: (done: number, total: number) => void } = {},
): Promise<SnapshotReport> {
  let files = 0, bytes = 0, dbBytes = 0
  let createdAt: string | null = null
  let manifestFiles: number | null = null
  let sawDb = false
  let dbHeaderOk = false
  let done = 0
  const total = opts.totalBytes ?? 0
  await readSnapshot(
    { read: async (max) => { if (opts.isCancelled?.()) throw new RestoreCancelled(); const b = await source.read(max); done += b.length; opts.onProgress?.(done, total); return b } },
    async (path, size, body) => {
      if (path === SNAPSHOT_MANIFEST) {
        const buf = new Uint8Array(size)
        let at = 0
        while (at < size) { const p = await body.read(size - at); buf.set(p, at); at += p.length }
        try {
          const m = JSON.parse(new TextDecoder().decode(buf)) as { createdAt?: unknown; files?: unknown }
          if (typeof m.createdAt === 'string') createdAt = m.createdAt
          if (typeof m.files === 'number') manifestFiles = m.files
        } catch { /* informational */ }
      } else if (path === SNAPSHOT_DB) {
        sawDb = true
        dbBytes = size
        const head = size >= 16 ? await body.read(16) : new Uint8Array(0)
        let got = head
        while (got.length > 0 && got.length < 16) { const more = await body.read(16 - got.length); if (!more.length) break; const m = new Uint8Array(got.length + more.length); m.set(got); m.set(more, got.length); got = m }
        dbHeaderOk = got.length === 16 && String.fromCharCode(...got) === 'SQLite format 3\0'
      } else { files++; bytes += size }
    },
  )
  if (!sawDb) throw new SnapshotError('This snapshot has no database in it.')
  if (!dbHeaderOk) throw new SnapshotError('The database inside this snapshot is damaged.')
  if (manifestFiles !== null && manifestFiles !== files) throw new SnapshotError('The snapshot is incomplete: some book files are missing from it.')
  return { files, bytes, dbBytes, createdAt, manifestFiles }
}

/** Limits how often a progress callback fires so the screen is not re-rendered for every 1 MB chunk. The last update always goes through via `flush`. */
export function throttleProgress(cb: (done: number, total: number) => void, ms = 250, now: () => number = Date.now) {
  let last = -Infinity
  let pending: [number, number] | null = null
  const fn = (done: number, total: number) => {
    const t = now()
    if (t - last >= ms) { last = t; pending = null; cb(done, total) } else pending = [done, total]
  }
  fn.flush = () => { if (pending) { const [d, t] = pending; pending = null; cb(d, t) } }
  return fn
}
