package com.mylearn.tracker.domain.article

import kotlin.math.floor
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.put

/** A link saved while offline, to download when the app next has internet. */
data class QueueEntry(val url: String, val titleHint: String?, val addedAt: String, val attempts: Int, val lastError: String?)

enum class NotQueued { DUPLICATE, FULL, INVALID }

data class EnqueueResult(val queue: List<QueueEntry>, val added: Boolean, val reason: NotQueued? = null)

/** The offline queue of links (mobile/src/article/queue.ts). */
object ArticleQueue {
    fun parse(json: String?): List<QueueEntry> {
        if (json.isNullOrEmpty()) return emptyList()
        val raw = try {
            Json.parseToJsonElement(json)
        } catch (_: Exception) {
            return emptyList()
        }
        if (raw !is JsonArray) return emptyList()
        fun str(o: JsonObject, k: String) = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
        return raw.mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            val url = str(o, "url")?.takeIf { Urls.isFetchable(it) } ?: return@mapNotNull null
            val attempts =
                (o["attempts"] as? JsonPrimitive)?.takeIf { !it.isString }?.doubleOrNull?.takeIf { it >= 0 }?.let { floor(it).toInt() } ?: 0
            QueueEntry(url, str(o, "titleHint"), str(o, "addedAt") ?: "", attempts, str(o, "lastError"))
        }.take(ArticleLimits.MAX_QUEUE)
    }

    fun serialize(queue: List<QueueEntry>): String = JsonArray(
        queue.map {
            buildJsonObject {
                put("url", it.url)
                put("titleHint", it.titleHint?.let(::JsonPrimitive) ?: JsonNull)
                put("addedAt", it.addedAt)
                put("attempts", it.attempts)
                put("lastError", it.lastError?.let(::JsonPrimitive) ?: JsonNull)
            }
        }
    ).toString()

    fun enqueue(queue: List<QueueEntry>, url: String, titleHint: String?, now: String): EnqueueResult {
        if (!Urls.isFetchable(url)) return EnqueueResult(queue, false, NotQueued.INVALID)
        val key = Urls.canonical(url)
        if (queue.any { Urls.canonical(it.url) == key }) return EnqueueResult(queue, false, NotQueued.DUPLICATE)
        if (queue.size >= ArticleLimits.MAX_QUEUE) return EnqueueResult(queue, false, NotQueued.FULL)
        return EnqueueResult(queue + QueueEntry(url, titleHint, now, 0, null), true)
    }

    fun remove(queue: List<QueueEntry>, url: String): List<QueueEntry> {
        val key = Urls.canonical(url)
        return queue.filter { Urls.canonical(it.url) != key }
    }

    fun recordFailure(queue: List<QueueEntry>, url: String, error: String): List<QueueEntry> {
        val key = Urls.canonical(url)
        return queue.map { if (Urls.canonical(it.url) == key) it.copy(attempts = it.attempts + 1, lastError = error) else it }
    }

    /** An entry that failed too often for a reason that isn't "no internet": saved as a plain link instead. */
    fun isGivenUp(entry: QueueEntry): Boolean = entry.attempts >= ArticleLimits.MAX_QUEUE_ATTEMPTS
}
