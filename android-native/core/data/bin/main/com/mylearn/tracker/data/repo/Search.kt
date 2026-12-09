package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.SearchText

enum class MatchedIn { NAME, DESCRIPTION, NOTE }

data class SearchHit(
    val itemId: Long,
    val name: String,
    val type: ItemType,
    val checkable: Boolean,
    val completed: Boolean,
    val planId: Long,
    val planName: String,
    val planArchived: Boolean,
    /** ancestor names, root first */
    val path: List<String>,
    val matchedIn: MatchedIn?,
    val snippet: List<SearchText.Segment>
)

/** [more]: more hits than shown, refine the search. */
data class SearchResult(val hits: List<SearchHit>, val more: Boolean)

/** Search across all plans (mobile/src/data/search.ts, SearchService.search). */
object Search {
    /**
     * Item names, descriptions and note text (FTS5), optionally only items with a tag. Each word matches as a
     * prefix; all words must match.
     */
    fun run(db: Db, text: String, tag: String? = null): SearchResult {
        val match = SearchText.toMatchQuery(text)
        val byTag = !tag.isNullOrBlank()
        if (match == null && !byTag) return SearchResult(emptyList(), false)
        val args = mutableListOf<Any?>()
        val sql = StringBuilder(
            """SELECT i.id, i.name, i.description, i.item_type, i.is_completed, i.plan_id, p.name AS plan_name, p.status AS plan_status,
                      NOT EXISTS (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id) AS leaf"""
        )
        if (match != null) {
            sql.append(
                """, snippet(search_index, 0, char(2), char(3), '…', 12) AS s_name
                   , snippet(search_index, 1, char(2), char(3), '…', 12) AS s_desc
                   , snippet(search_index, 2, char(2), char(3), '…', 16) AS s_note
                   FROM search_index s JOIN learning_item i ON i.id = s.item_id"""
            )
        } else {
            sql.append(" FROM learning_item i")
        }
        sql.append(" JOIN learning_plan p ON p.id = i.plan_id WHERE 1 = 1")
        if (match != null) {
            sql.append(" AND search_index MATCH ?")
            args += match
        }
        if (byTag) {
            sql.append(" AND i.id IN (SELECT it.item_id FROM item_tag it JOIN tag t ON t.id = it.tag_id WHERE t.name = ? COLLATE NOCASE)")
            args += tag!!.trim()
        }
        sql.append(" ORDER BY (p.status = 'ACTIVE') DESC, ").append(
            if (match !=
                null
            ) {
                "bm25(search_index, 10.0, 3.0, 1.0)"
            } else {
                "lower(p.name), lower(i.name)"
            }
        )
        sql.append(" LIMIT ${SearchText.LIMIT + 1}")
        val rows = db.all(sql.toString(), args)
        val hits = rows.take(SearchText.LIMIT).map { r ->
            val type = ItemType.valueOf(r.string("item_type"))
            val checkable = type == ItemType.TOPIC && r.bool("leaf")
            var matchedIn: MatchedIn? = null
            var snippet: List<SearchText.Segment> = emptyList()
            if (match != null) {
                val desc = r.stringOrNull("s_desc")
                val note = r.stringOrNull("s_note")
                when {
                    SearchText.hasHit(r.stringOrNull("s_name")) -> matchedIn = MatchedIn.NAME

                    SearchText.hasHit(desc) -> {
                        matchedIn = MatchedIn.DESCRIPTION
                        snippet = SearchText.segments(desc!!)
                    }

                    SearchText.hasHit(note) -> {
                        matchedIn = MatchedIn.NOTE
                        snippet = SearchText.segments(note!!)
                    }
                }
            }
            val description = r.stringOrNull("description")
            if (snippet.isEmpty() &&
                !description.isNullOrEmpty()
            ) {
                snippet = listOf(SearchText.Segment(SearchText.shorten(description), false))
            }
            SearchHit(
                r.long(
                    "id"
                ),
                r.string("name"), type, checkable, checkable && r.bool("is_completed"), r.long("plan_id"), r.string("plan_name"),
                r.string("plan_status") != "ACTIVE", Items.ancestorNames(db, r.long("id")), matchedIn, snippet
            )
        }
        return SearchResult(hits, rows.size > SearchText.LIMIT)
    }
}
