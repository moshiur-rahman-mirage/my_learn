package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.PlanNames
import com.mylearn.tracker.domain.PlanStatus
import com.mylearn.tracker.domain.PlanTag
import com.mylearn.tracker.domain.Priority
import java.time.DateTimeException
import java.time.LocalDate

/** The item or plan changed since it was read (the desktop answers 409 with the same meaning). */
class StaleError(message: String) : RuntimeException(message)

data class ItemInput(val name: String, val type: ItemType, val description: String? = null, val priority: Priority? = null)

data class PlanInput(val name: String, val description: String? = null, val targetDate: String? = null, val tag: PlanTag? = null)

data class SiblingPosition(val index: Int, val count: Int)

data class ParentOption(val id: Long?, val name: String, val depth: Int)

/**
 * Structure editing (mobile/src/data/structure.ts): ports of backend ItemService (create, update, move, reorder,
 * delete) and PlanService (create, update, delete). Same rules, same messages:
 * - siblings are always numbered 0..n-1;
 * - a leaf that gains a child loses its tick (and its review);
 * - an item can't move into its own subtree, or into another plan;
 * - edits carry the version last read; a stale one is refused ([StaleError]).
 * Every write goes through the sync triggers, so these changes reach the desktop.
 */
object Structure {
    /** UUID v4 in the desktop's format (learning_item.external_id). */
    private const val UUID_SQL =
        "lower(hex(randomblob(4)) || '-' || hex(randomblob(2)) || '-4' || substr(hex(randomblob(2)), 2) || '-' || " +
            "substr('89ab', 1 + (abs(random()) % 4), 1) || substr(hex(randomblob(2)), 2) || '-' || hex(randomblob(6)))"

    /** The hidden plan that holds saved web articles is found by this name (here and on the computer). */
    private const val RESERVED_PLAN_NAME = "saved articles"
    private val DAY = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")

    private fun cleanName(name: String, max: Int): String {
        val n = name.trim()
        if (n.isEmpty()) throw RuleError("Enter a name")
        if (n.length > max) throw RuleError("The name is longer than $max characters")
        return n
    }

    private fun blankToNull(s: String?): String? {
        val v = s?.trim()
        if (v != null && v.length > 4000) throw RuleError("The description is longer than 4000 characters")
        return v?.ifEmpty { null }
    }

    /** Ordered sibling ids of a parent (or of the plan's roots). */
    private fun siblingIds(db: Db, planId: Long, parentId: Long?): MutableList<Long> = db.all(
        "SELECT id FROM learning_item WHERE plan_id = ? AND parent_id IS ? ORDER BY display_order, id",
        listOf(planId, parentId)
    ).map { it.long("id") }.toMutableList()

    /** Writes 0..n-1; like JPA, only rows whose position changed are updated (and their version bumped). */
    private fun renumber(db: Db, ids: List<Long>) {
        val now = Dates.nowIso()
        ids.forEachIndexed { i, id ->
            db.run(
                "UPDATE learning_item SET display_order = ?, version = version + 1, updated_at = ? WHERE id = ? AND display_order <> ?",
                listOf(i, now, id, i)
            )
        }
    }

    /** A prospective parent: must be in the plan; a ticked leaf that gains a child loses its tick. */
    private fun resolveParent(db: Db, parentId: Long, planId: Long) {
        val parent = db.first("SELECT plan_id, is_completed FROM learning_item WHERE id = ?", listOf(parentId))
            ?: throw RuleError("The parent item no longer exists")
        if (parent.long("plan_id") != planId) throw RuleError("The parent item belongs to a different plan")
        if (parent.bool("is_completed")) {
            db.run(
                "UPDATE learning_item SET is_completed = 0, completed_at = NULL, version = version + 1, updated_at = ? WHERE id = ?",
                listOf(Dates.nowIso(), parentId)
            )
            Reviews.cancel(db, parentId)
        }
    }

