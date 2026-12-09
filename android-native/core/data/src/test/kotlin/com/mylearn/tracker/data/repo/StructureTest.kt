package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.db.TestDb
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.PlanStatus
import com.mylearn.tracker.domain.Priority
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Ports of structure.test.ts, structureHelpers.test.ts, extras.test.ts and itemDetail.test.ts. */
class StructureTest {
    private class Setup(val db: Db, val planId: Long, val mod: Long, val a: Long, val b: Long, val c: Long)

    private fun topic(name: String) = ItemInput(name, ItemType.TOPIC)

    private fun setup(): Setup {
        val db = TestDb.migrated()
        val planId = Structure.createPlan(db, PlanInput("Java"))
        val mod = Structure.createItem(db, planId, ItemInput("Collections", ItemType.MODULE), null)
        return Setup(
            db,
            planId,
            mod,
            Structure.createItem(db, planId, topic("A"), mod),
            Structure.createItem(db, planId, topic("B"), mod),
            Structure.createItem(db, planId, topic("C"), mod)
        )
    }

    private fun order(db: Db, parentId: Long?, planId: Long? = null) = db.all(
        "SELECT name, display_order FROM learning_item WHERE parent_id IS ? AND (? IS NULL OR plan_id = ?) ORDER BY display_order",
        listOf(parentId, planId, planId)
    ).map { "${it.long("display_order")}:${it.string("name")}" }

    private fun version(db: Db, id: Long) = db.first("SELECT version FROM learning_item WHERE id = ?", listOf(id))!!.int("version")

    private fun row(db: Db, sql: String, vararg p: Any?) = db.first(sql, p.toList())?.toMap()

    @Test
    fun `creates at the end or at a position, gapless`() {
        val s = setup()
        assertEquals(listOf("0:A", "1:B", "2:C"), order(s.db, s.mod))
        Structure.createItem(s.db, s.planId, topic("First"), s.mod, 0)
        assertEquals(listOf("0:First", "1:A", "2:B", "3:C"), order(s.db, s.mod))
        assertTrue(
            assertThrows<RuleError> {
                Structure.createItem(s.db, s.planId, topic("X"), s.mod, 9)
            }.message!!.contains("out of range")
        )
        assertTrue(assertThrows<RuleError> { Structure.createItem(s.db, s.planId, topic("  "), s.mod) }.message!!.contains("Enter a name"))
    }

    @Test
    fun `new items get a UUID and are recorded for sync`() {
        val s = setup()
        val ext = s.db.first("SELECT external_id FROM learning_item WHERE id = ?", listOf(s.a))!!.string("external_id")
        assertTrue(Regex("^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$").matches(ext), ext)
        assertEquals(mapOf("deleted" to 0L), row(s.db, "SELECT deleted FROM sync_change WHERE entity = 'item' AND key = ?", ext))
    }

    @Test
    fun `a ticked leaf that gains a child loses its tick and review`() {
        val s = setup()
        Items.setCompletion(s.db, s.a, true)
        Structure.createItem(s.db, s.planId, topic("Sub"), s.a)
        assertEquals(
            mapOf("is_completed" to 0L, "completed_at" to null),
            row(s.db, "SELECT is_completed, completed_at FROM learning_item WHERE id = ?", s.a)
        )
        assertNull(row(s.db, "SELECT 1 FROM item_review WHERE item_id = ?", s.a))
    }

    @Test
    fun `updates with the version last read, stale refused, module drops the tick`() {
        val s = setup()
        val v = version(s.db, s.a)
        Structure.updateItem(s.db, s.a, ItemInput(" ArrayList ", ItemType.TOPIC, "  dynamic array ", Priority.MUST), v)
        assertEquals(
            mapOf("name" to "ArrayList", "description" to "dynamic array", "priority" to "MUST", "version" to (v + 1).toLong()),
            row(s.db, "SELECT name, description, priority, version FROM learning_item WHERE id = ?", s.a)
        )
        assertThrows<StaleError> { Structure.updateItem(s.db, s.a, topic("Again"), v) }

        Items.setCompletion(s.db, s.b, true)
        Structure.updateItem(s.db, s.b, ItemInput("B", ItemType.MODULE), version(s.db, s.b))
        assertEquals(mapOf("is_completed" to 0L), row(s.db, "SELECT is_completed FROM learning_item WHERE id = ?", s.b))
        assertNull(row(s.db, "SELECT 1 FROM item_review WHERE item_id = ?", s.b))
    }

