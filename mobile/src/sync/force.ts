import type { Db } from '@/db/types'
import { applyServerChanges, type ApplyOutcome } from './apply'
import { readSnapshot } from './snapshots'
import type { Change, Entity, ForcedPlan } from './protocol'

/**
 * "Send this plan" (docs/SYNC_PROTOCOL.md §8): a whole plan pushed to the other side, which then
 * holds exactly that copy, whatever the row timestamps say.
 *
 * Analogy: normal sync swaps logbook pages and the newest entry wins, row by row. A send is a
 * photocopy of the whole chapter: the receiver tears out its own chapter and pastes the copy in.
 */

/** app_meta: plan keys waiting to be sent to the computer with the next sync (JSON array) */
const TO_SEND = 'sync_force_send'
/** app_meta: ids of plans received from the computer and already applied (JSON array, newest last) */
const APPLIED = 'sync_force_applied'
const APPLIED_KEEP = 100

async function readList(db: Db, key: string): Promise<string[]> {
  const v = (await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [key]))?.value
  if (!v) return []
  try {
    const list: unknown = JSON.parse(v)
    return Array.isArray(list) ? list.filter((x): x is string => typeof x === 'string') : []
  } catch {
    return []
  }
}

async function writeList(db: Db, key: string, list: string[]): Promise<void> {
  if (list.length === 0) await db.run('DELETE FROM app_meta WHERE key = ?', [key])
  else await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [key, JSON.stringify(list)])
}

// --- phone → computer ----------------------------------------------------------------------------

/** Queues the plan to be sent with the next sync (it replaces the computer's copy). */
export async function requestPlanSend(db: Db, planKey: string): Promise<void> {
  const list = await readList(db, TO_SEND)
  if (!list.includes(planKey)) await writeList(db, TO_SEND, [...list, planKey])
}

export async function pendingPlanSends(db: Db): Promise<string[]> {
  return readList(db, TO_SEND)
}

export async function clearPlanSends(db: Db, planKeys: string[]): Promise<void> {
  await writeList(db, TO_SEND, (await readList(db, TO_SEND)).filter((k) => !planKeys.includes(k)))
}

/** The plan and every synced row of it, as one copy; null when the plan is gone. */
export async function planCopy(db: Db, planKey: string, requestedAt: string): Promise<ForcedPlan | null> {
  const plan = await db.first<{ name: string }>('SELECT name FROM learning_plan WHERE external_id = ?', [planKey])
  if (!plan) return null
  const changes: Change[] = []
  for (const [entity, key] of await rowKeys(db, planKey, true)) {
    const data = await readSnapshot(db, entity, key)
    if (data) changes.push({ entity, key, changedAt: requestedAt, deleted: false, data })
  }
  return { planKey, planName: plan.name, requestedAt, changes }
}

// --- computer → phone ----------------------------------------------------------------------------

export async function wasApplied(db: Db, id: string): Promise<boolean> {
  return (await readList(db, APPLIED)).includes(id)
}

export async function markApplied(db: Db, id: string): Promise<void> {
  const list = (await readList(db, APPLIED)).filter((x) => x !== id)
  await writeList(db, APPLIED, [...list, id].slice(-APPLIED_KEEP))
}

/**
 * Makes this phone's copy of the plan identical to the received one: every row of the copy is
 * written, and rows the copy lacks are deleted (flashcards come and go with their notes).
 * Runs inside the caller's transaction.
 */
export async function applyForcedPlan(db: Db, f: ForcedPlan): Promise<ApplyOutcome> {
  if (!f.changes.some((c) => c.entity === 'plan' && c.key === f.planKey && !c.deleted)) {
    return { applied: 0, skipped: [{ entity: 'plan', key: f.planKey, reason: 'INVALID' }] } // would wipe the plan
  }
  const rows = f.changes.filter((c) => !c.deleted)
  const keep = new Set(rows.map((c) => `${c.entity}\u0000${c.key}`))
  const deletions: Change[] = (await rowKeys(db, f.planKey, false))
    .filter(([entity, key]) => !keep.has(`${entity}\u0000${key}`))
    .map(([entity, key]) => ({ entity, key, changedAt: f.requestedAt, deleted: true, data: null }))
  return applyServerChanges(db, [...rows, ...deletions], 0, true)
}

// --- rows of a plan ------------------------------------------------------------------------------

/** Every synced row of the plan as (entity, key): the plan, items parents first, then the rest. */
async function rowKeys(db: Db, planKey: string, withFlashcards: boolean): Promise<[Entity, string][]> {
  const plan = await db.first<{ id: number }>('SELECT id FROM learning_plan WHERE external_id = ?', [planKey])
  if (!plan) return []
  const out: [Entity, string][] = [['plan', planKey]]
  const add = async (entity: Entity, sql: string) => {
    for (const r of await db.all<{ k: string | null }>(sql, [plan.id])) if (r.k) out.push([entity, r.k])
  }
  await add('item', `WITH RECURSIVE t(id, depth) AS (
      SELECT id, 0 FROM learning_item WHERE plan_id = ? AND parent_id IS NULL
      UNION ALL SELECT i.id, t.depth + 1 FROM learning_item i JOIN t ON i.parent_id = t.id)
    SELECT i.external_id AS k FROM t JOIN learning_item i ON i.id = t.id ORDER BY t.depth, i.display_order`)
  await add('note', 'SELECT i.external_id AS k FROM item_note n JOIN learning_item i ON i.id = n.item_id WHERE i.plan_id = ?')
  await add('link', 'SELECT l.external_id AS k FROM item_link l JOIN learning_item i ON i.id = l.item_id WHERE i.plan_id = ?')
  await add('timeLog', 'SELECT t.external_id AS k FROM time_log t JOIN learning_item i ON i.id = t.item_id WHERE i.plan_id = ?')
  await add('itemTag', `SELECT i.external_id || '|' || lower(t.name) AS k FROM item_tag it
    JOIN learning_item i ON i.id = it.item_id JOIN tag t ON t.id = it.tag_id WHERE i.plan_id = ?`)
  await add('review', 'SELECT i.external_id AS k FROM item_review r JOIN learning_item i ON i.id = r.item_id WHERE i.plan_id = ?')
  await add('confidence', 'SELECT i.external_id AS k FROM item_confidence c JOIN learning_item i ON i.id = c.item_id WHERE i.plan_id = ?')
  await add('noteRead', "SELECT i.external_id || '|' || r.read_on AS k FROM note_read r JOIN learning_item i ON i.id = r.item_id WHERE i.plan_id = ?")
  if (withFlashcards) {
    await add('flashcard', "SELECT i.external_id || '|' || f.card_key AS k FROM flashcard f JOIN learning_item i ON i.id = f.item_id WHERE i.plan_id = ?")
  }
  return out
}
