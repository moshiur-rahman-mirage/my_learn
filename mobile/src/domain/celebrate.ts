import { ORIGINAL_BADGE_IDS, TIER_LABEL, TIER_LINE, type Badge, type BadgeTier, type Level } from './gamification'

/**
 * Celebrations: what changed since the app last looked. The app keeps a small snapshot (level,
 * earned badges, the last day the goal was reached) and compares it with fresh stats after each
 * write, so every milestone is announced exactly once, whichever screen or sync caused it.
 */
export interface CelebrationSnapshot {
  level: number
  badges: string[]
  /** every badge id that existed when this was saved; a badge added later is recorded silently, not announced */
  known?: string[]
  /** yyyy-MM-dd of the last day the daily goal was announced */
  goalDay: string | null
}

export interface Celebration {
  kind: 'level' | 'badge' | 'goal'
  title: string
  message: string
  icon: string
  /** for a badge: how hard it was; harder ones are shown bigger and for longer */
  tier?: BadgeTier
}

/** At most this many toasts from one change (a big sync can earn a lot at once). */
export const MAX_CELEBRATIONS = 3

export function snapshotOf(level: Level, badges: Badge[], goalReached: boolean, day: string, previous: CelebrationSnapshot | null): CelebrationSnapshot {
  // what was ever announced stays announced: unticking and ticking again (or a level lost and
  // regained) must not celebrate the same milestone twice
  const earned = badges.filter((b) => b.earned).map((b) => b.id)
  return {
    level: Math.max(level.level, previous?.level ?? 0),
    badges: [...new Set([...(previous?.badges ?? []), ...earned])],
    known: badges.map((b) => b.id),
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
  // snapshots from before `known` existed only knew the original badges
  const known = new Set(previous.known ?? ORIGINAL_BADGE_IDS)
  const rank: Record<BadgeTier, number> = { platinum: 0, gold: 1, silver: 2, bronze: 3 }
  for (const b of [...badges].sort((x, y) => rank[x.tier] - rank[y.tier])) {
    if (b.earned && !had.has(b.id) && known.has(b.id)) out.push({ kind: 'badge', title: `${TIER_LABEL[b.tier]} badge: ${b.title}`, message: `${b.description}. ${TIER_LINE[b.tier]}`, icon: b.icon, tier: b.tier })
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
