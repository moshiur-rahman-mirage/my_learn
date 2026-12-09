package com.mylearn.tracker.domain

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.math.sin

/** Rows of a plan's tree list (mobile/src/domain/visibleRows.ts). */
data class VisibleRow(val node: TreeNode, val depth: Int)

object VisibleRows {
    /** A node whose whole subtree is done: a ticked topic, or a parent at 100%. */
    fun isDone(n: TreeNode): Boolean = if (n.checkable) n.completed else n.progress.total > 0 && n.progress.completed == n.progress.total

    /**
     * The rows a list should show: depth-first, descending only into expanded nodes. With [hideDone],
     * finished topics and finished branches are left out (to see what's left).
     */
    fun of(tree: List<TreeNode>, expanded: Set<Long>, hideDone: Boolean = false): List<VisibleRow> {
        val out = mutableListOf<VisibleRow>()
        fun visit(nodes: List<TreeNode>, depth: Int) {
            for (n in nodes) {
                if (hideDone && isDone(n)) continue
                out += VisibleRow(n, depth)
                if (!n.leaf && n.id in expanded) visit(n.children, depth + 1)
            }
        }
        visit(tree, 0)
        return out
    }

    /** Ids of every node that has children (for "expand all"). */
    fun parentIds(tree: List<TreeNode>): List<Long> {
        val ids = mutableListOf<Long>()
        fun visit(nodes: List<TreeNode>) {
            for (n in nodes) {
                if (!n.leaf) {
                    ids += n.id
                    visit(n.children)
                }
            }
        }
        visit(tree)
        return ids
    }
}

/**
 * Imported plans take their name from the file ("critical-thinking-plan-notes.csv"). Those slugs are
 * turned into titles; names typed by a person (anything with a space) are left exactly as they are
 * (mobile/src/domain/planName.ts).
 */
object PlanNames {
    private val FILLER = setOf("plan", "plans", "notes", "note", "with", "roadmap", "v1", "v2", "final", "copy")
    private val SPACE = Regex(Text.JS_SPACE)
    private val SEP = Regex("[-_]")
    private val SEPS = Regex("[-_]+")
    private val DIGITS = Regex("^\\d+$")
    private val UPPER = Regex("[A-Z]")

    /** true for names that look like a file name: no spaces, words joined by - or _ */
    fun looksLikeSlug(name: String): Boolean {
        val n = name.trim()
        return n.isNotEmpty() && !SPACE.containsMatchIn(n) && SEP.containsMatchIn(n)
    }

    fun tidy(name: String): String {
        val raw = name.trim()
        if (!looksLikeSlug(raw)) return raw
        val words = raw.split(SEPS).filter { it.isNotEmpty() }.toMutableList()
        // drop filler words at the end ("...-plan-with-notes"), but never everything
        while (words.size > 1 && words.last().lowercase() in FILLER) words.removeAt(words.size - 1)
        val titled = words.map { w ->
            when {
                DIGITS.matches(w) -> w

                // short all-caps words are acronyms (BI, SQL); otherwise Title Case
                w.length <= 3 && w == w.uppercase() && UPPER.containsMatchIn(w) -> w

                w.length <= 2 && raw == raw.uppercase() -> w.uppercase()

                else -> w.substring(0, 1).uppercase() + w.substring(1).lowercase()
            }
        }
        val out = titled.joinToString(" ")
        return out.ifEmpty { raw }
    }
}

/** The game-like path of a plan's levels (mobile/src/domain/planPath.ts). */
object PlanPath {
    data class Stage(val id: Long, val name: String, val topics: List<TreeNode>)

    data class Label(val num: Int, val title: String)

    data class Point(val x: Double, val y: Double)

    private val LEVEL = Regex(
        "^\\s*(?:phase|week|day|module|chapter|part|unit|step|level|section)\\s+(\\d+)\\s*[-–—:.)]*\\s*(.*)$",
        RegexOption.IGNORE_CASE
    )

    /**
     * How a level shows its name: "Phase 3 - Models And Orm" becomes number 3 and title "Models And Orm";
     * other names keep their title and use their position (index + 1).
     */
    fun levelLabel(name: String, index: Int): Label {
        val m = LEVEL.find(name)
        if (m != null && m.groupValues[2].trim().isNotEmpty()) return Label(m.groupValues[1].toInt(), m.groupValues[2].trim())
        return Label(index + 1, name)
    }

    /** 0..3 stars for a level: 1 at 25%, 2 at 60%, 3 at 100% of its topics. */
    fun starsOf(n: TreeNode): Int {
        val (completed, total) = n.progress
        if (total == 0) return 0
        val p = completed.toDouble() / total
        return if (p >= 1) {
            3
        } else if (p >= 0.6) {
            2
        } else if (p >= 0.25) {
            1
        } else {
            0
        }
    }

