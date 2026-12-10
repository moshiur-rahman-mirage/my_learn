package com.mylearn.tracker.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.db.DatabaseFile
import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.repo.BackupReminders
import com.mylearn.tracker.db.AppDatabase
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.snapshot.ByteSink
import com.mylearn.tracker.domain.snapshot.RecoveryOutcome
import com.mylearn.tracker.domain.snapshot.RestoreFs
import com.mylearn.tracker.domain.snapshot.RestoreHooks
import com.mylearn.tracker.domain.snapshot.RestoreNames
import com.mylearn.tracker.domain.snapshot.RestoreResult
import com.mylearn.tracker.domain.snapshot.Snapshot
import com.mylearn.tracker.domain.snapshot.SnapshotEntry
import com.mylearn.tracker.domain.snapshot.SnapshotReport
import com.mylearn.tracker.domain.snapshot.SnapshotRestore
import com.mylearn.tracker.domain.snapshot.ThrottledProgress
import com.mylearn.tracker.domain.snapshot.WriteHandle
import com.mylearn.tracker.domain.snapshot.bytesSource
import com.mylearn.tracker.domain.snapshot.streamSource
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

/** A snapshot's book count and book bytes. */
data class SnapshotInfo(val files: Int, val bytes: Long)

data class FolderSaveResult(val files: Int, val bytes: Long, val name: String, val folder: String)

/** A file the person picked with the system file picker: read in place through its content URI. */
class PickedFile(val uri: Uri, val name: String, val size: Long, val isSnapshot: Boolean)

typealias Progress = (done: Long, total: Long) -> Unit

/**
 * Full snapshot of this phone (mobile/src/platform/snapshot.ts, snapshotFs.ts, share.ts): the database (plans, notes,
 * progress, preferences, saved articles) plus the whole books folder. Written and read in 1 MB chunks, so a library
 * of many gigabytes needs only a little memory. Sharing needs free space for one temporary copy; saving straight to
 * a folder does not. Paths match the RN app (expo's document folder is filesDir), so its snapshots restore here.
 */
object Snapshots {
    private const val FOLDER_KEY = "snapshot_folder_uri"
    private const val MIME = "application/octet-stream"

    /** Kept in the document folder (not the cache) so Android cannot clear it while a restore is half done. */
    private const val SAFETY_DB = "pre-restore.db"
    private const val RECOVER_TMP = "recover-current.db"

    private val docs: File get() = AppGraph.context.filesDir
    private val booksDir: File get() = File(docs, "books")
    private val dbFile: DatabaseFile get() = AppDatabase.file(AppGraph.context)
    private fun shareDir(context: Context) = File(context.cacheDir, "share").apply { mkdirs() }

    private fun stamp(withSeconds: Boolean = false): String {
        val now = LocalDateTime.now()
        return "${Dates.today(now)}-${now.format(DateTimeFormatter.ofPattern(if (withSeconds) "HHmmss" else "HHmm"))}"
    }

    // --- data-only backup (share.ts) ---

    /** A complete copy of the database (VACUUM INTO, like the desktop's backups), then shared. */
    fun sharePhoneBackup(context: Context) {
        val file = File(shareDir(context), "learning-tracker-phone-${stamp(true)}.db")
        dbFile.vacuumInto(file)
        Share.file(context, file, "application/vnd.sqlite3")
    }

    /** Replaces the database with a data-only backup; a safety copy is put back if it fails. */
    fun restoreDataBackup(context: Context, picked: PickedFile) {
        val local = File(context.cacheDir, "picked-backup.db")
        copyIn(context, picked.uri, local)
        try {
            dbFile.restoreFrom(local, File(context.cacheDir, "pre-restore.db"))
        } finally {
            local.delete()
        }
        afterDataReplaced()
    }

    /** True when a picked .db file starts with the SQLite header (it is fully checked when restored). */
    fun looksLikeSqlite(context: Context, picked: PickedFile): Boolean = context.contentResolver.openInputStream(picked.uri)?.use {
        SnapshotRestore.looksLikeSqlite(readHead(it, 16))
    } ?: false

    // --- making a snapshot ---

