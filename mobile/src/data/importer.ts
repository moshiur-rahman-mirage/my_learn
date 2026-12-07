import type { Db } from '@/db/types'
import { nowIso } from '@/domain/dates'
import { sha256Hex } from '@/domain/hash'
import {
  collectIds, isBlankSheet, parseSheet,
  type ImportColumn, type ImportIssue, type ImportNode, type ImportOptions, type ImportStats, type ParsedSheet, type SheetData,
} from '@/domain/importParser'
import { RuleError, touchPlan } from './items'
import { saveNote } from './notes'
import { createPlan } from './structure'
import { tidyPlanName } from '@/domain/planName'

/**
 * Preview and confirm for spreadsheet imports on the phone: port of backend
 * importer/ImportService. Import is append-only: it never changes or deletes existing items.
 * Confirm re-parses the same sheets with the same options, so it creates exactly what was previewed.
 * The new plan and items go through the sync triggers, so they reach the computer on the next sync.
 */

export interface DuplicateInfo {
  planId: number
  planName: string
  importedAt: string
}

export interface ImportPreview {
  fileName: string
  sheets: string[]
  sheet: string
  headerRow: number
  columns: ImportColumn[]
  tree: ImportNode[]
  stats: ImportStats
  errors: ImportIssue[]
  warnings: ImportIssue[]
  duplicateOf: DuplicateInfo | null
  canImport: boolean
}

export interface ImportedPlan {
  planId: number
  planName: string
  sheet: string
  itemsCreated: number
}

export type ImportTarget = { kind: 'new'; name: string } | { kind: 'existing'; planId: number } | { kind: 'allSheets' }

interface Checked {
  parsed: ParsedSheet
  hash: string
}

export function pickSheet(sheets: SheetData[], name: string | null | undefined): SheetData {
  if (sheets.length === 0) throw new RuleError('The file contains no sheets')
  if (name) {
    const found = sheets.find((s) => s.name === name)
    if (!found) throw new RuleError(`Sheet '${name}' not found`)
    return found
  }
  return sheets.find((s) => !isBlankSheet(s)) ?? sheets[0]
}

export async function previewImport(db: Db, fileName: string, sheets: SheetData[], options: ImportOptions): Promise<ImportPreview> {
  const sheet = pickSheet(sheets, options.sheet)
  const { parsed, hash } = await check(db, parseSheet(sheet, options))
  const duplicateOf = await duplicate(db, hash)
  return {
    fileName, sheets: sheets.map((s) => s.name), sheet: parsed.sheetName, headerRow: parsed.headerRow,
    columns: parsed.columns, tree: parsed.roots, stats: parsed.stats, errors: parsed.errors, warnings: parsed.warnings,
    duplicateOf, canImport: parsed.errors.length === 0,
  }
}

/** All or nothing: one transaction. */
export async function confirmImport(
  db: Db,
  fileName: string,
  sheets: SheetData[],
  options: ImportOptions,
  target: ImportTarget,
  allowDuplicate: boolean,
): Promise<ImportedPlan[]> {
  // parse and hash outside the transaction (hashing is async on the native side)
  const work: Checked[] = []
  if (target.kind === 'allSheets') {
    const problems: string[] = []
    for (const sheet of sheets) {
      if (isBlankSheet(sheet)) continue
      const c = await check(db, parseSheet(sheet, {}))
      if (c.parsed.errors.length) problems.push(`'${sheet.name}': ${c.parsed.errors[0].message}`)
      else work.push(c)
    }
    if (problems.length) throw new RuleError(`Some sheets can't be imported. ${problems.join('; ')}`)
  } else {
    work.push(await check(db, parseSheet(pickSheet(sheets, options.sheet), options)))
  }

  return db.transaction(async () => {
    const out: ImportedPlan[] = []
    for (const c of work) {
      await validate(db, c, allowDuplicate)
      let planId: number
      if (target.kind === 'existing') {
        if (!(await db.first('SELECT 1 FROM learning_plan WHERE id = ?', [target.planId]))) throw new RuleError('The plan no longer exists')
        planId = target.planId
      } else {
        const name = target.kind === 'new' && target.name.trim() ? target.name.trim() : tidyPlanName(c.parsed.sheetName)
        planId = await createPlan(db, { name })
      }
      out.push(await persist(db, planId, c, fileName))
    }
    return out
  })
}

// --- internals -----------------------------------------------------------------------------------

