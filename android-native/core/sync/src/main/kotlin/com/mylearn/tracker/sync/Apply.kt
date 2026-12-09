package com.mylearn.tracker.sync

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.repo.Notes
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.NoteFormat
import com.mylearn.tracker.domain.PlanTag
import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

data class ApplyOutcome(val applied: Int, val skipped: List<Skipped>)

/**
 * Applies the server's changes to the phone (docs/SYNC_PROTOCOL.md §4; mobile/src/sync/apply.ts). The server
 * already merged both sides, so its version wins, except for rows this phone changed while the request was under
 * way: those are kept and pushed next time. Runs inside the caller's transaction.
 */
object Apply {
    private val PRIORITIES = setOf("MUST", "SHOULD", "NICE")
    private val DAY = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val JAVA_SPACES = Regex("[ \\t\\n\\x0B\\f\\r]+")

    private class Skip(val reason: String) : Exception(reason)

    /** [force]: a whole-plan copy ("Send this plan"); it overwrites even rows edited here during the sync. */
    fun serverChanges(db: Db, changes: List<Change>, pushedUpTo: Long, force: Boolean = false): ApplyOutcome {
        var applied = 0
        val skipped = mutableListOf<Skipped>()
        val touched = LinkedHashMap<String, Pair<Long, Long?>>()
        // plans sent in this batch under their own key: such a plan is not "the same plan under another UUID"
        // (it was renamed there), so a new same-named plan must not take it over
        val batchPlanKeys = changes.filter { it.entity == Entity.PLAN }.map { it.key }.toSet()

        fun one(c: Change) {
            try {
                if (c.key.isEmpty() || (!c.deleted && c.data == null)) throw Skip("INVALID")
                val line = db.first("SELECT seq, origin FROM sync_change WHERE entity = ? AND key = ?", listOf(c.entity, c.key))
                // edited here during the sync: pushed next time
                if (!force && line != null && line.stringOrNull("origin") == null && line.long("seq") > pushedUpTo) return
                applyOne(db, c, touched, batchPlanKeys)
                applied++
            } catch (e: Skip) {
                skipped += Skipped(c.entity, c.key, e.reason)
            }
        }

        for (entity in Entity.ORDER) {
            val upserts = changes.filter { it.entity == entity && !it.deleted }
            when (entity) {
                Entity.ITEM -> {
                    // parents first: retry children whose parent arrives later in this batch
                    var pending = upserts
                    var progress = true
                    while (pending.isNotEmpty() && progress) {
                        progress = false
                        val retry = mutableListOf<Change>()
                        for (c in pending) {
                            val parentKey = str(c.data, "parentKey")
                            val waiting =
                                parentKey != null && itemId(db, parentKey) == null && pending.any { it !== c && it.key == parentKey }
                            if (waiting) {
                                retry += c
                            } else {
                                one(c)
                                progress = true
                            }
                        }
                        pending = retry
                    }
                    pending.forEach { skipped += Skipped(it.entity, it.key, "PARENT_DELETED") }
                }

                Entity.PLAN -> {
                    // plans this phone already has first (renames free their old names), then new ones
                    val (known, fresh) = upserts.partition { planId(db, it.key) != null }
                    (known + fresh).forEach(::one)
                }

                else -> upserts.forEach(::one)
            }
        }
        for (entity in Entity.ORDER.reversed()) changes.filter { it.entity == entity && it.deleted }.forEach(::one)
        repair(db, touched.values.toList())
        return ApplyOutcome(applied, skipped)
    }

