package com.mylearn.tracker.domain

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

/** Note reading-time estimates and excerpts (mobile/src/domain/shortRead.ts). */
data class ReadingEstimate(val wordCount: Int, val minutes: Int)

data class ShortReadCandidate(
    val wordCount: Int,
    val minutes: Int,
    /** the note's opening words */
    val excerpt: String,
    val itemId: Long,
    val name: String,
    val planName: String,
    val parentName: String?
)

object ShortRead {
    /** The reading speed used until the app has measured yours. */
    const val DEFAULT_WPM = 180

    // \p{M}: vowel signs and other combining marks belong to the word (Bengali, Hindi, Thai...)
    private val WORD = Regex("[\\p{L}\\p{N}][\\p{L}\\p{M}\\p{N}]*(?:['’][\\p{L}\\p{M}\\p{N}]+)*")
    private val S = Text.JS_SPACE

    /** The inside of [S], to put JS white space into a bigger character class. */
    private val SI = S.removePrefix("[").removeSuffix("]")
    private val I = RegexOption.IGNORE_CASE

    private fun countWords(text: String): Int = WORD.findAll(text).count()

    private val MD_IMAGE_KEEP = Regex("!\\[([^\\]]*)\\]\\([^)]+\\)")
    private val MD_LINK = Regex("\\[([^\\]]+)\\]\\([^)]+\\)")
    private val TAGS = Regex("</?[^>]+>")
    private val MD_MARKS = Regex("[`*_~#>]")

    private fun markdownText(text: String): String = text
        .replace(MD_IMAGE_KEEP, "$1")
        .replace(MD_LINK, "$1")
        .replace(TAGS, " ")
        .replace(MD_MARKS, " ")

    private class Counts(val words: Int, val weightedWords: Double, val imageSeconds: Int)

    private val MD_FENCE_BLOCK = Regex("(```|~~~)[^\\n]*\\n([\\s\\S]*?)\\1")
    private val TABLE_RULE = Regex("^$S*\\|?[$SI:|-]+\\|?$S*$")
    private val MD_IMAGE = Regex("!\\[[^\\]]*\\]\\([^)]+\\)")

    private fun estimateMarkdown(content: String): Counts {
        var codeWords = 0
        var text = MD_FENCE_BLOCK.replace(content) { m ->
            codeWords += countWords(m.groupValues[2])
            " "
        }
        var tableWords = 0
        text = text.split("\n").joinToString("\n") { line ->
            if ('|' !in line) {
                line
            } else {
                if (!TABLE_RULE.matches(line)) tableWords += countWords(line)
                " "
            }
        }
        val imageCount = MD_IMAGE.findAll(text).count()
        text = text.replace(MD_IMAGE, " ")
        val normalWords = countWords(markdownText(text))
        return Counts(normalWords + codeWords + tableWords, normalWords + codeWords * 1.5 + tableWords * 1.3, imageCount * 30)
    }

    private val PRE = Regex("<pre\\b[^>]*>([\\s\\S]*?)</pre\\s*>", I)
    private val CODE = Regex("<code\\b[^>]*>([\\s\\S]*?)</code\\s*>", I)
    private val TABLE = Regex("<table\\b[^>]*>([\\s\\S]*?)</table\\s*>", I)
    private val IMG = Regex("<img\\b", I)

    private fun estimateHtml(content: String): Counts {
        var codeWords = 0
        var tableWords = 0
        var text = PRE.replace(content) { m ->
            codeWords += countWords(Text.htmlToPlainText(m.groupValues[1]))
            " "
        }
        text = CODE.replace(text) { m ->
            codeWords += countWords(Text.htmlToPlainText(m.groupValues[1]))
            " "
        }
        text = TABLE.replace(text) { m ->
            tableWords += countWords(Text.htmlToPlainText(m.groupValues[1]))
            " "
        }
        val imageCount = IMG.findAll(text).count()
        val normalWords = countWords(Text.htmlToPlainText(text))
        return Counts(normalWords + codeWords + tableWords, normalWords + codeWords * 1.5 + tableWords * 1.3, imageCount * 30)
    }

    /** Estimates note reading time (180 words per minute unless measured), weighting code and tables. */
    fun estimateReadingTime(content: String, format: NoteFormat, wpm: Int = DEFAULT_WPM): ReadingEstimate {
        val c = if (format == NoteFormat.HTML) estimateHtml(content) else estimateMarkdown(content)
        val minutes = if (c.words == 0) 0 else max(1, ceil((c.weightedWords + c.imageSeconds * wpm / 60.0) / wpm).toInt())
        return ReadingEstimate(c.words, minutes)
    }

    private val HTML_SKIP = Regex("<(pre|table|h[1-6])\\b[^>]*>[\\s\\S]*?</\\1\\s*>", I)
    private val MD_FENCE = Regex("(```|~~~)[^\\n]*\\n[\\s\\S]*?\\1")
    private val SKIP_LINE = Regex("^$S*(#|\\||[-*_]{3,}$S*$|Q:|A:)")
    private val SPACES = Regex("$S+")
    private val TRAILING = Regex("[,.;:$SI]+$")

    /** The opening words of a note as plain text (code, headings markup and links removed). */
    fun excerptOf(content: String, format: NoteFormat, max: Int = 160): String {
        val text = if (format == NoteFormat.HTML) {
            Text.htmlToPlainText(content.replace(HTML_SKIP, " "))
        } else {
            markdownText(MD_FENCE.replace(content, " ").split("\n").filter { !SKIP_LINE.containsMatchIn(it) }.joinToString(" "))
        }
        val flat = text.replace(SPACES, " ").let(::jsTrim)
        if (flat.length <= max) return flat
        val cut = flat.substring(0, max)
        return cut.substring(0, max(cut.lastIndexOf(' '), max - 20)).replace(TRAILING, "") + "…"
    }

    /**
     * Folds one measured reading into the running speed. Readings that are too short or implausible
     * (skimming, leaving the phone open) are ignored; each counts for 30% so one odd session can't swing it.
     */
    fun nextWpm(current: Int?, words: Int, seconds: Double): Int? {
        if (words < 80 || seconds < 20) return null
        val measured = words / (seconds / 60)
        if (measured < 60 || measured > 700) return null
        val base = current ?: DEFAULT_WPM
        return (base * 0.7 + measured * 0.3).roundToLong().toInt()
    }
}

private val JS_EDGE_SPACE = Regex("^${Text.JS_SPACE}+|${Text.JS_SPACE}+$")
private val JS_END_SPACE = Regex("${Text.JS_SPACE}+$")

/** JS String.prototype.trim: removes JS white space and line terminators (Kotlin's trim uses a wider set). */
internal fun jsTrim(s: String): String = s.replace(JS_EDGE_SPACE, "")

/** JS String.prototype.trimEnd. */
internal fun jsTrimEnd(s: String): String = s.replace(JS_END_SPACE, "")
