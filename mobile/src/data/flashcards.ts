import type { Db } from '@/db/types'
import { addDays, nowIso, today } from '@/domain/dates'
import { CARD_INTERVALS, cardsOf } from '@/domain/flashcards'
import type { NoteFormat } from '@/domain/types'
import { markPlanStudied } from './plans'

export interface DueCard {
  id: number
  itemId: number
  cardKey: string
  itemName: string
  planId: number
  planName: string
  question: string
  answer: string
  format: NoteFormat
  stage: number
  dueOn: string
  /** never reviewed yet (set by studyBatch) */
  isNew?: boolean
}

export interface FlashcardPlan {
  id: number
  name: string
  /** cards you've reviewed before that are due again today or earlier */
  due: number
  /** cards never reviewed yet */
  fresh: number
}

export const FLASHCARD_BATCH_SIZE = 15

const RETIRED_CARDS_KEY = 'retired_flashcards'
/** Card levels gained before a card was forgotten ("Again"), so lifetime XP never goes down. */
export const CARD_LEVELS_BANKED_KEY = 'card_levels_banked'

function retiredKey(itemId: number, cardKey: string): string {
  return `${itemId}:${cardKey}`
}

async function readRetiredCards(db: Db): Promise<string[]> {
  const row = await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [RETIRED_CARDS_KEY])
  if (!row) return []
  const value: unknown = JSON.parse(row.value)
  if (!Array.isArray(value) || value.some((entry) => typeof entry !== 'string')) {
    throw new Error('Retired flashcard data is invalid.')
  }
  return value
}

/**
 * Cards due again today (reviewed before, due today or earlier) in active plans, without the ones
 * set to "don't show again": the number Home shows must match what the Flashcards tab offers.
 */
export async function countDueCards(db: Db, day: string): Promise<number> {
  const rows = await db.all<{ item_id: number; card_key: string }>(
    `SELECT f.item_id, f.card_key FROM flashcard f JOIN learning_item i ON i.id = f.item_id JOIN learning_plan p ON p.id = i.plan_id
     WHERE p.status = 'ACTIVE' AND f.last_reviewed_at IS NOT NULL AND f.due_on <= ?`,
    [day],
  )
  if (!rows.length) return 0
  const retired = new Set(await readRetiredCards(db))
  return rows.filter((r) => !retired.has(retiredKey(r.item_id, r.card_key))).length
}

/**
 * Active plans with something to study: cards due again (reviewed before, due today or earlier)
 * or never-reviewed cards. Plans with the most due cards come first, so the queue that is slipping
 * is the one that opens.
 */
export async function flashcardPlans(db: Db): Promise<FlashcardPlan[]> {
  const rows = await db.all<{ id: number; name: string; item_id: number; card_key: string; due: number }>(
    `SELECT p.id, p.name, i.id AS item_id, f.card_key,
            CASE WHEN f.last_reviewed_at IS NOT NULL THEN 1 ELSE 0 END AS due
     FROM learning_plan p
     JOIN learning_item i ON i.plan_id = p.id
     JOIN flashcard f ON f.item_id = i.id
     WHERE p.status = 'ACTIVE' AND (f.last_reviewed_at IS NULL OR f.due_on <= ?)`,
    [today()],
  )
  const retired = new Set(await readRetiredCards(db))
  const plans = new Map<number, FlashcardPlan>()
  for (const row of rows) {
    if (retired.has(retiredKey(row.item_id, row.card_key))) continue
    const plan = plans.get(row.id) ?? { id: row.id, name: row.name, due: 0, fresh: 0 }
    if (row.due) plan.due++
    else plan.fresh++
    plans.set(row.id, plan)
  }
  return Array.from(plans.values()).sort((a, b) => b.due - a.due || a.name.toLowerCase().localeCompare(b.name.toLowerCase()))
}

/**
 * Re-derives an item's cards from its note: new questions become cards due today, edited answers
 * keep their schedule (matched by card key), removed questions are deleted (FlashcardService.syncFromNote).
 */
