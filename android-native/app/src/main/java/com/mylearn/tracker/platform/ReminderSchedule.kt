package com.mylearn.tracker.platform

import android.content.Context
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.BackupReminders
import com.mylearn.tracker.data.repo.DailyReminders
import com.mylearn.tracker.data.repo.ShortReads
import com.mylearn.tracker.domain.BackupInterval
import com.mylearn.tracker.domain.BackupReminder
import com.mylearn.tracker.domain.DailyReminder
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Works out which reminders to schedule (mobile/src/data/dailyReminder.ts and backupReminder.ts). */
object ReminderSchedule {
    private const val DAILY_ID_BASE = 1000
    private const val BACKUP_ID_BASE = 2000

    /** Replaces the next 30 daily reminders; an empty eligible set intentionally schedules none. Returns how many. */
    suspend fun refreshDaily(context: Context): Int {
        val settings = AppGraph.read { DailyReminders.read(it) }
        if (!settings.enabled || !Notifier.canNotify(context)) {
            Notifier.replace(context, Notifier.DAILY_TYPE, emptyList())
            return 0
        }
        Notifier.ensureChannels(context)
        val topics = AppGraph.read { ShortReads.sample(it, DailyReminders.SCHEDULE_DAYS, DailyReminders.MAX_MINUTES) }
        if (topics.isEmpty()) {
            Notifier.replace(context, Notifier.DAILY_TYPE, emptyList())
            return 0
        }
        val selected = DailyReminder.shuffledReminderTopics(topics, DailyReminders.SCHEDULE_DAYS)
        // the app lock hides what you study: a notification on the lock screen must too
        val locked = runCatching { AppLockStore.load(context).enabled }.getOrDefault(false)
        val now = LocalDateTime.now()
        val zone = ZoneId.systemDefault()
        val list = selected.mapIndexed { i, t ->
            Reminder(
                DAILY_ID_BASE + i,
                DailyReminder.reminderDate(now, settings.hour, settings.minute, i).atZone(zone).toInstant().toEpochMilli(),
                Notifier.DAILY_TYPE,
                Notifier.DAILY_CHANNEL,
                "Your daily Short Read",
                if (locked) "A few minutes of reading are ready for you." else "\"${t.name}\" from ${t.planName} is ready to read.",
                t.itemId
            )
        }
        Notifier.replace(context, Notifier.DAILY_TYPE, list)
        return list.size
    }

    /** Replaces the scheduled backup reminders (none when off or without notification permission). */
    suspend fun refreshBackup(context: Context): Int {
        val status = AppGraph.read { BackupReminders.status(it) }
        if (status.interval == BackupInterval.OFF || !Notifier.canNotify(context)) {
            Notifier.replace(context, Notifier.BACKUP_TYPE, emptyList())
            return 0
        }
        Notifier.ensureChannels(context)
        val times = BackupReminder.reminderTimes(status.last, status.since, status.interval, Instant.now())
        val list = times.mapIndexed { i, at ->
            Reminder(
                BACKUP_ID_BASE + i,
                at.toEpochMilli(),
                Notifier.BACKUP_TYPE,
                Notifier.BACKUP_CHANNEL,
                "Time for a Tomo snapshot",
                "Save a full snapshot of your plans, notes and books to Drive or a folder so nothing is lost."
            )
        }
        Notifier.replace(context, Notifier.BACKUP_TYPE, list)
        return list.size
    }

    /** Both, each on its own: one failing doesn't stop the other. */
    suspend fun refreshAll(context: Context) {
        runCatching { refreshDaily(context) }
        runCatching { refreshBackup(context) }
    }
}