    private fun resolvePosition(requested: Int?, count: Int): Int {
        val position = requested ?: count
        if (position < 0 || position > count) throw RuleError("Position $position is out of range (0..$count)")
        return position
    }

    /** Adds an item under [parentId] (null = top level) at [position] (default: last). Returns its id. */
    fun createItem(db: Db, planId: Long, input: ItemInput, parentId: Long?, position: Int? = null): Long = db.transaction {
        db.first("SELECT 1 FROM learning_plan WHERE id = ?", listOf(planId)) ?: throw RuleError("The plan no longer exists")
        val name = cleanName(input.name, 300)
        if (parentId != null) resolveParent(db, parentId, planId)
        val siblings = siblingIds(db, planId, parentId)
        val pos = resolvePosition(position, siblings.size)
        val now = Dates.nowIso()
        val r = db.run(
            """INSERT INTO learning_item (external_id, plan_id, parent_id, item_type, name, description, priority, is_completed,
                                          display_order, version, created_at, updated_at)
               VALUES ($UUID_SQL, ?, ?, ?, ?, ?, ?, 0, ?, 0, ?, ?)""",
            listOf(planId, parentId, input.type.name, name, blankToNull(input.description), input.priority?.name, pos, now, now)
        )
        siblings.add(pos, r.lastInsertRowId)
        renumber(db, siblings)
        Items.touchPlan(db, planId)
        r.lastInsertRowId
    }

    /** Content-only edit (name, type, description, priority); [version] must be the one last read. */
    fun updateItem(db: Db, id: Long, input: ItemInput, version: Int) {
        db.transaction {
            val item = db.first("SELECT plan_id, version, is_completed FROM learning_item WHERE id = ?", listOf(id))
                ?: throw RuleError("This item no longer exists")
            if (item.int("version") !=
                version
            ) {
                throw StaleError("This item was changed meanwhile (maybe by a sync). Reopen it and try again.")
            }
            val name = cleanName(input.name, 300)
            // modules are never checkable, so turning a ticked topic into a module drops the tick
            val dropTick = input.type == ItemType.MODULE && item.long("is_completed") == 1L
            db.run(
                "UPDATE learning_item SET item_type = ?, name = ?, description = ?, priority = ?, version = version + 1, updated_at = ?" +
                    (if (dropTick) ", is_completed = 0, completed_at = NULL" else "") + " WHERE id = ?",
                listOf(input.type.name, name, blankToNull(input.description), input.priority?.name, Dates.nowIso(), id)
            )
            if (dropTick) Reviews.cancel(db, id)
            Items.touchPlan(db, item.long("plan_id"))
        }
    }

    /** True when [candidate] is [id] itself or inside its subtree. */
    private fun isSelfOrDescendant(db: Db, id: Long, candidate: Long): Boolean = db.first(
        """WITH RECURSIVE up(id) AS (SELECT ? UNION SELECT i.parent_id FROM learning_item i JOIN up ON i.id = up.id WHERE i.parent_id IS NOT NULL)
           SELECT 1 FROM up WHERE id = ?""",
        listOf(candidate, id)
    ) != null

    /** Moves an item (with its subtree) under another parent of the same plan, or to the top level. */
    fun moveItem(db: Db, id: Long, newParentId: Long?, position: Int? = null) {
        db.transaction {
            val item = db.first("SELECT plan_id, parent_id, name FROM learning_item WHERE id = ?", listOf(id))
                ?: throw RuleError("This item no longer exists")
            val planId = item.long("plan_id")
            val parentId = item.longOrNull("parent_id")
            if (newParentId != null) {
                if (newParentId == id) throw RuleError("An item cannot be its own parent")
                val target = db.first("SELECT name FROM learning_item WHERE id = ?", listOf(newParentId))
                if (target != null && isSelfOrDescendant(db, id, newParentId)) {
                    throw RuleError("Cannot move '${item.string("name")}' into its own sub-item '${target.string("name")}'")
                }
                resolveParent(db, newParentId, planId)
            }
            val oldSiblings = siblingIds(db, planId, parentId).filter { it != id }.toMutableList()
            val same = parentId == newParentId
            val newSiblings = if (same) oldSiblings else siblingIds(db, planId, newParentId)
            val pos = resolvePosition(position, newSiblings.size)
            if (!same) {
                db.run(
                    "UPDATE learning_item SET parent_id = ?, version = version + 1, updated_at = ? WHERE id = ?",
                    listOf(newParentId, Dates.nowIso(), id)
                )
                renumber(db, oldSiblings)
            }
            newSiblings.add(pos, id)
            renumber(db, newSiblings)
            Items.touchPlan(db, planId)
        }
    }

