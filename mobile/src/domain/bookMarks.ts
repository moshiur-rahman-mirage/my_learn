/** Pure helpers for a book's bookmarks and highlights (stored on the book record in library.json). */
export interface Bookmark { id: string; cfi: string; label: string; fraction: number; at: number; note?: string }
export const HIGHLIGHT_COLORS = ['#f2c744', '#6fcf97', '#56b4e9', '#f2a1c0'] as const
export interface Highlight { cfi: string; text: string; color: string; at: number; note?: string }

/** Two PDF positions ('pdf:<page>:<offset>') count as the same mark when on the same page. */
export function sameSpot(a: string, b: string): boolean {
  if (a === b) return true
  const pa = /^pdf:(\d+):/.exec(a)
  const pb = /^pdf:(\d+):/.exec(b)
  return !!pa && !!pb && pa[1] === pb[1]
}

export function findBookmark(list: Bookmark[], cfi: string | null | undefined): Bookmark | undefined {
  return cfi ? list.find((b) => sameSpot(b.cfi, cfi)) : undefined
}

/** Adds a bookmark at `cfi`, or removes the one already there. */
export function toggleBookmark(list: Bookmark[], cfi: string, label: string, fraction: number, at: number): Bookmark[] {
  const hit = findBookmark(list, cfi)
  if (hit) return list.filter((b) => b !== hit)
  const id = `${at.toString(36)}${Math.random().toString(36).slice(2, 6)}`
  return [...list, { id, cfi, label: label || 'Bookmark', fraction, at }].sort((a, b) => a.fraction - b.fraction)
}

export const removeBookmark = (list: Bookmark[], id: string): Bookmark[] => list.filter((b) => b.id !== id)

/** Adds a highlight, replacing one with the same cfi (so recolouring doesn't duplicate). */
export function addHighlight(list: Highlight[], h: Highlight): Highlight[] {
  return [...list.filter((x) => x.cfi !== h.cfi), h]
}
export const removeHighlight = (list: Highlight[], cfi: string): Highlight[] => list.filter((h) => h.cfi !== cfi)

/** Tolerant reader for old or damaged library records. */
export function cleanBookmarks(raw: unknown): Bookmark[] {
  if (!Array.isArray(raw)) return []
  return raw.filter((b): b is Bookmark => !!b && typeof b.id === 'string' && typeof b.cfi === 'string')
    .map((b) => ({ ...b, label: String(b.label ?? ''), fraction: Number(b.fraction) || 0, at: Number(b.at) || 0 }))
}
export function cleanHighlights(raw: unknown): Highlight[] {
  if (!Array.isArray(raw)) return []
  return raw.filter((h): h is Highlight => !!h && typeof h.cfi === 'string')
    .map((h) => ({ cfi: h.cfi, text: String(h.text ?? ''), color: typeof h.color === 'string' ? h.color : HIGHLIGHT_COLORS[0], at: Number(h.at) || 0, ...(typeof h.note === 'string' && h.note ? { note: h.note.slice(0, 2000) } : {}) }))
}
