package com.mylearn.tracker.data.files

import com.mylearn.tracker.domain.Bookmark
import com.mylearn.tracker.domain.FormatFilter
import com.mylearn.tracker.domain.SortKey
import java.io.File
import kotlin.random.Random
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir

class BookLibraryTest {
    @TempDir
    lateinit var docs: File

    private fun library() = BookLibrary(docs, now = { 1_700_000_000_000 }, random = Random(1))

    @Test
    fun `adds a book, keeps unknown fields, survives a reload and removes it`() {
        val lib = library()
        val b = lib.add("My_Book.epub", 3) { it.writeText("abc") }
        assertEquals("My_Book", b.title)
        assertEquals("epub", b.format)
        assertEquals("abc", lib.bookFile(b).readText())
        assertEquals(listOf(b.id), lib.books.value.map { it.id })

        // a field written by a newer version survives our rewrites
        val index = File(docs, "books/library.json")
        val raw = Json.parseToJsonElement(index.readText()).jsonObject
        val rec = raw["books"]!!.jsonArray[0].jsonObject
        index.writeText(
            JsonObject(
                raw + ("books" to kotlinx.serialization.json.JsonArray(listOf(JsonObject(rec + ("future" to JsonPrimitive("x"))))))
            ).toString()
        )
        val again = library()
        again.load()
        again.update(b.id, mapOf("fraction" to JsonPrimitive(0.5), "openedAt" to JsonPrimitive(5)))
        val reread = library().load().single()
        assertEquals(0.5, reread.fraction)
        assertEquals(5, reread.openedAt)
        assertEquals(JsonPrimitive("x"), reread.record["future"])

        again.setFinished(b.id, true)
        assertEquals(1.0, again.byId(b.id)!!.fraction)
        assertEquals(1_700_000_000_000, again.byId(b.id)!!.finishedAt)
        again.setFinished(b.id, false)
        assertNull(again.byId(b.id)!!.finishedAt)
        assertFalse(again.byId(b.id)!!.record.containsKey("finishedAt"))

        again.setBookmarks(b.id, listOf(Bookmark("m1", "epubcfi(/6/2)", "Ch 1", 0.1, 7)))
        assertEquals("Ch 1", again.bookmarks(again.byId(b.id)!!).single().label)

        again.remove(b.id)
        assertEquals(emptyList<Any>(), again.books.value)
        assertFalse(again.bookDir(b.id).exists())
    }

    @Test
    fun `refuses unsupported, empty and oversized files, and drops entries whose file has gone`() {
        val lib = library()
        assertTrue(assertThrows<IllegalArgumentException> { lib.add("notes.txt", 10) {} }.message!!.contains("not a supported book"))
        assertTrue(assertThrows<IllegalArgumentException> { lib.add("a.pdf", 0) {} }.message!!.contains("is empty"))
        assertTrue(assertThrows<IllegalArgumentException> { lib.add("a.pdf", 400L * 1024 * 1024) {} }.message!!.contains("limit 300 MB"))
        assertTrue(assertThrows<IllegalArgumentException> { lib.add("a.mp3", 3L * 1024 * 1024 * 1024) {} }.message!!.contains("limit 2 GB"))
        val audio = lib.add("Some_Talk.mp3", 5) { it.writeText("12345") }
        assertEquals("book.mp3", lib.bookFile(audio).name)
        assertEquals(0L, audio.audio!!.positionMs)
        lib.bookFile(audio).delete()
        assertEquals(emptyList<Any>(), library().load())
    }

    @Test
    fun `saves covers, the library view and reading time`() {
        val lib = library()
        val b = lib.add("x.epub", 1) { it.writeText("x") }
        lib.saveCover(b.id, "data:image/jpeg;base64,QUJD")
        assertEquals("ABC", lib.coverFile(b).readText())
        assertTrue(lib.byId(b.id)!!.hasCover)

        val views = LibraryViewStore(docs)
        assertEquals(LibraryView(), views.load())
        views.save(LibraryView(LibraryMode.GRID, FormatFilter.AUDIO, SortKey.TITLE))
        assertEquals(LibraryView(LibraryMode.GRID, FormatFilter.AUDIO, SortKey.TITLE), LibraryViewStore(docs).load())

        val time = ReadingTimeStore(docs)
        time.load()
        val noon = java.time.LocalDate.of(2026, 12, 8).atTime(12, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        time.add(b.id, noon, 3 * 60_000)
        time.save()
        val back = ReadingTimeStore(docs)
        back.load()
        assertEquals(3, back.minutesOn("2026-12-08", b.id))
    }
}
