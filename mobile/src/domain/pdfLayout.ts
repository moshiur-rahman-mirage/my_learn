/** Pure geometry/text helpers for the PDF reader (renderer/pdf-scroll.js imports this file too). Coordinates are y-down viewport units. */

export interface TextBox { str: string; x: number; y: number; w: number; h: number }
export interface CropBox { l: number; t: number; r: number; b: number } // fractions trimmed from each side

/** A title from page 1: the run of consecutive items with the largest font height in the top half. */
export function extractTitle(items: TextBox[], pageHeight: number): string {
  const top = items.filter((it) => it.str.trim() && it.h > 0 && it.y <= pageHeight / 2)
  if (!top.length) return ''
  const maxH = Math.max(...top.map((it) => it.h))
  const same = (it: TextBox) => Math.abs(it.h - maxH) <= Math.max(0.5, maxH * 0.06)
  const run: string[] = []
  for (const it of items) {
    if (!it.str.trim()) continue
    if (it.y <= pageHeight / 2 && it.h > 0 && same(it)) run.push(it.str)
    else if (run.length) break
  }
  const t = run.join(' ').replace(/\s+/g, ' ').trim().slice(0, 120).trim()
  return t.length < 3 || /^[\d\s.\-–—]+$/.test(t) ? '' : t
}

/** Smallest box holding non-white pixels (RGBA buffer), as fractions of the image; null if blank. Isolated specks are ignored. */
export function detectContentBox(px: ArrayLike<number>, w: number, h: number, threshold = 240): CropBox | null {
  const rows = new Array<number>(h).fill(0)
  const cols = new Array<number>(w).fill(0)
  for (let y = 0; y < h; y++) {
    for (let x = 0; x < w; x++) {
      const i = (y * w + x) * 4
      if (px[i + 3] === 0) continue
      if (px[i] < threshold || px[i + 1] < threshold || px[i + 2] < threshold) { rows[y]++; cols[x]++ }
    }
  }
  const minHits = 2
  const first = (a: number[]) => a.findIndex((v) => v >= minHits)
  const t = first(rows), l = first(cols)
  if (t < 0 || l < 0) return null
  const b = h - 1 - [...rows].reverse().findIndex((v) => v >= minHits)
  const r = w - 1 - [...cols].reverse().findIndex((v) => v >= minHits)
  return { l: l / w, t: t / h, r: (w - 1 - r) / w, b: (h - 1 - b) / h }
}

const median = (a: number[]) => {
  const s = [...a].sort((x, y) => x - y)
  const m = s.length >> 1
  return s.length % 2 ? s[m] : (s[m - 1] + s[m]) / 2
}

/** One stable crop for the whole book: the median of every side, a little padding, and null when it would trim under 3%. */
export function medianCrop(boxes: (CropBox | null)[], pad = 0.012): CropBox | null {
  const ok = boxes.filter((b): b is CropBox => !!b)
  if (!ok.length) return null
  const g = (k: keyof CropBox) => Math.max(0, Math.min(0.4, median(ok.map((b) => b[k])) - pad))
  const c = { l: g('l'), t: g('t'), r: g('r'), b: g('b') }
  return 1 - c.l - c.r > 0.98 && 1 - c.t - c.b > 0.98 ? null : c
}

/** Left/right bounds of the text column around (x, y): lines near the tap are merged when their x ranges touch. */
export function columnBounds(items: TextBox[], x: number, y: number, pageWidth: number, pageHeight: number): { left: number; right: number } | null {
  const near = items.filter((it) => it.str.trim() && it.w > 0 && Math.abs(it.y - y) <= pageHeight * 0.22)
  if (!near.length) return null
  const gap = pageWidth * 0.03
  const ranges = near.map((it) => [it.x, it.x + it.w] as [number, number]).sort((a, b) => a[0] - b[0])
  const merged: [number, number][] = []
  for (const r of ranges) {
    const last = merged[merged.length - 1]
    if (last && r[0] <= last[1] + gap) last[1] = Math.max(last[1], r[1])
    else merged.push([r[0], r[1]])
  }
  let best = merged[0], bd = Infinity
  for (const m of merged) {
    const d = x < m[0] ? m[0] - x : x > m[1] ? x - m[1] : 0
    if (d < bd) { bd = d; best = m }
  }
  return { left: best[0], right: best[1] }
}

/** Zoom that makes a column fill the screen (`colFrac` = column width as a share of the sheet width); 2.2 when no good column. */
export function smartZoom(colFrac: number | null, max: number): number {
  if (colFrac == null || colFrac <= 0) return 2.2
  const z = 0.96 / colFrac
  return z < 1.25 ? 2.2 : Math.min(max, z)
}
