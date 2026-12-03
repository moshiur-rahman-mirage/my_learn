import type { Badge, Level } from './gamification'

/**
 * Celebrations: what changed since the app last looked. The app keeps a small snapshot (level,
 * earned badges, the last day the goal was reached) and compares it with fresh stats after each
 * write, so every milestone is announced exactly once, whichever screen or sync caused it.
 */
export interface CelebrationSnapshot {
  level: number
  badges: string[]
  /** yyyy-MM-dd of the last day the daily goal was announced */
  goalDay: string | null
}

export interface Celebration {
  kind: 'level' | 'badge' | 'goal'
  title: string
  message: string
  icon: string
}

/** At most this many toasts from one change (a big sync can earn a lot at once). */
export const MAX_CELEBRATIONS = 3

export function snapshotOf(level: Level, badges: Badge[], goalReached: boolean, day: string, previous: CelebrationSnapshot | null): CelebrationSnapshot {
  return {
    level: level.level,
    badges: badges.filter((b) => b.earned).map((b) => b.id),
    goalDay: goalReached ? day : previous?.goalDay ?? null,
  }
}

/**
 * New milestones between two snapshots, biggest first: level up, then badges, then the daily goal.
 * With no previous snapshot (first run) nothing is announced: what you had already isn't news.
 */
export function celebrationsBetween(
  previous: CelebrationSnapshot | null,
  next: CelebrationSnapshot,
  level: Level,
  badges: Badge[],
  streak: number,
): Celebration[] {
  if (!previous) return []
  const out: Celebration[] = []
  if (next.level > previous.level) {
    out.push({ kind: 'level', title: `Level ${next.level}: ${level.title}`, message: `You levelled up. ${level.span - level.into} XP to level ${next.level + 1}.`, icon: 'arrow-up-circle' })
  }
  const had = new Set(previous.badges)
  for (const b of badges) {
    if (b.earned && !had.has(b.id)) out.push({ kind: 'badge', title: `Badge earned: ${b.title}`, message: b.description, icon: b.icon })
  }
  if (next.goalDay !== null && next.goalDay !== previous.goalDay) {
    out.push({
      kind: 'goal',
      title: "Today's goal reached",
      message: streak > 1 ? `${streak} days in a row. See you tomorrow.` : 'Nice work. Come back tomorrow to start a streak.',
      icon: 'checkmark-circle',
    })
  }
  return out.slice(0, MAX_CELEBRATIONS)
}
