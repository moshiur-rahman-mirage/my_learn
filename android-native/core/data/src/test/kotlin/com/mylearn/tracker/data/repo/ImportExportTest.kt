package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.TestDb
import com.mylearn.tracker.domain.ImportOptions
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.Priority
import com.mylearn.tracker.domain.SheetData
import com.mylearn.tracker.domain.Spreadsheet
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Database halves of mobile/test/importer.test.ts and exportCsv.test.ts, plus the sample CSV round trip. */
class ImportExportTest {
    private fun csv(text: String) = listOf(Spreadsheet.readCsvText("roadmap", text))

    private fun count(db: com.mylearn.tracker.data.db.Db, sql: String) = db.first(sql)!!.int("n")

    @Test
    fun `creates a new plan with items, ticks and notes, and detects a re-import`() {
        val db = TestDb.migrated()
        val sheets =
            csv("level,name,completed,content\n1,Spring,,\n2,Beans,TRUE,\"# Beans\n\nQ: What is a bean?\nA: A managed object\"\n2,Scopes,,")
        val preview = Importer.preview(db, "roadmap.csv", sheets, ImportOptions())
        assertTrue(preview.canImport)
        assertNull(preview.duplicateOf)

        val plan = Importer.confirm(db, "roadmap.csv", sheets, ImportOptions(), ImportTarget.New("Spring plan"), false).single()
        assertEquals("Spring plan" to 3, plan.planName to plan.itemsCreated)
        val items = db.all(
            """SELECT i.name, p.name AS parent, i.is_completed, i.display_order, i.external_id FROM learning_item i
               LEFT JOIN learning_item p ON p.id = i.parent_id WHERE i.plan_id = ? ORDER BY i.id""",
            listOf(plan.planId)
        )
        assertEquals(
            listOf(listOf("Spring", null, 0, 0), listOf("Beans", "Spring", 1, 0), listOf("Scopes", "Spring", 0, 1)),
            items.map { listOf(it.string("name"), it.stringOrNull("parent"), it.int("is_completed"), it.int("display_order")) }
        )
        assertTrue(items.all { Regex("^[0-9a-f-]{36}$").matches(it.string("external_id")) })
        assertEquals(1, count(db, "SELECT COUNT(*) AS n FROM flashcard"))
        assertEquals(3, count(db, "SELECT COUNT(*) AS n FROM sync_change WHERE entity = 'item' AND origin IS NULL"))

        assertEquals("Spring plan", Importer.preview(db, "roadmap.csv", sheets, ImportOptions()).duplicateOf?.planName)
        val e = assertThrows<RuleError> { Importer.confirm(db, "roadmap.csv", sheets, ImportOptions(), ImportTarget.New("Copy"), false) }
        assertTrue(e.message!!.contains("already imported"))
        assertEquals(3, Importer.confirm(db, "roadmap.csv", sheets, ImportOptions(), ImportTarget.New("Copy"), true).single().itemsCreated)
    }

    @Test
    fun `appends to an existing plan after its root items`() {
        val db = TestDb.migrated()
        val planId = Fixtures.insertPlan(db, "Existing")
        db.run(
            "INSERT INTO learning_item (external_id, plan_id, item_type, name, display_order, version, created_at, updated_at) VALUES ('a', ?, 'TOPIC', 'Old', 0, 0, 'x', 'x')",
            listOf(planId)
        )
        val r = Importer.confirm(
            db,
            "more.csv",
            csv("name\nNew one\nNew two"),
            ImportOptions(),
            ImportTarget.Existing(planId),
            false
        ).single()
        assertEquals(2, r.itemsCreated)
        assertEquals(
            listOf("Old", "New one", "New two"),
            db.all("SELECT name FROM learning_item WHERE plan_id = ? ORDER BY display_order", listOf(planId)).map { it.string("name") }
        )
    }

    @Test
    fun `refuses an edited export whose ids already exist, and a sheet with errors`() {
        val db = TestDb.migrated()
        val planId = Fixtures.insertPlan(db, "P")
        val id = "0b6e2f8a-1111-4222-8333-444455556666"
        db.run(
            "INSERT INTO learning_item (external_id, plan_id, item_type, name, display_order, version, created_at, updated_at) VALUES (?, ?, 'TOPIC', 'X', 0, 0, 'x', 'x')",
            listOf(id, planId)
        )
        val preview = Importer.preview(db, "e.csv", csv("id,name\n$id,X"), ImportOptions())
        assertFalse(preview.canImport)
        assertTrue(preview.errors[0].message.contains("already exist"))
        val e =
            assertThrows<RuleError> { Importer.confirm(db, "e.csv", csv("id,name\n$id,X"), ImportOptions(), ImportTarget.New("Q"), false) }
        assertTrue(e.message!!.contains("error"))
        assertEquals(0, count(db, "SELECT COUNT(*) AS n FROM learning_plan WHERE name = 'Q'"))
    }

    @Test
    fun `imports every sheet of a workbook as its own plan`() {
        val db = TestDb.migrated()
        val sheets = listOf(
            SheetData("First", listOf(listOf("name"), listOf("A"))),
            SheetData("Blank", emptyList()),
            SheetData("Second", listOf(listOf("name"), listOf("B"), listOf("C")))
        )
        val plans = Importer.confirm(db, "w.xlsx", sheets, ImportOptions(), ImportTarget.AllSheets, false)
        assertEquals(listOf("First" to 1, "Second" to 2), plans.map { it.planName to it.itemsCreated })
        assertThrows<RuleError> { Importer.pickSheet(sheets, "Nope") }
        assertThrows<RuleError> { Importer.pickSheet(emptyList(), null) }
    }

