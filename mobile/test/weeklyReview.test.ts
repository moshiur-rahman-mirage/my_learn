import { describe, expect, it } from 'vitest'
import { loadWeeklyReview } from '../src/data/weeklyReview'
import { buildWeeklyReview, changeLabel, minutesLabel, niceMax, weekRanges } from '../src/domain/weeklyReview'
import { addDays } from '../src/domain/dates'
import { insertItem, insertPlan } from './fixtures'
import { migratedDb } from './nodeDb'

const TODAY = '2026-12-04'
const at = (day: string, h = 12) => { const [y, m, d] = day.split('-').map(Number); return new Date(y, m - 1, d, h).toISOString() }
const MIN = 60000

describe('weekly review (pure)', () => {
  it('uses the last 7 days and the 7 before', () => {
    expect(weekRanges(TODAY)).toEqual({ thisWeek: { start: '2026-11-28', end: '2026-12-04' }, lastWeek: { start: '2026-11-21', end: '2026-11-27' } })
  })

  it('splits reading from listening and puts days in the right week', () => {
    const minutes = {
      book1: { '2026-12-04': 30 * MIN, '2026-11-27': 10 * MIN, '2026-11-20': 99 * MIN },
      aud1: { '2026-12-01': 45 * MIN, '2026-11-22': 20 * MIN },
    }
    const r = buildWeeklyReview({ today: TODAY, minutes, audioIds: new Set(['aud1']), completions: [], reviewedAt: [], savedAt: [], reads: new Map(), streak: 3 })
    expect(r.thisWeek).toMatchObject({ readMin: 30, listenMin: 45 })
    expect(r.lastWeek).toMatchObject({ readMin: 10, listenMin: 20 })
    expect(r.streak).toBe(3)
  })

  it('counts topics (not imported ticks), cards, articles, notes read and active days per week', () => {
    const r = buildWeeklyReview({
      today: TODAY, minutes: {}, audioIds: new Set(),
      completions: [
        { created_at: at('2026-10-01'), completed_at: at('2026-12-03') },
        { created_at: at('2026-10-01'), completed_at: at('2026-12-03', 15) },
        { created_at: at('2026-10-01'), completed_at: at('2026-11-25') },
        { created_at: at('2026-12-03'), completed_at: at('2026-12-03') }, // imported already ticked
      ],
      reviewedAt: [at('2026-12-04'), at('2026-12-01'), at('2026-11-22'), at('2026-11-01')],
      savedAt: [at('2026-12-02'), at('2026-11-30'), at('2026-11-10')],
      reads: new Map([['2026-12-04', 2], ['2026-11-21', 1]]),
      streak: 0,
    })
    expect(r.thisWeek).toMatchObject({ topics: 2, cards: 2, articles: 2, notesRead: 2, activeDays: 3 })
    expect(r.lastWeek).toMatchObject({ topics: 1, cards: 1, articles: 0, notesRead: 1, activeDays: 3 })
  })

  it('words changes and durations', () => {
    expect(changeLabel(5, 5)).toBe('same as last week')
    expect(changeLabel(5, 0)).toBe('new this week')
    expect(changeLabel(5, 8)).toBe('−3 vs last week')
    expect(changeLabel(9, 4)).toBe('+5 vs last week')
    expect(minutesLabel(45)).toBe('45 min')
    expect(minutesLabel(120)).toBe('2 h')
    expect(minutesLabel(135)).toBe('2 h 15 min')
  })
})

