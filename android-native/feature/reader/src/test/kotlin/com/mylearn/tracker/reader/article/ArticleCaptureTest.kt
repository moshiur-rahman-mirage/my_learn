package com.mylearn.tracker.reader.article

import com.mylearn.tracker.domain.article.ArticleError
import com.mylearn.tracker.domain.article.ArticleErrorCode
import com.mylearn.tracker.domain.article.ArticleLimits
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The captureArticle cases of mobile/test/articleCapture.test.ts, with a fake network and extractor. */
class ArticleCaptureTest {
    private val png = byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 1, 2, 3, 4)
    private val svg = "<svg xmlns=\"http://www.w3.org/2000/svg\"><script>alert(1)</script></svg>".toByteArray()
    private val longText = "word ".repeat(200)

    private fun article(
        title: String = "The Title",
        textLength: Int = 1000,
        markdown: String = "$longText\n\n![a](https://img.example/a.png)\n\n![b](https://img.example/b.svg)" +
            "\n\n![c](https://img.example/c.jpg)",
        images: List<String> = listOf("https://img.example/a.png", "https://img.example/b.svg", "https://img.example/c.jpg")
    ) = ExtractedArticle(title, "Ann", "Site", markdown, images, null, textLength, false)

    private class Deps(
        val article: ExtractedArticle?,
        val images: Map<String, Any> = emptyMap(),
        val onImage: (String) -> Unit = {},
        val onPage: suspend () -> Unit = {}
    ) : CaptureDeps {
        override suspend fun fetchPage(url: String): Pair<FetchedBytes, String> {
            onPage()
            return FetchedBytes(byteArrayOf(1), "text/html", url) to "utf-8"
        }

        override suspend fun extract(req: ExtractRequest) = article

        override suspend fun fetchImage(url: String): FetchedBytes {
            onImage(url)
            return when (val r = images[url]) {
                null -> throw ArticleError(ArticleErrorCode.HTTP, "nope", 404)
                is Throwable -> throw r
                else -> FetchedBytes(r as ByteArray, "image/x", url)
            }
        }
    }

    private fun capture(url: String, hint: String?, deps: CaptureDeps) = runBlocking { ArticleCapture.capture(url, hint, deps) }

    @Test
    fun `embeds images that pass the checks and drops the rest`() {
        val big = ByteArray(200_000) { 0xff.toByte() }.also {
            it[1] = 0xd8.toByte()
        }
        val d = capture(
            "https://example.com/p",
            null,
            Deps(
                article(),
                mapOf("https://img.example/a.png" to png, "https://img.example/b.svg" to svg, "https://img.example/c.jpg" to big)
            )
        )
        assertFalse(d.thin)
        assertEquals("The Title", d.title)
        assertEquals(1, d.imagesEmbedded)
        assertTrue(d.body.contains("![a](data:image/png;base64,"))
        assertFalse(d.body.contains("b.svg"))
        assertFalse(d.body.contains("c.jpg"))
        assertFalse(d.body.contains("https://img.example"))
        assertEquals(2, d.imagesSkipped)
    }

    @Test
    fun `a failing image never fails the article`() {
        val d = capture(
            "https://example.com/p",
            null,
            Deps(article(), mapOf("https://img.example/a.png" to ArticleError(ArticleErrorCode.OFFLINE, "x")))
        )
        assertEquals(0, d.imagesEmbedded)
        assertTrue(d.body.contains("word word"))
    }

    @Test
    fun `uses the share title when the page has none, and the host as a last resort`() {
        assertEquals("Shared Title", capture("https://example.com/p", "Shared Title", Deps(article(title = ""))).title)
        assertEquals("example.com", capture("https://www.example.com/p", null, Deps(article(title = ""))).title)
    }

    @Test
    fun `flags thin pages instead of failing`() {
        val thin = capture("https://example.com/p", null, Deps(article(textLength = 120, markdown = "Subscribe to read")))
        assertTrue(thin.thin)
        val none = capture("https://example.com/p", "Hint", Deps(null))
        assertTrue(none.thin)
        assertEquals("", none.body)
        assertEquals("Hint", none.title)
    }

    @Test
    fun `never downloads more than 12 images`() {
        val urls = (0 until 30).map { "https://img.example/$it.png" }
        val fetched = AtomicInteger()
        val deps = Deps(
            article(images = urls, markdown = urls.mapIndexed { i, u -> "![$i]($u)" }.joinToString("\n\n")),
            urls.associateWith { png },
            onImage = { fetched.incrementAndGet() }
        )
        val d = capture("https://example.com/p", null, deps)
        assertTrue(fetched.get() <= ArticleLimits.MAX_IMAGES)
        assertTrue(d.imagesEmbedded <= ArticleLimits.MAX_IMAGES)
    }

    @Test
    fun `stops when cancelled`() {
        val deps = Deps(
            article(),
            onPage = {
                currentCoroutineContext().job.cancel()
                yield()
            }
        )
        assertThrows(CancellationException::class.java) { capture("https://example.com/p", null, deps) }
    }

    @Test
    fun `rejects addresses that are not web links`() {
        val e = assertThrows(ArticleError::class.java) { capture("file:///etc/passwd", null, Deps(article())) }
        assertEquals(ArticleErrorCode.BAD_URL, e.code)
    }
}
