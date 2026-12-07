import type { Db } from '@/db/types'
import { nowIso } from '@/domain/dates'
import { parseTag, type PlanTag } from '@/domain/planTags'
import { looksLikeSlug, tidyPlanName } from '@/domain/planName'
import type { ItemType, PlanStatus, Priority } from '@/domain/types'
import { RuleError, touchPlan } from './items'
import { cancelReview } from './reviews'

/**
 * Structure editing: ports of backend item/ItemService (create, update, move, reorder, delete)
 * and plan/PlanService (create, update, delete). Same rules, same messages:
 * - siblings are always numbered 0..n-1;
 * - a leaf that gains a child loses its tick (and its review);
 * - an item can't move into its own subtree, or into another plan;
 * - edits carry the version last read; a stale one is refused (StaleError).
 * Every write goes through the sync triggers, so these changes reach the desktop.
 */

/** The item or plan changed since it was read (the desktop answers 409 with the same meaning). */
export class StaleError extends Error {}

/** UUID v4 in the desktop's format (learning_item.external_id). */
const UUID_SQL = `lower(hex(randomblob(4)) || '-' || hex(randomblob(2)) || '-4' || substr(hex(randomblob(2)), 2) || '-' ||
  substr('89ab', 1 + (abs(random()) % 4), 1) || substr(hex(randomblob(2)), 2) || '-' || hex(randomblob(6)))`

export interface ItemInput {
  name: string
  type: ItemType
  description?: string | null
  priority?: Priority | null
}

function cleanName(name: string, max: number): string {
  const n = name.trim()
  if (!n) throw new RuleError('Enter a name')
  if (n.length > max) throw new RuleError(`The name is longer than ${max} characters`)
  return n
}

function blankToNull(s: string | null | undefined): string | null {
  const v = s?.trim()
  if (v && v.length > 4000) throw new RuleError('The description is longer than 4000 characters')
  return v ? v : null
}

/** Ordered sibling ids of a parent (or of the plan's roots). */
async function siblingIds(db: Db, planId: number, parentId: number | null): Promise<number[]> {
  const rows = await db.all<{ id: number }>(
    'SELECT id FROM learning_item WHERE plan_id = ? AND parent_id IS ? ORDER BY display_order, id',
    [planId, parentId],
  )
  return rows.map((r) => r.id)
}

/** Writes 0..n-1; like JPA, only rows whose position changed are updated (and their version bumped). */
async function renumber(db: Db, ids: number[]): Promise<void> {
  const now = nowIso()
  for (let i = 0; i < ids.length; i++) {
    await db.run(
      'UPDATE learning_item SET display_order = ?, version = version + 1, updated_at = ? WHERE id = ? AND display_order <> ?',
      [i, now, ids[i], i],
    )
  }
}

/** A prospective parent: must be in the plan; a ticked leaf that gains a child loses its tick. */
async function resolveParent(db: Db, parentId: number, planId: number): Promise<void> {
  const parent = await db.first<{ plan_id: number; is_completed: number }>('SELECT plan_id, is_completed FROM learning_item WHERE id = ?', [parentId])
  if (!parent) throw new RuleError('The parent item no longer exists')
  if (parent.plan_id !== planId) throw new RuleError('The parent item belongs to a different plan')
  if (parent.is_completed) {
    await db.run('UPDATE learning_item SET is_completed = 0, completed_at = NULL, version = version + 1, updated_at = ? WHERE id = ?', [nowIso(), parentId])
    await cancelReview(db, parentId)
  }
}

function resolvePosition(requested: number | null | undefined, count: number): number {
  const position = requested ?? count
  if (position < 0 || position > count) throw new RuleError(`Position ${position} is out of range (0..${count})`)
  return position
}

