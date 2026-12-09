package com.mylearn.tracker.data.db

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import java.io.File
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir

/**
 * Port of mobile/test/restoreAppDb.test.ts, on real database files. The missing `await` on copy once
 * restored an empty database and wiped a phone; these tests pin down that a copy that silently fails,
 * or leaves other contents behind, is undone.
 */
class DatabaseFileTest {
    @TempDir lateinit var dir: File
    private val driver = BundledSQLiteDriver()
    private val now = "2026-11-25T10:00:00.000Z"

    /** A Tomo database file with [plans] plans and the given device id. */
    private fun tomoDb(name: String, plans: Int, deviceId: String?): File {
        val f = File(dir, name)
        DatabaseFile(driver, f).apply {
            val db = get()
            repeat(plans) { db.run("INSERT INTO learning_plan (name, created_at, updated_at) VALUES (?, ?, ?)", listOf("P$it", now, now)) }
            if (deviceId != null) db.run("INSERT INTO app_meta (key, value) VALUES ('device_id', ?)", listOf(deviceId))
            // a backup is a single file: fold the WAL in
            db.first("PRAGMA wal_checkpoint(TRUNCATE)")
            close()
        }
        return f
    }

    private val opened = mutableListOf<DatabaseFile>()

    @AfterEach
    fun closeAll() = opened.forEach { it.close() } // Windows cannot delete an open database file

    private fun live(copy: (File, File) -> Unit = { a, b -> a.copyTo(b, overwrite = true) }) =
        DatabaseFile(driver, File(dir, "SQLite/learning-tracker.db"), copy).also { opened += it }

    private fun DatabaseFile.content() = Fingerprint.of(get())

    private fun setUpLive(): DatabaseFile {
        val l = live()
        val db = l.get()
        repeat(2) { db.run("INSERT INTO learning_plan (name, created_at, updated_at) VALUES (?, ?, ?)", listOf("Now$it", now, now)) }
        db.run("INSERT INTO app_meta (key, value) VALUES ('device_id', 'phone-now')")
        l.close()
        return l
    }

    @Test
    fun `puts the backup in place`() {
        setUpLive()
        val backup = tomoDb("backup.db", 36, "phone-then")
        val l = live()
        l.restoreFrom(backup, File(dir, "safety.db"))
        assertEquals(Fingerprint(36, "phone-then"), l.content())
    }

    @Test
    fun `refuses to report success when the copy silently did not happen, and puts the old data back`() {
        setUpLive()
        val backup = tomoDb("backup.db", 36, "phone-then")
        var calls = 0
        val l = live { a, b -> if (calls++ > 0) a.copyTo(b, overwrite = true) } // the first copy "succeeds" but nothing arrives
        val e = assertThrows<IllegalStateException> { l.restoreFrom(backup, File(dir, "safety.db")) }
        assertTrue(Regex("could not be copied|does not match").containsMatchIn(e.message!!))
        assertEquals(Fingerprint(2, "phone-now"), l.content())
    }

    @Test
    fun `rejects a SQLite file that is not a Tomo database before touching anything`() {
        setUpLive()
        val other = File(dir, "other.db")
        DriverDb(driver.open(other.path)).use {
            it.exec("CREATE TABLE notes (x TEXT)")
            it.first("PRAGMA wal_checkpoint(TRUNCATE)")
        }
        val l = live()
        val e = assertThrows<IllegalArgumentException> { l.restoreFrom(other, File(dir, "safety.db")) }
        assertTrue("not a Tomo database" in e.message!!)
        assertEquals(Fingerprint(2, "phone-now"), l.content())
        assertFalse(File(dir, "safety.db").exists())
    }

    @Test
    fun `undoes a restore whose contents differ from the backup`() {
        setUpLive()
        val backup = tomoDb("backup.db", 36, "phone-then")
        val wrong = tomoDb("wrong.db", 0, "new-empty")
        var calls = 0
        // a copy that "succeeds" but leaves different contents behind
        val l = live { a, b -> (if (calls++ == 0) wrong else a).copyTo(b, overwrite = true) }
        val e = assertThrows<IllegalStateException> { l.restoreFrom(backup, File(dir, "safety.db")) }
        assertTrue("does not match" in e.message!!)
        assertEquals(Fingerprint(2, "phone-now"), l.content())
    }

    @Test
    fun `refuses a file that is not SQLite at all`() {
        setUpLive()
        val junk = File(dir, "junk.db").apply { writeText("hello") }
        assertThrows<IllegalArgumentException> { live().restoreFrom(junk, File(dir, "safety.db")) }
    }
}
