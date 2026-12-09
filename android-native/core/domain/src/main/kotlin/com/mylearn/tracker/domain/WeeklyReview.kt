package com.mylearn.tracker.domain

import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToLong

/** The weekly review compares the last 7 days (today included) with the 7 days before them (mobile/src/domain/weeklyReview.ts). */
data class WeekCounts(
    /** minutes spent reading e-books and notes in the reader */
    val readMin: Int,
    /** minutes spent listening to audiobooks */
    val listenMin: Int,
    val topics: Int,
    /** flashcards and topic reviews last reviewed in this period (only each card's latest review is stored) */
    val cards: Int,
    val articles: Int,
    /** notes read to the end */
    val notesRead: Int,
    /** days with any learning action */
    val activeDays: Int
)

/** One day of the charts: learning actions (topics ticked, cards and topics reviewed, notes read) and minutes read or listened. */
data class DayPoint(
    val day: String,
    /** topics + cards + notes */
    val actions: Int,
    val topics: Int,
    val cards: Int,
    val notes: Int,
    val minutes: Int
)

data class WeeklyReview(
    val from: String,
    val to: String,
    val thisWeek: WeekCounts,
    val lastWeek: WeekCounts,
    /** the 7 days of this week and of last week, oldest first, for the daily chart */
    val daily: List<DayPoint>,
    val lastDaily: List<DayPoint>,
    val streak: Int
)

data class Completion(val createdAt: String, val completedAt: String)

data class WeekInputs(
    val today: String,
    val minutes: Minutes,
    /** ids of audiobooks, so their time counts as listening */
    val audioIds: Set<String>,
    val completions: List<Completion>,
    val reviewedAt: List<String>,
    val savedAt: List<String>,
    /** day -> notes read to the end that day */
    val reads: Map<String, Int>,
    val streak: Int
)

/** [start, end] local days, both inclusive. */
data class DayRange(val start: String, val end: String) {
    operator fun contains(day: String) = day >= start && day <= end
}

data class WeekRanges(val thisWeek: DayRange, val lastWeek: DayRange)

object WeeklyReviews {
    fun localDay(iso: String): String = TodayRules.localDay(iso)

    /** [start, end] local days of this week and of last week. */
    fun weekRanges(today: String) = WeekRanges(
        thisWeek = DayRange(Dates.addDays(today, -6), today),
        lastWeek = DayRange(Dates.addDays(today, -13), Dates.addDays(today, -7))
    )

    /** Start (inclusive) of the oldest day the review looks at, as an ISO timestamp for SQL filters. */
    fun reviewSinceIso(today: String, zone: ZoneId = ZoneId.systemDefault()): String =
        Dates.iso(Dates.parseDay(weekRanges(today).lastWeek.start).atStartOfDay(zone).toInstant())

    private fun imported(c: Completion) =
        abs(TodayRules.epochMs(c.completedAt) - TodayRules.epochMs(c.createdAt)) <= TodayRules.IMPORTED_TOLERANCE_MS

    private fun msToMinutes(ms: Double): Int = (ms / 60000).roundToLong().toInt()

    fun build(i: WeekInputs): WeeklyReview {
        val ranges = weekRanges(i.today)
        fun count(r: DayRange): WeekCounts {
            var readMs = 0.0
            var listenMs = 0.0
            for ((id, days) in i.minutes) {
                for ((day, ms) in days) {
                    if (day !in r) continue
                    if (id in i.audioIds) listenMs += ms else readMs += ms
                }
            }
            val active = HashSet<String>()
            var topics = 0
            for (c in i.completions) {
                if (imported(c)) continue // came in ticked from an import
                val d = localDay(c.completedAt)
                if (d in r) {
                    topics++
                    active += d
                }
            }
            var cards = 0
            for (at in i.reviewedAt) {
                val d = localDay(at)
                if (d in r) {
                    cards++
                    active += d
                }
            }
            val articles = i.savedAt.count { localDay(it) in r }
            var notesRead = 0
            for ((d, n) in i.reads) {
                if (d in r) {
                    notesRead += n
                    active += d
                }
            }
            return WeekCounts(msToMinutes(readMs), msToMinutes(listenMs), topics, cards, articles, notesRead, active.size)
        }

        /** every day of a range, oldest first, with what was done that day */
        fun series(r: DayRange): List<DayPoint> {
            val topics = HashMap<String, Int>()
            val cards = HashMap<String, Int>()
            val notes = HashMap<String, Int>()
            val ms = HashMap<String, Double>()
            for (c in i.completions) {
                if (imported(c)) continue
                topics.merge(localDay(c.completedAt), 1, Int::plus)
            }
            for (at in i.reviewedAt) cards.merge(localDay(at), 1, Int::plus)
            for ((d, n) in i.reads) notes.merge(d, n, Int::plus)
            for (days in i.minutes.values) for ((d, t) in days) ms.merge(d, t, Double::plus)
            val out = mutableListOf<DayPoint>()
            var d = r.start
            while (d <= r.end) {
                val t = topics[d] ?: 0
                val c = cards[d] ?: 0
                val n = notes[d] ?: 0
                out += DayPoint(d, t + c + n, t, c, n, msToMinutes(ms[d] ?: 0.0))
                d = Dates.addDays(d, 1)
            }
            return out
        }
        return WeeklyReview(
            from = ranges.thisWeek.start,
            to = ranges.thisWeek.end,
            thisWeek = count(ranges.thisWeek),
            lastWeek = count(ranges.lastWeek),
            daily = series(ranges.thisWeek),
            lastDaily = series(ranges.lastWeek),
            streak = i.streak
        )
    }

    /** "+12", "-3", "same", or "new" when last week had none. */
    fun changeLabel(now: Int, before: Int): String {
        if (now == before) return "same as last week"
        if (before == 0) return "new this week"
        val diff = now - before
        return "${if (diff > 0) "+" else "−"}${abs(diff)} vs last week"
    }

    fun minutesLabel(min: Int): String {
        if (min < 60) return "$min min"
        val h = min / 60
        val m = min % 60
        return if (m != 0) "$h h $m min" else "$h h"
    }

    /** A round top for the y-axis so the grid lines fall on tidy numbers (4, 8, 12 ...). */
    fun niceMax(n: Int): Int {
        if (n <= 4) return 4
        val step = if (n <= 12) {
            4
        } else if (n <= 30) {
            10
        } else {
            20
        }
        return ceil(n.toDouble() / step).toInt() * step
    }
}
