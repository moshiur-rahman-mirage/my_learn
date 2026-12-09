package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.db.Row
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.ItemRow
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.Link
import com.mylearn.tracker.domain.Priority
import com.mylearn.tracker.domain.TreeExtras
import com.mylearn.tracker.domain.TreeNode
import com.mylearn.tracker.domain.Trees

/** A rule of the item model was broken (the desktop answers 409 Conflict). */
class RuleError(message: String) : RuntimeException(message)

/** learning_item rows and a plan's tree (mobile/src/data/tree.ts). */
object Items {
    const val COLUMNS = "id, external_id, plan_id, parent_id, item_type, name, description, priority, is_completed, " +
        "completed_at, display_order, version"

    /** A checkable leaf: a TOPIC with no children (backend ProgressQueries.IS_LEAF_TOPIC). */
    const val IS_LEAF_TOPIC = " i.item_type = 'TOPIC' AND NOT EXISTS (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id) "

    fun toItem(r: Row) = ItemRow(
        id = r.long("id"),
        externalId = r.string("external_id"),
        planId = r.long("plan_id"),
        parentId = r.longOrNull("parent_id"),
        type = ItemType.valueOf(r.string("item_type")),
        name = r.string("name"),
        description = r.stringOrNull("description"),
        priority = r.stringOrNull("priority")?.let { Priority.valueOf(it) },
        completed = r.long("is_completed") == 1L,
        completedAt = r.stringOrNull("completed_at"),
        displayOrder = r.int("display_order"),
        version = r.int("version")
    )

    fun planItems(db: Db, planId: Long): List<ItemRow> =
        db.all("SELECT $COLUMNS FROM learning_item WHERE plan_id = ?", listOf(planId)).map(::toItem)

    fun get(db: Db, id: Long): ItemRow? = db.first("SELECT $COLUMNS FROM learning_item WHERE id = ?", listOf(id))?.let(::toItem)

    /** A plan's tree extras: one small query per kind of data (backend ItemExtrasQueries). */
    fun planExtras(db: Db, planId: Long): TreeExtras {
        val inPlan = "JOIN learning_item i ON i.id = x.item_id WHERE i.plan_id = ?"
        val p = listOf(planId)
        val links = LinkedHashMap<Long, MutableList<Link>>()
        db.all("SELECT x.id, x.item_id, x.url, x.title FROM item_link x $inPlan ORDER BY x.item_id, x.display_order, x.id", p)
            .forEach {
                links.getOrPut(it.long("item_id")) { mutableListOf() } +=
                    Link(it.long("id"), it.string("url"), it.stringOrNull("title"))
            }
        val tags = LinkedHashMap<Long, MutableList<String>>()
        db.all("SELECT x.item_id, t.name FROM item_tag x JOIN tag t ON t.id = x.tag_id $inPlan ORDER BY lower(t.name)", p)
            .forEach { tags.getOrPut(it.long("item_id")) { mutableListOf() } += it.string("name") }
        return TreeExtras(
            withNotes = db.all("SELECT x.item_id FROM item_note x $inPlan", p).map { it.long("item_id") }.toSet(),
            links = links,
            tags = tags,
            minutes = db.all("SELECT x.item_id, SUM(x.minutes) AS total FROM time_log x $inPlan GROUP BY x.item_id", p)
                .associate { it.long("item_id") to it.int("total") },
            reviewDue = db.all("SELECT x.item_id, x.due_on FROM item_review x $inPlan", p).associate {
                it.long("item_id") to
                    it.string("due_on")
            },
            confidence = db.all("SELECT x.item_id, x.level FROM item_confidence x $inPlan", p).associate {
                it.long("item_id") to
                    it.int("level")
            },
            flashcards = db.all("SELECT x.item_id, COUNT(*) AS n FROM flashcard x $inPlan GROUP BY x.item_id", p)
                .associate { it.long("item_id") to it.int("n") }
        )
    }

    /** A plan's whole roadmap tree with progress and extras. */
    fun loadTree(db: Db, planId: Long): List<TreeNode> = Trees.build(planItems(db, planId), planExtras(db, planId))

    /** Marks the plan as recently active (PlanService.touch); doesn't bump its version. */
    fun touchPlan(db: Db, planId: Long) {
        db.run("UPDATE learning_plan SET updated_at = ? WHERE id = ?", listOf(Dates.nowIso(), planId))
    }

    /**
     * Ticks or unticks a topic (ItemService.setCompletion). Only a TOPIC without children can be completed;
     * ticking schedules its spaced-repetition reviews, unticking cancels them.
     */
    fun setCompletion(db: Db, itemId: Long, completed: Boolean): ItemRow = db.transaction {
        val item = get(db, itemId) ?: throw NoSuchElementException("Item $itemId not found")
        val child = db.first("SELECT 1 FROM learning_item WHERE parent_id = ? LIMIT 1", listOf(itemId))
        if (item.type != ItemType.TOPIC || child != null) {
            throw RuleError("Only topics without sub-items can be completed; progress of '${item.name}' is calculated from its contents")
        }
        val now = Dates.nowIso()
        if (completed && !item.completed) {
            db.run(
                "UPDATE learning_item SET is_completed = 1, completed_at = ?, version = version + 1, updated_at = ? WHERE id = ?",
                listOf(now, now, itemId)
            )
            Reviews.schedule(db, itemId)
        } else if (!completed) {
            if (item.completed) {
                db.run(
                    "UPDATE learning_item SET is_completed = 0, completed_at = NULL, version = version + 1, updated_at = ? WHERE id = ?",
                    listOf(now, itemId)
                )
            }
            Reviews.cancel(db, itemId)
        }
        touchPlan(db, item.planId)
        if (completed) Plans.markStudied(db, item.planId)
        get(db, itemId)!!
    }

    /** Ancestor names, root first (search.ts ancestorNames). */
    fun ancestorNames(db: Db, itemId: Long): List<String> = db.all(
        """WITH RECURSIVE up(id, parent_id, name, depth) AS (
             SELECT id, parent_id, name, 0 FROM learning_item WHERE id = ?
             UNION ALL
             SELECT i.id, i.parent_id, i.name, up.depth + 1 FROM learning_item i JOIN up ON i.id = up.parent_id)
           SELECT name FROM up WHERE depth > 0 ORDER BY depth DESC""",
        listOf(itemId)
    ).map { it.string("name") }
}
