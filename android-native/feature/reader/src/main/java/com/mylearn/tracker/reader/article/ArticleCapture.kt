package com.mylearn.tracker.reader.article

import com.mylearn.tracker.domain.article.ArticleError
import com.mylearn.tracker.domain.article.ArticleErrorCode
import com.mylearn.tracker.domain.article.ArticleImages
import com.mylearn.tracker.domain.article.ArticleLimits
import com.mylearn.tracker.domain.article.ImageBudget
import com.mylearn.tracker.domain.article.Urls
import java.util.Base64
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** What the extractor returns for one page. */
class ExtractedArticle(
    val title: String,
    val byline: String?,
    val siteName: String?,
    /** Markdown with absolute http(s) image URLs still in it */
    val markdown: String,
    val images: List<String>,
    val leadImage: String?,
    /** readable characters, to spot paywalls and empty pages */
    val textLength: Int,
    val truncated: Boolean
)

/** The article as fetched and read, ready to preview and save. */
data class ArticleDraft(
    val url: String,
    val canonical: String,
    val title: String,
    val byline: String?,
    val siteName: String?,
    /** Markdown body, images already embedded as data: URIs */
    val body: String,
    /** the lead picture as a data: URI, if one was found */
    val leadImage: String?,
    val textLength: Int,
    /** too little text: probably a paywall, a login wall or a page that needs scripts */
    val thin: Boolean,
    val imagesEmbedded: Int,
    val imagesSkipped: Int,
    val truncated: Boolean
)

class ExtractRequest(val b64: String, val charset: String, val url: String, val maxChars: Int)

sealed interface CaptureProgress {
    data object Fetching : CaptureProgress

    data object Reading : CaptureProgress

    data class Images(val done: Int, val total: Int) : CaptureProgress
}

/** The network and WebView behind [ArticleCapture.capture] (tests pass fakes). */
interface CaptureDeps {
    suspend fun fetchPage(url: String): Pair<FetchedBytes, String>

    suspend fun extract(req: ExtractRequest): ExtractedArticle?

    suspend fun fetchImage(url: String): FetchedBytes
}

object LiveCaptureDeps : CaptureDeps {
    lateinit var extractor: ArticleExtractor

    override suspend fun fetchPage(url: String): Pair<FetchedBytes, String> {
        val r = ArticleFetch.bytes(url, checkType = ArticleFetch::requireHtml)
        return r to ArticleFetch.detectCharset(r.contentType, r.bytes)
    }

    override suspend fun extract(req: ExtractRequest) = extractor.extract(req)

    override suspend fun fetchImage(url: String) =
        ArticleFetch.bytes(url, maxBytes = 2 * 1024 * 1024, timeoutMs = 10_000, accept = ArticleFetch.IMAGE_ACCEPT)
}

/** Fetch, read and clean one article (mobile/src/article/capture.ts). "No text found" is a draft with `thin = true`, not an error. */
object ArticleCapture {
    private const val IMAGE_BATCH = 4

    suspend fun capture(
        url: String,
        titleHint: String?,
        deps: CaptureDeps,
        budget: ImageBudget = ImageBudget(),
        onProgress: (CaptureProgress) -> Unit = {}
    ): ArticleDraft {
        if (!Urls.isFetchable(url)) throw ArticleError(ArticleErrorCode.BAD_URL, "Not a web link")
        onProgress(CaptureProgress.Fetching)
        val (page, charset) = deps.fetchPage(url)
        onProgress(CaptureProgress.Reading)
        val b64 = Base64.getEncoder().encodeToString(page.bytes)
        val article = deps.extract(ExtractRequest(b64, charset, page.finalUrl, ArticleLimits.MAX_BODY_CHARS))
        val title = Urls.cleanTitle(article?.title).ifEmpty {
            Urls.cleanTitle(titleHint)
        }.ifEmpty { Urls.hostOf(url) }.ifEmpty { "Saved article" }
        val base = ArticleDraft(
            url = url,
            canonical = Urls.canonical(if (page.finalUrl != url) page.finalUrl else url),
            title = title,
            byline = article?.byline,
            siteName = article?.siteName,
            body = "",
            leadImage = null,
            textLength = article?.textLength ?: 0,
            thin = article == null || article.textLength < ArticleLimits.MIN_ARTICLE_CHARS,
            imagesEmbedded = 0,
            imagesSkipped = 0,
            truncated = article?.truncated ?: false
        )
        if (article == null || article.markdown.isBlank()) return base.copy(thin = true)

        val leadUrl = article.leadImage
        var leadImage: String? = null
        if (leadUrl != null) {
            download(leadUrl, deps, ArticleLimits.MAX_LEAD_IMAGE_BYTES)?.let {
                leadImage =
                    "data:${it.second};base64,${Base64.getEncoder().encodeToString(it.first)}"
            }
        }
        // the lead picture is shown at the top, so the same picture is not embedded again inside the text
        val wanted = article.images.filter { !(leadImage != null && it == leadUrl) }.take(40)
        val data = LinkedHashMap<String, String>()
        var tried = 0
        var i = 0
        while (i < wanted.size && budget.canTry()) {
            val batch = wanted.subList(i, minOf(wanted.size, i + IMAGE_BATCH)).take(maxOf(0, ArticleLimits.MAX_IMAGES - tried))
            if (batch.isEmpty()) break
            tried += batch.size
            onProgress(CaptureProgress.Images(minOf(i, wanted.size), minOf(wanted.size, ArticleLimits.MAX_IMAGES)))
            val got = coroutineScope { batch.map { u -> async { download(u, deps, budget.maxDownload) } }.map { it.await() } }
            batch.forEachIndexed { k, u ->
                val img = got[k]
                if (img != null &&
                    budget.take(img.first.size)
                ) {
                    data[u] = "data:${img.second};base64,${Base64.getEncoder().encodeToString(img.first)}"
                }
            }
            i += IMAGE_BATCH
        }
        val body = ArticleImages.embed(article.markdown, data)
        return base.copy(body = body, leadImage = leadImage, imagesEmbedded = data.size, imagesSkipped = article.images.size - data.size)
    }

    private suspend fun download(url: String, deps: CaptureDeps, max: Int): Pair<ByteArray, String>? = try {
        val r = deps.fetchImage(url)
        if (r.bytes.size > max) null else ArticleImages.sniffType(r.bytes)?.let { r.bytes to it }
    } catch (e: CancellationException) {
        throw e
    } catch (e: ArticleError) {
        if (e.code == ArticleErrorCode.CANCELLED) throw e
        null // a missing picture never stops the article
    } catch (e: Exception) {
        null
    }
}
