package com.mylearn.tracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.domain.ReadQueue
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo

/** Slim bar for the read-aloud queue ("Play all" in Saved): which article is speaking, previous / next / stop (ReadQueueBar.tsx). */
@Composable
fun BoxScope.ReadQueueBar(hidden: Boolean) {
    val queue = AppGraph.readQueue
    val q by queue.state.collectAsStateWithLifecycle()
    val listen by AppGraph.readAloud.state.collectAsStateWithLifecycle()
    val item = ReadQueue.current(q)
    if (item == null || hidden) return
    val c = Tomo.colors

    @Composable
    fun Btn(icon: String, label: String, enabled: Boolean = true, onClick: () -> Unit) {
        Box(
            Modifier
                .size(44.dp)
                .alpha(if (enabled) 1f else 0.3f)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center
        ) { Icon(icon, 26.dp, if (label == "Stop reading aloud") c.faint else c.primary) }
    }
    Row(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .background(c.card)
            .border(1.dp, c.border)
            .padding(horizontal = Space.lg, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(6.dp)).background(c.primary), contentAlignment = Alignment.Center) {
            Icon("volume-high", 20.dp, c.primaryText)
        }
        Column(Modifier.weight(1f)) {
            Text(item.title, color = c.text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                (if (listen.starting) "Preparing voice…" else "Reading aloud") + " · ${q.index + 1} of ${q.items.size}",
                color = c.muted,
                maxLines = 1
            )
        }
        Btn("play-skip-back", "Previous article", q.index > 0) { queue.previous() }
        Btn("play-skip-forward", "Next article") { queue.next() }
        Btn("close", "Stop reading aloud") { queue.stop() }
    }
}

/** The loaded audiobook as a slim bar above the tab bar: open the player, play / pause, close (MiniPlayer.tsx). */
@Composable
fun BoxScope.MiniPlayer(hidden: Boolean) {
    val s by com.mylearn.tracker.platform.AudioPlayback.state.collectAsStateWithLifecycle()
    if (s.bookId == null || hidden) return
    val c = Tomo.colors
    val navigator = com.mylearn.tracker.ui.nav.LocalNavigator.current
    val pct = if (s.durationMs > 0) (s.positionMs.toFloat() / s.durationMs).coerceIn(0f, 1f) else 0f
    val left = Math.round((s.durationMs - s.positionMs) / 60_000.0) * 60_000
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(c.card).border(1.dp, c.border)) {
        Box(Modifier.fillMaxWidth().size(width = 1.dp, height = 2.dp).background(c.track)) {
            Box(Modifier.fillMaxWidth(pct).size(width = 1.dp, height = 2.dp).background(c.primary))
        }
        Row(
            Modifier.padding(horizontal = Space.lg, vertical = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .clickable(role = Role.Button) { s.bookId?.let { navigator.go(com.mylearn.tracker.ui.nav.Routes.audio(it)) } }
                    .semantics { contentDescription = "Now playing ${s.title}. Open the player" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.md)
            ) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(6.dp)).background(c.primary), contentAlignment = Alignment.Center) {
                    Icon("headset", 20.dp, c.primaryText)
                }
                Column(Modifier.weight(1f)) {
                    Text(s.title, color = c.text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(com.mylearn.tracker.domain.Audio.formatLeft(left), color = c.muted, maxLines = 1)
                }
            }
            Box(
                Modifier.size(44.dp).clickable(role = Role.Button) { com.mylearn.tracker.platform.AudioPlayback.togglePlay() }
                    .semantics { contentDescription = if (s.playing) "Pause" else "Play" },
                contentAlignment = Alignment.Center
            ) { Icon(if (s.playing) "pause-circle" else "play-circle", 38.dp, c.primary) }
            Box(
                Modifier.size(44.dp).clickable(role = Role.Button) { com.mylearn.tracker.platform.AudioPlayback.unload() }
                    .semantics { contentDescription = "Stop and close the player" },
                contentAlignment = Alignment.Center
            ) { Icon("close", 22.dp, c.faint) }
        }
    }
}
