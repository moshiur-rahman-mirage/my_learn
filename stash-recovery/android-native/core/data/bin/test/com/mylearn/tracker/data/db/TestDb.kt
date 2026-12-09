package com.mylearn.tracker.data.db

import androidx.sqlite.driver.bundled.BundledSQLiteDriver

/** Test databases on the desktop build of the bundled SQLite (mobile/test/nodeDb.ts). */
object TestDb {
    private val driver = BundledSQLiteDriver()

    fun open(path: String = ":memory:"): DriverDb = DriverDb.open(driver, path)

    /** A fresh in-memory database with the full app schema. */
    fun migrated(): DriverDb = open().also {
        Migrations.configure(it)
        Migrations.migrate(it)
    }
}
