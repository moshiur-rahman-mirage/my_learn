import { describe, expect, it } from 'vitest'
import {
  AWAKE, DEFAULT_WAKE_ALARM, answerCheckIn, pauseAwake, daysMask, emergencyPhrase, formatClock, interact, nextWakeAlarm, parseWakeAlarm,
  phraseMatches, scrollCounts, startAwake, tick, toNativeConfig, upcomingWakeAlarm, validateWakeAlarm, wakeHistory, withoutStaleSkip,
  type AwakeState, type WakeAlarmSettings,
} from '../src/domain/wakeAlarm'
import { isMorningPlan, readWakeAlarm, readWakeOutcomes, recordWakeOutcome, saveWakeAlarm, savedArticlesPlanId, setMorningPlan, wakeAlarmPlans } from '../src/data/wakeAlarm'
import { markShortRead, pickWakeRead } from '../src/data/shortRead'
import { saveNote } from '../src/data/notes'
import { createItem, createPlan } from '../src/data/structure'
import { migratedDb } from './nodeDb'

const on = (patch: Partial<WakeAlarmSettings> = {}): WakeAlarmSettings => ({ ...DEFAULT_WAKE_ALARM, enabled: true, ...patch })
const words = (n: number) => Array(n).fill('word').join(' ')

describe('wake alarm schedule', () => {
  it('rings today at 5:00 if that is still ahead, else tomorrow', () => {
    expect(nextWakeAlarm(new Date(2026, 11, 8, 4, 59), on())).toEqual(new Date(2026, 11, 8, 5, 0))
    expect(nextWakeAlarm(new Date(2026, 11, 8, 5, 0), on())).toEqual(new Date(2026, 11, 9, 5, 0))
    expect(nextWakeAlarm(new Date(2026, 11, 8, 22, 0), on())).toEqual(new Date(2026, 11, 9, 5, 0))
  })

  it('only rings on the chosen weekdays', () => {
    // 2026-12-08 is a Tuesday; weekdays only → Friday night rolls over to Monday
    const weekdays = on({ days: [1, 2, 3, 4, 5] })
    expect(nextWakeAlarm(new Date(2026, 11, 11, 6, 0), weekdays)).toEqual(new Date(2026, 11, 14, 5, 0))
    expect(nextWakeAlarm(new Date(2026, 11, 8, 6, 0), on({ days: [2] }))).toEqual(new Date(2026, 11, 15, 5, 0))
  })

  it('is off when disabled or with no day', () => {
    expect(nextWakeAlarm(new Date(), { ...on(), enabled: false })).toBeNull()
    expect(nextWakeAlarm(new Date(), on({ days: [] }))).toBeNull()
  })

  it('skips just the one chosen morning', () => {
    const now = new Date(2026, 11, 8, 21, 0)
    const s = on({ skipDate: '2026-12-09' })
    expect(nextWakeAlarm(now, s)).toEqual(new Date(2026, 11, 10, 5, 0))
    expect(upcomingWakeAlarm(now, s)).toEqual(new Date(2026, 11, 9, 5, 0))
    // with a single weekday chosen, skipping it moves to the same weekday a week later
    expect(nextWakeAlarm(now, on({ days: [3], skipDate: '2026-12-09' }))).toEqual(new Date(2026, 11, 16, 5, 0))
    expect(withoutStaleSkip(s, new Date(2026, 11, 10, 6, 0)).skipDate).toBeNull()
    expect(withoutStaleSkip(s, now)).toBe(s)
  })

  it('keeps the wall-clock time across a DST change', () => {
    const at = nextWakeAlarm(new Date(2026, 2, 28, 22, 0), on({ hour: 5, minute: 30 }))!
    expect([at.getHours(), at.getMinutes()]).toEqual([5, 30])
  })

  it('maps settings to the native schedule', () => {
    expect(daysMask([0, 6])).toBe(0b1000001)
    expect(toNativeConfig(on({ recheckMinutes: 3, rampSeconds: 0 }))).toMatchObject({ daysMask: 0x7f, recheckMs: 180_000, rampMs: 0, maxRings: 6 })
  })

  it('reads damaged settings back as defaults, field by field', () => {
    expect(parseWakeAlarm(null)).toEqual(DEFAULT_WAKE_ALARM)
    expect(parseWakeAlarm('not json')).toEqual(DEFAULT_WAKE_ALARM)
    const s = parseWakeAlarm(JSON.stringify({ enabled: true, hour: 30, minute: 15, days: [1, 1, 9, 3], readMinutes: 7, planIds: [4, -1, 'x'], skipDate: 'soon' }))
    expect(s).toMatchObject({ enabled: true, hour: 5, minute: 15, days: [1, 3], readMinutes: 5, planIds: [4], skipDate: null })
    expect(() => validateWakeAlarm(on({ days: [] }))).toThrow(RangeError)
    expect(() => validateWakeAlarm({ ...on(), hour: 24 })).toThrow(RangeError)
  })
})

