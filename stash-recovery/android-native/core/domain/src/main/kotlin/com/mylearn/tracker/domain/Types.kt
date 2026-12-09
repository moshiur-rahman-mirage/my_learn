package com.mylearn.tracker.domain

/** Domain types mirroring the desktop's DTOs (mobile/src/domain/types.ts). Database ids are Long. */

enum class ItemType { MODULE, TOPIC }

enum class Priority { MUST, SHOULD, NICE }

enum class PlanStatus { ACTIVE, ARCHIVED }

enum class NoteFormat { HTML, MARKDOWN }

/** completed of total checkable leaves; percent null = no leaves (shown as N/A). */
data class Progress(val completed: Int, val total: Int, val percent: Double?)

/** A learning_item row as stored. */
data class ItemRow(
    val id: Long,
    val externalId: String,
    val planId: Long,
    val parentId: Long?,
    val type: ItemType,
    val name: String,
    val description: String?,
    val priority: Priority?,
    val completed: Boolean,
    val completedAt: String?,
    val displayOrder: Int,
    val version: Int
)

data class Link(val id: Long, val url: String, val title: String?)

/** Per-item data kept outside learning_item that the tree shows (backend item/TreeExtras). */
data class TreeExtras(
    val withNotes: Set<Long> = emptySet(),
    val links: Map<Long, List<Link>> = emptyMap(),
    val tags: Map<Long, List<String>> = emptyMap(),
    val minutes: Map<Long, Int> = emptyMap(),
    val reviewDue: Map<Long, String> = emptyMap(),
    val confidence: Map<Long, Int> = emptyMap(),
    val flashcards: Map<Long, Int> = emptyMap()
) {
    companion object {
        val NONE = TreeExtras()
    }
}

/** One node of a plan's roadmap tree with derived state (backend item/dto/TreeNode). */
data class TreeNode(
    val id: Long,
    val externalId: String,
    val parentId: Long?,
    val type: ItemType,
    val name: String,
    val description: String?,
    val priority: Priority?,
    val completed: Boolean,
    val completedAt: String?,
    val displayOrder: Int,
    val version: Int,
    /** has no children */
    val leaf: Boolean,
    /** a leaf TOPIC: the only kind of item that can be completed */
    val checkable: Boolean,
    val progress: Progress,
    /** number of items below this one */
    val descendantCount: Int,
    val hasNotes: Boolean,
    val links: List<Link>,
    val tags: List<String>,
    val minutes: Int,
    val totalMinutes: Int,
    /** next review day (yyyy-MM-dd) of a completed topic still being reviewed */
    val reviewDueOn: String?,
    val confidence: Int?,
    val flashcards: Int,
    val children: List<TreeNode>
)

data class Plan(
    val id: Long,
    val externalId: String,
    val name: String,
    val description: String?,
    val status: PlanStatus,
    val targetDate: String?,
    /** chosen subject; null = not chosen (the map then guesses from the name) */
    val tag: PlanTag?,
    val version: Int,
    val createdAt: String,
    val updatedAt: String,
    val progress: Progress,
    /** pacing toward the target date; null without one */
    val pace: Pace?
)
