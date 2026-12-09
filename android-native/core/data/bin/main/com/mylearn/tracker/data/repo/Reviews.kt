package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.domain.Dates

data class DueReview(
    val itemId: Long,
    val name: String,
    val planId: Long,
    val planName: String,
    val parentName: String?,
    /** 1-based number of this review */
    val review: Int,
    val of: Int,
    val dueOn: String
)

data class ReviewResult(val finished: Boolean, val nextDue: String?)

/** Spaced review of ticked topics (mobile/src/data/reviews.ts). */
object Reviews {
    /** A ticked topic comes back for review after 1, 7 and 30 days (ReviewService.INTERVALS). */
    val INTERVALS = listOf(1, 7, 30)

    fun schedule(db: Db, itemId: Long) {
        db.run(
            "INSERT OR REPLACE INTO item_review (item_id, stage, due_on, last_reviewed_at) VALUES (?, 0, ?, NULL)",
            listOf(itemId, Dates.addDays(Dates.today(), INTERVALS[0]))
        )
    }

    fun cancel(db: Db, itemId: Long) {
        db.run("DELETE FROM item_review WHERE item_id = ?", listOf(itemId))
    }

    fun due(db: Db): List<DueReview> = db.all(
        """SELECT r.item_id, r.stage, r.due_on, i.name, i.plan_id, p.name AS plan_name,
                  (SELECT pi.name FROM learning_item pi WHERE pi.id = i.parent_id) AS parent_name
           FROM item_review r
           JOIN learning_item i ON i.id = r.item_id
           JOIN learning_plan p ON p.id = i.plan_id
           WHERE p.status = 'ACTIVE' AND r.due_on <= ?
           ORDER BY r.due_on, lower(p.name), i.id""",
        listOf(Dates.today())
    ).map {
        DueReview(
            it.long("item_id"),
            it.string("name"),
            it.long("plan_id"),
            it.string("plan_name"),
            it.stringOrNull("parent_name"),
            it.int("stage") + 1,
            INTERVALS.size,
            it.string("due_on")
        )
    }

    /** Remembered: on to the next interval, or finished after the last. Forgot: starts over (ReviewService.review). */
    fun review(db: Db, itemId: Long, remembered: Boolean): ReviewResult = db.transaction {
        val row = db.first("SELECT stage FROM item_review WHERE item_id = ?", listOf(itemId))
            ?: throw NoSuchElementException("No review scheduled for item $itemId")
        val next = if (remembered) row.int("stage") + 1 else 0
        if (next >= INTERVALS.size) {
            db.run("DELETE FROM item_review WHERE item_id = ?", listOf(itemId))
            ReviewResult(true, null)
        } else {
            val due = Dates.addDays(Dates.today(), INTERVALS[next])
            db.run(
                "UPDATE item_review SET stage = ?, due_on = ?, last_reviewed_at = ? WHERE item_id = ?",
                listOf(next, due, Dates.nowIso(), itemId)
            )
            ReviewResult(false, due)
        }
    }
}