/** Ids from an earlier export that already exist mean "this is an edited export": refuse, as the desktop does. */
async function check(db: Db, parsed: ParsedSheet): Promise<Checked> {
  const ids = [...collectIds(parsed.roots)]
  if (ids.length) {
    let existing = 0
    for (let i = 0; i < ids.length; i += 500) {
      const chunk = ids.slice(i, i + 500)
      const row = await db.first<{ n: number }>(
        `SELECT COUNT(*) AS n FROM learning_item WHERE external_id IN (${chunk.map(() => '?').join(',')})`, chunk)
      existing += row?.n ?? 0
    }
    if (existing > 0) {
      parsed = {
        ...parsed,
        errors: [...parsed.errors, {
          row: 0,
          message: `${existing} row(s) have ids of items that already exist (this looks like an edited export). `
            + 'Import only adds new content and never overwrites. To import them as copies, clear the id column.',
        }],
      }
    }
  }
  const hash = parsed.hashInput ? await sha256Hex(parsed.hashInput) : ''
  return { parsed, hash }
}

async function duplicate(db: Db, hash: string): Promise<DuplicateInfo | null> {
  if (!hash) return null
  const row = await db.first<{ plan_id: number; name: string; imported_at: string }>(
    `SELECT b.plan_id, p.name, b.imported_at FROM import_batch b JOIN learning_plan p ON p.id = b.plan_id
     WHERE b.content_sha256 = ? ORDER BY b.id LIMIT 1`, [hash])
  return row ? { planId: row.plan_id, planName: row.name, importedAt: row.imported_at } : null
}

async function validate(db: Db, c: Checked, allowDuplicate: boolean): Promise<void> {
  const { parsed } = c
  if (parsed.errors.length) {
    throw new RuleError(`'${parsed.sheetName}' has ${parsed.errors.length} error(s); fix them and preview again. First: ${parsed.errors[0].message}`)
  }
  const dup = await duplicate(db, c.hash)
  if (dup && !allowDuplicate) {
    throw new RuleError(`'${parsed.sheetName}' was already imported into '${dup.planName}' on ${dup.importedAt.slice(0, 16).replace('T', ' ')}. Tick "Import it again anyway" to add it a second time.`)
  }
}

const UUID_SQL = `lower(hex(randomblob(4)) || '-' || hex(randomblob(2)) || '-4' || substr(hex(randomblob(2)), 2) || '-' ||
  substr('89ab', 1 + (abs(random()) % 4), 1) || substr(hex(randomblob(2)), 2) || '-' || hex(randomblob(6)))`

async function persist(db: Db, planId: number, c: Checked, fileName: string): Promise<ImportedPlan> {
  const now = nowIso()
  const offset = (await db.first<{ n: number }>('SELECT COUNT(*) AS n FROM learning_item WHERE plan_id = ? AND parent_id IS NULL', [planId]))?.n ?? 0
  let count = 0
  const save = async (node: ImportNode, parentId: number | null, order: number): Promise<void> => {
    const done = node.completed && node.type === 'TOPIC' && node.children.length === 0
    const r = await db.run(
      `INSERT INTO learning_item (external_id, plan_id, parent_id, item_type, name, description, priority, is_completed,
                                  completed_at, display_order, version, created_at, updated_at)
       VALUES (${UUID_SQL}, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, ?)`,
      [planId, parentId, node.type ?? 'TOPIC', node.name.slice(0, 300), node.description?.slice(0, 4000) ?? null, node.priority,
        done ? 1 : 0, done ? now : null, order, now, now])
    const id = r.lastInsertRowId
    if (node.note !== null) await saveNote(db, id, node.note, node.noteFormat ?? 'MARKDOWN')
    count++
    for (let i = 0; i < node.children.length; i++) await save(node.children[i], id, i)
  }
  for (let i = 0; i < c.parsed.roots.length; i++) await save(c.parsed.roots[i], null, offset + i)
  await db.run(
    'INSERT INTO import_batch (plan_id, file_name, sheet_name, content_sha256, item_count, imported_at) VALUES (?, ?, ?, ?, ?, ?)',
    [planId, fileName, c.parsed.sheetName, c.hash, count, now])
  await touchPlan(db, planId)
  const plan = await db.first<{ name: string }>('SELECT name FROM learning_plan WHERE id = ?', [planId])
  return { planId, planName: plan?.name ?? '', sheet: c.parsed.sheetName, itemsCreated: count }
}
