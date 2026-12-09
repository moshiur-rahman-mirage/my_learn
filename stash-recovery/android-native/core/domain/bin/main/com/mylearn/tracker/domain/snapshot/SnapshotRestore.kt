package com.mylearn.tracker.domain.snapshot

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject

/**
 * Restoring a snapshot (ported from mobile/src/domain/snapshotRestore.ts), with every step that touches the
 * phone's real data going through a small file-system interface, so rollback and crash recovery are tested
 * with in-memory fakes.
 *
 * Order of events (the journal file records how far we got, so a killed app is put right on the next start):
 *   1. unpack into books-restore/ and the restored database  -- real data untouched, a crash only leaves junk
 *   2. journal "swapping"  -> back up the current database -> journal "db-safe"
 *   3. books/ -> books-before-restore/, books-restore/ -> books/, install the database
 *   4. journal "committed" -> delete books-before-restore/ and the journal
 */
object RestoreNames {
    const val BOOKS = "books"
    const val STAGING = "books-restore"
    const val OLD = "books-before-restore"
    const val JOURNAL = "restore-journal.json"
    const val RESTORED_DB = "snapshot-restore.db"
}

/** Paths are relative to the app's document folder, using "/" separators. */
interface RestoreFs {
    fun exists(path: String): Boolean

    /** Deletes a file or a whole folder; does nothing if it is not there. */
    fun remove(path: String)

    fun rename(from: String, to: String)

    fun readText(path: String): String?

    fun writeText(path: String, text: String)

    /** Free bytes on the volume. */
    fun freeBytes(): Long

    /** Creates the file (and any parent folders), replacing an existing one. */
    fun openWrite(path: String): WriteHandle
}

interface WriteHandle {
    fun write(bytes: ByteArray)

    fun close()
}

class RestoreCancelled : SnapshotError("Cancelled. Nothing on this phone was changed.")

class RestoreHooks(
    val fs: RestoreFs,
    val source: ByteSource,
    /** Size of the snapshot file, for the free-space check and progress. */
    val totalBytes: Long,
    /** Copies the current database somewhere safe. */
    val backupDb: () -> Unit,
    /** Checks the unpacked database (SQLite header). */
    val checkDb: (path: String) -> Boolean,
    /** Replaces the live database with the unpacked one; rolls itself back to the safety copy if the new one is bad. */
    val installDb: (path: String) -> Unit,
    val isCancelled: () -> Boolean = { false },
    val onProgress: ((done: Long, total: Long) -> Unit)? = null
)

data class RestoreResult(val files: Int, val bytes: Long)

enum class RecoveryOutcome { CLEAN, CLEANED_UP, ROLLED_BACK, FINISHED }

data class SnapshotReport(
    val files: Int,
    val bytes: Long,
    val dbBytes: Long,
    val createdAt: String?,
    /** Count of book files the manifest promised, when it says. */
    val manifestFiles: Int?
)

