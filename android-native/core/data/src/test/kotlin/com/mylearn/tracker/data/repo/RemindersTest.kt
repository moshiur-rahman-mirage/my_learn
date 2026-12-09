package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.TestDb
import com.mylearn.tracker.data.files.AudioPrefsStore
import com.mylearn.tracker.domain.BackupInterval
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.RangeError
import com.mylearn.tracker.domain.WakeAlarm
import com.mylearn.tracker.domain.WakeOutcome
import java.io.File
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir

/** Database halves of mobile/test/wakeAlarm.test.ts, plus the reminder settings and the audio speed preference. */
class RemindersTest {
    @TempDir
    lateinit var docs: File

    private fun words(n: Int) = List(n) { "word" }.joinToString(" ")

    @Test
    fun `wake alarm stores settings and outcomes, and a finished morning is never downgraded`() {
        val db = TestDb.migrated()
        assertEquals(WakeAlarm.DEFAULT, WakeAlarms.read(db))
        WakeAlarms.save(db, WakeAlarm.DEFAULT.copy(enabled = true, hour = 6, planIds = listOf(3)))
        val back = WakeAlarms.read(db)
        assertEquals(Triple(true, 6, listOf(3L)), Triple(back.enabled, back.hour, back.planIds))
        assertThrows<RangeError> { WakeAlarms.save(db, WakeAlarm.DEFAULT.copy(enabled = true, days = emptyList())) }

        WakeAlarms.recordOutcome(db, "2026-12-07", WakeOutcome.SKIPPED)
        WakeAlarms.recordOutcome(db, "2026-12-08", WakeOutcome.DONE)
        WakeAlarms.recordOutcome(db, "2026-12-08", WakeOutcome.GAVE_UP)
        WakeAlarms.recordOutcome(db, "bad", WakeOutcome.DONE)
        assertEquals(mapOf("2026-12-07" to WakeOutcome.SKIPPED, "2026-12-08" to WakeOutcome.DONE), WakeAlarms.outcomes(db, "2026-12-01"))
        assertEquals(mapOf("2026-12-08" to WakeOutcome.DONE), WakeAlarms.outcomes(db, "2026-12-08"))
    }

    @Test
    fun `morning reading comes from the chosen plans, unread and light first, else any Short Read`() {
        val db = TestDb.migrated()
        val light = Structure.createPlan(db, PlanInput("Light"))
        val heavy = Structure.createPlan(db, PlanInput("Heavy"))
        val short1 = Structure.createItem(db, light, ItemInput("Short one", ItemType.TOPIC), null)
        val long1 = Structure.createItem(db, light, ItemInput("Long one", ItemType.TOPIC), null)
        val other = Structure.createItem(db, heavy, ItemInput("Other", ItemType.TOPIC), null)
        Notes.save(db, short1, words(300))
        Notes.save(db, long1, words(5000))
        Notes.save(db, other, words(200))
        assertEquals(listOf("Heavy" to 1, "Light" to 2), WakeAlarms.plans(db).map { it.name to it.notes })
        assertEquals(short1, ShortReads.pickWakeRead(db, listOf(light), emptyList(), 10)?.itemId)
        assertEquals(long1, ShortReads.pickWakeRead(db, listOf(light), listOf(short1), 10)?.itemId)
        ShortReads.markRead(db, short1)
        assertEquals(long1, ShortReads.pickWakeRead(db, listOf(light), emptyList(), 60)?.itemId)
        assertEquals(other, ShortReads.pickWakeRead(db, emptyList(), emptyList(), 10)?.itemId)
        assertEquals(other, ShortReads.pickWakeRead(db, listOf(light), listOf(short1, long1), 10)?.itemId)
    }

    @Test
    fun `morning plans are added and removed without touching the rest of the settings`() {
        val db = TestDb.migrated()
        val a = Structure.createPlan(db, PlanInput("A"))
        val b = Structure.createPlan(db, PlanInput("B"))
        WakeAlarms.save(db, WakeAlarm.DEFAULT.copy(enabled = true, hour = 6))
        WakeAlarms.setMorningPlan(db, a, true)
        WakeAlarms.setMorningPlan(db, b, true)
        WakeAlarms.setMorningPlan(db, a, true)
        assertEquals(listOf(a, b), WakeAlarms.read(db).planIds)
        WakeAlarms.setMorningPlan(db, a, false)
        assertFalse(WakeAlarms.isMorningPlan(db, a))
        assertTrue(WakeAlarms.isMorningPlan(db, b))
        assertEquals(6, WakeAlarms.read(db).hour)
        assertNull(WakeAlarms.savedArticlesPlanId(db))
        SavedArticles.ensurePlan(db)
        assertEquals("Saved articles", WakeAlarms.plans(db).first().name)
        assertTrue(WakeAlarms.plans(db).first().saved)
    }

    @Test
    fun `daily reminder and backup reminder settings`() {
        val db = TestDb.migrated()
        assertEquals(DailyReminderSettings(false, 20, 0), DailyReminders.read(db))
        DailyReminders.save(db, DailyReminderSettings(true, 7, 30))
        assertEquals(DailyReminderSettings(true, 7, 30), DailyReminders.read(db))
        assertThrows<RangeError> { DailyReminders.save(db, DailyReminderSettings(true, 24, 0)) }
        db.run("UPDATE app_meta SET value = 'x' WHERE key = 'pref_daily_reminder_hour'")
        assertThrows<RangeError> { DailyReminders.read(db) }

        val now = Instant.parse("2026-12-08T10:00:00Z")
        assertEquals(BackupStatus(BackupInterval.OFF, null, null, false), BackupReminders.status(db, now))
        BackupReminders.saveInterval(db, BackupInterval.WEEKLY, now.minusSeconds(8 * 86_400))
        assertTrue(BackupReminders.status(db, now).due)
        BackupReminders.recordSnapshotDone(db, now)
        val s = BackupReminders.status(db, now)
        assertEquals(now, s.last)
        assertFalse(s.due)
    }

    @Test
    fun `the audio speed preference is kept and normalised`() {
        val prefs = AudioPrefsStore(docs)
        assertEquals(1.0, prefs.speed())
        prefs.saveSpeed(1.25)
        assertEquals(1.25, AudioPrefsStore(docs).speed())
        File(docs, "books/audio-prefs.json").writeText("{\"speed\": 9}")
        assertEquals(3.0, prefs.speed())
    }
}