/** Adds an item under `parentId` (null = top level) at `position` (default: last). Returns its id. */
export async function createItem(
  db: Db,
  planId: number,
  input: ItemInput & { parentId: number | null; position?: number | null },
): Promise<number> {
  return db.transaction(async () => {
    if (!(await db.first('SELECT 1 FROM learning_plan WHERE id = ?', [planId]))) throw new RuleError('The plan no longer exists')
    const name = cleanName(input.name, 300)
    if (input.parentId !== null) await resolveParent(db, input.parentId, planId)
    const siblings = await siblingIds(db, planId, input.parentId)
    const position = resolvePosition(input.position, siblings.length)
    const now = nowIso()
    const r = await db.run(
      `INSERT INTO learning_item (external_id, plan_id, parent_id, item_type, name, description, priority, is_completed,
                                  display_order, version, created_at, updated_at)
       VALUES (${UUID_SQL}, ?, ?, ?, ?, ?, ?, 0, ?, 0, ?, ?)`,
      [planId, input.parentId, input.type, name, blankToNull(input.description), input.priority ?? null, position, now, now],
    )
    siblings.splice(position, 0, r.lastInsertRowId)
    await renumber(db, siblings)
    await touchPlan(db, planId)
    return r.lastInsertRowId
  })
}

/** Content-only edit (name, type, description, priority); `version` must be the one last read. */
export async function updateItem(db: Db, id: number, input: ItemInput & { version: number }): Promise<void> {
  await db.transaction(async () => {
    const item = await db.first<{ plan_id: number; version: number; is_completed: number }>(
      'SELECT plan_id, version, is_completed FROM learning_item WHERE id = ?', [id])
    if (!item) throw new RuleError('This item no longer exists')
    if (item.version !== input.version) throw new StaleError('This item was changed meanwhile (maybe by a sync). Reopen it and try again.')
    const name = cleanName(input.name, 300)
    const now = nowIso()
    // modules are never checkable, so turning a ticked topic into a module drops the tick
    const dropTick = input.type === 'MODULE' && item.is_completed === 1
    await db.run(
      `UPDATE learning_item SET item_type = ?, name = ?, description = ?, priority = ?, version = version + 1, updated_at = ?
       ${dropTick ? ', is_completed = 0, completed_at = NULL' : ''} WHERE id = ?`,
      [input.type, name, blankToNull(input.description), input.priority ?? null, now, id],
    )
    if (dropTick) await cancelReview(db, id)
    await touchPlan(db, item.plan_id)
  })
}

/** True when `candidate` is `id` itself or inside its subtree. */
async function isSelfOrDescendant(db: Db, id: number, candidate: number): Promise<boolean> {
  const row = await db.first(
    `WITH RECURSIVE up(id) AS (SELECT ? UNION SELECT i.parent_id FROM learning_item i JOIN up ON i.id = up.id WHERE i.parent_id IS NOT NULL)
     SELECT 1 FROM up WHERE id = ?`,
    [candidate, id],
  )
  return row !== null
}

/** Moves an item (with its subtree) under another parent of the same plan, or to the top level. */
export async function moveItem(db: Db, id: number, newParentId: number | null, position?: number | null): Promise<void> {
  await db.transaction(async () => {
    const item = await db.first<{ plan_id: number; parent_id: number | null; name: string }>(
      'SELECT plan_id, parent_id, name FROM learning_item WHERE id = ?', [id])
    if (!item) throw new RuleError('This item no longer exists')
    if (newParentId !== null) {
      if (newParentId === id) throw new RuleError('An item cannot be its own parent')
      const target = await db.first<{ name: string }>('SELECT name FROM learning_item WHERE id = ?', [newParentId])
      if (target && (await isSelfOrDescendant(db, id, newParentId))) {
        throw new RuleError(`Cannot move '${item.name}' into its own sub-item '${target.name}'`)
      }
      await resolveParent(db, newParentId, item.plan_id)
    }
    const oldSiblings = (await siblingIds(db, item.plan_id, item.parent_id)).filter((x) => x !== id)
    const same = item.parent_id === newParentId
    const newSiblings = same ? oldSiblings : await siblingIds(db, item.plan_id, newParentId)
    const pos = resolvePosition(position, newSiblings.length)
    if (!same) {
      await db.run('UPDATE learning_item SET parent_id = ?, version = version + 1, updated_at = ? WHERE id = ?', [newParentId, nowIso(), id])
      await renumber(db, oldSiblings)
    }
    newSiblings.splice(pos, 0, id)
    await renumber(db, newSiblings)
    await touchPlan(db, item.plan_id)
  })
}

