import { addDays } from './dates'
import type { DayActivity } from './gamification'

/** How many days back the trend looks. */
export const TREND_DAYS = 365

export interface TrendPoint {
  day: string
  /** learning actions that day */
  actions: number
  /** actions in the 7 days ending that day (fewer days at the very start) */
  sum7: number
  /** sum7 per day over the days counted, the smooth line the chart draws */
  avg7: number
}

export interface Trend {
  /** first and last day drawn */
  from: string
  to: string
  points: TrendPoint[]
  total: number
  activeDays: number
  /** the best 7-day stretch: it ends on `end` and holds `sum` actions */
  best: { end: string; sum: number }
  /** actions per day over the days drawn */
  perDay: number
  /** the chart starts at your first activity when that is less than a year ago */
  trimmed: boolean
}

/**
 * The last 365 days of learning actions as a smooth line (a 7-day moving average, so one busy or
 * empty day doesn't zigzag it). If there is less than a year of data, it starts at the first day with
 * activity instead of drawing a long flat zero. Returns null when there is no activity at all.
 */
export function buildTrend(days: DayActivity[], today: string, span: number = TREND_DAYS): Trend | null {
  const byDay = new Map(days.map((d) => [d.day, d.actions]))
  const windowStart = addDays(today, -(span - 1))

  let first: string | null = null
  for (let d = windowStart; d <= today; d = addDays(d, 1)) {
    if ((byDay.get(d) ?? 0) > 0) { first = d; break }
  }
  if (first === null) return null

  const points: TrendPoint[] = []
  const window: number[] = []
  let sum = 0
  let total = 0
  let activeDays = 0
  let best = { end: first, sum: 0 }
  for (let d = first; d <= today; d = addDays(d, 1)) {
    const actions = byDay.get(d) ?? 0
    window.push(actions)
    sum += actions
    if (window.length > 7) sum -= window[window.length - 8]
    const counted = Math.min(7, window.length)
    total += actions
    if (actions > 0) activeDays++
    if (sum > best.sum) best = { end: d, sum }
    points.push({ day: d, actions, sum7: sum, avg7: sum / counted })
  }
  return {
    from: first, to: today, points, total, activeDays, best,
    perDay: total / points.length,
    trimmed: first > windowStart,
  }
}

/** "Jan", "Feb" … for the x axis: the index of each point that starts a month, thinned so labels never touch. */
export function monthTicks(points: { day: string }[], minGap: number): { index: number; label: string }[] {
  const out: { index: number; label: string }[] = []
  let last = -Infinity
  points.forEach((p, i) => {
    if (p.day.endsWith('-01') && i - last >= minGap) {
      const [y, m] = p.day.split('-').map(Number)
      out.push({ index: i, label: new Date(y, m - 1, 1).toLocaleDateString(undefined, { month: 'short' }) })
      last = i
    }
  })
  return out
}

/** Axis labels for any span: day numbers for a month or less, month names for longer. */
export function axisTicks(points: { day: string }[]): { index: number; label: string }[] {
  const n = points.length
  if (n > 35) return monthTicks(points, Math.max(1, Math.round(n / 8)))
  const step = n <= 8 ? 1 : Math.ceil(n / 6)
  const out: { index: number; label: string }[] = []
  for (let i = n - 1; i >= 0; i -= step) {
    const [y, m, d] = points[i].day.split('-').map(Number)
    out.unshift({ index: i, label: new Date(y, m - 1, d).toLocaleDateString(undefined, n <= 8 ? { weekday: 'short' } : { day: 'numeric', month: 'short' }) })
  }
  return out
}
