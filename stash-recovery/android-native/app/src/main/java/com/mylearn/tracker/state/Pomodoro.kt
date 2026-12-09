package com.mylearn.tracker.state

import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.repo.Extras
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * One app-wide Pomodoro timer (mobile/src/state/pomodoro.ts). Only the end time is stored (app_meta 'pomodoro', the
 * same JSON as the React Native app), so a running timer survives the app being closed; when it is over, its minutes
 * are logged on the item it was started for.
 */
object Pomodoro {
    data class Running(val itemId: Long, val itemName: String, val minutes: Int, val endsAt: Long)

    private const val KEY = "pomodoro"
    private val state = MutableStateFlow<Running?>(null)
    val running: StateFlow<Running?> = state.asStateFlow()

    private fun persist(db: Db, r: Running?) {
        if (r == null) {
            db.run("DELETE FROM app_meta WHERE key = ?", listOf(KEY))
        } else {
            val json = JSONObject().put("itemId", r.itemId).put("itemName", r.itemName).put("minutes", r.minutes).put("endsAt", r.endsAt)
            db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf(KEY, json.toString()))
        }
    }

    /** Reads a timer left running; called on the database thread at start-up. */
    fun load(db: Db) {
        val raw = db.first("SELECT value FROM app_meta WHERE key = ?", listOf(KEY))?.string("value")
        state.value = raw?.let {
            runCatching {
                val o = JSONObject(it)
                Running(o.getLong("itemId"), o.getString("itemName"), o.getInt("minutes"), o.getLong("endsAt"))
            }.getOrNull()
        }
    }

    suspend fun start(itemId: Long, itemName: String, minutes: Int = 25) {
        val r = Running(itemId, itemName, minutes, System.currentTimeMillis() + minutes * 60_000L)
        AppGraph.read { persist(it, r) }
        state.value = r
    }

    suspend fun cancel() {
        AppGraph.read { persist(it, null) }
        state.value = null
    }

    /** Logs and clears a timer that is over; returns it, or null. */
    suspend fun finishIfDue(now: Long = System.currentTimeMillis()): Running? {
        val r = state.value ?: return null
        if (now < r.endsAt) return null
        state.value = null
        AppGraph.write { db ->
            persist(db, null)
            // the item was deleted meanwhile: nothing to log
            runCatching { Extras.logTime(db, r.itemId, r.minutes) }
        }
        return r
    }
}
