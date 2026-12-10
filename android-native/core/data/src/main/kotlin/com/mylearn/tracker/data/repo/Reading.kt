package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.Flashcards
import com.mylearn.tracker.domain.Highlights
import com.mylearn.tracker.domain.HlColor
import com.mylearn.tracker.domain.ImportParser
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.NoteFormat
import com.mylearn.tracker.domain.NoteHighlight
import com.mylearn.tracker.domain.ShortRead
import com.mylearn.tracker.domain.Trees
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Quick-add flashcards from selected text (mobile/src/data/quickCards.ts). A card is two lines of the item's
 * own note ("Q: …" and "A: …"), exactly as if typed, so the note-to-card sync, the desktop and the review
 * screen all pick it up with no new storage.
 */
object QuickCards {
    const val PLAN_NAME = "Quick cards"
    private val WS = Regex("\\s+")
    private val FENCE = Regex("^\\s*(```|~~~)", RegexOption.MULTILINE)

    private fun oneLine(s: String) = s.replace(WS, " ").trim()

    private fun escapeHtml(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    /** The text appended to a note for one card (Markdown or HTML note). */
    fun cardBlock(question: String, answer: String, format: NoteFormat): String = if (format ==
        NoteFormat.HTML
    ) {
        "<p>Q: ${escapeHtml(question)}</p><p>A: ${escapeHtml(answer)}</p>"
    } else {
        "\n\nQ: $question\nA: $answer\n"
    }

    /** Adds a flashcard to an item's note. Returns how many cards the note has now. */
    fun add(db: Db, itemId: Long, rawQuestion: String, rawAnswer: String): Int {
        val question = oneLine(rawQuestion).take(Flashcards.MAX_QUESTION)
        val answer = oneLine(rawAnswer).take(Flashcards.MAX_ANSWER)
        if (question.isEmpty()) throw RuleError("Type the question for the card")
        if (answer.isEmpty()) throw RuleError("The answer is empty")
        return db.transaction {
            db.first("SELECT 1 FROM learning_item WHERE id = ?", listOf(itemId)) ?: throw RuleError("That note no longer exists")
            val note = Notes.get(db, itemId)
            val format = note.format ?: NoteFormat.MARKDOWN
            val old = note.content ?: ""
            val before = Flashcards.cardsOf(old, format).size
            if (before >= Flashcards.MAX_CARDS) throw RuleError("A note can hold up to ${Flashcards.MAX_CARDS} cards")
            // a note that ends inside an unclosed ``` code block would swallow the card: close the block first
            val fences = if (format == NoteFormat.MARKDOWN) FENCE.findAll(old).count() else 0
            val next = old + (if (fences % 2 == 1) "\n```" else "") + cardBlock(question, answer, format)
            if (next.length > ImportParser.MAX_NOTE_LENGTH) throw RuleError("This note is too long to add another card")
            val after = Flashcards.cardsOf(next, format).size
            if (after <= before) throw RuleError("You already have a card with that question")
            Notes.save(db, itemId, next, format)
            after
        }
    }

    /** The topic that holds quick cards made from a book (plan "Quick cards", one topic per book title). */
    fun ensureBookItem(db: Db, bookTitle: String): Long {
        val name = oneLine(bookTitle).take(200).ifEmpty { "Book" }
        return db.transaction {
            val planId = db.first("SELECT id FROM learning_plan WHERE name = ? COLLATE NOCASE", listOf(PLAN_NAME))?.long("id")
                ?: Structure.createPlan(db, PlanInput(PLAN_NAME, "Flashcards made from selected text in books and articles."))
            db.first(
                "SELECT id FROM learning_item WHERE plan_id = ? AND parent_id IS NULL AND item_type = 'TOPIC' AND name = ? COLLATE NOCASE",
                listOf(planId, name)
            )?.long("id") ?: Structure.createItem(db, planId, ItemInput(name, ItemType.TOPIC), null)
        }
    }

    /** Adds a flashcard made from a book's selected text. */
    fun addBookCard(db: Db, bookTitle: String, question: String, answer: String): Int =
        add(db, ensureBookItem(db, bookTitle), question, answer)
}

data class NewHighlight(
    val text: String,
    val before: String = "",
    val after: String = "",
    val color: HlColor? = null,
    /** null = leave the note as it is when recolouring; use [clearNote] to remove it */
    val note: String? = null,
    val clearNote: Boolean = false
)

data class HighlightCount(val itemId: Long, val name: String, val count: Int)

/**
 * Highlights and notes on a note or saved article (mobile/src/data/highlights.ts). Kept on this phone only
 * (app_meta, one row per item), like reading position: the plan database and the sync are not touched.
 */
object NoteHighlights {
    private const val PREFIX = "highlights:"

    private fun key(itemId: Long) = "$PREFIX$itemId"

    private fun parse(value: String): List<NoteHighlight> = try {
        Highlights.clean(Json.parseToJsonElement(value))
    } catch (_: Exception) {
        emptyList()
    }

    fun list(db: Db, itemId: Long): List<NoteHighlight> =
        db.first("SELECT value FROM app_meta WHERE key = ?", listOf(key(itemId)))?.let { parse(it.string("value")) } ?: emptyList()

