import { describe, expect, it } from 'vitest'
import { addDays } from '../src/domain/dates'
import { barsFor, rangeDays } from '../src/domain/rangeCharts'
import { axisTicks, buildTrend } from '../src/domain/yearTrend'

const today = '2026-12-06'
const days = (f: (d: string) => number, back = 800) =>
  Array.from({ length: back }, (_, i) => { const day = addDays(today, -(back - 1 - i)); return { day, actions: f(day) } })

describe('range charts', () => {
  it('week and month are one bar per day, ending today', () => {
    const { bars, bucket } = barsFor(days(() => 2), today, 'month')
    expect(bucket).toBe(1)
    expect(bars).toHaveLength(30)
    expect(bars.at(-1)!.end).toBe(today)
    expect(bars.every((b) => b.actions === 2 && b.prev === 2)).toBe(true)
  })

  it('3 months and year are one bar per week and add the days up', () => {
    const q = barsFor(days(() => 1), today, 'quarter')
    expect(q.bars).toHaveLength(13)
    expect(q.bars.every((b) => b.actions === 7 && b.activeDays === 7)).toBe(true)
    expect(barsFor(days(() => 1), today, 'year').bars).toHaveLength(52)
  })

  it('compares each bar with the same stretch one range earlier', () => {
    const data = days((d) => (d <= addDays(today, -91) ? 1 : 3))
    const { bars } = barsFor(data, today, 'quarter')
    expect(bars.at(-1)!.actions).toBe(21)
    expect(bars.at(-1)!.prev).toBe(7)
  })

  it('trend follows the range and starts at the first activity', () => {
    const t = buildTrend(days((d) => (d === addDays(today, -3) ? 5 : 0)), today, rangeDays('month'))!
    expect(t.from).toBe(addDays(today, -3))
    expect(t.points).toHaveLength(4)
    expect(t.trimmed).toBe(true)
    expect(buildTrend(days(() => 0), today, 7)).toBeNull()
  })

  it('axis labels: day numbers for short spans, months for long ones', () => {
    const short = axisTicks(days(() => 1, 30))
    expect(short.length).toBeGreaterThan(2)
    expect(short.length).toBeLessThanOrEqual(7)
    expect(axisTicks(days(() => 1, 365)).every((t) => /[A-Za-z]/.test(t.label))).toBe(true)
  })
})
