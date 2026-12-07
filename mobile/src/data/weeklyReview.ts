import type { Db } from '@/db/types'
import { addDays, today as todayLocal } from '@/domain/dates'
import { buildWeeklyReview, reviewSinceIso, type WeeklyReview } from '@/domain/weeklyReview'
import type { Minutes } from '@/domain/readingTime'
import { IS_LEAF_TOPIC } from './plans'
import { SAVED_PLAN_NAME } from './savedArticles'
import { readsByDay } from './shortRead'
import { loadStats } from './stats'

/** Everything for the weekly review screen, from the database plus the phone-only reading-time file. */
export async function loadWeeklyReview(db: Db, minutes: Minutes, audioIds: ReadonlySet<string>, goal: number, now: Date = new Date()): Promise<WeeklyReview> {
  const today = todayLocal(now)
  const since = reviewSinceIso(today)
  const [completions, reviewed, saved, reads, stats] = await Promise.all([
    db.all<{ created_at: string; completed_at: string }>(
      `SELECT i.created_at, i.completed_at FROM learning_item i
       WHERE i.is_completed = 1 AND i.completed_at IS NOT NULL AND i.completed_at >= ? AND ${IS_LEAF_TOPIC}`, [since]),
    db.all<{ at: string }>(
      `SELECT last_reviewed_at AS at FROM flashcard WHERE last_reviewed_at >= ?
       UNION ALL SELECT last_reviewed_at FROM item_review WHERE last_reviewed_at >= ?`, [since, since]),
    db.all<{ at: string }>(
      `SELECT i.created_at AS at FROM learning_item i JOIN learning_plan p ON p.id = i.plan_id
       WHERE p.name = ? COLLATE NOCASE AND i.item_type = 'TOPIC' AND i.created_at >= ?`, [SAVED_PLAN_NAME, since]),
    readsByDay(db, addDays(today, -13)),
    loadStats(db, goal, now),
  ])
  return buildWeeklyReview({
    today, minutes, audioIds, completions,
    reviewedAt: reviewed.map((r) => r.at), savedAt: saved.map((r) => r.at), reads,
    streak: stats.totals.currentStreak,
  })
}
