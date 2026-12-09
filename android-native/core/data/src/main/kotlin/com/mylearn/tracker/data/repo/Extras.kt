package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.ItemRow
import com.mylearn.tracker.domain.Link
import com.mylearn.tracker.domain.Text
import java.net.MalformedURLException
import java.net.URL

data class TagCount(val name: String, val items: Int)

data class TimeEntry(val id: Long, val minutes: Int, val loggedAt: String)

/**
 * Tags, links, time spent and confidence of an item (mobile/src/data/extras.ts): ports of backend TagService,
 * LinkService, TimeLogService and ConfidenceService (same limits and rules).
 */
object Extras {
    const val MAX_TAGS_PER_ITEM = 20
    const val MAX_TAG_LENGTH = 40
    const val MAX_LINKS_PER_ITEM = 50
    const val MAX_MINUTES = 1440

    /** A rating at or below this on a completed topic brings its review forward (ConfidenceService.LOW). */
    const val LOW_CONFIDENCE = 2

    private val JAVA_SPACES = Regex("[ \\t\\n\\u000B\\u000C\\r]+")

    private fun planOf(db: Db, itemId: Long): Long =
        db.first("SELECT plan_id FROM learning_item WHERE id = ?", listOf(itemId))?.long("plan_id")
            ?: throw RuleError("This item no longer exists")

    /** Trimmed, single spaces, no leading '#', unique ignoring case (first spelling wins). */
    fun normalizeTags(names: List<String>): List<String> {
        val unique = LinkedHashMap<String, String>()
        for (raw in names) {
            var name = raw.trim().replace(JAVA_SPACES, " ")
            if (name.startsWith("#")) name = name.substring(1).trim()
            if (name.isEmpty()) continue
            if (name.length > MAX_TAG_LENGTH) throw RuleError("Tag '${name.take(20)}…' is longer than $MAX_TAG_LENGTH characters")
            unique.putIfAbsent(name.lowercase(), name)
        }
        if (unique.size > MAX_TAGS_PER_ITEM) throw RuleError("An item can have at most $MAX_TAGS_PER_ITEM tags")
        return unique.values.toList()
    }

    /** Replaces an item's tags; an existing tag keeps its spelling; unused tags disappear. Returns the stored names. */
    fun setTags(db: Db, itemId: Long, names: List<String>): List<String> = db.transaction {
        val planId = planOf(db, itemId)
        val clean = normalizeTags(names)
        db.run("DELETE FROM item_tag WHERE item_id = ?", listOf(itemId))
        val stored = mutableListOf<String>()
        for (name in clean) {
            val tag = db.first("SELECT id, name FROM tag WHERE name = ? COLLATE NOCASE", listOf(name))
            val (tagId, tagName) = if (tag !=
                null
            ) {
                tag.long("id") to tag.string("name")
            } else {
                db.run("INSERT INTO tag (name) VALUES (?)", listOf(name)).lastInsertRowId to
                    name
            }
            stored += tagName
            db.run("INSERT OR IGNORE INTO item_tag (item_id, tag_id) VALUES (?, ?)", listOf(itemId, tagId))
        }
        db.run("DELETE FROM tag WHERE id NOT IN (SELECT tag_id FROM item_tag)")
        Items.touchPlan(db, planId)
        stored.sortedWith(String.CASE_INSENSITIVE_ORDER)
    }

    /** Tags in use, with how many items carry each, alphabetical. */
    fun allTags(db: Db): List<TagCount> = db.all(
        "SELECT t.name, COUNT(it.item_id) AS items FROM tag t JOIN item_tag it ON it.tag_id = t.id GROUP BY t.id ORDER BY lower(t.name)"
    ).map { TagCount(it.string("name"), it.int("items")) }

    /** Adds https:// when missing; only http(s) links with a host (LinkService.normalizeUrl). */
    fun normalizeUrl(raw: String): String {
        var url = raw.trim()
        if (url.isEmpty()) throw RuleError("Enter a link")
        if (!url.contains("://")) url = "https://$url"
        val parsed = try {
            @Suppress("DEPRECATION")
            URL(url)
        } catch (_: MalformedURLException) {
            throw RuleError(
                if (url.substringBefore("://").lowercase() in
                    listOf("http", "https")
                ) {
                    "Not a valid link: $raw"
                } else {
                    "Only http:// and https:// links are supported"
                }
            )
        }
        if (parsed.protocol != "http" && parsed.protocol != "https") throw RuleError("Only http:// and https:// links are supported")
        if (parsed.host.isNullOrEmpty()) throw RuleError("Not a valid link: $raw")
        if (url.length > 2000) throw RuleError("Link is too long")
        return url
    }

    fun addLink(db: Db, itemId: Long, url: String, title: String? = null) {
        db.transaction {
            val planId = planOf(db, itemId)
            val clean = normalizeUrl(url)
            val count = db.first("SELECT COUNT(*) AS n FROM item_link WHERE item_id = ?", listOf(itemId))?.int("n") ?: 0
            if (count >= MAX_LINKS_PER_ITEM) throw RuleError("An item can have at most $MAX_LINKS_PER_ITEM links")
            db.run(
                "INSERT INTO item_link (item_id, url, title, display_order, created_at) VALUES (?, ?, ?, ?, ?)",
                listOf(itemId, clean, title?.trim()?.ifEmpty { null }, count, Dates.nowIso())
            )
            Items.touchPlan(db, planId)
        }
    }

