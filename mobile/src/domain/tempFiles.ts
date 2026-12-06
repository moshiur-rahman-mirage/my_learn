/**
 * Sharing a snapshot or a phone backup writes a full copy into the cache and leaves it there (the share
 * sheet may still be reading it). These helpers pick the old ones to delete later. Both file names carry
 * the time they were made, so no file dates are needed.
 */
const SNAPSHOT = /^Tomo-snapshot-(\d{4})-(\d{2})-(\d{2})-(\d{2})(\d{2})()\.tomo$/
const PHONE_BACKUP = /^learning-tracker-phone-(\d{4})-(\d{2})-(\d{2})-(\d{2})(\d{2})(\d{2})\.db$/

/** When the file was made (local time), or null if the name is not one of ours. */
export function madeAt(name: string): Date | null {
  const m = SNAPSHOT.exec(name) ?? PHONE_BACKUP.exec(name)
  if (!m) return null
  const [y, mo, d, h, mi, s] = m.slice(1).map((x) => (x === '' ? 0 : Number(x)))
  return new Date(y, mo - 1, d, h, mi, s)
}

/** One hour: long enough for an upload that was started from the share sheet to finish. */
export const STALE_AFTER_MS = 60 * 60 * 1000

/** Names of our share leftovers that are older than `maxAgeMs`. Anything else in the cache is left alone. */
export function staleShareFiles(names: string[], now: Date = new Date(), maxAgeMs: number = STALE_AFTER_MS): string[] {
  return names.filter((n) => {
    const at = madeAt(n)
    return at !== null && now.getTime() - at.getTime() >= maxAgeMs
  })
}
