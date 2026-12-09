package com.mylearn.tracker.domain

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Ports of mobile/test/highlightsDomain.test.ts (highlights and the read-aloud queue). */
class HighlightsTest {
    private val full = "The tide rises. The tide falls. Then the tide rises again."
    private fun a(text: String, before: String = "", after: String = "", id: String = "") = HlAnchor(id, text, before, after)

    @Test
    fun `finds a unique text`() {
        assertEquals(25 until 30, Highlights.locate(full, a("falls")))
        assertNull(Highlights.locate(full, a("missing")))
        assertNull(Highlights.locate(full, a("")))
    }

    @Test
    fun `picks the occurrence whose surroundings match`() {
        val second = Highlights.locate(full, a("The tide", "rises. ", " falls."))!!
        assertEquals("rises. ", full.substring(second.first - 7, second.first))
        assertEquals(full.lastIndexOf("tide"), Highlights.locate(full, a("tide", "Then the ", " rises again"))!!.first)
        assertEquals(4, Highlights.locate(full, a("tide", "The ", " rises."))!!.first)
    }

    @Test
    fun `still finds the text after the surroundings changed`() {
        val page = "Intro. A new sentence about falls here."
        val at = page.indexOf("falls")
        assertEquals(at until at + 5, Highlights.locate(page, a("falls", "tide ", ". Then")))
    }

    @Test
    fun `resolveRanges sorts by position and drops overlaps (the earlier highlight wins)`() {
        val list = listOf(
            a("tide falls", "The ", ". Then", "b"),
            a("The tide rises", "", ". The", "a"),
            a("falls. Then", "tide ", " the", "c"),
            a("gone", id = "d")
        )
        assertEquals(listOf("a", "b"), Highlights.resolveRanges(full, list).map { it.id })
    }

    @Test
    fun `cleanHighlights keeps only well-formed entries and caps the fields`() {
        val raw = Json.parseToJsonElement(
            """[{"id":"a","text":"${"x".repeat(5000)}","before":"${"y".repeat(100)}","color":"blue","note":" n "},
               {"id":"a","text":"dup"},{"id":"b","text":"  "},null,"str",{"id":"c","text":"ok","color":"red"}]"""
        )
        val out = Highlights.clean(raw)
        assertEquals(listOf("a", "c"), out.map { it.id })
        assertEquals(2000, out[0].text.length)
        assertEquals(40, out[0].before.length)
        assertEquals("n", out[0].note)
        assertEquals(HlColor.YELLOW, out[1].color)
        assertEquals(emptyList<NoteHighlight>(), Highlights.clean(Json.parseToJsonElement("\"nope\"")))
    }

    @Test
    fun `toMarks, ids and the exported text`() {
        val list = Highlights.clean(
            Json.parseToJsonElement("""[{"id":"a","text":"two\nlines","color":"pink","note":"why"},{"id":"b","text":"plain"}]""")
        )
        assertEquals(
            listOf(HlMark("a", "two\nlines", "", "", HlColor.PINK, true), HlMark("b", "plain", "", "", HlColor.YELLOW, false)),
            Highlights.toMarks(list)
        )
        assertNotEquals(Highlights.newId(1), Highlights.newId(1))
        assertEquals("# Highlights: Tides\n\n> two lines\n\nwhy\n\n> plain\n", Highlights.markdown("Tides", list))
    }

    private val items = listOf(1L, 2, 3).map { QueueItem(it, "A$it") }

    @Test
    fun `starts at the chosen article, moves on and ends`() {
        var q = ReadQueue.start(items, 1)
        assertEquals(2L, ReadQueue.current(q)?.id)
        q = ReadQueue.advance(q)
        assertEquals(3L, ReadQueue.current(q)?.id)
        assertEquals(ReadQueue.IDLE, ReadQueue.advance(q))
        assertNull(ReadQueue.current(ReadQueue.advance(q)))
    }

    @Test
    fun `goes back, never before the first, and ignores controls when idle`() {
        val q = ReadQueue.start(items, 1)
        assertEquals(1L, ReadQueue.current(ReadQueue.back(q))?.id)
        assertEquals(1L, ReadQueue.current(ReadQueue.back(ReadQueue.back(q)))?.id)
        assertEquals(ReadQueue.IDLE, ReadQueue.back(ReadQueue.IDLE))
        assertEquals(ReadQueue.IDLE, ReadQueue.advance(ReadQueue.IDLE))
    }

    @Test
    fun `an empty list is idle, a bad start is clamped and the list is capped`() {
        assertEquals(ReadQueue.IDLE, ReadQueue.start(emptyList()))
        assertEquals(2, ReadQueue.start(items, 99).index)
        assertEquals(0, ReadQueue.start(items, -4).index)
        assertEquals(ReadQueue.MAX_ITEMS, ReadQueue.start((1..500).map { QueueItem(it.toLong(), "t") }).items.size)
    }
}
