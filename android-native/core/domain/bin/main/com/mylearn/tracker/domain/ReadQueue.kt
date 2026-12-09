package com.mylearn.tracker.domain

/** The read-aloud queue: which saved articles are lined up and which one is speaking (mobile/src/domain/readQueue.ts). */
data class QueueItem(val id: Long, val title: String)

data class QueueState(
    val items: List<QueueItem>,
    /** the one speaking (or about to) */
    val index: Int,
    val active: Boolean
)

object ReadQueue {
    const val MAX_ITEMS = 100
    val IDLE = QueueState(emptyList(), 0, false)

    fun start(items: List<QueueItem>, start: Int = 0): QueueState {
        val list = items.take(MAX_ITEMS)
        if (list.isEmpty()) return IDLE
        return QueueState(list, start.coerceAtLeast(0).coerceAtMost(list.size - 1), true)
    }

    /** After one article finished (or was skipped): the next one, or the end of the queue. */
    fun advance(q: QueueState): QueueState {
        if (!q.active) return q
        return if (q.index + 1 < q.items.size) q.copy(index = q.index + 1) else IDLE
    }

    /** Previous article (the first one starts over). */
    fun back(q: QueueState): QueueState = if (q.active) q.copy(index = maxOf(0, q.index - 1)) else q

    fun current(q: QueueState): QueueItem? = if (q.active) q.items.getOrNull(q.index) else null
}
