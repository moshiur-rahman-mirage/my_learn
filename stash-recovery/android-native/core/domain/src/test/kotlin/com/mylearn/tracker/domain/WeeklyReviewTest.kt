package com.mylearn.tracker.domain

import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Ports of the pure cases of mobile/test/weeklyReview.test.ts and rangeCharts.test.ts. */
class WeeklyReviewTest {
    private val today = "2026-12-04"
    private val min = 60000.0
    private fun at(day: String, h: Int = 12) = Dates.iso(Dates.parseDay(day).atTime(h, 0).atZone(ZoneId.systemDefault()).toInstant())

    private fun inputs(
        minutes: Minutes = emptyMap(),
        audioIds: Set<String> = emptySet(),
        completions: List<Completion> = emptyList(),
        reviewedAt: List<String> = emptyList(),
        savedAt: List<String> = emptyList(),
        reads: Map<String, Int> = emptyMap(),
        streak: Int = 0
    ) = WeekInputs(today, minutes, audioIds, completions, reviewedAt, savedAt, reads, streak)

    @Test
    fun `uses the last 7 days and the 7 before`() {
        assertEquals(
            WeekRanges(DayRange("2026-11-28", "2026-12-04"), DayRange("2026-11-21", "2026-11-27")),
            WeeklyReviews.weekRanges(today)
        )
        val since = Dates.parseIso(WeeklyReviews.reviewSinceIso(today))
        assertEquals(LocalDate.of(2026, 11, 21).atStartOfDay(ZoneId.systemDefault()).toInstant(), since)
    }

    @Test
    fun `splits reading from listening and puts days in the right week`() {
        val minutes = mapOf(
            "book1" to mapOf("2026-12-04" to 30 * min, "2026-11-27" to 10 * min, "2026-11-20" to 99 * min),
            "aud1" to mapOf("2026-12-01" to 45 * min, "2026-11-22" to 20 * min)
        )
        val r = WeeklyReviews.build(inputs(minutes = minutes, audioIds = setOf("aud1"), streak = 3))
        assertEquals(30 to 45, r.thisWeek.readMin to r.thisWeek.listenMin)
        assertEquals(10 to 20, r.lastWeek.readMin to r.lastWeek.listenMin)
        assertEquals(3, r.streak)
    }

    @Test
    fun `counts topics (not imported ticks), cards, articles, notes read and active days per week`() {
        val r = WeeklyReviews.build(
            inputs(
                completions = listOf(
                    Completion(at("2026-10-01"), at("2026-12-03")),
                    Completion(at("2026-10-01"), at("2026-12-03", 15)),
                    Completion(at("2026-10-01"), at("2026-11-25")),
                    Completion(at("2026-12-03"), at("2026-12-03")) // imported already ticked
                ),
                reviewedAt = listOf(at("2026-12-04"), at("2026-12-01"), at("2026-11-22"), at("2026-11-01")),
                savedAt = listOf(at("2026-12-02"), at("2026-11-30"), at("2026-11-10")),
                reads = mapOf("2026-12-04" to 2, "2026-11-21" to 1)
            )
        )
        assertEquals(WeekCounts(0, 0, 2, 2, 2, 2, 3), r.thisWeek)
        assertEquals(WeekCounts(0, 0, 1, 1, 0, 1, 3), r.lastWeek)
    }

    @Test
    fun `words changes and durations`() {
        assertEquals("same as last week", WeeklyReviews.changeLabel(5, 5))
        assertEquals("new this week", WeeklyReviews.changeLabel(5, 0))
        assertEquals("−3 vs last week", WeeklyReviews.changeLabel(5, 8))
        assertEquals("+5 vs last week", WeeklyReviews.changeLabel(9, 4))
        assertEquals("45 min", WeeklyReviews.minutesLabel(45))
        assertEquals("2 h", WeeklyReviews.minutesLabel(120))
        assertEquals("2 h 15 min", WeeklyReviews.minutesLabel(135))
    }

