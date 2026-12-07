import type { Db } from '@/db/types'
import { today } from '@/domain/dates'
import { paceOf, RECENT_DAYS } from '@/domain/pace'
import { NO_PROGRESS, progressOf } from '@/domain/progress'
import { parseTag } from '@/domain/planTags'
import type { Plan, PlanStatus, Progress } from '@/domain/types'

/** A checkable leaf: a TOPIC with no children (backend ProgressQueries.IS_LEAF_TOPIC). */
export const IS_LEAF_TOPIC = ` i.item_type = 'TOPIC' AND NOT EXISTS (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id) `

interface PlanRow {
  id: number
  external_id: string
  name: string
  description: string | null
  status: PlanStatus
  target_date: string | null
  tag: string | null
  version: number
  created_at: string
  updated_at: string
}

function toPlan(r: PlanRow, progress: Progress, completedRecently = 0): Plan {
  return {
    id: r.id,
    externalId: r.external_id,
    name: r.name,
    description: r.description,
    status: r.status,
    targetDate: r.target_date,
    tag: parseTag(r.tag),
    version: r.version,
    createdAt: r.created_at,
    updatedAt: r.updated_at,
    progress,
    pace: paceOf(r.target_date, progress, completedRecently, today()),
  }
}

/**
 * Topics completed by you in the last 28 days, per plan (imports, ticked within 5 s of being
 * created, don't count). Backend ProgressQueries.completedSinceByPlan.
 */
export async function recentCompletionsByPlan(db: Db, now: Date = new Date()): Promise<Map<number, number>> {
  const since = new Date(now.getTime() - RECENT_DAYS * 86_400_000).toISOString()
  const rows = await db.all<{ plan_id: number; n: number }>(
    `SELECT i.plan_id, COUNT(*) AS n FROM learning_item i
     WHERE i.is_completed = 1 AND i.completed_at >= ?
       AND abs(julianday(i.completed_at) - julianday(i.created_at)) * 86400 > 5 AND ${IS_LEAF_TOPIC}
     GROUP BY i.plan_id`,
    [since],
  )
  return new Map(rows.map((r) => [r.plan_id, r.n]))
}

/** Progress of every plan in one query: completed leaves / all leaves. */
export async function progressByPlan(db: Db): Promise<Map<number, Progress>> {
  const rows = await db.all<{ plan_id: number; total: number; done: number }>(
    `SELECT i.plan_id, COUNT(*) AS total, COALESCE(SUM(i.is_completed), 0) AS done
     FROM learning_item i WHERE ${IS_LEAF_TOPIC} GROUP BY i.plan_id`,
  )
  return new Map(rows.map((r) => [r.plan_id, progressOf(r.done, r.total)]))
}

/**
 * Plans by name (like the desktop list), optionally filtered by status and by a
 * case-insensitive substring of the name or description.
 */
const STUDIED_PREFIX = 'plan_studied_'

/**
 * Remembers that you studied this plan just now (read a note, ticked a topic, reviewed a card).
 * Kept in app_meta: local to this phone, never synced, and it doesn't change the plan itself.
 */
export async function markPlanStudied(db: Db, planId: number): Promise<void> {
  await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [`${STUDIED_PREFIX}${planId}`, new Date().toISOString()])
}

/** When each plan was last studied: the remembered time, else its latest completed topic. */
async function lastStudiedByPlan(db: Db): Promise<Map<number, string>> {
  const out = new Map<number, string>()
  const done = await db.all<{ plan_id: number; at: string }>(
    'SELECT plan_id, MAX(completed_at) AS at FROM learning_item WHERE is_completed = 1 AND completed_at IS NOT NULL GROUP BY plan_id',
  )
  for (const r of done) out.set(r.plan_id, r.at)
  const meta = await db.all<{ key: string; value: string }>('SELECT key, value FROM app_meta WHERE key LIKE ?', [`${STUDIED_PREFIX}%`])
  for (const r of meta) {
    const id = Number(r.key.slice(STUDIED_PREFIX.length))
    if (Number.isFinite(id) && r.value > (out.get(id) ?? '')) out.set(id, r.value)
  }
  return out
}

/**
 * Plans for the lists. `order: 'studied'` puts the plan you studied last first and moves plans that
 * are 100% done to the bottom; never-studied plans follow by name.
 */
export async function listPlans(db: Db, opts: { status?: PlanStatus | null; search?: string; order?: 'name' | 'studied' } = {}): Promise<Plan[]> {
  const needle = opts.search?.trim().toLocaleLowerCase() || null
  const all = await db.all<PlanRow>(
    `SELECT id, external_id, name, description, status, target_date, tag, version, created_at, updated_at
     FROM learning_plan
     WHERE (? IS NULL OR status = ?)
       AND name <> 'Saved articles' COLLATE NOCASE
     ORDER BY lower(name)`,
    [opts.status ?? null, opts.status ?? null],
  )
  // matched here, not with SQLite's lower(), which folds only A-Z ("физ" must find "Физика")
  const rows = needle
    ? all.filter((r) => r.name.toLocaleLowerCase().includes(needle) || (r.description ?? '').toLocaleLowerCase().includes(needle))
    : all
  const progress = await progressByPlan(db)
  const recent = await recentCompletionsByPlan(db)
  const plans = rows.map((r) => toPlan(r, progress.get(r.id) ?? NO_PROGRESS, recent.get(r.id) ?? 0))
  if (opts.order !== 'studied') return plans
  const studied = await lastStudiedByPlan(db)
  return orderByStudied(plans, studied)
}

/** Unfinished plans first, most recently studied on top; finished plans (100%) last. Pure, for tests. */
export function orderByStudied(plans: Plan[], studied: Map<number, string>): Plan[] {
  const finished = (p: Plan) => p.progress.total > 0 && p.progress.completed === p.progress.total
  return [...plans].sort((a, b) =>
    Number(finished(a)) - Number(finished(b)) ||
    (studied.get(b.id) ?? '').localeCompare(studied.get(a.id) ?? '') ||
    a.name.toLowerCase().localeCompare(b.name.toLowerCase()),
  )
}

export async function getPlan(db: Db, id: number): Promise<Plan | null> {
  const r = await db.first<PlanRow>(
    `SELECT id, external_id, name, description, status, target_date, tag, version, created_at, updated_at
     FROM learning_plan WHERE id = ?`,
    [id],
  )
  if (!r) return null
  const p = await db.first<{ total: number; done: number }>(
    `SELECT COUNT(*) AS total, COALESCE(SUM(i.is_completed), 0) AS done FROM learning_item i WHERE i.plan_id = ? AND ${IS_LEAF_TOPIC}`,
    [id],
  )
  const recent = r.target_date ? ((await recentCompletionsByPlan(db)).get(id) ?? 0) : 0
  return toPlan(r, progressOf(p?.done ?? 0, p?.total ?? 0), recent)
}

/** Overall progress across ACTIVE plans: Σcompleted / Σleaves (weighted, not an average of percentages). */
export async function overallProgress(db: Db): Promise<Progress> {
  const p = await db.first<{ total: number; done: number }>(
    `SELECT COUNT(*) AS total, COALESCE(SUM(i.is_completed), 0) AS done
     FROM learning_item i JOIN learning_plan pl ON pl.id = i.plan_id
     WHERE pl.status = 'ACTIVE' AND pl.name <> 'Saved articles' COLLATE NOCASE AND ${IS_LEAF_TOPIC}`,
  )
  return progressOf(p?.done ?? 0, p?.total ?? 0)
}
