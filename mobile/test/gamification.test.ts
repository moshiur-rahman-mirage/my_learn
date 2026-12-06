import { describe, expect, it } from 'vitest'
import { reviewCard } from '../src/data/flashcards'
import { setCompletion } from '../src/data/items'
import { saveNote } from '../src/data/notes'
import { loadStats, loadYearActivity } from '../src/data/stats'
import { createItem, createPlan } from '../src/data/structure'
import { article, badgesOf, encouragement, levelOf, XP, xpOf, type LearningTotals } from '../src/domain/gamification'
import { celebrationsBetween, snapshotOf } from '../src/domain/celebrate'
import { markShortRead } from '../src/data/shortRead'
import { today } from '../src/domain/dates'
import { migratedDb } from './nodeDb'

const zero: LearningTotals = { topicsDone: 0, notes: 0, reviewStages: 0, cardStages: 0, plansFinished: 0, currentStreak: 0, bestStreak: 0 }

describe('levels and XP', () => {
  it('levels start at 0, 100, 300, 600, 1000 XP', () => {
    expect([0, 99, 100, 299, 300, 600, 1000].map((x) => levelOf(x).level)).toEqual([1, 1, 2, 2, 3, 4, 5])
    expect(levelOf(150)).toMatchObject({ level: 2, into: 50, span: 200, nextAt: 300 })
    expect(levelOf(-5).level).toBe(1)
  })

  it('weights topics, notes, reviews, cards and reads', () => {
    expect(xpOf({ ...zero, topicsDone: 2, notes: 1, reviewStages: 3, cardStages: 4 })).toBe(40 + 15 + 30 + 20)
    expect(xpOf({ ...zero, reads: 3 })).toBe(15)
  })

  it('badges know what is earned and how close the rest are', () => {
    const b = badgesOf({ ...zero, topicsDone: 5, bestStreak: 7 })
    expect(b.find((x) => x.id === 'first-step')).toMatchObject({ earned: true, progress: 1 })
    expect(b.find((x) => x.id === 'topics-10')).toMatchObject({ earned: false, progress: 0.5 })
    expect(b.find((x) => x.id === 'streak-7')!.earned).toBe(true)
    expect(b.find((x) => x.id === 'streak-30')!.earned).toBe(false)
  })

  it('says "an 11-day streak" but "a 7-day streak"', () => {
    expect([1, 7, 8, 11, 18, 80, 100, 110, 11000, 18000, 21].map(article)).toEqual(['a', 'a', 'an', 'an', 'an', 'an', 'a', 'a', 'an', 'an', 'a'])
    expect(encouragement(0, 10, 11).message).toContain('an 11-day streak')
  })

  it('encourages according to the goal and streak', () => {
    expect(encouragement(10, 10, 4).title).toBe('Goal reached!')
    expect(encouragement(3, 10, 0).message).toBe("7 more to reach today's goal.")
    expect(encouragement(0, 10, 5).title).toBe('Keep your streak')
    expect(encouragement(0, 10, 0).title).toBe('Ready to learn?')
  })
})

describe('reads as learning actions', () => {
  it('a note read to the end counts once per day towards XP, the goal, the streak and the year grid', async () => {
    const db = await migratedDb()
    const p = await createPlan(db, { name: 'P' })
    const a = await createItem(db, p, { name: 'A', type: 'TOPIC', parentId: null })
    await saveNote(db, a, 'some words to read')
    await markShortRead(db, a)
    await markShortRead(db, a) // the same note again today doesn't count twice
    const yesterday = new Date()
    yesterday.setDate(yesterday.getDate() - 1)
    await markShortRead(db, a, yesterday)

    const s = await loadStats(db, 5)
    expect(s.totals.reads).toBe(2)
    expect(s.actionsToday).toBe(1)
    expect(s.totals.currentStreak).toBe(2)
    expect(s.xp).toBe(2 * XP.read) // the note was saved with its topic, so it isn't 'written by you'
    const year = await loadYearActivity(db, new Date().getFullYear())
    expect(year.find((d) => d.day === today())?.actions).toBe(1)
  })
})

