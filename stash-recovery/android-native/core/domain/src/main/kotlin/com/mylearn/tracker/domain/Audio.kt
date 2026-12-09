package com.mylearn.tracker.domain

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.random.Random
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** A spot marked in an audiobook. */
data class AudioBookmark(val id: String, val positionMs: Long, val note: String, val at: Long)

/** The audio part of a library record. */
data class AudioFields(
    val durationMs: Long,
    val positionMs: Long,
    /** this book's last speed; 0 = none chosen yet (the global speed applies) */
    val speed: Double,
    val audioMarks: List<AudioBookmark>,
    val lastListenedAt: Long
)

/** Choices of the sleep timer: minutes, or the end of the file. */
enum class SleepOption(val minutes: Int?) { MIN_15(15), MIN_30(30), MIN_60(60), END_OF_FILE(null) }

sealed interface SleepTimer {
    data class Timer(val endsAt: Long) : SleepTimer

    data object EndOfFile : SleepTimer
}

/** Pure logic for audiobooks (mobile/src/domain/audio.ts): time text, resume position, sleep timer, bookmarks. */
object Audio {
    const val SKIP_BACK_MS = 15_000L
    const val SKIP_FORWARD_MS = 30_000L
    const val RESUME_REWIND_MS = 5_000L
    const val SAVE_EVERY_MS = 5_000L
    val SPEEDS = listOf(0.75, 1.0, 1.25, 1.5, 1.75, 2.0)
    const val MAX_AUDIO_MARKS = 500

    private const val MAX_SAFE_INTEGER = 9007199254740991L

    // ---------- time text ----------

    /** 3725000 -> "1:02:05"; 65000 -> "1:05". */
    fun formatClock(ms: Double): String {
        val total = maxOf(0L, floor((if (ms.isFinite()) ms else 0.0) / 1000).toLong())
        val h = total / 3600
        val m = (total % 3600) / 60
        val ss = (total % 60).toString().padStart(2, '0')
        return if (h > 0) "$h:${m.toString().padStart(2, '0')}:$ss" else "$m:$ss"
    }

    fun formatClock(ms: Long): String = formatClock(ms.toDouble())

    /** "2h 5m left", "12m left"; minutes round up so the last seconds read "1m left". */
    fun formatLeft(ms: Long): String {
        if (ms <= 0) return "Finished"
        val mins = ceil(ms / 60_000.0).toLong()
        val h = mins / 60
        val m = mins % 60
        return if (h > 0) "${h}h ${m}m left" else "${m}m left"
    }

    /** Spoken form for screen readers: "2 hours 5 minutes". */
    fun spokenDuration(ms: Long): String {
        val total = maxOf(0L, Math.floorDiv(ms, 1000L))
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        val parts = mutableListOf<String>()
        if (h != 0L) parts += "$h ${if (h == 1L) "hour" else "hours"}"
        if (m != 0L) parts += "$m ${if (m == 1L) "minute" else "minutes"}"
        if (h == 0L && (m == 0L || s != 0L)) parts += "$s ${if (s == 1L) "second" else "seconds"}"
        return parts.joinToString(" ")
    }

    /** 1.25 -> "1.25x", 1.0 -> "1x" (JS `${Number(s.toFixed(2))}x`). */
    fun formatSpeed(s: Double): String = "${jsNumber(BigDecimal(s).setScale(2, RoundingMode.HALF_UP).toDouble())}x"

    private val EXT = Regex("\\.[a-z0-9]{1,5}$", RegexOption.IGNORE_CASE)
    private val UNDERSCORES = Regex("_+")
    private val SPACES = Regex("${Text.JS_SPACE}+")

    /** Title from a file name: no extension, underscores to spaces, collapsed spaces. */
    fun cleanAudioTitle(fileName: String): String {
        val t = MediaJs.trim(fileName.replace(EXT, "").replace(UNDERSCORES, " ").replace(SPACES, " "))
        return t.ifEmpty { "Audiobook" }
    }

    // ---------- position ----------

    fun fractionOf(positionMs: Long, durationMs: Long): Double =
        if (durationMs > 0) (positionMs.toDouble() / durationMs).coerceIn(0.0, 1.0) else 0.0

    /** Where to start when reopening: 5 s before the saved spot; from the start when finished or at the very end. */
    fun resumePositionMs(positionMs: Long, durationMs: Long, finished: Boolean = false, rewindMs: Long = RESUME_REWIND_MS): Long {
        if (finished || positionMs <= 0) return 0
        if (durationMs > 0 && positionMs >= durationMs - 2000) return 0
        return maxOf(0L, positionMs - rewindMs)
    }

    fun shouldSavePosition(lastSaveAt: Long, now: Long, everyMs: Long = SAVE_EVERY_MS): Boolean = now - lastSaveAt >= everyMs