    fun deleteLink(db: Db, linkId: Long) {
        db.transaction {
            val link = db.first("SELECT item_id FROM item_link WHERE id = ?", listOf(linkId)) ?: return@transaction
            val planId = planOf(db, link.long("item_id"))
            db.run("DELETE FROM item_link WHERE id = ?", listOf(linkId))
            Items.touchPlan(db, planId)
        }
    }

    /** Logs study time; returns the new entry's id (so it can be undone). */
    fun logTime(db: Db, itemId: Long, minutes: Int): Long {
        if (minutes < 1 || minutes > MAX_MINUTES) throw RuleError("Minutes must be between 1 and $MAX_MINUTES")
        return db.transaction {
            val planId = planOf(db, itemId)
            val id = db.run(
                "INSERT INTO time_log (item_id, minutes, logged_at) VALUES (?, ?, ?)",
                listOf(itemId, minutes, Dates.nowIso())
            ).lastInsertRowId
            Items.touchPlan(db, planId)
            id
        }
    }

    fun timeEntries(db: Db, itemId: Long): List<TimeEntry> =
        db.all("SELECT id, minutes, logged_at FROM time_log WHERE item_id = ? ORDER BY logged_at DESC, id DESC", listOf(itemId))
            .map { TimeEntry(it.long("id"), it.int("minutes"), it.string("logged_at")) }

    fun deleteTime(db: Db, entryId: Long) {
        db.run("DELETE FROM time_log WHERE id = ?", listOf(entryId))
    }

    /**
     * Rates how well an item is known, 1 (shaky) to 5 (solid); null clears it. A low rating on a completed topic
     * brings its review forward to tomorrow, unless one is already due by then. Returns the new review day.
     */
    fun rateConfidence(db: Db, itemId: Long, level: Int?): String? = db.transaction {
        val item =
            db.first("SELECT item_type, is_completed FROM learning_item WHERE id = ?", listOf(itemId))
                ?: throw RuleError("This item no longer exists")
        if (level == null) {
            db.run("DELETE FROM item_confidence WHERE item_id = ?", listOf(itemId))
            return@transaction null
        }
        if (level < 1 || level > 5) throw RuleError("Confidence must be between 1 and 5")
        db.run("INSERT OR REPLACE INTO item_confidence (item_id, level, rated_at) VALUES (?, ?, ?)", listOf(itemId, level, Dates.nowIso()))
        val leaf = db.first("SELECT 1 FROM learning_item WHERE parent_id = ? LIMIT 1", listOf(itemId)) == null
        if (level <= LOW_CONFIDENCE && item.long("is_completed") == 1L && item.string("item_type") == "TOPIC" && leaf) {
            val tomorrow = Dates.addDays(Dates.today(), 1)
            val due = db.first("SELECT due_on FROM item_review WHERE item_id = ?", listOf(itemId))
            if (due == null || due.string("due_on") > tomorrow) {
                db.run(
                    "INSERT OR REPLACE INTO item_review (item_id, stage, due_on, last_reviewed_at) VALUES (?, 0, ?, NULL)",
                    listOf(itemId, tomorrow)
                )
                return@transaction tomorrow
            }
        }
        null
    }
}

/** Everything the item screen shows (mobile/src/data/itemDetail.ts). */
data class ItemDetail(
    val item: ItemRow,
    val planName: String,
    /** ancestor names, root first */
    val path: List<String>,
    val childCount: Int,
    val checkable: Boolean,
    val tags: List<String>,
    val links: List<Link>,
    val minutes: Int,
    val reviewDueOn: String?,
    val confidence: Int?,
    val flashcards: Int,
    val note: Note,
    val backlinks: List<Backlink>,
    /** wikiKey()s of every item name in the plan (resolves [[links]] in the note) */
    val planNames: List<String>
) {
    companion object {
        fun load(db: Db, id: Long): ItemDetail? {
            val item = Items.get(db, id) ?: return null
            val p = listOf(id)
            val childCount = db.first("SELECT COUNT(*) AS n FROM learning_item WHERE parent_id = ?", p)?.int("n") ?: 0
            val checkable = item.type == com.mylearn.tracker.domain.ItemType.TOPIC && childCount == 0
            return ItemDetail(
                item = item,
                planName = db.first("SELECT name FROM learning_plan WHERE id = ?", listOf(item.planId))?.string("name") ?: "",
                path = Items.ancestorNames(db, id),
                childCount = childCount,
                checkable = checkable,
                tags = db.all(
                    "SELECT t.name FROM item_tag it JOIN tag t ON t.id = it.tag_id WHERE it.item_id = ? ORDER BY lower(t.name)",
                    p
                ).map {
                    it.string("name")
                },
                links = db.all("SELECT id, url, title FROM item_link WHERE item_id = ? ORDER BY display_order, id", p)
                    .map { Link(it.long("id"), it.string("url"), it.stringOrNull("title")) },
                minutes = db.first("SELECT COALESCE(SUM(minutes), 0) AS total FROM time_log WHERE item_id = ?", p)?.int("total") ?: 0,
                reviewDueOn = if (checkable &&
                    item.completed
                ) {
                    db.first("SELECT due_on FROM item_review WHERE item_id = ?", p)?.string("due_on")
                } else {
                    null
                },
                confidence = db.first("SELECT level FROM item_confidence WHERE item_id = ?", p)?.int("level"),
                flashcards = db.first("SELECT COUNT(*) AS n FROM flashcard WHERE item_id = ?", p)?.int("n") ?: 0,
                note = Notes.get(db, id),
                backlinks = Notes.backlinks(db, id),
                planNames = db.all("SELECT name FROM learning_item WHERE plan_id = ?", listOf(item.planId)).map {
                    Text.wikiKey(it.string("name"))
                }.distinct()
            )
        }
    }
}
