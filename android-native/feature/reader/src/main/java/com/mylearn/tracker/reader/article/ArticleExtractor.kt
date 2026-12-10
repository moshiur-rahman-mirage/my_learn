package com.mylearn.tracker.reader.article

import android.util.Base64
import com.mylearn.tracker.domain.article.ArticleError
import com.mylearn.tracker.domain.article.ArticleErrorCode
import com.mylearn.tracker.domain.article.PageReader
import java.nio.charset.Charset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val READ_TIMEOUT_MS = 45_000L

/**
 * Reads web pages for Save-article, natively (decision 2026-12-08): jsoup + Readability4J + the Markdown converter in
 * `:core:domain` ([PageReader]). The page is only ever parsed as inert data: no page script runs and no page resource
 * loads. Replaces the hidden extractor WebView of mobile/src/ui/ArticleExtractorHost.tsx.
 */
class ArticleExtractor {
    /** Reads one page. Throws [ArticleError] (EXTRACTOR on failure or after 45 s). */
    suspend fun extract(req: ExtractRequest): ExtractedArticle? = try {
        withTimeout(READ_TIMEOUT_MS) {
            withContext(Dispatchers.Default) {
                val bytes = Base64.decode(req.b64, Base64.DEFAULT)
                val html = String(bytes, runCatching { Charset.forName(req.charset) }.getOrDefault(Charsets.UTF_8))
                PageReader.read(html, req.url, req.maxChars)?.let {
                    ExtractedArticle(it.title, it.byline, it.siteName, it.markdown, it.images, it.leadImage, it.textLength, it.truncated)
                }
            }
        }
    } catch (e: TimeoutCancellationException) {
        throw ArticleError(ArticleErrorCode.EXTRACTOR, "Reading the page took too long.")
    } catch (e: CancellationException) {
        throw e
    } catch (e: ArticleError) {
        throw e
    } catch (e: Exception) {
        throw ArticleError(ArticleErrorCode.EXTRACTOR, e.message ?: "Could not read this page.")
    }
}
