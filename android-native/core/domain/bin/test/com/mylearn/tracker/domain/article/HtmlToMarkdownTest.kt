package com.mylearn.tracker.domain.article

import com.mylearn.tracker.domain.Flashcards
import com.mylearn.tracker.domain.NoteFormat
import org.jsoup.Jsoup
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Port of mobile/test/articleMarkdown.test.ts: the converter, the sanitising rules and the page reader on the fixtures. */
class HtmlToMarkdownTest {
    private fun convert(html: String, base: String = "https://example.com/a/", maxChars: Int = 400_000) =
        HtmlToMarkdown.convert(Jsoup.parse("<!doctype html><html><body>$html</body></html>").body(), base, maxChars)

    private fun md(html: String, base: String = "https://example.com/a/") = convert(html, base).markdown

    private fun fixture(name: String) = HtmlToMarkdownTest::class.java.getResource("/article-fixtures/$name")!!.readText()

    @Test
    fun `converts headings, emphasis, lists, quotes and code`() {
        val out = md(
            "<h2>Title</h2><p>Some <strong>bold</strong> and <em>italic</em> and <code>x()</code>.</p>" +
                "<ul><li>one</li><li>two<ul><li>deep</li></ul></li></ul><ol start=\"3\"><li>c</li><li>d</li></ol>" +
                "<blockquote><p>quoted</p></blockquote><pre><code class=\"language-js\">let a = 1\nlet b = `t`</code></pre>"
        )
        assertTrue(out.contains("### Title"))
        assertTrue(out.contains("Some **bold** and *italic* and `x()`."))
        assertTrue(out.contains("- one\n- two\n  - deep"))
        assertTrue(out.contains("3. c\n4. d"))
        assertTrue(out.contains("> quoted"))
        assertTrue(out.contains("```js\nlet a = 1\nlet b = `t`\n```"))
    }

    @Test
    fun `uses a longer fence when the code contains backticks`() {
        assertEquals("````\na\n```\nb\n````", md("<pre>a\n```\nb</pre>"))
    }

    @Test
    fun `makes a pipe table and escapes pipes inside cells`() {
        assertEquals(
            "| A | B |\n| --- | --- |\n| 1 | x \\| y |",
            md("<table><tr><th>A</th><th>B</th></tr><tr><td>1</td><td>x | y</td></tr></table>")
        )
    }

    @Test
    fun `flattens one-column layout tables to paragraphs`() {
        assertEquals("Only\n\nCells", md("<table><tr><td>Only</td></tr><tr><td>Cells</td></tr></table>"))
    }

    @Test
    fun `keeps links but only http(s), resolved against the page`() {
        val out = md(
            "<p><a href=\"/rel\">r</a> <a href=\"https://x.org/a(b)\">p</a> <a href=\"javascript:alert(1)\">j</a> " +
                "<a href=\"mailto:a@b.c\">m</a> <a href=\"#top\">t</a> <a href=\"data:text/html,x\">d</a></p>",
            "https://example.com/a/b"
        )
        assertTrue(out.contains("[r](https://example.com/rel)"))
        assertTrue(out.contains("[p](https://x.org/a%28b%29)"))
        assertFalse(out.contains("javascript"))
        assertFalse(out.contains("mailto"))
        assertFalse(out.contains("data:"))
        assertTrue(out.contains(" j "))
    }

    @Test
    fun `collects image URLs, skips tracking pixels and data URIs, and resolves lazy images`() {
        val r = convert(
            "<img src=\"/a.png\" alt=\"A [1]\"><img src=\"data:image/gif;base64,AAAA\">" +
                "<img src=\"https://t.net/p.gif\" width=\"1\" height=\"1\">" +
                "<img data-src=\"//cdn.example.com/b.jpg\" alt=\"\"><img srcset=\"s.jpg 480w, big.jpg 1200w\" alt=\"c\"><img src=\"/a.png\">",
            "https://example.com/post/"
        )
        assertEquals(listOf("https://example.com/a.png", "https://cdn.example.com/b.jpg", "https://example.com/post/big.jpg"), r.images)
        assertTrue(r.markdown.contains("![A \\[1\\]](https://example.com/a.png)"))
        assertFalse(r.markdown.contains("t.net"))
    }

    @Test
    fun `drops scripts, styles, iframes, forms and navigation`() {
        val out = md(
            "<script>alert(1)</script><style>p{}</style><nav>menu</nav><iframe src=\"https://e.x\"></iframe>" +
                "<form><input value=\"x\"><button>Go</button></form><p>Kept</p>"
        )
        assertEquals("Kept", out)
    }

    @Test
    fun `stops at the character budget`() {
        val html = (0 until 200).joinToString("") { "<p>Paragraph number $it with some words in it.</p>" }
        val r = convert(html, "https://e.com", 500)
        assertTrue(r.truncated)
        assertTrue(r.markdown.length < 700)
    }

    @Test
    fun `keeps raw HTML typed in the page as text`() {
        val out = md("<p>&lt;script&gt;alert(1)&lt;/script&gt; and &lt;img src=x onerror=alert(1)&gt;</p>")
        assertFalse(Regex("(^|[^\\\\])<").containsMatchIn(out))
        assertTrue(out.contains("\\<script\\>"))
    }

