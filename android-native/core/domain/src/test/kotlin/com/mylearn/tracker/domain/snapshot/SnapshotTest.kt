package com.mylearn.tracker.domain.snapshot

import java.io.ByteArrayOutputStream
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Port of mobile/test/snapshot.test.ts: the snapshot container. */
class SnapshotTest {
    companion object {
        fun entry(path: String, bytes: ByteArray) = SnapshotEntry(path, bytes.size.toLong(), bytesSource(bytes))

        fun entry(path: String, text: String) = entry(path, text.toByteArray())

        fun pack(entries: List<SnapshotEntry>): ByteArray {
            val out = ByteArrayOutputStream()
            Snapshot.write({ out.write(it) }, entries.asSequence())
            return out.toByteArray()
        }

        fun unpack(bytes: ByteArray): LinkedHashMap<String, ByteArray> {
            val out = LinkedHashMap<String, ByteArray>()
            Snapshot.read(bytesSource(bytes)) { path, size, body -> out[path] = Snapshot.readAll(body, size) }
            return out
        }
    }

    @Test
    fun `round-trips files of different sizes, including empty and binary and a name with spaces and unicode`() {
        val big = ByteArray(2_500_000) { (it % 251).toByte() }
        val packed = pack(
            listOf(
                entry("db.sqlite", "SQLite…"),
                entry("books/ab/book.pdf", big),
                entry("books/ab/empty.bin", ""),
                entry("books/ç d/cover.jpg", byteArrayOf(1, 2, 3))
            )
        )
        val out = unpack(packed)
        assertEquals(listOf("db.sqlite", "books/ab/book.pdf", "books/ab/empty.bin", "books/ç d/cover.jpg"), out.keys.toList())
        assertArrayEquals(big, out["books/ab/book.pdf"])
        assertEquals(0, out["books/ab/empty.bin"]!!.size)
        assertArrayEquals(byteArrayOf(1, 2, 3), out["books/ç d/cover.jpg"])
    }

    @Test
    fun `an entry the handler ignores is skipped cleanly`() {
        val packed = pack(listOf(entry("books/a", "x".repeat(3000)), entry("db.sqlite", "DB")))
        val seen = mutableListOf<String>()
        Snapshot.read(bytesSource(packed)) { p, _, _ -> seen += p }
        assertEquals(listOf("books/a", "db.sqlite"), seen)
    }

    @Test
    fun `rejects a wrong file, a cut-off file and a snapshot with no end marker`() {
        assertTrue("not a Tomo snapshot" in assertThrows<SnapshotError> { unpack("PK\u0003\u0004 not ours".toByteArray()) }.message!!)
        assertTrue("not a Tomo snapshot" in assertThrows<SnapshotError> { unpack(ByteArray(0)) }.message!!)
        val packed = pack(listOf(entry("db.sqlite", "abcdefgh")))
        assertThrows<SnapshotError> { unpack(packed.copyOf(packed.size - 6)) }
        assertTrue("cut off" in assertThrows<SnapshotError> { unpack(packed.copyOf(packed.size - 4)) }.message!!)
    }

    @Test
    fun `refuses path traversal and files outside books`() {
        for (bad in listOf("../x", "books/../x", "/etc/passwd", "books/", "books//a", "books/a\\b", "other/a", "books/a/")) {
            assertFalse(Snapshot.isSafeEntryPath(bad), bad)
        }
        for (ok in listOf("db.sqlite", "manifest.json", "books/library.json", "books/id/book.m4a")) {
            assertTrue(Snapshot.isSafeEntryPath(ok), ok)
        }
        val e = assertThrows<SnapshotError> { unpack(pack(listOf(entry("books/../evil", "x")))) }
        assertTrue("unexpected file name" in e.message!!)
    }

    @Test
    fun `writing fails loudly if a file shrinks while being read`() {
        val e = SnapshotEntry("books/a", 100, bytesSource(ByteArray(10)))
        assertTrue("changed while" in assertThrows<SnapshotError> { pack(listOf(e)) }.message!!)
    }
}
