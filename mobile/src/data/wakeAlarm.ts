import type { Db } from '@/db/types'
import { SAVED_PLAN_NAME } from './savedArticles'
import { parseWakeAlarm, validateWakeAlarm, type WakeAlarmSettings, type WakeOutcome } from '@/domain/wakeAlarm'

/** Settings and the morning history of the wake-up alarm, in app_meta (the ringing: platform/wakeAlarm.ts). */

const SETTINGS_KEY = 'pref_wake_alarm'
const LOG_PREFIX = 'wake_alarm_log_'
const OUTCOMES: readonly WakeOutcome[] = ['done', 'skipped', 'gave-up']

export async function readWakeAlarm(db: Db): Promise<WakeAlarmSettings> {
  const row = await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [SETTINGS_KEY])
  return parseWakeAlarm(row?.value)
}

export async function saveWakeAlarm(db: Db, settings: WakeAlarmSettings): Promise<void> {
  validateWakeAlarm(settings)
  await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [SETTINGS_KEY, JSON.stringify(settings)])
}

/** How a morning went. A finished reading is never overwritten by a later "gave up" for the same day. */
export async function recordWakeOutcome(db: Db, day: string, outcome: WakeOutcome): Promise<void> {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(day) || !OUTCOMES.includes(outcome)) return
  const key = `${LOG_PREFIX}${day}`
  if (outcome !== 'done') {
    const existing = await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [key])
    if (existing?.value === 'done') return
  }
  await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [key, outcome])
}

/** Recorded mornings from `fromDay` on. */
export async function readWakeOutcomes(db: Db, fromDay: string): Promise<Map<string, WakeOutcome>> {
  const rows = await db.all<{ key: string; value: string }>(
    'SELECT key, value FROM app_meta WHERE key >= ? AND key LIKE ?',
    [`${LOG_PREFIX}${fromDay}`, `${LOG_PREFIX}%`],
  )
  return new Map(rows
    .filter((r) => OUTCOMES.includes(r.value as WakeOutcome))
    .map((r) => [r.key.slice(LOG_PREFIX.length), r.value as WakeOutcome]))
}

export interface WakePlanChoice {
  id: number
  name: string
  /** leaf topics with a note: what the alarm can offer from this plan */
  notes: number
  saved: boolean
}

/** Active plans to read from in the morning, the Saved articles plan first (light reading, usually). */
export async function wakeAlarmPlans(db: Db): Promise<WakePlanChoice[]> {
  const rows = await db.all<{ id: number; name: string; notes: number }>(
    `SELECT p.id, p.name,
       (SELECT COUNT(*) FROM learning_item i JOIN item_note n ON n.item_id = i.id
        WHERE i.plan_id = p.id AND i.item_type = 'TOPIC' AND length(trim(n.content)) > 0
          AND NOT EXISTS (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id)) AS notes
     FROM learning_plan p
     WHERE p.status = 'ACTIVE'
     ORDER BY (p.name = ? COLLATE NOCASE) DESC, lower(p.name)`,
    [SAVED_PLAN_NAME],
  )
  return rows.map((r) => ({ ...r, saved: r.name.toLowerCase() === SAVED_PLAN_NAME.toLowerCase() }))
}

/** Whether this plan is one the morning alarm reads from (chosen in the plan's ⋯ menu). */
export async function isMorningPlan(db: Db, planId: number): Promise<boolean> {
  return (await readWakeAlarm(db)).planIds.includes(planId)
}

export async function setMorningPlan(db: Db, planId: number, included: boolean): Promise<void> {
  await db.transaction(async () => {
    const s = await readWakeAlarm(db)
    const planIds = included ? [...new Set([...s.planIds, planId])] : s.planIds.filter((id) => id !== planId)
    await saveWakeAlarm(db, { ...s, planIds })
  })
}

/** The Saved articles plan's id, or null before anything was saved. */
export async function savedArticlesPlanId(db: Db): Promise<number | null> {
  const row = await db.first<{ id: number }>('SELECT id FROM learning_plan WHERE name = ? COLLATE NOCASE', [SAVED_PLAN_NAME])
  return row?.id ?? null
}
