import { markPlanStudied } from './plans'
import type { Db } from '@/db/types'
import { nowIso } from '@/domain/dates'
import { cancelReview, scheduleReview } from './reviews'
import { getItem } from './tree'
import type { ItemRow } from '@/domain/types'

/** A rule of the item model was broken (the desktop answers 409 Conflict). */
export class RuleError extends Error {}

/** Marks the plan as recently active (PlanService.touch); doesn't bump its version. */
export async function touchPlan(db: Db, planId: number): Promise<void> {
  await db.run('UPDATE learning_plan SET updated_at = ? WHERE id = ?', [nowIso(), planId])
}

/**
 * Ticks or unticks a topic (ItemService.setCompletion). Only a TOPIC without children can be
 * completed; ticking schedules its spaced-repetition reviews, unticking cancels them.
 */
export async function setCompletion(db: Db, itemId: number, completed: boolean): Promise<ItemRow> {
  return db.transaction(async () => {
    const item = await getItem(db, itemId)
    if (!item) throw new Error(`Item ${itemId} not found`)
    const child = await db.first('SELECT 1 FROM learning_item WHERE parent_id = ? LIMIT 1', [itemId])
    if (item.type !== 'TOPIC' || child) {
      throw new RuleError(`Only topics without sub-items can be completed; progress of '${item.name}' is calculated from its contents`)
    }
    const now = nowIso()
    if (completed && !item.completed) {
      await db.run('UPDATE learning_item SET is_completed = 1, completed_at = ?, version = version + 1, updated_at = ? WHERE id = ?', [now, now, itemId])
      await scheduleReview(db, itemId)
    } else if (!completed) {
      if (item.completed) {
        await db.run('UPDATE learning_item SET is_completed = 0, completed_at = NULL, version = version + 1, updated_at = ? WHERE id = ?', [now, itemId])
      }
      await cancelReview(db, itemId)
    }
    await touchPlan(db, item.planId)
    if (completed) await markPlanStudied(db, item.planId)
    return (await getItem(db, itemId))!
  })
}