export async function syncCardsFromNote(db: Db, itemId: number, content: string | null, format: NoteFormat): Promise<number> {
  const cards = content == null ? [] : await cardsOf(content, format)
  const existing = new Map(
    (await db.all<{ id: number; card_key: string }>('SELECT id, card_key FROM flashcard WHERE item_id = ?', [itemId])).map((r) => [r.card_key, r.id]),
  )
  const keep = new Set<string>()
  const now = nowIso()
  const day = today()
  for (let i = 0; i < cards.length; i++) {
    const card = cards[i]
    keep.add(card.key)
    const id = existing.get(card.key)
    if (id === undefined) {
      await db.run(
        `INSERT INTO flashcard (item_id, card_key, question, answer, position, stage, due_on, created_at)
         VALUES (?, ?, ?, ?, ?, 0, ?, ?)`,
        [itemId, card.key, card.question, card.answer, i, day, now],
      )
    } else {
      await db.run('UPDATE flashcard SET question = ?, answer = ?, position = ? WHERE id = ?', [card.question, card.answer, i, id])
    }
  }
  for (const [key, id] of existing) {
    if (!keep.has(key)) await db.run('DELETE FROM flashcard WHERE id = ?', [id])
  }
  return cards.length
}

/** Bump when the card parser's output changes (like the backend's NoteIndexes.INDEX_VERSION). */
export const CARD_INDEX_VERSION = 2
const CARD_INDEX_KEY = 'card_index_version'

/**
 * Re-derives every note's cards once after the card parser changed. Runs at startup, before any
 * screen or sync, in one transaction (so it can never interleave with a sync batch). Schedules are
 * kept: cards are matched by key, and no schedule column is touched, so nothing is logged for sync.
 * Returns whether a rebuild ran.
 */
export async function reindexCardsIfStale(db: Db): Promise<boolean> {
  const row = await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [CARD_INDEX_KEY])
  if (row && Number(row.value) >= CARD_INDEX_VERSION) return false
  await db.transaction(async () => {
    const notes = await db.all<{ item_id: number; content: string | null; format: NoteFormat }>('SELECT item_id, content, format FROM item_note')
    for (const n of notes) await syncCardsFromNote(db, n.item_id, n.content, n.format)
    await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [CARD_INDEX_KEY, String(CARD_INDEX_VERSION)])
  })
  return true
}

/** Cards due today or earlier in active plans (optionally one plan), in study order. */
export async function dueCards(db: Db, planId: number | null = null): Promise<DueCard[]> {
  const rows = await db.all<{
    id: number; item_id: number; card_key: string; question: string; answer: string; stage: number; due_on: string
    item_name: string; plan_id: number; plan_name: string; format: NoteFormat
  }>(
    `SELECT f.id, f.item_id, f.card_key, f.question, f.answer, f.stage, f.due_on,
            i.name AS item_name, i.plan_id, p.name AS plan_name, COALESCE(n.format, 'MARKDOWN') AS format
     FROM flashcard f
     JOIN learning_item i ON i.id = f.item_id
     JOIN learning_plan p ON p.id = i.plan_id
     LEFT JOIN item_note n ON n.item_id = f.item_id
     WHERE p.status = 'ACTIVE' AND f.due_on <= ? AND (? IS NULL OR i.plan_id = ?)
     ORDER BY f.due_on, i.plan_id, i.display_order, f.item_id, f.position`,
    [today(), planId, planId],
  )
  const retired = new Set(await readRetiredCards(db))
  return rows.filter((row) => !retired.has(retiredKey(row.item_id, row.card_key))).map((r) => ({
    id: r.id, itemId: r.item_id, cardKey: r.card_key, itemName: r.item_name, planId: r.plan_id, planName: r.plan_name,
    question: r.question, answer: r.answer, format: r.format, stage: r.stage, dueOn: r.due_on,
  }))
}

/**
 * One study batch from an active plan: cards due again come first (most overdue first), and any room
 * left is filled with a random pick of never-reviewed cards. Spaced repetition only works if the
 * cards you've already seen come back when they're due.
 */
