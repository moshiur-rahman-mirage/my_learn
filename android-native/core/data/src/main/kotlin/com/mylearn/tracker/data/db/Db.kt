package com.mylearn.tracker.data.db

/**
 * The small database interface all data code uses, ported from mobile/src/db/types.ts.
 * The app runs it on Android's bundled SQLite; unit tests run the very same code on the desktop build of it.
 *
 * Calls block: use them from a background thread (repositories are called on Dispatchers.IO).
 */
interface Db {
    /** Several statements, no parameters (migrations, PRAGMAs). */
    fun exec(sql: String)

    fun run(sql: String, params: List<Any?> = emptyList()): RunResult

    fun all(sql: String, params: List<Any?> = emptyList()): List<Row>

    fun first(sql: String, params: List<Any?> = emptyList()): Row?

    /**
     * Runs [block] in one transaction on the single connection: all or nothing. Transactions are
     * queued, never interleaved; a helper that opens its own transaction inside another joins it.
     */
    fun <T> transaction(block: () -> T): T
}

data class RunResult(val changes: Long, val lastInsertRowId: Long)

/**
 * One result row, by column name. SQLite's own types come back: Long, Double, String, ByteArray or null
 * (as Node's and expo-sqlite's rows did, with JS numbers split into Long and Double).
 */
class Row(private val values: Map<String, Any?>) {
    operator fun get(column: String): Any? {
        require(column in values) { "No column '$column' in this row (has ${values.keys})" }
        return values[column]
    }

    fun string(column: String): String = get(column) as String

    fun stringOrNull(column: String): String? = get(column) as String?

    fun long(column: String): Long = (get(column) as Number).toLong()

    fun longOrNull(column: String): Long? = (get(column) as Number?)?.toLong()

    fun int(column: String): Int = long(column).toInt()

    fun intOrNull(column: String): Int? = longOrNull(column)?.toInt()

    fun double(column: String): Double = (get(column) as Number).toDouble()

    fun doubleOrNull(column: String): Double? = (get(column) as Number?)?.toDouble()

    /** SQLite has no boolean: 0 / 1. */
    fun bool(column: String): Boolean = long(column) != 0L

    fun toMap(): Map<String, Any?> = values

    override fun equals(other: Any?): Boolean = other is Row && other.values == values

    override fun hashCode(): Int = values.hashCode()

    override fun toString(): String = values.toString()
}
