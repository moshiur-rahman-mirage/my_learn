package com.mylearn.tracker.domain.article

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Port of mobile/test/articleUrl.test.ts, plus the note builder's pure parts. */
class ArticleUrlTest {
    @Test
    fun `reads the Chrome share format and bare links`() {
        val r = Urls.extractSharedLink("How Tides Work - Example Science\nhttps://example.com/tides?id=7")
        assertEquals("https://example.com/tides?id=7", r.url)
        assertEquals("How Tides Work - Example Science", r.titleHint)
        assertEquals(SharedLink("https://example.com/a/b", null), Urls.extractSharedLink("  https://example.com/a/b  "))
        assertEquals(
            "https://example.com/x",
            Urls.extractSharedLink("Check this out: \"https://example.com/x.\" and also https://other.org/y").url
        )
        assertEquals("Meta Title", Urls.extractSharedLink("https://example.com/p", "Meta Title").titleHint)
    }

    @Test
    fun `never picks up non-http schemes, credentials or overlong links`() {
        for (bad in listOf(
            "javascript:alert(1)",
            "file:///etc/passwd",
            "intent://x#Intent;scheme=https;end",
            "ftp://example.com/x",
            "data:text/html,<b>x</b>",
            "learningtracker://share"
        )) {
            assertNull(Urls.extractSharedLink(bad).url, bad)
        }
        assertNull(Urls.extractSharedLink("https://user:pw@example.com/x").url)
        assertNull(Urls.extractSharedLink("https://example.com/" + "a".repeat(2100)).url)
        assertEquals(SharedLink(null, null), Urls.extractSharedLink(null))
        assertEquals(SharedLink(null, null), Urls.extractSharedLink(""))
        assertNull(Urls.extractSharedLink("just some words").url)
    }

    @Test
    fun `accepts http and https only`() {
        assertTrue(Urls.isFetchable("https://a.com"))
        assertTrue(Urls.isFetchable("http://a.com/x"))
        assertFalse(Urls.isFetchable("ftp://a.com"))
        assertFalse(Urls.isFetchable("https://"))
        assertFalse(Urls.isFetchable("not a url"))
    }

    @Test
    fun `canonical keys match the same article and keep others apart`() {
        assertEquals(
            Urls.canonical("http://example.com/post/1?a=1&b=2&fbclid=zzz"),
            Urls.canonical("https://www.Example.com/post/1/?utm_source=x&b=2&a=1#comments")
        )
        assertNotEquals(Urls.canonical("https://example.com/post/1"), Urls.canonical("https://example.com/post/2"))
        assertNotEquals(Urls.canonical("https://example.com/p?id=1"), Urls.canonical("https://example.com/p?id=2"))
        assertEquals(Urls.canonical("https://example.com/a"), Urls.canonical("https://m.example.com/a"))
        assertEquals("example.com/app#/page/2", Urls.canonical("https://example.com/app#/page/2"))
        assertEquals("example.com:8080/a?q=a%20b", Urls.canonical("https://example.com:8080/a/?q=a+b"))
    }

    @Test
    fun `titles and hosts`() {
        assertEquals("Hello world", Urls.cleanTitle("  Hello \n\t world\u0000 "))
        assertEquals(300, Urls.cleanTitle("x".repeat(500)).length)
        assertEquals("", Urls.cleanTitle(null))
        assertEquals("example.com", Urls.hostOf("https://www.example.com/a"))
        assertEquals("", Urls.hostOf("nonsense"))
    }

    @Test
    fun `private hosts are recognised`() {
        for (h in listOf(
            "http://localhost:8080",
            "http://192.168.1.5/x",
            "http://10.0.0.1",
            "http://172.20.1.1",
            "http://printer.local",
            "http://nas",
            "http://[::1]/",
            "http://[fd00::1]/"
        )) {
            assertTrue(Urls.isPrivateHost(h), h)
        }
        assertFalse(Urls.isPrivateHost("https://example.com"))
        assertFalse(Urls.isPrivateHost("http://172.32.0.1"))
    }

