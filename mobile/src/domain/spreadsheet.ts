import { strFromU8, unzipSync } from 'fflate'
import { javaStrip } from './text'
import type { SheetData } from './importParser'

/**
 * Uploaded CSV / XLSX bytes → plain-text sheets. Port of backend importer/SpreadsheetReader:
 * CSV is UTF-8 (or Windows-1252 when not valid UTF-8), with a comma, semicolon or tab delimiter;
 * XLSX cells use their stored values (formulas are never evaluated).
 */

export class SpreadsheetError extends Error {}

/** One part of a workbook may not unpack to more than this (a crafted file could otherwise exhaust memory). */
const MAX_XLSX_PART_BYTES = 64 * 1024 * 1024

export function readSpreadsheet(fileName: string, bytes: Uint8Array): SheetData[] {
  const lower = fileName.toLowerCase()
  try {
    if (lower.endsWith('.xlsx')) return readXlsx(bytes)
    if (lower.endsWith('.csv') || lower.endsWith('.txt')) return [readCsvText(baseName(fileName), decode(bytes))]
  } catch (e) {
    throw new SpreadsheetError(`Could not read '${fileName}': ${e instanceof Error ? e.message : String(e)}`)
  }
  throw new SpreadsheetError('Unsupported file type. Choose a .csv or .xlsx file.')
}

/** Pasted text is read exactly like an uploaded CSV. */
export function readCsvText(name: string, text: string): SheetData {
  if (text.startsWith('﻿')) text = text.substring(1) // UTF-8 BOM written by Excel
  return { name, rows: parseCsv(text, guessDelimiter(text)) }
}

// --- CSV -----------------------------------------------------------------------------------------

/** Java String.trim(): drops chars ≤ U+0020 at both ends (what Commons CSV's trim does). */
function javaTrim(s: string): string {
  return s.replace(/^[\x00-\x20]+|[\x00-\x20]+$/g, '')
}

/**
 * RFC 4180 as Commons CSV's DEFAULT format reads it: a quote starts a quoted value only at the
 * start of a value, "" inside quotes is one quote, CR, LF and CRLF end a record, empty lines
 * are kept (as one empty value) and values are trimmed.
 */
export function parseCsv(text: string, delimiter: string): string[][] {
  const rows: string[][] = []
  let row: string[] = []
  let field = ''
  let inQuotes = false
  let started = false // the current record has content (so EOF ends it)
  for (let i = 0; i < text.length; i++) {
    const ch = text[i]
    if (inQuotes) {
      if (ch === '"') {
        if (text[i + 1] === '"') {
          field += '"'
          i++
        } else inQuotes = false
      } else field += ch
      continue
    }
    if (ch === '"' && javaTrim(field) === '') {
      inQuotes = true
      field = ''
      started = true
    } else if (ch === delimiter) {
      row.push(javaTrim(field))
      field = ''
      started = true
    } else if (ch === '\r' || ch === '\n') {
      row.push(javaTrim(field))
      rows.push(row)
      row = []
      field = ''
      started = false
      if (ch === '\r' && text[i + 1] === '\n') i++
    } else {
      field += ch
      started = true
    }
  }
  if (inQuotes) throw new SpreadsheetError('A quoted value is never closed (a stray " in the file). Fix or remove it and try again.')
  if (started || field !== '') {
    row.push(javaTrim(field))
    rows.push(row)
  }
  return rows
}

/** Comma, semicolon (European Excel) or tab, whichever is most frequent in the first non-blank line. */
export function guessDelimiter(text: string): string {
  const firstLine = text.split(/\r\n|\r|\n/).find((l) => l.trim() !== '') ?? ''
  const count = (c: string) => firstLine.split(c).length - 1
  let best = ','
  let bestCount = count(',')
  for (const candidate of [';', '\t']) {
    const n = count(candidate)
    if (n > bestCount) {
      best = candidate
      bestCount = n
    }
  }
  return best
}

