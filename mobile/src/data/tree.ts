import type { Db } from '@/db/types'
import { buildTree } from '@/domain/tree'
import type { ItemRow, Link, TreeExtras, TreeNode } from '@/domain/types'

interface ItemDbRow {
  id: number
  external_id: string
  plan_id: number
  parent_id: number | null
  item_type: ItemRow['type']
  name: string
  description: string | null
  priority: ItemRow['priority']
  is_completed: number
  completed_at: string | null
  display_order: number
  version: number
}

export const ITEM_COLUMNS = `id, external_id, plan_id, parent_id, item_type, name, description, priority, is_completed,
  completed_at, display_order, version`

export function toItem(r: ItemDbRow): ItemRow {
  return {
    id: r.id,
    externalId: r.external_id,
    planId: r.plan_id,
    parentId: r.parent_id,
    type: r.item_type,
    name: r.name,
    description: r.description,
    priority: r.priority,
    completed: r.is_completed === 1,
    completedAt: r.completed_at,
    displayOrder: r.display_order,
    version: r.version,
  }
}

export async function planItems(db: Db, planId: number): Promise<ItemRow[]> {
  return (await db.all<ItemDbRow>(`SELECT ${ITEM_COLUMNS} FROM learning_item WHERE plan_id = ?`, [planId])).map(toItem)
}

export async function getItem(db: Db, id: number): Promise<ItemRow | null> {
  const r = await db.first<ItemDbRow>(`SELECT ${ITEM_COLUMNS} FROM learning_item WHERE id = ?`, [id])
  return r ? toItem(r) : null
}

function group<K, V>(rows: { k: K; v: V }[]): Map<K, V[]> {
  const m = new Map<K, V[]>()
  for (const { k, v } of rows) {
    const list = m.get(k)
    if (list) list.push(v)
    else m.set(k, [v])
  }
  return m
}

/** Loads a plan's tree extras: one small query per kind of data (backend ItemExtrasQueries). */
export async function planExtras(db: Db, planId: number): Promise<TreeExtras> {
  const inPlan = 'JOIN learning_item i ON i.id = x.item_id WHERE i.plan_id = ?'
  const [notes, links, tags, minutes, reviews, confidence, cards] = await Promise.all([
    db.all<{ item_id: number }>(`SELECT x.item_id FROM item_note x ${inPlan}`, [planId]),
    db.all<{ id: number; item_id: number; url: string; title: string | null }>(
      `SELECT x.id, x.item_id, x.url, x.title FROM item_link x ${inPlan} ORDER BY x.item_id, x.display_order, x.id`, [planId]),
    db.all<{ item_id: number; name: string }>(
      `SELECT x.item_id, t.name FROM item_tag x JOIN tag t ON t.id = x.tag_id ${inPlan} ORDER BY lower(t.name)`, [planId]),
    db.all<{ item_id: number; total: number }>(
      `SELECT x.item_id, SUM(x.minutes) AS total FROM time_log x ${inPlan} GROUP BY x.item_id`, [planId]),
    db.all<{ item_id: number; due_on: string }>(`SELECT x.item_id, x.due_on FROM item_review x ${inPlan}`, [planId]),
    db.all<{ item_id: number; level: number }>(`SELECT x.item_id, x.level FROM item_confidence x ${inPlan}`, [planId]),
    db.all<{ item_id: number; n: number }>(`SELECT x.item_id, COUNT(*) AS n FROM flashcard x ${inPlan} GROUP BY x.item_id`, [planId]),
  ])
  return {
    withNotes: new Set(notes.map((r) => r.item_id)),
    links: group<number, Link>(links.map((r) => ({ k: r.item_id, v: { id: r.id, url: r.url, title: r.title } }))),
    tags: group<number, string>(tags.map((r) => ({ k: r.item_id, v: r.name }))),
    minutes: new Map(minutes.map((r) => [r.item_id, r.total])),
    reviewDue: new Map(reviews.map((r) => [r.item_id, r.due_on])),
    confidence: new Map(confidence.map((r) => [r.item_id, r.level])),
    flashcards: new Map(cards.map((r) => [r.item_id, r.n])),
  }
}

/** A plan's whole roadmap tree with progress and extras. */
export async function loadTree(db: Db, planId: number): Promise<TreeNode[]> {
  const [items, extras] = await Promise.all([planItems(db, planId), planExtras(db, planId)])
  return buildTree(items, extras)
}
