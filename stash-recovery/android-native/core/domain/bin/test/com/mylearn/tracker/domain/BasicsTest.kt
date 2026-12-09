package com.mylearn.tracker.domain

import java.time.Instant
import java.time.LocalDateTime
import kotlin.math.hypot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource

/** Ports of mobile/test/regions.test.ts, pace.test.ts (pure part) and the tempFiles case, plus the basics. */
class BasicsTest {
    companion object {
        // The plan names on the author's phone (snapshot of 2026-12-05) and the region each belongs in.
        @JvmStatic
        fun expected() = listOf(
            "PKSF STUDY PLAN" to "CS", "aws-saa-plan" to "CS", "DSA" to "CS", "JAVA SPRING BOOT" to "CS",
            "math-02-algebra-functions" to "MATH", "math-05-calculus" to "MATH", "math-03-geometry" to "MATH",
            "math-06-statistics-probability" to "MATH", "math-08-multivariable-de" to "MATH", "math-07-linear-algebra" to "MATH",
            "math-01-numbers-arithmetic" to "MATH", "Trigonometry" to "MATH", "Tony Bells Accounting Foundations" to "FINANCE",
            "NodeJs" to "CS", "Engineering Manager Learning Plan" to "BUSINESS", "Software Architect Learning Plan" to "CS",
            "Odoo 19 Developer Learning Roadmap" to "CS", "ielts-reading-plan" to "LANGUAGE", "System Design" to "CS",
            "ielts-writing-plan" to "LANGUAGE", "bi-analyst-learning-plan-with-notes" to "CS", "ai-engineering-plan" to "CS",
            "devops-k8s-plan" to "CS", "personal-finance-plan" to "FINANCE", "app-security-plan" to "CS",
            "people-skills-plan" to "BUSINESS", "world-history-plan" to "HUMANITIES", "critical-thinking-plan-notes" to "HUMANITIES",
            "business-analysis-plan" to "BUSINESS", "erp-architecture-plan" to "BUSINESS", "product-management-plan" to "BUSINESS",
            "data-engineering-plan" to "CS", "it-grc-plan" to "BUSINESS", "Saved articles" to "OTHER",
            "financial-accounting-beginner-plan" to "FINANCE", "intermediate-accounting-1-plan" to "FINANCE"
        ).map { org.junit.jupiter.params.provider.Arguments.of(it.first, it.second) }

        fun plan(name: String, completed: Int, total: Int, tag: PlanTag? = null) = Plan(
            id = 1, externalId = name, name = name, description = null, status = PlanStatus.ACTIVE, targetDate = null, tag = tag,
            version = 1, createdAt = "", updatedAt = "", progress = Progresses.of(completed, total), pace = null
        )
    }

    @ParameterizedTest
    @MethodSource("expected")
    fun `regionOf`(name: String, region: String) {
        assertEquals(region, Regions.regionOf(name, null).id.name)
    }

    @Test
    fun `regionStats sums topics per region and leaves empty regions out`() {
        val s = Regions.regionStats(listOf(plan("DSA", 2, 370), plan("NodeJs", 3, 36), plan("Calculus", 0, 61)))
        assertEquals(listOf(PlanTag.CS, PlanTag.MATH), s.map { it.def.id })
        val soft = s.first { it.def.id == PlanTag.CS }
        assertEquals(406, soft.topics)
        assertEquals(5, soft.done)
        assertEquals(5.0 / 406, soft.pct, 1e-9)
    }

    @Test
    fun `regionStats groups by the chosen tag, falling back to the name guess`() {
        val s = Regions.regionStats(
            listOf(
                plan("DSA", 1, 10, PlanTag.MATH),
                plan("Calculus", 0, 5),
                plan("Mystery", 0, 1, PlanTag.SCIENCE),
                plan("Mystery 2", 0, 1)
            )
        )
        assertEquals(listOf(PlanTag.MATH to 2, PlanTag.SCIENCE to 1, PlanTag.OTHER to 1), s.map { it.def.id to it.plans.size })
    }

    @Test
    fun `regionStats handles a region with no topics`() {
        assertEquals(0.0, Regions.regionStats(listOf(plan("Calculus", 0, 0)))[0].pct)
    }

