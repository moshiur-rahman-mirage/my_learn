package com.mylearn.tracker.domain.article

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ArticleImagesTest {
    private fun bytes(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }

    @Test
    fun `types are known by their first bytes`() {
        assertEquals("image/png", ArticleImages.sniffType(bytes(0x89, 0x50, 0x4e, 0x47, 0, 0, 0, 0)))
        assertEquals("image/jpeg", ArticleImages.sniffType(bytes(0xff, 0xd8, 0xff, 0xe0)))
        assertEquals("image/gif", ArticleImages.sniffType("GIF89a".toByteArray()))
        assertEquals("image/webp", ArticleImages.sniffType("RIFF1234WEBP".toByteArray()))
        assertNull(ArticleImages.sniffType("<svg xmlns=".toByteArray()))
        assertNull(ArticleImages.sniffType(ByteArray(0)))
    }

    @Test
    fun `images are embedded, the others dropped with their empty links`() {
        val md = "A ![cat](https://x.org/a.png) and ![dog](https://x.org/b.png) and [![x](https://x.org/c.png)](https://x.org/page)."
        val out = ArticleImages.embed(md, mapOf("https://x.org/a.png" to "data:image/png;base64,AAAA"))
        assertEquals("A ![cat](data:image/png;base64,AAAA) and  and .", out)
    }

    @Test
    fun `a data uri containing a dollar sign is kept as it is`() {
        val out = ArticleImages.embed("![a](https://x.org/a.png)", mapOf("https://x.org/a.png" to "data:image/png;base64,\$1"))
        assertEquals("![a](data:image/png;base64,\$1)", out)
    }

    @Test
    fun `the budget limits each image, the total and the count`() {
        val b = ImageBudget(maxCount = 2, maxEach = 100, maxTotal = 150)
        assertFalse(b.take(0))
        assertFalse(b.take(101))
        assertTrue(b.take(100))
        assertFalse(b.take(60))
        assertTrue(b.take(50))
        assertFalse(b.canTry())
        assertEquals(150, b.embeddedBytes)
    }

    @Test
    fun `errors are described in plain words`() {
        assertEquals(
            "The site refused to share this page (login or paywall).",
            ArticleError.describe(ArticleError(ArticleErrorCode.HTTP, "x", 403))
        )
        assertEquals("The site answered with an error (500).", ArticleError.describe(ArticleError(ArticleErrorCode.HTTP, "x", 500)))
        assertEquals("boom", ArticleError.describe(IllegalStateException("boom")))
    }
}
