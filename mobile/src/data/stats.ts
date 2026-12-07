import type { Db } from '@/db/types'
import { addDays, formatDay, today as todayLocal } from '@/domain/dates'
import { badgesOf, levelOf, xpOf, type Badge, type DayActivity, type LearningTotals, type Level } from '@/domain/gamification'
import { bestStreak, currentStreak, IMPORTED_TOLERANCE_MS } from '@/domain/today'
import { IS_LEAF_TOPIC } from './plans'
import { readsByDay } from './shortRead'

export interface LearningStats {
  totals: LearningTotals
  xp: number
  level: Level
  badges: Badge[]
  goal: number
  actionsToday: number
  /** the last 7 days, oldest first, today last */
  week: DayActivity[]
  /** topics completed per day over the last 7 days, oldest first */
  topicsWeek: DayActivity[]
}

/** Local calendar day of a stored UTC timestamp. */
const dayOf = (iso: string) => formatDay(new Date(iso))

/** Activity by local calendar day for one year, using timestamps the database still retains. */
export async function loadYearActivity(db: Db, year: number): Promise<DayActivity[]> {
  if (!Number.isInteger(year) || year < 1 || year > 9998) throw new RangeError('Activity year must be between 1 and 9998.')

  const start = new Date(0)
  start.setFullYear(year, 0, 1)
  start.setHours(0, 0, 0, 0)
  const end = new Date(start)
  end.setFullYear(year + 1, 0, 1)
  const from = start.toISOString()
  const until = end.toISOString()

  const [completions, reviews, reads] = await Promise.all([
    db.all<{ created_at: string; completed_at: string }>(
      `SELECT i.created_at, i.completed_at FROM learning_item i
       WHERE i.is_completed = 1 AND i.completed_at IS NOT NULL
         AND i.completed_at >= ? AND i.completed_at < ? AND ${IS_LEAF_TOPIC}`,
      [from, until],
    ),
    db.all<{ at: string }>(
      `SELECT last_reviewed_at AS at FROM flashcard WHERE last_reviewed_at >= ? AND last_reviewed_at < ?
       UNION ALL
       SELECT last_reviewed_at AS at FROM item_review WHERE last_reviewed_at >= ? AND last_reviewed_at < ?`,
      [from, until, from, until],
    ),
    readsByDay(db, `${String(year).padStart(4, '0')}-01-01`),
  ])

  const actions = new Map<string, number>()
  for (const completion of completions) {
    if (Math.abs(Date.parse(completion.completed_at) - Date.parse(completion.created_at)) <= IMPORTED_TOLERANCE_MS) continue
    const day = dayOf(completion.completed_at)
    actions.set(day, (actions.get(day) ?? 0) + 1)
  }
  for (const [day, n] of reads) {
    if (day.startsWith(String(year).padStart(4, '0'))) actions.set(day, (actions.get(day) ?? 0) + n)
  }
  for (const review of reviews) {
    const day = dayOf(review.at)
    actions.set(day, (actions.get(day) ?? 0) + 1)
  }

  const days: DayActivity[] = []
  for (const date = new Date(start); date < end; date.setDate(date.getDate() + 1)) {
    const day = formatDay(date)
    days.push({ day, actions: actions.get(day) ?? 0 })
  }
  return days
}

/**
 * Stats for the dashboard and profile. Past days count topics you completed and the last review of
 * each card/topic (only the latest review time is stored); today is exact enough for a daily goal.
 */