/** Changes an item's position among its current siblings (0-based). */
export async function reorderItem(db: Db, id: number, position: number): Promise<void> {
  await db.transaction(async () => {
    const item = await db.first<{ plan_id: number; parent_id: number | null }>('SELECT plan_id, parent_id FROM learning_item WHERE id = ?', [id])
    if (!item) throw new RuleError('This item no longer exists')
    const siblings = (await siblingIds(db, item.plan_id, item.parent_id)).filter((x) => x !== id)
    if (position < 0 || position > siblings.length) throw new RuleError(`Position ${position} is out of range (0..${siblings.length})`)
    siblings.splice(position, 0, id)
    await renumber(db, siblings)
    await touchPlan(db, item.plan_id)
  })
}

/** Deletes an item and its whole subtree (database cascade), then closes the gap in its siblings. */
export async function deleteItem(db: Db, id: number): Promise<void> {
  await db.transaction(async () => {
    const item = await db.first<{ plan_id: number; parent_id: number | null }>('SELECT plan_id, parent_id FROM learning_item WHERE id = ?', [id])
    if (!item) return
    await db.run('DELETE FROM learning_item WHERE id = ?', [id])
    await renumber(db, await siblingIds(db, item.plan_id, item.parent_id))
    await touchPlan(db, item.plan_id)
  })
}

// --- plans ---------------------------------------------------------------------------------

export interface PlanInput {
  name: string
  description?: string | null
  targetDate?: string | null
  tag?: PlanTag | null
}

/** The hidden plan that holds saved web articles is found by this name (here and on the computer). */
const RESERVED_PLAN_NAME = 'saved articles'

async function ensureNameFree(db: Db, name: string, exceptId: number | null, internal = false): Promise<void> {
  if (!internal && name.toLowerCase() === RESERVED_PLAN_NAME) {
    const same = exceptId === null ? null : await db.first<{ name: string }>('SELECT name FROM learning_plan WHERE id = ?', [exceptId])
    if (same?.name.toLowerCase() !== RESERVED_PLAN_NAME) {
      throw new RuleError('“Saved articles” is the name of your saved web articles. Choose another name.')
    }
  }
  const taken = await db.first('SELECT 1 FROM learning_plan WHERE name = ? COLLATE NOCASE AND id IS NOT ?', [name, exceptId])
  if (taken) throw new RuleError(`A plan named '${name}' already exists`)
}

function cleanDay(day: string | null | undefined): string | null {
  if (!day) return null
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(day)
  if (!m) throw new RuleError('Enter the date as YYYY-MM-DD')
  const [y, mo, d] = [Number(m[1]), Number(m[2]), Number(m[3])]
  // a real calendar day (no 31 February; Date.parse is lenient about that) in a sensible range
  const real = new Date(Date.UTC(y, mo - 1, d))
  if (y < 1900 || real.getUTCFullYear() !== y || real.getUTCMonth() !== mo - 1 || real.getUTCDate() !== d) {
    throw new RuleError('Enter a real date as YYYY-MM-DD')
  }
  return day
}

export async function createPlan(db: Db, input: PlanInput, opts: { internal?: boolean } = {}): Promise<number> {
  return db.transaction(async () => {
    const name = cleanName(input.name, 200)
    await ensureNameFree(db, name, null, opts.internal)
    const now = nowIso()
    const r = await db.run(
      'INSERT INTO learning_plan (name, description, status, target_date, tag, version, created_at, updated_at) VALUES (?, ?, ?, ?, ?, 0, ?, ?)',
      [name, blankToNull(input.description), 'ACTIVE', cleanDay(input.targetDate), parseTag(input.tag), now, now],
    )
    return r.lastInsertRowId
  })
}

