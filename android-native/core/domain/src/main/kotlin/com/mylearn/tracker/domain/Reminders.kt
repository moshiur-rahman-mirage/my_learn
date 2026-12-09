package com.mylearn.tracker.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.floor

/** JavaScript's RangeError: a setting out of range (the TS threw RangeError; callers catch this type). */
class RangeError(message: String) : IllegalArgumentException(message)

/** The daily Short Read reminder (mobile/src/domain/dailyReminder.ts). */
object DailyReminder {
    /** Repeats a shuffled set of eligible topics to cover the requested number of days. */
    fun <T> shuffledReminderTopics(topics: List<T>, count: Int, random: () -> Double = Math::random): List<T> {
        if (topics.isEmpty() || count <= 0) return emptyList()
        val shuffled = topics.toMutableList()
        for (i in shuffled.size - 1 downTo 1) {
            val j = floor(random() * (i + 1)).toInt()
            val t = shuffled[i]
            shuffled[i] = shuffled[j]
            shuffled[j] = t
        }
        return List(count) { index -> shuffled[index % shuffled.size] }
    }

    /** Returns the local date-time for one reminder, always strictly after [now]. */
    fun reminderDate(now: LocalDateTime, hour: Int, minute: Int, dayOffset: Int): LocalDateTime {
        if (hour !in 0..23 || minute !in 0..59 || dayOffset < 0) {
            throw RangeError("The daily reminder time or day offset is invalid.")
        }
        var result = now.with(LocalTime.of(hour, minute))
        if (!result.isAfter(now)) result = result.plusDays(1)
        return result.plusDays(dayOffset.toLong())
    }
}

/** How often to nudge the user to take a full snapshot (mobile/src/domain/backupReminder.ts). */
enum class BackupInterval(val wire: String, val days: Int) {
    OFF("off", 0),
    WEEKLY("weekly", 7),
    MONTHLY("monthly", 30)
    ;

    companion object {
        fun parse(v: String?): BackupInterval = when (v) {
            "weekly" -> WEEKLY
            "monthly" -> MONTHLY
            else -> OFF
        }
    }
}

object BackupReminder {
    private const val DAY = 86_400_000L

    val INTERVALS = BackupInterval.entries.toList()

    fun intervalDays(i: BackupInterval): Int = i.days

    /**
     * The moment the next backup is due. With no snapshot yet the clock starts when the reminder was turned
     * on, so a new user is not nagged on day one.
     */
    fun backupDueAt(last: Instant?, since: Instant?, interval: BackupInterval): Instant? {
        val days = interval.days
        val base = last ?: since
        if (days == 0 || base == null) return null
        return base.plusMillis(days * DAY)
    }

    fun isBackupDue(last: Instant?, since: Instant?, interval: BackupInterval, now: Instant): Boolean {
        val due = backupDueAt(last, since, interval)
        return due != null && !due.isAfter(now)
    }

    /**
     * Local notification times: the due moment at 10:00 (tomorrow 10:00 if that has already passed), then
     * weekly follow-ups in case it is ignored. Rescheduled whenever a snapshot is taken or the app starts.
     */
    fun reminderTimes(
        last: Instant?,
        since: Instant?,
        interval: BackupInterval,
        now: Instant,
        followUps: Int = 3,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<Instant> {
        val due = backupDueAt(last, since, interval) ?: return emptyList()
        var first = due.atZone(zone).with(LocalTime.of(10, 0))
        if (!first.toInstant().isAfter(now)) {
            first = now.atZone(zone).plusDays(1).with(LocalTime.of(10, 0))
        }
        return List(followUps + 1) { i -> first.plusDays(7L * i).toInstant() }
    }

    /** "today", "yesterday", "5 days ago", "3 weeks ago", "2 months ago". */
    fun ageLabel(then: Instant, now: Instant): String {
        val days = Math.floorDiv(Duration.between(then, now).toMillis(), DAY)
        return when {
            days <= 0 -> "today"
            days == 1L -> "yesterday"
            days < 14 -> "$days days ago"
            days < 60 -> "${days / 7} weeks ago"
            else -> "${days / 30} months ago"
        }
    }
}

/**
 * Pure logic of the optional app lock (mobile/src/domain/appLock.ts): PIN validation, salted + iterated
 * hashing, the wrong-PIN cooldown schedule and the "lock again after background?" decision.
 */
enum class LockDelay(val wire: String, val label: String, val ms: Long) {
    IMMEDIATE("immediate", "Immediately", 0),
    ONE_MINUTE("1m", "1 min", 60_000),
    FIVE_MINUTES("5m", "5 min", 300_000)
    ;