    @Test
    fun `prettyPlanName makes file-style names readable and leaves typed names alone`() {
        assertEquals("Financial accounting beginner", Regions.prettyPlanName("financial-accounting-beginner-plan"))
        assertEquals("BI analyst learning", Regions.prettyPlanName("bi-analyst-learning-plan-with-notes"))
        assertEquals("ERP architecture", Regions.prettyPlanName("erp-architecture-plan"))
        assertEquals("AWS SAA", Regions.prettyPlanName("aws-saa-plan"))
        assertEquals("Math 05 calculus", Regions.prettyPlanName("math-05-calculus"))
        assertEquals("Critical thinking", Regions.prettyPlanName("critical-thinking-plan-notes"))
        assertEquals("Odoo 19 Developer Learning Roadmap", Regions.prettyPlanName("Odoo 19 Developer Learning Roadmap"))
        assertEquals("NodeJs", Regions.prettyPlanName("NodeJs"))
        assertEquals("DSA", Regions.prettyPlanName("DSA"))
    }

    @Test
    fun `map layout - one region per tag inside the map, bubbles never overlap`() {
        assertEquals(8, Regions.REGIONS.size)
        val r = Regions.bubbleRadius(1e9) + 9
        for (g in Regions.REGIONS) {
            assertTrue(g.x >= r && g.x <= 390 - r && g.y >= r && g.y <= 480 - r - 24, g.id.name)
        }
        val big = Regions.bubbleRadius(1e9)
        for (i in Regions.REGIONS.indices) {
            for (j in i + 1 until Regions.REGIONS.size) {
                val a = Regions.REGIONS[i]
                val b = Regions.REGIONS[j]
                assertTrue(hypot((a.x - b.x).toDouble(), (a.y - b.y).toDouble()) > big * 2 + 18, "${a.id} / ${b.id}")
            }
        }
    }

    private val t = "2026-11-25"

    @Test
    fun `pace is null without a target date`() {
        assertNull(Pace.of(null, Progresses.of(1, 10), 4, t))
    }

    @Test
    fun `pace counts the target day itself and needs remaining times 7 over days per week`() {
        val p = Pace.of("2026-12-04", Progresses.of(10, 30), 28, t)!!
        assertEquals(listOf(10, 20), listOf(p.daysLeft, p.remaining))
        assertEquals(14.0, p.perWeekNeeded)
        assertEquals(7.0, p.perWeekRecent)
        assertEquals(PaceStatus.BEHIND, p.status)
        assertEquals("2026-12-14", p.projectedFinish)
    }

    @Test
    fun `pace is on track when the recent rate finishes by the target day`() {
        val p = Pace.of("2026-12-31", Progresses.of(25, 30), 28, t)!!
        assertEquals(PaceStatus.ON_TRACK, p.status)
        assertEquals("2026-11-29", p.projectedFinish)
    }

    @Test
    fun `pace overdue, done and no topics`() {
        val o = Pace.of("2026-11-20", Progresses.of(1, 5), 0, t)!!
        assertEquals(listOf(0, null, null), listOf(o.daysLeft, o.perWeekNeeded, o.projectedFinish))
        assertEquals(PaceStatus.OVERDUE, o.status)
        val d = Pace.of("2026-12-31", Progresses.of(5, 5), 0, t)!!
        assertEquals(PaceStatus.DONE to 0, d.status to d.remaining)
        assertEquals(PaceStatus.NO_TOPICS, Pace.of("2026-12-31", Progresses.of(0, 0), 0, t)!!.status)
    }

    @Test
    fun `target day today is 1 day left, no recent work is behind`() {
        val p = Pace.of(t, Progresses.of(0, 3), 0, t)!!
        assertEquals(1, p.daysLeft)
        assertEquals(21.0, p.perWeekNeeded)
        assertEquals(PaceStatus.BEHIND, p.status)
        assertNull(p.projectedFinish)
    }

    @Test
    fun `pace rounds weekly rates to one decimal`() {
        assertEquals(1.3, Pace.of("2026-12-31", Progresses.of(0, 10), 5, t)!!.perWeekRecent)
        assertEquals(2, Dates.daysBetween("2026-03-28", "2026-03-30"))
    }

