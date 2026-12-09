package com.mylearn.tracker.domain

import java.text.Collator

/** Filtering, sorting and duplicate detection for the Books library (mobile/src/domain/libraryList.ts). */
enum class FormatFilter { ALL, EPUB, PDF, MOBI, AUDIO, OTHER }

enum class SortKey { RECENT, TITLE, PROGRESS }

interface ListBook {
    val id: String
    val title: String
    val author: String
    val fileName: String
    val format: String
    val addedAt: Long
    val openedAt: Long
    val fraction: Double
    val finishedAt: Long?
}

object LibraryList {
    fun matchesFormat(format: String, f: FormatFilter): Boolean = when (f) {
        FormatFilter.ALL -> true
        FormatFilter.OTHER -> format != "epub" && format != "pdf" && format != "mobi" && format != "audio"
        else -> format == f.name.lowercase()
    }

    private fun label(b: ListBook) = b.title.ifEmpty { b.fileName }.lowercase()

    fun <T : ListBook> filterSort(books: List<T>, format: FormatFilter, query: String, sort: SortKey): List<T> {
        val q = query.trim().lowercase()
        val out = books.filter { b ->
            matchesFormat(b.format, format) && (q.isEmpty() || q in label(b) || q in b.author.lowercase())
        }
        val collator = Collator.getInstance()
        val cmp: Comparator<T> = when (sort) {
            SortKey.RECENT -> compareByDescending<T> { it.openedAt }.thenByDescending { it.addedAt }
            SortKey.TITLE -> Comparator { a, b -> collator.compare(label(a), label(b)) }
            SortKey.PROGRESS -> compareByDescending<T> { progressOf(it) }.thenByDescending { it.openedAt }
        }
        return out.sortedWith(cmp)
    }

    fun progressOf(b: ListBook): Double = if (b.finishedAt != null && b.finishedAt != 0L) 1.0 else b.fraction.coerceIn(0.0, 1.0)

    fun isFinished(b: ListBook): Boolean = (b.finishedAt != null && b.finishedAt != 0L) || b.fraction >= 0.995

    private val SPACES = Regex("${Text.JS_SPACE}+")

    /** Ids of books that share a title+author (case/space-insensitive) with another book. */
    fun duplicateIds(books: List<ListBook>): Set<String> {
        fun norm(s: String) = s.lowercase().replace(SPACES, " ").trim()
        return books.groupBy { "${norm(it.title.ifEmpty { it.fileName })}|${norm(it.author)}" }
            .values.filter { it.size > 1 }.flatten().map { it.id }.toSet()
    }

    /** The most recently opened book that is not finished. */
    fun <T : ListBook> continueBook(books: List<T>): T? = books.filter { it.openedAt > 0 && !isFinished(it) }.maxByOrNull { it.openedAt }
}
