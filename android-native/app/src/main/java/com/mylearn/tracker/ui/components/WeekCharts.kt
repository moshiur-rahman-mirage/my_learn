package com.mylearn.tracker.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.domain.Bar
import com.mylearn.tracker.domain.DayPoint
import com.mylearn.tracker.domain.RangeKey
import com.mylearn.tracker.domain.Trend
import com.mylearn.tracker.domain.WeekCounts
import com.mylearn.tracker.domain.WeeklyReviews
import com.mylearn.tracker.domain.YearTrend
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import com.mylearn.tracker.ui.theme.hex
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DayStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A yyyy-MM-dd day as the locale writes it, from an Intl-like skeleton ("EEEEdMMM" = Wednesday, 9 Dec). */
fun formatDay(day: String, skeleton: String): String {
    val locale = Locale.getDefault()
    return LocalDate.parse(day).format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))
}

private fun weekday(day: String) = LocalDate.parse(day).dayOfWeek.getDisplayName(DayStyle.SHORT, Locale.getDefault())

private fun fullDay(day: String) = formatDay(day, "EEEEdMMM")

private fun one(n: Double): String {
    val r = (n * 10).roundToInt() / 10.0
    return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
}

/** The card every chart sits in (WeekCharts.tsx chartCard). */
@Composable
fun ChartCard(content: @Composable () -> Unit) {
    val c = Tomo.colors
    val shape = RoundedCornerShape(Tomo.design.radius.card.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.card)
            .border(1.dp, c.border, shape)
            .padding(Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.md)
    ) { content() }
}

/** Draws [text] centred on (or ending at) [x], with its baseline at [baseline], like SVG text. */
private fun DrawScope.label(
    measurer: TextMeasurer,
    text: String,
    x: Float,
    baseline: Float,
    style: TextStyle,
    anchor: TextAlign = TextAlign.Center
) {
    val layout = measurer.measure(text, style)
    val left = when (anchor) {
        TextAlign.End -> x - layout.size.width
        TextAlign.Start -> x
        else -> x - layout.size.width / 2f
    }
    drawText(layout, topLeft = Offset(left, baseline - layout.firstBaseline))
}

/** The three gridlines with their values on the left. */
private fun DrawScope.grid(measurer: TextMeasurer, max: Int, left: Float, right: Float, y: (Double) -> Float, border: Color, faint: Color) {
    for (f in listOf(0.0, 0.5, 1.0)) {
        val yy = y(max * f)
        drawLine(border, Offset(left, yy), Offset(right, yy), 1.dp.toPx())
        label(
            measurer,
            "${(max * f).roundToInt()}",
            left - 6.dp.toPx(),
            yy + 4.dp.toPx(),
            TextStyle(fontSize = 10.sp, color = faint),
            TextAlign.End
        )
    }
}

private fun DrawScope.dashed(color: Color, from: Offset, to: Offset, width: Dp = 1.5.dp) =
    drawLine(color, from, to, width.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))

/** Tap targets over each slot of a bar chart, with their spoken labels. */
@Composable
private fun SlotTargets(count: Int, left: Dp, slot: Dp, height: Dp, selected: Int, label: (Int) -> String, onSelect: (Int) -> Unit) {
    for (i in 0 until count) {
        Box(
            Modifier
                .offset(x = left + slot * i)
                .width(slot)
                .height(height)
                .clickable(role = Role.Button) { onSelect(i) }
                .semantics {
                    contentDescription = label(i)
                    this.selected = i == selected
                }
        )
    }
}

/**
 * Daily learning actions for the 7 days: this week as solid bars, last week's same weekday as a pale bar behind it,
 * and a dashed line for your daily goal. Today is the strongest colour (ui/WeekCharts.tsx DailyBars).
 */
