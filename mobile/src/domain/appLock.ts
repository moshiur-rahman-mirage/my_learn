/**
 * Pure logic of the optional app lock: PIN validation, salted + iterated hashing, the wrong-PIN
 * cooldown schedule and the "lock again after background?" decision. No native imports, so it is
 * unit-tested in plain Node; the SHA-256 implementation is injected.
 */
export const PIN_MIN = 4
export const PIN_MAX = 6
/** Wrong PINs allowed before the first cooldown. */
export const FREE_ATTEMPTS = 5
export const HASH_ITERATIONS = 1000

export type LockDelay = 'immediate' | '1m' | '5m'
export const LOCK_DELAYS: { value: LockDelay; label: string; ms: number }[] = [
  { value: 'immediate', label: 'Immediately', ms: 0 },
  { value: '1m', label: '1 min', ms: 60_000 },
  { value: '5m', label: '5 min', ms: 300_000 },
]

export type Sha256 = (text: string) => Promise<string>

/** Returns an error message, or null when the PIN is acceptable (4-6 digits). */
export function validatePin(pin: string): string | null {
  if (!/^\d+$/.test(pin)) return 'Use digits only.'
  if (pin.length < PIN_MIN) return `Use at least ${PIN_MIN} digits.`
  if (pin.length > PIN_MAX) return `Use at most ${PIN_MAX} digits.`
  return null
}

export interface PinRecord {
  salt: string
  hash: string
  iterations: number
  length: number
}

/** Iterated salted SHA-256 (sha(salt:pin), then repeated over the previous digest). */
export async function hashPin(pin: string, salt: string, iterations: number, sha: Sha256): Promise<string> {
  let h = await sha(`${salt}:${pin}`)
  for (let i = 1; i < iterations; i++) h = await sha(`${h}:${salt}`)
  return h
}

export async function createPinRecord(pin: string, salt: string, sha: Sha256, iterations = HASH_ITERATIONS): Promise<PinRecord> {
  return { salt, hash: await hashPin(pin, salt, iterations, sha), iterations, length: pin.length }
}

export function safeEqual(a: string, b: string): boolean {
  if (a.length !== b.length) return false
  let diff = 0
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i)
  return diff === 0
}

export async function verifyPin(pin: string, record: PinRecord, sha: Sha256): Promise<boolean> {
  if (validatePin(pin) !== null) return false
  return safeEqual(await hashPin(pin, record.salt, record.iterations, sha), record.hash)
}

const COOLDOWNS_MS = [30_000, 60_000, 300_000, 900_000, 3_600_000]

/**
 * Cooldown that starts once the `failedTotal`-th consecutive wrong PIN was entered: none for the
 * first 5, then 30 s, 1 min, 5 min, 15 min and finally 1 h for every further wrong PIN.
 */
export function cooldownMs(failedTotal: number): number {
  if (failedTotal < FREE_ATTEMPTS) return 0
  return COOLDOWNS_MS[Math.min(failedTotal - FREE_ATTEMPTS, COOLDOWNS_MS.length - 1)]
}

/** Milliseconds still to wait; a lock-until far in the future (clock moved back) is capped. */
export function remainingCooldownMs(lockedUntil: number, now: number): number {
  const left = lockedUntil - now
  if (left <= 0) return 0
  return Math.min(left, COOLDOWNS_MS[COOLDOWNS_MS.length - 1])
}

export function attemptsLeftBeforeCooldown(failedTotal: number): number {
  return Math.max(0, FREE_ATTEMPTS - failedTotal)
}

export function formatWait(ms: number): string {
  const s = Math.ceil(ms / 1000)
  if (s < 60) return `${s}s`
  const m = Math.floor(s / 60)
  return `${m}:${String(s % 60).padStart(2, '0')}`
}

export function delayMs(delay: LockDelay): number {
  return LOCK_DELAYS.find((d) => d.value === delay)?.ms ?? 0
}

/**
 * Whether returning to the foreground must show the lock. `backgroundedAt` is null when we never
 * saw the app go to the background; a clock that moved backwards locks to be safe.
 */
export function shouldLockAfterBackground(delay: LockDelay, backgroundedAt: number | null, now: number): boolean {
  if (backgroundedAt === null) return false
  const away = now - backgroundedAt
  if (away < 0) return true
  const limit = delayMs(delay)
  return limit === 0 ? true : away >= limit
}