    @Test
    fun `moves with the subtree, renumbering both sides, refuses cycles and other plans`() {
        val s = setup()
        val other = Structure.createItem(s.db, s.planId, ItemInput("Maps", ItemType.MODULE), null)
        Structure.createItem(s.db, s.planId, topic("A child"), s.a)
        Structure.moveItem(s.db, s.a, other)
        assertEquals(listOf("0:B", "1:C"), order(s.db, s.mod))
        assertEquals(listOf("0:A"), order(s.db, other))
        assertEquals(listOf("0:A child"), order(s.db, s.a))
        Structure.moveItem(s.db, s.b, null, 0)
        assertEquals(listOf("0:B", "1:Collections", "2:Maps"), order(s.db, null, s.planId))

        val t = setup()
        val sub = Structure.createItem(t.db, t.planId, topic("Deep"), t.a)
        assertTrue(assertThrows<RuleError> { Structure.moveItem(t.db, t.mod, t.mod) }.message!!.contains("its own parent"))
        assertTrue(assertThrows<RuleError> { Structure.moveItem(t.db, t.mod, sub) }.message!!.contains("into its own sub-item 'Deep'"))
        assertThrows<RuleError> { Structure.moveItem(t.db, t.a, sub) }
        val p2 = Structure.createPlan(t.db, PlanInput("Other"))
        val foreign = Structure.createItem(t.db, p2, ItemInput("F", ItemType.MODULE), null)
        assertTrue(assertThrows<RuleError> { Structure.moveItem(t.db, t.a, foreign) }.message!!.contains("different plan"))
    }

    @Test
    fun `reorders, only moved rows get a new version`() {
        val s = setup()
        val (va, vb, vc) = listOf(s.a, s.b, s.c).map { version(s.db, it) }
        Structure.reorderItem(s.db, s.c, 0)
        assertEquals(listOf("0:C", "1:A", "2:B"), order(s.db, s.mod))
        assertEquals(listOf(va + 1, vb + 1, vc + 1), listOf(s.a, s.b, s.c).map { version(s.db, it) })
        Structure.reorderItem(s.db, s.a, 1)
        assertEquals(va + 1, version(s.db, s.a))
        assertTrue(assertThrows<RuleError> { Structure.reorderItem(s.db, s.a, 5) }.message!!.contains("out of range"))
    }

    @Test
    fun `deletes a subtree and closes the gap`() {
        val s = setup()
        val sub = Structure.createItem(s.db, s.planId, topic("Sub"), s.a)
        Structure.deleteItem(s.db, sub)
        Items.setCompletion(s.db, s.a, true)
        Structure.deleteItem(s.db, s.b)
        assertEquals(listOf("0:A", "1:C"), order(s.db, s.mod))
        Structure.deleteItem(s.db, s.mod)
        assertEquals(mapOf("n" to 0L), row(s.db, "SELECT COUNT(*) AS n FROM learning_item WHERE plan_id = ?", s.planId))
    }

    @Test
    fun `plans - unique names, archive, stale, delete with tombstones`() {
        val db = TestDb.migrated()
        Structure.createPlan(db, PlanInput(" Spring Boot ", targetDate = "2027-01-31"))
        val first = Plans.list(db)[0]
        assertEquals(Triple("Spring Boot", "2027-01-31", PlanStatus.ACTIVE), Triple(first.name, first.targetDate, first.status))
        assertTrue(assertThrows<RuleError> { Structure.createPlan(db, PlanInput("spring boot")) }.message!!.contains("already exists"))
        assertTrue(
            assertThrows<RuleError> {
                Structure.createPlan(db, PlanInput("X", targetDate = "31/01/2027"))
            }.message!!.contains("YYYY-MM-DD")
        )
        assertTrue(
            assertThrows<RuleError> {
                Structure.createPlan(db, PlanInput("Y", targetDate = "2027-02-31"))
            }.message!!.contains("real date")
        )
        assertThrows<RuleError> { Structure.createPlan(db, PlanInput("Saved Articles")) }

        val id = Structure.createPlan(db, PlanInput("Old"))
        Structure.createPlan(db, PlanInput("Taken"))
        Structure.updatePlan(db, id, PlanInput("New"), PlanStatus.ARCHIVED, 0)
        assertEquals(listOf("New" to 1), Plans.list(db, PlanStatus.ARCHIVED).map { it.name to it.version })
        assertThrows<StaleError> { Structure.updatePlan(db, id, PlanInput("New"), PlanStatus.ACTIVE, 0) }
        assertTrue(
            assertThrows<RuleError> {
                Structure.updatePlan(db, id, PlanInput("TAKEN"), PlanStatus.ACTIVE, 1)
            }.message!!.contains("already exists")
        )
        Structure.updatePlan(db, id, PlanInput("new"), PlanStatus.ACTIVE, 1)

        val s = setup()
        val ext = s.db.first("SELECT external_id FROM learning_plan WHERE id = ?", listOf(s.planId))!!.string("external_id")
        Items.setCompletion(s.db, s.a, true)
        Structure.deletePlan(s.db, s.planId)
        assertEquals(mapOf("n" to 0L), row(s.db, "SELECT COUNT(*) AS n FROM learning_item"))
        assertEquals(mapOf("n" to 0L), row(s.db, "SELECT COUNT(*) AS n FROM item_review"))
        assertEquals(mapOf("deleted" to 1L), row(s.db, "SELECT deleted FROM sync_change WHERE entity = 'plan' AND key = ?", ext))
    }

