import { File } from 'expo-file-system'
import * as SQLite from 'expo-sqlite'
import { configure, migrate } from './migrate'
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

/**
 * Replaces this phone's database with a backup file. The current data is first copied to
 * `safety` (a file in the cache); if the backup can't be opened or isn't a Learning Tracker
 * database, the original is put back. The caller then reopens the app database.
 */
export async function restoreAppDb(backup: File, safety: File): Promise<void> {
  if (!(await looksLikeSqlite(backup))) throw new Error('That file is not a SQLite database backup.')
  const current = await openAppDb()
  if (safety.exists) safety.delete()
  const path = decodeURIComponent(safety.uri.replace(/^file:\/\//, ''))
  await current.exec(`VACUUM INTO '${path.replace(/'/g, "''")}'`)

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
    from.copy(target)
  }

  await swap(backup)
  try {
    const db = await openAppDb()
    const ok = await db.first<{ n: number }>("SELECT COUNT(*) AS n FROM sqlite_master WHERE name = 'learning_plan'")
    if (!ok || ok.n === 0) throw new Error('That backup is not from Learning Tracker.')
  } catch (e) {
    await swap(safety) // put the original back
    await openAppDb()
    throw e
  }
}
