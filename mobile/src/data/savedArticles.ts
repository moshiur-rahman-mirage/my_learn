import type { Db } from '@/db/types'
import { estimateReadingTime } from '@/domain/shortRead'
import type { NoteFormat } from '@/domain/types'
import { readingWpm } from './readingSpeed'
import { RuleError } from './items'
import { addLink } from './extras'
import { saveNote } from './notes'
import { createItem, createPlan, deleteItem, moveItem, updateItem } from './structure'
import { today } from '@/domain/dates'
import { buildNoteMarkdown, leadImageOf, type NoteParts } from '@/article/note'
import { hasHit, segments, toMatchQuery, type Segment } from '@/domain/search'
import { clearHighlights } from './highlights'
import { MAX_TITLE_CHARS } from '@/article/limits'
import { canonicalUrl, cleanTitle, hostOf } from '@/article/url'

/**
 * Saved articles live in an ordinary plan, so they get everything topics get: ticking them done (XP),
 * the notes reader, search, flashcards from Q:/A: lines. No schema change: the plan, one TOPIC per
 * article, its note (Markdown) and its source link (item_link) are existing tables, and all of them
 * sync to the computer like any plan.
 */
export const SAVED_PLAN_NAME = 'Saved articles'
const PLAN_KEY = 'saved_articles_plan'

/** The plan's id; created on first use. Found again by its remembered key, else by name (names are unique). */
export async function ensureSavedPlan(db: Db): Promise<number> {
  const remembered = await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [PLAN_KEY])
  if (remembered) {
    const p = await db.first<{ id: number }>('SELECT id FROM learning_plan WHERE external_id = ?', [remembered.value])
    if (p) return p.id
  }
  let plan = await db.first<{ id: number; external_id: string }>('SELECT id, external_id FROM learning_plan WHERE name = ? COLLATE NOCASE', [SAVED_PLAN_NAME])
  if (!plan) {
    const id = await createPlan(db, { name: SAVED_PLAN_NAME, description: 'Web articles saved from the Share menu. Readable offline.' }, { internal: true })
    plan = (await db.first<{ id: number; external_id: string }>('SELECT id, external_id FROM learning_plan WHERE id = ?', [id]))!
  }
  if (plan.external_id) await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [PLAN_KEY, plan.external_id])
  return plan.id
}

export interface ExistingArticle {
  itemId: number
  name: string
}

/** The saved article with this link (same page by canonical address), if any. */
export async function findSavedArticle(db: Db, url: string): Promise<ExistingArticle | null> {
  const plan = await db.first<{ id: number }>('SELECT id FROM learning_plan WHERE name = ? COLLATE NOCASE', [SAVED_PLAN_NAME])
  if (!plan) return null
  const key = canonicalUrl(url)
  const rows = await db.all<{ id: number; name: string; url: string }>(
    `SELECT i.id, i.name, l.url FROM item_link l JOIN learning_item i ON i.id = l.item_id WHERE i.plan_id = ?`, [plan.id])
  const hit = rows.find((r) => canonicalUrl(r.url) === key)
  return hit ? { itemId: hit.id, name: hit.name } : null
}

export interface SaveInput extends Omit<NoteParts, 'day'> {
  allowDuplicate?: boolean
  /** the folder to file it in (null / undefined = Unsorted) */
  folderId?: number | null
}

/** Adds the article as a topic of the Saved articles plan with its note and source link. One transaction. */
export async function saveArticle(db: Db, input: SaveInput): Promise<{ itemId: number; planId: number }> {
  const title = cleanTitle(input.title, MAX_TITLE_CHARS) || hostOf(input.url) || 'Saved article'
  return db.transaction(async () => {
    if (!input.allowDuplicate) {
      const existing = await findSavedArticle(db, input.url)
      if (existing) throw new RuleError(`Already saved as '${existing.name}'`)
    }
    const planId = await ensureSavedPlan(db)
    const day = today()
    const host = input.siteName || hostOf(input.url)
    const description = [host, input.kind === 'link' ? 'link only' : null, `saved ${day}`].filter(Boolean).join(' · ')
    if (input.folderId != null) await requireFolder(db, planId, input.folderId)
    const itemId = await createItem(db, planId, { name: title, type: 'TOPIC', parentId: input.folderId ?? null, description })
    await addLink(db, itemId, input.url, title.slice(0, 300))
    await saveNote(db, itemId, buildNoteMarkdown({ ...input, title, day }), 'MARKDOWN')
    return { itemId, planId }
  })
}

/** Deletes a saved article (topic, note and link; synced as a normal delete). */
export async function deleteSavedArticle(db: Db, itemId: number): Promise<void> {
  await deleteItem(db, itemId)
  await forgetFlags(db, [itemId])
  await clearHighlights(db, itemId)
}

