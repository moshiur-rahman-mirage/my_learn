import { addDays, formatDay } from './dates'

/**
 * The wake-up study alarm: rings at a set time, has no Stop or Snooze, and is quieted only by
 * reading for a few minutes of *active* time. If the reader seems to fall asleep it rings again.
 * Pure rules here (tested in test/wakeAlarm.test.ts); storage in data/wakeAlarm.ts, the ringing
 * in modules/tomo-alarm.
 */

export const READ_MINUTES = [3, 5, 10, 15] as const
export const RECHECK_MINUTES = [3, 5, 10] as const
export const RAMP_SECONDS = [0, 30, 60] as const
/** Rings in one morning before the alarm gives up (about half an hour with the defaults). */
export const MAX_RINGS = 6
/** How long one ring lasts untouched before it pauses until the next. */
export const RING_MS = 3 * 60_000

export interface WakeAlarmSettings {
  enabled: boolean
  hour: number
  minute: number
  /** weekdays it rings on, 0 = Sunday … 6 = Saturday */
  days: number[]
  /** plans to pick the morning's reading from; empty = any Short Read */
  planIds: number[]
  readMinutes: number
  recheckMinutes: number
  rampSeconds: number
  vibrate: boolean
  /** one morning (yyyy-MM-dd) not to ring */
  skipDate: string | null
}

export const DEFAULT_WAKE_ALARM: WakeAlarmSettings = {
  enabled: false,
  hour: 5,
  minute: 0,
  days: [0, 1, 2, 3, 4, 5, 6],
  planIds: [],
  readMinutes: 5,
  recheckMinutes: 5,
  rampSeconds: 30,
  vibrate: true,
  skipDate: null,
}

const isInt = (n: unknown, min: number, max: number): n is number => Number.isInteger(n) && (n as number) >= min && (n as number) <= max
const oneOf = (n: unknown, allowed: readonly number[], fallback: number) => (allowed.includes(n as number) ? (n as number) : fallback)

/** Reads saved settings, falling back field by field to the defaults (old or damaged values never throw). */
export function parseWakeAlarm(raw: string | null | undefined): WakeAlarmSettings {
  let v: Partial<Record<keyof WakeAlarmSettings, unknown>> = {}
  try { v = raw ? JSON.parse(raw) : {} } catch { v = {} }
  if (!v || typeof v !== 'object') v = {}
  const d = DEFAULT_WAKE_ALARM
  const days = Array.isArray(v.days) ? [...new Set(v.days.filter((x) => isInt(x, 0, 6)) as number[])].sort() : d.days
  const planIds = Array.isArray(v.planIds) ? [...new Set(v.planIds.filter((x) => isInt(x, 1, Number.MAX_SAFE_INTEGER)) as number[])] : d.planIds
  return {
    enabled: v.enabled === true,
    hour: isInt(v.hour, 0, 23) ? v.hour : d.hour,
    minute: isInt(v.minute, 0, 59) ? v.minute : d.minute,
    days,
    planIds,
    readMinutes: oneOf(v.readMinutes, READ_MINUTES, d.readMinutes),
    recheckMinutes: oneOf(v.recheckMinutes, RECHECK_MINUTES, d.recheckMinutes),
    rampSeconds: oneOf(v.rampSeconds, RAMP_SECONDS, d.rampSeconds),
    vibrate: v.vibrate !== false,
    skipDate: typeof v.skipDate === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(v.skipDate) ? v.skipDate : null,
  }
}

export function validateWakeAlarm(s: WakeAlarmSettings): void {
  if (!isInt(s.hour, 0, 23) || !isInt(s.minute, 0, 59)) throw new RangeError('The alarm time is invalid.')
  if (s.enabled && s.days.length === 0) throw new RangeError('Choose at least one day for the alarm.')
}

export const daysMask = (days: number[]): number => days.reduce((mask, d) => mask | (1 << d), 0)

/**
 * The next ring strictly after `now`, or null when off or no day is chosen. Same rule as
 * AlarmStore.nextAlarm() on the phone: the set time on a chosen weekday, skipping `skipDate`.
 */
export function nextWakeAlarm(now: Date, s: WakeAlarmSettings): Date | null {
  if (!s.enabled || s.days.length === 0) return null
  for (let i = 0; i <= 8; i++) {
    // built from the calendar day, so a DST change keeps the wall-clock time
    const at = new Date(now.getFullYear(), now.getMonth(), now.getDate() + i, s.hour, s.minute, 0, 0)
    if (at > now && s.days.includes(at.getDay()) && formatDay(at) !== s.skipDate) return at
  }
  return null
}

/** The next ring ignoring any skip: what "Skip next alarm" would skip. */
export function upcomingWakeAlarm(now: Date, s: WakeAlarmSettings): Date | null {
  return nextWakeAlarm(now, { ...s, enabled: true, skipDate: null })
}

/** A skip date already in the past means nothing: drop it. */
export function withoutStaleSkip(s: WakeAlarmSettings, now: Date): WakeAlarmSettings {
  return s.skipDate && s.skipDate < formatDay(now) ? { ...s, skipDate: null } : s
}

export function toNativeConfig(s: WakeAlarmSettings) {
  return {
    enabled: s.enabled,
    hour: s.hour,
    minute: s.minute,
    daysMask: daysMask(s.days),
    skipDate: s.skipDate,
    recheckMs: s.recheckMinutes * 60_000,
    maxRings: MAX_RINGS,
    ringMs: RING_MS,
    rampMs: s.rampSeconds * 1000,
    vibrate: s.vibrate,
  }
}

// ── Is the reader awake? ──────────────────────────────────────────────────────────────────────

