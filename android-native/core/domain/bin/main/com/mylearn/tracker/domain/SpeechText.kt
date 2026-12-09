package com.mylearn.tracker.domain

/** A note as text for a voice (mobile/src/domain/speechText.ts). */
object SpeechText {
    /** Android refuses a single speech request over ~4000 characters; stay well below. */
    const val MAX_CHUNK = 1500

    /** JS `\s` without its brackets, for use inside a character class. */
    private val SP = Text.JS_SPACE.substring(1, Text.JS_SPACE.length - 1)
    private const val ANY = "[\\s\\S]"

    private val HTML_CODE = Regex("<(pre|script|style)\\b[^>]*>$ANY*?</\\1[$SP]*>", RegexOption.IGNORE_CASE)
    private val FENCE = Regex("(```|~~~)[^\\n]*\\n$ANY*?\\n?\\1")
    private val DISPLAY_MATH = Regex("\\$\\$$ANY*?\\$\\$")
    private val INLINE_MATH = Regex("\\$[^$\\n]+\\$")
    private val IMAGE = Regex("!\\[[^\\]]*\\]\\([^)]*\\)")
    private val WIKI = Regex("\\[\\[([^\\]|]+)(?:\\|([^\\]]+))?\\]\\]")
    private val LINK = Regex("\\[([^\\]]+)\\]\\([^)]*\\)")
    private val TAG = Regex("<[^>]+>")
    private val TABLE_RULE = Regex("^\\|?[$SP:|-]+\\|?$")
    private val HR = Regex("^[-*_]{3,}$")
    private val TABLE_EDGES = Regex("^\\||\\|$")
    private val HEADING = Regex("^#{1,6}[$SP]+")
    private val QUOTE = Regex("^>[$SP]?")
    private val BULLET = Regex("^([-*+]|\\d+[.)])[$SP]+")
    private val QUESTION = Regex("^Q:[$SP]*", RegexOption.IGNORE_CASE)
    private val ANSWER = Regex("^A:[$SP]*", RegexOption.IGNORE_CASE)
    private val EMPHASIS = Regex("(\\*\\*|__|\\*|_|~~|`)")
    private val SPACES = Regex("[$SP]+")
    private val ENDS_SENTENCE = Regex("[.!?:;,]$")
    private val MANY_BREAKS = Regex("\\n{3,}")

    /** No code, diagrams, formulas or markup; flashcards read as Question / Answer. */
    fun speechText(content: String, format: NoteFormat): String {
        var t = if (format == NoteFormat.HTML) Text.htmlToLines(content.replace(HTML_CODE, " ")) else content
        t = t.replace(FENCE, "\n") // code and mermaid blocks
            .replace(DISPLAY_MATH, " ")
            .replace(INLINE_MATH, " ")
            .replace(IMAGE, " ")
            .replace(WIKI) { m -> m.groups[2]?.value ?: m.groupValues[1] }
            .replace(LINK) { m -> m.groupValues[1] }
            .replace(TAG, " ")
        val lines = mutableListOf<String>()
        for (raw in t.split("\n")) {
            var line = MediaJs.trim(raw)
            if (line.isEmpty()) {
                lines += ""
                continue
            }
            if (TABLE_RULE.matches(line) && '-' in line) continue // table rule
            if (HR.matches(line)) continue
            if (line.startsWith("|")) {
                line = line.replace(TABLE_EDGES, "").split("|").map { MediaJs.trim(it) }.filter { it.isNotEmpty() }.joinToString(", ")
            }
            line = MediaJs.trim(
                line.replaceFirst(HEADING, "")
                    .replaceFirst(QUOTE, "")
                    .replaceFirst(BULLET, "")
                    .replaceFirst(QUESTION, "Question: ")
                    .replaceFirst(ANSWER, "Answer: ")
                    .replace(EMPHASIS, "")
                    .replace(SPACES, " ")
            )
            if (line.isNotEmpty() && !ENDS_SENTENCE.containsMatchIn(line)) line += "."
            lines += line
        }
        return MediaJs.trim(lines.joinToString("\n").replace(MANY_BREAKS, "\n\n"))
    }

    private val PARAGRAPHS = Regex("\\n+")

    /** Sentence ends in Latin, Bengali / Hindi (danda) and CJK text. */
    private val SENTENCE = Regex("[^.!?।॥。！？]+[.!?।॥。！？]*[$SP]*")

    /** Splits text into pieces a speech engine accepts, at paragraph then sentence boundaries. */
    fun speechChunks(text: String, max: Int = MAX_CHUNK): List<String> {
        val out = mutableListOf<String>()
        var cur = ""
        fun push(piece: String) {
            if (cur.isNotEmpty() && cur.length + piece.length + 1 > max) {
                out += cur
                cur = ""
            }
            cur = if (cur.isNotEmpty()) "$cur\n$piece" else piece
        }
        for (para in text.split(PARAGRAPHS).map { MediaJs.trim(it) }.filter { it.isNotEmpty() }) {
            if (para.length <= max) {
                push(para)
                continue
            }
            val sentences = SENTENCE.findAll(para).map { it.value }.toList().ifEmpty { listOf(para) }
            for (s in sentences) {
                // a sentence longer than a piece is cut at its last space before the limit, never inside a word
                var rest = MediaJs.trim(s)
                while (rest.length > max) {
                    val space = rest.lastIndexOf(' ', max)
                    val at = if (space > max / 2.0) space else max
                    push(MediaJs.trim(rest.substring(0, at)))
                    rest = MediaJs.trim(rest.substring(at))
                }
                if (rest.isNotEmpty()) push(rest)
            }
        }
        if (cur.isNotEmpty()) out += cur
        return out
    }
}
