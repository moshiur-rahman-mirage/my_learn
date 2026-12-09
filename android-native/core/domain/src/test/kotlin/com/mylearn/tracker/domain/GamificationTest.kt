package com.mylearn.tracker.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Ports of the pure cases of mobile/test/gamification.test.ts and smallBugs.test.ts. */
class GamificationTest {
    private val zero = LearningTotals()
    private fun lvl(xp: Int) = Gamification.levelOf(xp)
    private fun badges(t: LearningTotals) = Gamification.badgesOf(t)
    private fun List<Badge>.byId(id: String) = first { it.id == id }

    @Test
    fun `levels start at 0, 100, 300, 600, 1000 XP`() {
        assertEquals(listOf(1, 1, 2, 2, 3, 4, 5), listOf(0, 99, 100, 299, 300, 600, 1000).map { lvl(it).level })
        val l = lvl(150)
        assertEquals(listOf(2, 50, 200, 300), listOf(l.level, l.into, l.span, l.nextAt))
        assertEquals(1, lvl(-5).level)
    }

    @Test
    fun `weights topics, notes, reviews, cards and reads`() {
        assertEquals(40 + 15 + 30 + 20, Gamification.xpOf(zero.copy(topicsDone = 2, notes = 1, reviewStages = 3, cardStages = 4)))
        assertEquals(15, Gamification.xpOf(zero.copy(reads = 3)))
    }

    @Test
    fun `badges know what is earned and how close the rest are`() {
        val b = badges(zero.copy(topicsDone = 5, bestStreak = 7))
        assertTrue(b.byId("first-step").earned)
        assertEquals(1.0, b.byId("first-step").progress)
        assertFalse(b.byId("topics-10").earned)
        assertEquals(0.5, b.byId("topics-10").progress)
        assertTrue(b.byId("streak-7").earned)
        assertFalse(b.byId("streak-30").earned)
    }

    @Test
    fun `says an 11-day streak but a 7-day streak`() {
        assertEquals(
            listOf("a", "a", "an", "an", "an", "an", "a", "a", "an", "an", "a"),
            listOf(1L, 7, 8, 11, 18, 80, 100, 110, 11000, 18000, 21).map(Gamification::article)
        )
        assertTrue(Gamification.encouragement(0, 10, 11).message.contains("an 11-day streak"))
    }

    @Test
    fun `encourages according to the goal and streak`() {
        assertEquals("Goal reached!", Gamification.encouragement(10, 10, 4).title)
        assertEquals("7 more to reach today's goal.", Gamification.encouragement(3, 10, 0).message)
        assertEquals("Keep your streak", Gamification.encouragement(0, 10, 5).title)
        assertEquals("Ready to learn?", Gamification.encouragement(0, 10, 0).title)
    }

    @Test
    fun `announces nothing on first run, then level-ups, new badges and the goal once each`() {
        val t0 = zero
        val t1 = zero.copy(topicsDone = 5)
        val first = Celebrations.snapshotOf(lvl(0), badges(t0), false, "2026-12-03", null)
        assertEquals(emptyList<Celebration>(), Celebrations.between(null, first, lvl(0), badges(t0), 0))

        val next = Celebrations.snapshotOf(lvl(100), badges(t1), true, "2026-12-03", first)
        val found = Celebrations.between(first, next, lvl(100), badges(t1), 3)
        assertEquals(listOf(CelebrationKind.LEVEL, CelebrationKind.BADGE, CelebrationKind.GOAL), found.map { it.kind })
        assertTrue(found[1].title.contains("First step"))
        assertTrue(found[2].message.contains("3 days in a row"))

        val same = Celebrations.snapshotOf(lvl(100), badges(t1), true, "2026-12-03", next)
        assertEquals(emptyList<Celebration>(), Celebrations.between(next, same, lvl(100), badges(t1), 3))
        assertEquals("2026-12-03", Celebrations.snapshotOf(lvl(100), badges(t1), false, "2026-12-04", next).goalDay)
    }

    @Test
    fun `has unique ids, four tiers, and is hard - nothing is earned from a small account`() {
        val all = badges(zero)
        assertTrue(all.size >= 35)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(BadgeTier.entries.toSet(), all.map { it.tier }.toSet())
        val you = badges(zero.copy(topicsDone = 313, bestStreak = 9, notes = 40, reads = 60, cardStages = 300, reviewStages = 80))
        assertEquals(emptyList<Badge>(), you.filter { it.earned && (it.tier == BadgeTier.GOLD || it.tier == BadgeTier.PLATINUM) })
    }