/** UTF-8 if valid, otherwise Windows-1252 (what older Excel versions write). */
export function decode(bytes: Uint8Array): string {
  return decodeUtf8Strict(bytes) ?? decodeWindows1252(bytes)
}

function decodeUtf8Strict(b: Uint8Array): string | null {
  const parts: string[] = []
  let chunk: number[] = []
  const flush = () => {
    parts.push(String.fromCharCode(...chunk))
    chunk = []
  }
  for (let i = 0; i < b.length; ) {
    const c = b[i]
    let cp: number
    let need: number
    if (c < 0x80) {
      cp = c
      need = 0
    } else if (c >= 0xc2 && c <= 0xdf) {
      cp = c & 0x1f
      need = 1
    } else if (c >= 0xe0 && c <= 0xef) {
      cp = c & 0x0f
      need = 2
    } else if (c >= 0xf0 && c <= 0xf4) {
      cp = c & 0x07
      need = 3
    } else return null
    for (let k = 1; k <= need; k++) {
      const n = b[i + k]
      if (n === undefined || (n & 0xc0) !== 0x80) return null
      cp = (cp << 6) | (n & 0x3f)
    }
    if ((need === 2 && (cp < 0x800 || (cp >= 0xd800 && cp <= 0xdfff))) || (need === 3 && (cp < 0x10000 || cp > 0x10ffff))) return null
    if (cp > 0xffff) {
      cp -= 0x10000
      chunk.push(0xd800 + (cp >> 10), 0xdc00 + (cp & 0x3ff))
    } else chunk.push(cp)
    if (chunk.length > 8000) flush()
    i += need + 1
  }
  flush()
  return parts.join('')
}

const CP1252: Record<number, number> = {
  0x80: 0x20ac, 0x82: 0x201a, 0x83: 0x0192, 0x84: 0x201e, 0x85: 0x2026, 0x86: 0x2020, 0x87: 0x2021, 0x88: 0x02c6,
  0x89: 0x2030, 0x8a: 0x0160, 0x8b: 0x2039, 0x8c: 0x0152, 0x8e: 0x017d, 0x91: 0x2018, 0x92: 0x2019, 0x93: 0x201c,
  0x94: 0x201d, 0x95: 0x2022, 0x96: 0x2013, 0x97: 0x2014, 0x98: 0x02dc, 0x99: 0x2122, 0x9a: 0x0161, 0x9b: 0x203a,
  0x9c: 0x0153, 0x9e: 0x017e, 0x9f: 0x0178,
}

function decodeWindows1252(b: Uint8Array): string {
  let out = ''
  for (let i = 0; i < b.length; i++) out += String.fromCharCode(CP1252[b[i]] ?? b[i])
  return out
}

function baseName(fileName: string): string {
  const name = fileName.replace(/.*[/\\]/, '')
  const dot = name.lastIndexOf('.')
  return dot > 0 ? name.substring(0, dot) : name
}

// --- XLSX ----------------------------------------------------------------------------------------

function readXlsx(bytes: Uint8Array): SheetData[] {
  const files = unzipSync(bytes, { filter: (f) => (f.name.startsWith('xl/') && f.name.endsWith('.xml') || f.name.endsWith('.rels')) && f.originalSize <= MAX_XLSX_PART_BYTES })
  const text = (path: string): string | null => (files[path] ? strFromU8(files[path]) : null)
  const workbook = text('xl/workbook.xml')
  if (!workbook) throw new Error('not an Excel workbook (xl/workbook.xml missing)')

  const targets = new Map<string, string>()
  for (const m of (text('xl/_rels/workbook.xml.rels') ?? '').matchAll(/<Relationship\b([^>]*)\/?>/g)) {
    const id = attr(m[1], 'Id')
    const target = attr(m[1], 'Target')
    if (id && target) targets.set(id, target.startsWith('/') ? target.substring(1) : `xl/${target}`)
  }

  const shared: string[] = []
  for (const m of (text('xl/sharedStrings.xml') ?? '').matchAll(/<si\b[^>]*>([\s\S]*?)<\/si>|<si\b[^>]*\/>/g)) {
    shared.push(runText(m[1] ?? ''))
  }

  const sheets: SheetData[] = []
  for (const m of workbook.matchAll(/<sheet\b([^>]*)\/?>/g)) {
    const name = xmlDecode(attr(m[1], 'name') ?? `Sheet${sheets.length + 1}`)
    const relId = attr(m[1], 'r:id') ?? attr(m[1], 'id')
    const path = relId ? targets.get(relId) : undefined
    const xml = path ? text(path) : null
    sheets.push({ name, rows: xml ? sheetRows(xml, shared) : [] })
  }
  return sheets
}

