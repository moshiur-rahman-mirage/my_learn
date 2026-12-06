/**
 * Highlights and notes on a note or article (the Markdown reader). A highlight remembers the selected
 * text plus a few characters on each side, so it can be found again in the rendered page even after the
 * note was edited a little. Pure: the page (renderer/main.ts) and the tests use the same functions.
 */
export const HL_COLORS = ['yellow', 'green', 'blue', 'pink'] as const
export type HlColor = (typeof HL_COLORS)[number]
/** The swatch for each colour, shared by the selection bar and the lists. */
export const HL_SWATCH: Record<HlColor, string> = { yellow: '#f2c744', green: '#6fcf97', blue: '#56b4e9', pink: '#f2a1c0' }

export const MAX_HL_TEXT = 2000
export const MAX_HL_NOTE = 1000
export const MAX_HL_CONTEXT = 40
export const MAX_HL_PER_ITEM = 300

export interface NoteHighlight {
  id: string
  /** the selected text exactly as it is in the page */
  text: string
  before: string
  after: string
  color: HlColor
  note: string | null
  /** ISO time */
  createdAt: string
}

/** What the page needs to draw one highlight. */
export interface HlMark {
  id: string
  text: string
  before: string
  after: string
  color: HlColor
  hasNote: boolean
}

export const isHlColor = (v: unknown): v is HlColor => typeof v === 'string' && (HL_COLORS as readonly string[]).includes(v)

const str = (v: unknown, max: number): string => (typeof v === 'string' ? v.slice(0, max) : '')

/** Tolerant reader for the stored list (damaged or hand-edited values are dropped, never thrown on). */
export function cleanHighlights(raw: unknown): NoteHighlight[] {
  if (!Array.isArray(raw)) return []
  const out: NoteHighlight[] = []
  const seen = new Set<string>()
  for (const h of raw) {
    if (!h || typeof h !== 'object') continue
    const id = str(h.id, 40)
    const text = str(h.text, MAX_HL_TEXT)
    if (!id || !text.trim() || seen.has(id)) continue
    seen.add(id)
    const note = str(h.note, MAX_HL_NOTE).trim()
    out.push({
      id, text,
      before: str(h.before, MAX_HL_CONTEXT), after: str(h.after, MAX_HL_CONTEXT),
      color: isHlColor(h.color) ? h.color : 'yellow',
      note: note || null,
      createdAt: str(h.createdAt, 40),
    })
    if (out.length >= MAX_HL_PER_ITEM) break
  }
  return out
}

export function toMarks(list: NoteHighlight[]): HlMark[] {
  return list.map((h) => ({ id: h.id, text: h.text, before: h.before, after: h.after, color: h.color, hasNote: !!h.note }))
}

function commonSuffix(a: string, b: string): number {
  let n = 0
  while (n < a.length && n < b.length && a[a.length - 1 - n] === b[b.length - 1 - n]) n++
  return n
}

function commonPrefix(a: string, b: string): number {
  let n = 0
  while (n < a.length && n < b.length && a[n] === b[n]) n++
  return n
}

/**
 * Where a highlight is in the page text: the occurrence of its text whose surroundings match best
 * (the same sentence can appear twice). null when the text is not in the page any more.
 */
export function locateHighlight(full: string, h: { text: string; before: string; after: string }): { start: number; end: number } | null {
  if (!h.text) return null
  let best = -1
  let bestScore = -1
  for (let at = full.indexOf(h.text); at !== -1; at = full.indexOf(h.text, at + 1)) {
    const score = commonSuffix(full.slice(Math.max(0, at - h.before.length), at), h.before) + commonPrefix(full.slice(at + h.text.length, at + h.text.length + h.after.length), h.after)
    if (score > bestScore) { best = at; bestScore = score }
    if (bestScore >= h.before.length + h.after.length) break
  }
  return best === -1 ? null : { start: best, end: best + h.text.length }
}

/** The page positions to paint, in reading order, without overlaps (an earlier highlight wins over a later one it crosses). */
export function resolveRanges(full: string, list: { id: string; text: string; before: string; after: string }[]): { id: string; start: number; end: number }[] {
  const taken: { id: string; start: number; end: number }[] = []
  for (const h of list) {
    const r = locateHighlight(full, h)
    if (!r) continue
    if (taken.some((t) => r.start < t.end && t.start < r.end)) continue
    taken.push({ id: h.id, ...r })
  }
  return taken.sort((a, b) => a.start - b.start)
}

/** A new id: time plus a few random characters. */
export function newHighlightId(now: number = Date.now()): string {
  return `${now.toString(36)}${Math.random().toString(36).slice(2, 7)}`
}

/** The highlights of an item as Markdown text to share: quotes with their notes. */
export function highlightsMarkdown(title: string, list: NoteHighlight[]): string {
  const lines = [`# Highlights: ${title}`, '']
  for (const h of list) {
    lines.push(`> ${h.text.replace(/\s+/g, ' ').trim()}`)
    if (h.note) lines.push('', h.note)
    lines.push('')
  }
  return lines.join('\n').trimEnd() + '\n'
}