export async function studyBatch(db: Db, planId: number, size = FLASHCARD_BATCH_SIZE): Promise<DueCard[]> {
  const rows = await db.all<{
    id: number; item_id: number; card_key: string; question: string; answer: string; stage: number; due_on: string
    item_name: string; plan_id: number; plan_name: string; format: NoteFormat; reviewed: number
  }>(
    `SELECT f.id, f.item_id, f.card_key, f.question, f.answer, f.stage, f.due_on,
            i.name AS item_name, i.plan_id, p.name AS plan_name, COALESCE(n.format, 'MARKDOWN') AS format,
            CASE WHEN f.last_reviewed_at IS NOT NULL THEN 1 ELSE 0 END AS reviewed
     FROM flashcard f
     JOIN learning_item i ON i.id = f.item_id
     JOIN learning_plan p ON p.id = i.plan_id
     LEFT JOIN item_note n ON n.item_id = f.item_id
     WHERE p.status = 'ACTIVE' AND i.plan_id = ? AND (f.last_reviewed_at IS NULL OR f.due_on <= ?)`,
    [planId, today()],
  )
  const retired = new Set(await readRetiredCards(db))
  const live = rows.filter((row) => !retired.has(retiredKey(row.item_id, row.card_key)))
  const shuffle = <T,>(list: T[]): T[] => {
    for (let i = list.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1))
      ;[list[i], list[j]] = [list[j], list[i]]
    }
    return list
  }
  // due cards: most overdue first, shuffled within a day so the order doesn't become a cue
  const due = shuffle(live.filter((r) => r.reviewed)).sort((a, b) => a.due_on.localeCompare(b.due_on))
  const fresh = shuffle(live.filter((r) => !r.reviewed))
  return [...due, ...fresh].slice(0, size).map((r) => ({
    id: r.id, itemId: r.item_id, cardKey: r.card_key, itemName: r.item_name, planId: r.plan_id, planName: r.plan_name,
    question: r.question, answer: r.answer, format: r.format, stage: r.stage, dueOn: r.due_on, isNew: !r.reviewed,
  }))
}

/** Permanently excludes this note-derived card from the review queue on this phone. */
export async function retireCard(db: Db, cardId: number): Promise<void> {
  await db.transaction(async () => {
    const card = await db.first<{ item_id: number; card_key: string }>(
      'SELECT item_id, card_key FROM flashcard WHERE id = ?',
      [cardId],
    )
    if (!card) throw new Error(`Flashcard ${cardId} not found`)
    const retired = await readRetiredCards(db)
    const key = retiredKey(card.item_id, card.card_key)
    if (!retired.includes(key)) retired.push(key)
    await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [RETIRED_CARDS_KEY, JSON.stringify(retired)])
  })
}

export async function cardCounts(db: Db, planId: number): Promise<{ total: number; due: number }> {
  const r = await db.first<{ total: number; due: number }>(
    `SELECT COUNT(*) AS total, COALESCE(SUM(CASE WHEN f.due_on <= ? THEN 1 ELSE 0 END), 0) AS due
     FROM flashcard f JOIN learning_item i ON i.id = f.item_id WHERE i.plan_id = ?`,
    [today(), planId],
  )
  return { total: r?.total ?? 0, due: r?.due ?? 0 }
}

/**
 * Remembered: the card comes back after the next interval (1, 3, 7, 14, 30, 60, 120 days, then
 * every 120). Forgot: back to stage 0 and due again today (FlashcardService.review).
 */
export async function reviewCard(db: Db, cardId: number, remembered: boolean): Promise<{ stage: number; nextDue: string }> {
  return db.transaction(async () => {
    const row = await db.first<{ stage: number }>('SELECT stage FROM flashcard WHERE id = ?', [cardId])
    if (!row) throw new Error(`Flashcard ${cardId} not found`)
    const next = remembered ? row.stage + 1 : 0
    // levels earned stay earned: forgetting a card resets its schedule, not the XP it gave
    if (!remembered && row.stage > 0) {
      await db.run(
        `INSERT INTO app_meta (key, value) VALUES ('${CARD_LEVELS_BANKED_KEY}', ?)
         ON CONFLICT(key) DO UPDATE SET value = CAST(value AS INTEGER) + excluded.value`, [String(row.stage)])
    }
    const due = remembered ? addDays(today(), CARD_INTERVALS[Math.min(row.stage, CARD_INTERVALS.length - 1)]) : today()
    await db.run('UPDATE flashcard SET stage = ?, due_on = ?, last_reviewed_at = ? WHERE id = ?', [next, due, nowIso(), cardId])
    const plan = await db.first<{ plan_id: number }>('SELECT i.plan_id FROM flashcard f JOIN learning_item i ON i.id = f.item_id WHERE f.id = ?', [cardId])
    if (plan) await markPlanStudied(db, plan.plan_id)
    return { stage: next, nextDue: due }
  })
}
