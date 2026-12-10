package com.mylearn.tracker.domain

import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Port of the pure parts of mobile/test/wakeAlarm.test.ts (storage and the morning pick come with P3). */
class WakeAlarmTest {
    @Test
    fun `ring volume rises gently over the ramp and never jumps`() {
        assertEquals(1f, WakeAlarm.rampVolume(0, 0))
        assertEquals(0.02f, WakeAlarm.rampVolume(0, 120_000), 1e-6f)
        assertEquals(1f, WakeAlarm.rampVolume(120_000, 120_000), 1e-6f)
        assertEquals(1f, WakeAlarm.rampVolume(500_000, 120_000), 1e-6f)
        assertTrue(WakeAlarm.rampVolume(30_000, 120_000) < 0.1f)
        var last = 0f
        for (ms in 0..120_000 step 1_000) {
            val v = WakeAlarm.rampVolume(ms.toLong(), 120_000)
            assertTrue(v >= last && v - last < 0.05f)
            last = v
        }
    }

    private fun on(s: WakeAlarmSettings = WakeAlarm.DEFAULT) = s.copy(enabled = true)

    private fun at(m: Int, d: Int, h: Int, min: Int = 0) = LocalDateTime.of(2026, m, d, h, min)

    @Test
    fun `rings today if still ahead, else tomorrow`() {
        assertEquals(at(12, 8, 5), WakeAlarm.next(at(12, 8, 4, 59), on()))
        assertEquals(at(12, 9, 5), WakeAlarm.next(at(12, 8, 5), on()))
        assertEquals(at(12, 9, 5), WakeAlarm.next(at(12, 8, 22), on()))
    }

    @Test
    fun `only the chosen weekdays, off when disabled or no day`() {
        assertEquals(at(12, 14, 5), WakeAlarm.next(at(12, 11, 6), on().copy(days = listOf(1, 2, 3, 4, 5))))
        assertEquals(at(12, 15, 5), WakeAlarm.next(at(12, 8, 6), on().copy(days = listOf(2))))
        assertNull(WakeAlarm.next(LocalDateTime.now(), WakeAlarm.DEFAULT))
        assertNull(WakeAlarm.next(LocalDateTime.now(), on().copy(days = emptyList())))
    }

    @Test
    fun `skips just the one chosen morning`() {
        val now = at(12, 8, 21)
        val s = on().copy(skipDate = "2026-12-09")
        assertEquals(at(12, 10, 5), WakeAlarm.next(now, s))
        assertEquals(at(12, 9, 5), WakeAlarm.upcoming(now, s))
        assertEquals(at(12, 16, 5), WakeAlarm.next(now, on().copy(days = listOf(3), skipDate = "2026-12-09")))
        assertNull(WakeAlarm.withoutStaleSkip(s, at(12, 10, 6)).skipDate)
        assertSame(s, WakeAlarm.withoutStaleSkip(s, now))
    }

    @Test
    fun `keeps the wall-clock time across a DST change`() {
        val next = WakeAlarm.next(LocalDateTime.of(2026, 3, 28, 22, 0), on().copy(hour = 5, minute = 30))!!
        assertEquals(5 to 30, next.hour to next.minute)
    }

    @Test
    fun `native schedule, damaged settings, validation`() {
        assertEquals(0b1000001, WakeAlarm.daysMask(listOf(0, 6)))
        val n = WakeAlarm.toNativeConfig(on().copy(recheckMinutes = 3, rampSeconds = 0))
        assertEquals(listOf(0x7f.toLong(), 180_000L, 0L, 6L), listOf(n.daysMask.toLong(), n.recheckMs, n.rampMs, n.maxRings.toLong()))

        assertEquals(WakeAlarm.DEFAULT, WakeAlarm.parse(null))
        assertEquals(WakeAlarm.DEFAULT, WakeAlarm.parse("not json"))
        val s = WakeAlarm.parse(
            """{"enabled":true,"hour":30,"minute":15,"days":[1,1,9,3],"readMinutes":7,"planIds":[4,-1,"x"],"skipDate":"soon"}"""
        )
        assertEquals(
            WakeAlarm.DEFAULT.copy(
                enabled = true,
                hour = 5,
                minute = 15,
                days = listOf(1, 3),
                readMinutes = 5,
                planIds = listOf(4L),
                skipDate = null
            ),
            s
        )
        assertThrows<RangeError> { WakeAlarm.validate(on().copy(days = emptyList())) }
        assertThrows<RangeError> { WakeAlarm.validate(on().copy(hour = 24)) }
        // stored JSON reads back the same
        val full = on().copy(
            hour = 6,
            minute = 45,
            days = listOf(1, 5),
            planIds = listOf(3, 9),
            readMinutes = 10,
            skipDate = "2026-12-24",
            vibrate = false
        )
        assertEquals(full, WakeAlarm.parse(WakeAlarm.toJson(full)))
    }