describe('celebrations', () => {
  const lvl = (xp: number) => levelOf(xp)
  it('announces nothing on first run, then level-ups, new badges and the goal once each', () => {
    const t0 = { ...zero, topicsDone: 0 }
    const t1 = { ...zero, topicsDone: 5 }
    const first = snapshotOf(lvl(0), badgesOf(t0), false, '2026-12-03', null)
    expect(celebrationsBetween(null, first, lvl(0), badgesOf(t0), 0)).toEqual([])

    const next = snapshotOf(lvl(100), badgesOf(t1), true, '2026-12-03', first)
    const found = celebrationsBetween(first, next, lvl(100), badgesOf(t1), 3)
    expect(found.map((x) => x.kind)).toEqual(['level', 'badge', 'goal'])
    expect(found[1].title).toContain('First step')
    expect(found[2].message).toContain('3 days in a row')

    // nothing new: nothing announced, and the goal stays announced for the day
    const same = snapshotOf(lvl(100), badgesOf(t1), true, '2026-12-03', next)
    expect(celebrationsBetween(next, same, lvl(100), badgesOf(t1), 3)).toEqual([])
    expect(snapshotOf(lvl(100), badgesOf(t1), false, '2026-12-04', next).goalDay).toBe('2026-12-03')
  })
})

describe('loadStats', () => {
  it('builds a day cell for every date and counts retained activity in its local year', async () => {
    const db = await migratedDb()
    const planId = await createPlan(db, { name: 'P' })
    const topicId = await createItem(db, planId, { name: 'Topic', type: 'TOPIC', parentId: null })
    const createdAt = new Date(2023, 0, 1, 12).toISOString()
    const completedAt = new Date(2024, 1, 29, 12).toISOString()
    const reviewedAt = new Date(2024, 2, 1, 12).toISOString()
    await db.run('UPDATE learning_item SET created_at = ? WHERE id = ?', [createdAt, topicId])
    await setCompletion(db, topicId, true)
    await db.run('UPDATE learning_item SET completed_at = ? WHERE id = ?', [completedAt, topicId])
    await saveNote(db, topicId, 'Q: q\nA: a')
    const card = (await db.first<{ id: number }>('SELECT id FROM flashcard WHERE item_id = ?', [topicId]))!
    await reviewCard(db, card.id, true)
    await db.run('UPDATE flashcard SET last_reviewed_at = ? WHERE id = ?', [reviewedAt, card.id])

    const leapYear = await loadYearActivity(db, 2024)
    expect(await loadYearActivity(db, 2023)).toHaveLength(365)
    expect(leapYear).toHaveLength(366)
    expect(leapYear.find((day) => day.day === '2024-02-29')?.actions).toBe(1)
    expect(leapYear.find((day) => day.day === '2024-03-01')?.actions).toBe(1)
  })

  it('counts today’s actions (ticks, cards), the week and XP; imports earn nothing', async () => {
    const db = await migratedDb()
    const p = await createPlan(db, { name: 'P' })
    const a = await createItem(db, p, { name: 'A', type: 'TOPIC', parentId: null })
    const b = await createItem(db, p, { name: 'B', type: 'TOPIC', parentId: null })
    const imported = await createItem(db, p, { name: 'Imported', type: 'TOPIC', parentId: null })
    await db.run("UPDATE learning_item SET created_at = '2020-01-01T00:00:00.000Z'")
    await setCompletion(db, a, true)
    await setCompletion(db, imported, true)
    await db.run('UPDATE learning_item SET created_at = completed_at WHERE id = ?', [imported])
    await saveNote(db, b, 'Q: q\nA: a')
    const card = (await db.first<{ id: number }>('SELECT id FROM flashcard'))!
    await reviewCard(db, card.id, true)

    const s = await loadStats(db, 5)
    expect(s.totals).toMatchObject({ topicsDone: 1, notes: 1, cardStages: 1, plansFinished: 0, currentStreak: 1 })
    expect(s.actionsToday).toBe(2) // one tick + one card
    expect(s.week).toHaveLength(7)
    expect(s.week[6].actions).toBe(2)
    expect(s.topicsWeek[6].actions).toBe(1)
    expect(s.xp).toBe(20 + 15 + 5)
    expect(s.level.level).toBe(1)
    expect(s.badges.find((x) => x.id === 'first-step')!.earned).toBe(true)
  })

  it('counts finished plans', async () => {
    const db = await migratedDb()
    const p = await createPlan(db, { name: 'P' })
    const a = await createItem(db, p, { name: 'A', type: 'TOPIC', parentId: null })
    await createPlan(db, { name: 'Empty' })
    await db.run("UPDATE learning_item SET created_at = '2020-01-01T00:00:00.000Z'")
    await setCompletion(db, a, true)
    expect((await loadStats(db, 10)).totals.plansFinished).toBe(1)
  })

  it('notes imported with their plan earn no XP; notes you write later do', async () => {
    const db = await migratedDb()
    const p = await createPlan(db, { name: 'P' })
    const imported = await createItem(db, p, { name: 'Imported', type: 'TOPIC', parentId: null })
    const mine = await createItem(db, p, { name: 'Mine', type: 'TOPIC', parentId: null })
    await saveNote(db, imported, 'came with the plan') // saved in the same instant as its topic
    await db.run("UPDATE learning_item SET created_at = '2020-01-01T00:00:00.000Z' WHERE id = ?", [mine])
    await saveNote(db, mine, 'written later')
    expect((await loadStats(db, 10)).totals.notes).toBe(1)
  })
})

