package com.mylearn.tracker.domain

import kotlin.math.abs

/** A run of text on a PDF page; y-down viewport units. */
data class TextBox(val str: String, val x: Double, val y: Double, val w: Double, val h: Double)

/** Fractions trimmed from each side of a page. */
data class CropBox(val l: Double, val t: Double, val r: Double, val b: Double)

data class ColumnBounds(val left: Double, val right: Double)

/** Pure geometry/text helpers for the PDF reader (mobile/src/domain/pdfLayout.ts). */
object PdfLayout {
    private val SPACES = Regex("${Text.JS_SPACE}+")
    private val NUMERIC = Regex("^[\\d${Text.JS_SPACE.substring(1, Text.JS_SPACE.length - 1)}.\\-–—]+$")

    /** A title from page 1: the run of consecutive items with the largest font height in the top half. */
    fun extractTitle(items: List<TextBox>, pageHeight: Double): String {
        val top = items.filter { MediaJs.trim(it.str).isNotEmpty() && it.h > 0 && it.y <= pageHeight / 2 }
        if (top.isEmpty()) return ""
        val maxH = top.maxOf { it.h }
        fun same(it: TextBox) = abs(it.h - maxH) <= maxOf(0.5, maxH * 0.06)
        val run = mutableListOf<String>()
        for (it in items) {
            if (MediaJs.trim(it.str).isEmpty()) continue
            if (it.y <= pageHeight / 2 && it.h > 0 && same(it)) {
                run += it.str
            } else if (run.isNotEmpty()) {
                break
            }
        }
        val t = MediaJs.trim(MediaJs.trim(run.joinToString(" ").replace(SPACES, " ")).take(120))
        return if (t.length < 3 || NUMERIC.matches(t)) "" else t
    }

    /** Smallest box holding non-white pixels (RGBA bytes), as fractions of the image; null if blank. Isolated specks are ignored. */
    fun detectContentBox(px: ByteArray, w: Int, h: Int, threshold: Int = 240): CropBox? {
        val rows = IntArray(h)
        val cols = IntArray(w)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val i = (y * w + x) * 4
                if (px[i + 3].toInt() and 0xff == 0) continue
                val r = px[i].toInt() and 0xff
                val g = px[i + 1].toInt() and 0xff
                val b = px[i + 2].toInt() and 0xff
                if (r < threshold || g < threshold || b < threshold) {
                    rows[y]++
                    cols[x]++
                }
            }
        }
        val minHits = 2
        val t = rows.indexOfFirst { it >= minHits }
        val l = cols.indexOfFirst { it >= minHits }
        if (t < 0 || l < 0) return null
        val b = rows.indexOfLast { it >= minHits }
        val r = cols.indexOfLast { it >= minHits }
        return CropBox(l = l.toDouble() / w, t = t.toDouble() / h, r = (w - 1 - r).toDouble() / w, b = (h - 1 - b).toDouble() / h)
    }

    private fun median(a: List<Double>): Double {
        val s = a.sorted()
        val m = s.size shr 1
        return if (s.size % 2 != 0) s[m] else (s[m - 1] + s[m]) / 2
    }

    /** One stable crop for the whole book: the median of every side, a little padding, and null when it would trim under 3%. */
    fun medianCrop(boxes: List<CropBox?>, pad: Double = 0.012): CropBox? {
        val ok = boxes.filterNotNull()
        if (ok.isEmpty()) return null
        fun g(k: (CropBox) -> Double) = maxOf(0.0, minOf(0.4, median(ok.map(k)) - pad))
        val c = CropBox(l = g { it.l }, t = g { it.t }, r = g { it.r }, b = g { it.b })
        return if (1 - c.l - c.r > 0.98 && 1 - c.t - c.b > 0.98) null else c
    }

    /** Left/right bounds of the text column around (x, y): lines near the tap are merged when their x ranges touch. */
    fun columnBounds(items: List<TextBox>, x: Double, y: Double, pageWidth: Double, pageHeight: Double): ColumnBounds? {
        val near = items.filter { MediaJs.trim(it.str).isNotEmpty() && it.w > 0 && abs(it.y - y) <= pageHeight * 0.22 }
        if (near.isEmpty()) return null
        val gap = pageWidth * 0.03
        val ranges = near.map { doubleArrayOf(it.x, it.x + it.w) }.sortedBy { it[0] }
        val merged = mutableListOf<DoubleArray>()
        for (r in ranges) {
            val last = merged.lastOrNull()
            if (last != null && r[0] <= last[1] + gap) last[1] = maxOf(last[1], r[1]) else merged += doubleArrayOf(r[0], r[1])
        }
        var best = merged[0]
        var bd = Double.POSITIVE_INFINITY
        for (m in merged) {
            val d = if (x < m[0]) {
                m[0] - x
            } else if (x > m[1]) {
                x - m[1]
            } else {
                0.0
            }
            if (d < bd) {
                bd = d
                best = m
            }
        }
        return ColumnBounds(best[0], best[1])
    }

    /** Zoom that makes a column fill the screen ([colFrac] = column width as a share of the sheet width); 2.2 when no good column. */
    fun smartZoom(colFrac: Double?, max: Double): Double {
        if (colFrac == null || colFrac <= 0) return 2.2
        val z = 0.96 / colFrac
        return if (z < 1.25) 2.2 else minOf(max, z)
    }
}
