import { describe, expect, it } from 'vitest'
import { canonicalUrl, cleanTitle } from '../src/article/url'
import { reviewCard } from '../src/data/flashcards'
import { saveNote } from '../src/data/notes'
import { addQuickCard } from '../src/data/quickCards'
import { loadStats } from '../src/data/stats'
import { celebrationsBetween, snapshotOf } from '../src/domain/celebrate'
import { badgesOf, levelOf } from '../src/domain/gamification'
import { insertItem, insertPlan, T0 } from './fixtures'
import { migratedDb } from './nodeDb'

describe('small bug fixes', () => {
  it('keeps card XP after "Again"', async () => {
    const db = await migratedDb()
    const p = await insertPlan(db, 'P')
    const t = await insertItem(db, p, 'T', 'TOPIC')
    await db.run(`INSERT INTO flashcard (item_id, card_key, question, answer, position, stage, due_on, created_at)
                  VALUES (?, 'k', 'Q', 'A', 0, 0, '2020-01-01', ?)`, [t, T0])
    const id = (await db.first<{ id: number }>('SELECT id FROM flashcard'))!.id
    await reviewCard(db, id, true)
    await reviewCard(db, id, true)
    expect((await loadStats(db, 10)).totals.cardStages).toBe(2)
    await reviewCard(db, id, false)
    expect((await loadStats(db, 10)).totals.cardStages).toBe(2) // was 0
    await reviewCard(db, id, true)
    expect((await loadStats(db, 10)).totals.cardStages).toBe(3)
  })

  it('does not announce a badge again after untick and re-tick', () => {
    const earned = badgesOf({ topicsDone: 1, notes: 0, reviewStages: 0, cardStages: 0, plansFinished: 0, reads: 0, currentStreak: 0, bestStreak: 0 })
    const none = badgesOf({ topicsDone: 0, notes: 0, reviewStages: 0, cardStages: 0, plansFinished: 0, reads: 0, currentStreak: 0, bestStreak: 0 })
    const lv = levelOf(0)
    const s0 = snapshotOf(lv, none, false, '2026-12-07', null)
    const s1 = snapshotOf(lv, earned, false, '2026-12-07', s0)
    expect(celebrationsBetween(s0, s1, lv, earned, 0).length).toBeGreaterThan(0)
    const s2 = snapshotOf(lv, none, false, '2026-12-07', s1) // unticked
    const s3 = snapshotOf(lv, earned, false, '2026-12-07', s2) // ticked again
    expect(celebrationsBetween(s2, s3, lv, earned, 0)).toEqual([])
  })

  it('does not award "plan finished" for a plan imported already ticked', async () => {
    const db = await migratedDb()
    const p = await insertPlan(db, 'Imported')
    const t = await insertItem(db, p, 'T', 'TOPIC')
    await db.run('UPDATE learning_item SET is_completed = 1, completed_at = created_at WHERE id = ?', [t])
    expect((await loadStats(db, 10)).totals.plansFinished).toBe(0)
  })

  it('never cuts an emoji in half', () => {
    const title = 'a'.repeat(9) + '😀' + 'b'.repeat(10)
    const cut = cleanTitle(title, 11)
    expect(cut).toBe('a'.repeat(9) + '…')
    expect(/[\ud800-\udbff](?![\udc00-\udfff])/.test(cut)).toBe(false)
  })

  it('tells hash-routed pages apart, but not in-page anchors', () => {
    expect(canonicalUrl('https://app.example.com/#/a')).not.toBe(canonicalUrl('https://app.example.com/#/b'))
    expect(canonicalUrl('https://example.com/post#comments')).toBe(canonicalUrl('https://example.com/post'))
  })

  it('adds a quick card after a note that ends inside a code block', async () => {
    const db = await migratedDb()
    const p = await insertPlan(db, 'P')
    const t = await insertItem(db, p, 'T', 'TOPIC')
    await saveNote(db, t, 'Intro\n\n```js\nconst x = 1', 'MARKDOWN')
    expect(await addQuickCard(db, t, 'What is x?', 'One')).toBe(1)
  })
})
