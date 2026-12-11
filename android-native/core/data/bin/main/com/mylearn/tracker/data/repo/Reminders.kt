package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.domain.BackupInterval
import com.mylearn.tracker.domain.BackupReminder
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.RangeError
import com.mylearn.tracker.domain.WakeAlarm
import com.mylearn.tracker.domain.WakeAlarmSettings
import com.mylearn.tracker.domain.WakeOutcome
import java.time.Instant

private fun meta(db: Db, key: String): String? = db.first("SELECT value FROM app_meta WHERE key = ?", listOf(key))?.stringOrNull("value")

private fun setMeta(db: Db, key: String, value: String) {
    db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf(key, value))
}

data class DailyReminderSettings(val enabled: Boolean = false, val hour: Int = 20, val minute: Int = 0)

/**
 * The daily Short Read reminder's settings (mobile/src/data/dailyReminder.ts). Scheduling the notifications is
 * platform work (plan P8).
 */
object DailyReminders {
    private const val ENABLED_KEY = "pref_daily_reminder_enabled"
    private const val HOUR_KEY = "pref_daily_reminder_hour"
    private const val MINUTE_KEY = "pref_daily_reminder_minute"
    const val CHANNEL_ID = "daily-short-read"
    const val REMINDER_TYPE = "daily-short-read"
    const val SCHEDULE_DAYS = 30
    const val MAX_MINUTES = 15

    private fun valid(hour: Int, minute: Int) = hour in 0..23 && minute in 0..59

    fun read(db: Db): DailyReminderSettings {
        // JS Number(): a stored "20.0" is 20, anything that isn't a whole number is refused
        fun whole(v: String?, fallback: Int): Int = if (v == null) {
            fallback
        } else {
            v.trim().toDoubleOrNull()?.takeIf { it == Math.floor(it) && !it.isInfinite() }?.toInt() ?: -1
        }
        val s = DailyReminderSettings(meta(db, ENABLED_KEY) == "1", whole(meta(db, HOUR_KEY), 20), whole(meta(db, MINUTE_KEY), 0))
        if (!valid(s.hour, s.minute)) throw RangeError("The saved daily reminder time is invalid.")
        return s
    }

    fun save(db: Db, s: DailyReminderSettings) {
        if (!valid(s.hour, s.minute)) throw RangeError("The daily reminder time is invalid.")
        db.transaction {
            setMeta(db, ENABLED_KEY, if (s.enabled) "1" else "0")
            setMeta(db, HOUR_KEY, s.hour.toString())
            setMeta(db, MINUTE_KEY, s.minute.toString())
        }
    }
}

data class BackupStatus(val interval: BackupInterval, val last: Instant?, val since: Instant?, val due: Boolean)

/** The full-snapshot reminder's state (mobile/src/data/backupReminder.ts); scheduling is plan P8. */
object BackupReminders {
    private const val INTERVAL_KEY = "pref_backup_reminder"
    private const val SINCE_KEY = "pref_backup_reminder_since"
    private const val LAST_KEY = "last_snapshot_at"
    const val CHANNEL_ID = "backup-reminder"
    const val TYPE = "backup-reminder"

    private fun instant(v: String?): Instant? = v?.let { runCatching { Instant.parse(it) }.getOrNull() }

    fun status(db: Db, now: Instant = Instant.now()): BackupStatus {
        val interval = BackupInterval.parse(meta(db, INTERVAL_KEY))
        val last = instant(meta(db, LAST_KEY))
        val since = instant(meta(db, SINCE_KEY))
        return BackupStatus(interval, last, since, BackupReminder.isBackupDue(last, since, interval, now))
    }

    /** Call after a snapshot was shared or saved (then re-schedule the reminders). */
    fun recordSnapshotDone(db: Db, at: Instant = Instant.now()) = setMeta(db, LAST_KEY, Dates.iso(at))

    fun saveInterval(db: Db, interval: BackupInterval, now: Instant = Instant.now()) {
        setMeta(db, INTERVAL_KEY, interval.wire)
        if (interval != BackupInterval.OFF) setMeta(db, SINCE_KEY, Dates.iso(now))
    }
}

data class WakePlanChoice(
    val id: Long,
    val name: String,
    /** leaf topics with a note: what the alarm can offer from this plan */
    val notes: Int,
    val saved: Boolean
)

