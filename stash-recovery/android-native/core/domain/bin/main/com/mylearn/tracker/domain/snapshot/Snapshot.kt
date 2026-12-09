package com.mylearn.tracker.domain.snapshot

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/**
 * The Tomo snapshot file (ported from mobile/src/domain/snapshot.ts): one streamed container holding the
 * database and every book, audiobook, cover and reading file. A plain format of its own (not a zip) so a
 * multi-gigabyte library is written and read in small chunks, never held in memory.
 *
 *   "TOMOSNAP1\n"                                  magic
 *   repeat: u32 pathLength, path (UTF-8), f64 size, size bytes      (big-endian, as JS DataView)
 *   u32 0                                          end marker (a missing marker = a cut-off file)
 */
object Snapshot {
    const val MAGIC = "TOMOSNAP1\n"
    const val DB = "db.sqlite"
    const val MANIFEST = "manifest.json"
    const val BOOKS = "books/"
    const val CHUNK = 1024 * 1024
    private const val MAX_PATH_BYTES = 1024

    /** Only the database and files under books/ may be restored; no traversal, no odd characters. */
    fun isSafeEntryPath(p: String): Boolean {
        if (p == DB || p == MANIFEST) return true
        if (!p.startsWith(BOOKS) || p.length == BOOKS.length) return false
        if ('\\' in p || '\u0000' in p || p.endsWith("/")) return false
        return p.split('/').all { it != "" && it != "." && it != ".." }
    }

    fun write(sink: ByteSink, entries: Sequence<SnapshotEntry>, onEntry: ((path: String, size: Long) -> Unit)? = null): Long {
        var total = 0L
        fun put(b: ByteArray) {
            sink.write(b)
            total += b.size
        }
        put(MAGIC.toByteArray(Charsets.UTF_8))
        for (e in entries) {
            val name = e.path.toByteArray(Charsets.UTF_8)
            if (name.isEmpty() || name.size > MAX_PATH_BYTES) throw SnapshotError("Cannot back up \"${e.path}\" (name too long)")
            put(ByteBuffer.allocate(4 + name.size + 8).putInt(name.size).put(name).putDouble(e.size.toDouble()).array())
            var left = e.size
            while (left > 0) {
                val part = e.source.read(minOf(CHUNK.toLong(), left).toInt())
                if (part.isEmpty()) throw SnapshotError("\"${e.path}\" changed while it was being backed up. Try again.")
                put(part)
                left -= part.size
            }
            onEntry?.invoke(e.path, e.size)
        }
        put(ByteArray(4))
        return total
    }

    /**
     * Reads a snapshot, calling [onEntry] for each file with a source for its bytes (unread bytes are skipped).
     * Throws [SnapshotError] for a wrong file, a cut-off file or an unsafe path, before anything of that entry is used.
     */
    fun read(src: ByteSource, onEntry: (path: String, size: Long, body: ByteSource) -> Unit) {
        val magicBytes = try {
            readExact(src, MAGIC.length)
        } catch (e: SnapshotError) {
            if ("cut off" in e.message.orEmpty()) throw SnapshotError("That is not a Tomo snapshot.") else throw e
        }
        if (decodeStrict(magicBytes) != MAGIC) throw SnapshotError("That is not a Tomo snapshot.")
        while (true) {
            val len = ByteBuffer.wrap(readExact(src, 4)).int.toLong() and 0xffffffffL
            if (len == 0L) return
            if (len > MAX_PATH_BYTES) throw SnapshotError("The backup file is damaged.")
            val path = decodeStrict(readExact(src, len.toInt())) ?: throw SnapshotError("The backup file is damaged.")
            if (!isSafeEntryPath(path)) throw SnapshotError("The backup file contains an unexpected file name.")
            val size = ByteBuffer.wrap(readExact(src, 8)).double
            if (!size.isFinite() || size < 0) throw SnapshotError("The backup file is damaged.")
            val body = Limited(src, size.toLong())
            onEntry(path, size.toLong(), body)
            while (body.left > 0) body.read(CHUNK) // skip what the handler did not use
        }
    }

    /** Reads all of a small entry (the manifest). */
    fun readAll(body: ByteSource, size: Long): ByteArray {
        val out = ByteArray(size.toInt())
        var at = 0
        while (at < size) {
            val p = body.read((size - at).toInt())
            if (p.isEmpty()) break
            p.copyInto(out, at)
            at += p.size
        }
        return out
    }

    private fun readExact(src: ByteSource, n: Int): ByteArray {
        val out = ByteArray(n)
        var got = 0
        while (got < n) {
            val part = src.read(n - got)
            if (part.isEmpty()) throw SnapshotError("The backup file is cut off (incomplete).")
            part.copyInto(out, got)
            got += part.size
        }
        return out
    }

    private fun decodeStrict(bytes: ByteArray): String? = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes)).toString()
    } catch (_: CharacterCodingException) {
        null
    }

    /** A source limited to one entry's bytes. */
    private class Limited(private val src: ByteSource, size: Long) : ByteSource {
        var left = size
            private set

        override fun read(max: Int): ByteArray {
            if (left <= 0) return ByteArray(0)
            val part = src.read(minOf(max.toLong(), left, CHUNK.toLong()).toInt())
            if (part.isEmpty()) throw SnapshotError("The backup file is cut off (incomplete).")
            left -= part.size
            return part
        }
    }
}

/** Where bytes come from (a file, or memory in tests). Returns fewer than asked only at the end. */
fun interface ByteSource {
    fun read(max: Int): ByteArray
}

fun interface ByteSink {
    fun write(bytes: ByteArray)
}

class SnapshotEntry(val path: String, val size: Long, val source: ByteSource)

open class SnapshotError(message: String) : Exception(message)

/** A ByteSource over a byte array (tests, small files). */
fun bytesSource(bytes: ByteArray): ByteSource {
    var at = 0
    return ByteSource { max ->
        val end = minOf(bytes.size, at + max)
        val part = bytes.copyOfRange(at, end)
        at = end
        part
    }
}

/** A ByteSource over a stream (files). */
fun streamSource(input: java.io.InputStream): ByteSource = ByteSource { max ->
    val buf = ByteArray(max)
    var got = 0
    while (got < max) {
        val n = input.read(buf, got, max - got)
        if (n < 0) break
        got += n
    }
    if (got == max) buf else buf.copyOf(got)
}