    /** New position after skipping by [deltaMs] (negative = back), kept inside the file. */
    fun skipPosition(positionMs: Long, deltaMs: Long, durationMs: Long): Long {
        val max = if (durationMs > 0) durationMs else MAX_SAFE_INTEGER
        return (positionMs + deltaMs).coerceIn(0L, max)
    }

    /** A touch/drag x on a bar of [width] px -> 0..1. */
    fun fractionFromX(x: Double, width: Double): Double = if (width > 0) (x / width).coerceIn(0.0, 1.0) else 0.0

    // ---------- speed ----------

    /** A usable speed (0.5..3, two decimals), or [fallback] for a missing or non-positive value. */
    fun normalizeSpeed(v: Double?, fallback: Double = 1.0): Double =
        if (v != null && v.isFinite() && v > 0) (Math.round(v * 100) / 100.0).coerceIn(0.5, 3.0) else fallback

    /** A book's own speed, else the last global one, else 1. */
    fun speedFor(bookSpeed: Double?, globalSpeed: Double?): Double = normalizeSpeed(bookSpeed, normalizeSpeed(globalSpeed, 1.0))

    // ---------- sleep timer ----------

    fun startSleep(opt: SleepOption?, now: Long): SleepTimer? {
        if (opt == null) return null
        val minutes = opt.minutes ?: return SleepTimer.EndOfFile
        return SleepTimer.Timer(now + minutes * 60_000L)
    }

    /** Time left on the timer in real milliseconds (end of file: what remains divided by the speed). Null = no timer. */
    fun sleepRemainingMs(t: SleepTimer?, now: Long, positionMs: Long, durationMs: Long, speed: Double = 1.0): Long? = when (t) {
        null -> null
        is SleepTimer.Timer -> maxOf(0L, t.endsAt - now)
        SleepTimer.EndOfFile -> maxOf(0L, Math.round((durationMs - positionMs) / (if (speed > 0) speed else 1.0)))
    }

    fun sleepExpired(t: SleepTimer?, now: Long): Boolean = t is SleepTimer.Timer && now >= t.endsAt

    fun sleepLabel(t: SleepTimer?, remainingMs: Long?): String = when (t) {
        null -> "Sleep timer off"
        SleepTimer.EndOfFile -> "Stops at end of file"
        is SleepTimer.Timer -> "Stops in ${formatClock(remainingMs ?: 0)}"
    }

    // ---------- bookmarks ----------

    /** Adds a bookmark at [positionMs]; one within 1 s of an existing mark is merged (the note is updated if given). */
    fun addAudioMark(
        list: List<AudioBookmark>,
        positionMs: Double,
        note: String,
        at: Long,
        random: Random = Random.Default
    ): List<AudioBookmark> {
        val pos = maxOf(0L, Math.round(positionMs))
        val clean = MediaJs.trim(note).take(500)
        val near = list.indexOfFirst { abs(it.positionMs - pos) < 1000 }
        if (near >= 0) return if (clean.isNotEmpty()) list.mapIndexed { i, m -> if (i == near) m.copy(note = clean) else m } else list
        if (list.size >= MAX_AUDIO_MARKS) return list
        return (list + AudioBookmark(MediaJs.markId(at, random), pos, clean, at)).sortedBy { it.positionMs }
    }

    fun addAudioMark(list: List<AudioBookmark>, positionMs: Long, note: String, at: Long): List<AudioBookmark> =
        addAudioMark(list, positionMs.toDouble(), note, at)

    fun removeAudioMark(list: List<AudioBookmark>, id: String): List<AudioBookmark> = list.filter { it.id != id }

    fun cleanAudioMarks(raw: JsonElement?): List<AudioBookmark> {
        if (raw !is JsonArray) return emptyList()
        val out = mutableListOf<AudioBookmark>()
        val seen = HashSet<String>()
        for (m in raw) {
            if (m !is JsonObject) continue
            val id = MediaJs.string(m["id"])
            if (id.isNullOrEmpty() || id in seen) continue
            seen += id
            out += AudioBookmark(
                id = id,
                positionMs = Math.round(maxOf(0.0, MediaJs.finiteNumber(m["positionMs"]) ?: 0.0)),
                note = MediaJs.string(m["note"])?.take(500) ?: "",
                at = Math.round(MediaJs.finiteNumber(m["at"]) ?: 0.0)
            )
            if (out.size >= MAX_AUDIO_MARKS) break
        }
        return out.sortedBy { it.positionMs }
    }

    // ---------- record normalizer ----------

