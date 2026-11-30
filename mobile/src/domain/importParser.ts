import { collapseJavaSpaces, javaIsBlank, javaStrip } from './text'
import type { ItemType, NoteFormat, Priority } from './types'

/**
 * Spreadsheet rows → item hierarchy. Port of backend importer/ImportParser: same layouts, same
 * column aliases, same messages. Pure: no database.
 *
 * Two layouts are understood:
 * 1. Outline by column (Phase | Topic | Subtopic): a row's level is its leftmost filled level
 *    column; repeated parent names in a denormalised sheet reuse the existing parent.
 * 2. Numeric level (this app's export: id | level | type | name | …).
 * Items with children become MODULEs, items without become TOPICs, unless a type column says
 * otherwise. Ticks on anything but a leaf topic are dropped, with a warning.
 */

export type ColumnRole =
  | 'LEVEL' | 'DEPTH' | 'TYPE' | 'ID' | 'DESCRIPTION' | 'PRIORITY' | 'COMPLETED' | 'NOTE' | 'NOTE_FORMAT' | 'IGNORE'

/** One sheet as plain-text cells. A CSV file is a single sheet. */
export interface SheetData {
  name: string
  rows: string[][]
}

export interface ImportOptions {
  /** sheet name (XLSX); null = first sheet with data */
  sheet?: string | null
  /** 1-based header row; null = detect */
  headerRow?: number | null
  /** one role per column; null = detect */
  columnRoles?: ColumnRole[] | null
}

export interface ImportColumn {
  index: number
  header: string
  role: ColumnRole
}

/** `row` is the 1-based sheet row (0 = the whole sheet). */
export interface ImportIssue {
  row: number
  message: string
}

export interface ImportStats {
  modules: number
  topics: number
  leafTopics: number
  completed: number
  notes: number
}

export interface ImportNode {
  row: number
  name: string
  type: ItemType | null
  description: string | null
  priority: Priority | null
  completed: boolean
  externalId: string | null
  note: string | null
  noteFormat: NoteFormat | null
  children: ImportNode[]
}

export interface ParsedSheet {
  sheetName: string
  headerRow: number
  columns: ImportColumn[]
  roots: ImportNode[]
  errors: ImportIssue[]
  warnings: ImportIssue[]
  stats: ImportStats
  /** text whose SHA-256 identifies the content (duplicate-import check); '' when nothing parsed */
  hashInput: string
}

const HEADER_SCAN_ROWS = 10
/** Same limit as saving a note in the app. */
export const MAX_NOTE_LENGTH = 500_000

const BULLETS = /^(?:[■□▪▫●○•◦‣►▶·][ \t\n\x0B\f\r]*|[-–—*][ \t\n\x0B\f\r]+)+/
const UUID = /^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$/
const HTML_START = /^\s*<(p|h[1-6]|ul|ol|blockquote|pre|div|table|hr|img)\b/i

const ALIASES: Record<string, ColumnRole> = {
  phase: 'LEVEL', module: 'LEVEL', section: 'LEVEL', chapter: 'LEVEL', part: 'LEVEL', unit: 'LEVEL',
  topic: 'LEVEL', subtopic: 'LEVEL', 'sub-topic': 'LEVEL', 'sub topic': 'LEVEL', name: 'LEVEL', title: 'LEVEL',
  item: 'LEVEL', lesson: 'LEVEL', video: 'LEVEL',
  level: 'DEPTH', depth: 'DEPTH',
  type: 'TYPE', 'item type': 'TYPE',
  id: 'ID', 'external id': 'ID',
  'what to learn': 'DESCRIPTION', description: 'DESCRIPTION', details: 'DESCRIPTION', notes: 'DESCRIPTION',
  note: 'DESCRIPTION', summary: 'DESCRIPTION',
  priority: 'PRIORITY', importance: 'PRIORITY',
  completed: 'COMPLETED', complete: 'COMPLETED', done: 'COMPLETED', status: 'COMPLETED', finished: 'COMPLETED',
  checked: 'COMPLETED', '✓': 'COMPLETED', '✔': 'COMPLETED',
  code: 'IGNORE', serial: 'IGNORE', '#': 'IGNORE', no: 'IGNORE', 'no.': 'IGNORE', sl: 'IGNORE', 's/n': 'IGNORE',
  sn: 'IGNORE', version: 'IGNORE',
  note_format: 'NOTE_FORMAT', 'note format': 'NOTE_FORMAT',
  note_content: 'NOTE', 'note content': 'NOTE', 'note body': 'NOTE', content: 'NOTE', contents: 'NOTE',
  'study content': 'NOTE', markdown: 'NOTE',
}

