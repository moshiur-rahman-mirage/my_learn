package com.mylearn.tracker.domain

import java.time.Duration
import java.time.LocalDateTime

/**
 * Sharing a snapshot or a phone backup writes a full copy into the cache and leaves it there (the share
 * sheet may still be reading it). These helpers pick the old ones to delete later. Both file names carry
 * the time they were made, so no file dates are needed (mobile/src/domain/tempFiles.ts).
 */
object TempFiles {
    private val SNAPSHOT = Regex("""^Tomo-snapshot-(\d{4})-(\d{2})-(\d{2})-(\d{2})(\d{2})()\.tomo$""")
    private val PHONE_BACKUP = Regex("""^learning-tracker-phone-(\d{4})-(\d{2})-(\d{2})-(\d{2})(\d{2})(\d{2})\.db$""")

    /** One hour: long enough for an upload that was started from the share sheet to finish. */
    val STALE_AFTER: Duration = Duration.ofHours(1)

    /** When the file was made (local time), or null if the name is not one of ours. */
    fun madeAt(name: String): LocalDateTime? {
        val m = SNAPSHOT.find(name) ?: PHONE_BACKUP.find(name) ?: return null
        val (y, mo, d, h, mi, s) = m.groupValues.drop(1).map { if (it == "") 0 else it.toInt() }
        return runCatching {
            LocalDateTime.of(
                y,
                1,
                1,
                0,
                0
            ).plusMonths(mo - 1L).plusDays(d - 1L).plusHours(h.toLong()).plusMinutes(mi.toLong()).plusSeconds(s.toLong())
        }
            .getOrNull()
    }

    /** Names of our share leftovers that are older than [maxAge]. Anything else in the cache is left alone. */
    fun staleShareFiles(names: List<String>, now: LocalDateTime = LocalDateTime.now(), maxAge: Duration = STALE_AFTER): List<String> =
        names.filter { n ->
            val at = madeAt(n)
            at != null && Duration.between(at, now) >= maxAge
        }

    private operator fun <T> List<T>.component6(): T = this[5]
}