    @Test
    fun `the note has a header, a safe source link and a fitted body`() {
        val note = ArticleNote.build(
            NoteParts(
                title = "Tides *now*",
                url = "https://www.example.com/t",
                day = "2026-12-08",
                byline = "By Ann Lee",
                siteName = "Example",
                body = "Text."
            )
        )
        assertEquals("# Tides \\*now\\*\n\n*[Example](https://www.example.com/t) · by Ann Lee · saved 2026-12-08*\n\n---\n\nText.", note)
        assertNull(ArticleNote.usefulByline("Contributors to Wikimedia projects"))
        assertEquals("en.wikipedia.org", ArticleNote.displaySite("Wikimedia Foundation, Inc.", "https://en.wikipedia.org/wiki/X"))
        val link = ArticleNote.build(NoteParts(title = "", url = "javascript:alert(1)", day = "d", body = "", kind = ArticleKind.LINK))
        assertTrue(link.startsWith("# Untitled"))
        assertTrue(link.endsWith("Only the link was saved."))
        assertEquals("data:image/png;base64,AAA=", ArticleNote.leadImageOf("![](data:image/png;base64,AAA=)\n\n# T"))
        assertNull(ArticleNote.leadImageOf("# T"))
        val fitted = ArticleNote.fitBody("a ![](data:image/png;base64,${"A".repeat(500)}) b", 100)
        assertEquals("a  b", fitted)
        assertEquals("1\\. one\n\n\\- two\n\n\\Q: three", ArticleMarkdown.plainTextToMarkdown("1. one\n- two\nQ: three"))
        assertEquals("Hello\nworld", ArticleNote.previewText("# Hello\n\n[world](https://x.y)"))
    }
}

/** The pure part of the offline queue tests in mobile/test/savedArticles.test.ts. */
class ArticleQueueTest {
    private val now = "2026-12-04T10:00:00.000Z"

    @Test
    fun `queues valid links once, by canonical address, up to the cap`() {
        val q = ArticleQueue.enqueue(emptyList(), "https://example.com/a?utm_source=x", "A", now)
        assertTrue(q.added)
        assertEquals(NotQueued.DUPLICATE, ArticleQueue.enqueue(q.queue, "http://www.example.com/a/", null, now).reason)
        assertEquals(NotQueued.INVALID, ArticleQueue.enqueue(q.queue, "javascript:alert(1)", null, now).reason)
        assertEquals(2, ArticleQueue.enqueue(q.queue, "https://example.com/b", null, now).queue.size)
        var full = emptyList<QueueEntry>()
        repeat(ArticleLimits.MAX_QUEUE) { full = ArticleQueue.enqueue(full, "https://example.com/$it", null, now).queue }
        assertEquals(NotQueued.FULL, ArticleQueue.enqueue(full, "https://example.com/extra", null, now).reason)
    }

    @Test
    fun `counts failures, gives up after too many, and survives garbage`() {
        var q = ArticleQueue.enqueue(emptyList(), "https://example.com/a", null, now).queue
        repeat(ArticleLimits.MAX_QUEUE_ATTEMPTS - 1) { q = ArticleQueue.recordFailure(q, "https://example.com/a", "boom") }
        assertFalse(ArticleQueue.isGivenUp(q[0]))
        q = ArticleQueue.recordFailure(q, "https://example.com/a", "boom")
        assertTrue(ArticleQueue.isGivenUp(q[0]))
        assertEquals("boom", q[0].lastError)
        assertEquals(q, ArticleQueue.parse(ArticleQueue.serialize(q)))
        assertEquals(emptyList<QueueEntry>(), ArticleQueue.remove(q, "https://www.example.com/a/"))
        assertEquals(emptyList<QueueEntry>(), ArticleQueue.parse("not json"))
        assertEquals(emptyList<QueueEntry>(), ArticleQueue.parse("{\"a\":1}"))
        assertEquals(
            listOf(QueueEntry("https://ok.com/a", null, "", 0, null)),
            ArticleQueue.parse("[1, null, {\"url\":\"file:///x\"}, {\"url\":\"https://ok.com/a\",\"attempts\":-3}]")
        )
    }
}