    /** The stored JSON, with the field names the React Native app wrote. */
    fun toJson(list: List<NoteHighlight>): String = JsonArray(
        list.map {
            buildJsonObject {
                put("id", it.id)
                put("text", it.text)
                put("before", it.before)
                put("after", it.after)
                put("color", it.color.wire)
                put("note", it.note?.let(::JsonPrimitive) ?: JsonNull)
                put("createdAt", it.createdAt)
            }
        }
    ).toString()

    private fun store(db: Db, itemId: Long, list: List<NoteHighlight>) {
        if (list.isEmpty()) {
            db.run("DELETE FROM app_meta WHERE key = ?", listOf(key(itemId)))
        } else {
            db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf(key(itemId), toJson(list)))
        }
    }

    private fun cleanNote(n: String?) = (n ?: "").trim().take(Highlights.MAX_HL_NOTE).ifEmpty { null }

    /** Adds a highlight; selecting the very same text again recolours that highlight instead of duplicating it. */
    fun add(db: Db, itemId: Long, input: NewHighlight): NoteHighlight {
        val text = input.text.take(Highlights.MAX_HL_TEXT)
        if (text.isBlank()) throw RuleError("Select some text first")
        return db.transaction {
            db.first("SELECT 1 FROM learning_item WHERE id = ?", listOf(itemId)) ?: throw RuleError("That note no longer exists")
            val list = list(db, itemId).toMutableList()
            val before = input.before.takeLast(Highlights.MAX_HL_CONTEXT)
            val after = input.after.take(Highlights.MAX_HL_CONTEXT)
            val color = input.color ?: HlColor.YELLOW
            val i = list.indexOfFirst { it.text == text && it.before == before && it.after == after }
            if (i >= 0) {
                val same = list[i].copy(color = color).let {
                    if (input.note != null ||
                        input.clearNote
                    ) {
                        it.copy(note = cleanNote(input.note))
                    } else {
                        it
                    }
                }
                list[i] = same
                store(db, itemId, list)
                return@transaction same
            }
            if (list.size >= Highlights.MAX_HL_PER_ITEM) throw RuleError("A note can hold up to ${Highlights.MAX_HL_PER_ITEM} highlights")
            val h = NoteHighlight(Highlights.newId(), text, before, after, color, cleanNote(input.note), Dates.nowIso())
            store(db, itemId, list + h)
            h
        }
    }

    fun update(
        db: Db,
        itemId: Long,
        id: String,
        color: HlColor? = null,
        note: String? = null,
        setNote: Boolean = false
    ): List<NoteHighlight> = db.transaction {
        val list = list(db, itemId).toMutableList()
        val i = list.indexOfFirst { it.id == id }
        if (i < 0) throw RuleError("That highlight no longer exists")
        var h = list[i]
        if (color != null) h = h.copy(color = color)
        if (setNote) h = h.copy(note = cleanNote(note))
        list[i] = h
        store(db, itemId, list)
        list
    }

    fun delete(db: Db, itemId: Long, id: String): List<NoteHighlight> = db.transaction {
        val list = list(db, itemId).filter { it.id != id }
        store(db, itemId, list)
        list
    }

    /** Removes every highlight of an item (when the item is deleted). */
    fun clear(db: Db, itemId: Long) {
        db.run("DELETE FROM app_meta WHERE key = ?", listOf(key(itemId)))
    }

    /** How many highlights each still-existing item has, by item name. */
    fun counts(db: Db): List<HighlightCount> = db.all(
        """SELECT m.key, m.value, i.name FROM app_meta m JOIN learning_item i ON ('$PREFIX' || i.id) = m.key
           WHERE m.key LIKE '$PREFIX%' ORDER BY lower(i.name)"""
    ).mapNotNull {
        val n = parse(it.string("value")).size
        if (n > 0) HighlightCount(it.string("key").removePrefix(PREFIX).toLong(), it.string("name"), n) else null
    }
}

/** Neighbours in reading order: the plan's items that have notes, depth-first (roadmap order). */
data class ReadingNav(val prevId: Long?, val nextId: Long?, val index: Int, val count: Int)

data class LastRead(val id: Long, val name: String, val planName: String, val hasNote: Boolean, val progress: Double, val minutes: Int)

data class Peek(
    val id: Long,
    val name: String,
    val planName: String,
    val path: List<String>,
    val excerpt: String?,
    val minutes: Int,
    val completed: Boolean
)

/** Reading notes: order, last read, progress, peeks, reading speed (mobile/src/data/reading.ts, readingSpeed.ts). */
object Reading {
    private const val PROGRESS_PREFIX = "read_progress_"
    private const val WPM_KEY = "reading_wpm"

