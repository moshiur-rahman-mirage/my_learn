package com.mylearn.tracker.domain.snapshot

import com.mylearn.tracker.domain.snapshot.RestoreNames as N
import com.mylearn.tracker.domain.snapshot.SnapshotTest.Companion.entry
import com.mylearn.tracker.domain.snapshot.SnapshotTest.Companion.pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/** Port of mobile/test/snapshotRestore.test.ts. */
class SnapshotRestoreTest {
    private val sqlite = "SQLite format 3\u0000 rest of db"

    private fun goodSnapshot(files: Int = 2) = pack(
        listOf(
            entry("manifest.json", """{"app":"Tomo","format":1,"createdAt":"2026-12-01T10:00:00Z","files":$files,"bytes":6}"""),
            entry("db.sqlite", sqlite),
            entry("books/a/one.pdf", "NEW1"),
            entry("books/b/two.epub", "NEW2")
        )
    )

    class Crash : RuntimeException("killed")

    /** In-memory phone: files by path, a database state, and a way to "kill the app" after N operations. */
    class Phone(free: Long = 1_000_000_000_000, var crashAfter: Int = Int.MAX_VALUE, private val failOn: String = "") {
        val files = LinkedHashMap<String, String>()
        var db = "old"
        var safety = false
        var ops = 0
        var free = free

        private fun tick(what: String) {
            if (ops >= crashAfter) throw Crash()
            ops++
            if (failOn == what) throw RuntimeException("$what failed")
        }

        private fun under(p: String) = files.keys.filter { it == p || it.startsWith("$p/") }

        val fs = object : RestoreFs {
            override fun exists(path: String) = under(path).isNotEmpty()

            override fun remove(path: String) {
                tick("remove")
                under(path).forEach { files.remove(it) }
            }

            override fun rename(from: String, to: String) {
                tick("rename")
                val src = under(from)
                if (src.isEmpty()) throw RuntimeException("no such folder")
                if (under(to).isNotEmpty()) throw RuntimeException("target exists")
                for (k in src) {
                    files[to + k.substring(from.length)] = files.getValue(k)
                    files.remove(k)
                }
            }

            override fun readText(path: String) = files[path]

            override fun writeText(path: String, text: String) {
                tick("writeText")
                files[path] = text
            }

            override fun freeBytes() = free

            override fun openWrite(path: String): WriteHandle {
                tick("openWrite")
                files[path] = ""
                return object : WriteHandle {
                    override fun write(bytes: ByteArray) {
                        tick("write")
                        files[path] = files.getValue(path) + bytes.decodeToString()
                    }

                    override fun close() = Unit
                }
            }
        }

        val restoreSafetyDb = {
            if (safety) db = "old"
        }

        fun hooks(bytes: ByteArray, isCancelled: () -> Boolean = { false }) = RestoreHooks(
            fs = fs,
            source = bytesSource(bytes),
            totalBytes = bytes.size.toLong(),
            backupDb = {
                tick("backupDb")
                safety = true
            },
            checkDb = { p -> files[p].orEmpty().startsWith("SQLite format 3\u0000") },
            installDb = {
                tick("installDb")
                db = "new"
                files.remove(N.RESTORED_DB)
            },
            isCancelled = isCancelled
        )

        init {
            files["books/x/old.pdf"] = "OLD1"
        }

        fun bookFiles() = files.keys.filter { it.startsWith("books/") }.sorted()

        fun assertUntouched() {
            assertEquals(listOf("books/x/old.pdf"), bookFiles())
            assertEquals("old", db)
        }
    }

    private fun run(
        ph: Phone,
        bytes: ByteArray,
        isCancelled: () -> Boolean = {
            false
        }
    ) = SnapshotRestore.runRestore(ph.hooks(bytes, isCancelled))

    private inline fun failsWith(pattern: String, block: () -> Unit) {
        val e = runCatching(block).exceptionOrNull() ?: throw AssertionError("expected a failure matching /$pattern/")
        assertTrue(Regex(pattern).containsMatchIn(e.message.orEmpty()), "\"${e.message}\" does not match /$pattern/")
    }

