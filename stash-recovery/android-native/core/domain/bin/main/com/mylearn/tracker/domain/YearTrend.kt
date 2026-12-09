package com.mylearn.tracker.domain

import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** The learning trend chart (mobile/src/domain/yearTrend.ts). */
data class TrendPoint(
    val day: String,
    /** learning actions that day */
    val actions: Int,
    /** actions in the 7 days ending that day (fewer days at the very start) */
    val sum7: Int,
    /** sum7 per day over the days counted, the smooth line the chart draws */
    val avg7: Double
)

/** The best 7-day stretch: it ends on [end] and holds [sum] actions. */
data class BestStretch(val end: String, val sum: Int)

data class Trend(
    /** first and last day drawn */
    val from: String,
    val to: String,
    val points: List<TrendPoint>,
    val total: Int,
    val activeDays: Int,
    val best: BestStretch,
    /** actions per day over the days drawn */
    val perDay: Double,
    /** the chart starts at your first activity when that is less than a year ago */
    val trimmed: Boolean
)

data class AxisTick(val index: Int, val label: String)

object YearTrend {
    /** How many days back the trend looks. */
    const val TREND_DAYS = 365

    /**
     * The last 365 days of learning actions as a smooth line (a 7-day moving average, so one busy or empty day
     * doesn't zigzag it). If there is less than a year of data, it starts at the first day with activity instead
     * of drawing a long flat zero. Returns null when there is no activity at all.
     */
    fun build(days: List<DayActivity>, today: String, span: Int = TREND_DAYS): Trend? {
        val byDay = days.associate { it.day to it.actions }
        val windowStart = Dates.addDays(today, -(span - 1))

        var first: String? = null
        var d = windowStart
        while (d <= today) {
            if ((byDay[d] ?: 0) > 0) {
                first = d
                break
            }
            d = Dates.addDays(d, 1)
        }
        if (first == null) return null

        val points = mutableListOf<TrendPoint>()
        val window = mutableListOf<Int>()
        var sum = 0
        var total = 0
        var activeDays = 0
        var best = BestStretch(first, 0)
        d = first
        while (d <= today) {
            val actions = byDay[d] ?: 0
            window += actions
            sum += actions
            if (window.size > 7) sum -= window[window.size - 8]
            val counted = min(7, window.size)
            total += actions
            if (actions > 0) activeDays++
            if (sum > best.sum) best = BestStretch(d, sum)
            points += TrendPoint(d, actions, sum, sum.toDouble() / counted)
            d = Dates.addDays(d, 1)
        }
        return Trend(first, today, points, total, activeDays, best, total.toDouble() / points.size, first > windowStart)
    }

    /** "Jan", "Feb" ... for the x axis: the index of each point that starts a month, thinned so labels never touch. */
    fun monthTicks(days: List<String>, minGap: Int, locale: Locale = Locale.getDefault()): List<AxisTick> {
        val out = mutableListOf<AxisTick>()
        var last: Int? = null
        days.forEachIndexed { i, day ->
            if (day.endsWith("-01") && (last == null || i - last!! >= minGap)) {
                out += AxisTick(i, Dates.parseDay(day).month.getDisplayName(TextStyle.SHORT, locale))
                last = i
            }
        }
        return out
    }

    /** Axis labels for any span: day numbers for a month or less, month names for longer. */
    fun axisTicks(days: List<String>, locale: Locale = Locale.getDefault()): List<AxisTick> {
        val n = days.size
        if (n > 35) return monthTicks(days, max(1, (n / 8.0).roundToInt()), locale)
        val step = if (n <= 8) 1 else ceil(n / 6.0).toInt()
        val format = if (n <= 8) DateTimeFormatter.ofPattern("EEE", locale) else DateTimeFormatter.ofPattern("d MMM", locale)
        val out = ArrayDeque<AxisTick>()
        var i = n - 1
        while (i >= 0) {
            out.addFirst(AxisTick(i, Dates.parseDay(days[i]).format(format)))
            i -= step
        }
        return out.toList()
    }
}
