package com.mylearn.tracker.data.db

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SqlScriptTest {
    @Test
    fun `splits statements, keeps comments, drops comment-only parts`() {
        val sql = """
            CREATE TABLE a (
                x TEXT -- the x; with a semicolon
            ); /* block; comment */
            INSERT INTO a VALUES ('it''s; fine');
            -- a trailing comment
        """.trimIndent()
        assertEquals(
            listOf(
                "CREATE TABLE a (\n    x TEXT -- the x; with a semicolon\n)",
                "/* block; comment */\nINSERT INTO a VALUES ('it''s; fine')"
            ),
            SqlScript.split(sql)
        )
    }

    @Test
    fun `keeps a trigger body whole`() {
        val sql = """
            CREATE TRIGGER t AFTER INSERT ON a WHEN NEW.x IS NULL BEGIN
                UPDATE a SET x = 'y;' WHERE rowid = NEW.rowid;
                DELETE FROM b;
            END;
            SELECT 1;
        """.trimIndent()
        val parts = SqlScript.split(sql)
        assertEquals(2, parts.size)
        assertEquals(true, parts[0].startsWith("CREATE TRIGGER t") && parts[0].endsWith("END"))
        assertEquals("SELECT 1", parts[1])
    }

    @Test
    fun `a column named end does not end a normal statement early`() {
        assertEquals(listOf("SELECT \"end\" FROM a", "SELECT 2"), SqlScript.split("SELECT \"end\" FROM a; SELECT 2;"))
    }

    @Test
    fun `the stored schema keeps the migration's comments, as on the desktop`() {
        val sql = TestDb.migrated().first("SELECT sql FROM sqlite_master WHERE name = 'learning_item'")!!.string("sql")
        assertTrue("-- An item can never be its own parent" in sql, sql)
    }

    @Test
    fun `every backend migration splits into statements that SQLite accepts`() {
        // TestDb.migrated() runs them all; this checks each one also parses on its own
        val db = TestDb.open()
        for (m in Migrations.ALL) {
            for (statement in SqlScript.split(m.sql)) {
                db.exec(statement)
            }
        }
    }
}
