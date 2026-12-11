package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.NoteFormat
import com.mylearn.tracker.domain.Priority
import com.mylearn.tracker.domain.SearchText
import com.mylearn.tracker.domain.ShortRead
import com.mylearn.tracker.domain.article.ArticleKind
import com.mylearn.tracker.domain.article.ArticleLimits
import com.mylearn.tracker.domain.article.ArticleNote
import com.mylearn.tracker.domain.article.ArticleQueue
import com.mylearn.tracker.domain.article.EnqueueResult
import com.mylearn.tracker.domain.article.NoteParts
import com.mylearn.tracker.domain.article.QueueEntry
import com.mylearn.tracker.domain.article.Urls
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.put

data class SaveInput(
    val title: String,
    val url: String,
    val body: String,
    val byline: String? = null,
    val siteName: String? = null,
    val leadImage: String? = null,
    val kind: ArticleKind = ArticleKind.ARTICLE,
    val allowDuplicate: Boolean = false,
    /** the folder to file it in (null = Unsorted) */
    val folderId: Long? = null
)

data class SavedIds(val itemId: Long, val planId: Long)

data class ExistingArticle(val itemId: Long, val name: String)

data class SavedFlags(val favourites: List<Long>, val archived: List<Long>)

data class SavedFolder(val id: Long, val name: String, val count: Int)

data class SavedCounts(
    val folders: List<SavedFolder>,
    val unsorted: Int,
    /** articles that are not archived */
    val total: Int,
    val favourites: Int,
    val archived: Int
)

data class SavedArticleRow(
    val id: Long,
    val name: String,
    val description: String?,
    val folderId: Long?,
    val done: Boolean,
    val favourite: Boolean,
    val archived: Boolean,
    /** an older copy of a page that was saved again later */
    val duplicate: Boolean = false,
    /** search results: where the words were found */
    val snippet: List<SearchText.Segment>? = null,
    /** chosen for the morning alarm's reading */
    val morning: Boolean = false
)

/** Which articles a list shows. */
sealed interface ArticleScope {
    data class Folder(val id: Long) : ArticleScope

    data object Unsorted : ArticleScope

    data object All : ArticleScope

    data object Favourites : ArticleScope

    data object Archive : ArticleScope
}

/**
 * Saved articles (mobile/src/data/savedArticles.ts) live in an ordinary plan, so they get everything topics get:
 * ticking done (XP), the reader, search, flashcards. One TOPIC per article with its Markdown note and source link;
 * folders are top-level MODULEs. Favourites and the archive are phone-only flags in app_meta.
 */
object SavedArticles {
    const val PLAN_NAME = Stats.SAVED_PLAN_NAME
    private const val PLAN_KEY = "saved_articles_plan"
    private const val FLAGS_KEY = "saved_articles_flags"
    private const val LAST_FOLDER_KEY = "saved_articles_last_folder"
    const val MAX_FOLDER_NAME = 80

