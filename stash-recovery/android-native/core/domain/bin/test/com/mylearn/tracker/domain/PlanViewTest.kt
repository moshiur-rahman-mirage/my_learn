package com.mylearn.tracker.domain

import kotlin.math.abs
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/** Ports of planName, planPath, visibleRows, planEstimate (pure parts) and search tests. */
class PlanViewTest {
    // --- fixtures (mobile/test/fixtures.ts) ---
    private var nextId = 1L

    private fun row(name: String, type: ItemType, parent: ItemRow? = null, order: Int = 0) =
        ItemRow(nextId++, "ext-$nextId", 1, parent?.id, type, name, null, null, false, null, order, 0)

    private fun done(item: ItemRow) = item.copy(completed = true, completedAt = "2026-11-25T10:00:00.000Z")

    private fun node(
        name: String,
        type: ItemType,
        leaf: Boolean,
        checkable: Boolean = false,
        completed: Boolean = false,
        progress: Progress = Progresses.NONE,
        children: List<TreeNode> = emptyList()
    ): TreeNode {
        val id = nextId++
        return TreeNode(
            id, "e$id", null, type, name, null, null, completed, null, 0, 1, leaf, checkable, progress, 0, false,
            emptyList(), emptyList(), 0, 0, null, null, 0, children
        )
    }

    private fun topic(name: String, completed: Boolean = false) = node(
        name,
        ItemType.TOPIC,
        leaf = true,
        checkable = true,
        completed = completed,
        progress = Progresses.of(if (completed) 1 else 0, 1)
    )

    private fun mod(name: String, children: List<TreeNode>): TreeNode {
        fun leaves(n: TreeNode): List<TreeNode> = if (n.checkable) listOf(n) else n.children.flatMap(::leaves)
        val all = children.flatMap(::leaves)
        return node(
            name,
            ItemType.MODULE,
            leaf = children.isEmpty(),
            progress = Progresses.of(
                all.count {
                    it.completed
                },
                all.size
            ),
            children = children
        )
    }

    private fun level(completed: Int, total: Int) = node("L", ItemType.MODULE, leaf = false, progress = Progresses.of(completed, total))

    // --- planName.test.ts ---
    @Test
    fun `tidyPlanName turns slugs into titles, leaves typed names, never empties`() {
        assertEquals("Critical Thinking", PlanNames.tidy("critical-thinking-plan-notes"))
        assertEquals("Cybersecurity", PlanNames.tidy("cybersecurity-plan"))
        assertEquals("BI Analyst Learning", PlanNames.tidy("BI-ANALYST-LEARNING-PLAN-WITH-NOTES"))
        assertEquals("Personal Finance", PlanNames.tidy("personal_finance_plan"))
        assertEquals("Cs Theory", PlanNames.tidy("cs-theory-plan"))
        assertEquals("Odoo 19 Developer Learning Roadmap", PlanNames.tidy("Odoo 19 Developer Learning Roadmap"))
        assertEquals("System Design", PlanNames.tidy("System Design"))
        assertEquals("Kubernetes", PlanNames.tidy("Kubernetes"))
        assertEquals(false, PlanNames.looksLikeSlug("Spring-Boot basics"))
        assertEquals("Plan", PlanNames.tidy("plan-notes"))
        assertEquals("notes", PlanNames.tidy("notes"))
    }

    // --- planPath.test.ts ---
    @Test
    fun `starsOf thresholds at 25, 60 and 100 percent`() {
        assertEquals(0, PlanPath.starsOf(level(0, 0)))
        assertEquals(
            listOf(0, 0, 1, 1, 2, 2, 3),
            listOf(0 to 4, 1 to 5, 1 to 4, 2 to 5, 3 to 5, 4 to 5, 5 to 5).map {
                PlanPath.starsOf(level(it.first, it.second))
            }
        )
    }

    @Test
    fun `stagesOf`() {
        val a = topic("a")
        val b = topic("b")
        val l = mod("Level", listOf(a, b))
        assertEquals(listOf(PlanPath.Stage(l.id, "Level", listOf(a, b))), PlanPath.stagesOf(l))

        val c = topic("c")
        val d = topic("d")
        val m1 = mod("M1", listOf(c))
        val m2 = mod("M2", listOf(d))
        assertEquals(
            listOf(PlanPath.Stage(m1.id, "M1", listOf(c)), PlanPath.Stage(m2.id, "M2", listOf(d))),
            PlanPath.stagesOf(mod("Level", listOf(m1, m2)))
        )

        val e = topic("e")
        val f = topic("f")
        val m = mod("M", listOf(f))
        val mixed = mod("Level", listOf(m, e))
        val s = PlanPath.stagesOf(mixed)
        assertEquals(listOf("Other topics", "M"), s.map { it.name })
        assertEquals(PlanPath.Stage(mixed.id, "Other topics", listOf(e)), s[0])

        val solo = topic("solo")
        assertEquals(listOf(PlanPath.Stage(solo.id, "solo", listOf(solo))), PlanPath.stagesOf(solo))
        assertEquals(emptyList<PlanPath.Stage>(), PlanPath.stagesOf(mod("empty", emptyList())))

        val g = topic("g")
        val h = topic("h")
        val inner = mod("inner", listOf(h))
        val outer = mod("outer", listOf(g, inner, mod("empty", emptyList())))
        assertEquals(
            listOf(PlanPath.Stage(outer.id, "outer", listOf(g, h))),
            PlanPath.stagesOf(mod("Level", listOf(outer, mod("void", emptyList()))))
        )
    }