describe('awake detection', () => {
  const t0 = 1_000_000
  const fixed = () => 0 // check-ins exactly every 90 s
  const run = (s: AwakeState, from: number, to: number, opts: { tapEvery?: number; foreground?: boolean } = {}) => {
    let st = s
    for (let t = from + 1000; t <= to; t += 1000) {
      if (opts.tapEvery && (t - from) % opts.tapEvery === 0) st = interact(st, t)
      st = tick(st, t, opts.foreground ?? true)
    }
    return st
  }

  it('credits time while the reader keeps scrolling', () => {
    const s = run(startAwake(t0, 0, AWAKE, fixed), t0, t0 + 60_000, { tapEvery: 10_000 })
    expect(s.asleep).toBeNull()
    expect(s.activeMs).toBe(60_000)
  })

  it('falls asleep after 45 s without a scroll or tap, and stops crediting', () => {
    const s = run(startAwake(t0, 0, AWAKE, fixed), t0, t0 + 60_000)
    expect(s.asleep).toBe('idle')
    expect(s.activeMs).toBe(45_000)
  })

  it('opens a check every 90 s; an answer goes on, silence is sleep', () => {
    let s = run(startAwake(t0, 0, AWAKE, fixed), t0, t0 + 90_000, { tapEvery: 10_000 })
    expect(s.checkInShownAt).toBe(t0 + 90_000)
    // scrolling does not answer the check, and time stops counting while it waits
    const credited = s.activeMs
    s = run(s, t0 + 90_000, t0 + 100_000, { tapEvery: 2_000 })
    expect(s.activeMs).toBe(credited)
    const answered = answerCheckIn(s, t0 + 100_000, AWAKE, fixed)
    expect(answered.checkInShownAt).toBeNull()
    expect(answered.nextCheckInAt).toBe(t0 + 190_000)
    // (a tap after that would wake it again: the app covers the page then, so only a deliberate tap can)
    const missed = run(s, t0 + 100_000, t0 + 111_000, { tapEvery: 2_000 })
    expect(missed.asleep).toBe('missed-check-in')
  })

  it('leaving the app is sleep; a tap wakes it and the time read is kept', () => {
    let s = run(startAwake(t0, 30_000, AWAKE, fixed), t0, t0 + 5_000, { tapEvery: 1_000 })
    s = tick(s, t0 + 6_000, false)
    expect(s.asleep).toBe('left-app')
    s = tick(s, t0 + 600_000, true)
    expect(s.activeMs).toBe(35_000)
    s = interact(s, t0 + 600_000)
    expect(s.asleep).toBeNull()
    s = tick(s, t0 + 601_000, true)
    expect(s.activeMs).toBe(36_000)
  })

  it('does not count a long gap between ticks (app paused) as reading', () => {
    let s = startAwake(t0, 0, AWAKE, fixed)
    s = interact(s, t0 + 20_000)
    s = tick(s, t0 + 20_000, true)
    expect(s.activeMs).toBe(0)
  })

  it('holds still while the emergency dialog is open: no credit, no dozing off', () => {
    let s = startAwake(t0, 10_000, AWAKE, fixed)
    // two minutes of holding and typing in the dialog
    for (let t = t0 + 1000; t <= t0 + 120_000; t += 1000) s = pauseAwake(s, t)
    expect(s.activeMs).toBe(10_000)
    expect(s.asleep).toBeNull()
    // back to reading: the idle clock starts from when the dialog closed
    s = tick(s, t0 + 121_000, true)
    expect(s.asleep).toBeNull()
  })

  it('counts reading-speed scrolls, not flings to the end', () => {
    expect(scrollCounts(0.1, 0.12, 1000)).toBe(true)
    expect(scrollCounts(0.1, 1, 300)).toBe(false)
    expect(scrollCounts(0.5, 0.5005, 1000)).toBe(false)
  })
})

