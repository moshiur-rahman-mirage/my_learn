package com.mylearn.tracker.alarm

import android.app.Activity
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.mylearn.tracker.domain.NativeAlarmConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What the app reads of the alarm: the morning's session (modules/tomo-alarm/index.ts NativeAlarmState). */
data class AlarmState(
    val sessionActive: Boolean,
    val test: Boolean,
    /** yyyy-MM-dd the session started */
    val day: String?,
    val ringing: Boolean,
    /** "Start reading" was tapped since the last ring; false after a ring timed out untouched */
    val reading: Boolean,
    val ringCount: Int,
    val maxRings: Int,
    val activeMs: Long,
    /** the note being read; -1 = none yet */
    val itemId: Long,
    /** epoch ms of the next "ring again", 0 = none */
    val reringAt: Long,
    /** epoch ms of the next daily ring, 0 = none */
    val nextAt: Long,
    val recheckMs: Long
)

data class AlarmOutcome(val day: String, val outcome: String)

/**
 * The wake-up study alarm's API for the app (it replaces the Expo `TomoAlarmModule`). The schedule and the morning's
 * session live in [AlarmStore], so the alarm rings, re-rings and survives reboots without the app running; the app
 * reads that state, quiets the ring when reading starts and keeps pushing the next "ring again" forward while the
 * reader is awake (a dead man's switch).
 */
object WakeAlarmNative {
    private val changed = MutableStateFlow(0L)

    /** Counts up when a ring began or ended or the admin was switched; screens reload the state. */
    val changes: StateFlow<Long> = changed

    fun notifyChanged() {
        changed.value++
    }

    /** Hands the schedule to the phone's alarm; returns the next ring (epoch ms), or null. */
    fun configure(context: Context, cfg: NativeAlarmConfig): Long? {
        AlarmStore.prefs(context).edit()
            .putBoolean(AlarmStore.ENABLED, cfg.enabled)
            .putInt(AlarmStore.HOUR, cfg.hour)
            .putInt(AlarmStore.MINUTE, cfg.minute)
            .putInt(AlarmStore.DAYS, cfg.daysMask)
            .putLong(AlarmStore.RECHECK_MS, cfg.recheckMs)
            .putInt(AlarmStore.MAX_RINGS, cfg.maxRings)
            .putLong(AlarmStore.RING_MS, cfg.ringMs)
            .putLong(AlarmStore.RAMP_MS, cfg.rampMs)
            .putBoolean(AlarmStore.VIBRATE, cfg.vibrate)
            .apply {
                if (cfg.skipDate.isNullOrBlank()) remove(AlarmStore.SKIP_DATE) else putString(AlarmStore.SKIP_DATE, cfg.skipDate)
            }
            .commit()
        AlarmRingService.ensureChannels(context)
        return AlarmScheduler.scheduleMain(context)
    }

    fun state(context: Context): AlarmState {
        val p = AlarmStore.prefs(context)
        return AlarmState(
            sessionActive = p.getBoolean(AlarmStore.SESSION_ACTIVE, false),
            test = p.getBoolean(AlarmStore.SESSION_TEST, false),
            day = p.getString(AlarmStore.SESSION_DAY, null),
            ringing = p.getBoolean(AlarmStore.RINGING, false),
            reading = p.getBoolean(AlarmStore.READING, false),
            ringCount = p.getInt(AlarmStore.RING_COUNT, 0),
            maxRings = p.getInt(AlarmStore.MAX_RINGS, 6),
            activeMs = p.getLong(AlarmStore.ACTIVE_MS, 0),
            itemId = p.getLong(AlarmStore.ITEM_ID, -1),
            reringAt = p.getLong(AlarmStore.RERING_AT, 0),
            nextAt = p.getLong(AlarmStore.NEXT_AT, 0),
            recheckMs = p.getLong(AlarmStore.RECHECK_MS, 5 * 60_000L)
        )
    }

    /** "Start reading": the sound stops, the session goes on; it rings again unless kept alive. */
    fun startReading(context: Context): Boolean {
        val p = AlarmStore.prefs(context)
        if (!p.getBoolean(AlarmStore.SESSION_ACTIVE, false)) return false
        p.edit().putBoolean(AlarmStore.READING, true).apply()
        // a plain re-ring (also during a test: the TEST action would start the test over)
        AlarmScheduler.scheduleRering(context, System.currentTimeMillis() + p.getLong(AlarmStore.RECHECK_MS, 5 * 60_000L))
        AlarmRingService.stop(context)
        return true
    }

