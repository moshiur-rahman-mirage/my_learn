package com.mylearn.tracker.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Timestamps are ISO-8601 UTC with exactly three fraction digits ("2026-11-25T10:00:00.123Z"), like the
 * desktop, so they sort as plain strings. Calendar days (review due dates, target dates) are the viewer's
 * local yyyy-MM-dd, like Java's LocalDate.now(). (mobile/src/domain/dates.ts)
 */
object Dates {
    private val ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

    /** Now as stored text, always with milliseconds (Date#toISOString). */
    fun nowIso(now: Instant = Instant.now()): String = iso(now)

    fun iso(instant: Instant): String = ISO.format(instant)

    /** Today's local calendar day, yyyy-MM-dd. */
    fun today(now: LocalDateTime = LocalDateTime.now()): String = formatDay(now.toLocalDate())

    fun formatDay(d: LocalDate): String = "%04d-%02d-%02d".format(d.year, d.monthValue, d.dayOfMonth)

    fun parseDay(day: String): LocalDate {
        val (y, m, d) = day.split('-').map { it.toInt() }
        return LocalDate.of(y, 1, 1).plusMonths((m - 1).toLong()).plusDays((d - 1).toLong())
    }

    /** A yyyy-MM-dd day plus n days (calendar arithmetic, no time-zone or DST drift). */
    fun addDays(day: String, n: Int): String = formatDay(parseDay(day).plusDays(n.toLong()))

    /** Whole days from [a] to [b] (yyyy-MM-dd), like ChronoUnit.DAYS.between. */
    fun daysBetween(a: String, b: String): Int = ChronoUnit.DAYS.between(parseDay(a), parseDay(b)).toInt()

    /** Parses a stored timestamp (or any ISO instant). */
    fun parseIso(text: String): Instant = Instant.parse(text)
}