    private fun applyOne(db: Db, c: Change, touched: MutableMap<String, Pair<Long, Long?>>, batchPlanKeys: Set<String>) {
        val d = c.data
        fun touch(planId: Long, parentId: Long?) {
            touched["$planId/$parentId"] = planId to parentId
        }
        when (c.entity) {
            Entity.PLAN -> {
                val id = planId(db, c.key)
                if (c.deleted) {
                    if (id != null) db.run("DELETE FROM learning_plan WHERE id = ?", listOf(id))
                    return
                }
                val status = str(d, "status") ?: "ACTIVE"
                if (status != "ACTIVE" && status != "ARCHIVED") throw Skip("INVALID")
                val serverName = requireText(d, "name", 200)
                val name = freePlanName(db, serverName, c.key)
                val now = Dates.nowIso()
                // An older desktop sends no `tag` key: keep the local tag then. Unknown value: null.
                val hasTag = d != null && d.containsKey("tag")
                val tag = tagOf(d?.get("tag"))
                val tagSet = if (hasTag) ", tag = ?" else ""
                val tagArg = if (hasTag) listOf(tag) else emptyList()
                if (id == null) {
                    // Restores and older installs may hold the same plan under a different UUID: adopt it instead of
                    // creating a suffixed duplicate that stays empty.
                    val sameName = db.first("SELECT id, external_id FROM learning_plan WHERE name = ? COLLATE NOCASE", listOf(serverName))
                    if (sameName != null && sameName.stringOrNull("external_id") !in batchPlanKeys) {
                        db.run(
                            "UPDATE learning_plan SET external_id = ?, description = ?, status = ?, target_date = ?, updated_at = ?, version = version + 1$tagSet WHERE id = ?",
                            listOf(c.key, str(d, "description"), status, str(d, "targetDate"), str(d, "updatedAt") ?: now) + tagArg +
                                sameName.long("id")
                        )
                        return
                    }
                    db.run(
                        """INSERT INTO learning_plan (external_id, name, description, status, target_date, tag, version, created_at, updated_at)
                           VALUES (?, ?, ?, ?, ?, ?, 0, ?, ?)""",
                        listOf(
                            c.key,
                            name,
                            str(d, "description"),
                            status,
                            str(d, "targetDate"),
                            tag,
                            str(d, "createdAt") ?: now,
                            str(d, "updatedAt") ?: now
                        )
                    )
                } else {
                    db.run(
                        "UPDATE learning_plan SET name = ?, description = ?, status = ?, target_date = ?, updated_at = ?, version = version + 1$tagSet WHERE id = ?",
                        listOf(name, str(d, "description"), status, str(d, "targetDate"), str(d, "updatedAt") ?: now) + tagArg + id
                    )
                }
            }

            Entity.ITEM -> {
                val existing = db.first("SELECT id, plan_id, parent_id FROM learning_item WHERE external_id = ?", listOf(c.key))
                if (c.deleted) {
                    if (existing != null) {
                        touch(existing.long("plan_id"), existing.longOrNull("parent_id"))
                        db.run("DELETE FROM learning_item WHERE id = ?", listOf(existing.long("id")))
                    }
                    return
                }
                val pid = planId(db, str(d, "planKey")) ?: throw Skip("PLAN_DELETED")
                var parentId: Long? = null
                val parentKey = str(d, "parentKey")
                if (parentKey != null) {
                    val parent =
                        db.first("SELECT id, plan_id FROM learning_item WHERE external_id = ?", listOf(parentKey))
                            ?: throw Skip("PARENT_DELETED")
                    if (parent.long("plan_id") != pid) throw Skip("INVALID")
                    parentId = parent.long("id")
                }
                val type = str(d, "type")
                if (type != "MODULE" && type != "TOPIC") throw Skip("INVALID")
                val priority = str(d, "priority")
                if (priority != null && priority !in PRIORITIES) throw Skip("INVALID")
                val name = requireText(d, "name", 300)
                val completed = (d?.get("completed") as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull == true
                val order = maxOf(0.0, num(d, "displayOrder") ?: 0.0)
                val now = Dates.nowIso()
                if (existing == null) {
                    db.run(
                        """INSERT INTO learning_item (external_id, plan_id, parent_id, item_type, name, description, priority,
                                                      is_completed, completed_at, display_order, version, created_at, updated_at)
                           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, ?)""",
                        listOf(
                            c.key, pid, parentId, type, name, str(d, "description"), priority, if (completed) 1 else 0,
                            if (completed) str(d, "completedAt") else null, sqlNumber(order), str(d, "createdAt") ?: now,
                            str(d, "updatedAt") ?: now
                        )
                    )
                } else {
                    val existingId = existing.long("id")
                    if (existing.long("plan_id") != pid) throw Skip("INVALID")
                    if (parentId != null && (parentId == existingId || existingId in ancestors(db, parentId))) throw Skip("CYCLE")
                    touch(existing.long("plan_id"), existing.longOrNull("parent_id"))
                    db.run(
                        """UPDATE learning_item SET parent_id = ?, item_type = ?, name = ?, description = ?, priority = ?, is_completed = ?,
                                  completed_at = ?, display_order = ?, updated_at = ?, version = version + 1 WHERE id = ?""",
                        listOf(
                            parentId, type, name, str(d, "description"), priority, if (completed) 1 else 0,
                            if (completed) str(d, "completedAt") else null, sqlNumber(order), str(d, "updatedAt") ?: now, existingId
                        )
                    )
                }
                touch(pid, parentId)
            }

            Entity.NOTE -> {
                val id = itemId(db, c.key)
                if (id == null) {
                    if (c.deleted) return
                    throw Skip("ITEM_DELETED")
                }
                if (c.deleted) {
                    db.run("DELETE FROM item_note WHERE item_id = ?", listOf(id))
                    Notes.derive(db, id, null, NoteFormat.MARKDOWN)
                    return
                }
                val content = requireText(d, "content", Int.MAX_VALUE)
                val format = when (str(d, "format") ?: "HTML") {
                    "HTML" -> NoteFormat.HTML
                    "MARKDOWN" -> NoteFormat.MARKDOWN
                    else -> throw Skip("INVALID")
                }
                val updatedAt = str(d, "updatedAt") ?: Dates.nowIso()
                val r = db.run(
                    "UPDATE item_note SET content = ?, format = ?, updated_at = ? WHERE item_id = ?",
                    listOf(content, format.name, updatedAt, id)
                )
                if (r.changes == 0L) {
                    db.run(
                        "INSERT INTO item_note (item_id, content, format, updated_at) VALUES (?, ?, ?, ?)",
                        listOf(id, content, format.name, updatedAt)
                    )
                }
                Notes.derive(db, id, content, format)
            }

            Entity.LINK -> {
                if (c.deleted) {
                    db.run("DELETE FROM item_link WHERE external_id = ?", listOf(c.key))
                    return
                }
                val id = requireItem(db, str(d, "itemKey"))
                val url = requireText(d, "url", 2000)
                val order = sqlNumber(maxOf(0.0, num(d, "displayOrder") ?: 0.0))
                val r = db.run(
                    "UPDATE item_link SET item_id = ?, url = ?, title = ?, display_order = ? WHERE external_id = ?",
                    listOf(id, url, str(d, "title"), order, c.key)
                )
                if (r.changes == 0L) {
                    db.run(
                        "INSERT INTO item_link (external_id, item_id, url, title, display_order, created_at) VALUES (?, ?, ?, ?, ?, ?)",
                        listOf(c.key, id, url, str(d, "title"), order, str(d, "createdAt") ?: Dates.nowIso())
                    )
                }
            }

            Entity.TIME_LOG -> {
                if (c.deleted) {
                    db.run("DELETE FROM time_log WHERE external_id = ?", listOf(c.key))
                    return
                }
                val id = requireItem(db, str(d, "itemKey"))
                val minutes = num(d, "minutes") ?: 0.0
                if (minutes < 1 || minutes > 1440) throw Skip("INVALID")
                val loggedAt = requireText(d, "loggedAt", 40)
                val r = db.run(
                    "UPDATE time_log SET item_id = ?, minutes = ?, logged_at = ? WHERE external_id = ?",
                    listOf(id, sqlNumber(minutes), loggedAt, c.key)
                )
                if (r.changes == 0L) {
                    db.run(
                        "INSERT INTO time_log (external_id, item_id, minutes, logged_at) VALUES (?, ?, ?, ?)",
                        listOf(c.key, id, sqlNumber(minutes), loggedAt)
                    )
                }
            }

            Entity.ITEM_TAG -> {
                val (itemKey, lowerName) = split(c.key)
                if (c.deleted) {
                    val id = itemId(db, itemKey)
                    if (id != null) {
                        db.run(
                            "DELETE FROM item_tag WHERE item_id = ? AND tag_id IN (SELECT id FROM tag WHERE lower(name) = ?)",
                            listOf(id, lowerName)
                        )
                        db.run("DELETE FROM tag WHERE id NOT IN (SELECT tag_id FROM item_tag)")
                    }
                    return
                }
                val id = requireItem(db, str(d, "itemKey"))
                val name = requireText(d, "tagName", 40).trim().replace(JAVA_SPACES, " ")
                val tagId = db.first("SELECT id FROM tag WHERE name = ? COLLATE NOCASE", listOf(name))?.long("id")
                    ?: db.run("INSERT INTO tag (name) VALUES (?)", listOf(name)).lastInsertRowId
                db.run("INSERT OR IGNORE INTO item_tag (item_id, tag_id) VALUES (?, ?)", listOf(id, tagId))
            }

            Entity.REVIEW -> {
                if (c.deleted) {
                    itemId(db, c.key)?.let { db.run("DELETE FROM item_review WHERE item_id = ?", listOf(it)) }
                    return
                }
                val id = requireItem(db, c.key)
                val stage = num(d, "stage") ?: -1.0
                if (stage < 0) throw Skip("INVALID")
                db.run(
                    "INSERT OR REPLACE INTO item_review (item_id, stage, due_on, last_reviewed_at) VALUES (?, ?, ?, ?)",
                    listOf(id, sqlNumber(stage), requireDay(d, "dueOn"), str(d, "lastReviewedAt"))
                )
            }

            Entity.CONFIDENCE -> {
                if (c.deleted) {
                    itemId(db, c.key)?.let { db.run("DELETE FROM item_confidence WHERE item_id = ?", listOf(it)) }
                    return
                }
                val id = requireItem(db, c.key)
                val level = num(d, "level") ?: 0.0
                if (level < 1 || level > 5) throw Skip("INVALID")
                db.run(
                    "INSERT OR REPLACE INTO item_confidence (item_id, level, rated_at) VALUES (?, ?, ?)",
                    listOf(id, sqlNumber(level), str(d, "ratedAt") ?: Dates.nowIso())
                )
            }

            Entity.NOTE_READ -> {
                // a note read to the end on a day: rows are only added; a delete only comes with its item
                val (itemKey, day) = split(c.key)
                if (!isRealDay(day)) throw Skip("INVALID")
                if (c.deleted) {
                    itemId(db, itemKey)?.let { db.run("DELETE FROM note_read WHERE item_id = ? AND read_on = ?", listOf(it, day)) }
                    return
                }
                val id = requireItem(db, itemKey)
                db.run(
                    "INSERT OR REPLACE INTO note_read (item_id, read_on, read_at) VALUES (?, ?, ?)",
                    listOf(
                        id,
                        day,
                        str(d, "readAt") ?: Dates.nowIso()
                    )
                )
            }

            Entity.FLASHCARD -> {
                if (c.deleted) return // cards come and go with their notes on each device
                val (itemKey, cardKey) = split(c.key)
                val id = requireItem(db, itemKey)
                val stage = num(d, "stage") ?: -1.0
                if (stage < 0) throw Skip("INVALID")
                val r = db.run(
                    "UPDATE flashcard SET stage = ?, due_on = ?, last_reviewed_at = ? WHERE item_id = ? AND card_key = ?",
                    listOf(sqlNumber(stage), requireDay(d, "dueOn"), str(d, "lastReviewedAt"), id, cardKey)
                )
                if (r.changes == 0L) throw Skip("CARD_NOT_FOUND")
            }

            else -> throw Skip("INVALID")
        }
    }

    /** Gapless sibling order, and a topic with children has no completion or review (as on the server). */
    fun repair(db: Db, groups: List<Pair<Long, Long?>>) {
        for ((planId, parentId) in groups) {
            val ids = db.all(
                "SELECT id FROM learning_item WHERE plan_id = ? AND parent_id IS ? ORDER BY display_order, updated_at, id",
                listOf(planId, parentId)
            ).map { it.long("id") }
            ids.forEachIndexed { i, id ->
                db.run("UPDATE learning_item SET display_order = ? WHERE id = ? AND display_order <> ?", listOf(i, id, i))
            }
            if (parentId != null) {
                val stale = db.first(
                    "SELECT 1 FROM learning_item WHERE id = ? AND is_completed = 1 AND EXISTS (SELECT 1 FROM learning_item c WHERE c.parent_id = ?)",
                    listOf(parentId, parentId)
                )
                if (stale != null) {
                    db.run(
                        "UPDATE learning_item SET is_completed = 0, completed_at = NULL, version = version + 1 WHERE id = ?",
                        listOf(parentId)
                    )
                    db.run("DELETE FROM item_review WHERE item_id = ?", listOf(parentId))
                }
            }
        }
    }

    /** yyyy-MM-dd that exists on the calendar. */
    fun isRealDay(day: String): Boolean {
        if (!DAY.matches(day)) return false
        return try {
            LocalDate.parse(day).toString() == day
        } catch (_: DateTimeParseException) {
            false
        }
    }

    // --- helpers ---

    private fun split(key: String): Pair<String, String> = try {
        splitKey(key)
    } catch (_: IllegalArgumentException) {
        throw Skip("INVALID")
    }

    private fun tagOf(v: JsonPrimitive?): String? = PlanTag.parse(v?.takeIf { it.isString }?.content)?.name

    private fun freePlanName(db: Db, name: String, key: String): String {
        var candidate = name
        var n = 2
        while (db.first("SELECT 1 FROM learning_plan WHERE name = ? COLLATE NOCASE AND external_id <> ?", listOf(candidate, key)) != null) {
            candidate = "$name (${n++})"
        }
        return candidate
    }

    private fun ancestors(db: Db, itemId: Long): Set<Long> = db.all(
        """WITH RECURSIVE up(id) AS (
             SELECT parent_id FROM learning_item WHERE id = ?
             UNION SELECT i.parent_id FROM learning_item i JOIN up ON i.id = up.id WHERE i.parent_id IS NOT NULL)
           SELECT id FROM up WHERE id IS NOT NULL""",
        listOf(itemId)
    ).map { it.long("id") }.toSet()

    private fun planId(db: Db, key: String?): Long? =
        key?.let { db.first("SELECT id FROM learning_plan WHERE external_id = ?", listOf(it))?.long("id") }

    private fun itemId(db: Db, key: String?): Long? =
        key?.let { db.first("SELECT id FROM learning_item WHERE external_id = ?", listOf(it))?.long("id") }

    private fun requireItem(db: Db, key: String?): Long = itemId(db, key) ?: throw Skip("ITEM_DELETED")

    /** JS String(v): any non-null value as text. */
    private fun str(d: Snapshot?, field: String): String? {
        val v = d?.get(field) ?: return null
        return if (v is JsonNull) null else v.content
    }

    /** A JSON number (typeof v === 'number'), else null. */
    private fun num(d: Snapshot?, field: String): Double? =
        (d?.get(field) as? JsonPrimitive)?.takeIf { !it.isString && it !is JsonNull }?.doubleOrNull

    /** Whole numbers are bound as integers, as the JS driver did. */
    private fun sqlNumber(n: Double): Any = if (n == Math.floor(n) && !n.isInfinite() && kotlin.math.abs(n) < 9e15) n.toLong() else n

    private fun requireText(d: Snapshot?, field: String, max: Int): String {
        val v = str(d, field)
        if (v == null || v.trim().isEmpty() || v.length > max) throw Skip("INVALID")
        return v
    }

    private fun requireDay(d: Snapshot?, field: String): String {
        val v = str(d, field)
        if (v == null || !DAY.matches(v)) throw Skip("INVALID")
        return v
    }
}
