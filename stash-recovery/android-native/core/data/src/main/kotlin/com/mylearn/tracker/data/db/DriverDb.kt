package com.mylearn.tracker.data.db

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.SQLiteStatement
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * [Db] on one androidx.sqlite connection: the whole app shares a single connection (foreign keys are
 * per connection), as the React Native app did with expo-sqlite (mobile/src/db/expoDb.ts).
 *
 * Every call holds one lock, so statements and transactions from different threads never interleave
 * (the TxQueue of types.ts). The lock is re-entrant: a transaction opened inside another joins it.
 */
class DriverDb(private val connection: SQLiteConnection) :
    Db,
    AutoCloseable {
    private val lock = ReentrantLock()
    private var inTransaction = false

    override fun exec(sql: String) = lock.withLock {
        for (statement in SqlScript.split(sql)) {
            connection.prepare(statement).use { while (it.step()) Unit }
        }
    }

    override fun run(sql: String, params: List<Any?>): RunResult = lock.withLock {
        connection.prepare(sql).use { st ->
            bind(st, params)
            while (st.step()) Unit
        }
        RunResult(changes = scalarLong("SELECT changes()"), lastInsertRowId = scalarLong("SELECT last_insert_rowid()"))
    }

    override fun all(sql: String, params: List<Any?>): List<Row> = lock.withLock {
        connection.prepare(sql).use { st ->
            bind(st, params)
            val names = st.getColumnNames()
            buildList { while (st.step()) add(readRow(st, names)) }
        }
    }

    override fun first(sql: String, params: List<Any?>): Row? = lock.withLock {
        connection.prepare(sql).use { st ->
            bind(st, params)
            if (st.step()) readRow(st, st.getColumnNames()) else null
        }
    }

    override fun <T> transaction(block: () -> T): T = lock.withLock {
        // already inside a transaction (a helper that opens its own): join it
        if (inTransaction) return block()
        exec("BEGIN IMMEDIATE")
        inTransaction = true
        try {
            val result = block()
            exec("COMMIT")
            result
        } catch (e: Throwable) {
            exec("ROLLBACK")
            throw e
        } finally {
            inTransaction = false
        }
    }

    override fun close() = lock.withLock { connection.close() }

    private fun scalarLong(sql: String): Long = connection.prepare(sql).use { st ->
        st.step()
        st.getLong(0)
    }

    private fun bind(st: SQLiteStatement, params: List<Any?>) {
        params.forEachIndexed { i, value ->
            val index = i + 1
            when (value) {
                null -> st.bindNull(index)
                is String -> st.bindText(index, value)
                is Boolean -> st.bindLong(index, if (value) 1 else 0)
                is Int -> st.bindLong(index, value.toLong())
                is Long -> st.bindLong(index, value)
                is Short -> st.bindLong(index, value.toLong())
                is Float -> st.bindDouble(index, value.toDouble())
                is Double -> st.bindDouble(index, value)
                is ByteArray -> st.bindBlob(index, value)
                else -> throw IllegalArgumentException("Cannot bind ${value::class.simpleName} as SQL parameter $index")
            }
        }
    }

    private fun readRow(st: SQLiteStatement, names: List<String>): Row {
        val values = LinkedHashMap<String, Any?>(names.size)
        names.forEachIndexed { i, name ->
            values[name] = when (st.getColumnType(i)) {
                SQLITE_INTEGER -> st.getLong(i)
                SQLITE_FLOAT -> st.getDouble(i)
                SQLITE_TEXT -> st.getText(i)
                SQLITE_BLOB -> st.getBlob(i)
                else -> null
            }
        }
        return Row(values)
    }

    companion object {
        // SQLite's fundamental datatype codes (sqlite3.h)
        private const val SQLITE_INTEGER = 1
        private const val SQLITE_FLOAT = 2
        private const val SQLITE_TEXT = 3
        private const val SQLITE_BLOB = 4

        fun open(driver: SQLiteDriver, fileName: String): DriverDb = DriverDb(driver.open(fileName))
    }
}
