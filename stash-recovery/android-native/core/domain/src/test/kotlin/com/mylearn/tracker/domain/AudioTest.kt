package com.mylearn.tracker.domain

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Ports of mobile/test/audio.test.ts and audioChapters.test.ts, with the library-list cases. */
class AudioTest {
    // --- formats and the library ---
    @Test
    fun `audio formats, filters, size caps and names`() {
        BookFormat.AUDIO_EXTENSIONS.forEach { assertEquals("audio", BookFormat.formatOf("x.$it")) }
        assertEquals("audio", BookFormat.formatOf("Book.M4B"))
        assertTrue(BookFormat.isAudioFile("a.mp3"))
        assertFalse(BookFormat.isAudioFile("a.epub"))
        assertNull(BookFormat.formatOf("a.txt"))

        assertTrue(LibraryList.matchesFormat("audio", FormatFilter.AUDIO))
        assertFalse(LibraryList.matchesFormat("audio", FormatFilter.OTHER))
        assertTrue(LibraryList.matchesFormat("fb2", FormatFilter.OTHER))
        assertFalse(LibraryList.matchesFormat("audio", FormatFilter.EPUB))

        assertEquals(BookSafety.MAX_AUDIO_BYTES, BookSafety.maxBytesFor("audio"))
        assertEquals(BookSafety.MAX_BOOK_BYTES, BookSafety.maxBytesFor("epub"))
        assertTrue(BookSafety.MAX_AUDIO_BYTES >= 2L * 1024 * 1024 * 1024)
        assertEquals("MyBook.m4b", BookSafety.sanitizeFileName("../../evil/My:Book?.m4b"))
    }

    private fun rec(extra: String) =
        """{"books":[{"id":"a1","title":"t","author":"","format":"audio","fileName":"b.m4b","size":5,"addedAt":1,"openedAt":0,"fraction":0,"cfi":null,"hasCover":false$extra}]}"""

