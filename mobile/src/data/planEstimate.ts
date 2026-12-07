import type { Db } from '@/db/types'
import { EMPTY_ESTIMATE, summarizeEstimate, type PlanEstimate } from '@/domain/planEstimate'
import { estimateReadingTime } from '@/domain/shortRead'
import type { NoteFormat } from '@/domain/types'
import { readingWpm } from './readingSpeed'

const BATCH = 40

/**
 * How long the notes of a plan take to read (at your measured speed), and how much of that is still
 * ahead: completed topics drop out of "left", so it shrinks as you tick topics off. Topics without a
 * note cannot be estimated and are not counted. Notes are read in small batches so a big plan does not
 * hold the screen up.
 */
export async function getPlanEstimate(db: Db, planId: number): Promise<PlanEstimate> {
  const ids = await db.all<{ id: number; is_completed: number }>(
    // a topic with sub-topics is rarely ticked itself: its note counts as read once all of them are done
    `SELECT i.id,
            CASE WHEN i.is_completed = 1 THEN 1
                 WHEN EXISTS (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id)
                  AND NOT EXISTS (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id AND c.is_completed = 0) THEN 1
                 ELSE 0 END AS is_completed
     FROM learning_item i JOIN item_note n ON n.item_id = i.id
     WHERE i.plan_id = ? AND i.item_type = 'TOPIC'`, [planId])
  if (ids.length === 0) return EMPTY_ESTIMATE
  const wpm = await readingWpm(db)
  const done = new Map(ids.map((r) => [r.id, r.is_completed === 1]))
  const rows: { completed: boolean; minutes: number }[] = []
  for (let i = 0; i < ids.length; i += BATCH) {
    const chunk = ids.slice(i, i + BATCH).map((r) => r.id)
    const notes = await db.all<{ item_id: number; content: string; format: NoteFormat }>(
      `SELECT item_id, content, format FROM item_note WHERE item_id IN (${chunk.map(() => '?').join(',')})`, chunk)
    for (const n of notes) rows.push({ completed: done.get(n.item_id) ?? false, minutes: estimateReadingTime(n.content, n.format, wpm).minutes })
    if (i + BATCH < ids.length) await new Promise((r) => setTimeout(r, 0))
  }
  return summarizeEstimate(rows)
}
