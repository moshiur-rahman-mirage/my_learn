package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.platform.SyncSecrets
import com.mylearn.tracker.state.SyncController
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.sync.SyncClient
import com.mylearn.tracker.ui.components.ButtonKind
import com.mylearn.tracker.ui.components.Card
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.components.SyncBanner
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.launch

private data class SyncInfo(val paired: Boolean, val address: String?, val pending: Int, val lastSync: String?, val rebuild: Boolean)

@Composable
fun SyncScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val sync by SyncController.sync.collectAsStateWithLifecycle()
    val info = rememberQuery(Unit) { db ->
        val cfg = SyncClient.readConfig(db)
        SyncInfo(
            paired = !cfg.url.isNullOrEmpty() && !cfg.token.isNullOrEmpty(),
            address = cfg.url,
            pending = SyncClient.pendingCount(db),
            lastSync = cfg.lastSyncAt,
            rebuild = cfg.rebuild
        )
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.lg)
    ) {
        Text("Sync", style = Tomo.type.title, color = Tomo.colors.text)
        SyncBanner()
        val data = info.data
        Card {
            Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                if (data?.paired == true) {
                    Text("Paired computer", style = Tomo.type.title, color = Tomo.colors.text)
                    Text(data.address ?: "", color = Tomo.colors.muted)
                    Text("${data.pending} change(s) waiting", color = Tomo.colors.muted)
                    Text(data.lastSync?.let { "Last sync: $it" } ?: "No successful sync yet", color = Tomo.colors.muted)
                    TomoButton("Sync now", {
                        SyncController.run()
                        info.reload()
                    }, enabled = !sync.running, busy = sync.running)
                    TomoButton(
                        "Download everything again",
                        {
                            try {
                                AppGraph.write { db -> SyncClient.requestRebuild(db) }
                                val report = SyncController.run()
                                if (report != null) alerts.show("Download complete", "The phone copy was rebuilt.")
                                info.reload()
                            } catch (e: Exception) {
                                alerts.show("Cannot rebuild", e.message ?: "Sync it first.")
                            }
                        },
                        kind = ButtonKind.SECONDARY,
                        enabled = !sync.running
                    )
                    TomoButton(
                        "Pair with a different computer",
                        { navigator.go(Routes.PAIR) },
                        kind = ButtonKind.SECONDARY
                    )
                    TomoButton(
                        "Unpair",
                        {
                            alerts.confirm(
                                title = "Unpair this computer?",
                                message = "The local data stays on this phone.",
                                action = "Unpair",
                                destructive = true,
                                onConfirm = {
                                    scope.launch {
                                        AppGraph.write { db -> SyncClient.unpair(db) }
                                        SyncSecrets.clear(context)
                                        info.reload()
                                    }
                                }
                            )
                        },
                        kind = ButtonKind.DANGER
                    )
                } else {
                    Text("This phone is not paired", style = Tomo.type.title, color = Tomo.colors.text)
                    Text("Pair with the Learning Tracker on your computer to sync plans and notes.", color = Tomo.colors.muted)
                    TomoButton("Pair with computer", { navigator.go(Routes.PAIR) })
                }
            }
        }
        val report = sync.lastReport
        if (report != null) {
            Card {
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Text("Last sync", style = Tomo.type.title, color = Tomo.colors.text)
                    Text("${report.pushed} sent · ${report.pulled} received", color = Tomo.colors.muted)
                    if (report.conflicts.isNotEmpty()) Text("${report.conflicts.size} conflict(s) merged", color = Tomo.colors.muted)
                    if (report.skipped.isNotEmpty()) Text("${report.skipped.size} change(s) skipped", color = Tomo.colors.muted)
                    if (report.rebuilt) Text("Phone copy rebuilt", color = Tomo.colors.primary)
                }
            }
        }
        if (sync.lastError != null) {
            Card {
                Text(sync.lastError ?: "Sync failed", color = Tomo.colors.danger)
            }
        }
    }
}
