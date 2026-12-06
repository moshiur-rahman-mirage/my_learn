import { addDays, formatDay } from './dates'
import { IMPORTED_TOLERANCE_MS } from './today'
import type { Minutes } from './readingTime'

/** The weekly review compares the last 7 days (today included) with the 7 days before them. */
export interface WeekCounts {
  /** minutes spent reading e-books and notes in the reader */
  readMin: number
  /** minutes spent listening to audiobooks */
  listenMin: number
  topics: number
  /** flashcards and topic reviews last reviewed in this period (only each card's latest review is stored) */
  cards: number
  articles: number
  /** notes read to the end */
  notesRead: number
  /** days with any learning action */
  activeDays: number
}

/** One day of the charts: learning actions (topics ticked, cards and topics reviewed, notes read) and minutes read or listened. */
export interface DayPoint {
  day: string
  /** topics + cards + notes */
  actions: number
  topics: number
  cards: number
  notes: number
  minutes: number
}

export interface WeeklyReview {
  from: string
  to: string
  thisWeek: WeekCounts
  lastWeek: WeekCounts
  /** the 7 days of this week and of last week, oldest first, for the daily chart */
  daily: DayPoint[]
  lastDaily: DayPoint[]
  streak: number
}

export interface WeekInputs {
  today: string
  minutes: Minutes
  /** ids of audiobooks, so their time counts as listening */
  audioIds: ReadonlySet<string>
  completions: { created_at: string; completed_at: string }[]
  reviewedAt: string[]
  savedAt: string[]
  reads: ReadonlyMap<string, number>
  streak: number
}

export const localDay = (iso: string) => formatDay(new Date(iso))

/** [start, end] local days of this week and of last week. */
export function weekRanges(today: string) {
  return {
    thisWeek: { start: addDays(today, -6), end: today },
    lastWeek: { start: addDays(today, -13), end: addDays(today, -7) },
  }
}

const inRange = (day: string, r: { start: string; end: string }) => day >= r.start && day <= r.end

/** Start (inclusive) of the oldest day the review looks at, as an ISO timestamp for SQL filters. */
export function reviewSinceIso(today: string): string {
  const [y, m, d] = weekRanges(today).lastWeek.start.split('-').map(Number)
  return new Date(y, m - 1, d, 0, 0, 0, 0).toISOString()
}

export function buildWeeklyReview(i: WeekInputs): WeeklyReview {
  const ranges = weekRanges(i.today)
  const count = (r: { start: string; end: string }): WeekCounts => {
    let readMs = 0, listenMs = 0
    for (const [id, days] of Object.entries(i.minutes)) {
      for (const [day, ms] of Object.entries(days)) {
        if (!inRange(day, r)) continue
        if (i.audioIds.has(id)) listenMs += ms; else readMs += ms
      }
    }
    const active = new Set<string>()
    let topics = 0
    for (const c of i.completions) {
      if (Math.abs(Date.parse(c.completed_at) - Date.parse(c.created_at)) <= IMPORTED_TOLERANCE_MS) continue // came in ticked from an import
      const d = localDay(c.completed_at)
      if (inRange(d, r)) { topics++; active.add(d) }
    }
    let cards = 0
    for (const at of i.reviewedAt) { const d = localDay(at); if (inRange(d, r)) { cards++; active.add(d) } }
    let articles = 0
    for (const at of i.savedAt) if (inRange(localDay(at), r)) articles++
    let notesRead = 0
    for (const [d, n] of i.reads) if (inRange(d, r)) { notesRead += n; active.add(d) }
    return { readMin: Math.round(readMs / 60000), listenMin: Math.round(listenMs / 60000), topics, cards, articles, notesRead, activeDays: active.size }
  }
  /** every day of a range, oldest first, with what was done that day */
  const series = (r: { start: string; end: string }): DayPoint[] => {
    const bump = (m: Map<string, number>, d: string, n = 1) => m.set(d, (m.get(d) ?? 0) + n)
    const topics = new Map<string, number>()
    const cards = new Map<string, number>()
    const notes = new Map<string, number>()
    const ms = new Map<string, number>()
    for (const c of i.completions) {
      if (Math.abs(Date.parse(c.completed_at) - Date.parse(c.created_at)) <= IMPORTED_TOLERANCE_MS) continue
      bump(topics, localDay(c.completed_at))
    }
    for (const at of i.reviewedAt) bump(cards, localDay(at))
    for (const [d, n] of i.reads) bump(notes, d, n)
    for (const days of Object.values(i.minutes)) for (const [d, t] of Object.entries(days)) bump(ms, d, t)
    const out: DayPoint[] = []
    for (let d = r.start; d <= r.end; d = addDays(d, 1)) {
      const t = topics.get(d) ?? 0, c = cards.get(d) ?? 0, n = notes.get(d) ?? 0
      out.push({ day: d, actions: t + c + n, topics: t, cards: c, notes: n, minutes: Math.round((ms.get(d) ?? 0) / 60000) })
    }
    return out
  }
  return {
    from: ranges.thisWeek.start, to: ranges.thisWeek.end,
    thisWeek: count(ranges.thisWeek), lastWeek: count(ranges.lastWeek),
    daily: series(ranges.thisWeek), lastDaily: series(ranges.lastWeek), streak: i.streak,
  }
}

/** "+12", "-3", "same", or "new" when last week had none. */
export function changeLabel(now: number, before: number): string {
  if (now === before) return 'same as last week'
  if (before === 0) return 'new this week'
  const diff = now - before
  return `${diff > 0 ? '+' : '−'}${Math.abs(diff)} vs last week`
}

export function minutesLabel(min: number): string {
  if (min < 60) return `${min} min`
  const h = Math.floor(min / 60)
  const m = min % 60
  return m ? `${h} h ${m} min` : `${h} h`
}

/** A round top for the y-axis so the grid lines fall on tidy numbers (4, 8, 12 ...). */
export function niceMax(n: number): number {
  if (n <= 4) return 4
  const step = n <= 12 ? 4 : n <= 30 ? 10 : 20
  return Math.ceil(n / step) * step
}
