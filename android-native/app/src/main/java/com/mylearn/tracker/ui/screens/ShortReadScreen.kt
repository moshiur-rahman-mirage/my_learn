package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.ShortReadKind
import com.mylearn.tracker.data.repo.ShortReads
import com.mylearn.tracker.domain.ShortReadCandidate
import com.mylearn.tracker.state.ShortReadPicks
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.ui.components.ArticleCover
import com.mylearn.tracker.ui.components.Card
import com.mylearn.tracker.ui.components.EmptyState
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.homes.openReader
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.theme.Fonts
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import java.text.NumberFormat
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

/**
 * Daily Three: three random unread notes as cards you swipe through. They stay the same while you come and go; the
 * shuffle button swaps them for three others ((tabs)/short-read.tsx).
 */
@Composable
fun ShortReadScreen() {
    val c = Tomo.colors
    val scope = rememberCoroutineScope()
    var kind by rememberSaveable { mutableStateOf(ShortReadKind.UNREAD) }
    var picksOf by remember { mutableStateOf<Pair<ShortReadKind, List<ShortReadCandidate>>?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(kind) {
        try {
            val list = AppGraph.read { ShortReadPicks.ensurePicks(it, kind) }
            picksOf = kind to list
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: e.toString()
        }
    }
    val picks = picksOf?.takeIf { it.first == kind }?.second

    // which picks are already read (three ids: cheap), so finished ones show a tick
    val ids = picks.orEmpty().map { it.itemId }
    val readIds = rememberQuery("short-read-read:${ids.joinToString(",")}") { db -> ShortReads.readAmong(db, ids) }.data

    // the page dot belongs to one kind of list; switching kind starts again at 0
    val pager = rememberPagerState { picks?.size ?: 0 }
    LaunchedEffect(kind, picks) { pager.scrollToPage(0) }

    val refresh: () -> Unit = {
        scope.launch {
            refreshing = true
            error = null
            try {
                val list = AppGraph.read { ShortReadPicks.refreshPicks(it, kind) }
                picksOf = kind to list
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: e.toString()
            } finally {
                refreshing = false
            }
        }
    }

    if (picks == null) {
        if (error != null) ErrorText(error) else Loading()
        return
    }
    val reviewing = kind == ShortReadKind.READ
    val readCount = if (readIds != null) picks.count { it.itemId in readIds } else 0
    val totalMinutes = picks.sumOf { it.minutes }

    Column(Modifier.fillMaxSize().background(c.bg)) {
        Row(
            Modifier.padding(start = Space.lg, end = Space.lg, top = Space.sm, bottom = Space.lg),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (reviewing) "READ AGAIN" else "DAILY THREE", style = Tomo.type.overline, color = c.primary)
                Text(
                    when {
                        picks.isEmpty() -> if (reviewing) "Nothing read yet" else "You’re all caught up"
                        else -> "${picks.size} pick${if (picks.size == 1) "" else "s"} · about $totalMinutes min"
                    },
                    style = Tomo.type.title,
                    color = c.text
                )
                if (picks.isNotEmpty()) {
                    Text("$readCount of ${picks.size} read · swipe to browse", style = Tomo.type.caption, color = c.muted)
                }
            }
            val src = remember { MutableInteractionSource() }
            val pressed by src.collectIsPressedAsState()
            Row(
                Modifier
                    .alpha(if (pressed) 0.7f else 1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(Tomo.design.radius.pill.dp))
                    .background(c.chipOn)
                    .clickable(src, null, enabled = !refreshing, role = Role.Button, onClick = refresh)
                    .semantics { contentDescription = "Refresh picks" }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (refreshing) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = c.primary, strokeWidth = 2.dp)
                } else {
                    Icon("shuffle", 18.dp, c.primary)
                }
                Text("Refresh picks", color = c.primary, fontWeight = FontWeight.ExtraBold)
            }
        }

        KindSwitch(kind) { kind = it }

        if (picks.isEmpty()) {
            Box(Modifier.padding(horizontal = Space.lg)) {
                Card(Modifier.fillMaxWidth()) {
                    EmptyState(
                        if (reviewing) "No read notes yet" else "Nothing unread",
                        message = if (reviewing) {
                            "Notes you finish reading will show up here."
                        } else {
                            "New or updated notes will appear here."
                        },
                        icon = "book-outline",
                        action = { Icon("checkmark-done", 28.dp, c.primary) }
                    )
                }
            }
        } else {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                // the next card peeks in at the right edge, so it's clear there is more to swipe to
                val cardWidth = maxWidth - Space.lg * 2 - 28.dp
                // every card is as tall as the tallest, like the RN row: the first pass measures, the next one evens out
                var tallest by remember(picks) { mutableIntStateOf(0) }
                val density = LocalDensity.current
                HorizontalPager(
                    pager,
                    pageSize = PageSize.Fixed(cardWidth),
                    contentPadding = PaddingValues(horizontal = Space.lg),
                    pageSpacing = Space.md,
                    verticalAlignment = Alignment.Top,
                    key = { picks[it].itemId }
                ) { index ->
                    val item = picks[index]
                    PickCard(
                        item,
                        index,
                        picks.size,
                        readIds?.contains(item.itemId) == true,
                        height = if (tallest > 0) with(density) { tallest.toDp() } else null,
                        onMeasured = { if (it > tallest) tallest = it }
                    )
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = Space.lg)
                    .semantics { contentDescription = "Card ${pager.currentPage + 1} of ${picks.size}" },
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
            ) {
                picks.forEachIndexed { i, _ ->
                    val on = i == pager.currentPage
                    Box(
                        Modifier.width(
                            if (on) 20.dp else 6.dp
                        ).height(6.dp).clip(RoundedCornerShape(3.dp)).background(if (on) c.primary else c.track)
                    )
                }
            }
        }
        Box(Modifier.padding(horizontal = Space.lg)) { ErrorText(error) }
    }
}