/** Settings and the morning history of the wake-up alarm (mobile/src/data/wakeAlarm.ts); the ringing is plan P8. */
object WakeAlarms {
    private const val SETTINGS_KEY = "pref_wake_alarm"
    private const val LOG_PREFIX = "wake_alarm_log_"
    private val DAY = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun read(db: Db): WakeAlarmSettings = WakeAlarm.parse(meta(db, SETTINGS_KEY))

    fun save(db: Db, s: WakeAlarmSettings) {
        WakeAlarm.validate(s)
        setMeta(db, SETTINGS_KEY, WakeAlarm.toJson(s))
    }

    /** How a morning went. A finished reading is never overwritten by a later "gave up" for the same day. */
    fun recordOutcome(db: Db, day: String, outcome: WakeOutcome) {
        if (!DAY.matches(day)) return
        val key = "$LOG_PREFIX$day"
        if (outcome != WakeOutcome.DONE && meta(db, key) == WakeOutcome.DONE.wire) return
        setMeta(db, key, outcome.wire)
    }

    /** Recorded mornings from [fromDay] on. */
    fun outcomes(db: Db, fromDay: String): Map<String, WakeOutcome> = db.all(
        "SELECT key, value FROM app_meta WHERE key >= ? AND key LIKE ?",
        listOf("$LOG_PREFIX$fromDay", "$LOG_PREFIX%")
    ).mapNotNull { r -> WakeOutcome.parse(r.stringOrNull("value"))?.let { r.string("key").removePrefix(LOG_PREFIX) to it } }.toMap()

    /** Active plans to read from in the morning, the Saved articles plan first (light reading, usually). */
    fun plans(db: Db): List<WakePlanChoice> = db.all(
        """SELECT p.id, p.name,
             (SELECT COUNT(*) FROM learning_item i JOIN item_note n ON n.item_id = i.id
              WHERE i.plan_id = p.id AND i.item_type = 'TOPIC' AND length(trim(n.content)) > 0
                AND NOT EXISTS (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id)) AS notes
           FROM learning_plan p
           WHERE p.status = 'ACTIVE'
           ORDER BY (p.name = ? COLLATE NOCASE) DESC, lower(p.name)""",
        listOf(SavedArticles.PLAN_NAME)
    ).map {
        WakePlanChoice(
            it.long("id"),
            it.string("name"),
            it.int("notes"),
            it.string("name").equals(SavedArticles.PLAN_NAME, ignoreCase = true)
        )
    }

    /** Whether this plan is one the morning alarm reads from (chosen in the plan's ⋯ menu). */
    fun isMorningPlan(db: Db, planId: Long): Boolean = planId in read(db).planIds

    fun setMorningPlan(db: Db, planId: Long, included: Boolean) = db.transaction {
        val s = read(db)
        save(db, s.copy(planIds = if (included) (s.planIds + planId).distinct() else s.planIds.filter { it != planId }))
    }

    private const val MORNING_ARTICLE = "morning_article_"

    /** Saved articles the person chose, one by one, for the morning alarm to read (phone-only). */
    fun morningArticleIds(db: Db): Set<Long> = db.all(
        "SELECT key FROM app_meta WHERE key LIKE ? AND value = '1'",
        listOf("$MORNING_ARTICLE%")
    ).mapNotNull { it.string("key").removePrefix(MORNING_ARTICLE).toLongOrNull() }.toSet()

    fun setMorningArticle(db: Db, itemId: Long, included: Boolean) {
        if (included) {
            setMeta(db, "$MORNING_ARTICLE$itemId", "1")
        } else {
            db.run("DELETE FROM app_meta WHERE key = ?", listOf("$MORNING_ARTICLE$itemId"))
        }
    }

    /**
     * Before articles were chosen one by one there was a single switch for all saved articles (the Saved articles plan in
     * the alarm's plans). If it was on, every article is chosen now and the switch is dropped, so nothing changes silently.
     */
    fun migrateSavedSwitch(db: Db) = db.transaction {
        val savedId = savedArticlesPlanId(db) ?: return@transaction
        val s = read(db)
        if (savedId !in s.planIds) return@transaction
        db.all("SELECT id FROM learning_item WHERE plan_id = ? AND item_type = 'TOPIC'", listOf(savedId))
            .forEach { setMorningArticle(db, it.long("id"), true) }
        save(db, s.copy(planIds = s.planIds.filter { it != savedId }))
    }

    /** The Saved articles plan's id, or null before anything was saved. */
    fun savedArticlesPlanId(db: Db): Long? =
        db.first("SELECT id FROM learning_plan WHERE name = ? COLLATE NOCASE", listOf(SavedArticles.PLAN_NAME))?.long("id")
}