    @Test
    fun `every kind of total can earn its top badge`() {
        val big = badges(LearningTotals(10000, 1000, 1000, 10000, 10, 2500, 730, 730))
        assertTrue(big.all { it.earned })
    }

    @Test
    fun `locked badges say where you are and what it takes`() {
        val b = badges(zero.copy(topicsDone = 750)).byId("topics-1000")
        assertFalse(b.earned)
        assertEquals(750, b.value)
        assertEquals(1000, b.target)
        assertEquals(0.75, b.progress)
        assertEquals(BadgeTier.GOLD, b.tier)
    }

    @Test
    fun `all-rounder needs 100 of every one of topics, notes, reads and card stages`() {
        val part = badges(zero.copy(topicsDone = 100, notes = 100, reads = 100, cardStages = 50)).byId("all-rounder")
        assertFalse(part.earned)
        assertEquals(0.5, part.progress)
        assertTrue(badges(zero.copy(topicsDone = 100, notes = 100, reads = 100, cardStages = 100)).byId("all-rounder").earned)
    }

    @Test
    fun `xp and level badges follow the XP`() {
        val b = badges(zero.copy(topicsDone = 2500)) // 50,000 XP = level 32
        assertTrue(b.byId("xp-50000").earned)
        assertTrue(b.byId("level-30").earned)
        assertFalse(b.byId("level-40").earned)
        assertFalse(b.byId("xp-100000").earned)
    }

    @Test
    fun `names the tier in the celebration, hardest badge first`() {
        val t990 = zero.copy(topicsDone = 990)
        val t1000 = zero.copy(topicsDone = 1000)
        val prev = Celebrations.snapshotOf(lvl(Gamification.xpOf(t990)), badges(t990), false, "2026-12-06", null)
        val next = Celebrations.snapshotOf(lvl(Gamification.xpOf(t1000)), badges(t1000), false, "2026-12-06", prev)
        val found = Celebrations.between(prev, next, lvl(Gamification.xpOf(t1000)), badges(t1000), 0).filter {
            it.kind ==
                CelebrationKind.BADGE
        }
        assertEquals("Gold badge: Thousand strong", found[0].title)
        assertEquals(BadgeTier.GOLD, found[0].tier)
        assertTrue(found[0].message.contains("Few get this far"))
    }

    @Test
    fun `does not announce a newly added badge you already qualified for (old snapshot)`() {
        val t = zero.copy(topicsDone = 1100)
        val old = CelebrationSnapshot(level = 3, badges = listOf("first-step", "topics-10"), goalDay = null)
        val next = Celebrations.snapshotOf(lvl(Gamification.xpOf(t)), badges(t), false, "2026-12-06", old)
        val news = Celebrations.between(old, next, lvl(Gamification.xpOf(t)), badges(t), 0).filter { it.kind == CelebrationKind.BADGE }
        assertFalse(news.joinToString(",") { it.title }.contains("Thousand strong"))
        assertTrue("topics-1000" in next.badges)
    }

    @Test
    fun `does not announce a badge again after untick and re-tick`() {
        val earned = badges(zero.copy(topicsDone = 1))
        val none = badges(zero)
        val lv = lvl(0)
        val s0 = Celebrations.snapshotOf(lv, none, false, "2026-12-07", null)
        val s1 = Celebrations.snapshotOf(lv, earned, false, "2026-12-07", s0)
        assertTrue(Celebrations.between(s0, s1, lv, earned, 0).isNotEmpty())
        val s2 = Celebrations.snapshotOf(lv, none, false, "2026-12-07", s1)
        val s3 = Celebrations.snapshotOf(lv, earned, false, "2026-12-07", s2)
        assertEquals(emptyList<Celebration>(), Celebrations.between(s2, s3, lv, earned, 0))
    }

    @Test
    fun `at most three celebrations from one change`() {
        val before = Celebrations.snapshotOf(lvl(0), badges(zero), false, "2026-12-07", null)
        val t = LearningTotals(10000, 1000, 1000, 10000, 10, 2500, 730, 730)
        val after = Celebrations.snapshotOf(lvl(Gamification.xpOf(t)), badges(t), true, "2026-12-07", before)
        val found = Celebrations.between(before, after, lvl(Gamification.xpOf(t)), badges(t), 5)
        assertEquals(Celebrations.MAX, found.size)
        assertEquals(CelebrationKind.LEVEL, found[0].kind)
    }
}
