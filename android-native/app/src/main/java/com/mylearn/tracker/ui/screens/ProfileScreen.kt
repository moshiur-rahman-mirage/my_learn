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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.Stats
import com.mylearn.tracker.domain.Badge
import com.mylearn.tracker.domain.BadgeTier
import com.mylearn.tracker.state.SyncController
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.sync.SyncClient
import com.mylearn.tracker.ui.components.Card
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.LevelBar
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.StatusBarShade
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import com.mylearn.tracker.ui.theme.hex
import java.text.NumberFormat
import java.util.Locale

private val US = NumberFormat.getIntegerInstance(Locale.US)

@Composable
private fun BadgeTile(badge: Badge, width: Dp) {
    val c = Tomo.colors
    val tint = hex(badge.tier.color)
    val label = "${badge.tier.label} badge, ${badge.title}: ${badge.description}. " +
        if (badge.earned) "Earned" else "${US.format(badge.value)} of ${US.format(badge.target)}"
    Column(
        Modifier
            .width(width)
            .alpha(if (badge.earned) 1f else 0.8f)
            .clip(RoundedCornerShape(Tomo.design.radius.md.dp))
            .background(if (badge.earned) c.chipOn else c.bg)
            .clearAndSetSemantics { contentDescription = label }
            .padding(vertical = Space.md, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(if (badge.earned) tint else c.track)
                .border(3.dp, if (badge.earned) tint else c.track, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(if (badge.earned) badge.icon else "lock-closed-outline", 26.dp, if (badge.earned) Color.White else c.faint)
        }
        Text(
            badge.title,
            Modifier.heightIn(min = 32.dp),
            color = c.text,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        if (badge.earned) {
            Text(badge.tier.label.uppercase(), color = tint, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
        } else {
            Box(Modifier.fillMaxWidth(0.7f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(c.track)) {
                Box(Modifier.fillMaxWidth(badge.progress.toFloat().coerceIn(0f, 1f)).height(4.dp).background(tint))
            }
            Text("${US.format(badge.value)} / ${US.format(badge.target)}", color = c.muted, fontSize = 10.sp)
        }
    }
}

/** Badges in rows of three (31% each, as RN), wrapping. */
@Composable
private fun BadgeGrid(list: List<Badge>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val w = maxWidth * 0.31f
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            for (b in list) BadgeTile(b, w)
        }
    }
}

@Composable
private fun ShelfHeading(text: String, detail: String? = null) {
    val c = Tomo.colors
    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        Text(text, Modifier.alignByBaseline(), color = c.text, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        if (detail != null) Text(detail, Modifier.alignByBaseline(), color = c.muted, fontSize = 13.sp)
    }
}

/**
 * Badges: what you have earned first, then the three closest to unlocking, then (on request) every badge grouped by
 * tier. Leading with a wall of padlocks was discouraging.
 */
@Composable
private fun BadgeShelf(badges: List<Badge>) {
    val c = Tomo.colors
    var all by rememberSaveable { mutableStateOf(false) }
    val earned = badges.filter { it.earned }
    val next = badges.filter { !it.earned }.sortedByDescending { it.progress }.take(3)
    Column(verticalArrangement = Arrangement.spacedBy(Space.lg)) {
        if (earned.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                ShelfHeading("Earned", "${earned.size} of ${badges.size}")
                BadgeGrid(earned)
            }
        }
        if (next.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                ShelfHeading("Next up", "closest to unlocking")
                BadgeGrid(next)
            }
        }
        val pill = RoundedCornerShape(Tomo.design.radius.pill.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(pill)
                .border(1.dp, c.border, pill)
                .clickable(role = Role.Button) { all = !all }
                .semantics { stateDescription = if (all) "Expanded" else "Collapsed" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Text(if (all) "Hide all badges" else "See all ${badges.size} badges", color = c.text, fontWeight = FontWeight.Bold)
            Icon(if (all) "chevron-up" else "chevron-down", 16.dp, c.muted)
        }
        if (all) AllBadges(badges)
    }
}

/** Every badge grouped by tier. */
@Composable
private fun AllBadges(badges: List<Badge>) {
    val c = Tomo.colors
    Column(verticalArrangement = Arrangement.spacedBy(Space.lg)) {
        for (tier in BadgeTier.entries) {
            val group = badges.filter { it.tier == tier }
            val have = group.count { it.earned }
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(hex(tier.color)))
                    Text(tier.label, color = c.text, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Text("$have of ${group.size}", color = c.muted, fontSize = 13.sp)
                }
                BadgeGrid(group)
            }
        }
    }
}

