package com.mylearn.tracker.alarm

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Everything the alarm needs while the JavaScript side is not running: the schedule (written by
 * Settings through configure()) and the current morning's session. Kept in SharedPreferences so the
 * receivers, the ringing service and the boot receiver all see the same state.
 *
 * The next-ring rule here is mirrored by nextWakeAlarm() in src/domain/wakeAlarm.ts (which is tested).
 */
object AlarmStore {
    private const val FILE = "tomo_wake_alarm"

    // the schedule
    const val ENABLED = "enabled"
    const val HOUR = "hour"
    const val MINUTE = "minute"

    /** bit d set = rings on that weekday (0 = Sunday … 6 = Saturday, as JavaScript's getDay()) */
    const val DAYS = "days"

    /** yyyy-MM-dd of one morning to skip, or absent */
    const val SKIP_DATE = "skipDate"
    const val RECHECK_MS = "recheckMs"
    const val MAX_RINGS = "maxRings"
    const val RING_MS = "ringMs"
    const val RAMP_MS = "rampMs"
    const val VIBRATE = "vibrate"

    // the current session
    const val SESSION_ACTIVE = "sessionActive"
    const val SESSION_DAY = "sessionDay"
    const val SESSION_TEST = "sessionTest"
    const val RING_COUNT = "ringCount"
    const val RINGING = "ringing"

    /** "Start reading" was tapped since the last ring (a ring that times out untouched leaves it false) */
    const val READING = "reading"
    const val ACTIVE_MS = "activeMs"
    const val ITEM_ID = "itemId"
    const val RERING_AT = "reringAt"
    const val NEXT_AT = "nextAt"

    /** finished mornings the app has not recorded yet: "yyyy-MM-dd=outcome;…" */
    const val OUTCOMES = "outcomes"

    /** the alarm-stream volume before a ring raised it from zero, or -1 */
    const val SAVED_VOLUME = "savedVolume"

    fun prefs(context: Context): SharedPreferences = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun day(millis: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(millis)

    /** The next ring after `now` under the saved schedule, or null when off / no weekday is chosen. */
    fun nextAlarm(context: Context, now: Long = System.currentTimeMillis()): Long? {
        val p = prefs(context)
        if (!p.getBoolean(ENABLED, false)) return null
        val days = p.getInt(DAYS, 0x7f)
        if (days and 0x7f == 0) return null
        val skip = p.getString(SKIP_DATE, null)
        val cal = Calendar.getInstance()
        cal.timeInMillis = now
        cal.set(Calendar.HOUR_OF_DAY, p.getInt(HOUR, 5))
        cal.set(Calendar.MINUTE, p.getInt(MINUTE, 0))
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        // 8 days: today (if still ahead) through the same weekday next week, plus one more if that is skipped
        for (i in 0..8) {
            val at = cal.timeInMillis
            val weekday = cal.get(Calendar.DAY_OF_WEEK) - 1
            if (at > now && (days shr weekday) and 1 == 1 && day(at) != skip) return at
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return null
    }

    fun addOutcome(context: Context, day: String, outcome: String) {
        val p = prefs(context)
        val list = p.getString(OUTCOMES, "")!!.split(';').filter { it.isNotBlank() && !it.startsWith("$day=") }
        p.edit().putString(OUTCOMES, (list + "$day=$outcome").takeLast(30).joinToString(";")).apply()
    }

    fun endSession(context: Context, outcome: String?) {
        val p = prefs(context)
        val day = p.getString(SESSION_DAY, null)
        val test = p.getBoolean(SESSION_TEST, false)
        if (outcome != null && day != null && !test && p.getBoolean(SESSION_ACTIVE, false)) addOutcome(context, day, outcome)
        p.edit()
            .putBoolean(SESSION_ACTIVE, false)
            .putBoolean(SESSION_TEST, false)
            .putBoolean(RINGING, false)
            .putBoolean(READING, false)
            .putInt(RING_COUNT, 0)
            .putLong(ACTIVE_MS, 0)
            .putLong(ITEM_ID, -1)
            .putLong(RERING_AT, 0)
            .apply()
    }

    fun startSession(context: Context, test: Boolean, now: Long = System.currentTimeMillis()) {
        prefs(context).edit()
            .putBoolean(SESSION_ACTIVE, true)
            .putBoolean(SESSION_TEST, test)
            .putString(SESSION_DAY, day(now))
            .putInt(RING_COUNT, 0)
            .putBoolean(RINGING, false)
            .putBoolean(READING, false)
            .putLong(ACTIVE_MS, 0)
            .putLong(ITEM_ID, -1)
            .putLong(RERING_AT, 0)
            .apply()
    }
}