export async function loadStats(db: Db, goal: number, now: Date = new Date()): Promise<LearningStats> {
  const day = todayLocal(now)
  const weekStart = addDays(day, -6)
  const since = new Date(now.getTime() - 8 * 86_400_000).toISOString()

  const completions = await db.all<{ created_at: string; completed_at: string }>(
    `SELECT i.created_at, i.completed_at FROM learning_item i WHERE i.is_completed = 1 AND i.completed_at IS NOT NULL AND ${IS_LEAF_TOPIC}`,
  )
  const mine = completions.filter((c) => Math.abs(Date.parse(c.completed_at) - Date.parse(c.created_at)) > IMPORTED_TOLERANCE_MS)
  const reviewed = await db.all<{ at: string }>(
    `SELECT last_reviewed_at AS at FROM flashcard WHERE last_reviewed_at >= ?
     UNION ALL SELECT last_reviewed_at FROM item_review WHERE last_reviewed_at >= ?`,
    [since, since],
  )

  const topicDays = new Map<string, number>()
  const actionDays = new Map<string, number>()
  for (const c of mine) {
    const d = dayOf(c.completed_at)
    topicDays.set(d, (topicDays.get(d) ?? 0) + 1)
    actionDays.set(d, (actionDays.get(d) ?? 0) + 1)
  }
  for (const r of reviewed) {
    const d = dayOf(r.at)
    actionDays.set(d, (actionDays.get(d) ?? 0) + 1)
  }
  // notes read to the end count as a learning action too (kept for every day, so they also hold up streaks)
  const reads = await readsByDay(db)
  let readsTotal = 0
  for (const [d, n] of reads) {
    actionDays.set(d, (actionDays.get(d) ?? 0) + n)
    readsTotal += n
  }
  const activeDays = new Set([...actionDays.keys()])

  const week: DayActivity[] = []
  const topicsWeek: DayActivity[] = []
  for (let d = weekStart; d <= day; d = addDays(d, 1)) {
    week.push({ day: d, actions: actionDays.get(d) ?? 0 })
    topicsWeek.push({ day: d, actions: topicDays.get(d) ?? 0 })
  }

  const [notes, cardStages, reviewStages, finished] = await Promise.all([
    // notes you wrote: saved at least a minute after their topic was created (imported plans
    // arrive with their notes in the same instant, and those aren't your work)
    db.first<{ n: number }>(
      `SELECT COUNT(*) AS n FROM item_note n JOIN learning_item i ON i.id = n.item_id
       WHERE (julianday(n.updated_at) - julianday(i.created_at)) * 86400 > 60`,
    ),
    // levels the cards hold now, plus levels earned before an "Again" reset them (flashcards.ts)
    db.first<{ n: number }>(
      `SELECT COALESCE((SELECT SUM(stage) FROM flashcard), 0)
            + COALESCE((SELECT CAST(value AS INTEGER) FROM app_meta WHERE key = 'card_levels_banked'), 0) AS n`,
    ),
    db.first<{ n: number }>(
      // topics still under review: their stage; topics done and no longer under review: all 3 stages passed
      `SELECT COALESCE((SELECT SUM(stage) FROM item_review), 0)
            + 3 * (SELECT COUNT(*) FROM learning_item i WHERE i.is_completed = 1 AND ${IS_LEAF_TOPIC}
                   AND abs(julianday(i.completed_at) - julianday(i.created_at)) * 86400 > 5
                   AND NOT EXISTS (SELECT 1 FROM item_review r WHERE r.item_id = i.id)
                   AND i.completed_at < ?) AS n`,
      [new Date(now.getTime() - 37 * 86_400_000).toISOString()], // finished reviews take at least 1+7+30 days
    ),
    db.first<{ n: number }>(
      `SELECT COUNT(*) AS n FROM (
         SELECT i.plan_id FROM learning_item i WHERE ${IS_LEAF_TOPIC}
         GROUP BY i.plan_id HAVING COUNT(*) > 0 AND SUM(i.is_completed) = COUNT(*)
           -- you finished it: at least one topic ticked here, not arriving ticked with an import
           AND SUM(CASE WHEN i.is_completed = 1 AND abs(julianday(i.completed_at) - julianday(i.created_at)) * 86400 > 5 THEN 1 ELSE 0 END) > 0)`,
    ),
  ])

  const totals: LearningTotals = {
    topicsDone: mine.length,
    notes: notes?.n ?? 0,
    reviewStages: reviewStages?.n ?? 0,
    cardStages: cardStages?.n ?? 0,
    plansFinished: finished?.n ?? 0,
    reads: readsTotal,
    currentStreak: currentStreak(activeDays, day),
    bestStreak: bestStreak(activeDays),
  }
  const xp = xpOf(totals)
  return {
    totals, xp, level: levelOf(xp), badges: badgesOf(totals), goal,
    actionsToday: actionDays.get(day) ?? 0, week, topicsWeek,
  }
}