    fun nav(db: Db, itemId: Long): ReadingNav? {
        val planId = db.first("SELECT plan_id FROM learning_item WHERE id = ?", listOf(itemId))?.long("plan_id") ?: return null
        val withNotes = db.all(
            "SELECT n.item_id FROM item_note n JOIN learning_item i ON i.id = n.item_id WHERE i.plan_id = ?",
            listOf(planId)
        )
            .map { it.long("item_id") }.toSet()
        val order = Trees.walk(Trees.build(Items.planItems(db, planId))).map { it.id }.filter { it in withNotes }.toList()
        val i = order.indexOf(itemId)
        if (i < 0) return ReadingNav(null, order.firstOrNull(), 0, order.size)
        return ReadingNav(order.getOrNull(i - 1), order.getOrNull(i + 1), i + 1, order.size)
    }

    /** The topic last opened in the reader (for "Continue reading" on Home). Local only. */
    fun remember(db: Db, itemId: Long) {
        db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES ('last_read_item', ?)", listOf(itemId.toString()))
        db.first("SELECT plan_id FROM learning_item WHERE id = ?", listOf(itemId))?.let { Plans.markStudied(db, it.long("plan_id")) }
    }

    fun lastItem(db: Db): Long? {
        val id = db.first("SELECT value FROM app_meta WHERE key = 'last_read_item'")?.string("value")?.toLongOrNull() ?: return null
        return if (db.first("SELECT 1 FROM learning_item WHERE id = ?", listOf(id)) != null) id else null
    }

    /** How far through the note you got (0..1), or null when never opened. */
    fun progress(db: Db, itemId: Long): Double? =
        db.first("SELECT value FROM app_meta WHERE key = ?", listOf("$PROGRESS_PREFIX$itemId"))?.string("value")?.toDoubleOrNull()

    /** How far through a note you scrolled (0..1), kept per note on this phone. */
    fun saveProgress(db: Db, itemId: Long, fraction: Double) {
        db.run(
            "INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)",
            listOf("$PROGRESS_PREFIX$itemId", "%.3f".format(java.util.Locale.ROOT, fraction.coerceIn(0.0, 1.0)))
        )
    }

    /** What Home needs about the last opened topic (a light read, unlike ItemDetail). */
    fun lastSummary(db: Db): LastRead? {
        val r = db.first(
            """SELECT i.id, i.name, p.name AS plan_name, n.content, n.format, prog.value AS progress
               FROM app_meta m
               JOIN learning_item i ON i.id = CAST(m.value AS INTEGER)
               JOIN learning_plan p ON p.id = i.plan_id
               LEFT JOIN item_note n ON n.item_id = i.id
               LEFT JOIN app_meta prog ON prog.key = ('$PROGRESS_PREFIX' || i.id)
               WHERE m.key = 'last_read_item'"""
        ) ?: return null
        val content = r.stringOrNull("content")
        val format = r.stringOrNull("format")?.let { NoteFormat.valueOf(it) }
        val minutes = if (!content.isNullOrEmpty() && format != null) ShortRead.estimateReadingTime(content, format, wpm(db)).minutes else 0
        val progress = r.stringOrNull("progress")?.toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0
        return LastRead(r.long("id"), r.string("name"), r.string("plan_name"), !content.isNullOrEmpty(), progress, minutes)
    }

    /** A short preview of a linked topic, for the reader's [[link]] peek. */
    fun peek(db: Db, itemId: Long): Peek? {
        val r = db.first(
            """SELECT i.id, i.name, p.name AS plan_name, i.is_completed, n.content, n.format
               FROM learning_item i JOIN learning_plan p ON p.id = i.plan_id LEFT JOIN item_note n ON n.item_id = i.id
               WHERE i.id = ?""",
            listOf(itemId)
        ) ?: return null
        val content = r.stringOrNull("content")?.ifEmpty { null }
        val format = r.stringOrNull("format")?.let { NoteFormat.valueOf(it) }
        val hasNote = content != null && format != null
        return Peek(
            r.long("id"),
            r.string("name"),
            r.string("plan_name"),
            Items.ancestorNames(db, itemId),
            if (hasNote) ShortRead.excerptOf(content!!, format!!, 360) else null,
            if (hasNote) ShortRead.estimateReadingTime(content!!, format!!, wpm(db)).minutes else 0,
            r.long("is_completed") == 1L
        )
    }

    /** Your measured reading speed in words per minute (180 until measured). Local to this phone. */
    fun wpm(db: Db): Int = db.first("SELECT value FROM app_meta WHERE key = ?", listOf(WPM_KEY))?.string("value")?.toDoubleOrNull()
        ?.takeIf { it.isFinite() && it > 0 }?.toInt() ?: ShortRead.DEFAULT_WPM

    /** Forgets the learned speed; it is measured again from the default. */
    fun resetWpm(db: Db) {
        db.run("DELETE FROM app_meta WHERE key = ?", listOf(WPM_KEY))
    }

    /** Records a note read start to finish; returns the new speed, or null if the reading didn't count. */
    fun recordReading(db: Db, words: Int, seconds: Double): Int? {
        val current = db.first("SELECT value FROM app_meta WHERE key = ?", listOf(WPM_KEY))?.string("value")?.toDoubleOrNull()?.toInt()
        val next = ShortRead.nextWpm(current, words, seconds) ?: return null
        db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf(WPM_KEY, next.toString()))
        return next
    }
}