@Composable
fun DailyBars(daily: List<DayPoint>, lastDaily: List<DayPoint>, goal: Int, selected: Int, onSelect: (Int) -> Unit) {
    val c = Tomo.colors
    val measurer = rememberTextMeasurer()
    val height = 170.dp
    val top = 18.dp
    val bottom = 26.dp
    val left = 26.dp
    val max = WeeklyReviews.niceMax(maxOf(goal, daily.maxOfOrNull { it.actions } ?: 0, lastDaily.maxOfOrNull { it.actions } ?: 0))
    BoxWithConstraints(Modifier.fillMaxWidth().height(height)) {
        val slotDp = (maxWidth - left) / daily.size
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val l = left.toPx()
            val t = top.toPx()
            val plotH = size.height - t - bottom.toPx()
            val slot = (size.width - l) / daily.size
            val barW = min(26.dp.toPx(), slot * 0.46f)
            val r = CornerRadius(5.dp.toPx())
            fun y(v: Double) = t + plotH - (v / max * plotH).toFloat()
            grid(measurer, max, l, size.width, ::y, c.border, c.faint)
            daily.forEachIndexed { i, d ->
                val cx = l + slot * i + slot / 2
                val last = lastDaily.getOrNull(i)?.actions ?: 0
                val isToday = i == daily.lastIndex
                val isSel = i == selected
                if (isSel) {
                    drawRoundRect(
                        c.chipOn,
                        Offset(l + slot * i + 2.dp.toPx(), t - 12.dp.toPx()),
                        Size(slot - 4.dp.toPx(), plotH + 12.dp.toPx() + bottom.toPx() - 4.dp.toPx()),
                        CornerRadius(10.dp.toPx())
                    )
                }
                if (last > 0) {
                    drawRoundRect(
                        c.track,
                        Offset(cx - barW / 2 - 4.dp.toPx(), y(last.toDouble())),
                        Size(barW, last.toFloat() / max * plotH),
                        r
                    )
                }
                if (d.actions > 0) {
                    drawRoundRect(
                        c.primary,
                        Offset(cx - barW / 2 + 4.dp.toPx(), y(d.actions.toDouble())),
                        Size(barW, d.actions.toFloat() / max * plotH),
                        r,
                        alpha = if (isSel || isToday) 1f else 0.72f
                    )
                    label(
                        measurer,
                        "${d.actions}",
                        cx + 4.dp.toPx(),
                        y(d.actions.toDouble()) - 5.dp.toPx(),
                        TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.text)
                    )
                }
                val strong = isSel || isToday
                label(
                    measurer,
                    weekday(d.day),
                    cx,
                    size.height - 8.dp.toPx(),
                    TextStyle(
                        fontSize = 11.sp,
                        fontWeight = if (strong) FontWeight.ExtraBold else FontWeight.Normal,
                        color = if (strong) c.text else c.muted
                    )
                )
            }
            dashed(c.done, Offset(l, y(goal.toDouble())), Offset(size.width, y(goal.toDouble())))
        }
        SlotTargets(daily.size, left, slotDp, height, selected, { i ->
            val d = daily[i]
            "${fullDay(d.day)}: ${d.actions} learning action${if (d.actions == 1) "" else "s"}, ${d.minutes} minutes. Tap for details."
        }, onSelect)
    }
}

@Composable
private fun DetailBox(content: @Composable () -> Unit) {
    val c = Tomo.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Tomo.design.radius.md.dp))
            .background(c.chipOn)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .padding(Space.md),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) { content() }
}

@Composable
private fun DetailHead(title: String, value: Int) {
    val c = Tomo.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            title,
            Modifier.alignByBaseline().weight(1f, fill = false),
            color = c.text,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text("$value", Modifier.alignByBaseline(), color = c.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val c = Tomo.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = c.muted, fontSize = 13.sp)
        Text(value, color = c.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

/** The tapped day, in words: what you did, for how long, and how it compares with the same weekday last week. */
@Composable
fun DayDetail(point: DayPoint, lastPoint: DayPoint?, goal: Int, isToday: Boolean) {
    val c = Tomo.colors
    val before = lastPoint?.actions ?: 0
    val diff = point.actions - before
    val vs = if (point.actions == before) {
        "Same as last ${weekday(point.day)}"
    } else {
        "${if (diff > 0) "+" else "−"}${abs(diff)} vs last ${weekday(point.day)} ($before)"
    }
    val verdict = when {
        point.actions >= goal -> "Goal reached (${point.actions}/$goal)"
        isToday -> "${goal - point.actions} to go for today's goal"
        else -> "${point.actions}/$goal of the daily goal"
    }
    DetailBox {
        DetailHead((if (isToday) "Today · " else "") + fullDay(point.day), point.actions)
        Text("$verdict · $vs", color = if (point.actions >= goal) c.done else c.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        DetailRow("Topics completed", "${point.topics}")
        DetailRow("Cards reviewed", "${point.cards}")
        DetailRow("Notes read to the end", "${point.notes}")
        DetailRow("Reading and listening", "${point.minutes} min")
    }
}

class LegendItem(val color: Color, val label: String, val dashed: Boolean = false)

@Composable
fun Legend(items: List<LegendItem>) {
    val c = Tomo.colors
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (it in items) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (it.dashed) {
                    Canvas(Modifier.size(14.dp, 2.dp)) { dashed(it.color, Offset(0f, 1.dp.toPx()), Offset(size.width, 1.dp.toPx()), 2.dp) }
                } else {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(it.color))
                }
                Text(it.label, color = c.muted, fontSize = 12.sp)
            }
        }
    }
}

