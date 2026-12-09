package com.mylearn.tracker.domain

/** The ranges both charts on the weekly review can show (mobile/src/domain/rangeCharts.ts). */
enum class RangeKey(val label: String, val days: Int) {
    WEEK("Week", 7),
    MONTH("Month", 30),
    QUARTER("3 months", 91),
    YEAR("Year", 365)
    ;

    /** Days per bar: a week or a month shows every day; longer ranges add days up per week so the bars stay readable. */
    val bucketDays: Int get() = if (this == QUARTER || this == YEAR) 7 else 1
}

data class Bar(
    /** first and last day this bar adds up (the same day for a daily bar) */
    val start: String,
    val end: String,
    val actions: Int,
    val activeDays: Int,
    /** the same stretch one range earlier (a year ago for the Year range), for the pale bar behind */
    val prev: Int
)

data class Bars(val bars: List<Bar>, val bucket: Int)

object RangeCharts {
    /**
     * Bars for a range, oldest first, ending today. Week and Month are one bar per day; 3 months and Year are one
     * bar per week (13 and 52 of them, so the Year covers the latest 364 days). Each bar also carries the total for
     * the same stretch one range earlier.
     */
    fun barsFor(days: List<DayActivity>, today: String, key: RangeKey): Bars {
        val bucket = key.bucketDays
        val count = key.days / bucket
        val length = count * bucket
        val byDay = days.associate { it.day to it.actions }
        fun sum(from: String, to: String): Pair<Int, Int> {
            var total = 0
            var active = 0
            var d = from
            while (d <= to) {
                val n = byDay[d] ?: 0
                total += n
                if (n > 0) active++
                d = Dates.addDays(d, 1)
            }
            return total to active
        }
        val bars = (0 until count).map { j ->
            val end = Dates.addDays(today, -(count - 1 - j) * bucket)
            val start = Dates.addDays(end, -(bucket - 1))
            val (total, active) = sum(start, end)
            val (before, _) = sum(Dates.addDays(start, -length), Dates.addDays(end, -length))
            Bar(start, end, total, active, before)
        }
        return Bars(bars, bucket)
    }
}
