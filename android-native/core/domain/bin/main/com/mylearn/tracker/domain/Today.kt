package com.mylearn.tracker.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import kotlin.math.abs

/**
 * Ports of backend dashboard/TodayService.nextTopics and ActivityCalculator's streaks
 * (mobile/src/domain/today.ts).
 */
data class NextTopic(
    val itemId: Long,
    val name: String,
    val priority: Priority?,
    /** ancestor names, root first */
    val path: List<String>
)

data class LeafTimes(val createdAt: String, val completedAt: String?)

object TodayRules {
    const val NEXT_PER_PLAN = 3

    /** Completed within this time of being created = came in ticked (an import), not done by you. */
    const val IMPORTED_TOLERANCE_MS = 5_000L

    private fun rank(p: Priority?): Int = when (p) {
        null -> 2
        Priority.MUST -> 0
        Priority.SHOULD -> 1
        Priority.NICE -> 3
    }

    /**
     * The first unfinished topics in roadmap order; MUST before SHOULD, no priority and NICE, keeping roadmap
     * order within each group (a stable sort).
     */
    fun nextTopics(roots: List<TreeNode>, limit: Int = NEXT_PER_PLAN): List<NextTopic> {
        val open = mutableListOf<NextTopic>()
        fun collect(nodes: List<TreeNode>, path: List<String>) {
            for (n in nodes) {
                if (n.checkable && !n.completed) open += NextTopic(n.id, n.name, n.priority, path)
                if (n.children.isNotEmpty()) collect(n.children, path + n.name)
            }
        }
        collect(roots, emptyList())
        return open.sortedBy { rank(it.priority) }.take(limit) // sortedBy is stable
    }

    /** Local calendar days on which you completed at least one topic (imports excluded). */
    fun activeDays(leaves: List<LeafTimes>): Set<String> {
        val days = LinkedHashSet<String>()
        for (l in leaves) {
            val completed = l.completedAt?.takeIf { it.isNotEmpty() } ?: continue
            if (!isImported(l.createdAt, completed)) days += localDay(completed)
        }
        return days
    }

    /** Consecutive days with a completion, ending today (or yesterday: today isn't over yet). */
    fun currentStreak(days: Set<String>, today: String): Int {
        var d = if (today in days) today else Dates.addDays(today, -1)
        var streak = 0
        while (d in days) {
            streak++
            d = Dates.addDays(d, -1)
        }
        return streak
    }

    fun bestStreak(days: Set<String>): Int {
        var best = 0
        var run = 0
        var previous: String? = null
        for (d in days.sorted()) {
            run = if (previous != null && Dates.addDays(previous, 1) == d) run + 1 else 1
            best = maxOf(best, run)
            previous = d
        }
        return best
    }

    /** Completions by you on days in [from, to] (inclusive, yyyy-MM-dd). */
    fun completedBetween(leaves: List<LeafTimes>, from: String, to: String): Int = leaves.count { l ->
        val completed = l.completedAt?.takeIf { it.isNotEmpty() }
        completed != null && !isImported(l.createdAt, completed) && localDay(completed).let { it >= from && it <= to }
    }

    /** True when the topic came in already ticked (completed within 5 s of being created). */
    fun isImported(createdAt: String, completedAt: String): Boolean =
        abs(epochMs(completedAt) - epochMs(createdAt)) <= IMPORTED_TOLERANCE_MS

    /** Milliseconds of a stored timestamp (Date.parse); a time without an offset is read as local time, as JS does. */
    fun epochMs(iso: String): Long = parseInstant(iso).toEpochMilli()

    /** The local calendar day (yyyy-MM-dd) of a stored timestamp: formatDay(new Date(iso)). */
    fun localDay(iso: String, zone: ZoneId = ZoneId.systemDefault()): String = Dates.formatDay(LocalDate.ofInstant(parseInstant(iso), zone))

    internal fun parseInstant(iso: String): Instant = runCatching { Instant.parse(iso) }
        .recoverCatching { OffsetDateTime.parse(iso).toInstant() }
        .recoverCatching { LocalDateTime.parse(iso).atZone(ZoneId.systemDefault()).toInstant() }
        .recoverCatching { LocalDate.parse(iso).atStartOfDay(ZoneId.of("UTC")).toInstant() } // JS: a date-only string is UTC
        .getOrThrow()
}
