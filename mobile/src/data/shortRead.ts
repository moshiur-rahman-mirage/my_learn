import type { Db, SqlValue } from '@/db/types'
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
const UNREAD_IDS = `
  SELECT i.id AS item_id
  FROM learning_item i
  JOIN learning_plan p ON p.id = i.plan_id AND p.status = 'ACTIVE'
  JOIN item_note n ON n.item_id = i.id
  LEFT JOIN app_meta seen ON seen.key = ('${SEEN_PREFIX}' || i.id) AND seen.value = n.updated_at
  LEFT JOIN app_meta plan_pref ON plan_pref.key = ('${PLAN_ENABLED_PREFIX}' || p.id) AND plan_pref.value = '0'
  WHERE i.item_type = 'TOPIC'
    AND NOT EXISTS (SELECT 1 FROM learning_item child WHERE child.parent_id = i.id)
    AND seen.key IS NULL
    AND plan_pref.key IS NULL`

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

async function randomUnreadIds(db: Db, limit: number, exclude: number[]): Promise<number[]> {
  const params: SqlValue[] = [...exclude, limit]
  const notIn = exclude.length ? ` AND i.id NOT IN (${exclude.map(() => '?').join(',')})` : ''
  const rows = await db.all<{ item_id: number }>(`${UNREAD_IDS}${notIn} ORDER BY RANDOM() LIMIT ?`, params)
  return rows.map((row) => row.item_id)
}

/**
 * Picks `count` random unread notes. Items in `avoid` (the picks being replaced) are only used
 * when there aren't enough other unread notes. Only the picked notes are read and sized.
 */
export async function pickShortReads(db: Db, count: number, avoid: number[] = []): Promise<ShortReadCandidate[]> {
  // a little extra so notes that turn out to have no words can be skipped
  const want = count + 3
  let ids = await randomUnreadIds(db, want, avoid)
  if (ids.length < want && avoid.length) ids = [...ids, ...(await randomUnreadIds(db, want - ids.length, ids))]
  return (await describe(db, ids)).slice(0, count)
}

/** Random unread notes of at most `maxMinutes`, sampled from a bounded set (for reminders). */
export async function sampleShortReads(db: Db, count: number, maxMinutes: number): Promise<ShortReadCandidate[]> {
  const ids = await randomUnreadIds(db, count * 3, [])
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

/** Marks the current note revision as read, so later edits become unread again. */
export async function markShortRead(db: Db, itemId: number): Promise<void> {
  await db.run(
    `INSERT OR REPLACE INTO app_meta (key, value)
     SELECT ?, updated_at FROM item_note WHERE item_id = ?`,
    [`${SEEN_PREFIX}${itemId}`, itemId],
  )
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