    @Test
    fun `page text that looks like flashcards, wiki links or math creates none`() {
        val out =
            md("<p>Q: What is a tide?</p><p>A: The rise and fall of the sea.</p><p>See [[Other Note]] and \$5 and \$10, or \$x\$.</p>")
        assertTrue(Flashcards.parseCards(out, NoteFormat.MARKDOWN).isEmpty())
        assertFalse(out.contains("[["))
        assertTrue(out.contains("\\\$5 and \\\$10"))
    }

    @Test
    fun `drops citation marks, info boxes, nav boxes, edit links and hidden bits`() {
        val out = md(
            "<div class=\"hatnote\">For other uses, see X.</div>" +
                "<table class=\"infobox\"><tr><td>Capital: Napata</td></tr></table>" +
                "<p>Kush was a kingdom.<sup class=\"reference\"><a href=\"#cite_note-1\">[1]</a></sup> It lasted long.<sup>[2]</sup></p>" +
                "<h2>History<span class=\"mw-editsection\">[edit]</span></h2><p>More text.</p>" +
                "<div class=\"navbox\">Navigation links</div><p aria-hidden=\"true\">hidden</p>"
        )
        assertTrue(out.contains("Kush was a kingdom. It lasted long."))
        assertTrue(out.contains("More text."))
        for (bad in listOf("[1]", "[2]", "Napata", "other uses", "Navigation", "hidden", "[edit]")) assertFalse(out.contains(bad), bad)
    }

    @Test
    fun `stops at a trailing References section, but only after real content`() {
        val body = "<p>" + "text ".repeat(900) + "</p>"
        val long = md("$body<h2>References</h2><ol><li>Cite A</li></ol><h2>External links</h2><p>Link</p>")
        assertTrue(long.contains("text text"))
        assertFalse(long.contains("Cite A"))
        assertFalse(long.contains("Link"))
        assertTrue(
            md("<p>Short intro.</p><h2>References</h2><p>Kept because the page is short.</p>").contains("Kept because the page is short.")
        )
    }

    @Test
    fun `drops N min read and a lone dash near the top, keeps them further down`() {
        val top =
            md("<p>9 min read</p><p>Apr 20, 2023</p><p>--</p><h2>Introduction</h2><p>Caching is a technique.</p>", "https://medium.com/x")
        assertFalse(top.contains("min read"))
        assertTrue(top.contains("Apr 20, 2023"))
        assertTrue(top.contains("Caching is a technique."))
        val paras = (0 until 10).joinToString("") { "<p>Paragraph $it.</p>" }
        assertTrue(md("$paras<p>5 min read</p>", "https://example.com").contains("5 min read"))
    }

    @Test
    fun `counts text once however deep it is nested`() {
        var html = ("<p>" + "word ".repeat(400) + "</p>").repeat(60)
        repeat(8) { html = "<div>$html</div>" }
        val out = convert(html, "https://example.org/", 200_000)
        assertTrue(out.markdown.length > 100_000)
        assertFalse(out.truncated)
    }

    @Test
    fun `reads the news fixture into clean Markdown`() {
        val a = PageReader.read(fixture("news.html"), "https://example.com/news/tides")
        assertNotNull(a)
        a!!
        assertTrue(Regex("How Tides Work").containsMatchIn(a.title), a.title)
        assertTrue(Regex("Jane Doe").containsMatchIn(a.byline.orEmpty()), a.byline)
        assertTrue(a.markdown.contains("**bold words**"))
        assertTrue(a.markdown.contains("[relative link](https://example.com/moon)"))
        assertTrue(a.markdown.contains("- Spring tides: Sun and Moon line up"))
        assertTrue(a.markdown.contains("```python"))
        assertTrue(a.markdown.contains("| Phase | Range |"))
        assertTrue(a.markdown.contains("> The sea is never still."))
        assertFalse(Regex("alert\\('inline'\\)|evil\\.example|javascript:").containsMatchIn(a.markdown))
        assertFalse(Regex("(^|[^\\\\])<").containsMatchIn(a.markdown))
        assertEquals(listOf("https://example.com/img/tide.jpg"), a.images)
        assertTrue(a.textLength > 400)
        assertTrue(Flashcards.parseCards(a.markdown, NoteFormat.MARKDOWN).isEmpty())
        assertFalse(a.markdown.contains("[["))
    }

    @Test
    fun `reports little text for a paywall page`() {
        val a = PageReader.read(fixture("paywall.html"), "https://example.com/news/tides")
        assertTrue(a == null || a.textLength < 400)
    }

    @Test
    fun `refuses non-http meta pictures`() {
        assertNull(PageReader.absoluteHttpUrl("javascript:alert(1)", "https://a.com"))
        assertEquals("https://a.com/p.jpg", PageReader.absoluteHttpUrl("/p.jpg", "https://a.com/x/"))
    }

    @Test
    fun `dropping an oversize picture also drops the link it was wrapped in`() {
        val img = "![](data:image/png;base64," + "A".repeat(300) + ")"
        val out = ArticleNote.fitBody("Intro\n\n[" + img + "](https://e.com/f)\n\nText", 60)
        assertFalse(out.contains("]("), out)
        assertTrue(out.contains("Intro"))
    }
}