describe('more badges', () => {
  it('has unique ids, four tiers, and is hard: nothing is earned from a small account', () => {
    const all = badgesOf(zero)
    expect(all.length).toBeGreaterThanOrEqual(35)
    expect(new Set(all.map((b) => b.id)).size).toBe(all.length)
    expect(new Set(all.map((b) => b.tier))).toEqual(new Set(['bronze', 'silver', 'gold', 'platinum']))
    // 313 topics, a 9-day streak: bronze and a little silver, no gold or platinum
    const you = badgesOf({ ...zero, topicsDone: 313, bestStreak: 9, notes: 40, reads: 60, cardStages: 300, reviewStages: 80 })
    expect(you.filter((b) => b.earned && (b.tier === 'gold' || b.tier === 'platinum'))).toEqual([])
  })

  it('every kind of total can earn its top badge', () => {
    const big = badgesOf({ topicsDone: 10000, notes: 1000, reviewStages: 1000, cardStages: 10000, plansFinished: 10, reads: 2500, currentStreak: 730, bestStreak: 730 })
    expect(big.every((b) => b.earned)).toBe(true)
  })

  it('locked badges say where you are and what it takes', () => {
    const b = badgesOf({ ...zero, topicsDone: 750 }).find((x) => x.id === 'topics-1000')!
    expect(b).toMatchObject({ earned: false, value: 750, target: 1000, progress: 0.75, tier: 'gold' })
  })

  it('all-rounder needs 100 of every one of topics, notes, reads and card stages', () => {
    const part = badgesOf({ ...zero, topicsDone: 100, notes: 100, reads: 100, cardStages: 50 }).find((b) => b.id === 'all-rounder')!
    expect(part).toMatchObject({ earned: false, progress: 0.5 })
    expect(badgesOf({ ...zero, topicsDone: 100, notes: 100, reads: 100, cardStages: 100 }).find((b) => b.id === 'all-rounder')!.earned).toBe(true)
  })

  it('xp and level badges follow the XP', () => {
    const b = badgesOf({ ...zero, topicsDone: 2500 }) // 50,000 XP = level 32
    expect(b.find((x) => x.id === 'xp-50000')!.earned).toBe(true)
    expect(b.find((x) => x.id === 'level-30')!.earned).toBe(true)
    expect(b.find((x) => x.id === 'level-40')!.earned).toBe(false)
    expect(b.find((x) => x.id === 'xp-100000')!.earned).toBe(false)
  })

  it('names the tier in the celebration, hardest badge first', () => {
    const before = badgesOf({ ...zero, topicsDone: 990 })
    const after = badgesOf({ ...zero, topicsDone: 1000 })
    const prev = snapshotOf(levelOf(xpOf({ ...zero, topicsDone: 990 })), before, false, '2026-12-06', null)
    const next = snapshotOf(levelOf(xpOf({ ...zero, topicsDone: 1000 })), after, false, '2026-12-06', prev)
    const found = celebrationsBetween(prev, next, levelOf(xpOf({ ...zero, topicsDone: 1000 })), after, 0).filter((c) => c.kind === 'badge')
    expect(found[0]).toMatchObject({ title: 'Gold badge: Thousand strong', tier: 'gold' })
    expect(found[0].message).toContain('Few get this far')
  })

  it('does not announce a newly added badge you already qualified for (old snapshot)', () => {
    const t = { ...zero, topicsDone: 1100 } // already past topics-1000, which did not exist before
    const old = { level: 3, badges: ['first-step', 'topics-10'], goalDay: null } // saved before `known` existed
    const next = snapshotOf(levelOf(xpOf(t)), badgesOf(t), false, '2026-12-06', old)
    const badgeNews = celebrationsBetween(old, next, levelOf(xpOf(t)), badgesOf(t), 0).filter((c) => c.kind === 'badge')
    expect(badgeNews.map((c) => c.title).join()).not.toContain('Thousand strong')
    expect(next.badges).toContain('topics-1000') // but it is recorded, so it shows as earned
  })
})
