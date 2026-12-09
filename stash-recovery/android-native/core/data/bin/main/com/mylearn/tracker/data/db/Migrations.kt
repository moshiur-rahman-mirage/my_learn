package com.mylearn.tracker.data.db

/** One desktop Flyway migration, as copied in by the generateMigrations task (plan P1.3). */
data class Migration(val version: Int, val name: String, val sql: String)

/**
 * Brings the database up to the desktop's schema using the desktop's own migration scripts
 * (ported from mobile/src/db/migrate.ts). The applied version is kept in `PRAGMA user_version`, the same
 * place the React Native app kept it, so a database it left behind continues from where it was.
 */
object Migrations {
    /** All migrations, in order. */
    val ALL: List<Migration> by lazy { load() }

    /** Highest schema version this app knows (the desktop's latest Flyway migration). */
    val SCHEMA_VERSION: Int get() = ALL.size

    /**
     * Each migration runs in its own transaction, so a failure leaves the previous version intact.
     * Returns the schema version the database is now at.
     */
    fun migrate(db: Db, migrations: List<Migration> = ALL): Int {
        val current = db.first("PRAGMA user_version")?.int("user_version") ?: 0
        if (current > migrations.size) {
            throw IllegalStateException(
                "This database has schema version $current, newer than this app (${migrations.size}). Update the app."
            )
        }
        for (m in migrations) {
            if (m.version <= current) continue
            db.transaction {
                db.exec(m.sql)
                db.exec("PRAGMA user_version = ${m.version}")
            }
        }
        return migrations.size
    }

    /** Opens the connection the way the desktop does (FKs on every connection, WAL). */
    fun configure(db: Db) {
        db.exec("PRAGMA foreign_keys = ON")
        // journal_mode returns a row; first() reads it (exec would too, but this documents the result)
        db.first("PRAGMA journal_mode = WAL")
        db.first("PRAGMA busy_timeout = 5000")
    }

    private fun load(): List<Migration> {
        val loader = Migrations::class.java.classLoader
        fun read(name: String): String = loader.getResourceAsStream("db/migration/$name")?.use { it.readBytes().decodeToString() }
            ?: throw IllegalStateException("Missing migration resource db/migration/$name")
        val pattern = Regex("""^V(\d+)__.+\.sql$""")
        return read("index.txt").lines().filter { it.isNotBlank() }.map { name ->
            val version = pattern.find(name)?.groupValues?.get(1)?.toInt() ?: error("Bad migration name $name")
            Migration(version, name, read(name))
        }
    }
}