    companion object {
        fun parse(v: String?): LockDelay? = entries.firstOrNull { it.wire == v }
    }
}

data class PinRecord(val salt: String, val hash: String, val iterations: Int, val length: Int)

object AppLock {
    const val PIN_MIN = 4
    const val PIN_MAX = 6

    /** Wrong PINs allowed before the first cooldown. */
    const val FREE_ATTEMPTS = 5
    const val HASH_ITERATIONS = 1000

    private val DIGITS = Regex("\\d+")
    private val COOLDOWNS_MS = longArrayOf(30_000, 60_000, 300_000, 900_000, 3_600_000)

    /** Returns an error message, or null when the PIN is acceptable (4-6 digits). */
    fun validatePin(pin: String): String? = when {
        !DIGITS.matches(pin) -> "Use digits only."
        pin.length < PIN_MIN -> "Use at least $PIN_MIN digits."
        pin.length > PIN_MAX -> "Use at most $PIN_MAX digits."
        else -> null
    }

    /** Iterated salted SHA-256 (sha(salt:pin), then repeated over the previous digest). */
    fun hashPin(pin: String, salt: String, iterations: Int, sha: (String) -> String = Codec::sha256Hex): String {
        var h = sha("$salt:$pin")
        for (i in 1 until iterations) h = sha("$h:$salt")
        return h
    }

    fun createPinRecord(
        pin: String,
        salt: String,
        sha: (String) -> String = Codec::sha256Hex,
        iterations: Int = HASH_ITERATIONS
    ): PinRecord = PinRecord(salt, hashPin(pin, salt, iterations, sha), iterations, pin.length)

    fun safeEqual(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) diff = diff or (a[i].code xor b[i].code)
        return diff == 0
    }

    fun verifyPin(pin: String, record: PinRecord, sha: (String) -> String = Codec::sha256Hex): Boolean {
        if (validatePin(pin) != null) return false
        return safeEqual(hashPin(pin, record.salt, record.iterations, sha), record.hash)
    }

    /**
     * Cooldown that starts once the [failedTotal]-th consecutive wrong PIN was entered: none for the first 5,
     * then 30 s, 1 min, 5 min, 15 min and finally 1 h for every further wrong PIN.
     */
    fun cooldownMs(failedTotal: Int): Long {
        if (failedTotal < FREE_ATTEMPTS) return 0
        return COOLDOWNS_MS[minOf(failedTotal - FREE_ATTEMPTS, COOLDOWNS_MS.size - 1)]
    }

    /** Milliseconds still to wait; a lock-until far in the future (clock moved back) is capped. */
    fun remainingCooldownMs(lockedUntil: Long, now: Long): Long {
        val left = lockedUntil - now
        if (left <= 0) return 0
        return minOf(left, COOLDOWNS_MS.last())
    }

    fun attemptsLeftBeforeCooldown(failedTotal: Int): Int = maxOf(0, FREE_ATTEMPTS - failedTotal)

    fun formatWait(ms: Long): String {
        val s = Math.ceil(ms / 1000.0).toLong()
        if (s < 60) return "${s}s"
        return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
    }

    fun delayMs(delay: LockDelay): Long = delay.ms

    /**
     * Whether returning to the foreground must show the lock. [backgroundedAt] is null when we never saw the
     * app go to the background; a clock that moved backwards locks to be safe.
     */
    fun shouldLockAfterBackground(delay: LockDelay, backgroundedAt: Long?, now: Long): Boolean {
        if (backgroundedAt == null) return false
        val away = now - backgroundedAt
        if (away < 0) return true
        val limit = delayMs(delay)
        return if (limit == 0L) true else away >= limit
    }
}
