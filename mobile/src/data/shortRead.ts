import type { Db, SqlValue } from '@/db/types'
import { nowIso, today } from '@/domain/dates'
import { estimateReadingTime, excerptOf, type ShortReadCandidate } from '@/domain/shortRead'
import type { NoteFormat } from '@/domain/types'
import { readingWpm } from './readingSpeed'

const SEEN_PREFIX = 'short_read_seen_'
const PLAN_ENABLED_PREFIX = 'short_read_plan_enabled_'

interface ShortReadRow {
  item_id: number
  name: string
  plan_name: string
  parent_name: string | null
  content: string
  format: NoteFormat
}

/**
 * Unread leaf-topic notes (of any length) on active plans that are included in Short Read. Only
 * ids are selected here, so SQLite never reads the (often large) note bodies while choosing.
 */
const candidateIds = (read: boolean) => `
  SELECT i.id AS item_id
  FROM learning_item i
  JOIN learning_plan p ON p.id = i.plan_id AND p.status = 'ACTIVE'
  JOIN item_note n ON n.item_id = i.id
  LEFT JOIN app_meta seen ON seen.key = ('${SEEN_PREFIX}' || i.id) AND seen.value = n.updated_at
  LEFT JOIN app_meta plan_pref ON plan_pref.key = ('${PLAN_ENABLED_PREFIX}' || p.id) AND plan_pref.value = '0'
  WHERE i.item_type = 'TOPIC'
    AND NOT EXISTS (SELECT 1 FROM learning_item child WHERE child.parent_id = i.id)
    AND seen.key IS ${read ? 'NOT NULL' : 'NULL'}
    AND plan_pref.key IS NULL`
const UNREAD_IDS = candidateIds(false)

/** Which notes a pick draws from: ones you haven't read, or ones you have. */
export type ShortReadKind = 'unread' | 'read'

/** Reads and sizes the notes of these items, keeping the given order and skipping empty notes. */
async function describe(db: Db, ids: number[]): Promise<ShortReadCandidate[]> {
  if (ids.length === 0) return []
  const rows = await db.all<ShortReadRow>(
    `SELECT i.id AS item_id, i.name, p.name AS plan_name, parent.name AS parent_name, n.content, n.format
     FROM learning_item i
     JOIN learning_plan p ON p.id = i.plan_id
     JOIN item_note n ON n.item_id = i.id
     LEFT JOIN learning_item parent ON parent.id = i.parent_id
     WHERE i.id IN (${ids.map(() => '?').join(',')})`,
    ids,
  )
  const byId = new Map(rows.map((row) => [row.item_id, row]))
  const wpm = await readingWpm(db)
  return ids.flatMap((id) => {
    const row = byId.get(id)
    if (!row) return []
    const estimate = estimateReadingTime(row.content, row.format, wpm)
    return estimate.wordCount === 0 ? [] : [{
      itemId: row.item_id,
      name: row.name,
      planName: row.plan_name,
      parentName: row.parent_name,
      excerpt: excerptOf(row.content, row.format),
      ...estimate,
    }]
  })
}

async function randomIds(db: Db, limit: number, exclude: number[], kind: ShortReadKind = 'unread'): Promise<number[]> {
  const params: SqlValue[] = [...exclude, limit]
  const notIn = exclude.length ? ` AND i.id NOT IN (${exclude.map(() => '?').join(',')})` : ''
  const rows = await db.all<{ item_id: number }>(`${candidateIds(kind === 'read')}${notIn} ORDER BY RANDOM() LIMIT ?`, params)
  return rows.map((row) => row.item_id)
}

/**
 * Picks `count` random unread notes. Items in `avoid` (the picks being replaced) are only used
 * when there aren't enough other unread notes. Only the picked notes are read and sized.
 */
export async function pickShortReads(db: Db, count: number, avoid: number[] = [], kind: ShortReadKind = 'unread'): Promise<ShortReadCandidate[]> {
  // a little extra so notes that turn out to have no words can be skipped
  const want = count + 3
  let ids = await randomIds(db, want, avoid, kind)
  if (ids.length < want && avoid.length) ids = [...ids, ...(await randomIds(db, want - ids.length, ids, kind))]
  return (await describe(db, ids)).slice(0, count)
}

/** Random unread notes of at most `maxMinutes`, sampled from a bounded set (for reminders). */
export async function sampleShortReads(db: Db, count: number, maxMinutes: number): Promise<ShortReadCandidate[]> {
  const ids = await randomIds(db, count * 3, [])
  return (await describe(db, ids)).filter((c) => c.minutes > 0 && c.minutes <= maxMinutes).slice(0, count)
}