/** "Note"/"Notes" mean the item's note when the sheet also has a real description column. */
const NOTE_HEADERS = new Set(['note', 'notes'])
/** Roles of which only the first matching column is used. */
const SINGLE = new Set<ColumnRole>(['DEPTH', 'TYPE', 'ID', 'DESCRIPTION', 'PRIORITY', 'COMPLETED', 'NOTE', 'NOTE_FORMAT'])

const alias = (n: string): ColumnRole | undefined => (Object.prototype.hasOwnProperty.call(ALIASES, n) ? ALIASES[n] : undefined)

export function cell(sheet: SheetData, row: number, col: number): string {
  const r = sheet.rows[row]
  return r && col < r.length && r[col] != null ? r[col] : ''
}

export function columnCount(sheet: SheetData): number {
  return sheet.rows.reduce((m, r) => Math.max(m, r.length), 0)
}

export function isBlankSheet(sheet: SheetData): boolean {
  return sheet.rows.every((r) => r.every((c) => javaIsBlank(c ?? '')))
}

export function parseSheet(sheet: SheetData, options: ImportOptions = {}): ParsedSheet {
  const errors: ImportIssue[] = []
  const warnings: ImportIssue[] = []
  const roots: ImportNode[] = []
  const parentOf = new Map<ImportNode, ImportNode | null>()
  const levelOf = new Map<ImportNode, number>()
  let columns: ImportColumn[] = []
  const headerOpt = options.headerRow ?? null
  const header = headerOpt !== null ? headerOpt - 1 : detectHeader()

  const result = (stats: ImportStats, hashInput: string): ParsedSheet =>
    ({ sheetName: sheet.name, headerRow: header + 1, columns, roots, errors, warnings, stats, hashInput })
  const empty: ImportStats = { modules: 0, topics: 0, leafTopics: 0, completed: 0, notes: 0 }

  if (header < 0 || header >= sheet.rows.length) {
    errors.push({
      row: 0,
      message: headerOpt !== null
        ? `Header row ${headerOpt} does not exist`
        : `No header row found in the first ${HEADER_SCAN_ROWS} rows. Expected column names such as Name, Phase, Topic, Subtopic, Description, Priority, Completed.`,
    })
    return result(empty, '')
  }
  columns = options.columnRoles ? overriddenColumns(options.columnRoles) : detectColumns()
  const levelCols = indexesOf('LEVEL')
  if (levelCols.length === 0) {
    errors.push({ row: header + 1, message: 'No name column. Mark at least one column as LEVEL (e.g. Name, Phase or Topic).' })
    return result(empty, '')
  }

  const depthCol = first('DEPTH')
  const stack: (ImportNode | null)[] = []
  for (let r = header + 1; r < sheet.rows.length; r++) {
    if (isBlankRow(r)) continue
    if (depthCol !== null) parseDepthRow(r, depthCol, levelCols[0], stack)
    else parseOutlineRow(r, levelCols, stack)
  }
  if (roots.length === 0 && errors.length === 0) errors.push({ row: 0, message: 'No items found below the header row.' })

  const stats = { ...empty }
  const hash: string[] = []
  for (const root of roots) finish(root, 0, stats, hash)
  return result(stats, roots.length ? hash.join('') : '')

  // --- header & columns ----------------------------------------------------------------------

  function detectHeader(): number {
    const limit = Math.min(HEADER_SCAN_ROWS, sheet.rows.length)
    for (let minMatches = 2; minMatches >= 1; minMatches--) {
      for (let r = 0; r < limit; r++) {
        const matches = sheet.rows[r].filter((c) => alias(normalize(c)) !== undefined).length
        if (matches >= minMatches) return r
      }
    }
    return -1
  }

  function detectColumns(): ImportColumn[] {
    const out: ImportColumn[] = []
    const used = new Set<ColumnRole>()
    const count = columnCount(sheet)
    let realDescription = false
    for (let c = 0; c < count; c++) {
      const n = normalize(cell(sheet, header, c))
      realDescription ||= alias(n) === 'DESCRIPTION' && !NOTE_HEADERS.has(n)
    }
    for (let c = 0; c < count; c++) {
      const headerText = cell(sheet, header, c)
      const n = normalize(headerText)
      let role = alias(n)
      if (realDescription && NOTE_HEADERS.has(n)) role = 'NOTE'
      if (role === undefined) role = !used.has('COMPLETED') && isBooleanColumn(c) ? 'COMPLETED' : 'IGNORE'
      if (SINGLE.has(role)) {
        if (used.has(role)) role = 'IGNORE'
        else used.add(role)
      }
      out.push({ index: c, header: headerText, role })
    }
    return out
  }

  function overriddenColumns(roles: ColumnRole[]): ImportColumn[] {
    const out: ImportColumn[] = []
    const used = new Set<ColumnRole>()
    for (let c = 0; c < columnCount(sheet); c++) {
      let role: ColumnRole = roles[c] ?? 'IGNORE'
      if (SINGLE.has(role)) {
        if (used.has(role)) {
          warnings.push({ row: header + 1, message: `Only one ${role} column is used; column ${c + 1} ignored` })
          role = 'IGNORE'
        } else used.add(role)
      }
      out.push({ index: c, header: cell(sheet, header, c), role })
    }
    return out
  }

  function isBooleanColumn(c: number): boolean {
    let values = 0
    let booleans = 0
    for (let r = header + 1; r < sheet.rows.length; r++) {
      const v = cell(sheet, r, c)
      if (!javaIsBlank(v)) {
        values++
        if (parseBoolean(v) !== null) booleans++
      }
    }
    return values > 0 && booleans >= values * 0.8
  }

  // --- rows ----------------------------------------------------------------------------------

  function parseOutlineRow(r: number, cols: number[], stk: (ImportNode | null)[]) {
    const names = cols.map((c) => cleanName(cell(sheet, r, c)))
    const filled = names.map((n, l) => (n ? l : -1)).filter((l) => l >= 0)
    if (filled.length === 0) {
      reportNameless(r)
      return
    }
    let deepest: ImportNode | null = null
    for (let k = 0; k < filled.length; k++) {
      const level = filled[k]
      const last = k === filled.length - 1
      const parent = nearestAbove(stk, level)
      const existing = level < stk.length ? stk[level] : null
      if (!last && existing && existing.name === names[level] && parentOf.get(existing) === parent) {
        deepest = existing // repeated parent name in a denormalised sheet
        continue
      }
      if (k === 0) warnAboutGaps(r, level, parent, names[level])
      deepest = add(r, names[level], parent, level, stk)
    }
    applyDetails(r, deepest!)
  }

  function parseDepthRow(r: number, depthCol: number, nameCol: number, stk: (ImportNode | null)[]) {
    const name = cleanName(cell(sheet, r, nameCol))
    if (!name) {
      reportNameless(r)
      return
    }
    const rawDepth = javaStrip(cell(sheet, r, depthCol))
    const digits = rawDepth.replace(/\.0+$/, '')
    const level = /^[+-]?\d+$/.test(digits) ? parseInt(digits, 10) - 1 : -1
    if (level < 0) {
      errors.push({ row: r + 1, message: `Level '${rawDepth}' is not a whole number of 1 or more` })
      return
    }
    const parent = nearestAbove(stk, level)
    warnAboutGaps(r, level, parent, name)
    applyDetails(r, add(r, name, parent, level, stk))
  }

  function add(r: number, name: string, parent: ImportNode | null, level: number, stk: (ImportNode | null)[]): ImportNode {
    const node: ImportNode = {
      row: r + 1, name, type: null, description: null, priority: null, completed: false,
      externalId: null, note: null, noteFormat: null, children: [],
    }
    ;(parent === null ? roots : parent.children).push(node)
    parentOf.set(node, parent)
    levelOf.set(node, level)
    while (stk.length <= level) stk.push(null)
    stk[level] = node
    for (let i = level + 1; i < stk.length; i++) stk[i] = null
    return node
  }

  function warnAboutGaps(r: number, level: number, parent: ImportNode | null, name: string) {
    const parentLevel = parent === null ? -1 : levelOf.get(parent)!
    if (level > parentLevel + 1) {
      warnings.push({
        row: r + 1,
        message: parent === null
          ? `'${name}' has no parent row above it; added at the top level`
          : `'${name}' skips a level; added under '${parent.name}'`,
      })
    }
  }

  function reportNameless(r: number) {
    const hasDetails = columns
      .filter((c) => c.role === 'DESCRIPTION' || c.role === 'PRIORITY' || c.role === 'NOTE')
      .some((c) => !javaIsBlank(cell(sheet, r, c.index)))
    if (hasDetails) errors.push({ row: r + 1, message: 'Row has a description or priority but no name' })
  }

  function applyDetails(r: number, node: ImportNode) {
    let description = text(r, 'DESCRIPTION')
    if (description !== null && isHeaderLabel(description)) {
      warnings.push({ row: r + 1, message: `Description '${description}' looks like a column header; ignored` })
      description = null
    }
    node.description = description

    const priority = text(r, 'PRIORITY')
    if (priority !== null) {
      node.priority = parsePriority(priority)
      if (node.priority === null) warnings.push({ row: r + 1, message: `Unknown priority '${priority}' ignored (use Must, Should or Nice)` })
    }
    const completed = text(r, 'COMPLETED')
    if (completed !== null) {
      const value = parseBoolean(completed)
      if (value === null) warnings.push({ row: r + 1, message: `Completion value '${completed}' not understood; treated as not completed` })
      else node.completed = value
    }
    const type = text(r, 'TYPE')
    if (type !== null) {
      node.type = parseType(type)
      if (node.type === null) warnings.push({ row: r + 1, message: `Unknown type '${type}'; detected from structure instead` })
    }
    applyNote(r, node)
    const id = text(r, 'ID')
    if (id !== null) {
      if (UUID.test(id)) node.externalId = id.toLowerCase()
      else warnings.push({ row: r + 1, message: `Id '${id}' is not a valid id; ignored` })
    }
  }

  function applyNote(r: number, node: ImportNode) {
    const col = first('NOTE')
    if (col === null) return
    const note = cell(sheet, r, col).replace(/\r\n/g, '\n').replace(/\r/g, '\n')
    if (javaIsBlank(note)) return
    if (note.length > MAX_NOTE_LENGTH) {
      warnings.push({ row: r + 1, message: `The note of '${node.name}' is longer than ${MAX_NOTE_LENGTH.toLocaleString('en-US')} characters; skipped` })
      return
    }
    const format = text(r, 'NOTE_FORMAT')
    const parsed = format === null ? null : parseNoteFormat(format)
    if (format !== null && parsed === null) warnings.push({ row: r + 1, message: `Unknown note format '${format}'; detected from the content instead` })
    node.note = note
    node.noteFormat = parsed ?? guessNoteFormat(note)
  }

  // --- post-processing -----------------------------------------------------------------------

  function finish(node: ImportNode, depth: number, s: ImportStats, h: string[]) {
    const leaf = node.children.length === 0
    if (node.type === null) node.type = leaf ? 'TOPIC' : 'MODULE'
    const checkable = leaf && node.type === 'TOPIC'
    if (node.completed && !checkable) {
      warnings.push({
        row: node.row,
        message: `'${node.name}' ${leaf ? 'is a module' : 'has sub-items'}, so its tick is ignored; its progress is calculated from its contents`,
      })
      node.completed = false
    }
    if (node.type === 'MODULE') s.modules++
    else s.topics++
    if (checkable) {
      s.leafTopics++
      if (node.completed) s.completed++
    }
    if (node.note !== null) s.notes++
    let line = `${depth}|${node.type}|${node.name}|${node.description}|${node.priority}|${node.completed}`
    if (node.note !== null) line += `|${node.noteFormat}|${node.note}`
    h.push(line + '\n')
    for (const child of node.children) finish(child, depth + 1, s, h)
  }

  // --- helpers -------------------------------------------------------------------------------

  function nearestAbove(stk: (ImportNode | null)[], level: number): ImportNode | null {
    for (let l = Math.min(level, stk.length) - 1; l >= 0; l--) if (stk[l]) return stk[l]
    return null
  }

  function isBlankRow(r: number): boolean {
    return sheet.rows[r].every((c) => c == null || javaIsBlank(c))
  }

  function text(r: number, role: ColumnRole): string | null {
    const col = first(role)
    if (col === null) return null
    const v = javaStrip(cell(sheet, r, col))
    return v ? v : null
  }

  function first(role: ColumnRole): number | null {
    return columns.find((c) => c.role === role)?.index ?? null
  }

  function indexesOf(role: ColumnRole): number[] {
    return columns.filter((c) => c.role === role).map((c) => c.index)
  }

  function isHeaderLabel(value: string): boolean {
    const n = normalize(value)
    return alias(n) === 'DESCRIPTION' || columns.some((c) => normalize(c.header) === n)
  }
}

