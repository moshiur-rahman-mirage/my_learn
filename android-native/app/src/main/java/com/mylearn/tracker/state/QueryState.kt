package com.mylearn.tracker.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.currentCompositeKeyHash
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

/** False for a tab kept alive behind another screen: it pauses its loading and back handling until shown again. */
val LocalScreenActive = androidx.compose.runtime.staticCompositionLocalOf { true }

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
    // a screen that was left (a tab) starts from its last data instead of "Loading", then refreshes behind it
    val site = currentCompositeKeyHash to key
    val state = remember {
        QueryState<T>().also { st ->
            @Suppress("UNCHECKED_CAST")
            (LastResults.map[site] as T?)?.let { st.data = it }
        }
    }
    val version by AppGraph.changed.collectAsStateWithLifecycle()
    val loader by rememberUpdatedState(load)
    val active = LocalScreenActive.current
    LaunchedEffect(key, version, state.nonce, active) {
        if (!active) return@LaunchedEffect
        try {
            val loaded = AppGraph.read { loader(it) }
            state.data = loaded
            state.error = null
            LastResults.put(site, loaded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            state.error = e.message ?: e.toString()
        }
    }
    return state
}

/** The last result of each query, so coming back to a screen shows it at once. Small: the oldest entries drop. */
private object LastResults {
    val map = object : LinkedHashMap<Any, Any?>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Any, Any?>?) = size > 40
    }

    fun put(site: Any, value: Any?) {
        map[site] = value
    }
}
