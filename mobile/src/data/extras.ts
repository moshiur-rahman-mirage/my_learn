import type { Db } from '@/db/types'
import { addDays, nowIso, today } from '@/domain/dates'
import { RuleError, touchPlan } from './items'

/**
 * Tags, links, time spent and confidence of an item: ports of backend tag/TagService,
 * link/LinkService, timelog/TimeLogService and confidence/ConfidenceService (same limits and rules).
 */

export const MAX_TAGS_PER_ITEM = 20
export const MAX_TAG_LENGTH = 40
export const MAX_LINKS_PER_ITEM = 50
export const MAX_MINUTES = 1440
/** A rating at or below this on a completed topic brings its review forward (ConfidenceService.LOW). */
export const LOW_CONFIDENCE = 2

async function planOf(db: Db, itemId: number): Promise<number> {
  const r = await db.first<{ plan_id: number }>('SELECT plan_id FROM learning_item WHERE id = ?', [itemId])
  if (!r) throw new RuleError('This item no longer exists')
  return r.plan_id
}

// --- tags ------------------------------------------------------------------------------------

/** Trimmed, single spaces, no leading '#', unique ignoring case (first spelling wins). */
export function normalizeTags(names: string[]): string[] {
  const unique = new Map<string, string>()
  for (const raw of names) {
    let name = raw.trim().replace(/[ \t\n\x0B\f\r]+/g, ' ')
    if (name.startsWith('#')) name = name.slice(1).trim()
    if (!name) continue
    if (name.length > MAX_TAG_LENGTH) throw new RuleError(`Tag '${name.slice(0, 20)}…' is longer than ${MAX_TAG_LENGTH} characters`)
    if (!unique.has(name.toLowerCase())) unique.set(name.toLowerCase(), name)
  }
  if (unique.size > MAX_TAGS_PER_ITEM) throw new RuleError(`An item can have at most ${MAX_TAGS_PER_ITEM} tags`)
  return [...unique.values()]
}

/** Replaces an item's tags; an existing tag keeps its spelling; unused tags disappear. Returns the stored names. */
export async function setTags(db: Db, itemId: number, names: string[]): Promise<string[]> {
  return db.transaction(async () => {
    const planId = await planOf(db, itemId)
    const clean = normalizeTags(names)
    await db.run('DELETE FROM item_tag WHERE item_id = ?', [itemId])
    const stored: string[] = []
    for (const name of clean) {
      let tag = await db.first<{ id: number; name: string }>('SELECT id, name FROM tag WHERE name = ? COLLATE NOCASE', [name])
      if (!tag) tag = { id: (await db.run('INSERT INTO tag (name) VALUES (?)', [name])).lastInsertRowId, name }
      stored.push(tag.name)
      await db.run('INSERT OR IGNORE INTO item_tag (item_id, tag_id) VALUES (?, ?)', [itemId, tag.id])
    }
    await db.run('DELETE FROM tag WHERE id NOT IN (SELECT tag_id FROM item_tag)')
    await touchPlan(db, planId)
    return stored.sort((a, b) => a.localeCompare(b, undefined, { sensitivity: 'base' }))
  })
}

/** Tags in use, with how many items carry each, alphabetical. */
export async function allTags(db: Db): Promise<{ name: string; items: number }[]> {
  return db.all('SELECT t.name, COUNT(it.item_id) AS items FROM tag t JOIN item_tag it ON it.tag_id = t.id GROUP BY t.id ORDER BY lower(t.name)')
}

// --- links -----------------------------------------------------------------------------------

/** Adds https:// when missing; only http(s) links with a host (LinkService.normalizeUrl). */
export function normalizeUrl(raw: string): string {
  let url = raw.trim()
  if (!url) throw new RuleError('Enter a link')
  if (!url.includes('://')) url = 'https://' + url
  let parsed: URL
  try {
    parsed = new URL(url)
  } catch {
    throw new RuleError(`Not a valid link: ${raw}`)
  }
  if (parsed.protocol !== 'http:' && parsed.protocol !== 'https:') throw new RuleError('Only http:// and https:// links are supported')
  if (!parsed.hostname) throw new RuleError(`Not a valid link: ${raw}`)
  if (url.length > 2000) throw new RuleError('Link is too long')
  return url
}

