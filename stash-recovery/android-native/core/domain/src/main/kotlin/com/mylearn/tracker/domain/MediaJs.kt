package com.mylearn.tracker.domain

import kotlin.random.Random
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/** JavaScript behaviours the book, audio and speech ports need (JS trim, typeof checks on JSON values). */
internal object MediaJs {
    private val SPACE = Regex(Text.JS_SPACE)

    fun isSpace(c: Char): Boolean = SPACE.matches(c.toString())

    /** JavaScript String#trim (Unicode white space and line terminators). */
    fun trim(s: String): String {
        var start = 0
        var end = s.length
        while (start < end && isSpace(s[start])) start++
        while (end > start && isSpace(s[end - 1])) end--
        return s.substring(start, end)
    }

    /** `typeof v === 'number' && Number.isFinite(v) ? v : null` for a JSON value. */
    fun finiteNumber(v: JsonElement?): Double? {
        val p = v as? JsonPrimitive ?: return null
        if (p.isString) return null
        return p.doubleOrNull?.takeIf { it.isFinite() }
    }

    /** `typeof v === 'string' ? v : null` for a JSON value. */
    fun string(v: JsonElement?): String? = (v as? JsonPrimitive)?.takeIf { it.isString }?.content

    /** `Number(v) || 0` for a JSON value (numbers, numeric strings, booleans). */
    fun numberOrZero(v: JsonElement?): Double {
        val p = v as? JsonPrimitive ?: return 0.0
        val d = if (p.isString) {
            val t = trim(p.content)
            if (t.isEmpty()) 0.0 else t.toDoubleOrNull()
        } else {
            when (p.content) {
                "true" -> 1.0
                "false", "null" -> 0.0
                else -> p.doubleOrNull
            }
        }
        return if (d == null || d.isNaN()) 0.0 else d
    }

    /** `String(v ?? '')` for a JSON value (strings as is, other primitives as their JSON text). */
    fun stringOf(v: JsonElement?): String = when (v) {
        null -> ""

        is JsonPrimitive -> if (v.isString) {
            v.content
        } else if (v.content == "null") {
            ""
        } else {
            v.content
        }

        else -> v.toString()
    }

    /** `at.toString(36) + Math.random().toString(36).slice(2, 6)`: a short id unique enough per book. */
    fun markId(at: Long, random: Random = Random.Default): String {
        val digits = "0123456789abcdefghijklmnopqrstuvwxyz"
        return at.toString(36) + String(CharArray(4) { digits[random.nextInt(36)] })
    }
}
