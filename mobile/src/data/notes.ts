import type { Db } from '@/db/types'
import { nowIso } from '@/domain/dates'
import { syncCardsFromNote } from './flashcards'
import { collapseJavaSpaces, htmlToLines, htmlToPlainText, javaIsBlank, javaStrip, wikiKey } from '@/domain/text'
import type { ItemType, NoteFormat } from '@/domain/types'

export interface Note {
  itemId: number
  content: string | null
  format: NoteFormat | null
  updatedAt: string | null
}

export interface Backlink {
  itemId: number
  name: string
  type: ItemType
}

const LINK = /\[\[([^[\]\n|]{1,200})(?:\|[^[\]\n]{0,200})?]]/g
export const MAX_LINKS_PER_NOTE = 500

export async function getNote(db: Db, itemId: number): Promise<Note> {
  const n = await db.first<{ content: string; format: NoteFormat; updated_at: string }>(
    'SELECT content, format, updated_at FROM item_note WHERE item_id = ?',
    [itemId],
  )
  return n ? { itemId, content: n.content, format: n.format, updatedAt: n.updated_at } : { itemId, content: null, format: null, updatedAt: null }
}

/** An empty note is deleted rather than stored (NoteService.isEmpty). */
export function isEmptyNote(content: string | null | undefined, format: NoteFormat): boolean {
  if (content == null || javaIsBlank(content)) return true
  if (format === 'MARKDOWN') return false
  if (/<(hr|img)\b/i.test(content)) return false
  return javaIsBlank(content.replace(/<[^>]*>/g, '').replaceAll('&nbsp;', ' '))
}

/**
 * Saves a note (an empty one deletes it) and re-derives everything that comes from it: the
 * search text, flashcards and [[link]] references, in one transaction (NoteService.save).
 */
export async function saveNote(db: Db, itemId: number, content: string | null, format: NoteFormat = 'MARKDOWN'): Promise<Note> {
  return db.transaction(async () => {
    const item = await db.first<{ id: number }>('SELECT id FROM learning_item WHERE id = ?', [itemId])
    if (!item) throw new Error(`Item ${itemId} not found`)
    if (isEmptyNote(content, format)) {
      await db.run('DELETE FROM item_note WHERE item_id = ?', [itemId])
      await deriveFromNote(db, itemId, null, format)
      return { itemId, content: null, format: null, updatedAt: null }
    }
    const now = nowIso()
    const updated = await db.run('UPDATE item_note SET content = ?, format = ?, updated_at = ? WHERE item_id = ?', [content, format, now, itemId])
    if (updated.changes === 0) {
      await db.run('INSERT INTO item_note (item_id, content, format, updated_at) VALUES (?, ?, ?, ?)', [itemId, content, format, now])
    }
    await deriveFromNote(db, itemId, content, format)
    return { itemId, content, format, updatedAt: now }
  })
}

/** Search text, flashcards and [[links]] of one note; a null note clears them. */
export async function deriveFromNote(db: Db, itemId: number, content: string | null, format: NoteFormat): Promise<void> {
  await db.run('UPDATE search_index SET note = ? WHERE rowid = ?', [searchText(content, format), itemId])
  await syncCardsFromNote(db, itemId, content, format)
  await db.run('DELETE FROM note_ref WHERE source_item_id = ?', [itemId])
  for (const target of linkTargets(content, format)) {
    await db.run('INSERT OR IGNORE INTO note_ref (source_item_id, target_name) VALUES (?, ?)', [itemId, target])
  }
}

/** The note as plain text for full-text search (SearchIndexer.indexNote). */
export function searchText(content: string | null, format: NoteFormat): string {
  if (format === 'MARKDOWN') return content == null ? '' : javaStrip(collapseJavaSpaces(content.replace(/\(data:image\/[a-z]+;base64,[A-Za-z0-9+\/=]+\)/g, '()')))
  return htmlToPlainText(content)
}

/** Normalized [[link]] targets of a note, in order, without duplicates (NoteLinks.targets). */
export function linkTargets(content: string | null, format: NoteFormat): string[] {
  const found = new Set<string>()
  if (content == null || javaIsBlank(content)) return []
  const text = format === 'HTML' ? htmlToLines(content) : content
  for (const m of text.matchAll(LINK)) {
    if (found.size >= MAX_LINKS_PER_NOTE) break
    const name = wikiKey(m[1])
    if (name) found.add(name)
  }
  return [...found]
}

/** Items of the same plan whose notes link to this item, in plan order. */
export async function backlinks(db: Db, itemId: number): Promise<Backlink[]> {
  const item = await db.first<{ name: string; plan_id: number }>('SELECT name, plan_id FROM learning_item WHERE id = ?', [itemId])
  if (!item) return []
  const rows = await db.all<{ id: number; name: string; item_type: ItemType }>(
    `SELECT i.id, i.name, i.item_type FROM note_ref r JOIN learning_item i ON i.id = r.source_item_id
     WHERE r.target_name = ? AND i.plan_id = ? AND i.id <> ?
     ORDER BY i.display_order, i.id`,
    [wikiKey(item.name), item.plan_id, itemId],
  )
  return rows.map((r) => ({ itemId: r.id, name: r.name, type: r.item_type }))
}

/** Resolves a [[link]] to an item of the same plan by name (ignoring case and spacing). */
export async function resolveLink(db: Db, planId: number, target: string): Promise<number | null> {
  const key = wikiKey(target)
  const rows = await db.all<{ id: number; name: string }>('SELECT id, name FROM learning_item WHERE plan_id = ? ORDER BY display_order, id', [planId])
  return rows.find((r) => wikiKey(r.name) === key)?.id ?? null
}
