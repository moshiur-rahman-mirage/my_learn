package com.mylearn.tracker.domain

import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Ports of dailyReminder, backupReminder, appLock, speechText, bookMarks, bookSafety and readingInfo tests. */
class RemindersMediaTest {
    // --- dailyReminder.test.ts ---
    @Test
    fun `daily reminder cycles shuffled topics, schedules after now, rejects bad settings`() {
        val topics = listOf("one", "two", "three")
        val selected = DailyReminder.shuffledReminderTopics(topics, 7) { 0.0 }
        assertEquals(7, selected.size)
        assertEquals(topics.toSet(), selected.take(3).toSet())
        assertEquals(selected[0], selected[3])

        val now = LocalDateTime.of(2026, 11, 29, 20, 1)
        assertEquals(LocalDateTime.of(2026, 11, 30, 20, 0), DailyReminder.reminderDate(now, 20, 0, 0))
        assertEquals(LocalDateTime.of(2026, 12, 1, 20, 0), DailyReminder.reminderDate(now, 20, 0, 1))
        assertThrows<RangeError> { DailyReminder.reminderDate(LocalDateTime.now(), 24, 0, 0) }
    }

    // --- backupReminder.test.ts ---
    private val zone = ZoneId.systemDefault()

    private fun d(y: Int, m: Int, day: Int, h: Int = 12) = LocalDateTime.of(y, m, day, h, 0).atZone(zone).toInstant()

    @Test
    fun `backup reminder`() {
        assertEquals(BackupInterval.WEEKLY, BackupInterval.parse("weekly"))
        assertEquals(BackupInterval.OFF, BackupInterval.parse("daily"))
        assertEquals(BackupInterval.OFF, BackupInterval.parse(null))

        assertNull(BackupReminder.backupDueAt(null, d(2026, 12, 1), BackupInterval.OFF))
        assertFalse(BackupReminder.isBackupDue(null, d(2026, 12, 1), BackupInterval.WEEKLY, d(2026, 12, 5)))
        assertTrue(BackupReminder.isBackupDue(null, d(2026, 12, 1), BackupInterval.WEEKLY, d(2026, 12, 9)))
        assertFalse(BackupReminder.isBackupDue(null, null, BackupInterval.WEEKLY, d(2026, 12, 9)))
        assertFalse(BackupReminder.isBackupDue(d(2026, 11, 1), d(2026, 1, 1), BackupInterval.MONTHLY, d(2026, 11, 20)))
        assertTrue(BackupReminder.isBackupDue(d(2026, 11, 1), d(2026, 1, 1), BackupInterval.MONTHLY, d(2026, 12, 2)))

        val future = BackupReminder.reminderTimes(d(2026, 12, 1), null, BackupInterval.WEEKLY, d(2026, 12, 2), zone = zone)
        assertEquals(d(2026, 12, 8, 10), future[0])
        assertEquals(4, future.size)
        assertEquals(d(2026, 12, 15, 10), future[1])
        val overdue = BackupReminder.reminderTimes(d(2026, 11, 1), null, BackupInterval.WEEKLY, d(2026, 12, 2, 15), zone = zone)
        assertEquals(d(2026, 12, 3, 10), overdue[0])
        assertEquals(emptyList<Any>(), BackupReminder.reminderTimes(null, null, BackupInterval.OFF, d(2026, 12, 2)))

        val now = d(2026, 12, 20)
        assertEquals(
            listOf("today", "yesterday", "5 days ago", "4 weeks ago", "4 months ago"),
            listOf(d(2026, 12, 20, 8), d(2026, 12, 19), d(2026, 12, 15), d(2026, 11, 20), d(2026, 8, 1)).map {
                BackupReminder.ageLabel(it, now)
            }
        )
    }

