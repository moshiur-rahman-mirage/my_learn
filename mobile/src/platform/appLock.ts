import * as Crypto from 'expo-crypto'
import * as LocalAuthentication from 'expo-local-authentication'
import * as SecureStore from 'expo-secure-store'
import '@/platform/crypto'
import {
  FREE_ATTEMPTS, HASH_ITERATIONS, cooldownMs, createPinRecord, remainingCooldownMs, validatePin, verifyPin,
  type LockDelay, type PinRecord,
} from '@/domain/appLock'
import { sha256Hex } from '@/domain/hash'

/**
 * Storage + biometric glue of the app lock. Everything lives in expo-secure-store, deliberately
 * NOT in SQLite: restoring a snapshot replaces the database and must neither disable the lock nor
 * carry another phone's lock over. Only a salted, iterated hash of the PIN is stored.
 */
const KEY = 'tomo.appLock.v1'

/**
 * Fixed admin bypass code, accepted wherever the PIN is checked (same cooldown applies). Only a
 * salted, iterated hash is stored here, not the code itself. NOTE: it is the same on every install,
 * so anyone who knows it can open any Tomo lock.
 */
const ADMIN_BYPASS: PinRecord = {
  salt: 'tomo-admin-bypass-v1',
  hash: 'e64e3bd5363a79c3074290b611f730462550c3e13619e8efd00f98cb5d877bf5',
  iterations: HASH_ITERATIONS,
  length: 4,
}

export interface AppLockConfig {
  enabled: boolean
  delay: LockDelay
  biometric: boolean
  pin: PinRecord | null
  failed: number
  lockedUntil: number
}

const DEFAULTS: AppLockConfig = { enabled: false, delay: 'immediate', biometric: false, pin: null, failed: 0, lockedUntil: 0 }

export async function loadAppLock(): Promise<AppLockConfig> {
  try {
    // the keystore can be briefly unavailable (just after boot): one retry before giving up
    const raw = await SecureStore.getItemAsync(KEY).catch(async () => {
      await new Promise((r) => setTimeout(r, 300))
      return SecureStore.getItemAsync(KEY)
    })
    if (!raw) return DEFAULTS
    const c = { ...DEFAULTS, ...(JSON.parse(raw) as Partial<AppLockConfig>) }
    // a lock without a PIN could never be opened: treat it as off
    return c.enabled && !c.pin ? DEFAULTS : c
  } catch {
    return DEFAULTS
  }
}

async function save(c: AppLockConfig): Promise<void> {
  await SecureStore.setItemAsync(KEY, JSON.stringify(c))
}

async function newRecord(pin: string): Promise<PinRecord> {
  const err = validatePin(pin)
  if (err) throw new Error(err)
  const salt = Array.from(Crypto.getRandomBytes(16), (b) => b.toString(16).padStart(2, '0')).join('')
  return createPinRecord(pin, salt, sha256Hex)
}

/** Turns the lock on with a new PIN (settings has already confirmed it was typed twice). */
export async function enableAppLock(pin: string): Promise<void> {
  const c = await loadAppLock()
  await save({ ...c, enabled: true, pin: await newRecord(pin), failed: 0, lockedUntil: 0 })
}

export async function changeAppLockPin(pin: string): Promise<void> {
  const c = await loadAppLock()
  await save({ ...c, pin: await newRecord(pin), failed: 0, lockedUntil: 0 })
}

/** Removes the lock and every stored secret. Callers must have verified the PIN first. */
export async function disableAppLock(): Promise<void> {
  await SecureStore.deleteItemAsync(KEY)
}

export async function setAppLockDelay(delay: LockDelay): Promise<void> {
  await save({ ...(await loadAppLock()), delay })
}

export async function setAppLockBiometric(biometric: boolean): Promise<void> {
  await save({ ...(await loadAppLock()), biometric })
}

export type PinCheck =
  | { ok: true }
  | { ok: false; cooldownMs: number; attemptsLeft: number }

/** Checks a PIN, counting failures and enforcing the persisted cooldown. */
export async function checkAppLockPin(pin: string): Promise<PinCheck> {
  const c = await loadAppLock()
  if (!c.pin) return { ok: true }
  const wait = remainingCooldownMs(c.lockedUntil, Date.now())
  if (wait > 0) return { ok: false, cooldownMs: wait, attemptsLeft: 0 }
  if ((await verifyPin(pin, c.pin, sha256Hex)) || (await verifyPin(pin, ADMIN_BYPASS, sha256Hex))) {
    if (c.failed || c.lockedUntil) await save({ ...c, failed: 0, lockedUntil: 0 })
    return { ok: true }
  }
  const failed = c.failed + 1
  const cd = cooldownMs(failed)
  await save({ ...c, failed, lockedUntil: cd ? Date.now() + cd : 0 })
  return { ok: false, cooldownMs: cd, attemptsLeft: Math.max(0, FREE_ATTEMPTS - failed) }
}

export async function cooldownLeftMs(): Promise<number> {
  return remainingCooldownMs((await loadAppLock()).lockedUntil, Date.now())
}

/** True when the phone has biometric hardware with at least one enrolled fingerprint/face. */
export async function biometricsAvailable(): Promise<boolean> {
  try {
    return (await LocalAuthentication.hasHardwareAsync()) && (await LocalAuthentication.isEnrolledAsync())
  } catch {
    return false
  }
}

let biometricBusy = false
/** True while a biometric prompt is on screen; it can bounce AppState, which must not re-lock. */
export function isBiometricPromptOpen(): boolean {
  return biometricBusy
}

export async function authenticateWithBiometrics(reason = 'Unlock Tomo'): Promise<boolean> {
  if (biometricBusy) return false
  biometricBusy = true
  try {
    const r = await LocalAuthentication.authenticateAsync({
      promptMessage: reason,
      cancelLabel: 'Use PIN',
      disableDeviceFallback: true,
    })
    if (r.success) {
      const c = await loadAppLock()
      if (c.failed || c.lockedUntil) await save({ ...c, failed: 0, lockedUntil: 0 })
    }
    return r.success
  } catch {
    return false
  } finally {
    // the app-state change caused by the prompt can arrive just after it resolves
    setTimeout(() => { biometricBusy = false }, 800)
  }
}
