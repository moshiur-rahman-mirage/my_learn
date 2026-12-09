package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.db.TestDb
import com.mylearn.tracker.domain.Plan
import com.mylearn.tracker.domain.PlanStatus
import com.mylearn.tracker.domain.Progresses
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Rows inserted straight into a real database (mobile/test/fixtures.ts). */
object Fixtures {
    const val T0 = "2026-11-25T10:00:00.000Z"

    fun insertPlan(db: Db, name: String, status: String = "ACTIVE"): Long = db.run(
        "INSERT INTO learning_plan (name, status, created_at, updated_at) VALUES (?, ?, ?, ?)",
        listOf(name, status, T0, T0)
    ).lastInsertRowId

    fun insertItem(
        db: Db,
        planId: Long,
        name: String,
        type: String,
        parentId: Long? = null,
        order: Int = 0,
        completed: Boolean = false
    ): Long = db.run(
        """INSERT INTO learning_item (external_id, plan_id, parent_id, item_type, name, is_completed, completed_at, display_order, created_at, updated_at)
           VALUES (lower(hex(randomblob(16))), ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
        listOf(planId, parentId, type, name, if (completed) 1 else 0, if (completed) T0 else null, order, T0, T0)
    ).lastInsertRowId
}

/** Port of the database half of mobile/test/tree.test.ts ("plan and tree queries", "plan order by last studied"). */
class PlanQueriesTest {
    @Test
    fun `lists plans by name with leaf progress`() {
        val db = TestDb.migrated()
        val b = Fixtures.insertPlan(db, "beta")
        Fixtures.insertPlan(db, "Alpha")
        val m = Fixtures.insertItem(db, b, "M", "MODULE")
        Fixtures.insertItem(db, b, "T1", "TOPIC", m, completed = true)
        Fixtures.insertItem(db, b, "T2", "TOPIC", m, order = 1)
        Fixtures.insertItem(db, b, "Empty", "MODULE", null, order = 1)
        val plans = Plans.list(db)
        assertEquals(listOf("Alpha", "beta"), plans.map { it.name })
        assertNull(plans[0].progress.percent)
        assertEquals(Progresses.of(1, 2), plans[1].progress)
        assertEquals(Progresses.of(1, 2), Plans.get(db, b)?.progress)
    }

    @Test
    fun `filters by status and search text, weights overall progress`() {
        val db = TestDb.migrated()
        Fixtures.insertPlan(db, "Spring Boot")
        Fixtures.insertPlan(db, "Old stuff", "ARCHIVED")
        Fixtures.insertPlan(db, "Физика")
        assertEquals(listOf("Spring Boot", "Физика"), Plans.list(db, PlanStatus.ACTIVE).map { it.name })
        assertEquals(listOf("Spring Boot"), Plans.list(db, search = "sprin").map { it.name })
        assertEquals(listOf("Физика"), Plans.list(db, search = "физ").map { it.name })
        assertEquals(emptyList<Plan>(), Plans.list(db, search = "100%"))

        val d = TestDb.migrated()
        val a = Fixtures.insertPlan(d, "A")
        val z = Fixtures.insertPlan(d, "Z", "ARCHIVED")
        Fixtures.insertItem(d, a, "a1", "TOPIC", completed = true)
        Fixtures.insertItem(d, a, "a2", "TOPIC")
        Fixtures.insertItem(d, a, "a3", "TOPIC")
        Fixtures.insertItem(d, z, "z1", "TOPIC", completed = true)
        assertEquals(Progresses.of(1, 3), Plans.overallProgress(d))
    }

    @Test
    fun `loads the tree with extras`() {
        val db = TestDb.migrated()
        val p = Fixtures.insertPlan(db, "P")
        val m = Fixtures.insertItem(db, p, "M", "MODULE")
        val t = Fixtures.insertItem(db, p, "T", "TOPIC", m, completed = true)
        val t0 = Fixtures.T0
        db.run("INSERT INTO item_note (item_id, content, format, updated_at) VALUES (?, 'x', 'MARKDOWN', ?)", listOf(t, t0))
        db.run("INSERT INTO tag (name) VALUES ('zeta'), ('Alpha')")
        db.run("INSERT INTO item_tag (item_id, tag_id) SELECT ?, id FROM tag", listOf(t))
        db.run("INSERT INTO time_log (item_id, minutes, logged_at) VALUES (?, 25, ?), (?, 15, ?)", listOf(t, t0, t, t0))
        db.run("INSERT INTO item_review (item_id, stage, due_on) VALUES (?, 0, '2026-11-26')", listOf(t))
        db.run("INSERT INTO item_confidence (item_id, level, rated_at) VALUES (?, 4, ?)", listOf(t, t0))
        db.run(
            "INSERT INTO flashcard (item_id, card_key, question, answer, position, due_on, created_at) VALUES (?, 'k', 'q', 'a', 0, '2026-11-25', ?)",
            listOf(t, t0)
        )
        val mod = Items.loadTree(db, p).single()
        val topic = mod.children[0]
        assertTrue(topic.hasNotes)
        assertEquals(listOf("Alpha", "zeta"), topic.tags)
        assertEquals(40, topic.minutes)
        assertEquals(40, mod.totalMinutes)
        assertEquals("2026-11-26", topic.reviewDueOn)
        assertEquals(4, topic.confidence)
        assertEquals(1, topic.flashcards)
        assertEquals(100.0, mod.progress.percent)
    }

    @Test
    fun `orders by last studied, finished plans last`() {
        fun mk(id: Long, name: String, completed: Int, total: Int) =
            Plan(id, "e$id", name, null, PlanStatus.ACTIVE, null, null, 0, "", "", Progresses.of(completed, total), null)
        val plans = listOf(mk(1, "A", 1, 2), mk(2, "B", 2, 2), mk(3, "C", 0, 3), mk(4, "D", 1, 4))
        val out = Plans.orderByStudied(plans, mapOf(1L to "2026-12-01", 2L to "2026-12-05", 4L to "2026-12-03"))
        assertEquals(listOf("D", "A", "C", "B"), out.map { it.name })
    }
}
