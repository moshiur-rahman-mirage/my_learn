package com.mylearn.tracker.reader.article

import com.mylearn.tracker.domain.article.ArticleError
import com.mylearn.tracker.domain.article.ArticleErrorCode
import com.mylearn.tracker.domain.article.ArticleLimits
import com.mylearn.tracker.domain.article.Urls
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class FetchedBytes(
    val bytes: ByteArray,
    val contentType: String,
    /** the address after redirects */
    val finalUrl: String
)

/** Downloads for saving articles (mobile/src/article/fetchLimited.ts): a timeout, a size cap, http(s) only, a desktop User-Agent. */
object ArticleFetch {
    const val DESKTOP_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
    private const val PAGE_ACCEPT = "text/html,application/xhtml+xml;q=0.9,*/*;q=0.5"
    const val IMAGE_ACCEPT = "image/avif,image/webp,image/png,image/jpeg,image/gif;q=0.9,*/*;q=0.1"

    private val client = OkHttpClient.Builder().followRedirects(true).followSslRedirects(true).build()

    /** GET [url]; cancelling the coroutine cancels the request. [checkType] may throw to refuse the content type before the body is read. */
    suspend fun bytes(
        url: String,
        maxBytes: Int = ArticleLimits.MAX_PAGE_BYTES,
        timeoutMs: Long = ArticleLimits.FETCH_TIMEOUT_MS,
        accept: String = PAGE_ACCEPT,
        checkType: (String) -> Unit = {}
    ): FetchedBytes {
        if (!Urls.isFetchable(url)) throw ArticleError(ArticleErrorCode.BAD_URL, "Not a web link")
        return withContext(Dispatchers.IO) {
            val job = coroutineContext[Job]
            val call = client.newBuilder().callTimeout(timeoutMs, TimeUnit.MILLISECONDS).build().newCall(
                Request.Builder().url(
                    url
                ).header("User-Agent", DESKTOP_UA).header("Accept", accept).header("Accept-Language", "en-US,en;q=0.8").build()
            )
            // blocking reads do not notice a cancelled coroutine: a watcher cancels the call when it is cancelled
            coroutineScope {
                val watcher = launch {
                    try {
                        awaitCancellation()
                    } finally {
                        call.cancel()
                    }
                }
                try {
                    call.execute().use { res ->
                        if (!res.isSuccessful) throw ArticleError(ArticleErrorCode.HTTP, "HTTP ${res.code}", res.code)
                        val finalUrl = res.request.url.toString()
                        if (!Urls.isFetchable(finalUrl)) {
                            throw ArticleError(ArticleErrorCode.BAD_URL, "The link redirected to something that is not a web page")
                        }
                        val contentType = res.header("content-type").orEmpty()
                        checkType(contentType)
                        val declared = res.header("content-length")?.toLongOrNull()
                        if (declared != null &&
                            declared > maxBytes
                        ) {
                            throw ArticleError(ArticleErrorCode.TOO_LARGE, "The download is larger than the limit")
                        }
                        val out = ByteArrayOutputStream()
                        val source = res.body.source()
                        val buf = ByteArray(8192)
                        while (true) {
                            val n = source.read(buf)
                            if (n < 0) break
                            if (out.size() + n >
                                maxBytes
                            ) {
                                throw ArticleError(ArticleErrorCode.TOO_LARGE, "The download is larger than the limit")
                            }
                            out.write(buf, 0, n)
                        }
                        FetchedBytes(out.toByteArray(), contentType, finalUrl)
                    }
                } catch (e: ArticleError) {
                    throw e
                } catch (e: IOException) {
                    when {
                        job?.isCancelled == true -> throw ArticleError(ArticleErrorCode.CANCELLED, "Cancelled")

                        e is InterruptedIOException && e.message?.contains("timeout", ignoreCase = true) == true ->
                            throw ArticleError(ArticleErrorCode.TIMEOUT, "Timed out")

                        else -> throw ArticleError(ArticleErrorCode.OFFLINE, e.message ?: "Network error")
                    }
                } finally {
                    watcher.cancel()
                }
            }
        }
    }

    /** Pages must be HTML, XHTML or plain text. */
    fun requireHtml(contentType: String) {
        if (contentType.isNotEmpty() &&
            !Regex("(text/html|application/xhtml|text/plain)", RegexOption.IGNORE_CASE).containsMatchIn(contentType)
        ) {
            throw ArticleError(ArticleErrorCode.NOT_HTML, "Not a web page (${contentType.substringBefore(';')})")
        }
    }

    private val HEADER_CHARSET = Regex("""charset\s*=\s*["']?([\w.:-]+)""", RegexOption.IGNORE_CASE)
    private val META_CHARSET = Regex("""<meta[^>]+charset\s*=\s*["']?([\w.:-]+)""", RegexOption.IGNORE_CASE)

    /** The text encoding of a page: the HTTP header, else a <meta charset>, else UTF-8. */
    fun detectCharset(contentType: String, bytes: ByteArray): String {
        HEADER_CHARSET.find(contentType)?.groupValues?.get(1)?.let { return it.lowercase() }
        val head = String(bytes, 0, minOf(bytes.size, 4096), Charsets.ISO_8859_1)
        return (META_CHARSET.find(head)?.groupValues?.get(1) ?: "utf-8").lowercase()
    }
}
