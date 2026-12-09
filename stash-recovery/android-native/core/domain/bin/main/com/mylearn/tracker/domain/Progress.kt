package com.mylearn.tracker.domain

import kotlin.math.roundToLong

/** Leaf-based progress (mobile/src/domain/progress.ts, backend progress/Progress). Never stored. */
object Progresses {
    val NONE = Progress(0, 0, null)

    fun of(completed: Int, total: Int): Progress {
        if (total == 0) return NONE
        // one decimal place; Math.round of a non-negative number, as in Java and JS
        return Progress(completed, total, (completed * 1000.0 / total).roundToLong() / 10.0)
    }

    fun plus(a: Progress, b: Progress): Progress = of(a.completed + b.completed, a.total + b.total)

    fun remaining(p: Progress): Int = p.total - p.completed

    /** Whole percent for lists and summaries ("67%"). */
    fun percentShort(p: Progress): String {
        val pct = p.percent ?: return "N/A"
        // never round a started plan down to 0% or an unfinished one up to 100%
        val r = when {
            pct > 0 && pct < 1 -> 1L
            pct > 99 && pct < 100 -> 99L
            else -> Math.round(pct)
        }
        return "$r%"
    }

    /** "66.7%", or "N/A" for a subtree without checkable topics. */
    fun percentLabel(p: Progress): String = p.percent?.let { "${jsNumber(it)}%" } ?: "N/A"
}

/** A number as JavaScript's String(n) writes it: 50 not 50.0, 66.7 as 66.7. */
fun jsNumber(n: Double): String = if (n == Math.rint(n) && kotlin.math.abs(n) < 1e15) n.toLong().toString() else n.toString()
