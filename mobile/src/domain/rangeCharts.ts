import { addDays } from './dates'
import type { DayActivity } from './gamification'

/** The ranges both charts on the weekly review can show. */
export type RangeKey = 'week' | 'month' | 'quarter' | 'year'

export const RANGES: { key: RangeKey; label: string; days: number }[] = [
  { key: 'week', label: 'Week', days: 7 },
  { key: 'month', label: 'Month', days: 30 },
  { key: 'quarter', label: '3 months', days: 91 },
  { key: 'year', label: 'Year', days: 365 },
]

export const rangeDays = (key: RangeKey) => RANGES.find((r) => r.key === key)!.days
export const rangeLabel = (key: RangeKey) => RANGES.find((r) => r.key === key)!.label

/** Days per bar: a week or a month shows every day; longer ranges add days up per week so the bars stay readable. */
export const bucketDays = (key: RangeKey) => (key === 'quarter' || key === 'year' ? 7 : 1)

export interface Bar {
  /** first and last day this bar adds up (the same day for a daily bar) */
  start: string
  end: string
  actions: number
  activeDays: number
  /** the same stretch one range earlier (a year ago for the Year range), for the pale bar behind */
  prev: number
}

/**
 * Bars for a range, oldest first, ending today. Week and Month are one bar per day; 3 months and Year are one
 * bar per week (13 and 52 of them, so the Year covers the latest 364 days). Each bar also carries the total for
 * the same stretch one range earlier.
 */
export function barsFor(days: DayActivity[], today: string, key: RangeKey): { bars: Bar[]; bucket: number } {
  const bucket = bucketDays(key)
  const count = Math.floor(rangeDays(key) / bucket)
  const length = count * bucket
  const byDay = new Map(days.map((d) => [d.day, d.actions]))
  const sum = (from: string, to: string) => {
    let total = 0
    let active = 0
    for (let d = from; d <= to; d = addDays(d, 1)) {
      const n = byDay.get(d) ?? 0
      total += n
      if (n > 0) active++
    }
    return { total, active }
  }
  const bars: Bar[] = []
  for (let j = 0; j < count; j++) {
    const end = addDays(today, -(count - 1 - j) * bucket)
    const start = addDays(end, -(bucket - 1))
    const now = sum(start, end)
    const before = sum(addDays(start, -length), addDays(end, -length))
    bars.push({ start, end, actions: now.total, activeDays: now.active, prev: before.total })
  }
  return { bars, bucket }
}