    @Test
    fun `currentLevelIndex`() {
        assertEquals(1, PlanPath.currentLevelIndex(listOf(level(2, 2), level(1, 3), level(0, 3))))
        assertEquals(2, PlanPath.currentLevelIndex(listOf(level(2, 2), level(3, 3))))
        assertEquals(3, PlanPath.currentLevelIndex(listOf(level(0, 0), level(2, 2), level(0, 0), level(0, 4))))
        assertEquals(0, PlanPath.currentLevelIndex(emptyList()))
    }

    @ParameterizedTest
    @ValueSource(ints = [320, 360, 412])
    fun `pathPoints stays inside the width`(w: Int) {
        for (p in PlanPath.pathPoints(60, w.toDouble(), 104.0, 70.0)) assertTrue(p.x >= 0 && p.x <= w)
    }

    @Test
    fun `pathPoints spacing, centre, amplitude, empty, reversed`() {
        assertEquals(listOf(70.0, 174.0, 278.0, 382.0, 486.0), PlanPath.pathPoints(5, 360.0, 104.0, 70.0).map { it.y })
        val pts = PlanPath.pathPoints(10, 800.0, 104.0, 70.0)
        assertEquals(400.0, pts[0].x)
        pts.forEach { assertTrue(abs(it.x - 400) <= 96) }
        assertEquals(emptyList<PlanPath.Point>(), PlanPath.pathPoints(0, 360.0, 104.0, 70.0))
        val fwd = PlanPath.pathPoints(5, 360.0, 100.0, 70.0)
        val rev = PlanPath.pathPoints(5, 360.0, 100.0, 70.0, reverse = true)
        assertEquals(470.0, rev[0].y)
        assertEquals(70.0, rev[4].y)
        for (i in 1 until 5) assertEquals(100.0, rev[i - 1].y - rev[i].y)
        assertEquals(fwd.map { it.x }, rev.map { it.x })
    }

    @Test
    fun `levelLabel`() {
        assertEquals(PlanPath.Label(3, "Models And Orm"), PlanPath.levelLabel("Phase 3 — Models And Orm", 3))
        assertEquals(PlanPath.Label(12, "Review"), PlanPath.levelLabel("Week 12: Review", 0))
        assertEquals(PlanPath.Label(2, "Limits"), PlanPath.levelLabel("Chapter 2. Limits", 5))
        assertEquals(PlanPath.Label(1, "Foundations"), PlanPath.levelLabel("Foundations", 0))
        assertEquals(PlanPath.Label(4, "Phase 4"), PlanPath.levelLabel("Phase 4", 3))
    }

    // --- visibleRows.test.ts ---
    @Test
    fun `visibleRows`() {
        val m = row("Module", ItemType.MODULE, null, 0)
        val a = done(row("A", ItemType.TOPIC, m, 0))
        val b = row("B", ItemType.TOPIC, m, 1)
        val finished = row("Finished", ItemType.MODULE, null, 1)
        val f1 = done(row("F1", ItemType.TOPIC, finished, 0))
        val loose = row("Loose", ItemType.TOPIC, null, 2)
        val tree = Trees.build(listOf(m, a, b, finished, f1, loose))
        assertEquals(listOf("Module", "Finished", "Loose"), VisibleRows.of(tree, emptySet()).map { it.node.name })
        assertEquals(
            listOf("0:Module", "1:A", "1:B", "0:Finished", "0:Loose"),
            VisibleRows.of(tree, setOf(m.id)).map { "${it.depth}:${it.node.name}" }
        )
        assertEquals(listOf("Module", "B", "Loose"), VisibleRows.of(tree, setOf(m.id, finished.id), hideDone = true).map { it.node.name })
        assertEquals(listOf(false, true, false), tree.map(VisibleRows::isDone))
        assertEquals(listOf(m.id, finished.id), VisibleRows.parentIds(tree))
    }

    // --- planEstimate.test.ts (pure part) ---
    @Test
    fun `formatDuration and summarize`() {
        assertEquals(
            listOf("1 min", "45 min", "1 h", "3 h 20 min", "12 h", "2 d 2 h"),
            listOf(0.0, 45.0, 60.0, 200.0, 12 * 60 + 40.0, 50 * 60.0).map(PlanEstimate::formatDuration)
        )
        assertEquals(PlanEstimate(15.0, 10.0, 2, 1), PlanEstimate.summarize(listOf(false to 10.0, true to 5.0, false to 0.0)))
    }

    // --- search helpers ---
    @Test
    fun `search query and snippets`() {
        assertEquals("\"sprin\"* \"boo\"*", SearchText.toMatchQuery("sprin boo"))
        assertEquals("\"a\"* \"AND\"* \"b\"*", SearchText.toMatchQuery("a AND \"b\" ("))
        assertEquals(null, SearchText.toMatchQuery("  ;;; "))
        assertEquals(10, SearchText.toMatchQuery((1..20).joinToString(" ") { "w$it" })!!.split(' ').size)
        assertEquals(
            listOf(SearchText.Segment("a ", false), SearchText.Segment("hit", true), SearchText.Segment(" b", false)),
            SearchText.segments("a \u0002hit\u0003 b")
        )
        assertEquals(158, SearchText.shorten("x".repeat(200)).length) // 157 + the ellipsis, as in the TS
    }
}
