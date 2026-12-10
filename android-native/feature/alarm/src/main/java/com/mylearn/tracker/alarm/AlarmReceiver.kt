package com.mylearn.tracker.alarm

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

/** Runs when an alarm slot fires: starts a morning (MAIN), rings again (RERING) or runs a test. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val p = AlarmStore.prefs(context)
        when (intent.action) {
            AlarmScheduler.ACTION_MAIN -> {
                // always book tomorrow's ring first, whatever happens to this one
                val skipped = p.getString(AlarmStore.SKIP_DATE, null) == AlarmStore.day(System.currentTimeMillis())
                if (skipped) p.edit().remove(AlarmStore.SKIP_DATE).apply()
                AlarmScheduler.scheduleMain(context)
                if (!p.getBoolean(AlarmStore.ENABLED, false) || skipped) return
                // an unfinished earlier morning is closed as given up
                if (p.getBoolean(AlarmStore.SESSION_ACTIVE, false)) AlarmStore.endSession(context, "gave-up")
                AlarmScheduler.cancelRering(context)
                AlarmStore.startSession(context, test = false)
                ring(context)
            }

            AlarmScheduler.ACTION_TEST -> {
                AlarmStore.startSession(context, test = true)
                p.edit().putLong(AlarmStore.RERING_AT, 0).apply()
                ring(context)
            }

            AlarmScheduler.ACTION_RERING -> {
                p.edit().putLong(AlarmStore.RERING_AT, 0).apply()
                if (!p.getBoolean(AlarmStore.SESSION_ACTIVE, false)) return
                ring(context)
            }
        }
    }

    companion object {
        private const val GAVE_UP_ID = 5102

        /** Rings once more, or gives up (with a quiet notification) after the configured number of rings. */
        fun ring(context: Context) {
            val p = AlarmStore.prefs(context)
            val count = p.getInt(AlarmStore.RING_COUNT, 0)
            if (count >= p.getInt(AlarmStore.MAX_RINGS, 6)) {
                AlarmStore.endSession(context, "gave-up")
                AlarmRingService.ensureChannels(context)
                val n = NotificationCompat.Builder(context, AlarmRingService.QUIET_CHANNEL)
                    .setSmallIcon(context.applicationInfo.icon)
                    .setContentTitle("Wake-up alarm stopped")
                    .setContentText("It rang $count times without a finished reading, so it has stopped for today.")
                    .setContentIntent(AlarmScheduler.openAppPending(context))
                    .setAutoCancel(true)
                    .build()
                (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(GAVE_UP_ID, n)
                WakeAlarmNative.notifyChanged()
                return
            }
            p.edit().putInt(
                AlarmStore.RING_COUNT,
                count + 1
            ).putBoolean(AlarmStore.RINGING, true).putBoolean(AlarmStore.READING, false).apply()
            AlarmRingService.start(context)
            WakeAlarmNative.notifyChanged()
        }
    }
}
