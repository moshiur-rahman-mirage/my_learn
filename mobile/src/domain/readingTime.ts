/** Counts reading time from "activity" touches: the gap between two touches counts only if it is at most 2 minutes. */
export const MAX_GAP_MS = 2 * 60 * 1000

export type Minutes = Record<string, Record<string, number>> // bookId -> day (YYYY-MM-DD) -> milliseconds

export const dayKey = (t: number) => {
  const d = new Date(t)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

export interface Session { last: number | null }

/** Registers activity at `now`; returns the milliseconds to credit (0 after a long gap or for the first touch). */
export function touch(s: Session, now: number): number {
  const gap = s.last == null ? 0 : now - s.last
  s.last = now
  return gap > 0 && gap <= MAX_GAP_MS ? gap : 0
}

/** Adds `ms` to a day, splitting at midnight so a session across it lands on both days. */
export function addMs(m: Minutes, bookId: string, from: number, ms: number): Minutes {
  if (ms <= 0) return m
  const book = { ...(m[bookId] ?? {}) }
  let t = from, left = ms
  while (left > 0) {
    const d = new Date(t)
    const nextMidnight = new Date(d.getFullYear(), d.getMonth(), d.getDate() + 1).getTime()
    const part = Math.min(left, nextMidnight - t)
    const k = dayKey(t)
    book[k] = (book[k] ?? 0) + part
    t += part; left -= part
    if (part <= 0) break
  }
  return { ...m, [bookId]: book }
}

export const minutesOn = (m: Minutes, day: string, bookId?: string) =>
  Math.round(Object.entries(m).reduce((s, [id, days]) => s + (bookId && id !== bookId ? 0 : days[day] ?? 0), 0) / 60000)

export function parseMinutes(text: string): Minutes {
  try {
    const raw = (JSON.parse(text) as { days?: unknown })?.days
    const out: Minutes = {}
    if (!raw || typeof raw !== 'object') return out
    for (const [id, days] of Object.entries(raw)) {
      if (!/^[a-z0-9]{1,40}$/i.test(id) || !days || typeof days !== 'object') continue
      const clean: Record<string, number> = {}
      for (const [k, v] of Object.entries(days)) if (/^\d{4}-\d{2}-\d{2}$/.test(k) && typeof v === 'number' && Number.isFinite(v) && v > 0) clean[k] = v
      out[id] = clean
    }
    return out
  } catch { return {} }
}
