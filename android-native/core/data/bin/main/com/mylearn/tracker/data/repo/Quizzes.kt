package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.domain.McqQuestion
import com.mylearn.tracker.domain.Quiz
import com.mylearn.tracker.domain.QuizAttempt

/** What a note's memory test looks like from the outside: how many questions, and the last result. */
data class QuizSummary(val questions: Int, val last: QuizAttempt?, val best: QuizAttempt?)

/**
 * Memory tests (MCQs) of notes and the results of taking them. Phone-only, kept in app_meta (`quiz_<item id>` and
 * `quiz_tries_<item id>`): the plan database and the sync are not touched, and a data backup carries them.
 */
object Quizzes {
    private const val QUESTIONS = "quiz_"
    private const val TRIES = "quiz_tries_"
    private const val KEEP_TRIES = 20

    private fun meta(db: Db, key: String): String? =
        db.first("SELECT value FROM app_meta WHERE key = ?", listOf(key))?.stringOrNull("value")

    fun questions(db: Db, itemId: Long): List<McqQuestion> = Quiz.fromJson(meta(db, "$QUESTIONS$itemId"))

    /** Replaces the test of a note; no questions removes it (the earlier results stay). */
    fun save(db: Db, itemId: Long, questions: List<McqQuestion>) {
        if (questions.isEmpty()) {
            db.run("DELETE FROM app_meta WHERE key = ?", listOf("$QUESTIONS$itemId"))
        } else {
            db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf("$QUESTIONS$itemId", Quiz.toJson(questions)))
        }
    }

    fun attempts(db: Db, itemId: Long): List<QuizAttempt> = Quiz.attemptsFromJson(meta(db, "$TRIES$itemId"))

    /** Notes a test was written for, for the "Take the test" offer. */
    fun summary(db: Db, itemId: Long): QuizSummary? {
        val n = questions(db, itemId).size
        if (n == 0) return null
        val tries = attempts(db, itemId)
        return QuizSummary(n, tries.lastOrNull(), tries.maxByOrNull { it.percent })
    }

    /** Saves a finished sitting (the newest 20 are kept). */
    fun record(db: Db, itemId: Long, correct: Int, total: Int, now: Long = System.currentTimeMillis()): QuizAttempt {
        val attempt = QuizAttempt(now, correct, total)
        val all = (attempts(db, itemId) + attempt).takeLast(KEEP_TRIES)
        db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf("$TRIES$itemId", Quiz.attemptsToJson(all)))
        return attempt
    }
}
