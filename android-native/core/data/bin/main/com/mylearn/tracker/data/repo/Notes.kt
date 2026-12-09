package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.Flashcards
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.NoteFormat
import com.mylearn.tracker.domain.Text

data class Note(val itemId: Long, val content: String?, val format: NoteFormat?, val updatedAt: String?)

data class Backlink(val itemId: Long, val name: String, val type: ItemType)

/** Item notes and what is derived from them: search text, flashcards, [[links]] (mobile/src/data/notes.ts). */
object Notes {
    private val LINK = Regex("\\[\\[([^\\[\\]\\n|]{1,200})(?:\\|[^\\[\\]\\n]{0,200})?\\]\\]")
    const val MAX_LINKS_PER_NOTE = 500
    private val HR_IMG = Regex("<(hr|img)\\b", RegexOption.IGNORE_CASE)
    private val TAGS = Regex("<[^>]*>")
    private val DATA_IMAGE = Regex("\\(data:image/[a-z]+;base64,[A-Za-z0-9+/=]+\\)")

    fun get(db: Db, itemId: Long): Note {
        val n = db.first("SELECT content, format, updated_at FROM item_note WHERE item_id = ?", listOf(itemId))
            ?: return Note(itemId, null, null, null)
        return Note(itemId, n.string("content"), NoteFormat.valueOf(n.string("format")), n.string("updated_at"))
    }

    /** An empty note is deleted rather than stored (NoteService.isEmpty). */
    fun isEmpty(content: String?, format: NoteFormat): Boolean {
        if (content == null || Text.javaIsBlank(content)) return true
        if (format == NoteFormat.MARKDOWN) return false
        if (HR_IMG.containsMatchIn(content)) return false
        return Text.javaIsBlank(content.replace(TAGS, "").replace("&nbsp;", " "))
    }

    /**
     * Saves a note (an empty one deletes it) and re-derives everything that comes from it: the search text,
     * flashcards and [[link]] references, in one transaction (NoteService.save).
     */
    fun save(db: Db, itemId: Long, content: String?, format: NoteFormat = NoteFormat.MARKDOWN): Note = db.transaction {
        db.first("SELECT id FROM learning_item WHERE id = ?", listOf(itemId)) ?: throw NoSuchElementException("Item $itemId not found")
        if (isEmpty(content, format)) {
            db.run("DELETE FROM item_note WHERE item_id = ?", listOf(itemId))
            derive(db, itemId, null, format)
            Note(itemId, null, null, null)
        } else {
            val now = Dates.nowIso()
            val updated = db.run(
                "UPDATE item_note SET content = ?, format = ?, updated_at = ? WHERE item_id = ?",
                listOf(content, format.name, now, itemId)
            )
            if (updated.changes == 0L) {
                db.run(
                    "INSERT INTO item_note (item_id, content, format, updated_at) VALUES (?, ?, ?, ?)",
                    listOf(itemId, content, format.name, now)
                )
            }
            derive(db, itemId, content, format)
            Note(itemId, content, format, now)
        }
    }

    /** Search text, flashcards and [[links]] of one note; a null note clears them. */
    fun derive(db: Db, itemId: Long, content: String?, format: NoteFormat) {
        db.run("UPDATE search_index SET note = ? WHERE rowid = ?", listOf(searchText(content, format), itemId))
        syncCards(db, itemId, content, format)
        db.run("DELETE FROM note_ref WHERE source_item_id = ?", listOf(itemId))
        for (target in linkTargets(content, format)) {
            db.run("INSERT OR IGNORE INTO note_ref (source_item_id, target_name) VALUES (?, ?)", listOf(itemId, target))
        }
    }

    /** The note as plain text for full-text search (SearchIndexer.indexNote). */
    fun searchText(content: String?, format: NoteFormat): String = if (format == NoteFormat.MARKDOWN) {
        if (content == null) "" else Text.javaStrip(Text.collapseJavaSpaces(content.replace(DATA_IMAGE, "()")))
    } else {
        Text.htmlToPlainText(content)
    }

    /** Normalized [[link]] targets of a note, in order, without duplicates (NoteLinks.targets). */
    fun linkTargets(content: String?, format: NoteFormat): List<String> {
        if (content == null || Text.javaIsBlank(content)) return emptyList()
        val found = LinkedHashSet<String>()
        val text = if (format == NoteFormat.HTML) Text.htmlToLines(content) else content
        for (m in LINK.findAll(text)) {
            if (found.size >= MAX_LINKS_PER_NOTE) break
            val name = Text.wikiKey(m.groupValues[1])
            if (name.isNotEmpty()) found += name
        }
        return found.toList()
    }

    /**
     * Cards of a note: new questions get a schedule due today, changed answers keep their schedule (matched by
     * card key), removed questions are deleted (FlashcardService.syncFromNote; flashcards.ts syncCardsFromNote).
     */
    fun syncCards(db: Db, itemId: Long, content: String?, format: NoteFormat): Int {
        val cards = if (content == null) emptyList() else Flashcards.cardsOf(content, format)
        val existing = db.all("SELECT id, card_key FROM flashcard WHERE item_id = ?", listOf(itemId)).associate {
            it.string("card_key") to
                it.long("id")
        }
        val keep = HashSet<String>()
        val now = Dates.nowIso()
        val day = Dates.today()
        cards.forEachIndexed { i, card ->
            keep += card.key
            val id = existing[card.key]
            if (id == null) {
                db.run(
                    """INSERT INTO flashcard (item_id, card_key, question, answer, position, stage, due_on, created_at)
                       VALUES (?, ?, ?, ?, ?, 0, ?, ?)""",
                    listOf(itemId, card.key, card.question, card.answer, i, day, now)
                )
            } else {
                db.run(
                    "UPDATE flashcard SET question = ?, answer = ?, position = ? WHERE id = ?",
                    listOf(card.question, card.answer, i, id)
                )
            }
        }
        for ((key, id) in existing) if (key !in keep) db.run("DELETE FROM flashcard WHERE id = ?", listOf(id))
        return cards.size
    }

    /** Items of the same plan whose notes link to this item, in plan order. */
    fun backlinks(db: Db, itemId: Long): List<Backlink> {
        val item = db.first("SELECT name, plan_id FROM learning_item WHERE id = ?", listOf(itemId)) ?: return emptyList()
        return db.all(
            """SELECT i.id, i.name, i.item_type FROM note_ref r JOIN learning_item i ON i.id = r.source_item_id
               WHERE r.target_name = ? AND i.plan_id = ? AND i.id <> ?
               ORDER BY i.display_order, i.id""",
            listOf(Text.wikiKey(item.string("name")), item.long("plan_id"), itemId)
        ).map { Backlink(it.long("id"), it.string("name"), ItemType.valueOf(it.string("item_type"))) }
    }

    /** Resolves a [[link]] to an item of the same plan by name (ignoring case and spacing). */
    fun resolveLink(db: Db, planId: Long, target: String): Long? {
        val key = Text.wikiKey(target)
        return db.all("SELECT id, name FROM learning_item WHERE plan_id = ? ORDER BY display_order, id", listOf(planId))
            .firstOrNull { Text.wikiKey(it.string("name")) == key }?.long("id")
    }
}