    @Test
    fun `has 7 days per week, oldest first, with actions and minutes on the right day`() {
        val r = WeeklyReviews.build(
            inputs(
                minutes = mapOf("b1" to mapOf("2026-12-04" to 20 * min, "2026-11-28" to 5 * min)),
                completions = listOf(Completion(at("2026-11-01"), at("2026-12-04")), Completion(at("2026-11-01"), at("2026-12-04", 13))),
                reviewedAt = listOf(at("2026-12-04"), at("2026-11-28")),
                reads = mapOf("2026-12-03" to 2),
                streak = 1
            )
        )
        assertEquals(
            listOf("2026-11-28", "2026-11-29", "2026-11-30", "2026-12-01", "2026-12-02", "2026-12-03", "2026-12-04"),
            r.daily.map {
                it.day
            }
        )
        assertEquals(7, r.lastDaily.size)
        assertEquals(DayPoint("2026-12-04", 3, 2, 1, 0, 20), r.daily[6])
        assertEquals(2 to 2, r.daily[5].actions to r.daily[5].notes)
        assertEquals(DayPoint("2026-11-28", 1, 0, 1, 0, 5), r.daily[0])
        assertEquals(r.thisWeek.topics + r.thisWeek.cards + r.thisWeek.notesRead, r.daily.sumOf { it.actions })
    }

    @Test
    fun `rounds the chart axis to tidy numbers and never below the goal`() {
        assertEquals(listOf(4, 4, 4, 8, 12, 20, 30, 40, 80), listOf(0, 3, 4, 5, 12, 13, 30, 31, 61).map(WeeklyReviews::niceMax))
    }

    // range charts and the trend (rangeCharts.test.ts)
    private val chartToday = "2026-12-06"

    private fun days(back: Int = 800, f: (String) -> Int) = (0 until back).map { i ->
        val day = Dates.addDays(chartToday, -(back - 1 - i))
        DayActivity(day, f(day))
    }

    @Test
    fun `week and month are one bar per day, ending today`() {
        val (bars, bucket) = RangeCharts.barsFor(days { 2 }, chartToday, RangeKey.MONTH)
        assertEquals(1, bucket)
        assertEquals(30, bars.size)
        assertEquals(chartToday, bars.last().end)
        assertTrue(bars.all { it.actions == 2 && it.prev == 2 })
    }

    @Test
    fun `3 months and year are one bar per week and add the days up`() {
        val q = RangeCharts.barsFor(days { 1 }, chartToday, RangeKey.QUARTER)
        assertEquals(13, q.bars.size)
        assertTrue(q.bars.all { it.actions == 7 && it.activeDays == 7 })
        assertEquals(52, RangeCharts.barsFor(days { 1 }, chartToday, RangeKey.YEAR).bars.size)
    }

    @Test
    fun `compares each bar with the same stretch one range earlier`() {
        val data = days { if (it <= Dates.addDays(chartToday, -91)) 1 else 3 }
        val bars = RangeCharts.barsFor(data, chartToday, RangeKey.QUARTER).bars
        assertEquals(21, bars.last().actions)
        assertEquals(7, bars.last().prev)
    }

    @Test
    fun `trend follows the range and starts at the first activity`() {
        val t = YearTrend.build(days { if (it == Dates.addDays(chartToday, -3)) 5 else 0 }, chartToday, RangeKey.MONTH.days)!!
        assertEquals(Dates.addDays(chartToday, -3), t.from)
        assertEquals(4, t.points.size)
        assertTrue(t.trimmed)
        assertNull(YearTrend.build(days { 0 }, chartToday, 7))
    }

    @Test
    fun `trend keeps a 7-day moving average and the best stretch`() {
        val t = YearTrend.build(days(back = 30) { 1 }, chartToday)!!
        assertEquals(30, t.total)
        assertEquals(30, t.activeDays)
        assertEquals(1.0, t.points[0].avg7)
        assertEquals(7, t.points.last().sum7)
        assertEquals(BestStretch(Dates.addDays(chartToday, -23), 7), t.best)
        assertEquals(1.0, t.perDay)
    }

    @Test
    fun `axis labels - day numbers for short spans, months for long ones`() {
        val short = YearTrend.axisTicks(days(30) { 1 }.map { it.day }, Locale.ENGLISH)
        assertTrue(short.size in 3..7)
        assertEquals(29, short.last().index)
        assertEquals("6 Dec", short.last().label)
        assertTrue(YearTrend.axisTicks(days(365) { 1 }.map { it.day }, Locale.ENGLISH).all { Regex("[A-Za-z]").containsMatchIn(it.label) })
        assertEquals("Sun", YearTrend.axisTicks(days(7) { 1 }.map { it.day }, Locale.ENGLISH).last().label)
        assertEquals(
            listOf("Jan", "Feb"),
            YearTrend.monthTicks(listOf("2026-01-01", "2026-01-02", "2026-02-01"), 1, Locale.ENGLISH).map {
                it.label
            }
        )
    }
}
