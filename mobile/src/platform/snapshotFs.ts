import { Directory, File, Paths } from 'expo-file-system'
import { looksLikeSqlite, restoreAppDb } from '@/db/expoDb'
import { RESTORE_NAMES, recoverRestore, type RecoveryOutcome, type RestoreFs } from '@/domain/snapshotRestore'

/** expo-file-system behind the RestoreFs interface; paths are relative to the app's document folder. */

const node = (rel: string) => rel.split('/')
export const dirAt = (rel: string) => new Directory(Paths.document, ...node(rel))
export const fileAt = (rel: string) => new File(Paths.document, ...node(rel))
/** Kept in the document folder (not the cache) so Android cannot clear it while a restore is half done. */
export const SAFETY_DB = 'pre-restore.db'
const RECOVER_TMP = 'recover-current.db'

export function realRestoreFs(): RestoreFs {
  return {
    exists: (p) => dirAt(p).exists || fileAt(p).exists,
    remove: (p) => {
      const d = dirAt(p)
      if (d.exists) { d.delete(); return }
      const f = fileAt(p)
      if (f.exists) f.delete()
    },
    rename: (from, to) => {
      const d = dirAt(from)
      if (!d.exists) throw new Error(`Missing folder ${from}`)
      if (to.includes('/') || from.includes('/')) throw new Error('rename is only used for top-level folders')
      d.rename(to)
    },
    readText: async (p) => { const f = fileAt(p); return f.exists ? f.text() : null },
    writeText: async (p, text) => { const f = fileAt(p); f.create({ overwrite: true }); await f.write(text) },
    freeBytes: () => Paths.availableDiskSpace,
    openWrite: async (p) => {
      const parts = node(p)
      if (parts.length > 1) new Directory(Paths.document, ...parts.slice(0, -1)).create({ intermediates: true, idempotent: true })
      const f = fileAt(p)
      f.create({ overwrite: true })
      const h = f.open()
      return { write: (b) => h.writeBytes(b), close: () => { try { h.close() } catch { /* already closed */ } } }
    },
  }
}

/**
 * Runs once at start, before the database is opened: finishes or undoes a restore that was cut short
 * (app killed, phone out of battery) so the books folder and the database always belong together.
 */
export async function recoverInterruptedRestore(): Promise<RecoveryOutcome> {
  const fs = realRestoreFs()
  const outcome = await recoverRestore({
    fs,
    restoreSafetyDb: async () => {
      const safety = fileAt(SAFETY_DB)
      if (!safety.exists || !(await looksLikeSqlite(safety))) return
      await restoreAppDb(safety, fileAt(RECOVER_TMP))
    },
  })
  if (outcome !== 'clean' && !fs.exists(RESTORE_NAMES.journal)) { fs.remove(SAFETY_DB); fs.remove(RECOVER_TMP) }
  return outcome
}
