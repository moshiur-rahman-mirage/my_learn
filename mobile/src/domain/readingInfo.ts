/** Pure helpers of the reader screen: time-left estimate, chapter matching, brightness swipe, text export. */
import type { Bookmark, Highlight } from '@/domain/bookMarks'

export interface Pace { advanced: number; ms: number; lastT: number | null; lastF: number | null }
export const newPace = (): Pace => ({ advanced: 0, ms: 0, lastT: null, lastF: null })

/** A forward move bigger than this is a jump (slider, contents, search), not reading. */
const MAX_STEP = 0.04
/** Time between two moves longer than this is a break, not reading. */
const IDLE_MS = 5 * 60_000

/** Records a position; only small forward steps taken in reasonable time count as reading. */
export function recordPace(p: Pace, t: number, f: number): Pace {
  if (p.lastT == null || p.lastF == null) return { ...p, lastT: t, lastF: f }
  const dt = t - p.lastT
  const df = f - p.lastF
  if (df > 0 && df <= MAX_STEP && dt > 0 && dt <= IDLE_MS) return { advanced: p.advanced + df, ms: p.ms + dt, lastT: t, lastF: f }
  return { ...p, lastT: t, lastF: f }
}

/** Milliseconds left in the book at the pace measured so far; null until there is enough data. */
export function timeLeftMs(p: Pace, fraction: number): number | null {
  if (p.advanced < 0.004 || p.ms < 45_000) return null
  const left = ((1 - fraction) / (p.advanced / p.ms))
  return Number.isFinite(left) && left >= 0 && left < 100 * 3_600_000 ? left : null
}

export function formatLeft(ms: number): string {
  const min = Math.max(1, Math.round(ms / 60_000))
  if (min < 60) return `${min} min left`
  const h = Math.floor(min / 60)
  const m = min % 60
  return `${h} h${m ? ` ${m} min` : ''} left`
}

export function formatClock(d: Date): string {
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

/** Index of the contents entry the reader is in (by its label), or -1. */
export function matchChapter(toc: { label: string }[], label: string | null | undefined): number {
  const want = (label ?? '').trim().toLowerCase()
  if (!want) return -1
  return toc.findIndex((t) => t.label.trim().toLowerCase() === want)
}

/** Brightness after dragging `dy` pixels (up = brighter) on a screen `height` tall; a full-height drag is a full range. */
export function swipeBrightness(start: number, dy: number, height: number): number {
  const v = start - dy / Math.max(1, height * 0.7)
  return Math.min(1, Math.max(0.02, v))
}

/** "Define" searches the selected word; for longer selections the first word. */
export function defineUrl(text: string): string | null {
  const w = text.trim().split(/\s+/)[0]?.replace(/^[^\p{L}\p{N}]+|[^\p{L}\p{N}]+$/gu, '')
  return w ? `https://www.google.com/search?q=${encodeURIComponent(`define ${w}`)}` : null
}
export function translateUrl(text: string): string | null {
  const t = text.trim().slice(0, 1000)
  return t ? `https://translate.google.com/?sl=auto&tl=en&text=${encodeURIComponent(t)}&op=translate` : null
}

/** Plain text of highlights, notes and bookmarks, in reading order, for sharing. */
export function formatExport(title: string, author: string, highlights: Highlight[], bookmarks: Bookmark[] = []): string {
  const out: string[] = [author ? `${title} — ${author}` : title, '']
  if (highlights.length) {
    out.push('Highlights', '')
    for (const h of [...highlights].sort((a, b) => a.at - b.at)) {
      out.push(`“${h.text.trim()}”`)
      if (h.note?.trim()) out.push(`Note: ${h.note.trim()}`)
      out.push('')
    }
  }
  if (bookmarks.length) {
    out.push('Bookmarks', '')
    for (const b of bookmarks) out.push(`- ${b.label} (${Math.round(b.fraction * 100)}%)`)
    out.push('')
  }
  if (!highlights.length && !bookmarks.length) out.push('No highlights or notes yet.')
  return out.join('\n').trimEnd()
}