    /** Changes an item's position among its current siblings (0-based). */
    fun reorderItem(db: Db, id: Long, position: Int) {
        db.transaction {
            val item =
                db.first("SELECT plan_id, parent_id FROM learning_item WHERE id = ?", listOf(id))
                    ?: throw RuleError("This item no longer exists")
            val siblings = siblingIds(db, item.long("plan_id"), item.longOrNull("parent_id")).filter { it != id }.toMutableList()
            if (position < 0 || position > siblings.size) throw RuleError("Position $position is out of range (0..${siblings.size})")
            siblings.add(position, id)
            renumber(db, siblings)
            Items.touchPlan(db, item.long("plan_id"))
        }
    }

    /** Deletes an item and its whole subtree (database cascade), then closes the gap in its siblings. */
    fun deleteItem(db: Db, id: Long) {
        db.transaction {
            val item = db.first("SELECT plan_id, parent_id FROM learning_item WHERE id = ?", listOf(id)) ?: return@transaction
            db.run("DELETE FROM learning_item WHERE id = ?", listOf(id))
            renumber(db, siblingIds(db, item.long("plan_id"), item.longOrNull("parent_id")))
            Items.touchPlan(db, item.long("plan_id"))
        }
    }

    // --- plans ---

    private fun ensureNameFree(db: Db, name: String, exceptId: Long?, internal: Boolean = false) {
        if (!internal && name.lowercase() == RESERVED_PLAN_NAME) {
            val same = exceptId?.let { db.first("SELECT name FROM learning_plan WHERE id = ?", listOf(it)) }
            if (same?.string("name")?.lowercase() != RESERVED_PLAN_NAME) {
                throw RuleError("“Saved articles” is the name of your saved web articles. Choose another name.")
            }
        }
        if (db.first("SELECT 1 FROM learning_plan WHERE name = ? COLLATE NOCASE AND id IS NOT ?", listOf(name, exceptId)) != null) {
            throw RuleError("A plan named '$name' already exists")
        }
    }

    private fun cleanDay(day: String?): String? {
        if (day.isNullOrEmpty()) return null
        val m = DAY.find(day) ?: throw RuleError("Enter the date as YYYY-MM-DD")
        val (y, mo, d) = m.destructured
        // a real calendar day (no 31 February) in a sensible range
        val ok = y.toInt() >= 1900 && try {
            LocalDate.of(y.toInt(), mo.toInt(), d.toInt())
            true
        } catch (_: DateTimeException) {
            false
        }
        if (!ok) throw RuleError("Enter a real date as YYYY-MM-DD")
        return day
    }

    fun createPlan(db: Db, input: PlanInput, internal: Boolean = false): Long = db.transaction {
        val name = cleanName(input.name, 200)
        ensureNameFree(db, name, null, internal)
        val now = Dates.nowIso()
        db.run(
            "INSERT INTO learning_plan (name, description, status, target_date, tag, version, created_at, updated_at) VALUES (?, ?, ?, ?, ?, 0, ?, ?)",
            listOf(name, blankToNull(input.description), PlanStatus.ACTIVE.name, cleanDay(input.targetDate), input.tag?.name, now, now)
        ).lastInsertRowId
    }

