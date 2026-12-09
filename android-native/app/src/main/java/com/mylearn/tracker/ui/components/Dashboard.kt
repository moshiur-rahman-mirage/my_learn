package com.mylearn.tracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.domain.DayActivity
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** The daily goal as a ring, with [content] in the middle (ui/dashboard.tsx GoalRing). */
@Composable
fun GoalRing(value: Int, goal: Int, size: Dp = 184.dp, content: @Composable BoxScope.() -> Unit = {}) {
    val c = Tomo.colors
    val fraction = if (goal > 0) min(1f, value.toFloat() / goal) else 0f
    Box(
        Modifier
            .size(size)
            .semantics(mergeDescendants = true) {
                contentDescription = "Daily goal"
                stateDescription = "$value of $goal learning actions today"
                progressBarRangeInfo = ProgressBarRangeInfo(min(value, goal).toFloat(), 0f..max(1, goal).toFloat())
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(size)) {
            val stroke = 16.dp.toPx()
            val inset = stroke / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(c.track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            // nothing drawn at 0%: a round line cap would still paint a dot
            if (fraction >
                0f
            ) {
                drawArc(c.primary, -90f, 360f * fraction, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        content()
    }
}

private val INTENSITY = listOf(0.3f, 0.5f, 0.75f, 1f)

/** A compact calendar heatmap for one year, with one square per day (ui/dashboard.tsx YearHeatmap). */
@Composable
fun YearHeatmap(days: List<DayActivity>, year: Int, onChangeYear: (Int) -> Unit) {
    val c = Tomo.colors
    val maxActions = max(0, days.maxOfOrNull { it.actions } ?: 0)
    // JS getDay(): Sunday is 0
    val firstWeekday = LocalDate.of(year, 1, 1).dayOfWeek.value % 7
    val weekCount = ceil((firstWeekday + days.size) / 7.0).toInt()
    val totalActions = days.sumOf { it.actions }
    val currentYear = LocalDate.now().year
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]

    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            YearArrow("chevron-back", "Previous year", year > 1) { onChangeYear(year - 1) }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$year", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                Text("${NumberFormat.getIntegerInstance(locale).format(totalActions)} actions", color = c.muted, fontSize = 10.sp)
            }
            YearArrow("chevron-forward", "Next year", year < currentYear) { onChangeYear(year + 1) }
        }

        Row(Modifier.fillMaxWidth()) {
            for (m in 1..12) {
                Text(
                    java.time.Month.of(m).getDisplayName(TextStyle.SHORT, locale),
                    Modifier.weight(1f),
                    color = c.muted,
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }

        // every week column gets the same whole-pixel width, so the squares line up (weights round unevenly)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val density = LocalDensity.current
            val cell = with(density) {
                val gap = 1.dp.toPx()
                floor((constraints.maxWidth - gap * (weekCount - 1)) / weekCount).toDp()
            }
            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                for (week in 0 until weekCount) {
                    Column(Modifier.width(cell), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        for (weekday in 0 until 7) {
                            val index = week * 7 + weekday - firstWeekday
                            val day = days.getOrNull(index)
                            val level = if (day != null && day.actions > 0 && maxActions > 0) {
                                max(1, ceil(day.actions.toDouble() / maxActions * INTENSITY.size).toInt())
                            } else {
                                0
                            }
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .then(
                                        if (day != null) {
                                            Modifier.semantics { contentDescription = "${day.day}: ${day.actions} actions" }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .alpha(if (level == 0) 1f else INTENSITY[level - 1])
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(
                                        when {
                                            day == null -> androidx.compose.ui.graphics.Color.Transparent
                                            level == 0 -> c.track
                                            else -> c.primary
                                        }
                                    )
                            )
                        }
                    }
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { contentDescription = "Activity scale from less activity to more activity" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)
        ) {
            Text("Less", color = c.muted, fontSize = 10.sp)
            (listOf(0f) + INTENSITY).forEachIndexed { i, a ->
                Box(
                    Modifier
                        .size(7.dp)
                        .alpha(if (i == 0) 1f else a)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (i == 0) c.track else c.primary)
                )
            }
            Text("More", color = c.muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun YearArrow(icon: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(32.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = label
                if (!enabled) disabled()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, 18.dp, Tomo.colors.muted)
    }
}

private fun weekdayShort(day: String): String = LocalDate.parse(day).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3)

/** Simple vertical bars for a week of counts (ui/dashboard.tsx BarChart). */
@Composable
fun BarChart(data: List<DayActivity>, height: Dp = 120.dp) {
    val c = Tomo.colors
    val top = max(1, data.maxOfOrNull { it.actions } ?: 0)
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Row(
            Modifier.fillMaxWidth().height(height),
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
            verticalAlignment = Alignment.Bottom
        ) {
            data.forEachIndexed { i, d ->
                val last = i == data.lastIndex
                Column(
                    Modifier
                        .weight(1f)
                        .height(height)
                        .clearAndSetSemantics { contentDescription = "${weekdayShort(d.day)}: ${d.actions}" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (d.actions > 0) Text("${d.actions}", Modifier.padding(bottom = 2.dp), color = c.muted, fontSize = 10.sp)
                    Box(
                        Modifier
                            .fillMaxWidth(0.62f)
                            .height(max(4f, d.actions.toFloat() / top * (height.value - 18)).dp)
                            .alpha(if (last) 1f else 0.55f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (last) {
                                    c.primary
                                } else if (d.actions > 0) {
                                    c.done
                                } else {
                                    c.track
                                }
                            )
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            for (d in data) {
                Text(weekdayShort(d.day), Modifier.weight(1f), color = c.muted, fontSize = 11.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

/** A small figure with its icon and label (ui/dashboard.tsx StatTile). */
@Composable
fun RowScope.StatTile(icon: String, value: String, label: String, tint: androidx.compose.ui.graphics.Color? = null) {
    val c = Tomo.colors
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(Tomo.design.radius.md.dp))
            .background(c.bg)
            .padding(vertical = Space.md)
            .clearAndSetSemantics { contentDescription = "$value $label" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(c.chipOn), contentAlignment = Alignment.Center) {
            Icon(icon, 18.dp, tint ?: c.primary)
        }
        Text(value, color = c.text, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
        Text(label, color = c.muted, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}

/** A level badge with its XP bar (ui/dashboard.tsx LevelBar). */
@Composable
fun LevelBar(level: Int, title: String, into: Int, span: Int) {
    val c = Tomo.colors
    Column(
        Modifier.clearAndSetSemantics { contentDescription = "Level $level, $title. $into of $span XP to the next level" },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(Tomo.design.radius.pill.dp))
                    .background(c.primary)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text("LV $level", color = c.primaryText, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
            Text(title, Modifier.weight(1f), color = c.text, fontWeight = FontWeight.Bold)
            Text("$into / $span XP", color = c.muted, fontSize = 12.sp)
        }
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.track)) {
            val f = (into.toFloat() / max(1, span)).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth((f * 100).roundToInt() / 100f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.primary))
        }
    }
}

/** A solid strip behind the status bar, for screens that draw under it, so scrolled content doesn't run under the clock. */
@Composable
fun BoxScope.StatusBarShade() {
    Box(Modifier.align(Alignment.TopStart).fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(Tomo.colors.bg))
}
