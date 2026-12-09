package com.mylearn.tracker.domain

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Ports of the pure cases of mobile/test/today.test.ts. */
class TodayTest {
    private val t0 = "2026-11-25T10:00:00.000Z"

    private var nextId = 1L

    private fun row(
        name: String,
        type: ItemType,
        parent: ItemRow? = null,
        order: Int = 0,
        priority: Priority? = null,
        done: Boolean = false
    ): ItemRow {
        val id = nextId++
        return ItemRow(id, "ext-$id", 1, parent?.id, type, name, null, priority, done, if (done) t0 else null, order, 0)
    }

    @Test
    fun `takes open topics in roadmap order, MUST first, then SHOULD, none, NICE - at most 3`() {
        val m = row("M", ItemType.MODULE)
        val items = listOf(
            m,
            row("nice", ItemType.TOPIC, m, 0, Priority.NICE),
            row("none", ItemType.TOPIC, m, 1),
            row("done must", ItemType.TOPIC, m, 2, Priority.MUST, done = true),
            row("should", ItemType.TOPIC, m, 3, Priority.SHOULD),
            row("must", ItemType.TOPIC, m, 4, Priority.MUST)
        )
        val next = TodayRules.nextTopics(Trees.build(items))
        assertEquals(listOf("must", "should", "none"), next.map { it.name })
        assertEquals(listOf("M"), next[0].path)
    }

    private fun at(day: String, h: Int = 10): String =
        Dates.iso(LocalDateTime.parse("${day}T%02d:00:00".format(h)).atZone(ZoneId.systemDefault()).toInstant())

    private val t = Dates.today()

    @Test
    fun `counts consecutive days ending today or yesterday`() {
        val leaves = listOf(0, -1, -2, -5).map { LeafTimes(at(Dates.addDays(t, -30)), at(Dates.addDays(t, it))) }
        val days = TodayRules.activeDays(leaves)
        assertEquals(3, TodayRules.currentStreak(days, t))
        assertEquals(3, TodayRules.currentStreak(days, Dates.addDays(t, 1))) // tomorrow morning: still alive until the day ends
        assertEquals(3, TodayRules.bestStreak(days))
    }

    @Test
    fun `ignores topics that came in already ticked (an import)`() {
        val created = at(t)
        val imported = LeafTimes(created, Dates.iso(Dates.parseIso(created).plusMillis(2000)))
        assertEquals(0, TodayRules.activeDays(listOf(imported)).size)
    }

    @Test
    fun `completedBetween counts your completions in the range`() {
        val leaves = listOf(
            LeafTimes(at("2026-01-01"), at("2026-12-01")),
            LeafTimes(at("2026-01-01"), at("2026-12-03")),
            LeafTimes(at("2026-12-02"), at("2026-12-02")), // imported
            LeafTimes(at("2026-01-01"), null)
        )
        assertEquals(1, TodayRules.completedBetween(leaves, "2026-12-02", "2026-12-04"))
        assertEquals(2, TodayRules.completedBetween(leaves, "2026-12-01", "2026-12-03"))
    }

    @Test
    fun `best streak finds the longest run`() {
        assertEquals(0, TodayRules.bestStreak(emptySet()))
        assertEquals(3, TodayRules.bestStreak(setOf("2026-12-05", "2026-12-01", "2026-12-06", "2026-12-07", "2026-11-30")))
        assertEquals(0, TodayRules.currentStreak(setOf("2026-12-01"), "2026-12-07"))
    }
}
