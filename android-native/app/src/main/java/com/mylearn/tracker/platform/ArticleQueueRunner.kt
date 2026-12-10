package com.mylearn.tracker.platform

import android.content.Context
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.ArticleQueueStore
import com.mylearn.tracker.data.repo.SaveInput
import com.mylearn.tracker.data.repo.SavedArticles
import com.mylearn.tracker.domain.article.ArticleError
import com.mylearn.tracker.domain.article.ArticleErrorCode
import com.mylearn.tracker.domain.article.ArticleKind
import com.mylearn.tracker.domain.article.ArticleQueue
import com.mylearn.tracker.reader.article.ArticleCapture
import com.mylearn.tracker.reader.article.ArticleExtractor
import com.mylearn.tracker.reader.article.LiveCaptureDeps
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.sync.Mutex

/** Downloads the links queued while offline (mobile/src/data/articleQueue.ts processQueue). */
object ArticleQueueRunner {
    private val running = Mutex()
    private var extractor: ArticleExtractor? = null

    /** The network and WebView behind article capture; the extractor WebView is created on first use. */
    fun deps(context: Context): LiveCaptureDeps {
        if (extractor == null) {
            extractor = ArticleExtractor()
            LiveCaptureDeps.extractor = extractor!!
        }
        return LiveCaptureDeps
    }

    /**
     * Downloads queued links one by one. Stops at the first "no internet" (they stay queued). A link that fails for
     * another reason is retried on later runs; after too many failures it is saved as a plain link so it is not lost.
     * Returns how many articles were saved.
     */
    suspend fun run(context: Context): Int {
        if (!running.tryLock()) return 0
        try {
            val deps = deps(context)
            var saved = 0
            for (entry in AppGraph.read { ArticleQueueStore.load(it) }) {
                if (AppGraph.read { SavedArticles.find(it, entry.url) } != null) {
                    AppGraph.write { ArticleQueueStore.remove(it, entry.url) }
                    continue
                }
                try {
                    val draft = ArticleCapture.capture(entry.url, entry.titleHint, deps)
                    AppGraph.write { db ->
                        SavedArticles.save(
                            db,
                            SaveInput(
                                title = draft.title,
                                url = entry.url,
                                body = if (draft.thin) "" else draft.body,
                                byline = draft.byline,
                                siteName = draft.siteName,
                                leadImage = draft.leadImage,
                                kind = if (draft.thin) ArticleKind.LINK else ArticleKind.ARTICLE
                            )
                        )
                        ArticleQueueStore.remove(db, entry.url)
                    }
                    saved++
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val code = (e as? ArticleError)?.code
                    if (code == ArticleErrorCode.OFFLINE || code == ArticleErrorCode.CANCELLED || code == ArticleErrorCode.NOT_READY) break
                    // a slow connection is not the link's fault: it stays queued without using up an attempt
                    if (code == ArticleErrorCode.TIMEOUT) continue
                    val gaveUp = AppGraph.write { db ->
                        val next = ArticleQueue.recordFailure(ArticleQueueStore.load(db), entry.url, e.message ?: "failed")
                        val failed = next.firstOrNull { it.url == entry.url }
                        if (failed != null && ArticleQueue.isGivenUp(failed)) {
                            SavedArticles.save(
                                db,
                                SaveInput(
                                    title = entry.titleHint?.ifEmpty {
                                        null
                                    } ?: entry.url,
                                    url = entry.url,
                                    body = "",
                                    kind = ArticleKind.LINK
                                )
                            )
                            ArticleQueueStore.store(db, ArticleQueue.remove(next, entry.url))
                            true
                        } else {
                            ArticleQueueStore.store(db, next)
                            false
                        }
                    }
                    if (gaveUp) saved++
                }
            }
            return saved
        } finally {
            running.unlock()
        }
    }
}