    /** The plan's id; created on first use. Found again by its remembered key, else by name (names are unique). */
    fun ensurePlan(db: Db): Long {
        db.first("SELECT value FROM app_meta WHERE key = ?", listOf(PLAN_KEY))?.let { remembered ->
            db.first("SELECT id FROM learning_plan WHERE external_id = ?", listOf(remembered.string("value")))?.let { return it.long("id") }
        }
        var plan = db.first("SELECT id, external_id FROM learning_plan WHERE name = ? COLLATE NOCASE", listOf(PLAN_NAME))
        if (plan == null) {
            val id = Structure.createPlan(
                db,
                PlanInput(PLAN_NAME, "Web articles saved from the Share menu. Readable offline."),
                internal = true
            )
            plan = db.first("SELECT id, external_id FROM learning_plan WHERE id = ?", listOf(id))!!
        }
        plan.stringOrNull("external_id")?.takeIf { it.isNotEmpty() }?.let {
            db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf(PLAN_KEY, it))
        }
        return plan.long("id")
    }

    private fun planId(db: Db): Long? =
        db.first("SELECT id FROM learning_plan WHERE name = ? COLLATE NOCASE", listOf(PLAN_NAME))?.long("id")

    /** The saved article with this link (same page by canonical address), if any. */
    fun find(db: Db, url: String): ExistingArticle? {
        val planId = planId(db) ?: return null
        val key = Urls.canonical(url)
        return db.all(
            "SELECT i.id, i.name, l.url FROM item_link l JOIN learning_item i ON i.id = l.item_id WHERE i.plan_id = ?",
            listOf(planId)
        )
            .firstOrNull { Urls.canonical(it.string("url")) == key }
            ?.let { ExistingArticle(it.long("id"), it.string("name")) }
    }

    /** Adds the article as a topic of the Saved articles plan with its note and source link. One transaction. */
    fun save(db: Db, input: SaveInput): SavedIds {
        val title = Urls.cleanTitle(input.title, ArticleLimits.MAX_TITLE_CHARS).ifEmpty {
            Urls.hostOf(input.url)
        }.ifEmpty { "Saved article" }
        return db.transaction {
            if (!input.allowDuplicate) find(db, input.url)?.let { throw RuleError("Already saved as '${it.name}'") }
            val planId = ensurePlan(db)
            val day = Dates.today()
            val host = input.siteName?.ifEmpty { null } ?: Urls.hostOf(input.url)
            val description = listOf(host.ifEmpty { null }, if (input.kind == ArticleKind.LINK) "link only" else null, "saved $day")
                .filterNotNull().joinToString(" · ")
            if (input.folderId != null) requireFolder(db, planId, input.folderId)
            val itemId = Structure.createItem(db, planId, ItemInput(title, ItemType.TOPIC, description), input.folderId)
            Extras.addLink(db, itemId, input.url, title.take(300))
            val parts = NoteParts(title, input.url, day, input.byline, input.siteName, input.body, input.leadImage, input.kind)
            Notes.save(db, itemId, ArticleNote.build(parts), NoteFormat.MARKDOWN)
            SavedIds(itemId, planId)
        }
    }

    /** Deletes a saved article (topic, note and link; synced as a normal delete). */
    fun delete(db: Db, itemId: Long) {
        Structure.deleteItem(db, itemId)
        forgetFlags(db, setOf(itemId))
        NoteHighlights.clear(db, itemId)
    }

    // --- favourites and archive (phone-only, one JSON row) ---

    fun readFlags(db: Db): SavedFlags {
        val row = db.first("SELECT value FROM app_meta WHERE key = ?", listOf(FLAGS_KEY)) ?: return SavedFlags(emptyList(), emptyList())
        fun ids(v: Any?): List<Long> = (v as? JsonArray)?.mapNotNull { e ->
            (e as? JsonPrimitive)?.takeIf { !it.isString }?.doubleOrNull?.takeIf { it > 0 && it == Math.floor(it) }?.toLong()
        } ?: emptyList()
        return try {
            val raw = Json.parseToJsonElement(row.string("value")) as? JsonObject
            SavedFlags(ids(raw?.get("fav")), ids(raw?.get("arch")))
        } catch (_: Exception) {
            SavedFlags(emptyList(), emptyList())
        }
    }

    private fun writeFlags(db: Db, f: SavedFlags) {
        val fav = f.favourites.distinct()
        val arch = f.archived.distinct()
        if (fav.isEmpty() && arch.isEmpty()) {
            db.run("DELETE FROM app_meta WHERE key = ?", listOf(FLAGS_KEY))
        } else {
            val json = buildJsonObject {
                put("fav", JsonArray(fav.map(::JsonPrimitive)))
                put("arch", JsonArray(arch.map(::JsonPrimitive)))
            }
            db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf(FLAGS_KEY, json.toString()))
        }
    }

    private fun forgetFlags(db: Db, drop: Set<Long>) {
        val f = readFlags(db)
        if (f.favourites.none { it in drop } && f.archived.none { it in drop }) return
        writeFlags(db, SavedFlags(f.favourites.filter { it !in drop }, f.archived.filter { it !in drop }))
    }

    fun setFavourite(db: Db, itemId: Long, on: Boolean) = db.transaction {
        val f = readFlags(db)
        writeFlags(db, f.copy(favourites = if (on) f.favourites + itemId else f.favourites.filter { it != itemId }))
    }

    fun setArchived(db: Db, itemId: Long, on: Boolean) = db.transaction {
        val f = readFlags(db)
        writeFlags(db, f.copy(archived = if (on) f.archived + itemId else f.archived.filter { it != itemId }))
    }

    /** Archives every article you have finished (ticked done). Returns how many were moved. */
    fun archiveRead(db: Db): Int = db.transaction {
        val planId = planId(db) ?: return@transaction 0
        val f = readFlags(db)
        val have = f.archived.toSet()
        val done = db.all("SELECT id FROM learning_item WHERE plan_id = ? AND item_type = 'TOPIC' AND is_completed = 1", listOf(planId))
            .map { it.long("id") }.filter { it !in have }
        if (done.isNotEmpty()) writeFlags(db, f.copy(archived = f.archived + done))
        done.size
    }

    // --- folders: top-level MODULEs of the plan ---

    private fun requireFolder(db: Db, planId: Long, folderId: Long) {
        db.first(
            "SELECT id FROM learning_item WHERE id = ? AND plan_id = ? AND parent_id IS NULL AND item_type = 'MODULE'",
            listOf(folderId, planId)
        )
            ?: throw RuleError("That folder no longer exists")
    }

    private fun folderName(raw: String): String {
        val name = raw.replace(Regex("\\s+"), " ").trim().take(MAX_FOLDER_NAME)
        if (name.isEmpty()) throw RuleError("Give the folder a name")
        return name
    }

    /** The folders (A to Z), how many articles each holds (archived ones not counted), favourites and archive. */
    fun folders(db: Db): SavedCounts {
        val planId = planId(db) ?: return SavedCounts(emptyList(), 0, 0, 0, 0)
        val flags = readFlags(db)
        val archived = flags.archived.toSet()
        val folders = db.all(
            "SELECT id, name FROM learning_item WHERE plan_id = ? AND parent_id IS NULL AND item_type = 'MODULE' ORDER BY lower(name)",
            listOf(planId)
        )
        val counts = HashMap<Long, Int>()
        var unsorted = 0
        var archivedCount = 0
        val existing = HashSet<Long>()
        for (t in db.all("SELECT id, parent_id FROM learning_item WHERE plan_id = ? AND item_type = 'TOPIC'", listOf(planId))) {
            val id = t.long("id")
            existing += id
            if (id in archived) {
                archivedCount++
                continue
            }
            val parent = t.longOrNull("parent_id")
            if (parent == null) unsorted++ else counts.merge(parent, 1, Int::plus)
        }
        val list = folders.map { SavedFolder(it.long("id"), it.string("name"), counts[it.long("id")] ?: 0) }
        val favourites = flags.favourites.count { it in existing && it !in archived }
        return SavedCounts(list, unsorted, unsorted + list.sumOf { it.count }, favourites, archivedCount)
    }

    /** Articles in a scope, newest first. Archived articles show only in the archive. */
    fun list(db: Db, scope: ArticleScope): List<SavedArticleRow> {
        val planId = planId(db) ?: return emptyList()
        val (clause, args) = when (scope) {
            is ArticleScope.Folder -> "AND i.parent_id = ?" to listOf(planId, scope.id)
            ArticleScope.Unsorted -> "AND i.parent_id IS NULL" to listOf(planId)
            else -> "" to listOf(planId)
        }
        val rows = db.all(
            """SELECT i.id, i.name, i.description, i.parent_id, i.is_completed FROM learning_item i
               WHERE i.plan_id = ? AND i.item_type = 'TOPIC' $clause ORDER BY i.id DESC""",
            args
        )
        val flags = readFlags(db)
        val fav = flags.favourites.toSet()
        val arch = flags.archived.toSet()
        val dups = duplicateIds(db, planId)
        val morning = WakeAlarms.morningArticleIds(db)
        return rows.map {
            val id = it.long("id")
            SavedArticleRow(
                id,
                it.string("name"),
                it.stringOrNull("description"),
                it.longOrNull("parent_id"),
                it.bool("is_completed"),
                id in fav,
                id in arch,
                id in dups,
                morning = id in morning
            )
        }.filter {
            when (scope) {
                ArticleScope.Archive -> it.archived
                ArticleScope.Favourites -> it.favourite && !it.archived
                else -> !it.archived
            }
        }
    }

    /** Ids of older copies of pages saved more than once (same canonical link); the newest copy is kept. */
    private fun duplicateIds(db: Db, planId: Long): Set<Long> {
        val seen = HashSet<String>()
        val dups = HashSet<Long>()
        for (r in db.all(
            "SELECT i.id, l.url FROM item_link l JOIN learning_item i ON i.id = l.item_id WHERE i.plan_id = ? AND i.item_type = 'TOPIC' ORDER BY i.id DESC",
            listOf(planId)
        )) {
            if (!seen.add(Urls.canonical(r.string("url")))) dups += r.long("id")
        }
        return dups
    }

    /** Deletes the older copies of articles saved twice. Returns how many were removed. */
    fun deleteDuplicates(db: Db): Int {
        val planId = planId(db) ?: return 0
        val ids = duplicateIds(db, planId)
        ids.forEach { delete(db, it) }
        return ids.size
    }

    /** Reading time in minutes, or null when there is (almost) no text; the same estimate as the reader. */
    fun readMinutes(db: Db, itemId: Long): Int? {
        val row = db.first("SELECT content, format FROM item_note WHERE item_id = ?", listOf(itemId)) ?: return null
        val content = row.stringOrNull("content")?.ifEmpty { null } ?: return null
        val format = row.stringOrNull("format")?.let { NoteFormat.valueOf(it) } ?: NoteFormat.MARKDOWN
        val e = ShortRead.estimateReadingTime(content, format, Reading.wpm(db))
        return if (e.wordCount < 20) null else maxOf(1, e.minutes)
    }

    /** Searches the title and text of every saved article (archived ones too); each word matches as a prefix. */
    fun search(db: Db, text: String, limit: Int = 60): List<SavedArticleRow> {
        val match = SearchText.toMatchQuery(text) ?: return emptyList()
        val planId = planId(db) ?: return emptyList()
        val rows = db.all(
            """SELECT i.id, i.name, i.description, i.parent_id, i.is_completed,
                      snippet(search_index, 1, char(2), char(3), '…', 12) AS s_desc,
                      snippet(search_index, 2, char(2), char(3), '…', 16) AS s_note
               FROM search_index s JOIN learning_item i ON i.id = s.item_id
               WHERE i.plan_id = ? AND i.item_type = 'TOPIC' AND search_index MATCH ?
               ORDER BY bm25(search_index, 10.0, 3.0, 1.0) LIMIT ?""",
            listOf(planId, match, limit)
        )
        val flags = readFlags(db)
        val fav = flags.favourites.toSet()
        val arch = flags.archived.toSet()
        val morning = WakeAlarms.morningArticleIds(db)
        return rows.map {
            val id = it.long("id")
            val note = it.stringOrNull("s_note")
            val desc = it.stringOrNull("s_desc")
            val snippet = when {
                SearchText.hasHit(note) -> SearchText.segments(note!!)
                SearchText.hasHit(desc) -> SearchText.segments(desc!!)
                else -> null
            }
            SavedArticleRow(
                id,
                it.string("name"),
                it.stringOrNull("description"),
                it.longOrNull("parent_id"),
                it.bool("is_completed"),
                id in fav,
                id in arch,
                snippet = snippet,
                morning = id in morning
            )
        }
    }

    /** The lead picture of a saved article (a data: URI) for its list thumbnail; reads only the start of the note. */
    fun thumbnail(db: Db, itemId: Long): String? = ArticleNote.leadImageOf(
        db.first(
            "SELECT CASE WHEN substr(content, 1, 15) = '![](data:image/' THEN substr(content, 1, instr(content, ')')) END AS head FROM item_note WHERE item_id = ?",
            listOf(itemId)
        )?.stringOrNull("head")
    )

    /** A new folder (names are unique, ignoring case); an existing folder of that name is reused. */
    fun createFolder(db: Db, rawName: String): Long {
        val name = folderName(rawName)
        return db.transaction {
            val planId = ensurePlan(db)
            db.first(
                "SELECT id FROM learning_item WHERE plan_id = ? AND parent_id IS NULL AND item_type = 'MODULE' AND name = ? COLLATE NOCASE",
                listOf(planId, name)
            )?.long("id") ?: Structure.createItem(db, planId, ItemInput(name, ItemType.MODULE), null)
        }
    }

    fun renameFolder(db: Db, folderId: Long, rawName: String) {
        val name = folderName(rawName)
        val f = db.first("SELECT version, description, priority FROM learning_item WHERE id = ? AND item_type = 'MODULE'", listOf(folderId))
            ?: throw RuleError("That folder no longer exists")
        val taken = db.first(
            """SELECT id FROM learning_item WHERE plan_id = (SELECT plan_id FROM learning_item WHERE id = ?) AND parent_id IS NULL
                 AND item_type = 'MODULE' AND name = ? COLLATE NOCASE AND id <> ?""",
            listOf(folderId, name, folderId)
        )
        if (taken != null) throw RuleError("There is already a folder called “$name”")
        val priority = f.stringOrNull("priority")?.let { Priority.valueOf(it) }
        Structure.updateItem(db, folderId, ItemInput(name, ItemType.MODULE, f.stringOrNull("description"), priority), f.int("version"))
    }

    /** Files an article into a folder (null = Unsorted). */
    fun move(db: Db, itemId: Long, folderId: Long?) {
        val planId = planId(db) ?: throw RuleError("There are no saved articles")
        if (folderId != null) requireFolder(db, planId, folderId)
        Structure.moveItem(db, itemId, folderId)
    }

    /** Deletes a folder; its articles are kept and become Unsorted. */
    fun deleteFolder(db: Db, folderId: Long) {
        db.transaction {
            val planId = planId(db) ?: return@transaction
            requireFolder(db, planId, folderId)
            db.all("SELECT id FROM learning_item WHERE parent_id = ? ORDER BY display_order", listOf(folderId)).forEach {
                Structure.moveItem(db, it.long("id"), null)
            }
            Structure.deleteItem(db, folderId)
        }
    }

    /** The folder the last article went into, so the next save starts there (null if gone or none). */
    fun lastFolder(db: Db): Long? {
        val id =
            db.first("SELECT value FROM app_meta WHERE key = ?", listOf(LAST_FOLDER_KEY))?.string("value")?.toLongOrNull()?.takeIf {
                it > 0
            }
                ?: return null
        val planId = planId(db) ?: return null
        return id.takeIf {
            db.first(
                "SELECT 1 FROM learning_item WHERE id = ? AND plan_id = ? AND parent_id IS NULL AND item_type = 'MODULE'",
                listOf(id, planId)
            ) !=
                null
        }
    }

    fun rememberFolder(db: Db, folderId: Long?) {
        db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf(LAST_FOLDER_KEY, folderId?.toString() ?: ""))
    }
}

/**
 * The links waiting for internet, kept in app_meta (local to this phone, never synced). Processing the queue
 * comes with article capture (plan P7.3, mobile/src/data/articleQueue.ts processQueue).
 */
object ArticleQueueStore {
    private const val KEY = "article_queue"

    fun load(db: Db): List<QueueEntry> =
        ArticleQueue.parse(db.first("SELECT value FROM app_meta WHERE key = ?", listOf(KEY))?.string("value"))

    fun store(db: Db, queue: List<QueueEntry>) {
        if (queue.isEmpty()) {
            db.run("DELETE FROM app_meta WHERE key = ?", listOf(KEY))
        } else {
            db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf(KEY, ArticleQueue.serialize(queue)))
        }
    }

    fun add(db: Db, url: String, titleHint: String?): EnqueueResult {
        val result = ArticleQueue.enqueue(load(db), url, titleHint, Dates.nowIso())
        if (result.added) store(db, result.queue)
        return result
    }

    fun remove(db: Db, url: String) = store(db, ArticleQueue.remove(load(db), url))
}
