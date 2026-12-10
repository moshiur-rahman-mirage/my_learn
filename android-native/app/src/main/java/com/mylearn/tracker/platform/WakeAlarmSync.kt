package com.mylearn.tracker.platform

import android.content.Context
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.alarm.WakeAlarmNative
import com.mylearn.tracker.data.repo.WakeAlarms
import com.mylearn.tracker.domain.WakeAlarm
import com.mylearn.tracker.domain.WakeAlarmSettings
import com.mylearn.tracker.domain.WakeOutcome
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** The app's half of the wake-up alarm (mobile/src/platform/wakeAlarm.ts): settings to the phone's alarm, and back. */
object WakeAlarmSync {
    /** Hands the saved schedule to the phone's alarm; returns the next ring, or null. */
    suspend fun apply(context: Context, settings: WakeAlarmSettings? = null): LocalDateTime? {
        val loaded = settings ?: AppGraph.read { WakeAlarms.read(it) }
        val current = WakeAlarm.withoutStaleSkip(loaded, LocalDateTime.now())
        if (current != loaded) AppGraph.write { WakeAlarms.save(it, current) }
        val at = WakeAlarmNative.configure(context, WakeAlarm.toNativeConfig(current)) ?: return null
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(at), ZoneId.systemDefault())
    }

    /** Moves mornings that ended while the app was closed (the alarm gave up) into the history. */
    /** Returns true when at least one outcome was recorded, so callers know to re-read. */
    suspend fun syncOutcomes(context: Context): Boolean {
        var any = false
        for (o in WakeAlarmNative.drainOutcomes(context)) {
            val outcome = WakeOutcome.parse(o.outcome) ?: continue
            AppGraph.write { WakeAlarms.recordOutcome(it, o.day, outcome) }
            any = true
        }
        return any
    }
}