// --- favourites and archive -----------------------------------------------------------------------
// Kept on this phone in app_meta (one JSON row), like the reading position: no schema change, and the
// articles themselves still sync as ordinary topics.

const FLAGS_KEY = 'saved_articles_flags'

export interface SavedFlags {
  favourites: number[]
  archived: number[]
}

export async function readFlags(db: Db): Promise<SavedFlags> {
  const row = await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [FLAGS_KEY])
  const ids = (v: unknown): number[] => (Array.isArray(v) ? v.filter((n): n is number => Number.isInteger(n) && n > 0) : [])
  try {
    const raw = row ? JSON.parse(row.value) : {}
    return { favourites: ids(raw?.fav), archived: ids(raw?.arch) }
  } catch {
    return { favourites: [], archived: [] }
  }
}

async function writeFlags(db: Db, f: SavedFlags): Promise<void> {
  const fav = [...new Set(f.favourites)]
  const arch = [...new Set(f.archived)]
  if (!fav.length && !arch.length) await db.run('DELETE FROM app_meta WHERE key = ?', [FLAGS_KEY])
  else await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [FLAGS_KEY, JSON.stringify({ fav, arch })])
}

async function forgetFlags(db: Db, ids: number[]): Promise<void> {
  const f = await readFlags(db)
  const drop = new Set(ids)
  if (!f.favourites.some((i) => drop.has(i)) && !f.archived.some((i) => drop.has(i))) return
  await writeFlags(db, { favourites: f.favourites.filter((i) => !drop.has(i)), archived: f.archived.filter((i) => !drop.has(i)) })
}

export async function setFavourite(db: Db, itemId: number, on: boolean): Promise<void> {
  await db.transaction(async () => {
    const f = await readFlags(db)
    await writeFlags(db, { ...f, favourites: on ? [...f.favourites, itemId] : f.favourites.filter((i) => i !== itemId) })
  })
}

export async function setArchived(db: Db, itemId: number, on: boolean): Promise<void> {
  await db.transaction(async () => {
    const f = await readFlags(db)
    await writeFlags(db, { ...f, archived: on ? [...f.archived, itemId] : f.archived.filter((i) => i !== itemId) })
  })
}

/** Archives every article you have finished (ticked done). Returns how many were moved. */
export async function archiveRead(db: Db): Promise<number> {
  return db.transaction(async () => {
    const planId = await savedPlanId(db)
    if (!planId) return 0
    const f = await readFlags(db)
    const have = new Set(f.archived)
    const done = (await db.all<{ id: number }>("SELECT id FROM learning_item WHERE plan_id = ? AND item_type = 'TOPIC' AND is_completed = 1", [planId])).map((r) => r.id).filter((id) => !have.has(id))
    if (done.length) await writeFlags(db, { ...f, archived: [...f.archived, ...done] })
    return done.length
  })
}

// --- folders ---------------------------------------------------------------------------------------
// A folder is a top-level MODULE of the Saved articles plan (modules are never "ticked"), an article is
// a TOPIC inside it. Articles outside any folder are "Unsorted". Same tables as any plan, so it syncs.

export const MAX_FOLDER_NAME = 80
const LAST_FOLDER_KEY = 'saved_articles_last_folder'

export interface SavedFolder {
  id: number
  name: string
  count: number
}

export interface SavedCounts {
  folders: SavedFolder[]
  unsorted: number
  /** articles that are not archived */
  total: number
  favourites: number
  archived: number
}

export interface SavedArticleRow {
  id: number
  name: string
  description: string | null
  folderId: number | null
  done: boolean
  favourite: boolean
  archived: boolean
  /** an older copy of a page that was saved again later */
  duplicate?: boolean
  /** search results: where the words were found */
  snippet?: Segment[]
}

async function requireFolder(db: Db, planId: number, folderId: number): Promise<void> {
  const f = await db.first<{ id: number }>(
    "SELECT id FROM learning_item WHERE id = ? AND plan_id = ? AND parent_id IS NULL AND item_type = 'MODULE'", [folderId, planId])
  if (!f) throw new RuleError('That folder no longer exists')
}

function folderName(raw: string): string {
  const name = raw.replace(/\s+/g, ' ').trim().slice(0, MAX_FOLDER_NAME)
  if (!name) throw new RuleError('Give the folder a name')
  return name
}

async function savedPlanId(db: Db): Promise<number | null> {
  const plan = await db.first<{ id: number }>('SELECT id FROM learning_plan WHERE name = ? COLLATE NOCASE', [SAVED_PLAN_NAME])
  return plan?.id ?? null
}

