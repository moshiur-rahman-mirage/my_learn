package com.mylearn.tracker.domain

/**
 * Text helpers that behave exactly like the desktop's Java (mobile/src/domain/text.ts). The TS had to
 * emulate Java; here they are Java, but Kotlin's own helpers differ (Char.isWhitespace also counts
 * Unicode space separators, String.trim() trims everything <= ' '), so the Java ones are named.
 * Flashcard keys and [[link]] targets must come out byte-for-byte the same on both devices.
 */
object Text {
    /** Java regex `\s` (ASCII only). */
    const val JS = "[ \\t\\n\\x0B\\f\\r]"

    /** Java regex `.` (without DOTALL). */
    const val JDOT = "[^\\n\\r\\u0085\\u2028\\u2029]"

    /** JavaScript's `\s` (Unicode white space), for ports of JS regexes that used it. */
    const val JS_SPACE = "[\\t\\n\\x0B\\f\\r \\u00a0\\u1680\\u2000-\\u200a\\u2028\\u2029\\u202f\\u205f\\u3000\\ufeff]"

    fun isJavaWhitespace(ch: Char): Boolean = Character.isWhitespace(ch)

    /** Java String.strip() (written out: String.strip() only exists on Android 13+). */
    fun javaStrip(s: String): String {
        var start = 0
        var end = s.length
        while (start < end && Character.isWhitespace(s[start])) start++
        while (end > start && Character.isWhitespace(s[end - 1])) end--
        return s.substring(start, end)
    }

    /** Java String.isBlank(). */
    fun javaIsBlank(s: String): Boolean = javaStrip(s).isEmpty()

    private val SPACES = Regex("$JS+")

    /** Java `s.replaceAll("\\s+", " ")`. */
    fun collapseJavaSpaces(s: String): String = s.replace(SPACES, " ")

    // --- HTML notes -> text (backend common/HtmlText) ---------------------------------------------

    private val TAG = Regex("<[^>]*>")
    private val NUMERIC_ENTITY = Regex("&#(x?)([0-9a-fA-F]+);")
    private val BLOCK_END = Regex("<br[ \\t\\n\\x0B\\f\\r]*/?>|</(p|div|li|h[1-6]|pre|blockquote|tr)>", RegexOption.IGNORE_CASE)
    private val HEX_LETTER = Regex("[a-fA-F]")

    private fun decode(text: String): String = text
        .replace(NUMERIC_ENTITY) { m ->
            val x = m.groupValues[1]
            val digits = m.groupValues[2]
            // Java parses hex digits after "&#" without "x" as decimal, and fails (-> space) on letters
            val code = if (x == "" && HEX_LETTER.containsMatchIn(digits)) null else digits.toLongOrNull(if (x == "") 10 else 16)
            if (code != null && code in 0..0x10ffff) String(Character.toChars(code.toInt())) else " "
        }
        .replace("&nbsp;", " ")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")

    /** Plain text of an HTML note, for searching (HtmlText.toPlainText). */
    fun htmlToPlainText(html: String?): String {
        if (html.isNullOrEmpty()) return ""
        return javaStrip(collapseJavaSpaces(decode(html.replace(TAG, " "))))
    }

    private val LINE_END_SPACE = Regex("[ \\t\\x0B\\f\\r]+\\n")
    private val MANY_NEWLINES = Regex("\\n{3,}")

    /**
     * Plain text keeping the note's line structure: one line per paragraph, list item or heading, blank
     * lines between blocks (HtmlText.toLines; used for flashcards and [[links]]).
     */
    fun htmlToLines(html: String?): String {
        if (html.isNullOrEmpty()) return ""
        val marked = html.replace(BLOCK_END) { m -> if (m.value.lowercase().startsWith("<br")) "\n" else "\n\n" }
        val text = decode(marked.replace(TAG, ""))
        return javaStrip(text.replace(LINE_END_SPACE, "\n").replace(MANY_NEWLINES, "\n\n"))
    }

    /** How [[links]] are matched to item names: trimmed, single spaces, lower case (NoteLinks.normalize). */
    fun wikiKey(name: String?): String = if (name == null) "" else collapseJavaSpaces(javaStrip(name)).lowercase(java.util.Locale.ROOT)
}
