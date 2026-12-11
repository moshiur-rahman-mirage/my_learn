package com.mylearn.tracker.domain

import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.floor
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

/**
 * The wake-up study alarm (mobile/src/domain/wakeAlarm.ts): rings at a set time, has no Stop or Snooze,
 * and is quieted only by reading for a few minutes of *active* time. If the reader seems to fall asleep
 * it rings again. Pure rules here; storage in the data layer, the ringing in :feature:alarm.
 */
data class WakeAlarmSettings(
    val enabled: Boolean = false,
    val hour: Int = 5,
    val minute: Int = 0,
    /** weekdays it rings on, 0 = Sunday ... 6 = Saturday */
    val days: List<Int> = listOf(0, 1, 2, 3, 4, 5, 6),
    /** plans to pick the morning's reading from; empty = any Short Read */
    val planIds: List<Long> = emptyList(),
    val readMinutes: Int = 5,
    val recheckMinutes: Int = 5,
    val rampSeconds: Int = 120,
    val vibrate: Boolean = true,
    /** one morning (yyyy-MM-dd) not to ring */
    val skipDate: String? = null
)

/** What the native alarm module schedules (toNativeConfig). */
data class NativeAlarmConfig(
    val enabled: Boolean,
    val hour: Int,
    val minute: Int,
    val daysMask: Int,
    val skipDate: String?,
    val recheckMs: Long,
    val maxRings: Int,
    val ringMs: Long,
    val rampMs: Long,
    val vibrate: Boolean
)

/** Timing of the "is the reader awake?" checks. */
data class AwakeConfig(
    /** no scroll or tap for this long = dozed off */
    val idleMs: Long,
    /** a "Still awake?" check every this long ... */
    val checkInEveryMs: Long,
    /** ... plus up to this much at random, so it can't be anticipated */
    val checkInJitterMs: Long,
    /** time to answer a check */
    val checkInWindowMs: Long,
    /** a longer gap between ticks (app paused, screen off) is not counted as reading */
    val maxTickGapMs: Long
)

enum class AsleepReason(val wire: String) { IDLE("idle"), MISSED_CHECK_IN("missed-check-in"), LEFT_APP("left-app") }

data class AwakeState(
    /** reading time that counts towards the target */
    val activeMs: Long,
    val lastTickAt: Long,
    val lastInteractionAt: Long,
    val nextCheckInAt: Long,
    /** when the current check was shown; null = none open */
    val checkInShownAt: Long?,
    val asleep: AsleepReason?
)

enum class WakeOutcome(val wire: String) {
    DONE("done"),
    SKIPPED("skipped"),
    GAVE_UP("gave-up")
    ;

    companion object {
        fun parse(v: String?): WakeOutcome? = entries.firstOrNull { it.wire == v }
    }
}

data class WakeDay(val day: String, val outcome: WakeOutcome?)

object WakeAlarm {
    val READ_MINUTES = listOf(3, 5, 10, 15)
    val RECHECK_MINUTES = listOf(3, 5, 10)
    val RAMP_SECONDS = listOf(0, 30, 60, 120)

    /** Player volume (0..1) [elapsedMs] into a ring that gets louder over [totalMs]: quiet start, gentle curve, full at the end. */
    fun rampVolume(elapsedMs: Long, totalMs: Long): Float {
        if (totalMs <= 0) return 1f
        val t = (elapsedMs.toFloat() / totalMs).coerceIn(0f, 1f)
        return 0.02f + 0.98f * t * t
    }

    /** Rings in one morning before the alarm gives up (about half an hour with the defaults). */
    const val MAX_RINGS = 6

    /** How long one ring lasts untouched before it pauses until the next. */
    const val RING_MS = 3 * 60_000L

    val DEFAULT = WakeAlarmSettings()

    private val json = Json { ignoreUnknownKeys = true }
    private const val MAX_SAFE_INTEGER = 9007199254740991.0
    private val DAY = Regex("\\d{4}-\\d{2}-\\d{2}")

    /** JS Number.isInteger(n) && min <= n <= max, for a JSON value. */
    private fun intIn(e: JsonElement?, min: Double, max: Double): Double? {
        val p = e as? JsonPrimitive ?: return null
        if (p.isString) return null
        val d = p.doubleOrNull ?: return null
        return if (d.isFinite() && d == floor(d) && d >= min && d <= max) d else null
    }

    private fun oneOf(e: JsonElement?, allowed: List<Int>, fallback: Int): Int {
        val p = e as? JsonPrimitive ?: return fallback
        if (p.isString) return fallback
        val d = p.doubleOrNull ?: return fallback
        return allowed.firstOrNull { it.toDouble() == d } ?: fallback
    }