    /** The reader is awake: move the next ring to [delayMs] from now. */
    fun keepAlive(context: Context, delayMs: Long): Boolean {
        if (!AlarmStore.prefs(context).getBoolean(AlarmStore.SESSION_ACTIVE, false)) return false
        AlarmScheduler.scheduleRering(context, System.currentTimeMillis() + delayMs)
        return true
    }

    fun saveProgress(context: Context, activeMs: Long, itemId: Long) {
        AlarmStore.prefs(context).edit().putLong(AlarmStore.ACTIVE_MS, activeMs).putLong(AlarmStore.ITEM_ID, itemId).apply()
    }

    /** Ends the morning: "done" (read long enough) or "skipped" (emergency exit). */
    fun finishSession(context: Context, outcome: String) {
        AlarmScheduler.cancelRering(context)
        AlarmRingService.stop(context)
        AlarmStore.endSession(context, outcome)
        // the lock-screen flag stays until the result screen is left (showOverLockScreen(false)): cleared here,
        // "You're up" would vanish behind the lock screen at once
        notifyChanged()
    }

    /** A test ring [delayMs] from now; refused while a real morning is in progress. */
    fun testAlarm(context: Context, delayMs: Long): Boolean {
        val p = AlarmStore.prefs(context)
        if (p.getBoolean(AlarmStore.SESSION_ACTIVE, false) && !p.getBoolean(AlarmStore.SESSION_TEST, false)) return false
        AlarmRingService.stop(context)
        AlarmStore.endSession(context, null)
        AlarmScheduler.scheduleRering(context, System.currentTimeMillis() + delayMs, test = true)
        return true
    }

    /** Mornings that ended while the app was closed (gave up), for the app's history. */
    fun drainOutcomes(context: Context): List<AlarmOutcome> {
        val p = AlarmStore.prefs(context)
        val list = p.getString(AlarmStore.OUTCOMES, "")!!.split(';').filter { it.contains('=') }.map {
            val (day, outcome) = it.split('=', limit = 2)
            AlarmOutcome(day, outcome)
        }
        p.edit().remove(AlarmStore.OUTCOMES).apply()
        return list
    }

    fun canScheduleExact(context: Context): Boolean = AlarmScheduler.canScheduleExact(context)

    fun openExactAlarmSettings(context: Context) {
        openSettings(context, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
    }

    /** True when the system may not put the app to sleep to save battery (so a morning ring is not delayed or dropped). */
    fun batteryUnrestricted(context: Context): Boolean =
        context.getSystemService(android.os.PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

    fun openBatterySettings(context: Context) {
        openSettings(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }

    fun canUseFullScreenIntent(context: Context): Boolean =
        context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    fun openFullScreenIntentSettings(context: Context) {
        openSettings(context, Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${context.packageName}")))
    }

    /** Shows the app over the lock screen and turns the screen on, for the morning's session. */
    fun showOverLockScreen(activity: Activity, on: Boolean) {
        activity.setShowWhenLocked(on)
        activity.setTurnScreenOn(on)
    }

    /** The morning's session opens the app over the lock screen and turns the screen on (called from the activity). */
    fun syncLockScreen(activity: Activity) {
        showOverLockScreen(activity, AlarmStore.prefs(activity).getBoolean(AlarmStore.SESSION_ACTIVE, false))
    }

    // --- uninstall protection (P8.3) --------------------------------------------------------------------------

    fun isUninstallProtected(context: Context): Boolean = TomoAdminReceiver.isActive(context)

    /** Opens Android's own "Activate device admin app" screen; the answer arrives as a [changes] tick. */
    fun requestUninstallProtection(context: Context) {
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, TomoAdminReceiver.component(context))
            .putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "While this is on, Tomo can't be uninstalled, so the morning study alarm can't be removed half asleep. " +
                    "To uninstall later, turn it off in Tomo (Morning alarm) or in Settings → Security → Device admin apps."
            )
        if (context is Activity) context.startActivity(intent) else context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun removeUninstallProtection(context: Context) {
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        if (TomoAdminReceiver.isActive(context)) dpm.removeActiveAdmin(TomoAdminReceiver.component(context))
    }

    private fun openSettings(context: Context, intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
