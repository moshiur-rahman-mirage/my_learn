import type { Db } from '@/db/types'
import type { DayActivity } from '@/domain/gamification'
import { loadYearActivity } from './stats'

/**
 * Daily learning actions for the last two calendar years plus this one, oldest first. That covers a full
 * year back from today and the year before it, which the Year range compares against.
 */
export async function loadDays(db: Db, now: Date = new Date()): Promise<DayActivity[]> {
  const year = now.getFullYear()
  const years = await Promise.all([loadYearActivity(db, year - 2), loadYearActivity(db, year - 1), loadYearActivity(db, year)])
  return years.flat()
}
