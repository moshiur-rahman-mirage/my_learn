package com.mylearn.tracker.data.db

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Port of mobile/test/migrate.test.ts: the desktop Flyway scripts, run on the phone. */
class MigrationsTest {
    private val now = "2026-11-25T10:00:00.000Z"

    @Test
    fun `creates the full desktop schema`() {
        val db = TestDb.migrated()
        val tables = db.all("SELECT name FROM sqlite_master WHERE type IN ('table')").map { it.string("name") }
        for (t in listOf(
            "learning_plan", "learning_item", "item_note", "item_link", "time_log", "tag", "item_tag", "item_review",
            "item_confidence", "flashcard", "note_ref", "app_meta", "sync_change", "sync_device", "search_index"
        )) {
            assertTrue(t in tables, "missing table $t")
        }
        assertEquals(Migrations.SCHEMA_VERSION, db.first("PRAGMA user_version")!!.int("user_version"))
        assertEquals(Migrations.ALL.size, Migrations.SCHEMA_VERSION)
    }

    @Test
    fun `migrations are numbered 1 to n`() {
        Migrations.ALL.forEachIndexed { i, m -> assertEquals(i + 1, m.version, m.name) }
        assertTrue(Migrations.ALL.size >= 10)
    }

    @Test
    fun `is idempotent`() {
        val db = TestDb.migrated()
        Migrations.migrate(db)
        assertEquals(Migrations.SCHEMA_VERSION, db.first("PRAGMA user_version")!!.int("user_version"))
    }

    @Test
    fun `refuses a database from a newer app`() {
        val db = TestDb.open()
        db.exec("PRAGMA user_version = ${Migrations.SCHEMA_VERSION + 1}")
        val e = assertThrows<IllegalStateException> { Migrations.migrate(db) }
        assertTrue("newer than this app" in e.message!!)
    }

    @Test
    fun `has the sync triggers - a new plan gets a UUID and a change line`() {
        val db = TestDb.migrated()
        db.run("INSERT INTO learning_plan (name, created_at, updated_at) VALUES (?, ?, ?)", listOf("P", now, now))
        val externalId = db.first("SELECT external_id FROM learning_plan")!!.string("external_id")
        assertTrue(
            Regex("^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$").matches(externalId),
            externalId
        )
        val line = db.first("SELECT entity, origin FROM sync_change WHERE key = ?", listOf(externalId))
        assertEquals(Row(mapOf("entity" to "plan", "origin" to null)), line)
    }

    @Test
    fun `enforces foreign keys and cascades`() {
        val db = TestDb.migrated()
        val planId = db.run(
            "INSERT INTO learning_plan (name, created_at, updated_at) VALUES (?, ?, ?)",
            listOf("P", now, now)
        ).lastInsertRowId
        db.run(
            """INSERT INTO learning_item (external_id, plan_id, item_type, name, display_order, created_at, updated_at)
               VALUES ('i1', ?, 'TOPIC', 'T', 0, ?, ?)""",
            listOf(planId, now, now)
        )
        db.run("DELETE FROM learning_plan WHERE id = ?", listOf(planId))
        assertEquals(0, db.all("SELECT * FROM learning_item").size)
        assertEquals(
            Row(mapOf("deleted" to 1L)),
            db.first("SELECT deleted FROM sync_change WHERE entity = 'item' AND key = 'i1'")
        )
    }

    @Test
    fun `rolls back a failed transaction`() {
        val db = TestDb.migrated()
        val e = assertThrows<IllegalStateException> {
            db.transaction {
                db.run("INSERT INTO app_meta (key, value) VALUES ('a', '1')")
                error("boom")
            }
        }
        assertEquals("boom", e.message)
        assertNull(db.first("SELECT * FROM app_meta WHERE key = 'a'"))
    }

    @Test
    fun `full-text search works (FTS5 in the bundled SQLite)`() {
        val db = TestDb.migrated()
        val planId = db.run(
            "INSERT INTO learning_plan (name, created_at, updated_at) VALUES (?, ?, ?)",
            listOf("P", now, now)
        ).lastInsertRowId
        db.run(
            """INSERT INTO learning_item (external_id, plan_id, item_type, name, display_order, created_at, updated_at)
               VALUES ('i1', ?, 'TOPIC', 'Binary search trees', 0, ?, ?)""",
            listOf(planId, now, now)
        )
        assertEquals(1, db.all("SELECT rowid FROM search_index WHERE search_index MATCH ?", listOf("binary")).size)
    }

    @Test
    fun `a nested transaction joins the outer one`() {
        val db = TestDb.migrated()
        assertThrows<IllegalStateException> {
            db.transaction {
                db.transaction { db.run("INSERT INTO app_meta (key, value) VALUES ('inner', '1')") }
                error("outer fails")
            }
        }
        assertNull(db.first("SELECT * FROM app_meta WHERE key = 'inner'"))
    }

    @Test
    fun `fingerprint tells a restored database from an empty one`() {
        val db = TestDb.migrated()
        val empty = Fingerprint.of(db)
        assertEquals(Fingerprint(0, null), empty)
        db.run("INSERT INTO learning_plan (name, created_at, updated_at) VALUES (?, ?, ?)", listOf("P", now, now))
        db.run("INSERT INTO app_meta (key, value) VALUES ('device_id', 'd1')")
        val full = Fingerprint.of(db)
        assertEquals(Fingerprint(1, "d1"), full)
        assertTrue(full.sameData(full))
        assertTrue(!full.sameData(empty))
        assertTrue(Fingerprint(1, null).sameData(full)) // an older backup without a device id
        assertTrue(!full.sameData(Fingerprint(1, "other")))
    }
}
