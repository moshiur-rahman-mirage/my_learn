import type { Db } from '@/db/types'
import { nowIso } from '@/domain/dates'
import {
  cleanHighlights, isHlColor, MAX_HL_CONTEXT, MAX_HL_NOTE, MAX_HL_PER_ITEM, MAX_HL_TEXT, newHighlightId,
  type HlColor, type NoteHighlight,
} from '@/domain/highlights'
import { RuleError } from './items'

/**
 * Highlights and notes on a note or saved article. They are kept on this phone only (app_meta, one row
 * per item), like reading position: the plan database, its schema and the sync with the computer are not
 * touched. A highlight does not change the note's text.
 */
const PREFIX = 'highlights:'
const key = (itemId: number) => `${PREFIX}${itemId}`

export async function listHighlights(db: Db, itemId: number): Promise<NoteHighlight[]> {
  const row = await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [key(itemId)])
  if (!row) return []
  try {
    return cleanHighlights(JSON.parse(row.value))
  } catch {
    return []
  }
}

async function store(db: Db, itemId: number, list: NoteHighlight[]): Promise<void> {
  if (list.length === 0) await db.run('DELETE FROM app_meta WHERE key = ?', [key(itemId)])
  else await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [key(itemId), JSON.stringify(list)])
}

export interface NewHighlight {
  text: string
  before?: string
  after?: string
  color?: HlColor
  note?: string | null
}

const cleanNote = (n: string | null | undefined) => (n ?? '').trim().slice(0, MAX_HL_NOTE) || null

/** Adds a highlight; selecting the very same text again recolours that highlight instead of duplicating it. */
export async function addHighlight(db: Db, itemId: number, input: NewHighlight): Promise<NoteHighlight> {
  const text = input.text.slice(0, MAX_HL_TEXT)
  if (!text.trim()) throw new RuleError('Select some text first')
  return db.transaction(async () => {
    const item = await db.first('SELECT 1 FROM learning_item WHERE id = ?', [itemId])
    if (!item) throw new RuleError('That note no longer exists')
    const list = await listHighlights(db, itemId)
    const before = (input.before ?? '').slice(-MAX_HL_CONTEXT)
    const after = (input.after ?? '').slice(0, MAX_HL_CONTEXT)
    const color = input.color && isHlColor(input.color) ? input.color : 'yellow'
    const same = list.find((h) => h.text === text && h.before === before && h.after === after)
    if (same) {
      same.color = color
      if (input.note !== undefined) same.note = cleanNote(input.note)
      await store(db, itemId, list)
      return same
    }
    if (list.length >= MAX_HL_PER_ITEM) throw new RuleError(`A note can hold up to ${MAX_HL_PER_ITEM} highlights`)
    const h: NoteHighlight = { id: newHighlightId(), text, before, after, color, note: cleanNote(input.note), createdAt: nowIso() }
    await store(db, itemId, [...list, h])
    return h
  })
}

export async function updateHighlight(db: Db, itemId: number, id: string, patch: { color?: HlColor; note?: string | null }): Promise<NoteHighlight[]> {
  return db.transaction(async () => {
    const list = await listHighlights(db, itemId)
    const h = list.find((x) => x.id === id)
    if (!h) throw new RuleError('That highlight no longer exists')
    if (patch.color && isHlColor(patch.color)) h.color = patch.color
    if (patch.note !== undefined) h.note = cleanNote(patch.note)
    await store(db, itemId, list)
    return list
  })
}

export async function deleteHighlight(db: Db, itemId: number, id: string): Promise<NoteHighlight[]> {
  return db.transaction(async () => {
    const list = (await listHighlights(db, itemId)).filter((h) => h.id !== id)
    await store(db, itemId, list)
    return list
  })
}

/** Removes every highlight of an item (when the item is deleted). */
export async function clearHighlights(db: Db, itemId: number): Promise<void> {
  await db.run('DELETE FROM app_meta WHERE key = ?', [key(itemId)])
}

/** How many highlights each item has (items that still exist only), most recent activity not tracked: by item name. */
export async function highlightCounts(db: Db): Promise<{ itemId: number; name: string; count: number }[]> {
  const rows = await db.all<{ key: string; value: string; name: string }>(
    `SELECT m.key, m.value, i.name FROM app_meta m JOIN learning_item i ON ('${PREFIX}' || i.id) = m.key
     WHERE m.key LIKE '${PREFIX}%' ORDER BY lower(i.name)`)
  const out: { itemId: number; name: string; count: number }[] = []
  for (const r of rows) {
    let count = 0
    try { count = cleanHighlights(JSON.parse(r.value)).length } catch { count = 0 }
    if (count) out.push({ itemId: Number(r.key.slice(PREFIX.length)), name: r.name, count })
  }
  return out
}
