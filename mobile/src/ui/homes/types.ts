import type { LastRead } from '@/data/reading'
import type { LearningStats } from '@/data/stats'
import type { DayActivity } from '@/domain/gamification'
import type { ShortReadCandidate } from '@/domain/shortRead'
import type { Plan } from '@/domain/types'

/** Everything a Home layout needs; the screen owns loading, each layout only draws. */
export interface HomeViewProps {
  counts: { minutesToday: number; dueCards: number }
  stats: LearningStats
  plans: Plan[]
  featured: ShortReadCandidate | null
  last: LastRead | null
  paired: boolean
  /** encouragement line for today */
  cheer: string
  activity: { year: number; days: DayActivity[] } | undefined
  activityYear: number
  setActivityYear: (year: number) => void
  activityError: string | null
  syncing: boolean
  onRefresh: () => void
  error: string | null
}
