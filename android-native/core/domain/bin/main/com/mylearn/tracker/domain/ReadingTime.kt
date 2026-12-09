package com.mylearn.tracker.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToLong
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/**
 * Reading time of books from "activity" touches: the gap between two touches counts only if it is at most
 * 2 minutes (mobile/src/domain/readingTime.ts).
 *
 * [Minutes] is bookId -> day (yyyy-MM-dd) -> milliseconds. Times are epoch milliseconds; days are local.
 */
typealias Minutes = Map<String, Map<String, Double>>

/** Registers activity; [last] is the previous touch. */
class ReadingSession(var last: Long? = null)

object ReadingTime {
    const val MAX_GAP_MS = 2 * 60 * 1000L

    fun dayKey(t: Long, zone: ZoneId = ZoneId.systemDefault()): String = Dates.formatDay(LocalDate.ofInstant(Instant.ofEpochMilli(t), zone))

    /** Registers activity at [now]; returns the milliseconds to credit (0 after a long gap or for the first touch). */
    fun touch(s: ReadingSession, now: Long): Long {
        val gap = s.last?.let { now - it } ?: 0
        s.last = now
        return if (gap in 1..MAX_GAP_MS) gap else 0
    }

    /** Adds [ms] to a day, splitting at midnight so a session across it lands on both days. */
    fun addMs(m: Minutes, bookId: String, from: Long, ms: Long, zone: ZoneId = ZoneId.systemDefault()): Minutes {
        if (ms <= 0) return m
        val book = m[bookId].orEmpty().toMutableMap()
        var t = from
        var left = ms
        while (left > 0) {
            val day = LocalDate.ofInstant(Instant.ofEpochMilli(t), zone)
            val nextMidnight = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val part = minOf(left, nextMidnight - t)
            val k = Dates.formatDay(day)
            book[k] = (book[k] ?: 0.0) + part
            t += part
            left -= part
            if (part <= 0) break
        }
        return m + (bookId to book)
    }

    /** Whole minutes on [day], of one book or all of them. */
    fun minutesOn(m: Minutes, day: String, bookId: String? = null): Long =
        (m.entries.sumOf { (id, days) -> if (bookId != null && id != bookId) 0.0 else days[day] ?: 0.0 } / 60000).roundToLong()

    private val ID = Regex("^[a-z0-9]{1,40}$", RegexOption.IGNORE_CASE)
    private val DAY = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    /** Reads the stored `{"days": {...}}` file, dropping anything malformed. */
    fun parse(text: String): Minutes = try {
        val raw = (Json.parseToJsonElement(text) as? JsonObject)?.get("days") as? JsonObject
        raw?.entries?.mapNotNull { (id, days) ->
            if (!ID.matches(id) || days !is JsonObject) return@mapNotNull null
            id to days.entries.mapNotNull { (k, v) ->
                val n = (v as? JsonPrimitive)?.takeIf { !it.isString }?.doubleOrNull
                if (DAY.matches(k) && n != null && n.isFinite() && n > 0) k to n else null
            }.toMap()
        }?.toMap().orEmpty()
    } catch (_: Exception) {
        emptyMap()
    }

    /** The stored form: `{"days": {...}}`, numbers written as JS would. */
    fun stringify(m: Minutes): String = buildString {
        append("{\"days\":{")
        m.entries.forEachIndexed { i, (id, days) ->
            if (i > 0) append(',')
            append(JsonPrimitive(id).toString()).append(":{")
            days.entries.forEachIndexed { j, (d, ms) ->
                if (j > 0) append(',')
                append('"').append(d).append("\":").append(jsNumber(ms))
            }
            append('}')
        }
        append("}}")
    }
}
