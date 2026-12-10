package com.mylearn.tracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.domain.ReadingTime
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TICK_MS = 15_000L

/**
 * Counts the time this screen is open and in front (not in the background) towards today's reading minutes. [id] is
 * the book's id, or "n<item id>" for a note, so books and notes share one daily total.
 */
@Composable
fun TrackReadingTime(id: String) {
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(id) {
        withContext(Dispatchers.IO) { AppGraph.readingTime.load() }
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = System.currentTimeMillis()
            try {
                while (true) {
                    delay(TICK_MS)
                    val now = System.currentTimeMillis()
                    AppGraph.readingTime.add(id, last, now - last)
                    last = now
                    AppGraph.scope.launch(AppGraph.io) { AppGraph.readingTime.save() }
                }
            } finally {
                // leaving or pausing: credit the part of the last 15 seconds
                AppGraph.readingTime.add(id, last, System.currentTimeMillis() - last)
                AppGraph.scope.launch(AppGraph.io) { AppGraph.readingTime.save() }
            }
        }
    }
}

/** Home: minutes read today (books, notes and listening) and the last seven days as small bars. */
@Composable
fun ReadingMinutesCard(padX: Dp = Space.lg) {
    val c = Tomo.colors
    val days by AppGraph.readingTime.days.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { AppGraph.readingTime.load() } }
    val today = LocalDate.now()
    val week = remember(days, today) {
        (6 downTo 0).map { back ->
            val d = today.minusDays(back.toLong())
            d to ReadingTime.minutesOn(days, com.mylearn.tracker.domain.Dates.formatDay(d))
        }
    }
    val total = week.sumOf { it.second }
    if (total == 0L) return
    val todayMin = week.last().second
    val top = (week.maxOf { it.second }).coerceAtLeast(1)
    val shape = RoundedCornerShape(Tomo.design.radius.card.dp)
    Row(
        Modifier
            .padding(horizontal = padX)
            .fillMaxWidth()
            .clip(shape)
            .background(c.card)
            .border(1.dp, c.border, shape)
            .clearAndSetSemantics { contentDescription = "Reading today: $todayMin minutes. Last seven days: $total minutes." }
            .padding(horizontal = Space.md, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("$todayMin min read today", color = c.text, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Text("$total min in 7 days", style = Tomo.type.caption, color = c.muted)
        }
        Row(Modifier.height(32.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
            for ((i, d) in week.withIndex()) {
                val h = (3 + 29 * d.second.toFloat() / top).dp
                Box(
                    Modifier
                        .width(10.dp)
                        .height(h)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (i == week.lastIndex) c.primary else c.track)
                )
            }
        }
    }
}
