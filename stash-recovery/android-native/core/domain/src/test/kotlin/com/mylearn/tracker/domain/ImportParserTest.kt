package com.mylearn.tracker.domain

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Port of the pure parts of mobile/test/importer.test.ts (CSV, XLSX, parser) and syncTransport.test.ts (parseCsv). */
class ImportParserTest {
    private fun sheet(rows: List<List<String>>, name: String = "Sheet1") = SheetData(name, rows)

    private fun zip(files: Map<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            for ((name, text) in files) {
                z.putNextEntry(ZipEntry(name))
                z.write(text.toByteArray())
                z.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test
    fun `CSV handles quotes, doubled quotes, multi-line cells and trimming`() {
        val rows = Spreadsheet.parseCsv("a, b ,\"c, d\"\n1,\"say \"\"hi\"\"\",\"line1\nline2\"\r\n\nx", ',')
        assertEquals(listOf(listOf("a", "b", "c, d"), listOf("1", "say \"hi\"", "line1\nline2"), listOf(""), listOf("x")), rows)
    }

    @Test
    fun `CSV guesses semicolon and tab delimiters and drops the BOM`() {
        assertEquals(
            listOf(listOf("name", "priority"), listOf("A", "must")),
            Spreadsheet.readCsvText("p", "\uFEFFname;priority\nA;must").rows
        )
        assertEquals(listOf("A", "1"), Spreadsheet.readCsvText("p", "name\tlevel\nA\t1").rows[1])
    }

    @Test
    fun `CSV falls back to Windows-1252 when the bytes are not UTF-8`() {
        assertEquals("café", Spreadsheet.decode(byteArrayOf(0x63, 0x61, 0x66, 0xe9.toByte())))
        assertEquals("café ✓", Spreadsheet.decode("café ✓".toByteArray()))
        assertEquals("€", Spreadsheet.decode(byteArrayOf(0x80.toByte())))
    }

    @Test
    fun `CSV refuses a quoted value that is never closed`() {
        val e = assertThrows<SpreadsheetError> { Spreadsheet.parseCsv("a,\"b\nc,d", ',') }
        assertTrue("never closed" in e.message!!)
    }

    @Test
    fun `XLSX reads shared, inline, number and boolean cells of every sheet`() {
        val files = mapOf(
            "xl/workbook.xml" to
                "<workbook><sheets><sheet name=\"Road &amp; map\" sheetId=\"1\" r:id=\"rId1\"/><sheet name=\"Empty\" sheetId=\"2\" r:id=\"rId2\"/></sheets></workbook>",
            "xl/_rels/workbook.xml.rels" to
                "<Relationships><Relationship Id=\"rId1\" Type=\"x\" Target=\"worksheets/sheet1.xml\"/><Relationship Id=\"rId2\" Type=\"x\" Target=\"/xl/worksheets/sheet2.xml\"/></Relationships>",
            "xl/sharedStrings.xml" to
                "<sst><si><t>Phase</t></si><si><t>Topic</t></si><si><r><t>Bas</t></r><r><t xml:space=\"preserve\">ics </t></r></si></sst>",
            "xl/worksheets/sheet1.xml" to
                "<worksheet><sheetData><row r=\"1\"><c r=\"A1\" t=\"s\"><v>0</v></c><c r=\"B1\" t=\"s\"><v>1</v></c>" +
                "<c r=\"C1\" t=\"inlineStr\"><is><t>Done</t></is></c></row>" +
                "<row r=\"3\"><c r=\"A3\" t=\"s\"><v>2</v></c><c r=\"C3\" t=\"b\"><v>1</v></c><c r=\"D3\"><v>2.5</v></c></row></sheetData></worksheet>",
            "xl/worksheets/sheet2.xml" to "<worksheet><sheetData/></worksheet>"
        )
        val sheets = Spreadsheet.read("plan.xlsx", zip(files))
        assertEquals(listOf("Road & map", "Empty"), sheets.map { it.name })
        assertEquals(listOf(listOf("Phase", "Topic", "Done"), emptyList(), listOf("Basics", "", "TRUE", "2.5")), sheets[0].rows)
        assertEquals(emptyList<List<String>>(), sheets[1].rows)
    }

    @Test
    fun `XLSX refuses other file types`() {
        val e = assertThrows<SpreadsheetError> { Spreadsheet.read("plan.pdf", ByteArray(0)) }
        assertTrue("Unsupported file type" in e.message!!)
    }

    @Test
    fun `numbers are written as JavaScript writes them`() {
        assertEquals("3", Spreadsheet.jsNumberString(3.0))
        assertEquals("2.5", Spreadsheet.jsNumberString(2.5))
        assertEquals("0.1", Spreadsheet.jsNumberString(0.1))
        assertEquals("0.000001", Spreadsheet.jsNumberString(1e-6))
        assertEquals("1e-7", Spreadsheet.jsNumberString(1e-7))
        assertEquals("100000000000000000000", Spreadsheet.jsNumberString(1e20))
        assertEquals("1e+21", Spreadsheet.jsNumberString(1e21))
        assertEquals("-1.5e+22", Spreadsheet.jsNumberString(-1.5e22))
        assertEquals("45678.12345", Spreadsheet.jsNumberString(45678.12345))
    }

    @Test
    fun `parser builds an outline from Phase and Topic columns and reuses repeated parents`() {
        val p = ImportParser.parseSheet(
            sheet(
                listOf(
                    listOf("Phase", "Topic", "Description", "Done"),
                    listOf("• Basics", "", "start here", ""),
                    listOf("Basics", "Variables", "", "yes"),
                    listOf("", "Loops", "", ""),
                    listOf("Advanced", "Generics", "", "x")
                )
            )
        )
        assertEquals(emptyList<ImportIssue>(), p.errors)
        assertEquals(listOf("Basics", "Advanced"), p.roots.map { it.name })
        assertEquals("start here", p.roots[0].description)
        assertEquals(
            listOf(Triple("Variables", ItemType.TOPIC, true), Triple("Loops", ItemType.TOPIC, false)),
            p.roots[0].children.map { Triple(it.name, it.type, it.completed) }
        )
        assertEquals(ImportStats(modules = 2, topics = 3, leafTopics = 3, completed = 2, notes = 0), p.stats)
    }

    @Test
    fun `parser reads the export layout (level column), notes and warnings`() {
        val p = ImportParser.parseSheet(
            sheet(
                listOf(
                    listOf("level", "type", "name", "description", "priority", "completed", "note"),
                    listOf("1", "MODULE", "Core", "", "must", "TRUE", ""),
                    listOf("2", "", "DI", "", "urgent", "", "# DI\n\n- one"),
                    listOf("3", "", "Deep", "", "", "", "<p>html</p>"),
                    listOf("5", "", "Too deep", "", "", "", ""),
                    listOf("x", "", "Bad", "", "", "", "")
                )
            )
        )
        assertEquals(listOf(ImportIssue(6, "Level 'x' is not a whole number of 1 or more")), p.errors)
        val core = p.roots[0]
        assertEquals(Priority.MUST, core.priority)
        assertEquals(false, core.completed) // a module's tick is dropped
        assertEquals("# DI\n\n- one", core.children[0].note)
        assertEquals(NoteFormat.MARKDOWN, core.children[0].noteFormat)
        assertEquals(NoteFormat.HTML, core.children[0].children[0].noteFormat)
        val messages = p.warnings.map { it.message }
        assertTrue("Unknown priority 'urgent' ignored (use Must, Should or Nice)" in messages)
        assertTrue("'Too deep' skips a level; added under 'Deep'" in messages)
        assertEquals(2, p.stats.notes)
    }

    @Test
    fun `parser reports a missing header row`() {
        val p = ImportParser.parseSheet(sheet(listOf(listOf("foo", "bar"), listOf("1", "2"))))
        assertTrue(p.errors[0].message.startsWith("No header row found"))
    }

    @Test
    fun `parser applies column role overrides`() {
        val p = ImportParser.parseSheet(
            sheet(listOf(listOf("Thing", "Info"), listOf("A", "about A"))),
            ImportOptions(headerRow = 1, columnRoles = listOf(ColumnRole.LEVEL, ColumnRole.DESCRIPTION))
        )
        assertEquals("A", p.roots[0].name)
        assertEquals("about A", p.roots[0].description)
    }

    @Test
    fun `hash input matches the TypeScript format`() {
        val p = ImportParser.parseSheet(sheet(listOf(listOf("Phase", "Topic"), listOf("A", "B"))))
        assertEquals("0|MODULE|A|null|null|false\n1|TOPIC|B|null|null|false\n", p.hashInput)
    }

    @Test
    fun `value parsing and ids`() {
        assertEquals(true, ImportParser.parseBoolean(" Done: "))
        assertEquals(null, ImportParser.parseBoolean("maybe"))
        assertEquals(Priority.NICE, ImportParser.parsePriority("Nice-to-have"))
        assertEquals(ItemType.MODULE, ImportParser.parseType("Chapter"))
        assertEquals(NoteFormat.HTML, ImportParser.parseNoteFormat("Rich Text"))
        assertEquals("Item", ImportParser.cleanName("  ▶ - Item "))
        val id = "0F8FAD5B-D9CB-469F-A165-70867728950E"
        val p = ImportParser.parseSheet(sheet(listOf(listOf("id", "name"), listOf(id, "A"), listOf("nope", "B"))))
        assertEquals(setOf(id.lowercase()), ImportParser.collectIds(p.roots))
        assertTrue(p.warnings.any { it.message == "Id 'nope' is not a valid id; ignored" })
    }
}
