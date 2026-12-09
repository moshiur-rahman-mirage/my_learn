package com.mylearn.tracker.domain

/**
 * Builds a plan's tree from its flat item list and rolls progress up from the leaves, in O(n)
 * (mobile/src/domain/tree.ts, port of backend item/TreeBuilder; keep in step).
 *
 * - Only a TOPIC without children is checkable and counts toward progress.
 * - An empty MODULE is N/A and doesn't drag its parent down.
 * - A stale completion on an item that has children is ignored.
 * - Siblings are ordered by displayOrder, then id.
 */
object Trees {
    fun build(items: List<ItemRow>, extras: TreeExtras = TreeExtras.NONE): List<TreeNode> {
        val childrenByParent = items.groupBy { it.parentId }
            .mapValues { (_, list) -> list.sortedWith(compareBy<ItemRow> { it.displayOrder }.thenBy { it.id }) }
        return toNodes(childrenByParent[null].orEmpty(), childrenByParent, extras)
    }

    private fun toNodes(items: List<ItemRow>, childrenByParent: Map<Long?, List<ItemRow>>, extras: TreeExtras): List<TreeNode> =
        items.map { item ->
            val children = toNodes(childrenByParent[item.id].orEmpty(), childrenByParent, extras)
            val ownMinutes = extras.minutes[item.id] ?: 0
            val totalMinutes = ownMinutes + children.sumOf { it.totalMinutes }
            val leaf = children.isEmpty()
            val checkable = leaf && item.type == ItemType.TOPIC
            var progress = Progresses.NONE
            var descendants = 0
            if (leaf) {
                if (checkable) progress = Progresses.of(if (item.completed) 1 else 0, 1)
            } else {
                for (child in children) {
                    progress = Progresses.plus(progress, child.progress)
                    descendants += child.descendantCount + 1
                }
            }
            val completed = checkable && item.completed
            TreeNode(
                id = item.id,
                externalId = item.externalId,
                parentId = item.parentId,
                type = item.type,
                name = item.name,
                description = item.description,
                priority = item.priority,
                completed = completed,
                completedAt = if (checkable) item.completedAt else null,
                displayOrder = item.displayOrder,
                version = item.version,
                leaf = leaf,
                checkable = checkable,
                progress = progress,
                descendantCount = descendants,
                hasNotes = item.id in extras.withNotes,
                links = extras.links[item.id].orEmpty(),
                tags = extras.tags[item.id].orEmpty(),
                minutes = ownMinutes,
                totalMinutes = totalMinutes,
                reviewDueOn = if (completed) extras.reviewDue[item.id] else null,
                confidence = extras.confidence[item.id],
                flashcards = extras.flashcards[item.id] ?: 0,
                children = children
            )
        }

    /** Depth-first walk, parents before children. */
    fun walk(nodes: List<TreeNode>): Sequence<TreeNode> = sequence {
        for (n in nodes) {
            yield(n)
            yieldAll(walk(n.children))
        }
    }

    data class Found(val node: TreeNode, val path: List<TreeNode>)

    /** The node with this id and the path of names above it ("breadcrumbs"), or null. */
    fun findWithPath(nodes: List<TreeNode>, id: Long, path: List<TreeNode> = emptyList()): Found? {
        for (n in nodes) {
            if (n.id == id) return Found(n, path)
            findWithPath(n.children, id, path + n)?.let { return it }
        }
        return null
    }
}