function sheetRows(xml: string, shared: string[]): string[][] {
  const rows: string[][] = []
  let nextRow = 0
  for (const rm of xml.matchAll(/<row\b([^>]*?)(?:\/>|>([\s\S]*?)<\/row>)/g)) {
    const r = attr(rm[1], 'r')
    const index = r ? parseInt(r, 10) - 1 : nextRow
    while (rows.length < index) rows.push([])
    const cells: string[] = []
    let nextCol = 0
    for (const cm of (rm[2] ?? '').matchAll(/<c\b([^>]*?)(?:\/>|>([\s\S]*?)<\/c>)/g)) {
      const ref = attr(cm[1], 'r')
      const col = ref ? columnIndex(ref) : nextCol
      nextCol = col + 1
      while (cells.length < col) cells.push('')
      cells[col] = cellValue(attr(cm[1], 't'), cm[2] ?? '', shared)
    }
    rows[index] = cells
    nextRow = index + 1
  }
  return rows
}

function cellValue(type: string | null, inner: string, shared: string[]): string {
  const v = /<v\b[^>]*>([\s\S]*?)<\/v>/.exec(inner)?.[1]
  switch (type) {
    case 's':
      return javaStrip(shared[Number(v)] ?? '')
    case 'inlineStr':
      return javaStrip(runText(/<is\b[^>]*>([\s\S]*?)<\/is>/.exec(inner)?.[1] ?? ''))
    case 'str':
      return javaStrip(xmlDecode(v ?? ''))
    case 'b':
      return v === undefined ? '' : v.trim() === '1' ? 'TRUE' : 'FALSE'
    case 'e':
      return ''
    default: {
      if (v === undefined || v.trim() === '') return ''
      const d = Number(v)
      if (!Number.isFinite(d)) return javaStrip(xmlDecode(v))
      return String(d) // 3 → "3", 2.5 → "2.5" (like the desktop's number formatting)
    }
  }
}

/** Text of a shared or inline string: every <t> run, minus phonetic guides. */
function runText(si: string): string {
  const body = si.replace(/<rPh\b[\s\S]*?<\/rPh>/g, '')
  let out = ''
  for (const t of body.matchAll(/<t\b[^>]*>([\s\S]*?)<\/t>/g)) out += xmlDecode(t[1])
  return out
}

function columnIndex(ref: string): number {
  let n = 0
  for (const ch of ref.toUpperCase()) {
    const code = ch.charCodeAt(0)
    if (code < 65 || code > 90) break
    n = n * 26 + (code - 64)
  }
  return n - 1
}

function attr(attrs: string, name: string): string | null {
  const m = new RegExp(`(?:^|\\s)${name.replace(':', '\\:')}\\s*=\\s*("([^"]*)"|'([^']*)')`).exec(attrs)
  return m ? (m[2] ?? m[3]) : null
}

function xmlDecode(s: string): string {
  return s
    .replace(/_x([0-9A-Fa-f]{4})_/g, (_, h: string) => String.fromCharCode(parseInt(h, 16)))
    .replace(/&#x([0-9a-fA-F]+);/g, (_, h: string) => String.fromCodePoint(parseInt(h, 16)))
    .replace(/&#(\d+);/g, (_, d: string) => String.fromCodePoint(parseInt(d, 10)))
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"')
    .replace(/&apos;/g, "'")
    .replace(/&amp;/g, '&')
}