/** Which of these items are still unread (their current note revision isn't marked read). */
export async function unreadAmong(db: Db, ids: number[]): Promise<Set<number>> {
  if (ids.length === 0) return new Set()
  const rows = await db.all<{ item_id: number }>(
    `${UNREAD_IDS} AND i.id IN (${ids.map(() => '?').join(',')})`,
    ids,
  )
  return new Set(rows.map((row) => row.item_id))
}

/**
 * Which of these items are read (current revision marked read, still on an active, included plan).
 * Not simply "not unread": a pick whose plan was archived or whose note was deleted is neither.
 */
export async function readAmong(db: Db, ids: number[]): Promise<Set<number>> {
  if (ids.length === 0) return new Set()
  const rows = await db.all<{ item_id: number }>(
    `${candidateIds(true)} AND i.id IN (${ids.map(() => '?').join(',')})`,
    ids,
  )
  return new Set(rows.map((row) => row.item_id))
}

/**
 * Marks the current note revision as read, so later edits become unread again, and logs the read
 * for today (once per note per day) so it counts towards XP, the daily goal and the streak.
 */
export async function markShortRead(db: Db, itemId: number, now: Date = new Date()): Promise<void> {
  await db.transaction(async () => {
    await db.run(
      `INSERT OR REPLACE INTO app_meta (key, value)
       SELECT ?, updated_at FROM item_note WHERE item_id = ?`,
      [`${SEEN_PREFIX}${itemId}`, itemId],
    )
    // note_read syncs to the computer (entity 'noteRead'), so reads count there too
    await db.run('INSERT OR IGNORE INTO note_read (item_id, read_on, read_at) VALUES (?, ?, ?)', [itemId, today(now), nowIso()])
  })
}

/** Notes read to the end, by local day (yyyy-MM-dd → count), optionally from a day on. */
export async function readsByDay(db: Db, from: string | null = null): Promise<Map<string, number>> {
  const rows = await db.all<{ day: string; n: number }>(
    `SELECT read_on AS day, COUNT(*) AS n FROM note_read${from ? ' WHERE read_on >= ?' : ''} GROUP BY read_on`,
    from ? [from] : [],
  )
  return new Map(rows.map((r) => [r.day, r.n]))
}

export async function isShortReadRead(db: Db, itemId: number): Promise<boolean> {
  const marker = await db.first(
    `SELECT 1 FROM item_note n JOIN app_meta m ON m.key = ? AND m.value = n.updated_at WHERE n.item_id = ?`,
    [`${SEEN_PREFIX}${itemId}`, itemId],
  )
  return marker !== null
}

/** Whether this plan can appear in Short Read suggestions; plans are included by default. */
export async function isShortReadPlanIncluded(db: Db, planId: number): Promise<boolean> {
  const preference = await db.first<{ value: string }>(
    'SELECT value FROM app_meta WHERE key = ?',
    [`${PLAN_ENABLED_PREFIX}${planId}`],
  )
  return preference?.value !== '0'
}

export async function setShortReadPlanIncluded(db: Db, planId: number, included: boolean): Promise<void> {
  await db.run(
    'INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)',
    [`${PLAN_ENABLED_PREFIX}${planId}`, included ? '1' : '0'],
  )
}

/**
 * One note for the wake-up alarm, from these plans (any status, Short Read inclusion ignored: you
 * chose them for the mornings). Unread notes first; among a random handful, a light one (at most
 * `maxMinutes`) is preferred, else the shortest. No plans, or nothing in them: any Short Read.
 */
export async function pickWakeRead(db: Db, planIds: number[], avoid: number[] = [], maxMinutes = 10): Promise<ShortReadCandidate | null> {
  if (planIds.length) {
    const notIn = avoid.length ? ` AND i.id NOT IN (${avoid.map(() => '?').join(',')})` : ''
    const rows = await db.all<{ item_id: number }>(
      `SELECT i.id AS item_id
       FROM learning_item i
       JOIN item_note n ON n.item_id = i.id
       LEFT JOIN app_meta seen ON seen.key = ('${SEEN_PREFIX}' || i.id) AND seen.value = n.updated_at
       WHERE i.plan_id IN (${planIds.map(() => '?').join(',')})
         AND i.item_type = 'TOPIC'
         AND NOT EXISTS (SELECT 1 FROM learning_item child WHERE child.parent_id = i.id)${notIn}
       ORDER BY (seen.key IS NOT NULL), RANDOM() LIMIT 12`,
      [...planIds, ...avoid],
    )
    const found = await describe(db, rows.map((r) => r.item_id))
    const light = found.find((c) => c.minutes <= maxMinutes)
    if (light) return light
    if (found.length) return [...found].sort((a, b) => a.minutes - b.minutes)[0]
  }
  const any = await pickShortReads(db, 4, avoid)
  return any.find((c) => c.minutes <= maxMinutes) ?? any[0] ?? null
}