    @Test
    fun `stale share files`() {
        val now = LocalDateTime.of(2026, 12, 6, 12, 0, 0)
        val names = listOf(
            "Tomo-snapshot-2026-12-06-0715.tomo",
            "Tomo-snapshot-2026-12-06-1130.tomo",
            "learning-tracker-phone-2026-12-05-210000.db",
            "learning-tracker-phone-2026-12-06-113000.db",
            "snapshot-db.sqlite",
            "pre-restore.db",
            "picked-backup.db"
        )
        assertEquals(
            listOf("Tomo-snapshot-2026-12-06-0715.tomo", "learning-tracker-phone-2026-12-05-210000.db"),
            TempFiles.staleShareFiles(names, now)
        )
        assertEquals(LocalDateTime.of(2026, 12, 6, 7, 15, 0), TempFiles.madeAt("Tomo-snapshot-2026-12-06-0715.tomo"))
        assertNull(TempFiles.madeAt("notes.txt"))
    }

    @Test
    fun `dates`() {
        assertEquals("2026-03-01", Dates.addDays("2026-02-28", 1))
        assertEquals("2025-12-31", Dates.addDays("2026-01-01", -1))
        assertEquals("2026-11-25", Dates.today(LocalDateTime.of(2026, 11, 25, 23, 59)))
        assertEquals("2026-11-25T10:00:00.000Z", Dates.nowIso(Instant.parse("2026-11-25T10:00:00Z")))
        assertEquals("2026-11-25T10:00:00.120Z", Dates.iso(Instant.parse("2026-11-25T10:00:00.12Z")))
    }

    @Test
    fun `progress and tree`() {
        assertEquals(Progress(2, 3, 66.7), Progresses.of(2, 3))
        assertEquals("67%", Progresses.percentShort(Progresses.of(2, 3)))
        assertEquals("1%", Progresses.percentShort(Progresses.of(1, 1000)))
        assertEquals("99%", Progresses.percentShort(Progresses.of(999, 1000)))
        assertEquals("66.7%", Progresses.percentLabel(Progresses.of(2, 3)))
        assertEquals("50%", Progresses.percentLabel(Progresses.of(1, 2)))
        fun row(id: Long, parent: Long?, type: ItemType, done: Boolean = false, order: Int = 0) =
            ItemRow(id, "e$id", 1, parent, type, "n$id", null, null, done, if (done) "x" else null, order, 1)
        val tree = Trees.build(
            listOf(
                row(1, null, ItemType.MODULE),
                row(2, 1, ItemType.TOPIC, done = true, order = 1),
                row(3, 1, ItemType.TOPIC, order = 0),
                row(4, null, ItemType.MODULE, order = 1),
                row(5, null, ItemType.TOPIC, done = true, order = 2)
            ),
            TreeExtras(minutes = mapOf(2L to 10, 3L to 5, 1L to 1))
        )
        assertEquals(listOf(1L, 4L, 5L), tree.map { it.id })
        assertEquals(listOf(3L, 2L), tree[0].children.map { it.id })
        assertEquals(Progresses.of(1, 2), tree[0].progress)
        assertEquals(16, tree[0].totalMinutes)
        assertEquals(2, tree[0].descendantCount)
        assertEquals(Progresses.NONE, tree[1].progress) // empty module: N/A
        assertEquals(listOf(1L, 3L, 2L, 4L, 5L), Trees.walk(tree).map { it.id }.toList())
        assertEquals(listOf(1L), Trees.findWithPath(tree, 2)!!.path.map { it.id })
    }

    @Test
    fun `text helpers behave like Java`() {
        assertEquals("a b", Text.htmlToPlainText("<p>a</p>&nbsp;<b>b</b>"))
        assertEquals("one\n\ntwo\nthree", Text.htmlToLines("<p>one</p><p>two<br>three</p>"))
        assertEquals("x y", Text.wikiKey("  X \t Y "))
        assertEquals(" a", Text.javaStrip("  a ")) // NBSP is not Java white space
        assertEquals("A", Text.htmlToPlainText("&#65;"))
        assertEquals(64, Codec.sha256Hex("abc").length)
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Codec.sha256Hex("abc"))
    }
}
