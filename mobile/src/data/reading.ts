import type { Db } from '@/db/types'
import { estimateReadingTime, excerptOf } from '@/domain/shortRead'
import { ancestorNames } from './search'
import { readingWpm } from './readingSpeed'
import { buildTree, walk } from '@/domain/tree'
import type { NoteFormat } from '@/domain/types'
import { planItems } from './tree'
import { markPlanStudied } from './plans'

/** Neighbours in reading order: the plan's items that have notes, depth-first (roadmap order). */
export interface ReadingNav {
  prevId: number | null
  nextId: number | null
  /** 1-based position among the plan's notes */
  index: number
  count: number
}

export async function readingNav(db: Db, itemId: number): Promise<ReadingNav | null> {
  const item = await db.first<{ plan_id: number }>('SELECT plan_id FROM learning_item WHERE id = ?', [itemId])
  if (!item) return null
  const withNotes = new Set(
    (await db.all<{ item_id: number }>(
      'SELECT n.item_id FROM item_note n JOIN learning_item i ON i.id = n.item_id WHERE i.plan_id = ?', [item.plan_id],
    )).map((r) => r.item_id),
  )
  const order = [...walk(buildTree(await planItems(db, item.plan_id)))].map((n) => n.id).filter((id) => withNotes.has(id))
  const i = order.indexOf(itemId)
  if (i < 0) return { prevId: null, nextId: order[0] ?? null, index: 0, count: order.length }
  return { prevId: order[i - 1] ?? null, nextId: order[i + 1] ?? null, index: i + 1, count: order.length }
}

/** The topic last opened in the reader (for "Continue reading" on the dashboard). Local only. */
export async function rememberReading(db: Db, itemId: number): Promise<void> {
  await db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES ('last_read_item', ?)", [String(itemId)])
  const item = await db.first<{ plan_id: number }>('SELECT plan_id FROM learning_item WHERE id = ?', [itemId])
  if (item) await markPlanStudied(db, item.plan_id)
}

export async function lastReadItem(db: Db): Promise<number | null> {
  const r = await db.first<{ value: string }>("SELECT value FROM app_meta WHERE key = 'last_read_item'")
  const id = r ? Number(r.value) : NaN
  if (!Number.isFinite(id)) return null
  return (await db.first('SELECT 1 FROM learning_item WHERE id = ?', [id])) ? id : null
}

const PROGRESS_PREFIX = 'read_progress_'

/** How far through a note you scrolled (0..1), kept per note on this phone. */
export async function saveReadingProgress(db: Db, itemId: number, fraction: number): Promise<void> {
  const value = Math.max(0, Math.min(1, fraction))
  await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [`${PROGRESS_PREFIX}${itemId}`, value.toFixed(3)])
}

export interface LastRead {
  id: number
  name: string
  planName: string
  hasNote: boolean
  /** 0..1, how far you got */
  progress: number
  /** reading time of the whole note */
  minutes: number
}

/** What Home needs about the last opened topic (a light read, unlike getItemDetail). */
export async function lastReadSummary(db: Db): Promise<LastRead | null> {
  const r = await db.first<{ id: number; name: string; plan_name: string; content: string | null; format: NoteFormat | null; progress: string | null }>(
    `SELECT i.id, i.name, p.name AS plan_name, n.content, n.format, prog.value AS progress
     FROM app_meta m
     JOIN learning_item i ON i.id = CAST(m.value AS INTEGER)
     JOIN learning_plan p ON p.id = i.plan_id
     LEFT JOIN item_note n ON n.item_id = i.id
     LEFT JOIN app_meta prog ON prog.key = ('${PROGRESS_PREFIX}' || i.id)
     WHERE m.key = 'last_read_item'`,
  )
  if (!r) return null
  const minutes = r.content && r.format ? estimateReadingTime(r.content, r.format, await readingWpm(db)).minutes : 0
  const progress = Number(r.progress ?? 0)
  return { id: r.id, name: r.name, planName: r.plan_name, hasNote: !!r.content, progress: Number.isFinite(progress) ? progress : 0, minutes }
}

export interface Peek {
  id: number
  name: string
  planName: string
  /** ancestor names, root first */
  path: string[]
  /** the opening of its note, or null when it has none */
  excerpt: string | null
  minutes: number
  completed: boolean
}

/** A short preview of a linked topic, for the reader's [[link]] peek. */
export async function peekItem(db: Db, itemId: number): Promise<Peek | null> {
  const r = await db.first<{ id: number; name: string; plan_name: string; is_completed: number; content: string | null; format: NoteFormat | null }>(
    `SELECT i.id, i.name, p.name AS plan_name, i.is_completed, n.content, n.format
     FROM learning_item i JOIN learning_plan p ON p.id = i.plan_id LEFT JOIN item_note n ON n.item_id = i.id
     WHERE i.id = ?`,
    [itemId],
  )
  if (!r) return null
  const hasNote = !!r.content && !!r.format
  return {
    id: r.id,
    name: r.name,
    planName: r.plan_name,
    path: await ancestorNames(db, r.id),
    excerpt: hasNote ? excerptOf(r.content!, r.format!, 360) : null,
    minutes: hasNote ? estimateReadingTime(r.content!, r.format!, await readingWpm(db)).minutes : 0,
    completed: r.is_completed === 1,
  }
}
