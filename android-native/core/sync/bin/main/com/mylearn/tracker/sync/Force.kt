package com.mylearn.tracker.sync

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.db.Row
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/**
 * The current row behind a change line, as a snapshot with external keys (mobile/src/sync/snapshots.ts, backend
 * sync/SyncSnapshots; the field names are the wire format). Null when the row no longer exists.
 */
object Snapshots {
    private fun Row.toSnapshot(): Snapshot = LinkedHashMap<String, JsonPrimitive>().also { out ->
        for ((k, v) in toMap()) {
            out[k] = when (v) {
                null -> JsonNull
                is Number -> JsonPrimitive(v)
                is Boolean -> JsonPrimitive(v)
                else -> JsonPrimitive(v.toString())
            }
        }
    }

    fun read(db: Db, entity: String, key: String): Snapshot? = when (entity) {
        Entity.PLAN -> db.first(
            """SELECT name, description, status, target_date AS targetDate, tag, created_at AS createdAt, updated_at AS updatedAt
               FROM learning_plan WHERE external_id = ?""",
            listOf(key)
        )?.toSnapshot()

        Entity.ITEM -> db.first(
            """SELECT p.external_id AS planKey, pa.external_id AS parentKey, i.item_type AS type, i.name, i.description,
                      i.priority, i.is_completed AS completed, i.completed_at AS completedAt,
                      i.display_order AS displayOrder, i.created_at AS createdAt, i.updated_at AS updatedAt
               FROM learning_item i
               JOIN learning_plan p ON p.id = i.plan_id
               LEFT JOIN learning_item pa ON pa.id = i.parent_id
               WHERE i.external_id = ?""",
            listOf(key)
        )?.toSnapshot()?.let { it + ("completed" to JsonPrimitive(it["completed"]?.content == "1")) }

        Entity.NOTE -> db.first(
            """SELECT i.external_id AS itemKey, n.content, n.format, n.updated_at AS updatedAt
               FROM item_note n JOIN learning_item i ON i.id = n.item_id WHERE i.external_id = ?""",
            listOf(key)
        )?.toSnapshot()

        Entity.LINK -> db.first(
            """SELECT i.external_id AS itemKey, l.url, l.title, l.display_order AS displayOrder, l.created_at AS createdAt
               FROM item_link l JOIN learning_item i ON i.id = l.item_id WHERE l.external_id = ?""",
            listOf(key)
        )?.toSnapshot()

        Entity.TIME_LOG -> db.first(
            """SELECT i.external_id AS itemKey, t.minutes, t.logged_at AS loggedAt
               FROM time_log t JOIN learning_item i ON i.id = t.item_id WHERE t.external_id = ?""",
            listOf(key)
        )?.toSnapshot()

        Entity.ITEM_TAG -> {
            val (itemKey, tag) = splitKey(key)
            db.first(
                """SELECT i.external_id AS itemKey, t.name AS tagName
                   FROM item_tag it JOIN learning_item i ON i.id = it.item_id JOIN tag t ON t.id = it.tag_id
                   WHERE i.external_id = ? AND lower(t.name) = ?""",
                listOf(itemKey, tag)
            )?.toSnapshot()
        }

        Entity.REVIEW -> db.first(
            """SELECT i.external_id AS itemKey, r.stage, r.due_on AS dueOn, r.last_reviewed_at AS lastReviewedAt
               FROM item_review r JOIN learning_item i ON i.id = r.item_id WHERE i.external_id = ?""",
            listOf(key)
        )?.toSnapshot()

        Entity.CONFIDENCE -> db.first(
            """SELECT i.external_id AS itemKey, c.level, c.rated_at AS ratedAt
               FROM item_confidence c JOIN learning_item i ON i.id = c.item_id WHERE i.external_id = ?""",
            listOf(key)
        )?.toSnapshot()

        Entity.NOTE_READ -> {
            val (itemKey, day) = splitKey(key)
            db.first(
                """SELECT i.external_id AS itemKey, r.read_on AS readOn, r.read_at AS readAt
                   FROM note_read r JOIN learning_item i ON i.id = r.item_id
                   WHERE i.external_id = ? AND r.read_on = ?""",
                listOf(itemKey, day)
            )?.toSnapshot()
        }

        Entity.FLASHCARD -> {
            val (itemKey, cardKey) = splitKey(key)
            db.first(
                """SELECT i.external_id AS itemKey, f.card_key AS cardKey, f.stage, f.due_on AS dueOn, f.last_reviewed_at AS lastReviewedAt
                   FROM flashcard f JOIN learning_item i ON i.id = f.item_id
                   WHERE i.external_id = ? AND f.card_key = ?""",
                listOf(itemKey, cardKey)
            )?.toSnapshot()
        }

        else -> null
    }
}

