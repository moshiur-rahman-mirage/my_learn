package com.mylearn.tracker.domain

import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.roundToInt
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Ports of the pure cases of bookExtras, shortRead, readingSpeed and qaFixes tests. */
class ReadingTest {
    @Test
    fun `credits gaps up to 2 minutes only`() {
        val s = ReadingSession()
        val gap = ReadingTime.MAX_GAP_MS
        assertEquals(0, ReadingTime.touch(s, 1000))
        assertEquals(30000, ReadingTime.touch(s, 31000))
        assertEquals(0, ReadingTime.touch(s, 31000 + gap + 1))
        assertEquals(gap, ReadingTime.touch(s, 31000 + gap + 1 + gap))
    }

    @Test
    fun `accumulates per day and splits at midnight`() {
        val from = LocalDateTime.of(2026, 1, 1, 23, 59, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val m = ReadingTime.addMs(ReadingTime.addMs(emptyMap(), "b1", from, 120000), "b1", from, 60000)
        assertEquals(120000.0, m["b1"]!!["2026-01-01"])
        assertEquals(60000.0, m["b1"]!!["2026-01-02"])
        assertEquals(2, ReadingTime.minutesOn(m, "2026-01-01"))
        assertEquals("2026-01-01", ReadingTime.dayKey(from))
    }

    @Test
    fun `parses tolerantly`() {
        assertEquals(emptyMap<String, Map<String, Double>>(), ReadingTime.parse("nope"))
        assertEquals(
            mapOf("a1" to mapOf("2026-01-01" to 5000.0)),
            ReadingTime.parse("""{"days":{"a1":{"2026-01-01":5000,"bad":1,"2026-01-02":-1},"../x":{}}}""")
        )
        val m = mapOf("a1" to mapOf("2026-01-01" to 5000.0, "2026-01-02" to 1.5))
        assertEquals("""{"days":{"a1":{"2026-01-01":5000,"2026-01-02":1.5}}}""", ReadingTime.stringify(m))
        assertEquals(m, ReadingTime.parse(ReadingTime.stringify(m)))
    }

    private fun words(count: Int) = List(count) { "word" }.joinToString(" ")

    @Test
    fun `uses 180 WPM and weights code, tables, and images`() {
        assertEquals(ReadingEstimate(180, 1), ShortRead.estimateReadingTime(words(180), NoteFormat.MARKDOWN))
        assertEquals(ReadingEstimate(120, 1), ShortRead.estimateReadingTime("```java\n${words(120)}\n```", NoteFormat.MARKDOWN))
        assertEquals(
            ReadingEstimate(180, 2),
            ShortRead.estimateReadingTime(
                "<p>${words(100)}</p><pre>${words(60)}</pre><table><tr><td>${words(20)}</td></tr></table>",
                NoteFormat.HTML
            )
        )
        assertEquals(2, ShortRead.estimateReadingTime("<p>${words(150)}</p><img src=\"diagram.png\">", NoteFormat.HTML).minutes)
    }

    @Test
    fun `markdown tables count with their weight but separator rows do not`() {
        val est = ShortRead.estimateReadingTime("| a | b |\n|---|:-:|\n| c d | e |\n![pic](x.png)", NoteFormat.MARKDOWN)
        assertEquals(5, est.wordCount)
        assertEquals(1, est.minutes)
        assertEquals(ReadingEstimate(0, 0), ShortRead.estimateReadingTime("", NoteFormat.MARKDOWN))
    }

    @Test
    fun `counts Bengali and Hindi words with their vowel signs as one word`() {
        assertEquals(4, ShortRead.estimateReadingTime("আমি বাংলায় গান গাই", NoteFormat.MARKDOWN).wordCount)
        assertEquals(5, ShortRead.estimateReadingTime("मैं हिंदी में गाना गाता", NoteFormat.MARKDOWN).wordCount)
        assertEquals(2, ShortRead.estimateReadingTime("don't stop", NoteFormat.MARKDOWN).wordCount)
    }

    @Test
    fun `ignores implausible sessions and blends real ones in at 30 percent`() {
        assertNull(ShortRead.nextWpm(null, 50, 60.0))
        assertNull(ShortRead.nextWpm(null, 500, 10.0))
        assertNull(ShortRead.nextWpm(null, 300, 600.0))
        assertEquals((ShortRead.DEFAULT_WPM * 0.7 + 300 * 0.3).roundToInt(), ShortRead.nextWpm(null, 600, 120.0))
        assertEquals((250 * 0.7 + 300 * 0.3).roundToInt(), ShortRead.nextWpm(250, 600, 120.0))
        assertEquals(216, ShortRead.nextWpm(null, 600, 120.0))
    }

    @Test
    fun `estimates follow your pace`() {
        val w = words(1080)
        assertEquals(6, ShortRead.estimateReadingTime(w, NoteFormat.MARKDOWN).minutes)
        assertEquals(5, ShortRead.estimateReadingTime(w, NoteFormat.MARKDOWN, 216).minutes)
    }

    @Test
    fun `excerpts skip code, headings and cards and cut at a word`() {
        assertEquals("Hello world", ShortRead.excerptOf("# Title\nHello **world**\n```\ncode\n```\nQ: q\nA: a", NoteFormat.MARKDOWN))
        assertEquals("Body text", ShortRead.excerptOf("<h1>Head</h1><p>Body text</p><pre>x</pre>", NoteFormat.HTML))
        val long = ShortRead.excerptOf(words(100), NoteFormat.MARKDOWN)
        assertTrue(long.endsWith("word…"))
        assertTrue(long.length <= 161)
        assertTrue(ShortRead.excerptOf(words(360), NoteFormat.MARKDOWN).startsWith("word word"))
    }
}
