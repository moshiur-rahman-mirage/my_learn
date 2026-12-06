import { File } from 'expo-file-system'
import * as SQLite from 'expo-sqlite'
import { configure, migrate } from './migrate'
import { fingerprintOf, sameData, type Fingerprint } from './fingerprint'
import { TxQueue, type Db, type SqlValue } from './types'

export const DATABASE_NAME = 'learning-tracker.db'

/** {@link Db} on expo-sqlite: one connection for the whole app (foreign keys are per connection). */
export function wrapExpo(sqlite: SQLite.SQLiteDatabase): Db {
  const queue = new TxQueue((sql) => sqlite.execAsync(sql))
  return {
    exec: (sql) => sqlite.execAsync(sql),
    run: async (sql, params: SqlValue[] = []) => {
      const r = await sqlite.runAsync(sql, params)
      return { changes: r.changes, lastInsertRowId: r.lastInsertRowId }
    },
    all: (sql, params: SqlValue[] = []) => sqlite.getAllAsync(sql, params),
    first: (sql, params: SqlValue[] = []) => sqlite.getFirstAsync(sql, params),
    transaction: (fn) => queue.run(fn),
  }
}

let opened: Promise<Db> | null = null
let raw: SQLite.SQLiteDatabase | null = null

/** The app's database, opened, configured and migrated once. */
export function openAppDb(): Promise<Db> {
  if (!opened) {
    opened = (async () => {
      raw = await SQLite.openDatabaseAsync(DATABASE_NAME)
      const db = wrapExpo(raw)
      await configure(db)
      await migrate(db)
      return db
    })()
    opened.catch(() => {
      opened = null // let a retry open it again
    })
  }
  return opened
}

const dbFile = (suffix = '') => {
  const dir = String(SQLite.defaultDatabaseDirectory).replace(/^file:\/\//, '')
  return new File(`file://${dir}/${DATABASE_NAME}${suffix}`)
}

/** True when the file starts with SQLite's magic header. */
export async function looksLikeSqlite(file: File): Promise<boolean> {
  const h = file.open()
  try {
    const bytes = await h.readBytes(16)
    return String.fromCharCode(...bytes) === 'SQLite format 3\0'
  } finally {
    h.close()
  }
}

/** Reads the plan count and device id of a backup file in place (opened from its own folder, never touched). Null if it cannot be read. */
async function backupFingerprint(file: File): Promise<Fingerprint | null> {
  try {
    const dir = decodeURIComponent(file.parentDirectory.uri.replace(/^file:\/\//, '')).replace(/\/$/, '')
    const handle = await SQLite.openDatabaseAsync(file.name, undefined, dir)
    try { return await fingerprintOf(wrapExpo(handle)) } finally { await handle.closeAsync() }
  } catch { return null }
}

/**
 * Replaces this phone's database with a backup file. The current data is first copied to
 * `safety` (a file in the cache); if the backup can't be opened or isn't a Learning Tracker
 * database, the original is put back. The caller then reopens the app database.
 */
export async function restoreAppDb(backup: File, safety: File, opts: { safetyReady?: boolean } = {}): Promise<void> {
  if (!(await looksLikeSqlite(backup))) throw new Error('That file is not a SQLite database backup.')
  // Judged BEFORE anything is touched: any other SQLite file would be "migrated" from version 0 into a brand-new empty Tomo database,
  // which looks like a successful restore. Only a file that really holds Tomo's plans table (and is readable) may replace the data.
  const expected = await backupFingerprint(backup)
  if (!expected) throw new Error('That file is not a Tomo database backup, so nothing was changed.')
  const current = await openAppDb()
  if (!opts.safetyReady || !safety.exists) {
    if (safety.exists) safety.delete()
    const path = decodeURIComponent(safety.uri.replace(/^file:\/\//, ''))
    await current.exec(`VACUUM INTO '${path.replace(/'/g, "''")}'`)
  }

  const swap = async (from: File) => {
    await raw?.closeAsync()
    raw = null
    opened = null
    for (const suffix of ['-wal', '-shm', '-journal']) {
      const f = dbFile(suffix)
      if (f.exists) f.delete()
    }
    const target = dbFile()
    if (target.exists) target.delete()
    // copy() is asynchronous: without the await the database is reopened before the file is there, and an empty one is created
    const size = from.size
    await from.copy(target)
    if (!target.exists || target.size !== size) throw new Error('The backup could not be copied into place.')
  }

  try {
    await swap(backup)
    const db = await openAppDb()
    const ok = await db.first<{ n: number }>("SELECT COUNT(*) AS n FROM sqlite_master WHERE name = 'learning_plan'")
    if (!ok || ok.n === 0) throw new Error('That backup is not from Learning Tracker.')
    // an empty database has the same tables: only the contents prove the backup really is what is now on the phone
    if (!sameData(expected, await fingerprintOf(db))) throw new Error('The restored data does not match the backup, so the restore was undone.')
  } catch (e) {
    await swap(safety) // put the original back (also when copying the backup failed half-way, e.g. disk full)
    await openAppDb()
    throw e
  }
}
