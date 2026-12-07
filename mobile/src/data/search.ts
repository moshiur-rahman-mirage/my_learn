import type { Db, SqlValue } from '@/db/types'
import { hasHit, SEARCH_LIMIT, segments, shorten, toMatchQuery, type Segment } from '@/domain/search'
import type { ItemType } from '@/domain/types'

export interface SearchHit {
  itemId: number
  name: string
  type: ItemType
  checkable: boolean
  completed: boolean
  planId: number
  planName: string
  planArchived: boolean
  /** ancestor names, root first */
  path: string[]
  matchedIn: 'name' | 'description' | 'note' | null
  snippet: Segment[]
}

export interface SearchResult {
  hits: SearchHit[]
  /** more hits than shown: refine the search */
  more: boolean
}

/** Ancestors of an item, root first (HierarchyQueries.pathTo minus the item itself). */
export async function ancestorNames(db: Db, itemId: number): Promise<string[]> {
  const rows = await db.all<{ name: string }>(
    `WITH RECURSIVE up(id, parent_id, name, depth) AS (
       SELECT id, parent_id, name, 0 FROM learning_item WHERE id = ?
       UNION ALL
       SELECT i.id, i.parent_id, i.name, up.depth + 1 FROM learning_item i JOIN up ON i.id = up.parent_id)
     SELECT name FROM up WHERE depth > 0 ORDER BY depth DESC`,
    [itemId],
  )
  return rows.map((r) => r.name)
}

/**
 * Search across all plans: item names, descriptions and note text (FTS5), optionally only
 * items with a tag. Each word matches as a prefix; all words must match (SearchService.search).
 */
export async function search(db: Db, text: string, tag: string | null = null): Promise<SearchResult> {
  const match = toMatchQuery(text)
  const byTag = !!tag && tag.trim() !== ''
  if (match === null && !byTag) return { hits: [], more: false }

  const args: SqlValue[] = []
  let sql = `SELECT i.id, i.name, i.description, i.item_type, i.is_completed, i.plan_id, p.name AS plan_name,
                    p.status AS plan_status,
                    NOT EXISTS (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id) AS leaf`
  if (match !== null) {
    sql += `, snippet(search_index, 0, char(2), char(3), '…', 12) AS s_name
            , snippet(search_index, 1, char(2), char(3), '…', 12) AS s_desc
            , snippet(search_index, 2, char(2), char(3), '…', 16) AS s_note
            FROM search_index s JOIN learning_item i ON i.id = s.item_id`
  } else {
    sql += ' FROM learning_item i'
  }
  sql += ' JOIN learning_plan p ON p.id = i.plan_id WHERE 1 = 1'
  if (match !== null) {
    sql += ' AND search_index MATCH ?'
    args.push(match)
  }
  if (byTag) {
    sql += ' AND i.id IN (SELECT it.item_id FROM item_tag it JOIN tag t ON t.id = it.tag_id WHERE t.name = ? COLLATE NOCASE)'
    args.push(tag!.trim())
  }
  sql += ` ORDER BY (p.status = 'ACTIVE') DESC, ${match !== null ? 'bm25(search_index, 10.0, 3.0, 1.0)' : 'lower(p.name), lower(i.name)'}`
  sql += ` LIMIT ${SEARCH_LIMIT + 1}`

  const rows = await db.all<{
    id: number; name: string; description: string | null; item_type: ItemType; is_completed: number; plan_id: number
    plan_name: string; plan_status: string; leaf: number; s_name?: string | null; s_desc?: string | null; s_note?: string | null
  }>(sql, args)

  const more = rows.length > SEARCH_LIMIT
  const hits: SearchHit[] = []
  for (const r of rows.slice(0, SEARCH_LIMIT)) {
    const checkable = r.item_type === 'TOPIC' && r.leaf === 1
    let matchedIn: SearchHit['matchedIn'] = null
    let snippet: Segment[] = []
    if (match !== null) {
      if (hasHit(r.s_name ?? null)) matchedIn = 'name'
      else if (hasHit(r.s_desc ?? null)) {
        matchedIn = 'description'
        snippet = segments(r.s_desc!)
      } else if (hasHit(r.s_note ?? null)) {
        matchedIn = 'note'
        snippet = segments(r.s_note!)
      }
    }
    if (snippet.length === 0 && r.description) snippet = [{ text: shorten(r.description), hit: false }]
    hits.push({
      itemId: r.id, name: r.name, type: r.item_type, checkable, completed: checkable && r.is_completed === 1,
      planId: r.plan_id, planName: r.plan_name, planArchived: r.plan_status !== 'ACTIVE',
      path: await ancestorNames(db, r.id), matchedIn, snippet,
    })
  }
  return { hits, more }
}