    @Test
    fun `editing helpers - descendants, positions, move targets`() {
        val db = TestDb.migrated()
        val p = Structure.createPlan(db, PlanInput("P"))
        val m1 = Structure.createItem(db, p, ItemInput("M1", ItemType.MODULE), null)
        val a = Structure.createItem(db, p, topic("A"), m1)
        val a1 = Structure.createItem(db, p, topic("A1"), a)
        Structure.createItem(db, p, topic("A1x"), a1)
        val b = Structure.createItem(db, p, topic("B"), m1)
        Structure.createItem(db, p, ItemInput("M2", ItemType.MODULE), null)
        assertEquals(4, Structure.descendantCount(db, m1))
        assertEquals(0, Structure.descendantCount(db, b))
        assertEquals(SiblingPosition(1, 2), Structure.siblingPosition(db, b))
        assertEquals(listOf("0:Top level of the plan", "1:B", "0:M2"), Structure.moveTargets(db, a).map { "${it.depth}:${it.name}" })
        assertEquals(listOf("M2"), Structure.moveTargets(db, m1).map { it.name })
    }

    // --- extras.test.ts ---
    @Test
    fun `tags normalize, keep spelling, drop unused, sync`() {
        assertEquals(listOf("Interview", "Spring Boot"), Extras.normalizeTags(listOf(" #Interview ", "interview", "Spring  Boot", "")))
        assertTrue(assertThrows<RuleError> { Extras.normalizeTags(listOf("x".repeat(41))) }.message!!.contains("longer than 40"))
        assertTrue(assertThrows<RuleError> { Extras.normalizeTags(List(21) { "t$it" }) }.message!!.contains("at most 20"))

        val s = setup()
        Extras.setTags(s.db, s.a, listOf("Interview", "revise"))
        assertEquals(listOf("Interview"), Extras.setTags(s.db, s.b, listOf("INTERVIEW")))
        Extras.setTags(s.db, s.a, emptyList())
        assertEquals(listOf(TagCount("Interview", 1)), Extras.allTags(s.db))
        assertEquals(mapOf("n" to 3L), row(s.db, "SELECT COUNT(*) AS n FROM sync_change WHERE entity = 'itemTag'"))
    }