/** The folders (A to Z), how many articles each holds (archived ones are not counted), favourites and archive. */
export async function listFolders(db: Db): Promise<SavedCounts> {
  const planId = await savedPlanId(db)
  if (!planId) return { folders: [], unsorted: 0, total: 0, favourites: 0, archived: 0 }
  const flags = await readFlags(db)
  const archived = new Set(flags.archived)
  const folders = await db.all<{ id: number; name: string }>(
    "SELECT id, name FROM learning_item WHERE plan_id = ? AND parent_id IS NULL AND item_type = 'MODULE' ORDER BY lower(name)", [planId])
  const topics = await db.all<{ id: number; parent_id: number | null }>("SELECT id, parent_id FROM learning_item WHERE plan_id = ? AND item_type = 'TOPIC'", [planId])
  const counts = new Map<number, number>()
  let unsorted = 0
  let archivedCount = 0
  const existing = new Set<number>()
  for (const t of topics) {
    existing.add(t.id)
    if (archived.has(t.id)) { archivedCount++; continue }
    if (t.parent_id === null) unsorted++
    else counts.set(t.parent_id, (counts.get(t.parent_id) ?? 0) + 1)
  }
  const list = folders.map((f) => ({ id: f.id, name: f.name, count: counts.get(f.id) ?? 0 }))
  const favourites = flags.favourites.filter((i) => existing.has(i) && !archived.has(i)).length
  return { folders: list, unsorted, total: unsorted + list.reduce((n, f) => n + f.count, 0), favourites, archived: archivedCount }
}

export type ArticleScope = number | null | 'all' | 'favourites' | 'archive'

/** Articles of one folder, of Unsorted (null), of everything ('all'), your favourites or the archive; newest first. Archived articles show only in the archive. */
export async function listArticles(db: Db, where: ArticleScope): Promise<SavedArticleRow[]> {
  const planId = await savedPlanId(db)
  if (!planId) return []
  const clause = typeof where === 'number' ? 'AND i.parent_id = ?' : where === null ? 'AND i.parent_id IS NULL' : ''
  const args = typeof where === 'number' ? [planId, where] : [planId]
  const rows = await db.all<{ id: number; name: string; description: string | null; parent_id: number | null; is_completed: number }>(
    `SELECT i.id, i.name, i.description, i.parent_id, i.is_completed FROM learning_item i
     WHERE i.plan_id = ? AND i.item_type = 'TOPIC' ${clause} ORDER BY i.id DESC`, args)
  const flags = await readFlags(db)
  const fav = new Set(flags.favourites)
  const arch = new Set(flags.archived)
  const dups = await duplicateIds(db, planId)
  return rows
    .map((r) => ({ id: r.id, name: r.name, description: r.description, folderId: r.parent_id, done: r.is_completed === 1, favourite: fav.has(r.id), archived: arch.has(r.id), duplicate: dups.has(r.id) }))
    .filter((r) => (where === 'archive' ? r.archived : where === 'favourites' ? r.favourite && !r.archived : !r.archived))
}

/** Ids of older copies of pages saved more than once (same canonical link); the newest copy is kept. */
async function duplicateIds(db: Db, planId: number): Promise<Set<number>> {
  const rows = await db.all<{ id: number; url: string }>(
    "SELECT i.id, l.url FROM item_link l JOIN learning_item i ON i.id = l.item_id WHERE i.plan_id = ? AND i.item_type = 'TOPIC' ORDER BY i.id DESC", [planId])
  const seen = new Set<string>()
  const dups = new Set<number>()
  for (const r of rows) {
    const key = canonicalUrl(r.url)
    if (seen.has(key)) dups.add(r.id)
    else seen.add(key)
  }
  return dups
}

/** Deletes the older copies of articles saved twice. Returns how many were removed. */
export async function deleteDuplicates(db: Db): Promise<number> {
  const planId = await savedPlanId(db)
  if (!planId) return 0
  const ids = [...(await duplicateIds(db, planId))]
  for (const id of ids) await deleteSavedArticle(db, id)
  return ids.length
}

/**
 * Reading time in minutes, or null when there is (almost) no text. The same estimate as the reader
 * (your measured speed, code and tables weighted), so the list and the article agree.
 */
export async function getReadMinutes(db: Db, itemId: number): Promise<number | null> {
  const row = await db.first<{ content: string | null; format: NoteFormat | null }>('SELECT content, format FROM item_note WHERE item_id = ?', [itemId])
  if (!row?.content) return null
  const e = estimateReadingTime(row.content, row.format ?? 'MARKDOWN', await readingWpm(db))
  return e.wordCount < 20 ? null : Math.max(1, e.minutes)
}

