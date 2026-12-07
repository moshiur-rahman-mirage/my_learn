import type { Db } from '@/db/types'
import { addDays, today as todayLocal } from '@/domain/dates'
import { activeDays, bestStreak, completedBetween, currentStreak, nextTopics, type LeafTimes, type NextTopic } from '@/domain/today'
import { buildTree } from '@/domain/tree'
import { IS_LEAF_TOPIC } from './plans'
import { countDueCards } from './flashcards'
import { dueReviews, type DueReview } from './reviews'
import { planItems } from './tree'

export interface PlanNext {
  planId: number
  planName: string
  topics: NextTopic[]
}

export interface Today {
  dueReviews: DueReview[]
  dueCards: number
  nextUp: PlanNext[]
  minutesToday: number
  minutesLast7Days: number
  completedToday: number
  completedLast7Days: number
  currentStreak: number
  bestStreak: number
}

/** What to do today: due reviews and cards, the next topics of each active plan, and streaks (TodayService). */
export async function loadToday(db: Db, now: Date = new Date()): Promise<Today> {
  const day = todayLocal(now)
  const plans = await db.all<{ id: number; name: string }>("SELECT id, name FROM learning_plan WHERE status = 'ACTIVE' ORDER BY lower(name)")
  const nextUp: PlanNext[] = []
  for (const p of plans) {
    const topics = nextTopics(buildTree(await planItems(db, p.id)))
    if (topics.length) nextUp.push({ planId: p.id, planName: p.name, topics })
  }

  const startOfToday = new Date(now.getFullYear(), now.getMonth(), now.getDate()).toISOString()
  const weekAgo = new Date(now.getTime() - 7 * 86_400_000).toISOString()
  const minutes = await db.first<{ today: number; week: number }>(
    `SELECT COALESCE(SUM(CASE WHEN logged_at >= ? THEN minutes END), 0) AS today,
            COALESCE(SUM(CASE WHEN logged_at >= ? THEN minutes END), 0) AS week FROM time_log`,
    [startOfToday, weekAgo],
  )
  const leaves = await db.all<{ createdAt: string; completedAt: string | null }>(
    `SELECT i.created_at AS createdAt, i.completed_at AS completedAt FROM learning_item i
     WHERE i.is_completed = 1 AND ${IS_LEAF_TOPIC}`,
  )
  const cards = await db.first<{ n: number }>(
    `SELECT COUNT(*) AS n FROM flashcard f JOIN learning_item i ON i.id = f.item_id JOIN learning_plan p ON p.id = i.plan_id
     WHERE p.status = 'ACTIVE' AND f.due_on <= ?`,
    [day],
  )
  const days = activeDays(leaves as LeafTimes[])
  return {
    dueReviews: await dueReviews(db),
    dueCards: cards?.n ?? 0,
    nextUp,
    minutesToday: minutes?.today ?? 0,
    minutesLast7Days: minutes?.week ?? 0,
    completedToday: completedBetween(leaves, day, day),
    completedLast7Days: completedBetween(leaves, addDays(day, -6), day),
    currentStreak: currentStreak(days, day),
    bestStreak: bestStreak(days),
  }
}

/** The two Today numbers Home shows, without building every plan's tree (see loadToday). */
export async function loadHomeCounts(db: Db, now: Date = new Date()): Promise<{ minutesToday: number; dueCards: number }> {
  const startOfToday = new Date(now.getFullYear(), now.getMonth(), now.getDate()).toISOString()
  const [minutes, cards] = await Promise.all([
    db.first<{ n: number }>('SELECT COALESCE(SUM(minutes), 0) AS n FROM time_log WHERE logged_at >= ?', [startOfToday]),
    countDueCards(db, todayLocal(now)),
  ])
  return { minutesToday: minutes?.n ?? 0, dueCards: cards }
}
