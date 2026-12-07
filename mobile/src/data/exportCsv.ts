import type { Db } from '@/db/types'
import { buildTree } from '@/domain/tree'
import type { TreeNode } from '@/domain/types'
import { planItems } from './tree'

/**
 * A plan as CSV in the desktop's own export format (backend importer/ExportService), so the file
 * can be imported or synced on the desktop: one row per item in tree order, the stable `id`
 * (external id), `level`, and each item's note. UTF-8 with a BOM so Excel reads non-Latin text.
 */
export const CSV_HEADER = ['id', 'level', 'type', 'name', 'description', 'priority', 'completed', 'version', 'note_format', 'note']

/** RFC 4180 field: quoted when it holds a comma, quote, line break, or leading/trailing space. */
export function csvField(v: string | number): string {
  const s = String(v)
  return /[",\r\n]/.test(s) || /^\s|\s$/.test(s) ? `"${s.replace(/"/g, '""')}"` : s
}

export function toCsv(rows: (string | number)[][]): string {
  return '﻿' + rows.map((r) => r.map(csvField).join(',')).join('\r\n') + '\r\n'
}

/** "Core Java 2026" → "core-java-2026" (ExportService.slug). */
export function slug(name: string): string {
  const s = name.toLowerCase().replace(/[^\p{L}\p{M}\p{N}]+/gu, '-').replace(/^-|-$/g, '')
  return s || 'export'
}

export async function exportPlanCsv(db: Db, planId: number): Promise<{ fileName: string; content: string }> {
  const plan = await db.first<{ name: string }>('SELECT name FROM learning_plan WHERE id = ?', [planId])
  if (!plan) throw new Error('This plan no longer exists')
  const notes = new Map(
    (await db.all<{ item_id: number; content: string; format: string }>(
      'SELECT n.item_id, n.content, n.format FROM item_note n JOIN learning_item i ON i.id = n.item_id WHERE i.plan_id = ?', [planId],
    )).map((n) => [n.item_id, n]),
  )
  const rows: (string | number)[][] = [CSV_HEADER]
  const write = (node: TreeNode, level: number) => {
    const note = notes.get(node.id)
    rows.push([
      node.externalId, level, node.type, node.name, node.description ?? '', node.priority ?? '',
      node.checkable ? (node.completed ? 'TRUE' : 'FALSE') : '', node.version, note?.format ?? '', note?.content ?? '',
    ])
    node.children.forEach((c) => write(c, level + 1))
  }
  buildTree(await planItems(db, planId)).forEach((n) => write(n, 1))
  return { fileName: `${slug(plan.name)}.csv`, content: toCsv(rows) }
}
