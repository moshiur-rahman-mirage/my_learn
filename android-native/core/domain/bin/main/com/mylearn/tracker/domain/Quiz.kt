package com.mylearn.tracker.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put

/** One multiple-choice question; [answer] is the index of the right option. */
data class McqQuestion(val text: String, val options: List<String>, val answer: Int, val why: String? = null)

/** One sitting of a memory test: [correct] of [total], at epoch milliseconds [at]. */
data class QuizAttempt(val at: Long, val correct: Int, val total: Int) {
    val percent: Int get() = if (total == 0) 0 else Math.round(correct * 100.0 / total).toInt()
}

/**
 * The memory test of a note: multiple-choice questions written in one cell (the CSV `quiz` column, or a ```quiz block
 * in Markdown). Each question:
 *
 *     Q: What does the CIA triad stand for?
 *     A) Confidentiality, Integrity, Availability
 *     B) Control, Identity, Access
 *     C) ...
 *     Answer: A
 *     Why: one line saying why (optional)
 *
 * Questions are separated by a blank line or just start with the next `Q:`.
 */
object Quiz {
    const val MAX_QUESTIONS = 30
    const val MAX_OPTIONS = 6

    private val QUESTION = Regex("""^\s*(?:Q(?:uestion)?\s*\d*\s*[:.)]|\d+\s*[.)])\s*(.*)$""", RegexOption.IGNORE_CASE)
    private val OPTION = Regex("""^\s*\(?([A-Fa-f])[).:]\s+(.*)$""")
    private val ANSWER = Regex("""^\s*(?:Answer|Ans|Correct(?: answer)?)\s*[:=-]\s*\(?([A-Fa-f])\)?\b.*$""", RegexOption.IGNORE_CASE)
    private val WHY = Regex("""^\s*(?:Why|Explanation|Reason)\s*[:=-]\s*(.*)$""", RegexOption.IGNORE_CASE)

    /** Reads questions from [text]; a question that is not complete (no text, fewer than 2 options, no valid answer) is skipped. */
    fun parse(text: String): List<McqQuestion> {
        val out = mutableListOf<McqQuestion>()
        var q: StringBuilder? = null
        var options = mutableListOf<String>()
        var answer = -1
        var why: StringBuilder? = null
        var inWhy = false

        fun flush() {
            val t = q?.toString()?.trim().orEmpty()
            if (t.isNotEmpty() && options.size in 2..MAX_OPTIONS && answer in options.indices && out.size < MAX_QUESTIONS) {
                out += McqQuestion(t, options.toList(), answer, why?.toString()?.trim()?.takeIf { it.isNotEmpty() })
            }
            q = null
            options = mutableListOf()
            answer = -1
            why = null
            inWhy = false
        }

        for (raw in text.replace("\r\n", "\n").lineSequence()) {
            val line = raw.trimEnd()
            val qm = QUESTION.matchEntire(line)
            val om = OPTION.matchEntire(line)
            val am = ANSWER.matchEntire(line)
            val wm = WHY.matchEntire(line)
            when {
                om != null && q != null && answer < 0 && !inWhy -> options += om.groupValues[2].trim()

                am != null && q != null -> {
                    answer = am.groupValues[1].uppercase()[0] - 'A'
                    inWhy = false
                }

                wm != null && q != null -> {
                    why = StringBuilder(wm.groupValues[1].trim())
                    inWhy = true
                }

                qm != null && (q == null || options.isNotEmpty() || answer >= 0) -> {
                    flush()
                    q = StringBuilder(qm.groupValues[1].trim())
                }

                line.isBlank() -> {}

                inWhy -> why?.append(' ')?.append(line.trim())

                q != null && options.isEmpty() -> q!!.append(' ').append(line.trim())

                else -> {}
            }
        }
        flush()
        return out
    }

    /** The stored form of questions. */
    fun toJson(list: List<McqQuestion>): String = buildJsonArray {
        for (m in list) {
            add(
                buildJsonObject {
                    put("q", m.text)
                    put("o", JsonArray(m.options.map(::JsonPrimitive)))
                    put("a", m.answer)
                    if (m.why != null) put("w", m.why)
                }
            )
        }
    }.toString()

    fun fromJson(text: String?): List<McqQuestion> = try {
        (Json.parseToJsonElement(text ?: return emptyList()) as? JsonArray).orEmpty().mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            val opts = (o["o"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: return@mapNotNull null
            val a = (o["a"] as? JsonPrimitive)?.intOrNull ?: return@mapNotNull null
            val t = (o["q"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
            if (opts.size < 2 || a !in opts.indices) null else McqQuestion(t, opts, a, (o["w"] as? JsonPrimitive)?.contentOrNull)
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun attemptsToJson(list: List<QuizAttempt>): String = buildJsonArray {
        for (a in list) {
            add(
                buildJsonObject {
                    put("at", a.at)
                    put("c", a.correct)
                    put("t", a.total)
                }
            )
        }
    }.toString()

    fun attemptsFromJson(text: String?): List<QuizAttempt> = try {
        (Json.parseToJsonElement(text ?: return emptyList()) as? JsonArray).orEmpty().mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            val at = (o["at"] as? JsonPrimitive)?.content?.toLongOrNull() ?: return@mapNotNull null
            val c = (o["c"] as? JsonPrimitive)?.intOrNull ?: return@mapNotNull null
            val t = (o["t"] as? JsonPrimitive)?.intOrNull ?: return@mapNotNull null
            QuizAttempt(at, c, t)
        }
    } catch (_: Exception) {
        emptyList()
    }

    /** How many [answers] (the chosen option per question; null = not answered) are right. */
    fun score(questions: List<McqQuestion>, answers: List<Int?>): Int = questions.indices.count { answers.getOrNull(it) == questions[it].answer }
}
