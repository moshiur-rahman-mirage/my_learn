package com.mylearn.tracker.domain.article

/** Failure codes of saving an article (mobile/src/article/errors.ts). */
enum class ArticleErrorCode { OFFLINE, TIMEOUT, HTTP, NOT_HTML, TOO_LARGE, BAD_URL, EMPTY, CANCELLED, EXTRACTOR, NOT_READY }

/** A failure while saving an article, with a code the screen turns into a plain message. */
class ArticleError(val code: ArticleErrorCode, message: String, val status: Int? = null) : Exception(message) {
    companion object {
        fun describe(e: Throwable): String = if (e is ArticleError) {
            when (e.code) {
                // also what a refused or unanswered address gives (a router, a private server): not only "no internet"
                ArticleErrorCode.OFFLINE -> "Could not reach the site. Check your connection and the link."

                ArticleErrorCode.TIMEOUT -> "The site took too long to answer."

                ArticleErrorCode.HTTP -> if (e.status == 401 || e.status == 403) {
                    "The site refused to share this page (login or paywall)."
                } else {
                    "The site answered with an error (${e.status ?: "?"})."
                }

                ArticleErrorCode.NOT_HTML -> "This link is not a web page."

                ArticleErrorCode.TOO_LARGE -> "The page is too large to save."

                ArticleErrorCode.BAD_URL -> "This is not a valid web link."

                ArticleErrorCode.EMPTY -> "No readable article text was found."

                ArticleErrorCode.CANCELLED -> "Cancelled."

                ArticleErrorCode.NOT_READY -> "The page reader is not ready yet. Try again in a moment."

                ArticleErrorCode.EXTRACTOR -> e.message?.ifEmpty { null } ?: "Could not read this page."
            }
        } else {
            e.message ?: "Something went wrong."
        }
    }
}

/** Picture handling for saved articles (mobile/src/article/images.ts). */
object ArticleImages {
    /** The image type by its first bytes, never by what the server claims. SVG and everything else is refused. */
    fun sniffType(b: ByteArray): String? {
        fun at(i: Int) = b[i].toInt() and 0xff
        return when {
            b.size >= 8 && at(0) == 0x89 && at(1) == 0x50 && at(2) == 0x4e && at(3) == 0x47 -> "image/png"

            b.size >= 3 && at(0) == 0xff && at(1) == 0xd8 && at(2) == 0xff -> "image/jpeg"

            b.size >= 6 && at(0) == 0x47 && at(1) == 0x49 && at(2) == 0x46 && at(3) == 0x38 -> "image/gif"

            b.size >= 12 && at(0) == 0x52 && at(1) == 0x49 && at(2) == 0x46 && at(3) == 0x46 &&
                at(8) == 0x57 && at(9) == 0x45 && at(10) == 0x42 && at(11) == 0x50 -> "image/webp"

            else -> null
        }
    }

    private val IMAGE = Regex("""!\[((?:\\.|[^\]\\])*)\]\((https?:[^)\s]+)\)""")
    private val EMPTY_LINK = Regex("""\[\s*\]\([^)\s]*\)""")

    /**
     * Replaces image URLs in the Markdown by data: URIs; images that are not in [dataUris] are removed (with their
     * link wrapper kept as plain link text).
     */
    fun embed(markdown: String, dataUris: Map<String, String>): String =
        markdown.replace(IMAGE) { m -> dataUris[m.groupValues[2]]?.let { "![${m.groupValues[1]}]($it)" } ?: "" }.replace(EMPTY_LINK, "")
}

/** Tracks how much image data a note may still hold. */
class ImageBudget(
    private val maxCount: Int = ArticleLimits.MAX_IMAGES,
    private val maxEach: Int = ArticleLimits.MAX_EMBEDDED_IMAGE_BYTES,
    private val maxTotal: Int = ArticleLimits.MAX_EMBEDDED_TOTAL_BYTES,
    val maxDownload: Int = ArticleLimits.MAX_IMAGE_BYTES
) {
    private var used = 0
    private var count = 0

    /** Another download is allowed (count only; the size is checked once it is read). */
    fun canTry(): Boolean = count < maxCount

    /** Counts an image of [bytes] if it fits, and says whether it may be embedded. */
    fun take(bytes: Int): Boolean {
        if (bytes <= 0 || bytes > maxEach) return false
        if (used + bytes > maxTotal) return false
        used += bytes
        count++
        return true
    }

    val embeddedBytes: Int get() = used
}