    /** Coerces the audio part of a library record (old or damaged records yield zeros/empties). */
    fun normalizeAudioFields(r: JsonObject): AudioFields {
        val durationMs = maxOf(0L, Math.round(MediaJs.finiteNumber(r["durationMs"]) ?: 0.0))
        var positionMs = maxOf(0L, Math.round(MediaJs.finiteNumber(r["positionMs"]) ?: 0.0))
        if (durationMs > 0) positionMs = minOf(positionMs, durationMs)
        val speed = MediaJs.finiteNumber(r["speed"])
        return AudioFields(
            durationMs = durationMs,
            positionMs = positionMs,
            speed = if (speed != null && speed > 0) normalizeSpeed(speed, 0.0) else 0.0,
            audioMarks = cleanAudioMarks(r["audioMarks"]),
            lastListenedAt = Math.round(maxOf(0.0, MediaJs.finiteNumber(r["lastListenedAt"]) ?: 0.0))
        )
    }
}

/** A chapter of an audiobook. */
data class AudioChapter(val startMs: Long, val title: String)

/** Reads [length] bytes at [offset] (fewer at the end of the file). Blocking: call off the main thread. */
fun interface RangeReader {
    fun read(offset: Long, length: Int): ByteArray
}

/**
 * Chapter list of an .m4b/.mp4 audiobook, read from the file's "chpl" box (the Nero/mp4v2 chapter format
 * most audiobook tools write), from mobile/src/domain/audioChapters.ts. Only the box headers on the way to
 * moov/udta/chpl and the chapter box itself are read, never the audio. Files with chapters stored another
 * way (QuickTime text tracks, MP3 ID3 CHAP frames) simply show none; bookmarks cover those.
 */
object AudioChapters {
    private const val MAX_CHAPTERS = 1000
    private const val MAX_DEPTH_BOXES = 2000

    private fun u8(b: ByteArray, at: Int) = b[at].toInt() and 0xff

    private fun u32(b: ByteArray, at: Int): Long =
        (u8(b, at).toLong() shl 24) or (u8(b, at + 1).toLong() shl 16) or (u8(b, at + 2).toLong() shl 8) or u8(b, at + 3).toLong()

    private fun u64(b: ByteArray, at: Int): Long = (u32(b, at) shl 32) or u32(b, at + 4)

    private fun fourcc(b: ByteArray, at: Int) = String(CharArray(4) { u8(b, at + it).toChar() })

    private class Box(val payload: Long, val end: Long)

    /** The child box of type [want] lying between [from] and [to], found by reading headers only. */
    private fun childBox(read: RangeReader, from: Long, to: Long, want: String): Box? {
        var at = from
        var n = 0
        while (at + 8 <= to && n < MAX_DEPTH_BOXES) {
            val h = read.read(at, 16)
            if (h.size < 8) return null
            var size = u32(h, 0)
            val type = fourcc(h, 4)
            var header = 8L
            if (size == 1L) {
                if (h.size < 16) return null
                size = u64(h, 8)
                header = 16
            } else if (size == 0L) {
                size = to - at
            }
            if (size < header) return null // damaged
            if (type == want) return Box(at + header, minOf(at + size, to))
            at += size
            n++
        }
        return null
    }

    fun parseChplPayload(b: ByteArray): List<AudioChapter> {
        if (b.size < 5) return emptyList()
        var at = 4 // version + flags
        if (b[0].toInt() != 0) at += 4 // reserved
        if (at >= b.size) return emptyList()
        val count = u8(b, at++)
        val out = mutableListOf<AudioChapter>()
        for (i in 0 until count) {
            if (out.size >= MAX_CHAPTERS || at + 9 > b.size) break
            val startMs = Math.round(u64(b, at) / 10_000.0) // 100 ns units
            val len = u8(b, at + 8)
            at += 9
            if (at + len > b.size) break
            out += AudioChapter(startMs, MediaJs.trim(String(b, at, len, Charsets.UTF_8)))
            at += len
        }
        return out.sortedBy { it.startMs }.mapIndexed { i, c -> if (c.title.isEmpty()) c.copy(title = "Chapter ${i + 1}") else c }
    }

    /** Chapters of an MP4-family file, or an empty list when it has none (or is not an MP4). Never throws. */
    fun readMp4Chapters(read: RangeReader, fileSize: Long): List<AudioChapter> = try {
        val head = read.read(0, 12)
        if (head.size < 12 || fourcc(head, 4) != "ftyp") {
            emptyList()
        } else {
            val chpl = childBox(read, 0, fileSize, "moov")
                ?.let { childBox(read, it.payload, it.end, "udta") }
                ?.let { childBox(read, it.payload, it.end, "chpl") }
            if (chpl == null || chpl.end - chpl.payload > 256 * 1024) {
                emptyList()
            } else {
                parseChplPayload(read.read(chpl.payload, (chpl.end - chpl.payload).toInt()))
            }
        }
    } catch (_: Exception) {
        emptyList()
    }

    /** Index of the chapter playing at [positionMs] (-1 before the first). */
    fun chapterIndexAt(chapters: List<AudioChapter>, positionMs: Long): Int {
        var idx = -1
        for (i in chapters.indices) {
            if (chapters[i].startMs <= positionMs + 250) idx = i else break
        }
        return idx
    }
}
