package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.Stats
import com.mylearn.tracker.domain.BookFormat
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.RangeCharts
import com.mylearn.tracker.domain.RangeKey
import com.mylearn.tracker.domain.YearTrend
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.ui.components.Card
import com.mylearn.tracker.ui.components.ChartCard
import com.mylearn.tracker.ui.components.DailyBars
import com.mylearn.tracker.ui.components.DayDetail
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.Legend
import com.mylearn.tracker.ui.components.LegendItem
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.MixDonut
import com.mylearn.tracker.ui.components.RangeBarDetail
import com.mylearn.tracker.ui.components.RangeBars
import com.mylearn.tracker.ui.components.RangePicker
import com.mylearn.tracker.ui.components.TrendDetail
import com.mylearn.tracker.ui.components.TrendLine
import com.mylearn.tracker.ui.components.TrendSummary
import com.mylearn.tracker.ui.components.formatDay
import com.mylearn.tracker.ui.homes.FLAME
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo

/** The last 7 days compared with the 7 before, from the plan database and the phone's reading-time file (app/weekly-review.tsx). */
@Composable
fun WeeklyReviewScreen() {
    val c = Tomo.colors
    val prefs by AppGraph.prefs.prefs.collectAsStateWithLifecycle()
    val goal = prefs.dailyGoal.toInt()
    var picked by rememberSaveable { mutableStateOf<Int?>(null) } // the tapped day; today until you tap one
    var range by rememberSaveable { mutableStateOf(RangeKey.WEEK) } // one choice for both charts
    var barPick by rememberSaveable { mutableStateOf<Int?>(null) }
    var trendPick by rememberSaveable { mutableStateOf<Int?>(null) }
    val days = rememberQuery("days3y") { db -> Stats.yearTrendDays(db) }
    val today = Dates.today()
    val bars = remember(days.data, today, range) { days.data?.let { RangeCharts.barsFor(it, today, range) } }
    val trend = remember(days.data, today, range) { days.data?.let { YearTrend.build(it, today, range.days) } }
    val pick = { k: RangeKey ->
        range = k
        barPick = null
        trendPick = null
    }
    val earlier = when (range) {
        RangeKey.WEEK -> "last week"
        RangeKey.MONTH -> "the 30 days before"
        RangeKey.QUARTER -> "the 13 weeks before"
        RangeKey.YEAR -> "a year ago"
    }
    val q = rememberQuery("weekly:$goal") { db ->
        AppGraph.readingTime.load()
        if (!AppGraph.books.loaded) AppGraph.books.load()
        val audioIds = AppGraph.books.books.value.filter { it.format == BookFormat.AUDIO }.map { it.id }.toSet()
        Stats.weeklyReview(db, AppGraph.readingTime.days.value, audioIds, goal)
    }
    val data = q.data

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = Space.lg, end = Space.lg, top = Space.lg, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(Space.lg)
    ) {
        if (data == null) {
            if (q.error != null) ErrorText(q.error) else Loading()
            return@Column
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "${formatDay(data.from, "dMMM")} to ${formatDay(data.to, "dMMM")}",
                color = c.text,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text("The last 7 days, compared with the 7 days before.", color = c.muted, fontSize = 13.sp)
        }
        Card(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                Icon("flame", 26.dp, if (data.streak > 0) FLAME else c.faint)
                Column(Modifier.weight(1f)) {
                    Text(
                        "${data.streak} day${if (data.streak == 1) "" else "s"} streak",
                        color = c.text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        if (data.streak > 0) "Keep it alive with one action today." else "Do one learning action to start one.",
                        color = c.muted,
                        fontSize = 13.sp
                    )
                }
            }
        }
        RangePicker(range, pick)
        if (range == RangeKey.WEEK) {
            val sel = picked ?: data.daily.lastIndex
            ChartCard {
                Text("Your week, day by day", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Learning actions per day: topics ticked, cards reviewed, notes read. Tap a day for details.",
                    color = c.muted,
                    fontSize = 12.sp
                )
                DailyBars(data.daily, data.lastDaily, goal, sel) { picked = it }
                DayDetail(data.daily[sel], data.lastDaily.getOrNull(sel), goal, sel == data.daily.lastIndex)
                Legend(
                    listOf(
                        LegendItem(c.primary, "This week"),
                        LegendItem(c.track, "Last week"),
                        LegendItem(c.done, "Goal $goal/day", dashed = true)
                    )
                )
            }
        } else if (bars != null) {
            val sel = barPick ?: bars.bars.lastIndex
            val daily = bars.bucket == 1
            ChartCard {
                Text(
                    "${range.label}, ${if (daily) "day by day" else "week by week"}",
                    color = c.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text("Learning actions per ${if (daily) "day" else "week"}. Tap a bar for details.", color = c.muted, fontSize = 12.sp)
                RangeBars(bars.bars, bars.bucket, goal, sel) { barPick = it }
                RangeBarDetail(bars.bars[sel], bars.bucket, goal, earlier)
                Legend(
                    listOf(
                        LegendItem(c.primary, "Now"),
                        LegendItem(c.track, earlier.replaceFirstChar { it.uppercase() }),
                        LegendItem(c.done, "Goal $goal/${if (daily) "day" else "week"}", dashed = true)
                    )
                )
            }
        } else {
            Loading()
        }
        if (trend != null) {
            val sel = trendPick ?: trend.points.lastIndex
            ChartCard {
                Text("Trend, ${range.label.lowercase()}", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    (if (trend.trimmed) "Since your first activity on ${formatDay(trend.from, "dMMM")}. " else "") +
                        "Learning actions per day, smoothed over 7 days. Tap the line to read a day.",
                    color = c.muted,
                    fontSize = 12.sp
                )
                TrendSummary(trend)
                TrendLine(trend, goal, sel) { trendPick = it }
                TrendDetail(trend, sel, goal)
                Legend(listOf(LegendItem(c.primary, "7-day average"), LegendItem(c.muted, "Goal $goal/day", dashed = true)))
            }
        }
        ChartCard {
            Text("Where your effort went", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            MixDonut(data.thisWeek)
        }
        Text(
            "Reading and listening time is kept on this phone only. For cards, only each card's latest review is stored, " +
                "so a card reviewed again this week counts for this week only.",
            color = c.muted,
            fontSize = 12.sp
        )
    }
}