    /** A level's stages: its sub-modules, each with the topics below it (loose topics form one stage). */
    fun stagesOf(level: TreeNode): List<Stage> {
        fun leaves(n: TreeNode): List<TreeNode> =
            if (n.leaf) (if (n.checkable) listOf(n) else emptyList()) else n.children.flatMap(::leaves)
        if (level.leaf) return if (level.checkable) listOf(Stage(level.id, level.name, listOf(level))) else emptyList()
        val out = mutableListOf<Stage>()
        val loose = mutableListOf<TreeNode>()
        for (ch in level.children) {
            if (ch.leaf) {
                if (ch.checkable) loose += ch
            } else {
                val topics = leaves(ch)
                if (topics.isNotEmpty()) out += Stage(ch.id, ch.name, topics)
            }
        }
        if (loose.isNotEmpty()) out.add(0, Stage(level.id, if (out.isNotEmpty()) "Other topics" else level.name, loose))
        return out
    }

    /** Index of the first unfinished level that has topics; `levels.size` when all are done. */
    fun currentLevelIndex(levels: List<TreeNode>): Int {
        val i = levels.indexOfFirst { it.progress.total > 0 && !VisibleRows.isDone(it) }
        return if (i < 0) levels.size else i
    }

    /**
     * Sine-wave centre of each level node on a path [width] wide. With [reverse], level 0 is at the bottom
     * and the path climbs (y shrinks as the index grows), like a game map.
     */
    fun pathPoints(count: Int, width: Double, step: Double, top: Double, reverse: Boolean = false): List<Point> {
        val amp = min(96.0, width / 2 - 78)
        return List(count) { i -> Point(width / 2 + amp * sin(i * 1.05), top + (if (reverse) count - 1 - i else i) * step) }
    }
}

/** Reading-time estimate of a plan's notes (mobile/src/domain/planEstimate.ts). */
data class PlanEstimate(val totalMinutes: Double, val leftMinutes: Double, val notes: Int, val notesLeft: Int) {
    companion object {
        val EMPTY = PlanEstimate(0.0, 0.0, 0, 0)

        /** Adds up per-note estimates. A completed topic counts toward the total but no longer toward what is left. */
        fun summarize(rows: List<Pair<Boolean, Double>>): PlanEstimate {
            var total = 0.0
            var left = 0.0
            var notes = 0
            var notesLeft = 0
            for ((completed, minutes) in rows) {
                if (minutes <= 0) continue
                notes++
                total += minutes
                if (!completed) {
                    notesLeft++
                    left += minutes
                }
            }
            return PlanEstimate(total, left, notes, notesLeft)
        }

        /** "40 min", "3 h 20 min", "12 h"; two days or more as "2 d 4 h". Rounded, never "0 min" for something left. */
        fun formatDuration(minutes: Double): String {
            val m = max(0L, minutes.roundToLong())
            if (m < 60) return "${max(m, 1)} min"
            val h = floor(m / 60.0).toLong()
            val rest = m % 60
            if (h >= 48) {
                val d = h / 24
                val hh = h % 24
                return if (hh != 0L) "$d d $hh h" else "$d d"
            }
            // past ten hours the minutes are noise
            return if (h >= 10 || rest == 0L) "$h h" else "$h h $rest min"
        }
    }
}

/** FTS5 search query helpers (mobile/src/domain/search.ts, port of backend search/SearchService). */
object SearchText {
    const val LIMIT = 50
    const val HIT_START = '\u0002'
    const val HIT_END = '\u0003'

    private val WORD = Regex("[\\p{L}\\p{N}\\p{M}_]+")

    /**
     * Turns user input into a safe FTS5 query: every word becomes a quoted prefix term, so operators and
     * punctuation typed by the user can never cause a syntax error. "sprin boo" finds "Spring Boot".
     * @return null when the input has no words
     */
    fun toMatchQuery(text: String?): String? {
        if (text.isNullOrEmpty()) return null
        val terms = WORD.findAll(text).take(10).map { "\"${it.value}\"*" }.toList()
        return if (terms.isEmpty()) null else terms.joinToString(" ")
    }

    /** A piece of a snippet; `hit` pieces are the matched words. */
    data class Segment(val text: String, val hit: Boolean)

    /** Splits FTS5 snippet text at the hit markers. */
    fun segments(s: String): List<Segment> {
        val out = mutableListOf<Segment>()
        val buf = StringBuilder()
        var inHit = false
        for (c in s) {
            if (c == HIT_START || c == HIT_END) {
                if (buf.isNotEmpty()) out += Segment(buf.toString(), inHit)
                buf.clear()
                inHit = c == HIT_START
            } else {
                buf.append(c)
            }
        }
        if (buf.isNotEmpty()) out += Segment(buf.toString(), inHit)
        return out
    }

    fun hasHit(s: String?): Boolean = s != null && HIT_START in s

    fun shorten(s: String): String = if (s.length <= 160) s else s.substring(0, 157) + "…"
}