/** A donut of what this week's learning was made of (topics, cards, notes read, articles saved). */
@Composable
fun MixDonut(counts: WeekCounts) {
    val c = Tomo.colors
    val parts = listOf(
        Triple("Topics completed", counts.topics, c.primary),
        Triple("Cards reviewed", counts.cards, hex("#3b6ea8")),
        Triple("Notes read", counts.notesRead, hex("#0b7a57")),
        Triple("Articles saved", counts.articles, hex("#a07cc5"))
    )
    val total = parts.sumOf { it.second }
    val description = if (total == 0) {
        "No learning activity yet this week"
    } else {
        "This week: " + parts.joinToString(", ") { "${it.second} ${it.first.lowercase()}" }
    }
    Row(
        Modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.lg)
    ) {
        Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(132.dp)) {
                val stroke = 22.dp.toPx()
                val r = (size.width - stroke) / 2
                val tl = Offset(size.width / 2 - r, size.height / 2 - r)
                val arc = Size(r * 2, r * 2)
                drawCircle(c.track, r, style = Stroke(stroke))
                if (total > 0) {
                    val circ = 2 * Math.PI * r
                    var start = -90f
                    for ((_, value, color) in parts) {
                        if (value <= 0) continue
                        val sweep = 360f * value / total
                        // a 2px gap between parts, as the dash array leaves
                        val gap = (2.0 / circ * 360).toFloat()
                        drawArc(color, start, max(0f, sweep - gap), false, tl, arc, style = Stroke(stroke))
                        start += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$total", color = c.text, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text("actions", color = c.muted, fontSize = 11.sp)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((label, value, color) in parts) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
                    Text(label, Modifier.weight(1f), color = c.text, fontSize = 13.sp)
                    Text("$value", color = c.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (total > 0) "${(value * 100.0 / total).roundToInt()}%" else "",
                        Modifier.width(34.dp),
                        color = c.muted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.End
                    )
                }
            }
        }
    }
}

// --- range bars (ui/RangeBars.tsx) ---

private fun md(day: String) = formatDay(day, "dMMM")

private fun full(day: String) = formatDay(day, "EEEdMMMyyyy")

/** Week / Month / 3 months / Year: one choice that drives both charts. */
@Composable
fun RangePicker(value: RangeKey, onChange: (RangeKey) -> Unit) {
    val c = Tomo.colors
    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        for (r in RangeKey.entries) {
            val on = r == value
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(Tomo.design.radius.md.dp))
                    .background(if (on) c.primary else c.chipOn)
                    .clickable(role = Role.Tab) { onChange(r) }
                    .semantics { selected = on },
                contentAlignment = Alignment.Center
            ) {
                Text(r.label, color = if (on) c.primaryText else c.text, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
            }
        }
    }
}

/**
 * One bar per day (Month) or per week (3 months, Year), with the same stretch one range earlier as a pale bar behind
 * it and a dashed line for the goal. Tap a bar to read it.
 */