// --- value parsing -------------------------------------------------------------------------------

export function normalize(s: string | null | undefined): string {
  return s == null ? '' : collapseJavaSpaces(javaStrip(s).toLowerCase()).replace(/:$/, '')
}

export function cleanName(s: string | null | undefined): string {
  return s == null ? '' : javaStrip(javaStrip(s).replace(BULLETS, ''))
}

export function parseBoolean(s: string): boolean | null {
  switch (normalize(s)) {
    case 'true': case 'yes': case 'y': case '1': case 'x': case '✓': case '✔': case '✅': case 'done': case 'completed': case 'complete':
      return true
    case 'false': case 'no': case 'n': case '0': case '': case 'pending': case 'todo': case 'to do': case 'not done':
      return false
    default:
      return null
  }
}

export function parsePriority(s: string): Priority | null {
  switch (normalize(s)) {
    case 'must': case 'must have': case 'must-have': case 'high': return 'MUST'
    case 'should': case 'should have': case 'should-have': case 'medium': return 'SHOULD'
    case 'nice': case 'nice to have': case 'nice-to-have': case 'could': case 'low': return 'NICE'
    default: return null
  }
}

export function parseType(s: string): ItemType | null {
  switch (normalize(s)) {
    case 'module': case 'phase': case 'section': case 'chapter': return 'MODULE'
    case 'topic': case 'subtopic': case 'sub-topic': case 'lesson': return 'TOPIC'
    default: return null
  }
}

export function parseNoteFormat(s: string): NoteFormat | null {
  switch (normalize(s)) {
    case 'markdown': case 'md': return 'MARKDOWN'
    case 'html': case 'rich text': case 'rich-text': case 'richtext': return 'HTML'
    default: return null
  }
}

/** Rich-text notes start with an HTML block element; anything else is Markdown. */
export function guessNoteFormat(note: string): NoteFormat {
  return HTML_START.test(note) ? 'HTML' : 'MARKDOWN'
}

/** Every UUID found in an `id` column (an edited export), for the "already exists" check. */
export function collectIds(nodes: ImportNode[], into: Set<string> = new Set()): Set<string> {
  for (const n of nodes) {
    if (n.externalId) into.add(n.externalId)
    collectIds(n.children, into)
  }
  return into
}
