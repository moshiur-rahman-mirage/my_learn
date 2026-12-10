package com.mylearn.tracker.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import kotlin.math.abs
import kotlinx.coroutines.launch

// Ports of mobile/src/ui/ActionSheet.tsx, SwipeRow.tsx and DatePickerSheet.tsx.

data class SheetAction(
    val label: String,
    val icon: String,
    val destructive: Boolean = false,
    val disabled: Boolean = false,
    val onClick: () -> Unit
)

/** The bottom-sheet frame both sheets share: card colour, 24dp top corners, a drag handle, drag down to close. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TomoSheet(onClose: () -> Unit, content: @Composable () -> Unit) {
    val c = Tomo.colors
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = c.card,
        scrimColor = Color(0x66000000),
        dragHandle = { BottomSheetDefaults.DragHandle(color = c.track, width = 36.dp, height = 4.dp) }
    ) {
        Box(Modifier.navigationBarsPadding()) { content() }
    }
}

/** A bottom sheet of actions; long lists (one action per plan) scroll inside it. Shown while [visible]. */
@Composable
fun ActionSheet(visible: Boolean, actions: List<SheetAction>, onClose: () -> Unit, title: String? = null) {
    if (!visible) return
    val c = Tomo.colors
    val haptic = LocalHapticFeedback.current
    TomoSheet(onClose) {
        Column(Modifier.padding(bottom = Space.sm)) {
            if (title != null) {
                Text(
                    title,
                    Modifier.padding(horizontal = Space.lg, vertical = Space.sm),
                    color = c.muted,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(Modifier.verticalScroll(rememberScrollState())) {
                actions.forEach { a ->
                    val tint = if (a.destructive) c.danger else c.text
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable(enabled = !a.disabled, role = Role.Button) {
                                haptic.performHapticFeedback(
                                    if (a.destructive) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                                )
                                onClose()
                                a.onClick()
                            }
                            .alpha(if (a.disabled) 0.4f else 1f)
                            .padding(horizontal = Space.lg),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space.md)
                    ) {
                        Icon(a.icon, 22.dp, tint)
                        Text(a.label, Modifier.weight(1f), color = tint, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

/** One side of a [SwipeRow]: the icon shown behind the row, its colour, and what a full swipe does. */
data class SwipeSide(val icon: String, val color: Color, val onTrigger: () -> Unit)

private const val TRIGGER_DP = 88f
private const val MAX_DP = 140f

/**
 * A row that follows a horizontal drag and runs an action when released far enough: drag right for [right], left
 * for [left]. The row always springs back (the list reloads with the new state). Vertical scrolling is untouched.
 */
@Composable
fun SwipeRow(left: SwipeSide? = null, right: SwipeSide? = null, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val trigger = with(density) { TRIGGER_DP.dp.toPx() }
    val max = with(density) { MAX_DP.dp.toPx() }
    val x = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var dir by remember { mutableStateOf(0) }
    val state = rememberDraggableState { delta ->
        val next = (x.value + delta).coerceIn(if (left != null) -max else 0f, if (right != null) max else 0f)
        dir = if (next > 0) {
            1
        } else if (next < 0) {
            -1
        } else {
            0
        }
        scope.launch { x.snapTo(next) }
    }
    val side = when (dir) {
        1 -> right
        -1 -> left
        else -> null
    }
    Box {
        if (side != null) {
            Box(
                Modifier.matchParentSize().background(side.color).padding(horizontal = 24.dp),
                contentAlignment = if (dir > 0) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Icon(side.icon, 26.dp, Color.White)
            }
        }
        Box(
            Modifier
                .graphicsLayer { translationX = x.value }
                .draggable(
                    state,
                    Orientation.Horizontal,
                    enabled = left != null || right != null,
                    onDragStopped = {
                        val moved = x.value
                        val s = if (moved > 0) right else left
                        if (s != null && abs(moved) >= trigger) s.onTrigger()
                        x.animateTo(0f, spring(dampingRatio = 1f))
                        dir = 0
                    }
                )
        ) { content() }
    }
}

// --- the calendar ---

/** The month's days in Monday-first weeks: null for the blanks before the 1st and after the last day. */
fun monthCells(month: YearMonth): List<String?> {
    val lead = month.atDay(1).dayOfWeek.value - 1 // Monday is 1
    val cells = MutableList<String?>(lead) { null }
    for (d in 1..month.lengthOfMonth()) cells += Dates.formatDay(month.atDay(d))
    while (cells.size % 7 != 0) cells += null
    return cells
}

/** A month calendar in a bottom sheet: pick a day instead of typing yyyy-MM-dd. Days before [min] can't be picked. */
@Composable
fun DatePickerSheet(visible: Boolean, value: String, onPick: (String) -> Unit, onClose: () -> Unit, min: String? = null) {
    if (!visible) return
    val c = Tomo.colors
    val d = Tomo.design
    val haptic = LocalHapticFeedback.current
    val tap = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    val start = value.ifEmpty { Dates.today() }
    var month by remember { mutableStateOf(YearMonth.from(LocalDate.parse(start))) }
    val now = Dates.today()
    val locale = LocalConfiguration.current.locales[0]
    TomoSheet(onClose) {
        Column(
            Modifier.padding(start = Space.lg, end = Space.lg, bottom = Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NavArrow("chevron-back", "Previous month") {
                    tap()
                    month = month.minusMonths(1)
                }
                Text(
                    month.atDay(1).format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
                    Modifier.weight(1f).semantics { heading() },
                    textAlign = TextAlign.Center,
                    color = c.text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                NavArrow("chevron-forward", "Next month") {
                    tap()
                    month = month.plusMonths(1)
                }
            }
            Row {
                DayOfWeek.entries.forEach {
                    Text(
                        it.getDisplayName(TextStyle.NARROW, locale),
                        Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        color = c.muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            monthCells(month).chunked(7).forEach { week ->
                Row {
                    week.forEach { day ->
                        Box(Modifier.weight(1f).heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
                            if (day != null) {
                                val on = day == value
                                val disabled = min != null && day < min
                                val isToday = day == now
                                val shape = RoundedCornerShape(if (d.radius.pill == 999) 19.dp else d.radius.sm.dp)
                                Box(
                                    Modifier
                                        .size(38.dp)
                                        .then(if (on) Modifier.background(c.primary, shape) else Modifier)
                                        .then(if (isToday && !on) Modifier.border(1.dp, c.primary, shape) else Modifier)
                                        .semantics {
                                            contentDescription = dayLabel(day)
                                            selected = on
                                            if (disabled) disabled()
                                        }
                                        .clickable(enabled = !disabled, role = Role.Button) {
                                            tap()
                                            onPick(day)
                                            onClose()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        day.substring(8).toInt().toString(),
                                        color = if (on) {
                                            c.primaryText
                                        } else if (disabled) {
                                            c.faint
                                        } else {
                                            c.text
                                        },
                                        fontWeight = if (on || isToday) FontWeight.ExtraBold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavArrow(icon: String, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, 22.dp, Tomo.colors.text, contentDescription = label)
    }
}
