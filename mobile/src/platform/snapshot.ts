import { Directory, File, FileMode, Paths } from 'expo-file-system'
import * as Sharing from 'expo-sharing'
import type { Db } from '@/db/types'
import { looksLikeSqlite, openAppDb, restoreAppDb } from '@/db/expoDb'
import { loadLibrary } from '@/data/books'
import { recordSnapshotDone } from '@/data/backupReminder'
import { formatDay } from '@/domain/dates'
import {
  writeSnapshot, SnapshotError, SNAPSHOT_BOOKS, SNAPSHOT_DB, SNAPSHOT_MANIFEST,
  type ByteSink, type ByteSource, type SnapshotEntry,
} from '@/domain/snapshot'
import { RESTORE_NAMES, runRestore, throttleProgress, verifySnapshot, type RestoreResult, type SnapshotReport } from '@/domain/snapshotRestore'
import { SAFETY_DB, fileAt, realRestoreFs } from '@/platform/snapshotFs'

/**
 * Full snapshot of this phone: the database (plans, notes, progress, preferences, saved articles) plus the
 * whole books folder (every PDF, EPUB and audiobook, covers, positions, reading time, audio settings).
 * Written and read in small chunks, so a library of many gigabytes needs only a little memory. Sharing needs
 * free space for one temporary copy; saving straight to a folder does not.
 */

const FOLDER_KEY = 'snapshot_folder_uri'
const booksDir = () => new Directory(Paths.document, 'books')
const dbCopy = () => new File(Paths.cache, 'snapshot-db.sqlite')
const yieldToUi = () => new Promise<void>((r) => setTimeout(r, 0))

export interface SnapshotInfo { files: number; bytes: number }
export type Progress = (done: number, total: number) => void

const pathOf = (f: File | Directory) => decodeURIComponent(f.uri.replace(/^file:\/\//, ''))

/** A byte source over a file that hands the JS thread back to the UI every few chunks, so taps and animations keep working. */
function fileSource(f: File): { source: ByteSource; close: () => void } {
  const h = f.open(FileMode.ReadOnly)
  let n = 0
  return {
    source: { read: async (max) => { if (++n % 4 === 0) await yieldToUi(); return h.readBytes(max) } },
    close: () => { try { h.close() } catch { /* already closed */ } },
  }
}

/** Every file under books/, with its path inside the snapshot. */
function* walk(dir: Directory, prefix: string): Generator<{ file: File; path: string }> {
  if (!dir.exists) return
  for (const item of dir.list()) {
    if (item instanceof Directory) yield* walk(item, `${prefix}${item.name}/`)
    else yield { file: item, path: `${prefix}${item.name}` }
  }
}

export function snapshotSize(): SnapshotInfo {
  let files = 0
  let bytes = 0
  for (const { file } of walk(booksDir(), SNAPSHOT_BOOKS)) { files++; bytes += file.size }
  return { files, bytes }
}

function* entriesFor(db: File, manifest: Uint8Array): Generator<SnapshotEntry> {
  yield { path: SNAPSHOT_MANIFEST, size: manifest.length, source: oneShot(manifest) }
  const s = fileSource(db)
  try { yield { path: SNAPSHOT_DB, size: db.size, source: s.source } } finally { s.close() }
  for (const { file, path } of walk(booksDir(), SNAPSHOT_BOOKS)) {
    const fs = fileSource(file)
    try { yield { path, size: file.size, source: fs.source } } finally { fs.close() }
  }
}

function oneShot(bytes: Uint8Array): ByteSource {
  let at = 0
  return { async read(max) { const p = bytes.subarray(at, at + max); at += p.length; return p } }
}

function freeSpaceCheck(need: number, what: string) {
  if (Paths.availableDiskSpace < need) {
    throw new Error(`Not enough free space ${what}: about ${Math.ceil(need / 1048576)} MB must be free.`)
  }
}

/** Copies the database (VACUUM INTO) and streams copy + books into `sink`; returns the byte count written. */
async function buildSnapshot(db: Db, sink: ByteSink, info: SnapshotInfo, onProgress?: Progress): Promise<number> {
  const copy = dbCopy()
  if (copy.exists) copy.delete()
  try {
    await db.exec(`VACUUM INTO '${pathOf(copy).replace(/'/g, "''")}'`)
    const manifest = new TextEncoder().encode(JSON.stringify({ app: 'Tomo', format: 1, createdAt: new Date().toISOString(), files: info.files, bytes: info.bytes }))
    const total = info.bytes + copy.size
    const tick = throttleProgress((d, t) => onProgress?.(d, t))
    let done = 0
    const written = await writeSnapshot(sink, entriesFor(copy, manifest), (_p, size) => { done += size; tick(done, total) })
    tick.flush()
    return written
  } finally {
    if (copy.exists) copy.delete()
  }
}

const stamp = () => `${formatDay(new Date())}-${new Date().toTimeString().slice(0, 5).replace(':', '')}`

/** Builds the snapshot file in the cache and returns it (the caller shares or moves it). */
export async function createSnapshot(db: Db, onProgress?: Progress): Promise<{ file: File; info: SnapshotInfo }> {
  const info = snapshotSize()
  freeSpaceCheck(info.bytes + 50 * 1024 * 1024, 'for the snapshot (it is built as a temporary copy first)')
  for (const old of Paths.cache.list()) if (old instanceof File && /^Tomo-snapshot-.*\.tomo$/.test(old.name)) old.delete()
  const out = new File(Paths.cache, `Tomo-snapshot-${stamp()}.tomo`)
  if (out.exists) out.delete()
  out.create()
  const h = out.open()
  try {
    const written = await buildSnapshot(db, { write: (b) => h.writeBytes(b) }, info, onProgress)
    h.close()
    if (out.size !== written) throw new Error(`The snapshot file came out the wrong size (${out.size} instead of ${written} bytes). Try again.`)
  } catch (e) {
    try { h.close() } catch { /* already closed */ }
    out.delete()
    throw e
  }
  return { file: out, info }
}

export async function shareSnapshot(db: Db, onProgress?: Progress): Promise<SnapshotInfo> {
  const { file, info } = await createSnapshot(db, onProgress)
  await Sharing.shareAsync(file.uri, { mimeType: 'application/octet-stream', dialogTitle: 'Save Tomo snapshot', UTI: 'public.data' })
  await recordSnapshotDone(db)
  return info
}

const getFolderUri = async (db: Db) => (await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [FOLDER_KEY]))?.value ?? null

export const hasSnapshotFolder = async (db: Db) => (await getFolderUri(db)) !== null

/** Lets the user choose (and remembers) the folder snapshots are saved to. Returns null if they backed out. */
export async function chooseSnapshotFolder(db: Db): Promise<Directory | null> {
  let dir: Directory
  try { dir = await Directory.pickDirectoryAsync() } catch { return null }
  await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [FOLDER_KEY, dir.uri])
  return dir
}

