package com.mylearn.tracker.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Alarms do not survive a reboot or an app update, and a clock or time-zone change moves "5:00".
 * Re-books the daily ring and any pending "ring again" from the saved state, without starting the app.
 */
class AlarmBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> {
                AlarmScheduler.scheduleMain(context)
                val p = AlarmStore.prefs(context)
                // a ring interrupted by the reboot (the service died with it)
                if (p.getBoolean(AlarmStore.RINGING, false)) p.edit().putBoolean(AlarmStore.RINGING, false).apply()
                if (p.getBoolean(AlarmStore.SESSION_ACTIVE, false)) {
                    val pending = p.getLong(AlarmStore.RERING_AT, 0)
                    val now = System.currentTimeMillis()
                    // an unfinished morning always gets another ring, at the latest one minute from now
                    AlarmScheduler.scheduleRering(context, if (pending > now) pending else now + 60_000)
                }
            }
        }
    }
}