    @Test
    fun `library keeps and clamps audio fields, tolerates junk`() {
        val b = BookSafety.parseLibrary(
            rec(
                ""","durationMs":1000.4,"positionMs":5000,"speed":1.5,"lastListenedAt":9,"audioMarks":[{"id":"m","positionMs":10,"note":"x","at":1},{"nope":1}]"""
            )
        ).single().audio!!
        assertEquals(AudioFields(1000, 1000, 1.5, listOf(AudioBookmark("m", 10, "x", 1)), 9), b)

        val junk = BookSafety.parseLibrary(rec(""","durationMs":"x","positionMs":-5,"speed":-1,"audioMarks":"no"""")).single().audio!!
        assertEquals(AudioFields(0, 0, 0.0, emptyList(), 0), junk)

        val e = BookSafety.parseLibrary("""{"books":[{"id":"e1","format":"epub","fileName":"a.epub"}]}""").single()
        assertEquals("epub", e.format)
        assertNull(e.audio)
        assertEquals(emptyList<LibraryBook>(), BookSafety.parseLibrary(rec(""","format":"video"""")))
    }

    private data class B(
        override val id: String,
        override val format: String = "audio",
        override val openedAt: Long = 0,
        override val finishedAt: Long? = null,
        override val title: String = id
    ) : ListBook {
        override val author = ""
        override val fileName = id
        override val addedAt = 1L
        override val fraction = 0.0
    }

    @Test
    fun `library list filters audio, continues with the latest unfinished, finds duplicates`() {
        val list = listOf(B("a", openedAt = 5), B("b", "epub", 9, 1), B("c", "epub", 3))
        assertEquals(listOf("a"), LibraryList.filterSort(list, FormatFilter.AUDIO, "", SortKey.RECENT).map { it.id })
        assertEquals("a", LibraryList.continueBook(list)?.id)
        assertEquals(setOf("x", "y"), LibraryList.duplicateIds(listOf(B("x", title = "Same"), B("y", title = "same"))))
    }

    // --- position, speed, sleep ---
    @Test
    fun `resume, save, skip and bar fractions`() {
        assertEquals(55_000L, Audio.resumePositionMs(60_000, 600_000))
        assertEquals(0L, Audio.resumePositionMs(3000, 600_000))
        assertEquals(0L, Audio.resumePositionMs(60_000, 600_000, true))
        assertEquals(0L, Audio.resumePositionMs(599_000, 600_000))
        assertEquals(0L, Audio.resumePositionMs(0, 600_000))
        assertEquals(55_000L, Audio.resumePositionMs(60_000, 0))
        assertEquals(0L, Audio.resumePositionMs(4000, 100_000))
        assertEquals(0L, Audio.resumePositionMs(99_000, 100_000))
        assertFalse(Audio.shouldSavePosition(1000, 5999))
        assertTrue(Audio.shouldSavePosition(1000, 6000))
        assertEquals(0L, Audio.skipPosition(10_000, -15_000, 100_000))
        assertEquals(100_000L, Audio.skipPosition(95_000, 30_000, 100_000))
        assertEquals(80_000L, Audio.skipPosition(50_000, 30_000, 100_000))
        assertEquals(0.25, Audio.fractionFromX(50.0, 200.0))
        assertEquals(0.0, Audio.fractionFromX(-5.0, 200.0))
        assertEquals(1.0, Audio.fractionFromX(999.0, 200.0))
        assertEquals(0.0, Audio.fractionFromX(1.0, 0.0))
        assertEquals(0.0, Audio.fractionOf(50, 0))
        assertEquals(1.0, Audio.fractionOf(150, 100))
    }

    @Test
    fun `speed falls back and clamps`() {
        assertEquals(1.5, Audio.speedFor(1.5, 2.0))
        assertEquals(1.25, Audio.speedFor(0.0, 1.25))
        assertEquals(1.0, Audio.speedFor(null, null))
        assertEquals(3.0, Audio.normalizeSpeed(10.0))
        assertEquals(0.5, Audio.normalizeSpeed(0.1))
        assertEquals(1.0, Audio.normalizeSpeed(null, 1.0))
        assertEquals(0.0, Audio.normalizeAudioFields(JsonObject(mapOf("speed" to JsonPrimitive(0)))).speed)
    }

    @Test
    fun `sleep timer`() {
        val t = Audio.startSleep(SleepOption.MIN_15, 1000)
        assertEquals(SleepTimer.Timer(1000 + 15 * 60_000L), t)
        assertEquals(14 * 60_000L, Audio.sleepRemainingMs(t, 1000 + 60_000, 0, 0))
        assertFalse(Audio.sleepExpired(t, 1000 + 15 * 60_000L - 1))
        assertTrue(Audio.sleepExpired(t, 1000 + 15 * 60_000L))
        assertEquals(0L, Audio.sleepRemainingMs(t, 1_000_000_000, 0, 0))

        val eof = Audio.startSleep(SleepOption.END_OF_FILE, 0)
        assertEquals(30_000L, Audio.sleepRemainingMs(eof, 5, 40_000, 100_000, 2.0))
        assertEquals(30_000L, Audio.sleepRemainingMs(eof, 0, 50_000, 110_000, 2.0))
        assertFalse(Audio.sleepExpired(eof, 1_000_000_000_000))

        assertNull(Audio.startSleep(null, 0))
        assertNull(Audio.sleepRemainingMs(null, 0, 0, 0))
        assertFalse(Audio.sleepExpired(null, 0))
        assertEquals("Sleep timer off", Audio.sleepLabel(null, null))
        assertEquals("Stops in 1:30", Audio.sleepLabel(Audio.startSleep(SleepOption.MIN_30, 0), 90_000))
        assertEquals("Stops at end of file", Audio.sleepLabel(SleepTimer.EndOfFile, 1))
    }

    @Test
    fun `audio bookmarks`() {
        var l = Audio.addAudioMark(emptyList(), 50_000L, "  hello ", 1)
        l = Audio.addAudioMark(l, 10_000L, "", 2)
        assertEquals(listOf(10_000L, 50_000L), l.map { it.positionMs })
        assertEquals("hello", l[1].note)
        val merged = Audio.addAudioMark(l, 50_400L, "new note", 3)
        assertEquals(2, merged.size)
        assertEquals("new note", merged[1].note)
        assertSame(l, Audio.addAudioMark(l, 50_400L, "", 3))

        val one = Audio.addAudioMark(emptyList(), 1000L, "", 1)
        assertEquals(emptyList<AudioBookmark>(), Audio.removeAudioMark(one, one[0].id))
        assertEquals(one, Audio.removeAudioMark(one, "zzz"))
        assertEquals(2, Audio.addAudioMark(Audio.addAudioMark(emptyList(), 10_000L, "a", 1), 12_000L, "", 3).size)

        assertEquals(emptyList<AudioBookmark>(), Audio.cleanAudioMarks(null))
        val out = Audio.cleanAudioMarks(
            Json.parseToJsonElement(
                """[{"id":"a","positionMs":5},{"id":"a","positionMs":6},{"positionMs":1},null,{"id":"b","positionMs":-3,"note":7}]"""
            )
        )
        assertEquals(listOf("b", "a"), out.map { it.id })
        assertEquals(0L, out[0].positionMs)
        assertEquals("", out[0].note)
    }

    @Test
    fun `time text and titles`() {
        assertEquals(
            listOf("0:00", "1:05", "1:02:05", "0:00", "0:00"),
            listOf(0.0, 65_000.0, 3_725_000.0, -5.0, Double.NaN).map(Audio::formatClock)
        )
        assertEquals("2h 5m left", Audio.formatLeft(2 * 3_600_000L + 5 * 60_000))
        assertEquals("12m left", Audio.formatLeft(12 * 60_000L))
        assertEquals("1m left", Audio.formatLeft(5_000))
        assertEquals("Finished", Audio.formatLeft(0))
        assertEquals("1 hour 2 minutes", Audio.spokenDuration(3_725_000))
        assertEquals("45 seconds", Audio.spokenDuration(45_000))
        assertEquals("The Hobbit Part 1", Audio.cleanAudioTitle("The_Hobbit__Part_1.m4b"))
        assertEquals("Audiobook", Audio.cleanAudioTitle(".mp3"))
    }

    // --- audioChapters.test.ts ---
    private fun box(type: String, vararg payload: ByteArray): ByteArray {
        val body = payload.fold(ByteArray(0)) { a, p -> a + p }
        return ByteBuffer.allocate(8 + body.size).putInt(8 + body.size).put(type.toByteArray()).put(body).array()
    }

    private fun chpl(chapters: List<Pair<Long, String>>, version: Int = 1): ByteArray {
        val o = ByteArrayOutputStream()
        o.write(byteArrayOf(version.toByte(), 0, 0, 0))
        if (version != 0) o.write(ByteArray(4))
        o.write(chapters.size)
        for ((ms, title) in chapters) {
            o.write(ByteBuffer.allocate(8).putLong(ms * 10_000).array())
            val name = title.toByteArray()
            o.write(name.size)
            o.write(name)
        }
        return o.toByteArray()
    }

    private fun reader(file: ByteArray) = RangeReader { off, len -> file.copyOfRange(off.toInt(), minOf(file.size, off.toInt() + len)) }

    private val ftyp = box("ftyp", "M4B \u0000\u0000\u0000\u0000M4B isom".toByteArray())
    private val chapters = listOf(0L to "Intro", 65_000L to "Chapter 1: Café", 3_600_500L to "")

    @Test
    fun `reads chapters after a big mdat, version 0, missing box`() {
        val file = ftyp + box("mdat", ByteArray(5000)) + box("moov", box("mvhd", ByteArray(100)), box("udta", box("chpl", chpl(chapters))))
        assertEquals(
            listOf(AudioChapter(0, "Intro"), AudioChapter(65_000, "Chapter 1: Café"), AudioChapter(3_600_500, "Chapter 3")),
            AudioChapters.readMp4Chapters(reader(file), file.size.toLong())
        )
        assertEquals(listOf(AudioChapter(1000, "A")), AudioChapters.parseChplPayload(chpl(listOf(1000L to "A"), 0)))
        val none = ftyp + box("moov", box("udta", box("meta", ByteArray(20))))
        assertEquals(emptyList<AudioChapter>(), AudioChapters.readMp4Chapters(reader(none), none.size.toLong()))
    }

    @Test
    fun `non-MP4 or damaged files give nothing and never throw`() {
        val mp3 = "ID3\u0004\u0000\u0000\u0000\u0000\u0000\u0000 not an mp4 at all".toByteArray()
        assertEquals(emptyList<AudioChapter>(), AudioChapters.readMp4Chapters(reader(mp3), mp3.size.toLong()))
        val cut = (ftyp + box("moov", box("udta", box("chpl", chpl(chapters))))).copyOf(60)
        assertEquals(emptyList<AudioChapter>(), AudioChapters.readMp4Chapters(reader(cut), cut.size.toLong()))
        assertEquals(emptyList<AudioChapter>(), AudioChapters.readMp4Chapters({ _, _ -> throw java.io.IOException("io") }, 100))
    }

    @Test
    fun `finds the current chapter`() {
        val list = AudioChapters.parseChplPayload(chpl(chapters))
        assertEquals(0, AudioChapters.chapterIndexAt(list, 0))
        assertEquals(1, AudioChapters.chapterIndexAt(list, 64_900))
        assertEquals(2, AudioChapters.chapterIndexAt(list, 4_000_000))
        assertEquals(-1, AudioChapters.chapterIndexAt(emptyList(), 5))
    }
}