    /** Every file under books/, with its path inside the snapshot. */
    private fun walk(dir: File, prefix: String): Sequence<Pair<File, String>> = sequence {
        val list = dir.listFiles() ?: return@sequence
        for (f in list.sortedBy { it.name }) {
            if (f.isDirectory) yieldAll(walk(f, "$prefix${f.name}/")) else yield(f to "$prefix${f.name}")
        }
    }

    fun snapshotSize(): SnapshotInfo {
        var files = 0
        var bytes = 0L
        for ((f, _) in walk(booksDir, Snapshot.BOOKS)) {
            files++
            bytes += f.length()
        }
        return SnapshotInfo(files, bytes)
    }

    private fun freeSpaceCheck(need: Long, what: String) {
        if (docs.usableSpace < need) {
            throw IllegalStateException("Not enough free space $what: about ${Math.ceil(need / 1048576.0).toLong()} MB must be free.")
        }
    }

    /** Copies the database (VACUUM INTO) and streams copy + books into [sink]; returns the byte count written. */
    private fun build(context: Context, sink: ByteSink, info: SnapshotInfo, onProgress: Progress?): Long {
        val copy = File(context.cacheDir, "snapshot-db.sqlite")
        try {
            dbFile.vacuumInto(copy)
            val manifest = """{"app":"Tomo","format":1,"createdAt":"${Dates.iso(
                Instant.now()
            )}","files":${info.files},"bytes":${info.bytes}}"""
                .toByteArray()
            val total = info.bytes + copy.length()
            val tick = ThrottledProgress({ d, t -> onProgress?.invoke(d, t) })
            var done = 0L
            val entries = sequence {
                yield(SnapshotEntry(Snapshot.MANIFEST, manifest.size.toLong(), bytesSource(manifest)))
                FileInputStream(copy).use { yield(SnapshotEntry(Snapshot.DB, copy.length(), streamSource(it))) }
                for ((f, path) in walk(booksDir, Snapshot.BOOKS)) {
                    FileInputStream(f).use { yield(SnapshotEntry(path, f.length(), streamSource(it))) }
                }
            }
            val written = Snapshot.write(sink, entries) { _, size ->
                done += size
                tick(done, total)
            }
            tick.flush()
            return written
        } finally {
            copy.delete()
        }
    }

    private fun sinkOf(out: OutputStream) = ByteSink { out.write(it) }

    /** A snapshot was just taken: move the next backup reminder on. */
    private fun refreshBackupReminder(context: Context) {
        val app = context.applicationContext
        AppGraph.scope.launch { runCatching { ReminderSchedule.refreshBackup(app) } }
    }

    /** Builds the snapshot file in the cache and opens the share sheet for it. */
    fun shareSnapshot(context: Context, onProgress: Progress? = null): SnapshotInfo {
        val info = snapshotSize()
        freeSpaceCheck(info.bytes + 50L * 1024 * 1024, "for the snapshot (it is built as a temporary copy first)")
        val dir = shareDir(context)
        dir.listFiles()?.filter { it.name.matches(Regex("^Tomo-snapshot-.*\\.tomo$")) }?.forEach { it.delete() }
        val out = File(dir, "Tomo-snapshot-${stamp()}.tomo")
        try {
            val written = FileOutputStream(out).use { build(context, sinkOf(it), info, onProgress) }
            if (out.length() != written) {
                throw IllegalStateException(
                    "The snapshot file came out the wrong size (${out.length()} instead of $written bytes). Try again."
                )
            }
        } catch (e: Exception) {
            out.delete()
            throw e
        }
        Share.file(context, out, MIME)
        AppGraph.db.let { BackupReminders.recordSnapshotDone(it) }
        refreshBackupReminder(context)
        return info
    }

    // --- saving to a folder (Storage Access Framework) ---

    fun folderUri(db: Db): Uri? =
        db.first("SELECT value FROM app_meta WHERE key = ?", listOf(FOLDER_KEY))?.stringOrNull("value")?.let(Uri::parse)

    /** Remembers the folder the person chose (and keeps the permission to it across restarts). */
    fun rememberFolder(context: Context, db: Db, tree: Uri) {
        context.contentResolver.takePersistableUriPermission(
            tree,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf(FOLDER_KEY, tree.toString()))
    }