    @Test
    fun `csv fields are quoted only when needed, and names slug like the desktop`() {
        assertEquals("plain", CsvExport.field("plain"))
        assertEquals("\"a, b\"", CsvExport.field("a, b"))
        assertEquals("\"say \"\"hi\"\"\"", CsvExport.field("say \"hi\""))
        assertEquals("\"two\nlines\"", CsvExport.field("two\nlines"))
        assertEquals("\" padded\"", CsvExport.field(" padded"))
        assertEquals("3", CsvExport.field(3))
        assertEquals("core-java-2026", CsvExport.slug("Core Java — 2026!"))
        assertEquals("বাংলা-পরিকল্পনা", CsvExport.slug("বাংলা পরিকল্পনা"))
        assertEquals("export", CsvExport.slug("***"))
    }

    @Test
    fun `exports the tree in order and reads back exactly`() {
        val db = TestDb.migrated()
        val p = Structure.createPlan(db, PlanInput("Core Java"))
        val m = Structure.createItem(db, p, ItemInput("Collections", ItemType.MODULE, priority = Priority.MUST), null)
        val a = Structure.createItem(db, p, ItemInput("ArrayList", ItemType.TOPIC, "dynamic, \"growable\" array"), m)
        Structure.createItem(db, p, ItemInput("Empty module", ItemType.MODULE), null)
        Items.setCompletion(db, a, true)
        Notes.save(db, a, "Line 1, with comma\nQ: \"Growth\"?\nA: 1.5x")
        val out = CsvExport.plan(db, p)
        assertEquals("core-java.csv", out.fileName)
        assertTrue(out.content.startsWith("id,level,type,name,description,priority,completed,version,note_format,note\r\n"))
        val rows = Spreadsheet.parseCsv(out.content.removePrefix(""), ',').filter { r -> r.any { it.isNotEmpty() } }
        val ea = db.first("SELECT external_id, version FROM learning_item WHERE id = ?", listOf(a))!!
        assertEquals(
            listOf(
                listOf("level", "type", "name"),
                listOf("1", "MODULE", "Collections"),
                listOf("2", "TOPIC", "ArrayList"),
                listOf("1", "MODULE", "Empty module")
            ),
            rows.map { it.subList(1, 4) }
        )
        assertEquals(
            listOf(
                ea.string("external_id"), "2", "TOPIC", "ArrayList", "dynamic, \"growable\" array", "", "TRUE",
                ea.int("version").toString(), "MARKDOWN", "Line 1, with comma\nQ: \"Growth\"?\nA: 1.5x"
            ),
            rows[2]
        )
        assertEquals("", rows[1][6])
    }

    @Test
    fun `the sample CSV imports as a plan with cards, and the prompt carries it`() {
        val db = TestDb.migrated()
        val sheets = listOf(Spreadsheet.readCsvText("sample", SampleCsv.CSV))
        val preview = Importer.preview(db, "sample.csv", sheets, ImportOptions())
        assertEquals(emptyList<Any>(), preview.errors, preview.columns.toString())
        assertEquals(listOf("Spring Core", "Spring Data"), preview.tree.map { it.name }, preview.columns.toString())
        assertEquals(
            listOf(2, 1),
            preview.tree.map { it.children.size },
            preview.columns.toString() + preview.warnings + sheets[0].rows.map { it.take(4) }
        )
        val plan = Importer.confirm(db, "sample.csv", sheets, ImportOptions(), ImportTarget.New("Spring"), false).single()
        assertEquals(5, plan.itemsCreated)
        assertEquals(
            4,
            count(db, "SELECT COUNT(*) AS n FROM flashcard"),
            db.all("SELECT i.name, f.question FROM flashcard f JOIN learning_item i ON i.id = f.item_id").map { it.toMap() }.toString() +
                db.all("SELECT item_id, format, substr(content, 1, 60) AS c FROM item_note").map { it.toMap() }
        )
        assertTrue(SampleCsv.LLM_PROMPT.contains("id,level,type,name,description,priority,completed,version,note_format,note,quiz\n\nRules:"))
        assertTrue(SampleCsv.LLM_PROMPT.contains("\$C = C_0 (1 + r)^n\$"))
        assertTrue(SampleCsv.LLM_PROMPT.contains("```mermaid"))
        assertFalse(SampleCsv.LLM_PROMPT.contains("﻿"))
    }

    @Test
    fun `LLM prompt parameters are unique and replaced literally`() {
        val prompt = "Topic: <TOPIC>; level: <LEVEL>; again: <TOPIC>; notes: <CUSTOM_INSTRUCTIONS>"
        assertEquals(listOf("TOPIC", "LEVEL", "CUSTOM_INSTRUCTIONS"), SampleCsv.parameters(prompt))
        assertEquals(
            "Topic: Spring; level: beginner; again: Spring; notes: \$5 \\path",
            SampleCsv.fillParameters(
                prompt,
                mapOf("TOPIC" to "Spring", "LEVEL" to "beginner", "CUSTOM_INSTRUCTIONS" to "\$5 \\path")
            )
        )
    }
}
