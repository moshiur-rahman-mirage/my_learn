package com.mylearn.tracker.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Two alarm slots: the daily ring (MAIN) and the "you fell asleep, ring again" ring (RERING, also used
 * by the test button). Both go through setAlarmClock(): exact even in Doze, shown as the next alarm in
 * the status bar, and allowed to start the ringing service from the background.
 */
object AlarmScheduler {
    const val ACTION_MAIN = "com.mylearn.tracker.alarm.MAIN"
    const val ACTION_RERING = "com.mylearn.tracker.alarm.RERING"
    const val ACTION_TEST = "com.mylearn.tracker.alarm.TEST"
    const val EXTRA_FROM_ALARM = "tomo_wake_alarm"

    /** the same extra the reminder notifications use to ask the shell for a route */
    const val EXTRA_ROUTE = "open_route"
    const val WAKE_ROUTE = "wake-alarm"
    private const val CODE_MAIN = 5001
    private const val CODE_RERING = 5002
    private const val CODE_SHOW = 5003

    /** Opens the app on its wake-up screen: the launcher intent plus the route the shell opens (MainActivity.routeFrom). */
    fun openAppIntent(context: Context): Intent = (context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent())
        .putExtra(EXTRA_ROUTE, WAKE_ROUTE)
        .putExtra(EXTRA_FROM_ALARM, true)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    fun openAppPending(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        CODE_SHOW,
        openAppIntent(context),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun firePending(context: Context, action: String, code: Int, create: Boolean): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java).setAction(action)
        val flags = PendingIntent.FLAG_IMMUTABLE or (if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE)
        return PendingIntent.getBroadcast(context, code, intent, flags)
    }

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
    }

    private fun set(context: Context, at: Long, action: String, code: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val fire = firePending(context, action, code, true)!!
        if (canScheduleExact(context)) {
            am.setAlarmClock(AlarmManager.AlarmClockInfo(at, openAppPending(context)), fire)
        } else {
            // permission revoked (Android 12 only): still ring, a little late perhaps
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire)
        }
    }

    private fun cancel(context: Context, action: String, code: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        firePending(context, action, code, false)?.let {
            am.cancel(it)
            it.cancel()
        }
    }

    /** (Re)schedules the daily ring from the saved schedule; returns when it will ring, or null. */
    fun scheduleMain(context: Context): Long? {
        val at = AlarmStore.nextAlarm(context)
        if (at == null) cancel(context, ACTION_MAIN, CODE_MAIN) else set(context, at, ACTION_MAIN, CODE_MAIN)
        AlarmStore.prefs(context).edit().putLong(AlarmStore.NEXT_AT, at ?: 0).apply()
        return at
    }

    /** `test` starts a fresh test session when it fires; every other re-ring continues the current one. */
    fun scheduleRering(context: Context, at: Long, test: Boolean = false) {
        // one pending ring at a time: a re-ring replaces a not-yet-fired test and the other way round
        cancel(context, if (test) ACTION_RERING else ACTION_TEST, CODE_RERING)
        set(context, at, if (test) ACTION_TEST else ACTION_RERING, CODE_RERING)
        AlarmStore.prefs(context).edit().putLong(AlarmStore.RERING_AT, at).apply()
    }

    fun cancelRering(context: Context) {
        cancel(context, ACTION_RERING, CODE_RERING)
        cancel(context, ACTION_TEST, CODE_RERING)
        AlarmStore.prefs(context).edit().putLong(AlarmStore.RERING_AT, 0).apply()
    }
}