    // --- appLock.test.ts ---
    @Test
    fun `app lock PINs, hashing, cooldowns, relock`() {
        listOf("1234", "12345", "123456").forEach { assertNull(AppLock.validatePin(it)) }
        assertTrue(AppLock.validatePin("123")!!.contains("at least"))
        assertTrue(AppLock.validatePin("1234567")!!.contains("at most"))
        assertTrue(AppLock.validatePin("12a4")!!.contains("digits"))
        assertNotNull(AppLock.validatePin(""))

        val rec = AppLock.createPinRecord("4821", "salt1", iterations = 5)
        assertFalse(rec.hash.contains("4821"))
        assertTrue(AppLock.verifyPin("4821", rec))
        assertFalse(AppLock.verifyPin("4822", rec))
        assertFalse(AppLock.verifyPin("abc", rec))
        assertNotEquals(AppLock.hashPin("1234", "a", 3), AppLock.hashPin("1234", "b", 3))
        assertNotEquals(AppLock.hashPin("1234", "a", 3), AppLock.hashPin("1234", "a", 4))
        // the same digest as the RN app's (node createHash), so a PIN set there still unlocks here
        assertEquals(Codec.sha256Hex(Codec.sha256Hex("s:1234") + ":s"), AppLock.hashPin("1234", "s", 2))

        assertEquals(
            listOf(0L, 0, 30_000, 60_000, 300_000, 900_000, 3_600_000, 3_600_000),
            listOf(1, 4, 5, 6, 7, 8, 9, 50).map(AppLock::cooldownMs)
        )
        assertEquals(600L, AppLock.remainingCooldownMs(1000, 400))
        assertEquals(0L, AppLock.remainingCooldownMs(1000, 1000))
        assertEquals(3_600_000L, AppLock.remainingCooldownMs(1_000_000_000_000_000L, 0))
        assertEquals(3, AppLock.attemptsLeftBeforeCooldown(2))
        assertEquals(0, AppLock.attemptsLeftBeforeCooldown(9))
        assertEquals("30s", AppLock.formatWait(30_000))
        assertEquals("1:01", AppLock.formatWait(61_000))

        assertTrue(AppLock.shouldLockAfterBackground(LockDelay.IMMEDIATE, 1000, 1001))
        assertFalse(AppLock.shouldLockAfterBackground(LockDelay.ONE_MINUTE, 0, 59_999))
        assertTrue(AppLock.shouldLockAfterBackground(LockDelay.ONE_MINUTE, 0, 60_000))
        assertFalse(AppLock.shouldLockAfterBackground(LockDelay.FIVE_MINUTES, 0, 299_999))
        assertTrue(AppLock.shouldLockAfterBackground(LockDelay.FIVE_MINUTES, 0, 300_000))
        assertFalse(AppLock.shouldLockAfterBackground(LockDelay.IMMEDIATE, null, 5))
        assertTrue(AppLock.shouldLockAfterBackground(LockDelay.FIVE_MINUTES, 1000, 500))
    }

    // --- speechText.test.ts ---
    @Test
    fun `speech text drops code, diagrams and formulas, reads cards and tables`() {
        val md = "# Title\n\nSome **bold** [[Link]] text \$x^2\$.\n\n" +
            "```mermaid\nA-->B\n```\n\n| a | b |\n|---|---|\n| 1 | 2 |\n\nQ: Why?\nA: Because."
        val t = SpeechText.speechText(md, NoteFormat.MARKDOWN)
        assertFalse(Regex("mermaid|A-->B|\\$|\\*\\*|---").containsMatchIn(t), t)
        listOf("Title.", "Link", "a, b.", "Question: Why?", "Answer: Because.").forEach { assertTrue(t.contains(it), "$it in $t") }
        assertTrue(SpeechText.speechText("<h1>Hi</h1><p>There <b>you</b></p><pre>code()</pre>", NoteFormat.HTML).contains("There you"))
        val chunks = SpeechText.speechChunks("Sentence one. ".repeat(400).trim(), 1500)
        assertTrue(chunks.size > 1)
        assertTrue(chunks.all { it.length <= 1500 })
    }

    @Test
    fun `speech pieces split at the danda and never inside a word`() {
        val pieces = SpeechText.speechChunks("আমি বাংলায় গান গাই। ".repeat(60), 500)
        assertTrue(pieces.size > 1)
        pieces.forEach {
            assertTrue(it.length <= 500)
            assertTrue(it.endsWith("।"), it)
        }
        SpeechText.speechChunks("word ".repeat(300).trim(), 500).forEach { p -> assertTrue(p.split(' ').all { it == "word" }) }
    }