@Composable
fun RangeBars(bars: List<Bar>, bucket: Int, goal: Int, selected: Int, onSelect: (Int) -> Unit) {
    val c = Tomo.colors
    val measurer = rememberTextMeasurer()
    val height = 170.dp
    val top = 18.dp
    val bottom = 26.dp
    val left = 30.dp
    val n = bars.size
    val target = goal * bucket
    val max = WeeklyReviews.niceMax(maxOf(target, bars.maxOfOrNull { it.actions } ?: 0, bars.maxOfOrNull { it.prev } ?: 0, 1))
    val labelEvery = ceil(n / 6.0).toInt()
    val showValues = n <= 14
    BoxWithConstraints(Modifier.fillMaxWidth().height(height)) {
        val slotDp = (maxWidth - left) / n
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val l = left.toPx()
            val t = top.toPx()
            val plotH = size.height - t - bottom.toPx()
            val slot = (size.width - l) / n
            fun y(v: Double) = t + plotH - (v / max * plotH).toFloat()
            grid(measurer, max, l, size.width, ::y, c.border, c.faint)
            bars.forEachIndexed { i, b ->
                val cx = l + slot * i + slot / 2
                val isSel = i == selected
                val w = max(2.dp.toPx(), slot * 0.5f)
                val pw = max(3.dp.toPx(), slot * 0.82f)
                if (isSel) {
                    drawRoundRect(
                        c.chipOn,
                        Offset(l + slot * i, t - 12.dp.toPx()),
                        Size(slot, plotH + 12.dp.toPx() + bottom.toPx() - 4.dp.toPx()),
                        CornerRadius(min(8.dp.toPx(), slot / 2))
                    )
                }
                if (b.prev > 0) {
                    drawRoundRect(
                        c.track,
                        Offset(cx - pw / 2, y(b.prev.toDouble())),
                        Size(pw, b.prev.toFloat() / max * plotH),
                        CornerRadius(
                            min(
                                4.dp.toPx(),
                                pw / 2
                            )
                        )
                    )
                }
                if (b.actions > 0) {
                    drawRoundRect(
                        c.primary,
                        Offset(cx - w / 2, y(b.actions.toDouble())),
                        Size(w, b.actions.toFloat() / max * plotH),
                        CornerRadius(min(4.dp.toPx(), w / 2)),
                        alpha = if (isSel || i == n - 1) 1f else 0.75f
                    )
                    if (showValues) {
                        label(
                            measurer,
                            "${b.actions}",
                            cx,
                            y(b.actions.toDouble()) - 5.dp.toPx(),
                            TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.text)
                        )
                    }
                }
                if ((n - 1 - i) % labelEvery == 0) {
                    val lastBar = i == n - 1
                    label(
                        measurer,
                        if (bucket == 1) "${LocalDate.parse(b.end).dayOfMonth}" else md(b.start),
                        if (lastBar) size.width - 2.dp.toPx() else cx,
                        size.height - 8.dp.toPx(),
                        TextStyle(
                            fontSize = 11.sp,
                            fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Normal,
                            color = if (isSel) c.text else c.muted
                        ),
                        if (lastBar) TextAlign.End else TextAlign.Center
                    )
                }
            }
            dashed(c.done, Offset(l, y(target.toDouble())), Offset(size.width, y(target.toDouble())))
        }
        SlotTargets(n, left, slotDp, height, selected, { i ->
            val b = bars[i]
            "${if (bucket == 1) full(b.end) else "${md(b.start)} to ${md(b.end)}"}: ${b.actions} learning actions. Tap for details."
        }, onSelect)
    }
}

