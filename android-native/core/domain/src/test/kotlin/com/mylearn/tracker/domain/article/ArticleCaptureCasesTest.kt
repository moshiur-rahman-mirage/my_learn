package com.mylearn.tracker.domain.article

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The note-side cases of mobile/test/articleCapture.test.ts. */
class ArticleCaptureCasesTest {
    @Test
    fun `fitBody drops the largest images first, then cuts text at a paragraph`() {
        val big = "![big](data:image/png;base64,${"A".repeat(5000)})"
        val small = "![small](data:image/png;base64,${"B".repeat(100)})"
        val out = ArticleNote.fitBody("intro\n\n$big\n\n$small\n\nend", 400)
        assertTrue(out.contains("small"))
        assertFalse(out.contains("![big]"))
        val long = (0 until 300).joinToString("\n\n") { "Paragraph $it text text text" }
        val cut = ArticleNote.fitBody(long, 2000)
        assertTrue(cut.length <= 2200)
        assertTrue(cut.contains("too long to keep"))
        assertFalse(Regex("Paragraph \\d+ text text tex\\s*$").containsMatchIn(cut))
    }

    @Test
    fun `a note never exceeds what the desktop accepts`() {
        val body = (0 until 40000).joinToString("\n\n") { "Paragraph $it with some more words." }
        val note = ArticleNote.build(NoteParts(title = "T", url = "https://example.com/a", day = "2026-12-04", body = body))
        assertTrue(note.length <= ArticleLimits.MAX_NOTE_CHARS)
    }

    @Test
    fun `the reader header uses the domain when the site name does not match it`() {
        assertEquals("en.wikipedia.org", ArticleNote.displaySite("Wikimedia Foundation, Inc.", "https://en.wikipedia.org/wiki/X"))
        assertEquals("The Example Times", ArticleNote.displaySite("The Example Times", "https://www.example.com/a"))
        assertEquals("example.com", ArticleNote.displaySite(null, "https://www.example.com/a"))
        assertNull(ArticleNote.usefulByline("Contributors to Wikimedia projects"))
        assertEquals("Jane Roe", ArticleNote.usefulByline("By Jane Roe"))
    }

    @Test
    fun `a note starts with the title, the source link and the date`() {
        val n = ArticleNote.build(
            NoteParts(
                title = "My *Title*",
                url = "https://www.example.com/a?b=1",
                day = "2026-12-04",
                byline = "Ann",
                siteName = "Example",
                body = "Body text."
            )
        )
        assertTrue(
            n.startsWith("# My \\*Title\\*\n\n*[Example](https://www.example.com/a?b=1) · by Ann · saved 2026-12-04*\n\n---\n\nBody text.")
        )
    }

    @Test
    fun `a link-only note says so and links the page`() {
        val n = ArticleNote.build(
            NoteParts(title = "T", url = "https://example.com/x", day = "2026-12-04", body = "", kind = ArticleKind.LINK)
        )
        assertTrue(n.contains("Only the link was saved"))
        assertTrue(n.contains("(https://example.com/x)"))
    }

    @Test
    fun `embedImages removes links that lose their picture`() {
        val out = ArticleImages.embed(
            "[![alt](https://i/a.png)](https://site/p) and ![ok](https://i/b.png)",
            mapOf("https://i/b.png" to "data:image/png;base64,AA")
        )
        assertEquals(" and ![ok](data:image/png;base64,AA)", out)
    }

    @Test
    fun `previewText shows readable lines`() {
        assertEquals(
            "Head\nSome bold link text\nitem",
            ArticleNote.previewText("# Head\n\nSome **bold** [link](https://x.y) text ![i](https://i/a.png)\n\n- item")
        )
    }
}