@Composable
private fun KindSwitch(kind: ShortReadKind, onChange: (ShortReadKind) -> Unit) {
    val c = Tomo.colors
    val pill = RoundedCornerShape(Tomo.design.radius.pill.dp)
    Row(
        Modifier
            .padding(start = Space.lg, end = Space.lg, bottom = Space.lg)
            .fillMaxWidth()
            .clip(pill)
            .background(c.track)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        for ((value, label) in listOf(ShortReadKind.UNREAD to "Unread", ShortReadKind.READ to "Read")) {
            val on = kind == value
            Box(
                Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(pill)
                    .background(if (on) c.card else Color.Transparent)
                    .clickable(role = Role.RadioButton) { onChange(value) }
                    .semantics { selected = on },
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = if (on) c.primary else c.muted, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun PickCard(item: ShortReadCandidate, index: Int, count: Int, read: Boolean, height: Dp?, onMeasured: (Int) -> Unit) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val radius = Tomo.design.radius.lg.dp
    val shape = RoundedCornerShape(radius)
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val pill = RoundedCornerShape(Tomo.design.radius.pill.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (height != null) Modifier.height(height) else Modifier)
            .onSizeChanged { onMeasured(it.height) }
            .scale(if (pressed) 0.985f else 1f)
            .clip(shape)
            .background(c.card)
            .border(1.dp, c.border, shape)
            .clickable(src, null, role = Role.Button) { navigator.openReader(item.itemId) }
            .semantics(mergeDescendants = true) {
                contentDescription = "Read ${item.name}, ${item.minutes} minutes${if (read) ", already read" else ""}"
            }
    ) {
        ArticleCover(item.planName, 170.dp, radius) {
            Row(
                Modifier.fillMaxWidth().padding(Space.lg),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(Modifier.clip(pill).background(Color(0x38000000)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("${index + 1} / $count", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
                if (read) {
                    Row(
                        Modifier.clip(pill).background(Color(0xe6ffffff)).padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon("checkmark", 12.dp, c.primary)
                        Text("READ", color = c.primary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Text(
                "${index + 1}".padStart(2, '0'),
                Modifier.align(Alignment.BottomStart).padding(start = Space.lg, bottom = Space.md),
                style = Tomo.type.display.copy(fontSize = 56.sp, lineHeight = 60.sp),
                color = Color(0x40ffffff)
            )
        }
        Column(
            (if (height != null) Modifier.weight(1f) else Modifier).heightIn(min = 250.dp).padding(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            Text(
                item.planName.uppercase() + (item.parentName?.let { "  ·  ${it.uppercase()}" } ?: ""),
                style = Tomo.type.overline,
                color = c.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                item.name,
                style = Tomo.type.title.copy(fontSize = 24.sp, lineHeight = 30.sp),
                color = if (read) c.muted else c.text,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (item.excerpt.isNotEmpty()) {
                Text(
                    item.excerpt,
                    fontFamily = Fonts.serifText,
                    fontSize = 15.sp,
                    lineHeight = 23.sp,
                    color = c.muted,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(if (height != null) Modifier.weight(1f) else Modifier)
            Row(
                Modifier.padding(top = Space.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.md)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon("time-outline", 14.dp, c.muted)
                    Text(
                        "${item.minutes} min · ${NumberFormat.getIntegerInstance().format(item.wordCount)} words",
                        style = Tomo.type.caption,
                        color = c.muted
                    )
                }
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.height(38.dp).clip(pill).background(c.primary).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(if (read) "Read again" else "Read", color = c.primaryText, fontWeight = FontWeight.ExtraBold)
                    Icon("arrow-forward", 16.dp, c.primaryText)
                }
            }
        }
    }
}
