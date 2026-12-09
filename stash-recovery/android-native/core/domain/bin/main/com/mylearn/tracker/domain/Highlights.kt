package com.mylearn.tracker.domain

import kotlin.random.Random
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Highlights and notes on a note or article (the Markdown reader; mobile/src/domain/highlights.ts). A
 * highlight remembers the selected text plus a few characters on each side, so it can be found again in
 * the rendered page even after the note was edited a little.
 */
enum class HlColor(val wire: String, val swatch: String) {
    YELLOW("yellow", "#f2c744"),
    GREEN("green", "#6fcf97"),
    BLUE("blue", "#56b4e9"),
    PINK("pink", "#f2a1c0")
    ;

    companion object {
        fun parse(v: Any?): HlColor? = entries.firstOrNull { it.wire == v }
    }
}

data class NoteHighlight(
    val id: String,
    /** the selected text exactly as it is in the page */
    val text: String,
    val before: String,
    val after: String,
    val color: HlColor,
    val note: String?,
    /** ISO time */
    val createdAt: String
)

/** What the page needs to draw one highlight. */
data class HlMark(val id: String, val text: String, val before: String, val after: String, val color: HlColor, val hasNote: Boolean)

data class HlRange(val id: String, val start: Int, val end: Int)

/** The part of a highlight needed to find it in the page. */
data class HlAnchor(val id: String = "", val text: String, val before: String, val after: String)

object Highlights {
    const val MAX_HL_TEXT = 2000
    const val MAX_HL_NOTE = 1000
    const val MAX_HL_CONTEXT = 40
    const val MAX_HL_PER_ITEM = 300

    private fun str(v: JsonElement?, max: Int): String {
        val p = v as? JsonPrimitive ?: return ""
        if (!p.isString) return ""
        val s = p.content
        return if (s.length > max) s.substring(0, max) else s
    }

    /** Tolerant reader for the stored list (damaged or hand-edited values are dropped, never thrown on). */
    fun clean(raw: JsonElement?): List<NoteHighlight> {
        if (raw !is JsonArray) return emptyList()
        val out = mutableListOf<NoteHighlight>()
        val seen = HashSet<String>()
        for (h in raw) {
            if (h !is JsonObject) continue
            val id = str(h["id"], 40)
            val text = str(h["text"], MAX_HL_TEXT)
            if (id.isEmpty() || jsTrim(text).isEmpty() || id in seen) continue
            seen += id
            val note = jsTrim(str(h["note"], MAX_HL_NOTE))
            val colorText = (h["color"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            out += NoteHighlight(
                id = id,
                text = text,
                before = str(h["before"], MAX_HL_CONTEXT),
                after = str(h["after"], MAX_HL_CONTEXT),
                color = HlColor.parse(colorText) ?: HlColor.YELLOW,
                note = note.ifEmpty { null },
                createdAt = str(h["createdAt"], 40)
            )
            if (out.size >= MAX_HL_PER_ITEM) break
        }
        return out
    }

    fun toMarks(list: List<NoteHighlight>): List<HlMark> =
        list.map { HlMark(it.id, it.text, it.before, it.after, it.color, !it.note.isNullOrEmpty()) }

    private fun commonSuffix(a: String, b: String): Int {
        var n = 0
        while (n < a.length && n < b.length && a[a.length - 1 - n] == b[b.length - 1 - n]) n++
        return n
    }

    private fun commonPrefix(a: String, b: String): Int {
        var n = 0
        while (n < a.length && n < b.length && a[n] == b[n]) n++
        return n
    }

    private fun slice(s: String, from: Int, to: Int): String =
        s.substring(from.coerceIn(0, s.length), to.coerceIn(0, s.length).coerceAtLeast(from.coerceIn(0, s.length)))

    /**
     * Where a highlight is in the page text: the occurrence of its text whose surroundings match best (the
     * same sentence can appear twice). null when the text is not in the page any more.
     */
    fun locate(full: String, h: HlAnchor): IntRange? {
        if (h.text.isEmpty()) return null
        var best = -1
        var bestScore = -1
        var at = full.indexOf(h.text)
        while (at != -1) {
            val score = commonSuffix(slice(full, maxOf(0, at - h.before.length), at), h.before) +
                commonPrefix(slice(full, at + h.text.length, at + h.text.length + h.after.length), h.after)
            if (score > bestScore) {
                best = at
                bestScore = score
            }
            if (bestScore >= h.before.length + h.after.length) break
            at = full.indexOf(h.text, at + 1)
        }
        return if (best == -1) null else best until best + h.text.length
    }

    /** The page positions to paint, in reading order, without overlaps (an earlier highlight wins over a later one it crosses). */
    fun resolveRanges(full: String, list: List<HlAnchor>): List<HlRange> {
        val taken = mutableListOf<HlRange>()
        for (h in list) {
            val r = locate(full, h) ?: continue
            val start = r.first
            val end = r.last + 1
            if (taken.any { start < it.end && it.start < end }) continue
            taken += HlRange(h.id, start, end)
        }
        return taken.sortedBy { it.start }
    }

    /** A new id: time plus a few random characters (base 36, as the TS). */
    fun newId(now: Long = System.currentTimeMillis(), random: Random = Random.Default): String {
        val chars = "0123456789abcdefghijklmnopqrstuvwxyz"
        return now.toString(36) + (1..5).map { chars[random.nextInt(36)] }.joinToString("")
    }

    private val SPACES = Regex("${Text.JS_SPACE}+")

    /** The highlights of an item as Markdown text to share: quotes with their notes. */
    fun markdown(title: String, list: List<NoteHighlight>): String {
        val lines = mutableListOf("# Highlights: $title", "")
        for (h in list) {
            lines += "> ${jsTrim(h.text.replace(SPACES, " "))}"
            if (!h.note.isNullOrEmpty()) {
                lines += ""
                lines += h.note
            }
            lines += ""
        }
        return jsTrimEnd(lines.joinToString("\n")) + "\n"
    }
}

fun NoteHighlight.anchor() = HlAnchor(id, text, before, after)
