package com.mylearn.tracker.domain

import java.time.LocalTime

/** Reading pace measured in one sitting: fraction advanced over reading milliseconds. */
data class ReadingPace(val advanced: Double = 0.0, val ms: Long = 0, val lastT: Long? = null, val lastF: Double? = null)

/** An entry of a book's contents, matched by its label. */
data class TocEntry(val label: String)

/** Pure helpers of the reader screen (mobile/src/domain/readingInfo.ts): time left, chapter match, brightness swipe, text export. */
object ReadingInfo {
    /** A forward move bigger than this is a jump (slider, contents, search), not reading. */
    private const val MAX_STEP = 0.04

    /** Time between two moves longer than this is a break, not reading. */
    private const val IDLE_MS = 5 * 60_000L

    fun newPace() = ReadingPace()

    /** Records a position; only small forward steps taken in reasonable time count as reading. */
    fun recordPace(p: ReadingPace, t: Long, f: Double): ReadingPace {
        val lastT = p.lastT
        val lastF = p.lastF
        if (lastT == null || lastF == null) return p.copy(lastT = t, lastF = f)
        val dt = t - lastT
        val df = f - lastF
        if (df > 0 && df <= MAX_STEP && dt > 0 && dt <= IDLE_MS) return ReadingPace(p.advanced + df, p.ms + dt, t, f)
        return p.copy(lastT = t, lastF = f)
    }

    /** Milliseconds left in the book at the pace measured so far; null until there is enough data. */
    fun timeLeftMs(p: ReadingPace, fraction: Double): Double? {
        if (p.advanced < 0.004 || p.ms < 45_000) return null
        val left = (1 - fraction) / (p.advanced / p.ms)
        return if (left.isFinite() && left >= 0 && left < 100 * 3_600_000.0) left else null
    }

    fun formatLeft(ms: Double): String {
        val min = maxOf(1L, Math.round(ms / 60_000))
        if (min < 60) return "$min min left"
        val h = min / 60
        val m = min % 60
        return "$h h${if (m != 0L) " $m min" else ""} left"
    }

    fun formatClock(d: LocalTime): String = "%02d:%02d".format(d.hour, d.minute)

    /** Index of the contents entry the reader is in (by its label), or -1. */
    fun matchChapter(toc: List<TocEntry>, label: String?): Int {
        val want = MediaJs.trim(label ?: "").lowercase()
        if (want.isEmpty()) return -1
        return toc.indexOfFirst { MediaJs.trim(it.label).lowercase() == want }
    }

    /** Brightness after dragging [dy] pixels (up = brighter) on a screen [height] tall; a full-height drag is a full range. */
    fun swipeBrightness(start: Double, dy: Double, height: Double): Double {
        val v = start - dy / maxOf(1.0, height * 0.7)
        return minOf(1.0, maxOf(0.02, v))
    }

    private val SPACES = Regex("${Text.JS_SPACE}+")
    private val EDGE_PUNCT = Regex("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}]+$")

    /** "Define" searches the selected word; for longer selections the first word. */
    fun defineUrl(text: String): String? {
        val w = MediaJs.trim(text).split(SPACES)[0].replace(EDGE_PUNCT, "")
        return if (w.isNotEmpty()) "https://www.google.com/search?q=${encodeURIComponent("define $w")}" else null
    }

    fun translateUrl(text: String): String? {
        val t = MediaJs.trim(text).take(1000)
        return if (t.isNotEmpty()) "https://translate.google.com/?sl=auto&tl=en&text=${encodeURIComponent(t)}&op=translate" else null
    }

    /** JavaScript's encodeURIComponent (UTF-8, everything but A-Z a-z 0-9 - _ . ! ~ * ' ( ) escaped). */
    fun encodeURIComponent(s: String): String {
        val sb = StringBuilder()
        for (byte in s.toByteArray(Charsets.UTF_8)) {
            val c = byte.toInt() and 0xff
            val ch = c.toChar()
            if (c < 0x80 && (ch.isLetterOrDigit() || ch in "-_.!~*'()")) {
                sb.append(ch)
            } else {
                sb.append('%').append("0123456789ABCDEF"[c shr 4]).append("0123456789ABCDEF"[c and 0xf])
            }
        }
        return sb.toString()
    }

    private fun trimEnd(s: String): String {
        var end = s.length
        while (end > 0 && MediaJs.isSpace(s[end - 1])) end--
        return s.substring(0, end)
    }

    /** Plain text of highlights, notes and bookmarks, in reading order, for sharing. */
    fun formatExport(title: String, author: String, highlights: List<Highlight>, bookmarks: List<Bookmark> = emptyList()): String {
        val out = mutableListOf(if (author.isNotEmpty()) "$title — $author" else title, "")
        if (highlights.isNotEmpty()) {
            out += listOf("Highlights", "")
            for (h in highlights.sortedBy { it.at }) {
                out += "“${MediaJs.trim(h.text)}”"
                val note = h.note?.let { MediaJs.trim(it) }
                if (!note.isNullOrEmpty()) out += "Note: $note"
                out += ""
            }
        }
        if (bookmarks.isNotEmpty()) {
            out += listOf("Bookmarks", "")
            for (b in bookmarks) out += "- ${b.label} (${Math.round(b.fraction * 100)}%)"
            out += ""
        }
        if (highlights.isEmpty() && bookmarks.isEmpty()) out += "No highlights or notes yet."
        return trimEnd(out.joinToString("\n"))
    }
}