    /** True when the remembered folder is still there and still ours to write. */
    fun folderUsable(context: Context, tree: Uri): Boolean = try {
        context.contentResolver.persistedUriPermissions.any { it.uri == tree && it.isWritePermission } &&
            queryLong(context, treeDoc(tree), DocumentsContract.Document.COLUMN_FLAGS) != null
    } catch (_: Exception) {
        false
    }

    private fun treeDoc(tree: Uri): Uri = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))

    private fun folderName(context: Context, tree: Uri): String =
        queryString(context, treeDoc(tree), DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            ?: Uri.decode(tree.toString()).split('/', ':').lastOrNull { it.isNotEmpty() }
            ?: "the folder"

    /**
     * Writes the snapshot straight into [tree], a folder chosen with Android's folder picker (Drive, SD card,
     * Downloads…), with no temporary copy of the books.
     */
    fun saveSnapshotToFolder(context: Context, tree: Uri, onProgress: Progress? = null): FolderSaveResult {
        val info = snapshotSize()
        freeSpaceCheck(50L * 1024 * 1024, "for the database copy")
        val name = "Tomo-snapshot-${stamp()}.tomo"
        val resolver = context.contentResolver
        val target = DocumentsContract.createDocument(resolver, treeDoc(tree), MIME, name)
            ?: throw IllegalStateException("Could not create a file in that folder.")
        val written = try {
            (resolver.openOutputStream(target, "w") ?: throw IllegalStateException("Could not open the new file.")).use {
                build(context, sinkOf(it.buffered(Snapshot.CHUNK)), info, onProgress)
            }
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, target) }
            throw e
        }
        val kept = queryLong(context, target, OpenableColumns.SIZE)
        if (kept != null && kept != written) {
            runCatching { DocumentsContract.deleteDocument(resolver, target) }
            throw IllegalStateException(
                "The folder kept $kept of $written bytes. Is that location full or offline? Nothing was recorded as saved."
            )
        }
        BackupReminders.recordSnapshotDone(AppGraph.db)
        refreshBackupReminder(context)
        val shown = queryString(context, target, OpenableColumns.DISPLAY_NAME) ?: name
        return FolderSaveResult(info.files, info.bytes, shown, folderName(context, tree))
    }

    // --- picking, checking and restoring ---

    /** Reads what the system picker returned: name, size and whether it is a snapshot (by its magic bytes). */
    fun describe(context: Context, uri: Uri): PickedFile {
        val name = queryString(context, uri, OpenableColumns.DISPLAY_NAME) ?: uri.lastPathSegment ?: "file"
        val size = queryLong(context, uri, OpenableColumns.SIZE) ?: -1L
        val magic = Snapshot.MAGIC.toByteArray(Charsets.ISO_8859_1)
        val head = context.contentResolver.openInputStream(uri)?.use { readHead(it, magic.size) } ?: ByteArray(0)
        return PickedFile(uri, name, size, head.contentEquals(magic))
    }

    /** Read-only check of a snapshot file: structure, cut-off, database header, counts. Nothing is changed. */
    fun verify(context: Context, picked: PickedFile, onProgress: Progress?, isCancelled: () -> Boolean): SnapshotReport {
        val tick = ThrottledProgress({ d, t -> onProgress?.invoke(d, t) })
        val input = context.contentResolver.openInputStream(picked.uri) ?: throw IllegalStateException("Could not open that file.")
        return input.buffered(Snapshot.CHUNK).use {
            SnapshotRestore.verifySnapshot(streamSource(it), picked.size.coerceAtLeast(0), isCancelled, tick).also { tick.flush() }
        }
    }

    /**
     * Restores a snapshot. Everything is first unpacked beside the live data and checked; only then is the books
     * folder swapped and the database replaced. If anything fails the old books folder and database stay; if the app
     * is killed half way, the next start rolls it back (see [recoverInterruptedRestore]).
     */
    fun restore(context: Context, picked: PickedFile, onProgress: Progress?, isCancelled: () -> Boolean): RestoreResult {
        val fs = realFs()
        val tick = ThrottledProgress({ d, t -> onProgress?.invoke(d, t) })
        val safety = File(docs, SAFETY_DB)
        val input = context.contentResolver.openInputStream(picked.uri) ?: throw IllegalStateException("Could not open that file.")
        try {
            val result = input.buffered(Snapshot.CHUNK).use {
                SnapshotRestore.runRestore(
                    RestoreHooks(
                        fs = fs,
                        source = streamSource(it),
                        totalBytes = picked.size.coerceAtLeast(0),
                        backupDb = { dbFile.vacuumInto(safety) },
                        checkDb = { p -> DatabaseFile.looksLikeSqlite(File(docs, p)) },
                        installDb = { p -> dbFile.restoreFrom(File(docs, p), safety, safetyReady = true) },
                        isCancelled = isCancelled,
                        onProgress = tick
                    )
                )
            }
            tick.flush()
            afterDataReplaced()
            return result
        } finally {
            if (!fs.exists(RestoreNames.JOURNAL)) safety.delete()
        }
    }

    /** True when the restored data still holds a sync pairing (it comes along with the snapshot). */
    fun isPaired(db: Db): Boolean = db.first("SELECT value FROM app_meta WHERE key = 'sync_token'") != null

    /** After the data was swapped: preferences, books and every screen read it again. */
    private fun afterDataReplaced() {
        // the data is already swapped here: a failed refresh must not be reported as a failed restore
        runCatching { AppGraph.prefs.load() }
        runCatching { AppGraph.books.load() }
        com.mylearn.tracker.state.ShortReadPicks.reset()
        AppGraph.touch()
    }

    /**
     * Runs once at start, before the database is opened: finishes or undoes a restore that was cut short (app killed,
     * phone out of battery) so the books folder and the database always belong together.
     */
    fun recoverInterruptedRestore(context: Context): RecoveryOutcome {
        val fs = realFs(context.filesDir)
        val outcome = SnapshotRestore.recoverRestore(fs) {
            val safety = File(context.filesDir, SAFETY_DB)
            if (DatabaseFile.looksLikeSqlite(safety)) AppDatabase.file(context).restoreFrom(safety, File(context.filesDir, RECOVER_TMP))
        }
        if (outcome != RecoveryOutcome.CLEAN && !fs.exists(RestoreNames.JOURNAL)) {
            fs.remove(SAFETY_DB)
            fs.remove(RECOVER_TMP)
        }
        return outcome
    }

    // --- helpers ---

    /** The document folder behind the RestoreFs interface; paths are relative to it. */
    private fun realFs(root: File = docs) = object : RestoreFs {
        private fun at(p: String) = File(root, p)

        override fun exists(path: String) = at(path).exists()

        override fun remove(path: String) {
            at(path).deleteRecursively()
        }

        override fun rename(from: String, to: String) {
            require('/' !in from && '/' !in to) { "rename is only used for top-level folders" }
            val src = at(from)
            if (!src.isDirectory) throw IllegalStateException("Missing folder $from")
            if (!src.renameTo(at(to))) throw IllegalStateException("Could not rename $from")
        }

        override fun readText(path: String): String? = at(path).takeIf { it.isFile }?.readText()

        override fun writeText(path: String, text: String) = at(path).writeText(text)

        override fun freeBytes(): Long = root.usableSpace

        override fun openWrite(path: String): WriteHandle {
            val f = at(path)
            f.parentFile?.mkdirs()
            val out = FileOutputStream(f, false)
            return object : WriteHandle {
                override fun write(bytes: ByteArray) = out.write(bytes)

                override fun close() = runCatching { out.close() }.let { }
            }
        }
    }

    private fun copyIn(context: Context, uri: Uri, to: File) {
        to.delete()
        val input = context.contentResolver.openInputStream(uri) ?: throw IllegalStateException("Could not open that file.")
        input.use { i -> FileOutputStream(to).use { o -> i.copyTo(o, Snapshot.CHUNK) } }
    }

    private fun readHead(input: InputStream, n: Int): ByteArray {
        val head = ByteArray(n)
        var got = 0
        while (got < n) {
            val r = input.read(head, got, n - got)
            if (r < 0) break
            got += r
        }
        return head.copyOf(got)
    }

    private fun queryString(context: Context, uri: Uri, column: String): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(column), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null
        }
    }.getOrNull()

    private fun queryLong(context: Context, uri: Uri, column: String): Long? = runCatching {
        context.contentResolver.query(uri, arrayOf(column), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
        }
    }.getOrNull()
}
