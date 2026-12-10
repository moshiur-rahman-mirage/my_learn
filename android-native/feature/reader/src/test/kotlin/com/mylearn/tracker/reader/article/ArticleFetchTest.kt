package com.mylearn.tracker.reader.article

import com.mylearn.tracker.domain.article.ArticleError
import com.mylearn.tracker.domain.article.ArticleErrorCode
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/** The fetch cases of mobile/test/articleCapture.test.ts, against a local web server. */
class ArticleFetchTest {
    private lateinit var server: MockWebServer

    @BeforeEach
    fun start() {
        server = MockWebServer()
        server.start()
    }

    @AfterEach
    fun stop() {
        runCatching { server.close() }
    }

    private fun code(block: suspend () -> Unit): ArticleErrorCode = runBlocking {
        try {
            block()
            error("expected an ArticleError")
        } catch (e: ArticleError) {
            e.code
        }
    }

    @Test
    fun `non-http addresses are refused without any request`() {
        for (u in listOf("file:///x", "javascript:alert(1)", "ftp://a.com/x", "intent://x")) {
            assertEquals(ArticleErrorCode.BAD_URL, code { ArticleFetch.bytes(u) })
        }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `sends a desktop browser user agent and returns the bytes and final address`() {
        server.enqueue(MockResponse.Builder().addHeader("Content-Type", "text/html; charset=utf-8").body("hi").build())
        val r = runBlocking { ArticleFetch.bytes(server.url("/start").toString()) }
        assertEquals("hi", String(r.bytes))
        assertEquals(server.url("/start").toString(), r.finalUrl)
        val ua = server.takeRequest().headers["User-Agent"].orEmpty()
        assertTrue(Regex("Windows NT 10\\.0.*Chrome").containsMatchIn(ua))
    }

    @Test
    fun `follows a redirect and reports the final address`() {
        server.enqueue(MockResponse.Builder().code(302).addHeader("Location", "/final").build())
        server.enqueue(MockResponse.Builder().body("ok").build())
        val r = runBlocking { ArticleFetch.bytes(server.url("/start").toString()) }
        assertEquals(server.url("/final").toString(), r.finalUrl)
    }

    @Test
    fun `a redirect to a non-web address fails`() {
        server.enqueue(MockResponse.Builder().code(302).addHeader("Location", "file:///etc/passwd").build())
        val c = code { ArticleFetch.bytes(server.url("/a").toString()) }
        // OkHttp does not follow it: the 302 itself comes back as an error, so the file is never read
        assertTrue(c == ArticleErrorCode.BAD_URL || c == ArticleErrorCode.OFFLINE || c == ArticleErrorCode.HTTP)
    }

    @Test
    fun `refuses by Content-Length before reading and by the stream while reading`() {
        server.enqueue(MockResponse.Builder().body("x".repeat(5000)).build())
        assertEquals(ArticleErrorCode.TOO_LARGE, code { ArticleFetch.bytes(server.url("/a").toString(), maxBytes = 1000) })
        server.enqueue(MockResponse.Builder().chunkedBody("x".repeat(5000), 500).build())
        assertEquals(ArticleErrorCode.TOO_LARGE, code { ArticleFetch.bytes(server.url("/b").toString(), maxBytes = 1000) })
    }

    @Test
    fun `maps HTTP errors, network failures and timeouts`() {
        server.enqueue(MockResponse.Builder().code(403).build())
        val http = runBlocking {
            try {
                ArticleFetch.bytes(server.url("/a").toString())
                null
            } catch (e: ArticleError) {
                e
            }
        }
        assertEquals(ArticleErrorCode.HTTP, http?.code)
        assertEquals(403, http?.status)

        server.enqueue(MockResponse.Builder().headersDelay(3, TimeUnit.SECONDS).body("late").build())
        assertEquals(ArticleErrorCode.TIMEOUT, code { ArticleFetch.bytes(server.url("/slow").toString(), timeoutMs = 200) })

        val dead = server.url("/gone").toString()
        server.close()
        assertEquals(ArticleErrorCode.OFFLINE, code { ArticleFetch.bytes(dead) })
    }

    @Test
    fun `cancelling the coroutine stops the request`() {
        server.enqueue(MockResponse.Builder().headersDelay(10, TimeUnit.SECONDS).body("late").build())
        runBlocking {
            val job = async { runCatching { ArticleFetch.bytes(server.url("/a").toString(), timeoutMs = 20_000) } }
            delay(300)
            job.cancel()
            withTimeout(3000) { job.join() }
            assertTrue(job.isCancelled)
        }
    }

    @Test
    fun `only HTML-like pages are accepted`() {
        ArticleFetch.requireHtml("text/html; charset=utf-8")
        ArticleFetch.requireHtml("application/xhtml+xml")
        ArticleFetch.requireHtml("")
        assertThrows(ArticleError::class.java) { ArticleFetch.requireHtml("application/pdf") }
        assertThrows(ArticleError::class.java) { ArticleFetch.requireHtml("image/png") }
    }

    @Test
    fun `finds the page encoding from the header or a meta tag`() {
        assertEquals("iso-8859-1", ArticleFetch.detectCharset("text/html; charset=ISO-8859-1", ByteArray(0)))
        assertEquals("windows-1252", ArticleFetch.detectCharset("text/html", "<html><head><meta charset=\"windows-1252\">".toByteArray()))
        assertEquals(
            "shift_jis",
            ArticleFetch.detectCharset(
                "text/html",
                "<meta http-equiv=\"Content-Type\" content=\"text/html; charset=shift_jis\">".toByteArray()
            )
        )
        assertEquals("utf-8", ArticleFetch.detectCharset("text/html", "<html>".toByteArray()))
    }
}
