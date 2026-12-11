package com.mylearn.tracker.domain

/**
 * Turns a Markdown outline (what an AI assistant writes) into the CSV the importer reads:
 * headings become modules and topics by depth, list items become topics under their heading (nested by indent),
 * `- [x]` marks a topic done, and the text under a heading or list item becomes its note.
 */
object MarkdownPlan {
    private val HEADING = Regex("""^\s{0,3}(#{1,6})\s+(.+?)\s*#*\s*$""")
    private val BULLET = Regex("""^(\s*)(?:[-*+]|\d+[.)])\s+(.*)$""")
    private val TASK = Regex("""^\[([ xX])]\s+(.*)$""")
    private val QUIZ_OPEN = Regex("""^\s*(?:```|~~~)\s*quiz\s*$""", RegexOption.IGNORE_CASE)
    private val FENCE = Regex("""^\s*(```|~~~)""")

    private class Row(val level: Int, val name: String, var done: Boolean = false) {
        val content = StringBuilder()
        val quiz = StringBuilder()
    }

    /** True when [text] reads as an outline: at least two headings, or a heading with two list items. */
    fun looksLike(text: String): Boolean {
        var headings = 0
        var bullets = 0
        var fenced = false
        for (line in text.lineSequence()) {
            if (FENCE.containsMatchIn(line)) fenced = !fenced
            if (fenced) continue
            if (HEADING.matches(line)) {
                headings++
            } else if (BULLET.matches(line)) {
                bullets++
            }
        }
        return headings >= 2 || (headings >= 1 && bullets >= 2)
    }

    fun toCsv(markdown: String): String {
        val rows = mutableListOf<Row>()
        val headStack = ArrayList<Int>() // raw heading depths of the open headings
        var headLevel = 0
        val bulletIndents = ArrayList<Int>()
        var current: Row? = null
        var fenced = false
        var quizBlock = false
        for (raw in markdown.replace("\r\n", "\n").lineSequence()) {
            // a ```quiz block under a heading or list item is that item's memory test, not part of its note
            if (quizBlock) {
                if (FENCE.containsMatchIn(raw)) {
                    quizBlock = false
                    fenced = false
                } else {
                    current?.quiz?.append(raw)?.append('\n')
                }
                continue
            }
            if (!fenced && QUIZ_OPEN.matches(raw)) {
                quizBlock = true
                fenced = true
                continue
            }
            if (FENCE.containsMatchIn(raw)) fenced = !fenced
            val heading = if (fenced) null else HEADING.matchEntire(raw)
            val bullet = if (fenced || heading != null) null else BULLET.matchEntire(raw)
            when {
                heading != null -> {
                    val depth = heading.groupValues[1].length
                    while (headStack.isNotEmpty() && headStack.last() >= depth) headStack.removeAt(headStack.size - 1)
                    headStack.add(depth)
                    headLevel = headStack.size
                    bulletIndents.clear()
                    current = Row(headLevel, clean(heading.groupValues[2])).also(rows::add)
                }

                bullet != null -> {
                    val indent = bullet.groupValues[1].replace("\t", "    ").length
                    while (bulletIndents.isNotEmpty() && bulletIndents.last() >= indent) bulletIndents.removeAt(bulletIndents.size - 1)
                    bulletIndents.add(indent)
                    var text = bullet.groupValues[2].trim()
                    var done = false
                    TASK.matchEntire(text)?.let {
                        done = it.groupValues[1] != " "
                        text = it.groupValues[2]
                    }
                    current = Row(headLevel + bulletIndents.size, clean(text), done).also(rows::add)
                }

                else -> {
                    val row = current
                    if (row != null && (raw.isNotBlank() || row.content.isNotEmpty())) {
                        if (row.content.isNotEmpty()) row.content.append('\n')
                        row.content.append(raw.trimEnd())
                    }
                }
            }
        }
        val out = StringBuilder("level,type,name,completed,content,quiz\n")
        for (r in rows) {
            if (r.name.isEmpty()) continue
            out.append(r.level).append(",,").append(cell(r.name)).append(',').append(if (r.done) "TRUE" else "").append(',')
                .append(cell(r.content.toString().trim())).append(',').append(cell(r.quiz.toString().trim())).append('\n')
        }
        return out.toString()
    }

    /** Plain title text: markdown emphasis and code marks removed. */
    private fun clean(s: String) = s.replace(Regex("[*_`]+"), "").trim()

    private fun cell(s: String) = if (s.any { it == ',' || it == '"' || it == '\n' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
}