    // --- bookMarks.test.ts ---
    @Test
    fun `bookmarks and highlights`() {
        val a = BookMarks.toggleBookmark(emptyList(), "epubcfi(/6/4)", "Ch 1", 0.1, 1)
        assertEquals(1, a.size)
        assertNotNull(BookMarks.findBookmark(a, "epubcfi(/6/4)"))
        assertEquals(emptyList<Bookmark>(), BookMarks.toggleBookmark(a, "epubcfi(/6/4)", "Ch 1", 0.1, 2))

        val p = BookMarks.toggleBookmark(emptyList(), "pdf:3:0.2", "p3", 0.3, 1)
        assertNotNull(BookMarks.findBookmark(p, "pdf:3:0.7"))
        assertNull(BookMarks.findBookmark(p, "pdf:4:0.2"))

        var l = BookMarks.toggleBookmark(emptyList(), "b", "B", 0.5, 1)
        l = BookMarks.toggleBookmark(l, "a", "A", 0.1, 2)
        assertEquals(listOf("a", "b"), l.map { it.cfi })
        assertEquals(listOf("b"), BookMarks.removeBookmark(l, l[0].id).map { it.cfi })

        assertEquals(emptyList<Bookmark>(), BookMarks.cleanBookmarks(null))
        assertEquals(
            listOf(Bookmark("x", "c", "", 0.0, 0)),
            BookMarks.cleanBookmarks(Json.parseToJsonElement("""[null, {"id":"x"}, {"id":"x","cfi":"c"}]"""))
        )
        assertEquals(emptyList<Highlight>(), BookMarks.cleanHighlights(JsonPrimitive("no")))

        var h = BookMarks.addHighlight(emptyList(), Highlight("c", "t", "red", 1))
        h = BookMarks.addHighlight(h, Highlight("c", "t", "blue", 2))
        assertEquals(1, h.size)
        assertEquals("blue", h[0].color)
        assertEquals(emptyList<Highlight>(), BookMarks.removeHighlight(h, "c"))
    }

    // --- bookSafety.test.ts ---
    @Test
    fun `clampChunk clamps and rejects`() {
        assertEquals(Chunk(0, 10), BookSafety.clampChunk(0.0, 10.0, 100))
        assertEquals(Chunk(90, 10), BookSafety.clampChunk(90.0, 50.0, 100))
        assertEquals(BookSafety.MAX_CHUNK_BYTES, BookSafety.clampChunk(0.0, 1e9, 1_000_000_000)!!.length)
        for ((o, l) in listOf(
            -1.0 to 5.0,
            100.0 to 5.0,
            0.0 to 0.0,
            0.0 to -3.0,
            1.5 to 2.0,
            0.0 to Double.NaN,
            0.0 to Double.POSITIVE_INFINITY
        )) {
            assertNull(BookSafety.clampChunk(o, l, 100), "$o $l")
        }
        assertNull(BookSafety.clampChunk(JsonPrimitive("0"), JsonPrimitive(5), 100))
        assertEquals(Chunk(0, 5), BookSafety.clampChunk(JsonPrimitive(0), JsonPrimitive(5), 100))
        assertNull(BookSafety.clampChunk(0.0, 5.0, 0))
    }

