package com.mylearn.tracker.data.db

/**
 * Splits a script of several SQL statements into single statements, since the driver prepares one at a
 * time (expo-sqlite and Node ran whole scripts). Follows the idea of sqlite3_complete(): a `;` ends a
 * statement unless it is inside a string, an identifier or a comment, or inside the BEGIN ... END body
 * of a CREATE TRIGGER. Comments are kept, so SQLite stores each CREATE statement exactly as the desktop
 * does; a part that holds only comments is dropped. Statements come back trimmed, without their `;`.
 */
object SqlScript {
    fun split(script: String): List<String> {
        val statements = mutableListOf<String>()
        val current = StringBuilder()
        // inside CREATE TRIGGER: a `;` ends the statement only right after the word END
        var inTrigger = false
        var lastWord = ""
        val words = mutableListOf<String>() // the first words of the current statement
        var hasCode = false // anything besides comments and blanks

        fun finish() {
            if (hasCode) statements += current.toString().trim()
            current.clear()
            hasCode = false
            inTrigger = false
            lastWord = ""
            words.clear()
        }

        var i = 0
        val n = script.length
        while (i < n) {
            val c = script[i]
            when {
                c == '-' && i + 1 < n && script[i + 1] == '-' -> {
                    // line comment, up to the end of the line
                    val start = i
                    while (i < n && script[i] != '\n') i++
                    current.append(script, start, i)
                }

                c == '/' && i + 1 < n && script[i + 1] == '*' -> {
                    val end = script.indexOf("*/", i + 2)
                    val stop = if (end < 0) n else end + 2
                    current.append(script, i, stop)
                    i = stop
                }

                c == '\'' || c == '"' || c == '`' || c == '[' -> {
                    // quoted text or identifier; '' / "" / `` inside are escaped quotes
                    val close = if (c == '[') ']' else c
                    hasCode = true
                    current.append(c)
                    i++
                    while (i < n) {
                        val d = script[i]
                        current.append(d)
                        i++
                        if (d == close) {
                            if (close != ']' && i < n && script[i] == close) {
                                current.append(script[i])
                                i++
                            } else {
                                break
                            }
                        }
                    }
                    lastWord = ""
                }

                c.isLetterOrDigit() || c == '_' -> {
                    val start = i
                    while (i < n && (script[i].isLetterOrDigit() || script[i] == '_')) i++
                    val word = script.substring(start, i)
                    hasCode = true
                    current.append(word)
                    lastWord = word.uppercase()
                    if (words.size < 3) {
                        words += lastWord
                        // CREATE TRIGGER / CREATE TEMP TRIGGER / CREATE TEMPORARY TRIGGER
                        if (words.first() == "CREATE" && lastWord == "TRIGGER") inTrigger = true
                    }
                }

                c == ';' -> {
                    if (!inTrigger || lastWord == "END") {
                        finish()
                    } else {
                        current.append(c)
                        lastWord = ""
                    }
                    i++
                }

                else -> {
                    current.append(c)
                    if (!c.isWhitespace()) {
                        lastWord = ""
                        hasCode = true
                    }
                    i++
                }
            }
        }
        finish()
        return statements
    }
}