    @Test
    fun `links, time and confidence`() {
        assertEquals("https://docs.oracle.com/java", Extras.normalizeUrl(" docs.oracle.com/java "))
        assertTrue(assertThrows<RuleError> { Extras.normalizeUrl("ftp://x.org") }.message!!.contains("Only http"))
        assertTrue(assertThrows<RuleError> { Extras.normalizeUrl("  ") }.message!!.contains("Enter a link"))

        val s = setup()
        Extras.addLink(s.db, s.a, "a.dev", " A ")
        Extras.addLink(s.db, s.a, "https://b.dev", "")
        val links = s.db.all("SELECT id, url, title, display_order FROM item_link WHERE item_id = ? ORDER BY display_order", listOf(s.a))
        assertEquals(
            listOf(listOf("https://a.dev", "A", 0L), listOf("https://b.dev", null, 1L)),
            links.map { listOf(it["url"], it["title"], it["display_order"]) }
        )
        Extras.deleteLink(s.db, links[0].long("id"))
        assertEquals(mapOf("n" to 1L), row(s.db, "SELECT COUNT(*) AS n FROM item_link"))

        Extras.logTime(s.db, s.a, 25)
        Extras.logTime(s.db, s.a, 50)
        assertTrue(assertThrows<RuleError> { Extras.logTime(s.db, s.a, 0) }.message!!.contains("between 1 and 1440"))
        assertThrows<RuleError> { Extras.logTime(s.db, s.a, 1441) }
        val entries = Extras.timeEntries(s.db, s.a)
        assertEquals(listOf(25, 50), entries.map { it.minutes }.sorted())
        Extras.deleteTime(s.db, entries[0].id)
        assertEquals(1, Extras.timeEntries(s.db, s.a).size)

        Items.setCompletion(s.db, s.a, true)
        Reviews.review(s.db, s.a, true)
        val tomorrow = Dates.addDays(Dates.today(), 1)
        assertEquals(tomorrow, Extras.rateConfidence(s.db, s.a, 2))
        assertEquals(mapOf("stage" to 0L, "due_on" to tomorrow), row(s.db, "SELECT stage, due_on FROM item_review WHERE item_id = ?", s.a))
        assertNull(Extras.rateConfidence(s.db, s.a, 5))
        assertNull(Extras.rateConfidence(s.db, s.b, 1))
        assertTrue(assertThrows<RuleError> { Extras.rateConfidence(s.db, s.a, 6) }.message!!.contains("between 1 and 5"))
        Extras.rateConfidence(s.db, s.a, null)
        assertNull(row(s.db, "SELECT * FROM item_confidence WHERE item_id = ?", s.a))
    }

    // --- itemDetail.test.ts ---
    @Test
    fun `item detail collects everything the item screen shows`() {
        val db = TestDb.migrated()
        val plan = Structure.createPlan(db, PlanInput("Java"))
        val m = Structure.createItem(db, plan, ItemInput("Collections", ItemType.MODULE), null)
        val list = Structure.createItem(db, plan, topic("ArrayList"), m)
        val map = Structure.createItem(db, plan, topic("Hash  Map"), m)
        Notes.save(db, list, "See [[hash map]].\n\nQ: Growth?\nA: 1.5x")
        Notes.save(db, map, "Buckets.")
        Items.setCompletion(db, map, true)
        Extras.setTags(db, map, listOf("core"))
        Extras.addLink(db, map, "https://x.dev", "X")
        Extras.logTime(db, map, 50)

        val d = ItemDetail.load(db, map)!!
        assertEquals("Java", d.planName)
        assertEquals(listOf("Collections"), d.path)
        assertTrue(d.checkable)
        assertTrue(d.item.completed)
        assertNotNull(d.reviewDueOn)
        assertEquals(listOf("core"), d.tags)
        assertEquals(listOf("X"), d.links.map { it.title })
        assertEquals(50, d.minutes)
        assertEquals("Buckets.", d.note.content)
        assertEquals(listOf("ArrayList"), d.backlinks.map { it.name })
        assertEquals(listOf("arraylist", "collections", "hash map"), d.planNames.sorted())

        val mod = ItemDetail.load(db, m)!!
        assertFalse(mod.checkable)
        assertEquals(2, mod.childCount)
        assertEquals(1, ItemDetail.load(db, list)!!.flashcards)
        assertNull(ItemDetail.load(db, 9999))
    }

    @Test
    fun `completion rules, reviews and plan progress`() {
        val s = setup()
        assertThrows<RuleError> { Items.setCompletion(s.db, s.mod, true) }
        Items.setCompletion(s.db, s.a, true)
        assertEquals(emptyList<DueReview>(), Reviews.due(s.db)) // first review is tomorrow
        val p = Plans.get(s.db, s.planId)!!
        assertEquals(1 to 3, p.progress.completed to p.progress.total)
        assertEquals(Dates.addDays(Dates.today(), 1), row(s.db, "SELECT due_on FROM item_review WHERE item_id = ?", s.a)!!["due_on"])
        assertEquals(ReviewResult(false, Dates.addDays(Dates.today(), 7)), Reviews.review(s.db, s.a, true))
        assertEquals(ReviewResult(false, Dates.addDays(Dates.today(), 30)), Reviews.review(s.db, s.a, true))
        assertEquals(ReviewResult(true, null), Reviews.review(s.db, s.a, true))
        Items.setCompletion(s.db, s.a, false)
        assertEquals(0, Plans.get(s.db, s.planId)!!.progress.completed)
        assertEquals(listOf("Java"), Plans.list(s.db, search = "jav").map { it.name })
        assertEquals(emptyList<String>(), Plans.list(s.db, search = "python").map { it.name })
    }
}
