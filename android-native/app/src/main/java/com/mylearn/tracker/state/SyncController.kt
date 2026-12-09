package com.mylearn.tracker.state

import android.os.Build
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.sync.OkHttpTransport
import com.mylearn.tracker.sync.SyncClient
import com.mylearn.tracker.sync.SyncError
import com.mylearn.tracker.sync.SyncErrorKind
import com.mylearn.tracker.sync.SyncProgress
import com.mylearn.tracker.sync.SyncReport
import com.mylearn.tracker.sync.phoneName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/** Sync status shared by the Sync screen and pull-to-refresh elsewhere (mobile/src/sync/useSync.ts). */
data class SyncState(
    val running: Boolean = false,
    /** while running: pages and changes received so far */
    val progress: SyncProgress? = null,
    val lastReport: SyncReport? = null,
    val lastError: String? = null,
    val errorKind: SyncErrorKind? = null
)

object SyncController {
    private val state = MutableStateFlow(SyncState())
    val sync: StateFlow<SyncState> = state.asStateFlow()

    private val transport by lazy { OkHttpTransport() }

    /** Called after a sync replaced every row (new item ids): e.g. the Short Read picks start over. */
    val onDataReplaced = mutableListOf<() -> Unit>()

    /** A readable name for this phone, shown on the desktop's list of synced devices. */
    fun deviceName(): String = phoneName(Build.BRAND, Build.MODEL).ifEmpty { "Android phone" }

    /** Runs one sync (all plans, or only [planKeys]); null when one is already running or it failed (see lastError). */
    suspend fun run(planKeys: List<String>? = null): SyncReport? {
        if (state.value.running) return null
        state.value = SyncState(running = true, lastReport = state.value.lastReport)
        try {
            // the sync runs on the database thread: the connection belongs to it
            val report = withContext(AppGraph.io) {
                SyncClient.syncNow(AppGraph.db, transport, deviceName(), { p ->
                    // the push counters only arrive while pushing; keep them for the pulling that follows
                    state.update { s ->
                        s.copy(progress = p.copy(sent = p.sent ?: s.progress?.sent, toSend = p.toSend ?: s.progress?.toSend))
                    }
                    AppGraph.touch() // show each page as it lands
                }, planKeys)
            }
            state.update { it.copy(lastReport = report) }
            if (report.reset || report.rebuilt) {
                ShortReadPicks.reset()
                withContext(Dispatchers.Main) { onDataReplaced.forEach { it() } }
            }
            return report
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            state.update { it.copy(lastError = e.message ?: e.toString(), errorKind = (e as? SyncError)?.kind ?: SyncErrorKind.SERVER) }
            return null
        } finally {
            state.update { it.copy(running = false, progress = null) }
            AppGraph.touch()
        }
    }
}