    /** Reads saved settings, falling back field by field to the defaults (old or damaged values never throw). */
    fun parse(raw: String?): WakeAlarmSettings {
        val v: JsonObject = runCatching { if (raw.isNullOrEmpty()) null else json.parseToJsonElement(raw) as? JsonObject }
            .getOrNull() ?: JsonObject(emptyMap())
        val d = DEFAULT
        val days = (v["days"] as? JsonArray)?.mapNotNull { intIn(it, 0.0, 6.0)?.toInt() }?.distinct()?.sorted() ?: d.days
        val planIds = (v["planIds"] as? JsonArray)?.mapNotNull { intIn(it, 1.0, MAX_SAFE_INTEGER)?.toLong() }?.distinct() ?: d.planIds
        val skip = (v["skipDate"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { DAY.matches(it) }
        return WakeAlarmSettings(
            enabled = (v["enabled"] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull == true,
            hour = intIn(v["hour"], 0.0, 23.0)?.toInt() ?: d.hour,
            minute = intIn(v["minute"], 0.0, 59.0)?.toInt() ?: d.minute,
            days = days,
            planIds = planIds,
            readMinutes = oneOf(v["readMinutes"], READ_MINUTES, d.readMinutes),
            recheckMinutes = oneOf(v["recheckMinutes"], RECHECK_MINUTES, d.recheckMinutes),
            rampSeconds = oneOf(v["rampSeconds"], RAMP_SECONDS, d.rampSeconds),
            vibrate = (v["vibrate"] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull != false,
            skipDate = skip
        )
    }

    /** The settings as stored JSON (the same field names the React Native app wrote). */
    fun toJson(s: WakeAlarmSettings): String = buildString {
        append("{\"enabled\":").append(s.enabled)
        append(",\"hour\":").append(s.hour)
        append(",\"minute\":").append(s.minute)
        append(",\"days\":[").append(s.days.joinToString(",")).append(']')
        append(",\"planIds\":[").append(s.planIds.joinToString(",")).append(']')
        append(",\"readMinutes\":").append(s.readMinutes)
        append(",\"recheckMinutes\":").append(s.recheckMinutes)
        append(",\"rampSeconds\":").append(s.rampSeconds)
        append(",\"vibrate\":").append(s.vibrate)
        append(",\"skipDate\":").append(s.skipDate?.let { "\"$it\"" } ?: "null")
        append('}')
    }

    fun validate(s: WakeAlarmSettings) {
        if (s.hour !in 0..23 || s.minute !in 0..59) throw RangeError("The alarm time is invalid.")
        if (s.enabled && s.days.isEmpty()) throw RangeError("Choose at least one day for the alarm.")
    }

    fun daysMask(days: List<Int>): Int = days.fold(0) { mask, d -> mask or (1 shl d) }

    /** 0 = Sunday ... 6 = Saturday, as JS Date#getDay. */
    private fun jsDay(at: LocalDateTime): Int = at.dayOfWeek.value % 7

    /**
     * The next ring strictly after [now], or null when off or no day is chosen. Same rule as
     * AlarmStore.nextAlarm(): the set time on a chosen weekday, skipping `skipDate`.
     */
    fun next(now: LocalDateTime, s: WakeAlarmSettings): LocalDateTime? {
        if (!s.enabled || s.days.isEmpty()) return null
        for (i in 0..8) {
            // built from the calendar day, so a DST change keeps the wall-clock time
            val at = now.toLocalDate().plusDays(i.toLong()).atTime(LocalTime.of(s.hour, s.minute))
            if (at.isAfter(now) && jsDay(at) in s.days && Dates.formatDay(at.toLocalDate()) != s.skipDate) return at
        }
        return null
    }

    /** The next ring ignoring any skip: what "Skip next alarm" would skip. */
    fun upcoming(now: LocalDateTime, s: WakeAlarmSettings): LocalDateTime? = next(now, s.copy(enabled = true, skipDate = null))

    /** A skip date already in the past means nothing: drop it. */
    fun withoutStaleSkip(s: WakeAlarmSettings, now: LocalDateTime): WakeAlarmSettings =
        if (s.skipDate != null && s.skipDate != "" && s.skipDate < Dates.formatDay(now.toLocalDate())) s.copy(skipDate = null) else s

    fun toNativeConfig(s: WakeAlarmSettings) = NativeAlarmConfig(
        enabled = s.enabled,
        hour = s.hour,
        minute = s.minute,
        daysMask = daysMask(s.days),
        skipDate = s.skipDate,
        recheckMs = s.recheckMinutes * 60_000L,
        maxRings = MAX_RINGS,
        ringMs = RING_MS,
        rampMs = s.rampSeconds * 1000L,
        vibrate = s.vibrate
    )

    // -- Is the reader awake? ----------------------------------------------------------------------

    val AWAKE =
        AwakeConfig(idleMs = 45_000, checkInEveryMs = 90_000, checkInJitterMs = 30_000, checkInWindowMs = 20_000, maxTickGapMs = 5_000)

    private fun nextCheck(now: Long, cfg: AwakeConfig, rand: () -> Double) =
        now + cfg.checkInEveryMs + floor(rand() * cfg.checkInJitterMs).toLong()

    fun startAwake(now: Long, activeMs: Long = 0, cfg: AwakeConfig = AWAKE, rand: () -> Double = Math::random): AwakeState =
        AwakeState(activeMs, now, now, nextCheck(now, cfg, rand), null, null)

    /**
     * A scroll or tap. While asleep it wakes the session (the alarm's next ring is pushed back by the caller).
     * It does not answer an open check: only the check's own button does.
     */
    fun interact(s: AwakeState, now: Long, cfg: AwakeConfig = AWAKE, rand: () -> Double = Math::random): AwakeState =
        if (s.asleep != null) {
            s.copy(
                asleep = null,
                lastInteractionAt = now,
                lastTickAt = now,
                checkInShownAt = null,
                nextCheckInAt = nextCheck(now, cfg, rand)
            )
        } else {
            s.copy(lastInteractionAt = now)
        }

    fun answerCheckIn(s: AwakeState, now: Long, cfg: AwakeConfig = AWAKE, rand: () -> Double = Math::random): AwakeState =
        s.copy(asleep = null, checkInShownAt = null, lastInteractionAt = now, lastTickAt = now, nextCheckInAt = nextCheck(now, cfg, rand))

    /**
     * The clock while something else has the reader's attention on purpose (the emergency exit dialog): no
     * reading time is credited, and holding or typing there doesn't count as dozing off.
     */
    fun pauseAwake(s: AwakeState, now: Long): AwakeState = s.copy(lastTickAt = now, lastInteractionAt = now)

    /**
     * Advances the clock (call about once a second). Reading time is credited only while awake, in the
     * foreground, with no check waiting and with ticks close together.
     */
    fun tick(s: AwakeState, now: Long, foreground: Boolean, cfg: AwakeConfig = AWAKE): AwakeState {
        if (s.asleep != null) return s.copy(lastTickAt = now)
        if (!foreground) return s.copy(lastTickAt = now, asleep = AsleepReason.LEFT_APP)
        var next = s.copy(lastTickAt = now)
        if (next.checkInShownAt == null && now >= next.nextCheckInAt) next = next.copy(checkInShownAt = now)
        val shown = next.checkInShownAt
        if (shown != null) {
            if (now - shown > cfg.checkInWindowMs) next = next.copy(asleep = AsleepReason.MISSED_CHECK_IN)
            return next
        }
        if (now - next.lastInteractionAt > cfg.idleMs) return next.copy(asleep = AsleepReason.IDLE)
        val gap = now - s.lastTickAt
        if (gap > 0 && gap <= cfg.maxTickGapMs) next = next.copy(activeMs = s.activeMs + gap)
        return next
    }

    /**
     * Whether a scroll looks like reading: some movement, but not a fling through the page (more than
     * [maxPerSecond] of the note per second, e.g. jumping straight to the end).
     */
    fun scrollCounts(prevFraction: Double, nextFraction: Double, dtMs: Long, maxPerSecond: Double = 0.35): Boolean {
        val moved = kotlin.math.abs(nextFraction - prevFraction)
        if (moved < 0.002) return false
        return moved / maxOf(dtMs / 1000.0, 0.05) <= maxPerSecond
    }

    // -- Emergency exit ----------------------------------------------------------------------------

    const val EMERGENCY_HOLD_MS = 10_000L

    private val PHRASES = listOf(
        "I am awake and choosing to skip",
        "I choose to skip my morning reading",
        "I am awake and will study later",
        "skipping today on purpose"
    )

    /** A sentence to type to leave without reading; varies so it can't become muscle memory. */
    fun emergencyPhrase(rand: () -> Double = Math::random): String = PHRASES[floor(rand() * PHRASES.size).toInt() % PHRASES.size]

    private val NOT_LETTER = Regex("[^a-z ]+")
    private val SPACES = Regex("${Text.JS_SPACE}+")

    /** Typed well enough: same words, ignoring case, spacing and punctuation. */
    fun phraseMatches(typed: String, phrase: String): Boolean {
        fun norm(t: String) = t.lowercase().replace(NOT_LETTER, "").replace(SPACES, " ").trim()
        return norm(typed) == norm(phrase)
    }

    // -- History -----------------------------------------------------------------------------------

    /** The last [n] days (oldest first) with how each morning went, null = no alarm that day. */
    fun history(outcomes: Map<String, WakeOutcome>, todayDay: String, n: Int = 7): List<WakeDay> = List(n) { i ->
        val day = Dates.addDays(todayDay, i - (n - 1))
        WakeDay(day, outcomes[day])
    }

    fun formatClock(ms: Long): String {
        val total = maxOf(0L, Math.floorDiv(ms, 1000L))
        return "${total / 60}:${(total % 60).toString().padStart(2, '0')}"
    }
}