/** Searches the title and the text of every saved article (archived ones too). Each word matches as a prefix; all words must match. */
export async function searchArticles(db: Db, text: string, limit = 60): Promise<SavedArticleRow[]> {
  const match = toMatchQuery(text)
  const planId = await savedPlanId(db)
  if (!match || !planId) return []
  const rows = await db.all<{ id: number; name: string; description: string | null; parent_id: number | null; is_completed: number; s_desc: string | null; s_note: string | null }>(
    `SELECT i.id, i.name, i.description, i.parent_id, i.is_completed,
            snippet(search_index, 1, char(2), char(3), '…', 12) AS s_desc,
            snippet(search_index, 2, char(2), char(3), '…', 16) AS s_note
     FROM search_index s JOIN learning_item i ON i.id = s.item_id
     WHERE i.plan_id = ? AND i.item_type = 'TOPIC' AND search_index MATCH ?
     ORDER BY bm25(search_index, 10.0, 3.0, 1.0) LIMIT ?`, [planId, match, limit])
  const flags = await readFlags(db)
  const fav = new Set(flags.favourites)
  const arch = new Set(flags.archived)
  return rows.map((r) => ({
    id: r.id, name: r.name, description: r.description, folderId: r.parent_id, done: r.is_completed === 1,
    favourite: fav.has(r.id), archived: arch.has(r.id),
    snippet: hasHit(r.s_note) ? segments(r.s_note!) : hasHit(r.s_desc) ? segments(r.s_desc!) : undefined,
  }))
}

/** The lead picture of a saved article (a data: URI) for its list thumbnail, or null. Reads only the start of the note. */
export async function getThumbnail(db: Db, itemId: number): Promise<string | null> {
  const row = await db.first<{ head: string | null }>(
    "SELECT CASE WHEN substr(content, 1, 15) = '![](data:image/' THEN substr(content, 1, instr(content, ')')) END AS head FROM item_note WHERE item_id = ?", [itemId])
  return leadImageOf(row?.head ?? null)
}

/** A new folder (names are unique, ignoring case). Returns its id; an existing folder of that name is reused. */
export async function createFolder(db: Db, rawName: string): Promise<number> {
  const name = folderName(rawName)
  return db.transaction(async () => {
    const planId = await ensureSavedPlan(db)
    const same = await db.first<{ id: number }>(
      "SELECT id FROM learning_item WHERE plan_id = ? AND parent_id IS NULL AND item_type = 'MODULE' AND name = ? COLLATE NOCASE", [planId, name])
    if (same) return same.id
    return createItem(db, planId, { name, type: 'MODULE', parentId: null })
  })
}

export async function renameFolder(db: Db, folderId: number, rawName: string): Promise<void> {
  const name = folderName(rawName)
  const f = await db.first<{ version: number; description: string | null; priority: string | null }>(
    "SELECT version, description, priority FROM learning_item WHERE id = ? AND item_type = 'MODULE'", [folderId])
  if (!f) throw new RuleError('That folder no longer exists')
  const taken = await db.first<{ id: number }>(
    `SELECT id FROM learning_item WHERE plan_id = (SELECT plan_id FROM learning_item WHERE id = ?) AND parent_id IS NULL
       AND item_type = 'MODULE' AND name = ? COLLATE NOCASE AND id <> ?`, [folderId, name, folderId])
  if (taken) throw new RuleError(`There is already a folder called “${name}”`)
  await updateItem(db, folderId, { name, type: 'MODULE', description: f.description, priority: f.priority as never, version: f.version })
}

/** Files an article into a folder (null = Unsorted). */
export async function moveArticle(db: Db, itemId: number, folderId: number | null): Promise<void> {
  const planId = await savedPlanId(db)
  if (!planId) throw new RuleError('There are no saved articles')
  if (folderId !== null) await requireFolder(db, planId, folderId)
  await moveItem(db, itemId, folderId)
}

/** Deletes a folder; its articles are kept and become Unsorted. */
export async function deleteFolder(db: Db, folderId: number): Promise<void> {
  await db.transaction(async () => {
    const planId = await savedPlanId(db)
    if (!planId) return
    await requireFolder(db, planId, folderId)
    const kids = await db.all<{ id: number }>('SELECT id FROM learning_item WHERE parent_id = ? ORDER BY display_order', [folderId])
    for (const k of kids) await moveItem(db, k.id, null)
    await deleteItem(db, folderId)
  })
}

/** The folder the last article went into, so the next save starts there (null if gone or none). */
export async function lastFolder(db: Db): Promise<number | null> {
  const r = await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [LAST_FOLDER_KEY])
  const id = r ? Number(r.value) : NaN
  if (!Number.isInteger(id) || id <= 0) return null
  const planId = await savedPlanId(db)
  if (!planId) return null
  const ok = await db.first("SELECT 1 FROM learning_item WHERE id = ? AND plan_id = ? AND parent_id IS NULL AND item_type = 'MODULE'", [id, planId])
  return ok ? id : null
}

export async function rememberFolder(db: Db, folderId: number | null): Promise<void> {
  await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [LAST_FOLDER_KEY, folderId === null ? '' : String(folderId)])
}
