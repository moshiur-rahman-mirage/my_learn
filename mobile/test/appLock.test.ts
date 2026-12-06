import { createHash } from 'node:crypto'
import { describe, expect, it } from 'vitest'
import {
  attemptsLeftBeforeCooldown, cooldownMs, createPinRecord, formatWait, hashPin, remainingCooldownMs,
  shouldLockAfterBackground, validatePin, verifyPin,
} from '@/domain/appLock'

const sha = async (t: string) => createHash('sha256').update(t).digest('hex')

describe('validatePin', () => {
  it('accepts 4-6 digits', () => {
    for (const p of ['1234', '12345', '123456']) expect(validatePin(p)).toBeNull()
  })
  it('rejects short, long and non-digit PINs', () => {
    expect(validatePin('123')).toMatch(/at least/)
    expect(validatePin('1234567')).toMatch(/at most/)
    expect(validatePin('12a4')).toMatch(/digits/)
    expect(validatePin('')).not.toBeNull()
  })
})

describe('hash and verify', () => {
  it('verifies the right PIN and rejects others', async () => {
    const rec = await createPinRecord('4821', 'salt1', sha, 5)
    expect(rec.hash).not.toContain('4821')
    expect(await verifyPin('4821', rec, sha)).toBe(true)
    expect(await verifyPin('4822', rec, sha)).toBe(false)
    expect(await verifyPin('abc', rec, sha)).toBe(false)
  })
  it('depends on salt and iterations', async () => {
    expect(await hashPin('1234', 'a', 3, sha)).not.toBe(await hashPin('1234', 'b', 3, sha))
    expect(await hashPin('1234', 'a', 3, sha)).not.toBe(await hashPin('1234', 'a', 4, sha))
  })
})

describe('cooldown', () => {
  it('has none for the first 5 wrong PINs, then escalates and caps', () => {
    expect([1, 4, 5, 6, 7, 8, 9, 50].map(cooldownMs)).toEqual([0, 0, 30_000, 60_000, 300_000, 900_000, 3_600_000, 3_600_000])
  })
  it('computes remaining time and attempts left', () => {
    expect(remainingCooldownMs(1000, 400)).toBe(600)
    expect(remainingCooldownMs(1000, 1000)).toBe(0)
    expect(remainingCooldownMs(1e15, 0)).toBe(3_600_000)
    expect(attemptsLeftBeforeCooldown(2)).toBe(3)
    expect(attemptsLeftBeforeCooldown(9)).toBe(0)
  })
  it('formats waits', () => {
    expect(formatWait(30_000)).toBe('30s')
    expect(formatWait(61_000)).toBe('1:01')
  })
})

describe('shouldLockAfterBackground', () => {
  it('locks immediately when configured', () => {
    expect(shouldLockAfterBackground('immediate', 1000, 1001)).toBe(true)
  })
  it('waits for the delay', () => {
    expect(shouldLockAfterBackground('1m', 0, 59_999)).toBe(false)
    expect(shouldLockAfterBackground('1m', 0, 60_000)).toBe(true)
    expect(shouldLockAfterBackground('5m', 0, 299_999)).toBe(false)
    expect(shouldLockAfterBackground('5m', 0, 300_000)).toBe(true)
  })
  it('does not lock without a background event, locks if the clock went back', () => {
    expect(shouldLockAfterBackground('immediate', null, 5)).toBe(false)
    expect(shouldLockAfterBackground('5m', 1000, 500)).toBe(true)
  })
})