    /** Full replacement of the editable plan fields; archiving is a status change. */
    fun updatePlan(db: Db, id: Long, input: PlanInput, status: PlanStatus, version: Int) {
        db.transaction {
            val plan =
                db.first("SELECT version FROM learning_plan WHERE id = ?", listOf(id)) ?: throw RuleError("This plan no longer exists")
            if (plan.int("version") !=
                version
            ) {
                throw StaleError("This plan was changed meanwhile (maybe by a sync). Reopen it and try again.")
            }
            val name = cleanName(input.name, 200)
            ensureNameFree(db, name, id)
            db.run(
                "UPDATE learning_plan SET name = ?, description = ?, status = ?, target_date = ?, tag = ?, version = version + 1, updated_at = ? WHERE id = ?",
                listOf(name, blankToNull(input.description), status.name, cleanDay(input.targetDate), input.tag?.name, Dates.nowIso(), id)
            )
        }
    }

    /** Deletes the plan; the database cascades to all of its items, notes and schedules. */
    fun deletePlan(db: Db, id: Long) {
        db.transaction { db.run("DELETE FROM learning_plan WHERE id = ?", listOf(id)) }
    }

    // --- helpers for the editing screens ---

    /** How many items are below this one (shown before a delete). */
    fun descendantCount(db: Db, id: Long): Int = db.first(
        """WITH RECURSIVE sub(id) AS (SELECT id FROM learning_item WHERE parent_id = ?
             UNION ALL SELECT i.id FROM learning_item i JOIN sub ON i.parent_id = sub.id)
           SELECT COUNT(*) AS n FROM sub""",
        listOf(id)
    )?.int("n") ?: 0

    /** The item's 0-based position and its number of siblings (itself included), for move up/down. */
    fun siblingPosition(db: Db, id: Long): SiblingPosition? {
        val item = db.first("SELECT plan_id, parent_id FROM learning_item WHERE id = ?", listOf(id)) ?: return null
        val ids = siblingIds(db, item.long("plan_id"), item.longOrNull("parent_id"))
        return SiblingPosition(ids.indexOf(id), ids.size)
    }

    /** Where an item may move: the top level, then every item of the plan in tree order except the item itself, its subtree and its parent. */
    fun moveTargets(db: Db, id: Long): List<ParentOption> {
        val item = db.first("SELECT plan_id, parent_id FROM learning_item WHERE id = ?", listOf(id)) ?: return emptyList()
        val parentId = item.longOrNull("parent_id")
        val children = LinkedHashMap<Long?, MutableList<Pair<Long, String>>>()
        db.all("SELECT id, parent_id, name FROM learning_item WHERE plan_id = ? ORDER BY display_order, id", listOf(item.long("plan_id")))
            .forEach { children.getOrPut(it.longOrNull("parent_id")) { mutableListOf() } += it.long("id") to it.string("name") }
        val out = mutableListOf<ParentOption>()
        if (parentId != null) out += ParentOption(null, "Top level of the plan", 0)
        fun visit(parent: Long?, depth: Int) {
            for ((rid, name) in children[parent].orEmpty()) {
                if (rid == id) continue // skip the item and its whole subtree
                if (rid != parentId) out += ParentOption(rid, name, depth)
                visit(rid, depth + 1)
            }
        }
        visit(null, 0)
        return out
    }

    /** Renames plans whose names look like file names ("cybersecurity-plan" to "Cybersecurity"); returns how many. */
    fun tidyPlanNames(db: Db): Int {
        var renamed = 0
        for (p in db.all("SELECT id, name, description, status, target_date, tag, version FROM learning_plan")) {
            val old = p.string("name")
            if (!PlanNames.looksLikeSlug(old)) continue
            val name = PlanNames.tidy(old)
            if (name == old) continue
            try {
                updatePlan(
                    db,
                    p.long("id"),
                    PlanInput(name, p.stringOrNull("description"), p.stringOrNull("target_date"), PlanTag.parse(p.stringOrNull("tag"))),
                    PlanStatus.valueOf(p.string("status")),
                    p.int("version")
                )
                renamed++
            } catch (_: RuleError) {
                // name taken: keep the old one
            }
        }
        return renamed
    }
}
