package com.mylearn.tracker.db

import android.content.Context
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.mylearn.tracker.data.db.DatabaseFile
import com.mylearn.tracker.data.db.Db
import java.io.File

/**
 * The app's one database (mobile/src/db/expoDb.ts). The file is where expo-sqlite kept it
 * (`filesDir/SQLite/learning-tracker.db`), so this app, installed as an update of the React Native one,
 * continues on the same data (plan P9.3).
 */
object AppDatabase {
    const val DATABASE_NAME = "learning-tracker.db"

    @Volatile private var file: DatabaseFile? = null

    fun file(context: Context): DatabaseFile = file ?: synchronized(this) {
        file ?: DatabaseFile(
            BundledSQLiteDriver(),
            File(File(context.applicationContext.filesDir.canonicalFile, "SQLite"), DATABASE_NAME)
        ).also { file = it }
    }

    /** Opens the database on first use. Call from a background thread. */
    fun get(context: Context): Db = file(context).get()
}
