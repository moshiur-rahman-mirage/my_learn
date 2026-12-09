package com.mylearn.tracker.data.db

import androidx.sqlite.SQLiteDriver
import com.mylearn.tracker.domain.snapshot.SnapshotRestore
import java.io.File

/**
 * The app's database file and its one open connection (mobile/src/db/expoDb.ts: openAppDb, restoreAppDb).
 * Opened, configured and migrated on first use; closed and reopened around a restore.
 *
 * @param copy copies a file; replaceable so tests can make it misbehave as a real copy once did.
 */
class DatabaseFile(
    private val driver: SQLiteDriver,
    val file: File,
    private val copy: (from: File, to: File) -> Unit = { from, to -> from.copyTo(to, overwrite = true) }
) {
    @Volatile private var opened: DriverDb? = null

    /** The database, opened, configured and migrated once. Call from a background thread. */
    fun get(): Db = opened ?: synchronized(this) {
        opened ?: open().also { opened = it }
    }

    private fun open(): DriverDb {
        file.parentFile?.mkdirs()
        val db = DriverDb.open(driver, file.path)
        try {
            Migrations.configure(db)
            Migrations.migrate(db)
        } catch (e: Throwable) {
            db.close() // let a retry open it again
            throw e
        }
        return db
    }

    fun close() = synchronized(this) {
        opened?.close()
        opened = null
    }

    /** Copies the live database to [target] (VACUUM INTO: a consistent copy while the app keeps running). */
    fun vacuumInto(target: File) {
        if (target.exists()) target.delete()
        get().exec("VACUUM INTO '${target.path.replace("'", "''")}'")
    }

    /**
     * Replaces this phone's database with a backup file. The current data is first copied to [safety];
     * if the backup can't be opened or isn't a Tomo database, the original is put back. Afterwards the
     * database is open again on whichever data is in place.
     *
     * @param safetyReady the caller already made [safety] (the snapshot restore does, before swapping books)
     */
    fun restoreFrom(backup: File, safety: File, safetyReady: Boolean = false) = synchronized(this) {
        if (!looksLikeSqlite(backup)) throw IllegalArgumentException("That file is not a SQLite database backup.")
        // Judged BEFORE anything is touched: any other SQLite file would be "migrated" from version 0 into a
        // brand-new empty Tomo database, which looks like a successful restore. Only a file that really holds
        // Tomo's plans table (and is readable) may replace the data.
        val expected = fingerprintOf(backup)
            ?: throw IllegalArgumentException("That file is not a Tomo database backup, so nothing was changed.")
        if (!safetyReady || !safety.exists()) vacuumInto(safety)

        fun swap(from: File) {
            close()
            for (suffix in listOf("-wal", "-shm", "-journal")) File(file.path + suffix).delete()
            file.delete()
            val size = from.length()
            copy(from, file)
            if (!file.exists() || file.length() != size) throw IllegalStateException("The backup could not be copied into place.")
        }

        try {
            swap(backup)
            val db = get()
            val ok = db.first("SELECT COUNT(*) AS n FROM sqlite_master WHERE name = 'learning_plan'")
            if (ok == null || ok.long("n") == 0L) throw IllegalStateException("That backup is not from Learning Tracker.")
            // an empty database has the same tables: only the contents prove the backup really is what is now on the phone
            if (!expected.sameData(Fingerprint.of(db))) {
                throw IllegalStateException("The restored data does not match the backup, so the restore was undone.")
            }
        } catch (e: Exception) {
            swap(safety) // put the original back (also when copying the backup failed half-way, e.g. disk full)
            get()
            throw e
        }
    }

    /** Reads the plan count and device id of a database file in place, read-only. Null if it cannot be read. */
    private fun fingerprintOf(f: File): Fingerprint? = try {
        DriverDb(driver.open(f.path)).use { Fingerprint.of(it) }
    } catch (_: Exception) {
        null
    }

    companion object {
        /** True when the file starts with SQLite's magic header. */
        fun looksLikeSqlite(f: File): Boolean = f.isFile &&
            f.inputStream().use { input ->
                val head = ByteArray(16)
                var got = 0
                while (got < 16) {
                    val n = input.read(head, got, 16 - got)
                    if (n < 0) break
                    got += n
                }
                SnapshotRestore.looksLikeSqlite(head.copyOf(got))
            }
    }
}