    @Test
    fun `file names, covers and the library file`() {
        assertEquals("passwd.epub", BookSafety.sanitizeFileName("../../etc/passwd.epub"))
        assertEquals("ab.pdf", BookSafety.sanitizeFileName("C:\\x\\a<b>.pdf"))
        assertEquals("book", BookSafety.sanitizeFileName(".."))
        assertEquals("book", BookSafety.sanitizeFileName(null))
        val n = BookSafety.sanitizeFileName("a".repeat(500) + ".epub")
        assertEquals(120, n.length)
        assertTrue(n.endsWith(".epub"))

        assertEquals("AAAA", BookSafety.coverBase64("data:image/jpeg;base64,AAAA"))
        assertNull(BookSafety.coverBase64("data:text/html;base64,AAAA"))
        assertNull(BookSafety.coverBase64("data:image/svg+xml;base64,AAAA"))
        assertNull(BookSafety.coverBase64("data:image/jpeg;base64,AA\"><script>"))
        assertNull(BookSafety.coverBase64(null))

        listOf("not json", "null", """{"books":5}""").forEach { assertEquals(emptyList<LibraryBook>(), BookSafety.parseLibrary(it)) }
        fun good(id: String = "abc1", format: String = "epub", fraction: Double = 0.5) = buildJsonObject {
            put("id", id)
            put("title", "T")
            put("author", "A")
            put("format", format)
            put("fileName", "a.epub")
            put("size", 5)
            put("addedAt", 1)
            put("openedAt", 0)
            put("fraction", fraction)
            put("cfi", null as String?)
            put("hasCover", false)
        }
        val text = """{"books":[${good()},${good()},null,${good("../x")},${good("z", "exe")},${good("q", fraction = 9.0)}]}"""
        val out = BookSafety.parseLibrary(text)
        assertEquals(listOf("abc1", "q"), out.map { it.id })
        assertEquals(1.0, out[1].fraction)
    }

    // --- readingInfo.test.ts ---
    @Test
    fun `time left needs data, follows the pace, ignores jumps and breaks`() {
        var p = ReadingInfo.recordPace(ReadingInfo.newPace(), 0, 0.1)
        p = ReadingInfo.recordPace(p, 20_000, 0.101)
        assertNull(ReadingInfo.timeLeftMs(p, 0.101))

        p = ReadingInfo.newPace()
        var t = 0L
        var f = 0.1
        p = ReadingInfo.recordPace(p, t, f)
        repeat(10) {
            t += 60_000
            f += 0.001
            p = ReadingInfo.recordPace(p, t, f)
        }
        p = ReadingInfo.recordPace(p, t + 1000, 0.6)
        p = ReadingInfo.recordPace(p, t + 3_600_000, 0.601)
        val want = 0.1 / (0.01 / 600_000)
        assertTrue(abs(ReadingInfo.timeLeftMs(p, 0.9)!! - want) < 500, "${ReadingInfo.timeLeftMs(p, 0.9)} vs $want")

        assertEquals(
            listOf("1 min left", "25 min left", "1 h 20 min left", "2 h left"),
            listOf(30_000.0, 25 * 60_000.0, 80 * 60_000.0, 120 * 60_000.0).map(ReadingInfo::formatLeft)
        )
    }

    @Test
    fun `chapters, brightness, urls and export`() {
        val toc = listOf(TocEntry("Cover"), TocEntry(" Chapter 1 "), TocEntry("Chapter 2"))
        assertEquals(1, ReadingInfo.matchChapter(toc, "chapter 1"))
        assertEquals(-1, ReadingInfo.matchChapter(toc, "Nope"))
        assertEquals(-1, ReadingInfo.matchChapter(toc, null))

        assertTrue(ReadingInfo.swipeBrightness(0.5, -100.0, 1000.0) > 0.5)
        assertTrue(ReadingInfo.swipeBrightness(0.5, 100.0, 1000.0) < 0.5)
        assertEquals(1.0, ReadingInfo.swipeBrightness(0.5, -5000.0, 1000.0))
        assertEquals(0.02, ReadingInfo.swipeBrightness(0.5, 5000.0, 1000.0))

        assertEquals("https://www.google.com/search?q=define%20Serendipity", ReadingInfo.defineUrl("  “Serendipity,” is "))
        assertNull(ReadingInfo.defineUrl("..."))
        assertTrue(ReadingInfo.translateUrl("a b&c")!!.contains("text=a%20b%26c&op=translate"))

        val s = ReadingInfo.formatExport(
            "Book",
            "Me",
            listOf(Highlight("a", "second", "x", 2, "hm"), Highlight("b", "first", "x", 1)),
            listOf(Bookmark("1", "c", "Ch 1", 0.25, 1))
        )
        assertTrue(s.indexOf("first") < s.indexOf("second"))
        assertTrue(s.contains("Note: hm"))
        assertTrue(s.contains("- Ch 1 (25%)"))
        assertTrue(ReadingInfo.formatExport("B", "", emptyList()).contains("No highlights"))
    }
}