    // --- awake detection ---
    private val t0 = 1_000_000L
    private val fixed = { 0.0 }

    private fun run(s: AwakeState, from: Long, to: Long, tapEvery: Long = 0, foreground: Boolean = true): AwakeState {
        var st = s
        var t = from + 1000
        while (t <= to) {
            if (tapEvery > 0 && (t - from) % tapEvery == 0L) st = WakeAlarm.interact(st, t)
            st = WakeAlarm.tick(st, t, foreground)
            t += 1000
        }
        return st
    }

    private fun start(active: Long = 0) = WakeAlarm.startAwake(t0, active, WakeAlarm.AWAKE, fixed)

    @Test
    fun `credits time while scrolling, falls asleep when idle`() {
        val s = run(start(), t0, t0 + 60_000, tapEvery = 10_000)
        assertNull(s.asleep)
        assertEquals(60_000L, s.activeMs)
        val idle = run(start(), t0, t0 + 60_000)
        assertEquals(AsleepReason.IDLE, idle.asleep)
        assertEquals(45_000L, idle.activeMs)
    }

    @Test
    fun `a check every 90 s - an answer goes on, silence is sleep`() {
        var s = run(start(), t0, t0 + 90_000, tapEvery = 10_000)
        assertEquals(t0 + 90_000, s.checkInShownAt)
        val credited = s.activeMs
        s = run(s, t0 + 90_000, t0 + 100_000, tapEvery = 2_000)
        assertEquals(credited, s.activeMs)
        val answered = WakeAlarm.answerCheckIn(s, t0 + 100_000, WakeAlarm.AWAKE, fixed)
        assertNull(answered.checkInShownAt)
        assertEquals(t0 + 190_000, answered.nextCheckInAt)
        assertEquals(AsleepReason.MISSED_CHECK_IN, run(s, t0 + 100_000, t0 + 111_000, tapEvery = 2_000).asleep)
    }

    @Test
    fun `leaving the app is sleep, a tap wakes it, the time read is kept`() {
        var s = run(start(30_000), t0, t0 + 5_000, tapEvery = 1_000)
        s = WakeAlarm.tick(s, t0 + 6_000, false)
        assertEquals(AsleepReason.LEFT_APP, s.asleep)
        s = WakeAlarm.tick(s, t0 + 600_000, true)
        assertEquals(35_000L, s.activeMs)
        s = WakeAlarm.interact(s, t0 + 600_000)
        assertNull(s.asleep)
        s = WakeAlarm.tick(s, t0 + 601_000, true)
        assertEquals(36_000L, s.activeMs)
    }

    @Test
    fun `long tick gaps are not reading, the emergency dialog holds still`() {
        var s = WakeAlarm.interact(start(), t0 + 20_000)
        s = WakeAlarm.tick(s, t0 + 20_000, true)
        assertEquals(0L, s.activeMs)

        var p = start(10_000)
        var t = t0 + 1000
        while (t <= t0 + 120_000) {
            p = WakeAlarm.pauseAwake(p, t)
            t += 1000
        }
        assertEquals(10_000L, p.activeMs)
        assertNull(p.asleep)
        assertNull(WakeAlarm.tick(p, t0 + 121_000, true).asleep)
    }

    @Test
    fun `scrolls, phrases and history`() {
        assertTrue(WakeAlarm.scrollCounts(0.1, 0.12, 1000))
        assertFalse(WakeAlarm.scrollCounts(0.1, 1.0, 300))
        assertFalse(WakeAlarm.scrollCounts(0.5, 0.5005, 1000))

        val phrase = WakeAlarm.emergencyPhrase { 0.0 }
        assertTrue(WakeAlarm.phraseMatches("  i am AWAKE and choosing to skip. ", phrase))
        assertFalse(WakeAlarm.phraseMatches("i am awake", phrase))

        val h = WakeAlarm.history(mapOf("2026-12-08" to WakeOutcome.DONE, "2026-12-06" to WakeOutcome.GAVE_UP), "2026-12-08")
        assertEquals(7, h.size)
        assertEquals(WakeDay("2026-12-02", null), h[0])
        assertEquals(WakeOutcome.GAVE_UP, h[4].outcome)
        assertEquals(WakeOutcome.DONE, h[6].outcome)
        assertEquals("5:05", WakeAlarm.formatClock(305_400))
    }
}
