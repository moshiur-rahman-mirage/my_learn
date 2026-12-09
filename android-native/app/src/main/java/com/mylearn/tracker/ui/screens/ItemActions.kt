package com.mylearn.tracker.ui.screens

import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.Structure
import com.mylearn.tracker.ui.components.AlertButton
import com.mylearn.tracker.ui.components.Alerts
import com.mylearn.tracker.ui.components.SheetAction
import com.mylearn.tracker.ui.nav.Navigator
import com.mylearn.tracker.ui.nav.Routes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The item an action works on. */
data class ActionTarget(val id: Long, val name: String, val planId: Long, val parentId: Long?)

/**
 * Everything you can do to an item (mobile/src/ui/itemActions.ts), shared by the topic screen's menu and long-press in
 * the tree. Writes go through [AppGraph.write], so open screens reload.
 */
fun itemActions(
    item: ActionTarget,
    navigator: Navigator,
    alerts: Alerts,
    scope: CoroutineScope,
    onDeleted: (() -> Unit)? = null
): List<SheetAction> {
    fun fail(title: String, e: Exception) = alerts.show(title, e.message ?: e.toString())

    fun shift(delta: Int) = scope.launch {
        try {
            AppGraph.write { db ->
                val pos = Structure.siblingPosition(db, item.id) ?: return@write
                val to = pos.index + delta
                if (to < 0 || to >= pos.count) return@write // already first/last
                Structure.reorderItem(db, item.id, to)
            }
        } catch (e: Exception) {
            fail("Can’t move it", e)
        }
    }

    fun remove() = scope.launch {
        val below = AppGraph.read { Structure.descendantCount(it, item.id) }
        alerts.show(
            "Delete “${item.name}”?",
            if (below > 0) {
                "This also deletes the $below item${if (below == 1) "" else "s"} inside it, with their notes and flashcards. " +
                    "The deletion syncs to your computer."
            } else {
                "Its note and flashcards are deleted too. The deletion syncs to your computer."
            },
            listOf(
                AlertButton("Cancel", cancel = true),
                AlertButton("Delete", destructive = true) {
                    scope.launch {
                        try {
                            AppGraph.write { Structure.deleteItem(it, item.id) }
                            onDeleted?.invoke()
                        } catch (e: Exception) {
                            fail("Can’t delete it", e)
                        }
                    }
                }
            )
        )
    }

    return listOf(
        SheetAction("Edit", "create-outline") { navigator.go(Routes.itemForm(id = item.id)) },
        SheetAction("Add a sub-item", "add-circle-outline") {
            navigator.go(Routes.itemForm(planId = item.planId, parentId = item.id, parentName = item.name))
        },
        SheetAction("Add an item after this", "return-down-forward-outline") {
            scope.launch {
                val pos = AppGraph.read { Structure.siblingPosition(it, item.id) }
                navigator.go(Routes.itemForm(planId = item.planId, parentId = item.parentId, position = (pos?.index ?: 0) + 1))
            }
        },
        SheetAction("Move up", "arrow-up-outline") { shift(-1) },
        SheetAction("Move down", "arrow-down-outline") { shift(1) },
        SheetAction("Move to…", "git-branch-outline") { navigator.go(Routes.move(item.id)) },
        SheetAction("Delete", "trash-outline", destructive = true) { remove() }
    )
}