/** Full replacement of the editable plan fields; archiving is a status change. */
export async function updatePlan(db: Db, id: number, input: PlanInput & { status: PlanStatus; version: number }): Promise<void> {
  await db.transaction(async () => {
    const plan = await db.first<{ version: number }>('SELECT version FROM learning_plan WHERE id = ?', [id])
    if (!plan) throw new RuleError('This plan no longer exists')
    if (plan.version !== input.version) throw new StaleError('This plan was changed meanwhile (maybe by a sync). Reopen it and try again.')
    const name = cleanName(input.name, 200)
    await ensureNameFree(db, name, id)
    await db.run(
      `UPDATE learning_plan SET name = ?, description = ?, status = ?, target_date = ?, tag = ?, version = version + 1, updated_at = ? WHERE id = ?`,
      [name, blankToNull(input.description), input.status, cleanDay(input.targetDate), parseTag(input.tag), nowIso(), id],
    )
  })
}

/** Deletes the plan; the database cascades to all of its items, notes and schedules. */
export async function deletePlan(db: Db, id: number): Promise<void> {
  await db.transaction(async () => {
    await db.run('DELETE FROM learning_plan WHERE id = ?', [id])
  })
}

// --- helpers for the editing screens -------------------------------------------------------

/** How many items are below this one (shown before a delete). */
export async function descendantCount(db: Db, id: number): Promise<number> {
  const r = await db.first<{ n: number }>(
    `WITH RECURSIVE sub(id) AS (SELECT id FROM learning_item WHERE parent_id = ?
       UNION ALL SELECT i.id FROM learning_item i JOIN sub ON i.parent_id = sub.id)
     SELECT COUNT(*) AS n FROM sub`,
    [id],
  )
  return r?.n ?? 0
}

/** The item's 0-based position and its number of siblings (itself included), for move up/down. */
export async function siblingPosition(db: Db, id: number): Promise<{ index: number; count: number } | null> {
  const item = await db.first<{ plan_id: number; parent_id: number | null }>('SELECT plan_id, parent_id FROM learning_item WHERE id = ?', [id])
  if (!item) return null
  const ids = await siblingIds(db, item.plan_id, item.parent_id)
  return { index: ids.indexOf(id), count: ids.length }
}

export interface ParentOption {
  id: number | null
  name: string
  depth: number
}

/**
 * Where an item may move: the top level, then every item of the plan in tree order except the
 * item itself, its subtree, and its current parent.
 */
export async function moveTargets(db: Db, id: number): Promise<ParentOption[]> {
  const item = await db.first<{ plan_id: number; parent_id: number | null }>('SELECT plan_id, parent_id FROM learning_item WHERE id = ?', [id])
  if (!item) return []
  const rows = await db.all<{ id: number; parent_id: number | null; name: string }>(
    'SELECT id, parent_id, name FROM learning_item WHERE plan_id = ? ORDER BY display_order, id', [item.plan_id])
  const children = new Map<number | null, typeof rows>()
  for (const r of rows) {
    const list = children.get(r.parent_id)
    if (list) list.push(r)
    else children.set(r.parent_id, [r])
  }
  const out: ParentOption[] = item.parent_id === null ? [] : [{ id: null, name: 'Top level of the plan', depth: 0 }]
  const visit = (parent: number | null, depth: number) => {
    for (const r of children.get(parent) ?? []) {
      if (r.id === id) continue // skip the item and its whole subtree
      if (r.id !== item.parent_id) out.push({ id: r.id, name: r.name, depth })
      visit(r.id, depth + 1)
    }
  }
  visit(null, 0)
  return out
}

/**
 * Renames plans whose names look like file names ("cybersecurity-plan" → "Cybersecurity").
 * Skips a plan when the tidy name is already taken. Each rename is a normal edit, so it syncs.
 * @return how many plans were renamed
 */
export async function tidyPlanNames(db: Db): Promise<number> {
  const plans = await db.all<{ id: number; name: string; description: string | null; status: PlanStatus; target_date: string | null; tag: string | null; version: number }>(
    'SELECT id, name, description, status, target_date, tag, version FROM learning_plan')
  let renamed = 0
  for (const p of plans) {
    if (!looksLikeSlug(p.name)) continue
    const name = tidyPlanName(p.name)
    if (name === p.name) continue
    try {
      await updatePlan(db, p.id, { name, description: p.description, targetDate: p.target_date, tag: parseTag(p.tag), status: p.status, version: p.version })
      renamed++
    } catch (e) {
      if (!(e instanceof RuleError)) throw e // name taken: keep the old one
    }
  }
  return renamed
}
