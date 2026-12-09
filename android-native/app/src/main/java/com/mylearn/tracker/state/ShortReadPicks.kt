package com.mylearn.tracker.state

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.repo.ShortReadKind
import com.mylearn.tracker.data.repo.ShortReads
import com.mylearn.tracker.domain.ShortReadCandidate

/**
 * The Short Read picks and the Home suggestion, kept for the app session so they stay the same while you move between
 * screens (mobile/src/state/shortReadPicks.ts). They only change when you ask (Refresh picks) or, for the Home
 * suggestion, once you have read it. Every call runs on the database thread, so no locking is needed beyond that.
 */
object ShortReadPicks {
    const val PICK_COUNT = 3

    private var picks: List<ShortReadCandidate>? = null
    private var rereads: List<ShortReadCandidate>? = null

    /** the Home suggestion; null until chosen or when nothing is unread */
    private var featured: ShortReadCandidate? = null

    private fun get(kind: ShortReadKind) = if (kind == ShortReadKind.READ) rereads else picks

    private fun set(kind: ShortReadKind, list: List<ShortReadCandidate>) {
        if (kind == ShortReadKind.READ) rereads = list else picks = list
    }

    @Synchronized
    fun ensurePicks(db: Db, kind: ShortReadKind = ShortReadKind.UNREAD): List<ShortReadCandidate> {
        // an empty list ("all caught up") is asked again: new or synced notes may have arrived
        get(kind)?.takeIf { it.isNotEmpty() }?.let { return it }
        return ShortReads.pick(db, PICK_COUNT, emptyList(), kind).also { set(kind, it) }
    }

    @Synchronized
    fun refreshPicks(db: Db, kind: ShortReadKind = ShortReadKind.UNREAD): List<ShortReadCandidate> {
        val avoid = (get(kind) ?: emptyList()).map { it.itemId }
        return ShortReads.pick(db, PICK_COUNT, avoid, kind).also { set(kind, it) }
    }

    /** The current Home suggestion, replaced by a new one when it has been read meanwhile. */
    @Synchronized
    fun ensureFeatured(db: Db): ShortReadCandidate? {
        val current = featured
        if (current != null && current.itemId in ShortReads.unreadAmong(db, listOf(current.itemId))) return current
        val next = ShortReads.pick(db, 1).firstOrNull()
        featured = next
        return next
    }

    /** Forget everything (after a sync replaced the data). */
    @Synchronized
    fun reset() {
        picks = null
        rereads = null
        featured = null
    }
}
