import { File, Paths } from 'expo-file-system'
import { staleShareFiles } from '@/domain/tempFiles'

/**
 * Deletes old snapshot and phone-backup copies that sharing left in the cache (each can be as big as the
 * whole library). Returns how many bytes were freed. Never throws: a leftover file is not worth an error.
 */
export function cleanShareLeftovers(now: Date = new Date()): number {
  let freed = 0
  try {
    const files = Paths.cache.list().filter((f): f is File => f instanceof File)
    for (const name of staleShareFiles(files.map((f) => f.name), now)) {
      const f = files.find((x) => x.name === name)
      try {
        if (f) { freed += f.size ?? 0; f.delete() }
      } catch {
        // in use or already gone
      }
    }
  } catch {
    // no cache folder to look in
  }
  return freed
}
