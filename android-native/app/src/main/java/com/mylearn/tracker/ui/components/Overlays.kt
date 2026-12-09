package com.mylearn.tracker.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.Milestones
import com.mylearn.tracker.domain.BadgeTier
import com.mylearn.tracker.domain.Celebration
import com.mylearn.tracker.state.Pomodoro
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The running focus timer, floating above every screen; logs the time when it ends (PomodoroBar.tsx). */
@Composable
fun BoxScope.PomodoroBar(hidden: Boolean) {
    val running by Pomodoro.running.collectAsStateWithLifecycle()
    val alerts = LocalAlerts.current
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val r = running

    suspend fun check() {
        val done = Pomodoro.finishIfDue() ?: return
        alerts.show("Focus session done", "${done.minutes} minutes logged on “${done.itemName}”. Take a short break.")
    }
    LaunchedEffect(r) {
        if (r == null) return@LaunchedEffect
        while (true) {
            now = System.currentTimeMillis()
            check()
            delay(1000)
        }
    }
    // back from the background: the timer may have ended meanwhile
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { scope.launch { check() } }

    if (r == null || hidden) return
    val c = Tomo.colors
    val left = maxOf(0L, r.endsAt - now)
    val mm = (left / 60_000).toString().padStart(2, '0')
    val ss = ((left % 60_000) / 1000).toString().padStart(2, '0')
    Row(
        Modifier
            .align(Alignment.BottomCenter)
            .padding(start = Space.lg, end = Space.lg, bottom = Space.md)
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(c.hero)
            .clickable { navigator.go(Routes.item(r.itemId)) }
            .semantics {
                role = Role.Button
                contentDescription = "Focus timer: $mm minutes $ss seconds left on ${r.itemName}"
            }
            .padding(vertical = 10.dp, horizontal = Space.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        Icon("timer-outline", 20.dp, c.heroAccent)
        Text(
            "$mm:$ss",
            color = c.heroText,
            fontWeight = FontWeight.Black,
            fontSize = 16.sp,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        Text(r.itemName, Modifier.weight(1f), color = c.heroMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(
            Modifier
                .clip(CircleShape)
                .clickable { scope.launch { Pomodoro.cancel() } }
                .semantics {
                    role = Role.Button
                    contentDescription = "Stop the focus timer"
                }
                .padding(4.dp)
        ) {
            Icon("close-circle", 22.dp, c.heroMuted)
        }
    }
}

/** Wait for a burst of writes (answering cards quickly, a sync) to settle before checking. */
private const val SETTLE_MS = 700L
private const val SHOW_MS = 3200L

/** The harder the badge, the longer it stays up. */
private fun showMs(tier: BadgeTier?): Long = when (tier) {
    BadgeTier.BRONZE -> 3600
    BadgeTier.SILVER -> 4600
    BadgeTier.GOLD -> 6000
    BadgeTier.PLATINUM -> 8000
    null -> SHOW_MS
}

/**
 * Announces level-ups, new badges and the daily goal as a short toast at the top of the screen, a moment after the
 * write that earned them (Celebrations.tsx). Mounted once, in the shell.
 */
@Composable
fun BoxScope.CelebrationToasts() {
    val version by AppGraph.changed.collectAsStateWithLifecycle()
    val prefs by AppGraph.prefs.prefs.collectAsStateWithLifecycle()
    val goal = prefs.dailyGoal.toInt()
    val queue = remember { mutableStateListOf<Celebration>() }
    val haptics = LocalHapticFeedback.current
    val reduce = reduceMotion()
    val shift = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // check a moment after writes settle (also once at start, which records the first snapshot quietly); a new
    // write restarts the wait, and checks run one at a time on the database thread
    LaunchedEffect(version, goal) {
        delay(SETTLE_MS)
        val found = try {
            AppGraph.read { Milestones.check(it, goal) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList() // a celebration is never worth an error dialog
        }
        queue.addAll(found)
    }

    val current = queue.firstOrNull()
    LaunchedEffect(current) {
        if (current == null) return@LaunchedEffect
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        shift.snapTo(0f)
        if (reduce) shift.snapTo(1f) else shift.animateTo(1f, spring(dampingRatio = Spring.DampingRatioLowBouncy))
        delay(showMs(current.tier))
        shift.animateTo(0f, tween(if (reduce) 0 else 220))
        queue.remove(current)
    }
    if (current == null) return

    val c = Tomo.colors
    val lift = with(LocalDensity.current) { 140.dp.toPx() }
    Box(
        Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(top = Space.sm, start = Space.lg, end = Space.lg)
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .graphicsLayer {
                alpha = shift.value
                translationY = (shift.value - 1f) * lift
            }
    ) {
        val shape = RoundedCornerShape(Tomo.design.radius.card.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .shadow(8.dp, shape)
                .clip(shape)
                .background(c.hero)
                .clickable {
                    scope.launch {
                        shift.snapTo(0f)
                        queue.remove(current)
                    }
                }
                .semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Assertive
                    contentDescription = "${current.title}. ${current.message}"
                }
                .padding(Space.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(current.tier?.let { Color(android.graphics.Color.parseColor(it.color)) } ?: c.heroAccent),
                contentAlignment = Alignment.Center
            ) {
                Icon(current.icon, 24.dp, c.hero)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    current.title,
                    style = Tomo.type.heading,
                    fontWeight = FontWeight.ExtraBold,
                    color = c.heroText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    current.message,
                    style = Tomo.type.caption,
                    color = c.heroMuted,
                    maxLines = if (current.tier != null) 3 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