object SnapshotRestore {
    private const val FREE_MARGIN = 64L * 1024 * 1024
    private val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.ISO_8859_1)
    private val json = Json { ignoreUnknownKeys = true }

    private fun mb(n: Long) = Math.ceil(n / 1048576.0).toLong()

    private fun writeJournal(fs: RestoreFs, phase: String, hadBooks: Boolean) {
        fs.writeText(RestoreNames.JOURNAL, """{"phase":"$phase","hadBooks":$hadBooks}""")
    }

    private fun parseObject(text: String?): JsonObject? = text?.let { runCatching { json.parseToJsonElement(it).jsonObject }.getOrNull() }

    private fun JsonObject.number(key: String): Double? = (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.doubleOrNull

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull

    /** Wraps a low-level write failure in words a person understands. */
    private fun friendlyWriteError(e: Throwable, fs: RestoreFs): SnapshotError {
        if (e is SnapshotError) return e
        val m = e.message ?: e.toString()
        if (Regex("ENOSPC|space|full|quota", RegexOption.IGNORE_CASE).containsMatchIn(m) || fs.freeBytes() < FREE_MARGIN / 4) {
            return SnapshotError("This phone ran out of free space while restoring. Free some space and try again; nothing was changed.")
        }
        return SnapshotError("Could not write a restored file ($m). Nothing was changed.")
    }

    fun runRestore(h: RestoreHooks): RestoreResult {
        val fs = h.fs
        val n = RestoreNames
        fun cancelled() {
            if (h.isCancelled()) throw RestoreCancelled()
        }
        fun cleanScratch() {
            fs.remove(n.STAGING)
            fs.remove(n.RESTORED_DB)
        }

        val need = h.totalBytes + FREE_MARGIN
        if (fs.freeBytes() < need) {
            throw SnapshotError(
                "Not enough free space to restore: about ${mb(
                    need
                )} MB is needed and ${mb(fs.freeBytes())} MB is free. Nothing was changed."
            )
        }
        cleanScratch()

        var files = 0
        var bytes = 0L
        var sawDb = false
        var manifestFiles: Int? = null
        var done = 0L
        try {
            Snapshot.read(
                ByteSource { max ->
                    cancelled()
                    h.source.read(max).also { done += it.size }
                }
            ) { path, size, body ->
                cancelled()
                if (path == Snapshot.MANIFEST) {
                    parseObject(Snapshot.readAll(body, size).decodeToString())?.number("files")?.let { manifestFiles = it.toInt() }
                    return@read
                }
                val target = if (path == Snapshot.DB) {
                    sawDb = true
                    n.RESTORED_DB
                } else {
                    files++
                    bytes += size
                    "${n.STAGING}/${path.removePrefix(Snapshot.BOOKS)}"
                }
                val out = try {
                    fs.openWrite(target)
                } catch (e: Exception) {
                    throw friendlyWriteError(e, fs)
                }
                try {
                    var left = size
                    while (left > 0) {
                        val b = body.read(minOf(left, Snapshot.CHUNK.toLong()).toInt())
                        try {
                            out.write(b)
                        } catch (e: Exception) {
                            throw friendlyWriteError(e, fs)
                        }
                        left -= b.size
                    }
                } finally {
                    out.close()
                }
                h.onProgress?.invoke(done, h.totalBytes)
            }
            if (!sawDb) throw SnapshotError("This snapshot has no database in it, so it cannot be restored.")
            if (manifestFiles != null && manifestFiles != files) {
                throw SnapshotError("The snapshot is incomplete (some book files are missing from it).")
            }
            if (!h.checkDb(n.RESTORED_DB)) throw SnapshotError("The database inside this snapshot is damaged.")
            cancelled()
        } catch (e: Exception) {
            cleanScratch()
            throw friendlyWriteError(e, fs)
        }

        // Point of no return starts here; the journal lets the next start undo a half-finished swap.
        val hadBooks = fs.exists(n.BOOKS)
        fs.remove(n.OLD)
        writeJournal(fs, "swapping", hadBooks)
        var booksMoved = false
        var stagedInPlace = false
        try {
            h.backupDb()
            writeJournal(fs, "db-safe", hadBooks)
            if (hadBooks) {
                fs.rename(n.BOOKS, n.OLD)
                booksMoved = true
            }
            // a snapshot of a library with no books has no staging folder: the books folder is then simply gone
            if (fs.exists(n.STAGING)) fs.rename(n.STAGING, n.BOOKS)
            stagedInPlace = true
            h.installDb(n.RESTORED_DB)
            writeJournal(fs, "committed", hadBooks)
        } catch (e: Throwable) {
            try {
                if (stagedInPlace) fs.remove(n.BOOKS)
                if (booksMoved) fs.rename(n.OLD, n.BOOKS)
                fs.remove(n.STAGING)
                fs.remove(n.RESTORED_DB)
                fs.remove(n.JOURNAL) // only after the old books are back; otherwise recovery finishes the job
            } catch (_: Throwable) {
                // leave the journal: recoverRestore completes the rollback on the next start
            }
            throw e
        }
        fs.remove(n.OLD)
        fs.remove(n.RESTORED_DB)
        fs.remove(n.JOURNAL)
        return RestoreResult(files, bytes)
    }

    /**
     * Runs at app start. Leaves the phone either entirely on the old data or entirely on the new data,
     * and removes the leftover folders of an interrupted restore.
     */
    fun recoverRestore(fs: RestoreFs, restoreSafetyDb: () -> Unit): RecoveryOutcome {
        val n = RestoreNames
        val journalText = runCatching { fs.readText(n.JOURNAL) }.getOrNull()
        val leftovers = fs.exists(n.STAGING) || fs.exists(n.OLD) || fs.exists(n.RESTORED_DB)
        if (journalText == null && !leftovers) return RecoveryOutcome.CLEAN

        val journal = parseObject(journalText)
        val phase = journal?.string("phase")?.takeIf { it in setOf("swapping", "db-safe", "committed") }

        if (phase == "committed") {
            fs.remove(n.OLD)
            fs.remove(n.STAGING)
            fs.remove(n.RESTORED_DB)
            fs.remove(n.JOURNAL)
            return RecoveryOutcome.FINISHED
        }

        if (phase == "swapping" || phase == "db-safe") {
            // the new books may be in place and the database may or may not be replaced: go back to the old state
            val hadBooks = (journal["hadBooks"] as? JsonPrimitive)?.booleanOrNull != false
            if (fs.exists(n.OLD)) {
                fs.remove(n.BOOKS)
                fs.rename(n.OLD, n.BOOKS)
            } else if (!hadBooks) {
                fs.remove(n.BOOKS) // there were none before, so any books/ is the half-installed new set
            }
            fs.remove(n.STAGING)
            fs.remove(n.RESTORED_DB)
            if (phase == "db-safe") restoreSafetyDb()
            fs.remove(n.JOURNAL)
            return RecoveryOutcome.ROLLED_BACK
        }

        // no usable journal: only leftovers. Never swapped, or finished but not tidied.
        fs.remove(n.STAGING)
        fs.remove(n.RESTORED_DB)
        if (fs.exists(n.OLD)) {
            if (fs.exists(n.BOOKS)) fs.remove(n.OLD) else fs.rename(n.OLD, n.BOOKS) // killed between the two renames
        }
        fs.remove(n.JOURNAL)
        return RecoveryOutcome.CLEANED_UP
    }

    /**
     * Reads a whole snapshot without restoring it: checks the structure end to end (cut-off, wrong file,
     * unsafe names), the database header and that the file counts agree. Throws SnapshotError otherwise.
     */
    fun verifySnapshot(
        source: ByteSource,
        totalBytes: Long = 0,
        isCancelled: () -> Boolean = { false },
        onProgress: ((done: Long, total: Long) -> Unit)? = null
    ): SnapshotReport {
        var files = 0
        var bytes = 0L
        var dbBytes = 0L
        var createdAt: String? = null
        var manifestFiles: Int? = null
        var sawDb = false
        var dbHeaderOk = false
        var done = 0L
        Snapshot.read(
            ByteSource { max ->
                if (isCancelled()) throw RestoreCancelled()
                source.read(max).also {
                    done += it.size
                    onProgress?.invoke(done, totalBytes)
                }
            }
        ) { path, size, body ->
            when (path) {
                Snapshot.MANIFEST -> parseObject(Snapshot.readAll(body, size).decodeToString())?.let { m ->
                    m.string("createdAt")?.let { createdAt = it }
                    m.number("files")?.let { manifestFiles = it.toInt() }
                }

                Snapshot.DB -> {
                    sawDb = true
                    dbBytes = size
                    val head = if (size >= 16) Snapshot.readAll(body, 16) else ByteArray(0)
                    dbHeaderOk = head.contentEquals(SQLITE_HEADER)
                }

                else -> {
                    files++
                    bytes += size
                }
            }
        }
        if (!sawDb) throw SnapshotError("This snapshot has no database in it.")
        if (!dbHeaderOk) throw SnapshotError("The database inside this snapshot is damaged.")
        if (manifestFiles != null && manifestFiles != files) {
            throw SnapshotError("The snapshot is incomplete: some book files are missing from it.")
        }
        return SnapshotReport(files, bytes, dbBytes, createdAt, manifestFiles)
    }

    /** True when the bytes start with SQLite's magic header. */
    fun looksLikeSqlite(head: ByteArray): Boolean = head.size >= 16 && head.copyOf(16).contentEquals(SQLITE_HEADER)
}

/**
 * Limits how often a progress callback fires so the screen is not redrawn for every 1 MB chunk.
 * The last update always goes through via [flush].
 */
class ThrottledProgress(
    private val cb: (done: Long, total: Long) -> Unit,
    private val ms: Long = 250,
    private val now: () -> Long = System::currentTimeMillis
) : (Long, Long) -> Unit {
    private var last = Long.MIN_VALUE
    private var pending: Pair<Long, Long>? = null

    override fun invoke(done: Long, total: Long) {
        val t = now()
        if (last == Long.MIN_VALUE || t - last >= ms) {
            last = t
            pending = null
            cb(done, total)
        } else {
            pending = done to total
        }
    }

    fun flush() {
        pending?.let { (d, t) ->
            pending = null
            cb(d, t)
        }
    }
}
