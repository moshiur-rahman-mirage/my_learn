package com.mylearn.tracker.state

import androidx.compose.runtime.mutableStateMapOf

/**
 * Which parents are open in each plan's table of contents (useExpanded in mobile/src/state/stores.ts). Kept for the
 * app's lifetime, like the zustand store; a plan with no entry opens its top level.
 */
object Expanded {
    private val byPlan = mutableStateMapOf<Long, Set<Long>>()

    fun of(planId: Long): Set<Long>? = byPlan[planId]

    fun set(planId: Long, ids: Collection<Long>) {
        byPlan[planId] = ids.toSet()
    }

    /** Toggles one parent; [current] is what is open now (the default when the plan has no entry yet). */
    fun toggle(planId: Long, id: Long, current: Set<Long>) {
        byPlan[planId] = if (id in current) current - id else current + id
    }
}