/**
 * "Send this plan" (docs/SYNC_PROTOCOL.md §8; mobile/src/sync/force.ts): a whole plan pushed to the other side,
 * which then holds exactly that copy, whatever the row timestamps say. Normal sync swaps logbook pages and the
 * newest entry wins row by row; a send is a photocopy of the whole chapter.
 */
object Force {
    /** app_meta: plan keys waiting to be sent to the computer with the next sync (JSON array) */
    private const val TO_SEND = "sync_force_send"

    /** app_meta: ids of plans received from the computer and already applied (JSON array, newest last) */
    private const val APPLIED = "sync_force_applied"
    private const val APPLIED_KEEP = 100

    private fun readList(db: Db, key: String): List<String> {
        val v = db.first("SELECT value FROM app_meta WHERE key = ?", listOf(key))?.stringOrNull("value")
        if (v.isNullOrEmpty()) return emptyList()
        return try {
            (Json.parseToJsonElement(v) as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content }
                ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeList(db: Db, key: String, list: List<String>) {
        if (list.isEmpty()) {
            db.run("DELETE FROM app_meta WHERE key = ?", listOf(key))
        } else {
            db.run(
                "INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)",
                listOf(key, JsonArray(list.map(::JsonPrimitive)).toString())
            )
        }
    }

    // --- phone to computer ---

    /** Queues the plan to be sent with the next sync (it replaces the computer's copy). */
    fun requestSend(db: Db, planKey: String) {
        val list = readList(db, TO_SEND)
        if (planKey !in list) writeList(db, TO_SEND, list + planKey)
    }

    fun pendingSends(db: Db): List<String> = readList(db, TO_SEND)

    fun clearSends(db: Db, planKeys: List<String>) = writeList(db, TO_SEND, readList(db, TO_SEND).filter { it !in planKeys })

    /** The plan and every synced row of it, as one copy; null when the plan is gone. */
    fun planCopy(db: Db, planKey: String, requestedAt: String): ForcedPlan? {
        val name = db.first("SELECT name FROM learning_plan WHERE external_id = ?", listOf(planKey))?.string("name") ?: return null
        val changes = rowKeys(db, planKey, true).mapNotNull { (entity, key) ->
            Snapshots.read(db, entity, key)?.let { Change(entity, key, requestedAt, false, it) }
        }
        return ForcedPlan(planKey, name, requestedAt, changes)
    }

    // --- computer to phone ---

    fun wasApplied(db: Db, id: String): Boolean = id in readList(db, APPLIED)

    fun markApplied(db: Db, id: String) = writeList(db, APPLIED, (readList(db, APPLIED).filter { it != id } + id).takeLast(APPLIED_KEEP))

    /**
     * Makes this phone's copy of the plan identical to the received one: every row of the copy is written, and rows
     * the copy lacks are deleted (flashcards come and go with their notes). Runs inside the caller's transaction.
     */
    fun applyPlan(db: Db, f: ForcedPlan): ApplyOutcome {
        if (f.changes.none { it.entity == Entity.PLAN && it.key == f.planKey && !it.deleted }) {
            return ApplyOutcome(0, listOf(Skipped(Entity.PLAN, f.planKey, "INVALID"))) // would wipe the plan
        }
        val rows = f.changes.filter { !it.deleted }
        val keep = rows.map { "${it.entity}\u0000${it.key}" }.toSet()
        val deletions = rowKeys(db, f.planKey, false)
            .filter { (entity, key) -> "$entity\u0000$key" !in keep }
            .map { (entity, key) -> Change(entity, key, f.requestedAt, true, null) }
        return Apply.serverChanges(db, rows + deletions, 0, force = true)
    }

    /** Every synced row of the plan as (entity, key): the plan, items parents first, then the rest. */
    private fun rowKeys(db: Db, planKey: String, withFlashcards: Boolean): List<Pair<String, String>> {
        val planId = db.first("SELECT id FROM learning_plan WHERE external_id = ?", listOf(planKey))?.long("id") ?: return emptyList()
        val out = mutableListOf(Entity.PLAN to planKey)
        fun add(entity: String, sql: String) {
            db.all(sql, listOf(planId)).forEach { r -> r.stringOrNull("k")?.let { out += entity to it } }
        }
        add(
            Entity.ITEM,
            """WITH RECURSIVE t(id, depth) AS (
                 SELECT id, 0 FROM learning_item WHERE plan_id = ? AND parent_id IS NULL
                 UNION ALL SELECT i.id, t.depth + 1 FROM learning_item i JOIN t ON i.parent_id = t.id)
               SELECT i.external_id AS k FROM t JOIN learning_item i ON i.id = t.id ORDER BY t.depth, i.display_order"""
        )
        add(Entity.NOTE, "SELECT i.external_id AS k FROM item_note n JOIN learning_item i ON i.id = n.item_id WHERE i.plan_id = ?")
        add(Entity.LINK, "SELECT l.external_id AS k FROM item_link l JOIN learning_item i ON i.id = l.item_id WHERE i.plan_id = ?")
        add(Entity.TIME_LOG, "SELECT t.external_id AS k FROM time_log t JOIN learning_item i ON i.id = t.item_id WHERE i.plan_id = ?")
        add(
            Entity.ITEM_TAG,
            """SELECT i.external_id || '|' || lower(t.name) AS k FROM item_tag it
               JOIN learning_item i ON i.id = it.item_id JOIN tag t ON t.id = it.tag_id WHERE i.plan_id = ?"""
        )
        add(Entity.REVIEW, "SELECT i.external_id AS k FROM item_review r JOIN learning_item i ON i.id = r.item_id WHERE i.plan_id = ?")
        add(
            Entity.CONFIDENCE,
            "SELECT i.external_id AS k FROM item_confidence c JOIN learning_item i ON i.id = c.item_id WHERE i.plan_id = ?"
        )
        add(
            Entity.NOTE_READ,
            "SELECT i.external_id || '|' || r.read_on AS k FROM note_read r JOIN learning_item i ON i.id = r.item_id WHERE i.plan_id = ?"
        )
        if (withFlashcards) {
            add(
                Entity.FLASHCARD,
                "SELECT i.external_id || '|' || f.card_key AS k FROM flashcard f JOIN learning_item i ON i.id = f.item_id WHERE i.plan_id = ?"
            )
        }
        return out
    }
}

/** Pushing local changes in pieces the computer can apply one by one (mobile/src/sync/batching.ts). */
object Batching {
    /** Changes sent to the computer per request: small enough to finish well inside the request timeout. */
    const val PUSH_BATCH_SIZE = 500

    /**
     * Orders local changes so any prefix of the list can be applied on its own: the computer applies upserts
     * parent-first only within ONE request, so a child must never travel before its parent. Upserts first (entities
     * in [Entity.ORDER], items parent-first), then deletes in reverse entity order.
     */
    fun orderForPush(changes: List<Change>): List<Change> {
        val upserts = changes.filter { !it.deleted }
        val deletes = changes.filter { it.deleted }
        val out = mutableListOf<Change>()
        for (entity in Entity.ORDER) {
            val group = upserts.filter { it.entity == entity }
            out += if (entity == Entity.ITEM) itemsParentFirst(group) else group
        }
        for (entity in Entity.ORDER.reversed()) out += deletes.filter { it.entity == entity }
        // anything of an unknown entity still goes (the computer reports it as skipped)
        out += changes.filter { it.entity !in Entity.ORDER }
        return out
    }

    private fun itemsParentFirst(items: List<Change>): List<Change> {
        val byKey = items.associateBy { it.key }
        val done = HashSet<String>()
        val out = mutableListOf<Change>()
        fun visit(c: Change, trail: MutableSet<String>) {
            if (c.key in done || c.key in trail) return // already placed, or a cycle (the computer reports it)
            trail += c.key
            val parentKey = c.data?.get("parentKey")?.takeIf { it.isString }?.content
            byKey[parentKey]?.let { visit(it, trail) }
            done += c.key
            out += c
        }
        items.forEach { visit(it, HashSet()) }
        return out
    }

    fun <T> chunk(list: List<T>, size: Int): List<List<T>> {
        require(size >= 1) { "chunk size must be at least 1" }
        return list.chunked(size)
    }

    /**
     * Cuts a whole-plan copy into pieces of at most [size] rows, parents first. The computer deletes the rows a copy
     * lacks, so every piece but the last is marked `more`, and the last carries the `entity:key` of all rows.
     */
    fun splitForcedPlan(f: ForcedPlan, size: Int = PUSH_BATCH_SIZE): List<ForcedPlan> {
        val rows = orderForPush(f.changes)
        if (rows.size <= size) return listOf(f)
        val pieces = chunk(rows, size)
        return pieces.mapIndexed { i, changes ->
            if (i == pieces.size - 1) {
                ForcedPlan(f.planKey, f.planName, f.requestedAt, changes, keep = rows.map { "${it.entity}:${it.key}" })
            } else {
                ForcedPlan(f.planKey, f.planName, f.requestedAt, changes, more = true)
            }
        }
    }
}

/** "motorola" + "motorola edge 60 fusion" gives "Motorola edge 60 fusion" (no doubled brand). */
fun phoneName(brand: String?, model: String?): String {
    val b = (brand ?: "").trim()
    val m = (model ?: "").trim()
    val name = if (b.isNotEmpty() &&
        m.lowercase().startsWith(b.lowercase())
    ) {
        m
    } else {
        listOf(b, m).filter { it.isNotEmpty() }.joinToString(" ")
    }
    return name.replaceFirstChar { it.uppercase() }
}
