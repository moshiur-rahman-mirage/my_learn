package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.db.Row
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.Flashcards
import com.mylearn.tracker.domain.NoteFormat
import kotlin.random.Random
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive

data class DueCard(
    val id: Long,
    val itemId: Long,
    val cardKey: String,
    val itemName: String,
    val planId: Long,
    val planName: String,
    val question: String,
    val answer: String,
    val format: NoteFormat,
    val stage: Int,
    val dueOn: String,
    /** never reviewed yet (set by [Cards.studyBatch]) */
    val isNew: Boolean = false
)

data class FlashcardPlan(
    val id: Long,
    val name: String,
    /** cards reviewed before that are due again today or earlier */
    val due: Int,
    /** cards never reviewed yet */
    val fresh: Int
)

data class CardCounts(val total: Int, val due: Int)

data class CardReview(val stage: Int, val nextDue: String)

/** Flashcard study (mobile/src/data/flashcards.ts); deriving cards from notes is in [Notes.syncCards]. */
object Cards {
    const val BATCH_SIZE = 15
    private const val RETIRED_CARDS_KEY = "retired_flashcards"

    /** Card levels gained before a card was forgotten ("Again"), so lifetime XP never goes down. */
    const val CARD_LEVELS_BANKED_KEY = "card_levels_banked"

    /** Bump when the card parser's output changes (like the backend's NoteIndexes.INDEX_VERSION). */
    const val CARD_INDEX_VERSION = 2
    private const val CARD_INDEX_KEY = "card_index_version"

    private fun retiredKey(itemId: Long, cardKey: String) = "$itemId:$cardKey"

    private fun readRetired(db: Db): MutableList<String> {
        val row = db.first("SELECT value FROM app_meta WHERE key = ?", listOf(RETIRED_CARDS_KEY)) ?: return mutableListOf()
        val value = Json.parseToJsonElement(row.string("value"))
        if (value !is JsonArray ||
            value.any { it !is JsonPrimitive || !it.isString }
        ) {
            throw IllegalStateException("Retired flashcard data is invalid.")
        }
        return value.map { (it as JsonPrimitive).content }.toMutableList()
    }

    private fun Row.notRetired(retired: Set<String>) = retiredKey(long("item_id"), string("card_key")) !in retired

    /**
     * Cards due again today (reviewed before, due today or earlier) in active plans, without the ones set to
     * "don't show again": the number Home shows must match what the Flashcards tab offers.
     */
    fun countDue(db: Db, day: String): Int {
        val rows = db.all(
            """SELECT f.item_id, f.card_key FROM flashcard f JOIN learning_item i ON i.id = f.item_id JOIN learning_plan p ON p.id = i.plan_id
               WHERE p.status = 'ACTIVE' AND f.last_reviewed_at IS NOT NULL AND f.due_on <= ?""",
            listOf(day)
        )
        if (rows.isEmpty()) return 0
        val retired = readRetired(db).toSet()
        return rows.count { it.notRetired(retired) }
    }

    /** Active plans with something to study; the most due cards first, so the slipping queue is the one that opens. */
    fun plans(db: Db): List<FlashcardPlan> {
        val rows = db.all(
            """SELECT p.id, p.name, i.id AS item_id, f.card_key, CASE WHEN f.last_reviewed_at IS NOT NULL THEN 1 ELSE 0 END AS due
               FROM learning_plan p JOIN learning_item i ON i.plan_id = p.id JOIN flashcard f ON f.item_id = i.id
               WHERE p.status = 'ACTIVE' AND (f.last_reviewed_at IS NULL OR f.due_on <= ?)""",
            listOf(Dates.today())
        )
        val retired = readRetired(db).toSet()
        val plans = LinkedHashMap<Long, FlashcardPlan>()
        for (r in rows) {
            if (!r.notRetired(retired)) continue
            val p = plans[r.long("id")] ?: FlashcardPlan(r.long("id"), r.string("name"), 0, 0)
            plans[p.id] = if (r.bool("due")) p.copy(due = p.due + 1) else p.copy(fresh = p.fresh + 1)
        }
        return plans.values.sortedWith(compareByDescending<FlashcardPlan> { it.due }.thenBy { it.name.lowercase() })
    }