export async function addLink(db: Db, itemId: number, url: string, title?: string | null): Promise<void> {
  await db.transaction(async () => {
    const planId = await planOf(db, itemId)
    const clean = normalizeUrl(url)
    const count = (await db.first<{ n: number }>('SELECT COUNT(*) AS n FROM item_link WHERE item_id = ?', [itemId]))?.n ?? 0
    if (count >= MAX_LINKS_PER_ITEM) throw new RuleError(`An item can have at most ${MAX_LINKS_PER_ITEM} links`)
    const t = title?.trim() || null
    await db.run('INSERT INTO item_link (item_id, url, title, display_order, created_at) VALUES (?, ?, ?, ?, ?)', [itemId, clean, t, count, nowIso()])
    await touchPlan(db, planId)
  })
}

export async function deleteLink(db: Db, linkId: number): Promise<void> {
  await db.transaction(async () => {
    const link = await db.first<{ item_id: number }>('SELECT item_id FROM item_link WHERE id = ?', [linkId])
    if (!link) return
    const planId = await planOf(db, link.item_id)
    await db.run('DELETE FROM item_link WHERE id = ?', [linkId])
    await touchPlan(db, planId)
  })
}

// --- time ------------------------------------------------------------------------------------

export interface TimeEntry {
  id: number
  minutes: number
  loggedAt: string
}

/** Logs study time; returns the new entry's id (so it can be undone). */
export async function logTime(db: Db, itemId: number, minutes: number): Promise<number> {
  if (!Number.isInteger(minutes) || minutes < 1 || minutes > MAX_MINUTES) throw new RuleError(`Minutes must be between 1 and ${MAX_MINUTES}`)
  return db.transaction(async () => {
    const planId = await planOf(db, itemId)
    const r = await db.run('INSERT INTO time_log (item_id, minutes, logged_at) VALUES (?, ?, ?)', [itemId, minutes, nowIso()])
    await touchPlan(db, planId)
    return r.lastInsertRowId
  })
}

export async function timeEntries(db: Db, itemId: number): Promise<TimeEntry[]> {
  return db.all('SELECT id, minutes, logged_at AS loggedAt FROM time_log WHERE item_id = ? ORDER BY logged_at DESC, id DESC', [itemId])
}

export async function deleteTime(db: Db, entryId: number): Promise<void> {
  await db.run('DELETE FROM time_log WHERE id = ?', [entryId])
}

// --- confidence ------------------------------------------------------------------------------

/**
 * Rates how well an item is known, 1 (shaky) to 5 (solid); null clears it. A low rating on a
 * completed topic brings its review forward to tomorrow, unless one is already due by then.
 * @return the new review day if one was scheduled
 */
export async function rateConfidence(db: Db, itemId: number, level: number | null): Promise<string | null> {
  return db.transaction(async () => {
    const item = await db.first<{ item_type: string; is_completed: number }>('SELECT item_type, is_completed FROM learning_item WHERE id = ?', [itemId])
    if (!item) throw new RuleError('This item no longer exists')
    if (level === null) {
      await db.run('DELETE FROM item_confidence WHERE item_id = ?', [itemId])
      return null
    }
    if (!Number.isInteger(level) || level < 1 || level > 5) throw new RuleError('Confidence must be between 1 and 5')
    await db.run('INSERT OR REPLACE INTO item_confidence (item_id, level, rated_at) VALUES (?, ?, ?)', [itemId, level, nowIso()])
    const leaf = !(await db.first('SELECT 1 FROM learning_item WHERE parent_id = ? LIMIT 1', [itemId]))
    if (level <= LOW_CONFIDENCE && item.is_completed === 1 && item.item_type === 'TOPIC' && leaf) {
      const tomorrow = addDays(today(), 1)
      const due = await db.first<{ due_on: string }>('SELECT due_on FROM item_review WHERE item_id = ?', [itemId])
      if (!due || due.due_on > tomorrow) {
        await db.run('INSERT OR REPLACE INTO item_review (item_id, stage, due_on, last_reviewed_at) VALUES (?, 0, ?, NULL)', [itemId, tomorrow])
        return tomorrow
      }
    }
    return null
  })
}