/** The tapped bar in words: its total, whether it reached the goal, and how it compares with the stretch before. */
@Composable
fun RangeBarDetail(bar: Bar, bucket: Int, goal: Int, earlier: String) {
    val c = Tomo.colors
    val target = goal * bucket
    val diff = bar.actions - bar.prev
    val vs = if (diff == 0) "Same as $earlier (${bar.prev})" else "${if (diff > 0) "+" else "−"}${abs(diff)} vs $earlier (${bar.prev})"
    val hit = bar.actions >= target
    val period = if (bucket == 1) "daily" else "weekly"
    val verdict = if (hit) "Goal reached (${bar.actions}/$target)" else "${bar.actions}/$target of the $period goal"
    DetailBox {
        DetailHead(if (bucket == 1) full(bar.end) else "${md(bar.start)} – ${md(bar.end)}", bar.actions)
        Text(
            "$verdict · $vs",
            color = if (hit) c.done else c.muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        if (bucket > 1) DetailRow("Active days", "${bar.activeDays} of $bucket")
    }
}

// --- trend (ui/YearTrendChart.tsx) ---

private fun shortDay(day: String) = formatDay(day, "dMMM")

/** Totals for the span, in three numbers. */
@Composable
fun TrendSummary(trend: Trend) {
    val c = Tomo.colors
    val cells = listOf(
        Triple("Actions", java.text.NumberFormat.getIntegerInstance(Locale.US).format(trend.total), "${one(trend.perDay)} a day"),
        Triple("Active days", "${trend.activeDays}", "of ${trend.points.size}"),
        Triple("Best week", "${trend.best.sum}", "ending ${shortDay(trend.best.end)}")
    )
    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        for ((label, value, sub) in cells) {
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(Tomo.design.radius.md.dp))
                    .background(c.chipOn)
                    .padding(Space.sm),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(label, color = c.muted, fontSize = 11.sp)
                Text(value, color = c.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text(sub, color = c.muted, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}

/**
 * The days of the range as one smooth line (7-day average of daily actions) with a soft fill, a dashed line for your
 * daily goal, and month names along the bottom. Tap anywhere to read that day.
 */
@Composable
fun TrendLine(trend: Trend, goal: Int, selected: Int, onSelect: (Int) -> Unit) {
    val c = Tomo.colors
    val measurer = rememberTextMeasurer()
    val pts = trend.points
    val n = pts.size
    val max = WeeklyReviews.niceMax(ceil(maxOf(goal.toDouble(), pts.maxOfOrNull { it.avg7 } ?: 0.0)).toInt())
    val ticks = YearTrend.axisTicks(pts.map { it.day })
    val sel = pts.getOrNull(selected)
    val leftDp = 30.dp
    val rightDp = 12.dp
    BoxWithConstraints(Modifier.fillMaxWidth().height(180.dp)) {
        val widthDp = maxWidth
        fun pick(xPx: Float, density: Float) {
            val plotW = max(1f, (widthDp - leftDp - rightDp).value * density)
            onSelect(((xPx - leftDp.value * density) / plotW * (n - 1)).roundToInt().coerceIn(0, n - 1))
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .pointerInput(n, widthDp) { detectTapGestures { pick(it.x, density) } }
                .clearAndSetSemantics {
                    contentDescription = "Learning actions over $n days. " +
                        (
                            sel?.let { "${formatDay(it.day, "EEEdMMMyyyy")}: ${it.actions} actions, ${one(it.avg7)} a day over the week." }
                                ?: ""
                            )
                    customActions = listOf(
                        androidx.compose.ui.semantics.CustomAccessibilityAction("Next day") {
                            onSelect((selected + 1).coerceAtMost(n - 1))
                            true
                        },
                        androidx.compose.ui.semantics.CustomAccessibilityAction("Previous day") {
                            onSelect((selected - 1).coerceAtLeast(0))
                            true
                        }
                    )
                }
        ) {
            val l = leftDp.toPx()
            val r = rightDp.toPx()
            val t = 16.dp.toPx()
            val plotH = size.height - t - 24.dp.toPx()
            val plotW = max(1f, size.width - l - r)
            fun x(i: Int) = l + if (n == 1) plotW / 2 else plotW * i / (n - 1)
            fun y(v: Double) = t + plotH - (v / max * plotH).toFloat()
            grid(measurer, max, l, size.width - r, ::y, c.border, c.faint)
            val line = Path().apply {
                pts.forEachIndexed { i, p -> if (i == 0) moveTo(x(i), y(p.avg7)) else lineTo(x(i), y(p.avg7)) }
            }
            val area = Path().apply {
                addPath(line)
                lineTo(x(n - 1), y(0.0))
                lineTo(x(0), y(0.0))
                close()
            }
            drawPath(area, c.primary, alpha = 0.12f)
            dashed(c.muted, Offset(l, y(goal.toDouble())), Offset(size.width - r, y(goal.toDouble())))
            drawPath(line, c.primary, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            if (sel != null) {
                drawLine(c.muted, Offset(x(selected), t), Offset(x(selected), t + plotH), 1.dp.toPx())
                drawCircle(c.card, 5.5.dp.toPx() + 1.dp.toPx(), Offset(x(selected), y(sel.avg7)))
                drawCircle(c.primary, 5.5.dp.toPx() - 1.dp.toPx(), Offset(x(selected), y(sel.avg7)))
            }
            for (tk in ticks) {
                val lastTick = tk.index == n - 1
                label(
                    measurer,
                    tk.label,
                    if (lastTick) size.width - 2.dp.toPx() else x(tk.index),
                    size.height - 7.dp.toPx(),
                    TextStyle(fontSize = 11.sp, color = c.muted),
                    if (lastTick) TextAlign.End else TextAlign.Center
                )
            }
        }
    }
}

/** The tapped day: its own count, the week around it, and how that week compares with your usual. */
@Composable
fun TrendDetail(trend: Trend, index: Int, goal: Int) {
    val c = Tomo.colors
    val p = trend.points.getOrNull(index) ?: return
    val usual = trend.perDay
    val vs = if (p.avg7 >= usual) "${one(p.avg7 - usual)} above" else "${one(usual - p.avg7)} below"
    DetailBox {
        DetailHead(formatDay(p.day, "EEEdMMMyyyy"), p.actions)
        Text(
            if (p.actions >= goal) "Goal reached (${p.actions}/$goal)" else "${p.actions}/$goal of the daily goal",
            color = if (p.actions >= goal) c.done else c.muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        DetailRow("That week (7 days)", "${p.sum7} actions · ${one(p.avg7)} a day")
        DetailRow("Your usual", "${one(usual)} a day ($vs)")
    }
}