describe('emergency exit and history', () => {
  it('needs the shown sentence, forgiving case and punctuation', () => {
    const phrase = emergencyPhrase(() => 0)
    expect(phraseMatches('  i am AWAKE and choosing to skip. ', phrase)).toBe(true)
    expect(phraseMatches('i am awake', phrase)).toBe(false)
  })

  it('lists the last week oldest first', () => {
    const h = wakeHistory(new Map([['2026-12-08', 'done'], ['2026-12-06', 'gave-up']]), '2026-12-08')
    expect(h).toHaveLength(7)
    expect(h[0]).toEqual({ day: '2026-12-02', outcome: null })
    expect(h[4].outcome).toBe('gave-up')
    expect(h[6].outcome).toBe('done')
    expect(formatClock(305_400)).toBe('5:05')
  })

  it('stores settings and outcomes; a finished morning is never downgraded', async () => {
    const db = await migratedDb()
    expect(await readWakeAlarm(db)).toEqual(DEFAULT_WAKE_ALARM)
    await saveWakeAlarm(db, on({ hour: 6, planIds: [3] }))
    expect(await readWakeAlarm(db)).toMatchObject({ enabled: true, hour: 6, planIds: [3] })
    await expect(saveWakeAlarm(db, on({ days: [] }))).rejects.toThrow(RangeError)

    await recordWakeOutcome(db, '2026-12-07', 'skipped')
    await recordWakeOutcome(db, '2026-12-08', 'done')
    await recordWakeOutcome(db, '2026-12-08', 'gave-up')
    await recordWakeOutcome(db, 'bad', 'done')
    expect(await readWakeOutcomes(db, '2026-12-01')).toEqual(new Map([['2026-12-07', 'skipped'], ['2026-12-08', 'done']]))
    expect(await readWakeOutcomes(db, '2026-12-08')).toEqual(new Map([['2026-12-08', 'done']]))
  })
})

describe('morning reading pick', () => {
  it('reads from the chosen plans, unread and light first, and falls back to any Short Read', async () => {
    const db = await migratedDb()
    const light = await createPlan(db, { name: 'Light' })
    const heavy = await createPlan(db, { name: 'Heavy' })
    const short1 = await createItem(db, light, { name: 'Short one', type: 'TOPIC', parentId: null })
    const long1 = await createItem(db, light, { name: 'Long one', type: 'TOPIC', parentId: null })
    const other = await createItem(db, heavy, { name: 'Other', type: 'TOPIC', parentId: null })
    await saveNote(db, short1, words(300))
    await saveNote(db, long1, words(5000))
    await saveNote(db, other, words(200))

    const choices = await wakeAlarmPlans(db)
    expect(choices.map((p) => [p.name, p.notes])).toEqual([['Heavy', 1], ['Light', 2]])

    expect((await pickWakeRead(db, [light], [], 10))?.itemId).toBe(short1)
    // only a long note left: the shortest is offered rather than nothing
    expect((await pickWakeRead(db, [light], [short1], 10))?.itemId).toBe(long1)
    // read notes come after unread ones
    await markShortRead(db, short1)
    expect((await pickWakeRead(db, [light], [], 60))?.itemId).toBe(long1)
    // nothing chosen, or nothing left in the chosen plans: any Short Read
    expect((await pickWakeRead(db, [], [], 10))?.itemId).toBe(other)
    expect((await pickWakeRead(db, [light], [short1, long1], 10))?.itemId).toBe(other)
  })
})

describe('morning plans, chosen in each plan menu', () => {
  it('adds and removes one plan without touching the rest of the settings', async () => {
    const db = await migratedDb()
    const a = await createPlan(db, { name: 'A' })
    const b = await createPlan(db, { name: 'B' })
    await saveWakeAlarm(db, on({ hour: 6 }))
    await setMorningPlan(db, a, true)
    await setMorningPlan(db, b, true)
    await setMorningPlan(db, a, true)
    expect((await readWakeAlarm(db)).planIds).toEqual([a, b])
    await setMorningPlan(db, a, false)
    expect(await isMorningPlan(db, a)).toBe(false)
    expect(await isMorningPlan(db, b)).toBe(true)
    expect(await readWakeAlarm(db)).toMatchObject({ enabled: true, hour: 6, planIds: [b] })
    expect(await savedArticlesPlanId(db)).toBeNull()
  })
})