describe('weekly review (database)', () => {
  it('reads completions, reviews, saved articles and note reads from the tables', async () => {
    const db = await migratedDb()
    const now = new Date(2026, 11, 4, 18)
    const plan = await insertPlan(db, 'P')
    const a = await insertItem(db, plan, 'A', 'TOPIC')
    const b = await insertItem(db, plan, 'B', 'TOPIC')
    await db.run('UPDATE learning_item SET is_completed = 1, completed_at = ?, created_at = ? WHERE id = ?', [at('2026-12-03'), at('2026-11-01'), a])
    await db.run('UPDATE learning_item SET is_completed = 1, completed_at = ?, created_at = ? WHERE id = ?', [at('2026-11-24'), at('2026-11-01'), b])
    await db.run(`INSERT INTO flashcard (item_id, card_key, question, answer, position, stage, due_on, last_reviewed_at, created_at) VALUES (?, 'k', 'q', 'a', 0, 1, '2026-12-05', ?, ?)`, [a, at('2026-12-02'), at('2026-11-01')])
    await db.run('INSERT INTO note_read (item_id, read_on, read_at) VALUES (?, ?, ?)', [a, '2026-12-04', at('2026-12-04')])
    const saved = await insertPlan(db, 'Saved articles')
    const art = await insertItem(db, saved, 'Article', 'TOPIC')
    await db.run('UPDATE learning_item SET created_at = ? WHERE id = ?', [at('2026-12-01'), art])

    const r = await loadWeeklyReview(db, { b1: { [addDays(TODAY, -2)]: 20 * MIN } }, new Set(), 3, now)
    expect(r.thisWeek).toMatchObject({ topics: 1, cards: 1, articles: 1, notesRead: 1, readMin: 20 })
    expect(r.lastWeek).toMatchObject({ topics: 1, cards: 0, articles: 0 })
    expect(r.streak).toBeGreaterThanOrEqual(0)
  })
})

describe('chart series', () => {
  it('has 7 days per week, oldest first, with actions and minutes on the right day', () => {
    const day = (d: string, h = 12) => new Date(`${d}T${String(h).padStart(2, '0')}:00:00`).toISOString()
    const r = buildWeeklyReview({
      today: '2026-12-04',
      minutes: { b1: { '2026-12-04': 20 * 60000, '2026-11-28': 5 * 60000 } },
      audioIds: new Set(),
      completions: [{ created_at: day('2026-11-01'), completed_at: day('2026-12-04') }, { created_at: day('2026-11-01'), completed_at: day('2026-12-04', 13) }],
      reviewedAt: [day('2026-12-04'), day('2026-11-28')],
      savedAt: [],
      reads: new Map([['2026-12-03', 2]]),
      streak: 1,
    })
    expect(r.daily.map((d) => d.day)).toEqual(['2026-11-28', '2026-11-29', '2026-11-30', '2026-12-01', '2026-12-02', '2026-12-03', '2026-12-04'])
    expect(r.lastDaily).toHaveLength(7)
    expect(r.daily[6]).toEqual({ day: '2026-12-04', actions: 3, topics: 2, cards: 1, notes: 0, minutes: 20 })
    expect(r.daily[5]).toMatchObject({ actions: 2, notes: 2 })
    expect(r.daily[0]).toEqual({ day: '2026-11-28', actions: 1, topics: 0, cards: 1, notes: 0, minutes: 5 })
    expect(r.daily.reduce((a, d) => a + d.actions, 0)).toBe(r.thisWeek.topics + r.thisWeek.cards + r.thisWeek.notesRead)
  })

  it('rounds the chart axis to tidy numbers and never below the goal', () => {
    expect([0, 3, 4, 5, 12, 13, 30, 31, 61].map(niceMax)).toEqual([4, 4, 4, 8, 12, 20, 30, 40, 80])
  })
})

describe('share leftovers in the cache', () => {
  it('deletes only our old snapshot and backup copies', async () => {
    const { staleShareFiles, madeAt } = await import('../src/domain/tempFiles')
    const now = new Date(2026, 11, 6, 12, 0, 0)
    const names = [
      'Tomo-snapshot-2026-12-06-0715.tomo', // 4 h old
      'Tomo-snapshot-2026-12-06-1130.tomo', // 30 min old: may still be uploading
      'learning-tracker-phone-2026-12-05-210000.db', // yesterday
      'learning-tracker-phone-2026-12-06-113000.db', // 30 min old
      'snapshot-db.sqlite', // not ours to touch here
      'pre-restore.db', // a restore safety copy
      'picked-backup.db',
    ]
    expect(staleShareFiles(names, now)).toEqual(['Tomo-snapshot-2026-12-06-0715.tomo', 'learning-tracker-phone-2026-12-05-210000.db'])
    expect(madeAt('Tomo-snapshot-2026-12-06-0715.tomo')).toEqual(new Date(2026, 11, 6, 7, 15, 0))
    expect(madeAt('notes.txt')).toBeNull()
  })
})