export interface FolderSaveResult extends SnapshotInfo { name: string; folder: string }

/**
 * Writes the snapshot straight into a folder chosen with Android's folder picker (Drive, SD card, Downloads…),
 * with no temporary copy of the books. Uses the remembered folder, or asks for one.
 */
export async function saveSnapshotToFolder(db: Db, onProgress?: Progress): Promise<FolderSaveResult | null> {
  let dir: Directory | null = null
  const saved = await getFolderUri(db)
  if (saved) { try { const d = new Directory(saved); if (d.exists) dir = d } catch { dir = null } }
  if (!dir) dir = await chooseSnapshotFolder(db)
  if (!dir) return null
  const info = snapshotSize()
  freeSpaceCheck(50 * 1024 * 1024, 'for the database copy')
  let target: File
  try {
    target = dir.createFile(`Tomo-snapshot-${stamp()}.tomo`, 'application/octet-stream')
  } catch {
    // the permission to that folder is gone (folder deleted, access revoked): ask again once
    const again = await chooseSnapshotFolder(db)
    if (!again) return null
    dir = again
    target = dir.createFile(`Tomo-snapshot-${stamp()}.tomo`, 'application/octet-stream')
  }
  const h = target.open(FileMode.WriteOnly)
  let written = 0
  try {
    written = await buildSnapshot(db, { write: (b) => h.writeBytes(b) }, info, onProgress)
    h.close()
    if (target.size !== written) throw new Error(`The folder kept ${target.size} of ${written} bytes. Is that location full or offline? Nothing was recorded as saved.`)
  } catch (e) {
    try { h.close() } catch { /* already closed */ }
    try { target.delete() } catch { /* leave it */ }
    throw e
  }
  await recordSnapshotDone(db)
  return { ...info, name: target.name, folder: decodeURIComponent(dir.uri).split(/[/:]/).filter(Boolean).pop() ?? 'the folder' }
}

/** Read-only check of a snapshot file: structure, cut-off, database header, counts. Nothing is changed. */
export async function verifySnapshotFile(file: File, onProgress?: Progress, isCancelled?: () => boolean): Promise<SnapshotReport> {
  const src = fileSource(file)
  const tick = throttleProgress((d, t) => onProgress?.(d, t))
  try {
    const report = await verifySnapshot(src.source, { totalBytes: file.size, isCancelled, onProgress: tick })
    tick.flush()
    return report
  } finally { src.close() }
}

/**
 * Restores a snapshot file. Everything is first unpacked beside the live data and checked; only then is the
 * books folder swapped and the database replaced. If anything fails the old books folder and database stay;
 * if the app is killed half way, the next start rolls it back (see recoverInterruptedRestore).
 */
export async function restoreSnapshot(snapshot: File, onProgress?: Progress, isCancelled?: () => boolean): Promise<RestoreResult> {
  const fs = realRestoreFs()
  const src = fileSource(snapshot)
  const tick = throttleProgress((d, t) => onProgress?.(d, t))
  const safety = fileAt(SAFETY_DB)
  try {
    const result = await runRestore({
      fs,
      source: src.source,
      totalBytes: snapshot.size,
      isCancelled,
      onProgress: tick,
      backupDb: async () => {
        if (safety.exists) safety.delete()
        await (await openAppDb()).exec(`VACUUM INTO '${pathOf(safety).replace(/'/g, "''")}'`)
      },
      checkDb: async (p) => looksLikeSqlite(fileAt(p)),
      installDb: (p) => restoreAppDb(fileAt(p), safety, { safetyReady: true }),
    })
    tick.flush()
    await loadLibrary().catch(() => undefined)
    return result
  } finally {
    src.close()
    if (!fs.exists(RESTORE_NAMES.journal) && safety.exists) safety.delete()
  }
}

export { SnapshotError }