    /** Re-derives every note's cards once after the card parser changed; schedules are kept. Returns whether it ran. */
    fun reindexIfStale(db: Db): Boolean {
        val row = db.first("SELECT value FROM app_meta WHERE key = ?", listOf(CARD_INDEX_KEY))
        if (row != null && (row.string("value").toIntOrNull() ?: 0) >= CARD_INDEX_VERSION) return false
        db.transaction {
            for (n in db.all("SELECT item_id, content, format FROM item_note")) {
                Notes.syncCards(db, n.long("item_id"), n.stringOrNull("content"), NoteFormat.valueOf(n.string("format")))
            }
            db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf(CARD_INDEX_KEY, CARD_INDEX_VERSION.toString()))
        }
        return true
    }

    private const val CARD_COLUMNS = """f.id, f.item_id, f.card_key, f.question, f.answer, f.stage, f.due_on,
        i.name AS item_name, i.plan_id, p.name AS plan_name, COALESCE(n.format, 'MARKDOWN') AS format"""
    private const val CARD_JOINS = """FROM flashcard f JOIN learning_item i ON i.id = f.item_id JOIN learning_plan p ON p.id = i.plan_id
        LEFT JOIN item_note n ON n.item_id = f.item_id"""

    private fun toCard(r: Row, isNew: Boolean = false) = DueCard(
        r.long("id"), r.long("item_id"), r.string("card_key"), r.string("item_name"), r.long("plan_id"), r.string("plan_name"),
        r.string("question"), r.string("answer"), NoteFormat.valueOf(r.string("format")), r.int("stage"), r.string("due_on"), isNew
    )

    /** Cards due today or earlier in active plans (optionally one plan), in study order. */
    fun due(db: Db, planId: Long? = null): List<DueCard> {
        val rows = db.all(
            """SELECT $CARD_COLUMNS $CARD_JOINS
               WHERE p.status = 'ACTIVE' AND f.due_on <= ? AND (? IS NULL OR i.plan_id = ?)
               ORDER BY f.due_on, i.plan_id, i.display_order, f.item_id, f.position""",
            listOf(Dates.today(), planId, planId)
        )
        val retired = readRetired(db).toSet()
        return rows.filter { it.notRetired(retired) }.map { toCard(it) }
    }

    /**
     * One study batch from an active plan: cards due again first (most overdue first), any room left filled with a
     * random pick of never-reviewed cards. Spaced repetition only works if seen cards come back when due.
     */
    fun studyBatch(db: Db, planId: Long, size: Int = BATCH_SIZE, random: Random = Random.Default): List<DueCard> {
        val rows = db.all(
            """SELECT $CARD_COLUMNS, CASE WHEN f.last_reviewed_at IS NOT NULL THEN 1 ELSE 0 END AS reviewed $CARD_JOINS
               WHERE p.status = 'ACTIVE' AND i.plan_id = ? AND (f.last_reviewed_at IS NULL OR f.due_on <= ?)""",
            listOf(planId, Dates.today())
        )
        val retired = readRetired(db).toSet()
        val live = rows.filter { it.notRetired(retired) }
        // due cards: most overdue first, shuffled within a day so the order doesn't become a cue
        val due = live.filter { it.bool("reviewed") }.shuffled(random).sortedBy { it.string("due_on") }
        val fresh = live.filter { !it.bool("reviewed") }.shuffled(random)
        return (due + fresh).take(size).map { toCard(it, !it.bool("reviewed")) }
    }

    /** Permanently excludes this note-derived card from the review queue on this phone. */
    fun retire(db: Db, cardId: Long) {
        db.transaction {
            val card =
                db.first("SELECT item_id, card_key FROM flashcard WHERE id = ?", listOf(cardId))
                    ?: throw NoSuchElementException("Flashcard $cardId not found")
            val retired = readRetired(db)
            val key = retiredKey(card.long("item_id"), card.string("card_key"))
            if (key !in retired) retired += key
            db.run(
                "INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)",
                listOf(RETIRED_CARDS_KEY, JsonArray(retired.map(::JsonPrimitive)).toString())
            )
        }
    }

    fun counts(db: Db, planId: Long): CardCounts {
        val r = db.first(
            """SELECT COUNT(*) AS total, COALESCE(SUM(CASE WHEN f.due_on <= ? THEN 1 ELSE 0 END), 0) AS due
               FROM flashcard f JOIN learning_item i ON i.id = f.item_id WHERE i.plan_id = ?""",
            listOf(Dates.today(), planId)
        )
        return CardCounts(r?.int("total") ?: 0, r?.int("due") ?: 0)
    }

    /**
     * Remembered: the card comes back after the next interval (1, 3, 7, 14, 30, 60, 120 days, then every 120).
     * Forgot: back to stage 0 and due again today (FlashcardService.review).
     */
    fun review(db: Db, cardId: Long, remembered: Boolean): CardReview = db.transaction {
        val row =
            db.first("SELECT stage FROM flashcard WHERE id = ?", listOf(cardId))
                ?: throw NoSuchElementException("Flashcard $cardId not found")
        val stage = row.int("stage")
        val next = if (remembered) stage + 1 else 0
        // levels earned stay earned: forgetting a card resets its schedule, not the XP it gave
        if (!remembered && stage > 0) {
            db.run(
                """INSERT INTO app_meta (key, value) VALUES ('$CARD_LEVELS_BANKED_KEY', ?)
                   ON CONFLICT(key) DO UPDATE SET value = CAST(value AS INTEGER) + excluded.value""",
                listOf(stage.toString())
            )
        }
        val iv = Flashcards.CARD_INTERVALS
        val due = if (remembered) Dates.addDays(Dates.today(), iv[minOf(stage, iv.size - 1)]) else Dates.today()
        db.run("UPDATE flashcard SET stage = ?, due_on = ?, last_reviewed_at = ? WHERE id = ?", listOf(next, due, Dates.nowIso(), cardId))
        db.first("SELECT i.plan_id FROM flashcard f JOIN learning_item i ON i.id = f.item_id WHERE f.id = ?", listOf(cardId))
            ?.let { Plans.markStudied(db, it.long("plan_id")) }
        CardReview(next, due)
    }
}
