import { describe, expect, it } from 'vitest'
import { getPlanEstimate } from '../src/data/planEstimate'
import { setCompletion } from '../src/data/items'
import { saveNote } from '../src/data/notes'
import { formatDuration, summarizeEstimate } from '../src/domain/planEstimate'
import { insertItem, insertPlan } from './fixtures'
import { migratedDb } from './nodeDb'

const words = (n: number) => Array.from({ length: n }, (_, i) => `word${i}`).join(' ')

describe('formatDuration', () => {
  it('reads naturally', () => {
    expect(formatDuration(0)).toBe('1 min')
    expect(formatDuration(45)).toBe('45 min')
    expect(formatDuration(60)).toBe('1 h')
    expect(formatDuration(200)).toBe('3 h 20 min')
    expect(formatDuration(12 * 60 + 40)).toBe('12 h')
    expect(formatDuration(50 * 60)).toBe('2 d 2 h')
  })
})

describe('summarizeEstimate', () => {
  it('drops completed notes from what is left, keeps them in the total', () => {
    const s = summarizeEstimate([{ completed: false, minutes: 10 }, { completed: true, minutes: 5 }, { completed: false, minutes: 0 }])
    expect(s).toEqual({ totalMinutes: 15, leftMinutes: 10, notes: 2, notesLeft: 1 })
  })
})

describe('getPlanEstimate', () => {
  it('counts the notes of a plan and shrinks when a topic is completed', async () => {
    const db = await migratedDb()
    const planId = await insertPlan(db, 'Java')
    const m = await insertItem(db, planId, 'Basics', 'MODULE')
    const a = await insertItem(db, planId, 'A', 'TOPIC', m)
    const b = await insertItem(db, planId, 'B', 'TOPIC', m, { order: 1 })
    await insertItem(db, planId, 'No note', 'TOPIC', m, { order: 2 })
    await saveNote(db, a, words(360), 'MARKDOWN') // 2 min at 180 wpm
    await saveNote(db, b, words(900), 'MARKDOWN') // 5 min
    const before = await getPlanEstimate(db, planId)
    expect(before).toEqual({ totalMinutes: 7, leftMinutes: 7, notes: 2, notesLeft: 2 })
    await setCompletion(db, b, true)
    const after = await getPlanEstimate(db, planId)
    expect(after).toEqual({ totalMinutes: 7, leftMinutes: 2, notes: 2, notesLeft: 1 })
  })

  it('is empty for a plan without notes', async () => {
    const db = await migratedDb()
    const planId = await insertPlan(db, 'Empty')
    await insertItem(db, planId, 'T', 'TOPIC')
    expect((await getPlanEstimate(db, planId)).notes).toBe(0)
  })
})
