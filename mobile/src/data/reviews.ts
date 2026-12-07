import type { Db } from '@/db/types'
import { addDays, nowIso, today } from '@/domain/dates'

/** A ticked topic comes back for review after 1, 7 and 30 days (ReviewService.INTERVALS). */
export const REVIEW_INTERVALS = [1, 7, 30]

export interface DueReview {
  itemId: number
  name: string
  planId: number
  planName: string
  parentName: string | null
  /** 1-based number of this review */
  review: number
  of: number
  dueOn: string
}

export async function scheduleReview(db: Db, itemId: number): Promise<void> {
  await db.run('INSERT OR REPLACE INTO item_review (item_id, stage, due_on, last_reviewed_at) VALUES (?, 0, ?, NULL)', [
    itemId,
    addDays(today(), REVIEW_INTERVALS[0]),
  ])
}

export async function cancelReview(db: Db, itemId: number): Promise<void> {
  await db.run('DELETE FROM item_review WHERE item_id = ?', [itemId])
}

export async function dueReviews(db: Db): Promise<DueReview[]> {
  const rows = await db.all<{
    item_id: number; stage: number; due_on: string; name: string; plan_id: number; plan_name: string; parent_name: string | null
  }>(
    `SELECT r.item_id, r.stage, r.due_on, i.name, i.plan_id, p.name AS plan_name,
            (SELECT pi.name FROM learning_item pi WHERE pi.id = i.parent_id) AS parent_name
     FROM item_review r
     JOIN learning_item i ON i.id = r.item_id
     JOIN learning_plan p ON p.id = i.plan_id
     WHERE p.status = 'ACTIVE' AND r.due_on <= ?
     ORDER BY r.due_on, lower(p.name), i.id`,
    [today()],
  )
  return rows.map((r) => ({
    itemId: r.item_id, name: r.name, planId: r.plan_id, planName: r.plan_name, parentName: r.parent_name,
    review: r.stage + 1, of: REVIEW_INTERVALS.length, dueOn: r.due_on,
  }))
}

/**
 * Remembered: on to the next interval, or finished after the last. Forgot: starts over at the
 * first interval (ReviewService.review).
 */
export async function reviewTopic(db: Db, itemId: number, remembered: boolean): Promise<{ finished: boolean; nextDue: string | null }> {
  return db.transaction(async () => {
    const row = await db.first<{ stage: number }>('SELECT stage FROM item_review WHERE item_id = ?', [itemId])
    if (!row) throw new Error(`No review scheduled for item ${itemId}`)
    const next = remembered ? row.stage + 1 : 0
    if (next >= REVIEW_INTERVALS.length) {
      await db.run('DELETE FROM item_review WHERE item_id = ?', [itemId])
      return { finished: true, nextDue: null }
    }
    const due = addDays(today(), REVIEW_INTERVALS[next])
    await db.run('UPDATE item_review SET stage = ?, due_on = ?, last_reviewed_at = ? WHERE item_id = ?', [next, due, nowIso(), itemId])
    return { finished: false, nextDue: due }
  })
}
