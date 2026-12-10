package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.state.SyncController
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.sync.OkHttpTransport
import com.mylearn.tracker.sync.SavedConnection
import com.mylearn.tracker.sync.SyncClient
import com.mylearn.tracker.sync.SyncConfig
import com.mylearn.tracker.sync.SyncError
import com.mylearn.tracker.sync.SyncErrorKind
import com.mylearn.tracker.ui.components.AlertButton
import com.mylearn.tracker.ui.components.ButtonKind
import com.mylearn.tracker.ui.components.Card
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.components.SyncBanner
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import java.text.DateFormat
import java.time.Instant
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private data class SyncInfo(val cfg: SyncConfig, val pending: Int, val connections: List<SavedConnection>)

/** "just now", "5 min ago", "3 h ago", else the date (sync.tsx `ago`). */
internal fun ago(iso: String?, now: Long = System.currentTimeMillis()): String {
    if (iso == null) return "never"
    val at = try {
        Instant.parse(iso).toEpochMilli()
    } catch (_: Exception) {
        return "never"
    }
    val s = Math.round((now - at) / 1000.0)
    return when {
        s < 60 -> "just now"
        s < 3600 -> "${Math.round(s / 60.0)} min ago"
        s < 86400 -> "${Math.round(s / 3600.0)} h ago"
        else -> DateFormat.getDateInstance(DateFormat.SHORT).format(Date(at))
    }
}

