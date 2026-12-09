package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.TestDb
import com.mylearn.tracker.domain.CelebrationKind
import com.mylearn.tracker.domain.CelebrationSnapshot
import com.mylearn.tracker.domain.ItemType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The database half of Celebrations.tsx (checkMilestones) and its app_meta JSON. */
class MilestonesTest {
    @Test
    fun `the first check records quietly, then each milestone is announced once`() {
        val db = TestDb.migrated()
        val plan = Structure.createPlan(db, PlanInput("P"))
        val a = Structure.createItem(db, plan, ItemInput("A", ItemType.TOPIC), null)
        // a topic ticked the moment it was created counts as imported, not as your work
        db.run("UPDATE learning_item SET created_at = '2020-01-01T00:00:00.000Z'")

        assertEquals(emptyList<Any>(), Milestones.check(db, 10))
        Items.setCompletion(db, a, true)
        val found = Milestones.check(db, 10)
        assertTrue(found.any { it.kind == CelebrationKind.BADGE && it.title.contains("First step") }, found.toString())
        assertEquals(emptyList<Any>(), Milestones.check(db, 10))
        // unticking and ticking again is not news
        Items.setCompletion(db, a, false)
        Milestones.check(db, 10)
        Items.setCompletion(db, a, true)
        assertEquals(emptyList<Any>(), Milestones.check(db, 10))
    }

    @Test
    fun `reads and writes the RN app's JSON`() {
        val rn = """{"level":3,"badges":["first-step","topics-10"],"known":["first-step"],"goalDay":"2026-12-08"}"""
        val s = Milestones.decode(rn)!!
        assertEquals(CelebrationSnapshot(3, listOf("first-step", "topics-10"), listOf("first-step"), "2026-12-08"), s)
        assertEquals(rn, Milestones.encode(s))
        // older snapshots had no `known`; JSON.stringify writes null for a missing goal day
        assertEquals(CelebrationSnapshot(1, emptyList(), null, null), Milestones.decode("""{"level":1,"badges":[],"goalDay":null}"""))
        assertNull(Milestones.decode("""{"level":"x","badges":[]}"""))
        assertNull(Milestones.decode("""{"level":1}"""))
        assertNull(Milestones.decode("not json"))
    }
}