@Composable
private fun LinkRow(icon: String, label: String, detail: String?, onClick: () -> Unit) {
    val c = Tomo.colors
    val src = androidx.compose.runtime.remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .alpha(if (pressed) 0.6f else 1f)
            .clickable(src, null, role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(c.chipOn), contentAlignment = Alignment.Center) {
            Icon(icon, 18.dp, c.primary)
        }
        Text(label, Modifier.weight(1f), color = c.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        if (detail != null) Text(detail, color = c.muted, fontSize = 13.sp)
        Icon("chevron-forward", 18.dp, c.faint)
    }
}

/** Your level, lifetime numbers and badges; the way to Settings and Sync ((tabs)/profile.tsx). */
@Composable
fun ProfileScreen() {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val prefs by AppGraph.prefs.prefs.collectAsStateWithLifecycle()
    val goal = prefs.dailyGoal.toInt()
    val syncError = SyncController.sync.collectAsStateWithLifecycle().value.lastError
    val q = rememberQuery("profile:$goal") { db -> Stats.load(db, goal) to (SyncClient.readConfig(db).token != null) }
    val data = q.data
    if (data == null) {
        if (q.error != null) ErrorText(q.error) else Loading()
        return
    }
    val (s, paired) = data
    val earned = s.badges.count { it.earned }
    val numbers = listOf(
        Triple("checkmark-done", s.totals.topicsDone, "topics done"),
        Triple("create", s.totals.notes, "notes"),
        Triple("book", s.totals.reads, "notes read"),
        Triple("flame", s.totals.bestStreak, "best streak"),
        Triple("albums", s.totals.cardStages, "card levels gained"),
        Triple("refresh-circle", s.totals.reviewStages, "reviews passed"),
        Triple("ribbon", s.totals.plansFinished, "plans finished"),
        Triple("trophy", earned, "badges")
    )
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = Space.lg, end = Space.lg, top = top + Space.md, bottom = Space.xl * 2),
            verticalArrangement = Arrangement.spacedBy(Space.lg)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Profile", Modifier.weight(1f).semantics { heading() }, style = Tomo.type.display, color = c.text)
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(c.card)
                        .border(1.dp, c.border, CircleShape)
                        .clickable(role = Role.Button) { navigator.go(Routes.SETTINGS) }
                        .semantics { contentDescription = "Settings" },
                    contentAlignment = Alignment.Center
                ) { Icon("settings-outline", 20.dp, c.text) }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.lg)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
                        Box(Modifier.size(76.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
                            Text("${s.level.level}", color = c.primaryText, fontSize = 30.sp, fontWeight = FontWeight.Black)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(s.level.title, color = c.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                            Text("${US.format(s.xp)} XP · $earned/${s.badges.size} badges", color = c.muted)
                        }
                    }
                    LevelBar(s.level.level, "${s.level.nextAt - s.xp} XP to level ${s.level.level + 1}", s.level.into, s.level.span)
                }
            }

            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val w = maxWidth * 0.485f
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    for ((icon, value, label) in numbers) {
                        Column(
                            Modifier
                                .width(w)
                                .clip(RoundedCornerShape(Tomo.design.radius.md.dp))
                                .background(c.card)
                                .border(1.dp, c.border, RoundedCornerShape(Tomo.design.radius.md.dp))
                                .clearAndSetSemantics { contentDescription = "$value $label" }
                                .padding(Space.md),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(icon, 18.dp, c.primary)
                            Text(US.format(value), color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Black)
                            Text(label, color = c.muted, fontSize = 11.sp)
                        }
                    }
                }
            }

            Card(Modifier.fillMaxWidth(), padding = 0.dp) {
                Column(Modifier.padding(horizontal = Space.lg, vertical = Space.sm)) {
                    LinkRow("stats-chart-outline", "Weekly review", "This week vs last") { navigator.go(Routes.WEEKLY_REVIEW) }
                    LinkRow("settings-outline", "Settings", "Theme, reading font") { navigator.go(Routes.SETTINGS) }
                    LinkRow(
                        if (syncError != null) "alert-circle-outline" else "sync",
                        "Sync with computer",
                        if (paired) (if (syncError != null) "Last sync failed" else "Paired") else "Not paired"
                    ) { navigator.go(Routes.SYNC) }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                Text("Badges", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                BadgeShelf(s.badges)
            }

            Text(
                "XP: 20 per topic you complete, 15 per note, 10 per review passed, 5 per flashcard level gained, 5 per note read to the end.",
                Modifier.fillMaxWidth(),
                color = c.muted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
        StatusBarShade()
    }
}