    @Test
    fun `installs the books and database and leaves no leftovers`() {
        val ph = Phone()
        assertEquals(RestoreResult(2, 8), run(ph, goodSnapshot()))
        assertEquals(listOf("books/a/one.pdf", "books/b/two.epub"), ph.bookFiles())
        assertEquals("NEW1", ph.files["books/a/one.pdf"])
        assertEquals("new", ph.db)
        assertEquals(emptyList<String>(), ph.files.keys.filter { !it.startsWith("books/") })
    }

    @Test
    fun `restores a snapshot that has no book files`() {
        val ph = Phone()
        val snap = pack(
            listOf(
                entry("manifest.json", """{"app":"Tomo","format":1,"createdAt":"2026-12-01T10:00:00Z","files":0,"bytes":0}"""),
                entry("db.sqlite", sqlite)
            )
        )
        assertEquals(RestoreResult(0, 0), run(ph, snap))
        assertEquals(emptyList<String>(), ph.bookFiles())
        assertEquals("new", ph.db)
        assertEquals(0, ph.files.size)
    }

    @Test
    fun `rejects a file that is not a snapshot and changes nothing`() {
        val ph = Phone()
        failsWith("not a Tomo snapshot") { run(ph, "SQLite format 3\u0000 this is a plain db".toByteArray()) }
        ph.assertUntouched()
        assertEquals(1, ph.files.size)
    }

    @Test
    fun `rejects a cut-off snapshot at any length and changes nothing`() {
        val full = goodSnapshot()
        for (n in 0 until full.size step 7) {
            val ph = Phone()
            failsWith("") { run(ph, full.copyOf(n)) }
            ph.assertUntouched()
            assertEquals(1, ph.files.size)
        }
    }

    @Test
    fun `rejects a snapshot without a database, a damaged database, or missing book files`() {
        val noDb = pack(listOf(entry("books/a/one.pdf", "x")))
        val badDb = pack(listOf(entry("db.sqlite", "not sqlite at all"), entry("books/a/one.pdf", "x")))
        val short = pack(listOf(entry("manifest.json", """{"files":3}"""), entry("db.sqlite", sqlite), entry("books/a/one.pdf", "x")))
        for ((bytes, re) in listOf(noDb to "no database", badDb to "damaged", short to "incomplete")) {
            val ph = Phone()
            failsWith(re) { run(ph, bytes) }
            ph.assertUntouched()
            assertEquals(1, ph.files.size)
        }
    }

    @Test
    fun `stops before unpacking when free space is too low`() {
        val ph = Phone(free = 1000)
        failsWith("free space") { run(ph, goodSnapshot()) }
        ph.assertUntouched()
        assertEquals(1, ph.files.size)
    }

    @Test
    fun `a disk-full error while writing cleans up and keeps the old data`() {
        val ph = Phone(failOn = "write")
        failsWith("Nothing was changed") { run(ph, goodSnapshot()) }
        ph.assertUntouched()
        assertEquals(1, ph.files.size)
    }

    @Test
    fun `cancelling mid-way keeps the old data`() {
        val ph = Phone()
        var reads = 0
        failsWith("Cancelled") { run(ph, goodSnapshot()) { ++reads > 6 } }
        ph.assertUntouched()
        assertEquals(1, ph.files.size)
    }

    @ParameterizedTest
    @ValueSource(strings = ["backupDb", "rename", "installDb"])
    fun `a failing step rolls the books and database back`(what: String) {
        val ph = Phone(failOn = what)
        failsWith("$what failed") { run(ph, goodSnapshot()) }
        ph.assertUntouched()
        assertEquals(1, ph.files.size)
    }

    @Test
    fun `works when there were no books before, and rolls back to none`() {
        val ph = Phone()
        ph.files.clear()
        run(ph, goodSnapshot())
        assertEquals(2, ph.bookFiles().size)
        val ph2 = Phone(failOn = "installDb")
        ph2.files.clear()
        failsWith("") { run(ph2, goodSnapshot()) }
        assertEquals(0, ph2.files.size)
    }