/** Pairing state, Sync now, saved networks and the last report (mobile/src/app/sync.tsx). */
@Composable
fun SyncScreen() {
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val c = Tomo.colors
    val sync by SyncController.sync.collectAsStateWithLifecycle()
    var switchingUrl by remember { mutableStateOf<String?>(null) }
    val query = rememberQuery(Unit) { db ->
        SyncInfo(SyncClient.readConfig(db), SyncClient.pendingCount(db), SyncClient.savedConnections(db))
    }
    val data = query.data
    if (data == null) {
        if (query.error != null) ErrorText(query.error, Modifier.padding(Space.lg)) else Loading()
        return
    }
    val paired = !data.cfg.token.isNullOrEmpty()
    fun runSync() {
        AppGraph.scope.launch { SyncController.run() }
    }

    fun activateConnection(connection: SavedConnection, discardUnsent: Boolean = false) {
        scope.launch {
            switchingUrl = connection.url
            try {
                AppGraph.write { db ->
                    SyncClient.pair(db, OkHttpTransport(15_000), connection.url, connection.token, discardUnsent, connection.label)
                }
                runSync()
            } catch (e: CancellationException) {
                throw e
            } catch (e: SyncError) {
                if (e.kind == SyncErrorKind.UNSENT_CHANGES) {
                    alerts.show(
                        "Changes not sent yet",
                        "${e.message}\n\nSync with the previous computer first, or continue and discard them.",
                        listOf(
                            AlertButton("Cancel", cancel = true),
                            AlertButton("Discard and switch", destructive = true) { activateConnection(connection, true) }
                        )
                    )
                } else {
                    alerts.show("Couldn’t connect", e.message ?: e.toString())
                }
            } catch (e: Exception) {
                alerts.show("Couldn’t connect", e.message ?: e.toString())
            } finally {
                switchingUrl = null
            }
        }
    }

    // Replaces this phone's plans with a fresh copy from the computer (fixes a phone that got out of step).
    fun confirmRebuild() {
        val pending = data.pending
        alerts.show(
            "Download everything again?",
            if (pending > 0) {
                "This phone's plans are replaced by your computer's. $pending change(s) on this phone haven't been sent yet " +
                    "and would be lost. Sync first to keep them."
            } else {
                "This phone’s plans, notes and progress are replaced by a fresh copy from your computer. Nothing on your computer changes."
            },
            listOf(
                AlertButton("Cancel", cancel = true),
                AlertButton(if (pending > 0) "Discard and download" else "Download", destructive = pending > 0) {
                    scope.launch {
                        AppGraph.write { db -> SyncClient.requestRebuild(db, pending > 0) }
                        runSync()
                    }
                }
            )
        )
    }

    fun confirmUnpair() = alerts.confirm(
        "Unpair this phone?",
        "Your plans stay on this phone. Changes you make won’t reach the computer until you pair again.",
        "Unpair",
        destructive = true
    ) {
        scope.launch { AppGraph.write { db -> SyncClient.unpair(db) } }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.lg)
    ) {
        Card {
            Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .background(c.chipOn, RoundedCornerShape(Tomo.design.radius.md.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(if (paired) "desktop-outline" else "link-outline", 23.dp, c.primary)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            if (paired) "Paired with your computer" else "Not paired yet",
                            color = c.text,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (paired) "Your learning stays up to date." else "Connect your phone to your computer.",
                            color = c.muted,
                            fontSize = 13.sp
                        )
                    }
                }
                if (paired) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(c.chipOn, RoundedCornerShape(Tomo.design.radius.md.dp))
                            .padding(Space.md),
                        verticalArrangement = Arrangement.spacedBy(Space.xs)
                    ) {
                        SelectionContainer { Text(data.cfg.url ?: "", color = c.muted, fontSize = 12.sp) }
                        Text("Last sync: ${ago(data.cfg.lastSyncAt)}", color = c.text, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (data.pending ==
                                0
                            ) {
                                "Everything on this phone has been sent."
                            } else {
                                "${data.pending} change(s) waiting to be sent."
                            },
                            color = c.muted,
                            fontSize = 13.sp
                        )
                    }
                    TomoButton(if (sync.running) "Syncing…" else "Sync now", { runSync() }, busy = sync.running, icon = "sync")
                } else {
                    Text(
                        "Your plans, notes and flashcards live on this phone and work offline. Pair once with the Learning Tracker " +
                            "on your computer; after that, tap Sync whenever both are on the same Wi-Fi. Changes go both ways.",
                        color = c.muted
                    )
                    TomoButton("Pair with computer", { navigator.go(Routes.PAIR) }, icon = "qr-code-outline")
                }
            }
        }

        SyncBanner()

        if (data.connections.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                Text("Saved networks", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Save an address for each Wi-Fi network so you can reconnect to the same computer without pairing again.",
                    color = c.muted,
                    fontSize = 13.sp
                )
                for (connection in data.connections) {
                    val active = data.cfg.url == connection.url
                    Card(
                        Modifier.fillMaxWidth().then(
                            if (active) Modifier.border(1.5.dp, c.primary, RoundedCornerShape(Tomo.design.radius.card.dp)) else Modifier
                        )
                    ) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                                Icon(if (active) "checkmark-circle" else "radio-button-off", 22.dp, if (active) c.primary else c.muted)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    // the name when there is one, with the address under it; never the address twice
                                    Text(connection.label ?: "Computer", color = c.text, fontWeight = FontWeight.Bold)
                                    SelectionContainer { Text(connection.url, color = c.muted, fontSize = 13.sp) }
                                }
                            }
                            TomoButton(
                                if (active) "Current network" else "Use this network",
                                { activateConnection(connection) },
                                Modifier.fillMaxWidth(),
                                kind = if (active) ButtonKind.SECONDARY else ButtonKind.PRIMARY,
                                enabled = !active,
                                busy = switchingUrl == connection.url
                            )
                        }
                    }
                }
            }
        }

        val lastError = sync.lastError
        if (lastError != null) {
            Card(Modifier.border(1.dp, c.danger, RoundedCornerShape(Tomo.design.radius.card.dp))) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Text("Sync didn’t finish", color = c.danger, fontWeight = FontWeight.SemiBold)
                    ErrorText(lastError)
                    if (sync.errorKind == SyncErrorKind.NOT_PAIRED) {
                        TomoButton("Pair again", { navigator.go(Routes.PAIR) }, kind = ButtonKind.SECONDARY)
                    }
                    Text("Nothing was lost: the next sync picks up where this one stopped.", color = c.muted, fontSize = 12.sp)
                }
            }
        }

        val report = sync.lastReport
        if (report != null && lastError == null) {
            Card {
                Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Text("Last sync", color = c.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    if (report.reset) {
                        Text("Your computer’s data was restored from a backup, so this phone was rebuilt from it.", color = c.warn)
                    } else if (report.rebuilt) {
                        Text("This phone now holds a fresh copy of your computer’s plans.", color = c.text)
                    }
                    Text(
                        if (report.pushed == 0 && report.pulled == 0) {
                            "Nothing new: this phone and your computer already match."
                        } else {
                            "Sent ${report.pushed} · received ${report.pulled}"
                        },
                        color = c.text
                    )
                    if (report.sentPlans.isNotEmpty()) {
                        Text("Replaced on your computer: ${report.sentPlans.joinToString(", ") { "“$it”" }}", color = c.text)
                    }
                    if (report.receivedPlans.isNotEmpty()) {
                        Text("Replaced from your computer: ${report.receivedPlans.joinToString(", ") { "“$it”" }}", color = c.text)
                    }
                    if (report.conflicts.isNotEmpty()) {
                        Text(
                            "${report.conflicts.size} note(s) were edited on both devices. Both versions were kept in the note, marked " +
                                "“Conflicting copy”.",
                            color = c.text
                        )
                    }
                    if (report.skipped.isNotEmpty()) {
                        Text(
                            "${report.skipped.size} change(s) couldn’t be applied (for example, a topic whose parent was deleted on the " +
                                "other device).",
                            color = c.muted
                        )
                    }
                }
            }
        }

        ErrorText(query.error)

        if (paired) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                TomoButton("Download everything again", { confirmRebuild() }, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
                TomoButton("Pair with a different computer", {
                    navigator.go(Routes.PAIR)
                }, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
                TomoButton("Unpair", { confirmUnpair() }, Modifier.fillMaxWidth(), kind = ButtonKind.DANGER)
            }
        }
    }
}
