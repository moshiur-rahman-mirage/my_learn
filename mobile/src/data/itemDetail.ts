import type { Db } from '@/db/types'
import { wikiKey } from '@/domain/text'
import type { ItemRow, Link } from '@/domain/types'
import { backlinks, getNote, type Backlink, type Note } from './notes'
import { ancestorNames } from './search'
import { getItem } from './tree'

export interface ItemDetail {
  item: ItemRow
  planName: string
  /** ancestor names, root first */
  path: string[]
  childCount: number
  checkable: boolean
  tags: string[]
  links: Link[]
  minutes: number
  reviewDueOn: string | null
  confidence: number | null
  flashcards: number
  note: Note
  backlinks: Backlink[]
  /** wikiKey()s of every item name in the plan (resolves [[links]] in the note) */
  planNames: string[]
}

/** Everything the item screen shows, read from the local database. */
export async function getItemDetail(db: Db, id: number): Promise<ItemDetail | null> {
  const item = await getItem(db, id)
  if (!item) return null
  const [plan, children, tags, links, minutes, review, confidence, cards, note, back, names, path] = await Promise.all([
    db.first<{ name: string }>('SELECT name FROM learning_plan WHERE id = ?', [item.planId]),
    db.first<{ n: number }>('SELECT COUNT(*) AS n FROM learning_item WHERE parent_id = ?', [id]),
    db.all<{ name: string }>('SELECT t.name FROM item_tag it JOIN tag t ON t.id = it.tag_id WHERE it.item_id = ? ORDER BY lower(t.name)', [id]),
    db.all<Link>('SELECT id, url, title FROM item_link WHERE item_id = ? ORDER BY display_order, id', [id]),
    db.first<{ total: number }>('SELECT COALESCE(SUM(minutes), 0) AS total FROM time_log WHERE item_id = ?', [id]),
    db.first<{ due_on: string }>('SELECT due_on FROM item_review WHERE item_id = ?', [id]),
    db.first<{ level: number }>('SELECT level FROM item_confidence WHERE item_id = ?', [id]),
    db.first<{ n: number }>('SELECT COUNT(*) AS n FROM flashcard WHERE item_id = ?', [id]),
    getNote(db, id),
    backlinks(db, id),
    db.all<{ name: string }>('SELECT name FROM learning_item WHERE plan_id = ?', [item.planId]),
    ancestorNames(db, id),
  ])
  const childCount = children?.n ?? 0
  const checkable = item.type === 'TOPIC' && childCount === 0
  return {
    item,
    planName: plan?.name ?? '',
    path,
    childCount,
    checkable,
    tags: tags.map((t) => t.name),
    links,
    minutes: minutes?.total ?? 0,
    reviewDueOn: checkable && item.completed ? (review?.due_on ?? null) : null,
    confidence: confidence?.level ?? null,
    flashcards: cards?.n ?? 0,
    note,
    backlinks: back,
    planNames: [...new Set(names.map((n) => wikiKey(n.name)))],
  }
}
