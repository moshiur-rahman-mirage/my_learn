import type { Db } from './types'

/** What identifies a Tomo database well enough to tell a real restore from an empty database that merely has the same tables. */
export interface Fingerprint { plans: number; deviceId: string | null }

export async function fingerprintOf(db: Pick<Db, 'first'>): Promise<Fingerprint> {
  const plans = await db.first<{ n: number }>('SELECT COUNT(*) AS n FROM learning_plan')
  const dev = await db.first<{ value: string }>("SELECT value FROM app_meta WHERE key = 'device_id'").catch(() => null)
  return { plans: plans?.n ?? 0, deviceId: dev?.value ?? null }
}

/** The data now on the phone is the data that was in the backup. (An older backup may have no device id: then only the plans are compared.) */
export function sameData(expected: Fingerprint, actual: Fingerprint): boolean {
  if (expected.plans !== actual.plans) return false
  return expected.deviceId === null || expected.deviceId === actual.deviceId
}