export interface AwakeConfig {
  /** no scroll or tap for this long = dozed off */
  idleMs: number
  /** a "Still awake?" check every this long … */
  checkInEveryMs: number
  /** … plus up to this much at random, so it can't be anticipated */
  checkInJitterMs: number
  /** time to answer a check */
  checkInWindowMs: number
  /** a longer gap between ticks (app paused, screen off) is not counted as reading */
  maxTickGapMs: number
}

export const AWAKE: AwakeConfig = {
  idleMs: 45_000,
  checkInEveryMs: 90_000,
  checkInJitterMs: 30_000,
  checkInWindowMs: 20_000,
  maxTickGapMs: 5_000,
}

export type AsleepReason = 'idle' | 'missed-check-in' | 'left-app'

export interface AwakeState {
  /** reading time that counts towards the target */
  activeMs: number
  lastTickAt: number
  lastInteractionAt: number
  nextCheckInAt: number
  /** when the current check was shown; null = none open */
  checkInShownAt: number | null
  asleep: AsleepReason | null
}

const nextCheck = (now: number, cfg: AwakeConfig, rand: () => number) => now + cfg.checkInEveryMs + Math.floor(rand() * cfg.checkInJitterMs)

export function startAwake(now: number, activeMs = 0, cfg: AwakeConfig = AWAKE, rand: () => number = Math.random): AwakeState {
  return { activeMs, lastTickAt: now, lastInteractionAt: now, nextCheckInAt: nextCheck(now, cfg, rand), checkInShownAt: null, asleep: null }
}

/**
 * A scroll or tap. While asleep it wakes the session (the alarm's next ring is pushed back by the
 * caller). It does not answer an open check: only the check's own button does.
 */
export function interact(s: AwakeState, now: number, cfg: AwakeConfig = AWAKE, rand: () => number = Math.random): AwakeState {
  if (s.asleep) return { ...s, asleep: null, lastInteractionAt: now, lastTickAt: now, checkInShownAt: null, nextCheckInAt: nextCheck(now, cfg, rand) }
  return { ...s, lastInteractionAt: now }
}

export function answerCheckIn(s: AwakeState, now: number, cfg: AwakeConfig = AWAKE, rand: () => number = Math.random): AwakeState {
  return { ...s, asleep: null, checkInShownAt: null, lastInteractionAt: now, lastTickAt: now, nextCheckInAt: nextCheck(now, cfg, rand) }
}

/**
 * The clock while something else has the reader's attention on purpose (the emergency exit dialog):
 * no reading time is credited, and holding or typing there doesn't count as dozing off.
 */
export function pauseAwake(s: AwakeState, now: number): AwakeState {
  return { ...s, lastTickAt: now, lastInteractionAt: now }
}

/**
 * Advances the clock (call about once a second). Reading time is credited only while awake, in the
 * foreground, with no check waiting and with ticks close together.
 */
export function tick(s: AwakeState, now: number, foreground: boolean, cfg: AwakeConfig = AWAKE): AwakeState {
  if (s.asleep) return { ...s, lastTickAt: now }
  if (!foreground) return { ...s, lastTickAt: now, asleep: 'left-app' }
  let next: AwakeState = { ...s, lastTickAt: now }
  if (next.checkInShownAt === null && now >= next.nextCheckInAt) next.checkInShownAt = now
  if (next.checkInShownAt !== null) {
    if (now - next.checkInShownAt > cfg.checkInWindowMs) next = { ...next, asleep: 'missed-check-in' }
    return next
  }
  if (now - next.lastInteractionAt > cfg.idleMs) return { ...next, asleep: 'idle' }
  const gap = now - s.lastTickAt
  if (gap > 0 && gap <= cfg.maxTickGapMs) next.activeMs = s.activeMs + gap
  return next
}

/**
 * Whether a scroll looks like reading: some movement, but not a fling through the page (more than
 * `maxPerSecond` of the note per second, e.g. jumping straight to the end).
 */
export function scrollCounts(prevFraction: number, nextFraction: number, dtMs: number, maxPerSecond = 0.35): boolean {
  const moved = Math.abs(nextFraction - prevFraction)
  if (moved < 0.002) return false
  return moved / Math.max(dtMs / 1000, 0.05) <= maxPerSecond
}

// ── Emergency exit ────────────────────────────────────────────────────────────────────────────

export const EMERGENCY_HOLD_MS = 10_000

const PHRASES = [
  'I am awake and choosing to skip',
  'I choose to skip my morning reading',
  'I am awake and will study later',
  'skipping today on purpose',
]

/** A sentence to type to leave without reading; varies so it can't become muscle memory. */
export function emergencyPhrase(rand: () => number = Math.random): string {
  return PHRASES[Math.floor(rand() * PHRASES.length) % PHRASES.length]
}

/** Typed well enough: same words, ignoring case, spacing and punctuation. */
export function phraseMatches(typed: string, phrase: string): boolean {
  const norm = (t: string) => t.toLowerCase().replace(/[^a-z ]+/g, '').replace(/\s+/g, ' ').trim()
  return norm(typed) === norm(phrase)
}

// ── History ───────────────────────────────────────────────────────────────────────────────────

export type WakeOutcome = 'done' | 'skipped' | 'gave-up'

/** The last `n` days (oldest first) with how each morning went, null = no alarm that day. */
export function wakeHistory(outcomes: Map<string, WakeOutcome>, todayDay: string, n = 7): { day: string; outcome: WakeOutcome | null }[] {
  return Array.from({ length: n }, (_, i) => {
    const day = addDays(todayDay, i - (n - 1))
    return { day, outcome: outcomes.get(day) ?? null }
  })
}

export function formatClock(ms: number): string {
  const total = Math.max(0, Math.floor(ms / 1000))
  return `${Math.floor(total / 60)}:${String(total % 60).padStart(2, '0')}`
}