    @Test
    fun `whatever instant the app is killed at, the next start leaves either all old or all new data`() {
        val snap = goodSnapshot()
        var crashedAt = 0
        for (n in 0 until 60) {
            val ph = Phone(crashAfter = n)
            var finished = false
            try {
                run(ph, snap)
                finished = true
            } catch (_: Exception) {
                // killed (a crash during unpacking reaches the caller as a "could not write" error, as in the TS)
            }
            ph.crashAfter = Int.MAX_VALUE // the app restarts
            SnapshotRestore.recoverRestore(ph.fs, ph.restoreSafetyDb)
            assertEquals(emptyList<String>(), ph.files.keys.filter { !it.startsWith("books/") }, "crash point $n")
            val isOld = ph.bookFiles() == listOf("books/x/old.pdf")
            val isNew = ph.bookFiles() == listOf("books/a/one.pdf", "books/b/two.epub")
            assertTrue(isOld || isNew, "crash point $n: ${ph.bookFiles()}")
            assertEquals(if (isOld) "old" else "new", ph.db, "crash point $n")
            if (!finished) crashedAt++
        }
        assertTrue(crashedAt > 10)
    }

    @Test
    fun `recovery with no leftovers does nothing`() {
        val ph = Phone()
        assertEquals(RecoveryOutcome.CLEAN, SnapshotRestore.recoverRestore(ph.fs, ph.restoreSafetyDb))
        ph.assertUntouched()
    }

    @Test
    fun `recovery puts back old books when killed between the two renames, with no journal`() {
        val ph = Phone()
        ph.fs.rename("books", N.OLD)
        ph.files["${N.STAGING}/a/one.pdf"] = "NEW1"
        assertEquals(RecoveryOutcome.CLEANED_UP, SnapshotRestore.recoverRestore(ph.fs, ph.restoreSafetyDb))
        ph.assertUntouched()
        assertEquals(1, ph.files.size)
    }

    @Test
    fun `verify reports counts and date for a good snapshot`() {
        val r = SnapshotRestore.verifySnapshot(bytesSource(goodSnapshot()))
        assertEquals(2, r.files)
        assertEquals(8, r.bytes)
        assertEquals("2026-12-01T10:00:00Z", r.createdAt)
        assertEquals(sqlite.toByteArray().size.toLong(), r.dbBytes)
    }

    @Test
    fun `verify rejects wrong, cut-off, db-less and damaged-db files`() {
        failsWith("not a Tomo snapshot") { SnapshotRestore.verifySnapshot(bytesSource("hello world, not a snapshot".toByteArray())) }
        val full = goodSnapshot()
        failsWith("cut off") { SnapshotRestore.verifySnapshot(bytesSource(full.copyOf(full.size - 9))) }
        failsWith("no database") { SnapshotRestore.verifySnapshot(bytesSource(pack(listOf(entry("books/a/b", "x"))))) }
        failsWith("damaged") { SnapshotRestore.verifySnapshot(bytesSource(pack(listOf(entry("db.sqlite", "garbage garbage garbage"))))) }
        failsWith("damaged") { SnapshotRestore.verifySnapshot(bytesSource(pack(listOf(entry("db.sqlite", "tiny"))))) }
    }

    @Test
    fun `verify can be cancelled`() {
        failsWith("Cancelled") { SnapshotRestore.verifySnapshot(bytesSource(goodSnapshot()), isCancelled = { true }) }
    }

    @Test
    fun `throttleProgress passes at most one update per interval and flushes the last one`() {
        var t = 0L
        val seen = mutableListOf<Long>()
        val tick = ThrottledProgress({ d, _ -> seen += d }, 250) { t }
        for (i in 1..100L) {
            t += 10
            tick(i, 100)
        }
        tick.flush()
        assertTrue(seen.size < 6)
        assertEquals(100L, seen.last())
        assertEquals(1L, seen.first())
    }
}
