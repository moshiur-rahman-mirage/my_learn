package com.mylearn.tracker.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.db.Db
import kotlin.coroutines.cancellation.CancellationException

/** What [rememberQuery] gives a screen: the last data, the last error, and a way to load again. */
class QueryState<T> internal constructor() {
    var data: T? by mutableStateOf(null)
        internal set
    var error: String? by mutableStateOf(null)
        internal set
    internal var nonce by mutableIntStateOf(0)

    fun reload() {
        nonce++
    }
}

/**
 * Loads data from the local database (mobile/src/state/useQuery.ts). Offline first: the database is the only source a
 * screen reads. Loads again when [key] changes, when any write bumps [AppGraph.changed] (only while the screen is
 * shown: a screen under the stack catches up when it comes back), or on [QueryState.reload]. The old data stays shown
 * while new data loads.
 */
@Composable
fun <T> rememberQuery(key: Any?, load: (Db) -> T): QueryState<T> {
    val state = remember { QueryState<T>() }
    val version by AppGraph.changed.collectAsStateWithLifecycle()
    val loader by rememberUpdatedState(load)
    LaunchedEffect(key, version, state.nonce) {
        try {
            state.data = AppGraph.read { loader(it) }
            state.error = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            state.error = e.message ?: e.toString()
        }
    }
    return state
}
