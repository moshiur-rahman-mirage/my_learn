package com.mylearn.tracker.domain

/**
 * Celebrations: what changed since the app last looked (mobile/src/domain/celebrate.ts). The app keeps a
 * small snapshot (level, earned badges, the last day the goal was reached) and compares it with fresh stats
 * after each write, so every milestone is announced exactly once, whichever screen or sync caused it.
 */
data class CelebrationSnapshot(
    val level: Int,
    val badges: List<String>,
    /** every badge id that existed when this was saved; a badge added later is recorded silently. null = saved before this existed */
    val known: List<String>? = null,
    /** yyyy-MM-dd of the last day the daily goal was announced */
    val goalDay: String?
)

enum class CelebrationKind { LEVEL, BADGE, GOAL }

data class Celebration(
    val kind: CelebrationKind,
    val title: String,
    val message: String,
    val icon: String,
    /** for a badge: how hard it was; harder ones are shown bigger and for longer */
    val tier: BadgeTier? = null
)

object Celebrations {
    /** At most this many toasts from one change (a big sync can earn a lot at once). */
    const val MAX = 3

    fun snapshotOf(
        level: Level,
        badges: List<Badge>,
        goalReached: Boolean,
        day: String,
        previous: CelebrationSnapshot?
    ): CelebrationSnapshot {
        // what was ever announced stays announced: unticking and ticking again (or a level lost and regained)
        // must not celebrate the same milestone twice
        val earned = badges.filter { it.earned }.map { it.id }
        return CelebrationSnapshot(
            level = maxOf(level.level, previous?.level ?: 0),
            badges = (previous?.badges.orEmpty() + earned).distinct(),
            known = badges.map { it.id },
            goalDay = if (goalReached) day else previous?.goalDay
        )
    }

    /**
     * New milestones between two snapshots, biggest first: level up, then badges, then the daily goal.
     * With no previous snapshot (first run) nothing is announced: what you had already isn't news.
     */
    fun between(
        previous: CelebrationSnapshot?,
        next: CelebrationSnapshot,
        level: Level,
        badges: List<Badge>,
        streak: Int
    ): List<Celebration> {
        if (previous == null) return emptyList()
        val out = mutableListOf<Celebration>()
        if (next.level > previous.level) {
            out += Celebration(
                CelebrationKind.LEVEL,
                "Level ${next.level}: ${level.title}",
                "You levelled up. ${level.span - level.into} XP to level ${next.level + 1}.",
                "arrow-up-circle"
            )
        }
        val had = previous.badges.toSet()
        // snapshots from before `known` existed only knew the original badges
        val known = (previous.known ?: Gamification.ORIGINAL_BADGE_IDS).toSet()
        val rank = mapOf(BadgeTier.PLATINUM to 0, BadgeTier.GOLD to 1, BadgeTier.SILVER to 2, BadgeTier.BRONZE to 3)
        for (b in badges.sortedBy { rank.getValue(it.tier) }) {
            if (b.earned && b.id !in had && b.id in known) {
                out +=
                    Celebration(
                        CelebrationKind.BADGE,
                        "${b.tier.label} badge: ${b.title}",
                        "${b.description}. ${b.tier.line}",
                        b.icon,
                        b.tier
                    )
            }
        }
        if (next.goalDay != null && next.goalDay != previous.goalDay) {
            out += Celebration(
                CelebrationKind.GOAL,
                "Today's goal reached",
                if (streak > 1) "$streak days in a row. See you tomorrow." else "Nice work. Come back tomorrow to start a streak.",
                "checkmark-circle"
            )
        }
        return out.take(MAX)
    }
}
