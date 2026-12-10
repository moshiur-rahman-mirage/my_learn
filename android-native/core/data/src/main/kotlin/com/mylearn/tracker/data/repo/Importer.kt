package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.domain.Codec
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.ImportColumn
import com.mylearn.tracker.domain.ImportIssue
import com.mylearn.tracker.domain.ImportNode
import com.mylearn.tracker.domain.ImportOptions
import com.mylearn.tracker.domain.ImportParser
import com.mylearn.tracker.domain.ImportStats
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.NoteFormat
import com.mylearn.tracker.domain.ParsedSheet
import com.mylearn.tracker.domain.PlanNames
import com.mylearn.tracker.domain.SheetData
import com.mylearn.tracker.domain.Text
import com.mylearn.tracker.domain.TreeNode
import com.mylearn.tracker.domain.Trees

data class DuplicateInfo(val planId: Long, val planName: String, val importedAt: String)

data class ImportPreview(
    val fileName: String,
    val sheets: List<String>,
    val sheet: String,
    val headerRow: Int,
    val columns: List<ImportColumn>,
    val tree: List<ImportNode>,
    val stats: ImportStats,
    val errors: List<ImportIssue>,
    val warnings: List<ImportIssue>,
    val duplicateOf: DuplicateInfo?,
    val canImport: Boolean
)

data class ImportedPlan(val planId: Long, val planName: String, val sheet: String, val itemsCreated: Int)

sealed interface ImportTarget {
    data class New(val name: String) : ImportTarget

    data class Existing(val planId: Long) : ImportTarget

    data object AllSheets : ImportTarget
}

/**
 * Spreadsheet import preview and confirm (mobile/src/data/importer.ts, backend ImportService). Import is
 * append-only: it never changes or deletes existing items. Confirm re-parses the same sheets with the same options,
 * so it creates exactly what was previewed. New rows go through the sync triggers.
 */
object Importer {
    private class Checked(val parsed: ParsedSheet, val hash: String)

    fun pickSheet(sheets: List<SheetData>, name: String?): SheetData {
        if (sheets.isEmpty()) throw RuleError("The file contains no sheets")
        if (!name.isNullOrEmpty()) return sheets.firstOrNull { it.name == name } ?: throw RuleError("Sheet '$name' not found")
        return sheets.firstOrNull { !ImportParser.isBlankSheet(it) } ?: sheets[0]
    }

    fun preview(db: Db, fileName: String, sheets: List<SheetData>, options: ImportOptions): ImportPreview {
        val c = check(db, ImportParser.parseSheet(pickSheet(sheets, options.sheet), options))
        val p = c.parsed
        return ImportPreview(
            fileName, sheets.map { it.name }, p.sheetName, p.headerRow, p.columns, p.roots, p.stats, p.errors, p.warnings,
            duplicate(db, c.hash), p.errors.isEmpty()
        )
    }

    /** All or nothing: one transaction. */
    fun confirm(
        db: Db,
        fileName: String,
        sheets: List<SheetData>,
        options: ImportOptions,
        target: ImportTarget,
        allowDuplicate: Boolean
    ): List<ImportedPlan> {
        val work = mutableListOf<Checked>()
        if (target == ImportTarget.AllSheets) {
            val problems = mutableListOf<String>()
            for (sheet in sheets) {
                if (ImportParser.isBlankSheet(sheet)) continue
                val c = check(db, ImportParser.parseSheet(sheet, ImportOptions()))
                if (c.parsed.errors.isNotEmpty()) problems += "'${sheet.name}': ${c.parsed.errors[0].message}" else work += c
            }
            if (problems.isNotEmpty()) throw RuleError("Some sheets can't be imported. ${problems.joinToString("; ")}")
        } else {
            work += check(db, ImportParser.parseSheet(pickSheet(sheets, options.sheet), options))
        }
        return db.transaction {
            work.map { c ->
                validate(db, c, allowDuplicate)
                val planId = when (target) {
                    is ImportTarget.Existing -> {
                        db.first("SELECT 1 FROM learning_plan WHERE id = ?", listOf(target.planId))
                            ?: throw RuleError("The plan no longer exists")
                        target.planId
                    }

                    else -> {
                        val name = (target as? ImportTarget.New)?.name?.trim()?.ifEmpty { null } ?: PlanNames.tidy(c.parsed.sheetName)
                        Structure.createPlan(db, PlanInput(name))
                    }
                }
                persist(db, planId, c, fileName)
            }
        }
    }

    /** Ids from an earlier export that already exist mean "this is an edited export": refuse, as the desktop does. */
    private fun check(db: Db, sheet: ParsedSheet): Checked {
        var parsed = sheet
        val ids = ImportParser.collectIds(parsed.roots).toList()
        if (ids.isNotEmpty()) {
            val existing = ids.chunked(500).sumOf { chunk ->
                db.first(
                    "SELECT COUNT(*) AS n FROM learning_item WHERE external_id IN (${chunk.joinToString(",") {
                        "?"
                    }})",
                    chunk
                )?.int("n")
                    ?: 0
            }
            if (existing > 0) {
                parsed = parsed.copy(
                    errors = parsed.errors + ImportIssue(
                        0,
                        "$existing row(s) have ids of items that already exist (this looks like an edited export). " +
                            "Import only adds new content and never overwrites. To import them as copies, clear the id column."
                    )
                )
            }
        }
        return Checked(parsed, if (parsed.hashInput.isNotEmpty()) Codec.sha256Hex(parsed.hashInput) else "")
    }

    private fun duplicate(db: Db, hash: String): DuplicateInfo? {
        if (hash.isEmpty()) return null
        return db.first(
            """SELECT b.plan_id, p.name, b.imported_at FROM import_batch b JOIN learning_plan p ON p.id = b.plan_id
               WHERE b.content_sha256 = ? ORDER BY b.id LIMIT 1""",
            listOf(hash)
        )?.let { DuplicateInfo(it.long("plan_id"), it.string("name"), it.string("imported_at")) }
    }

    private fun validate(db: Db, c: Checked, allowDuplicate: Boolean) {
        val p = c.parsed
        if (p.errors.isNotEmpty()) {
            throw RuleError("'${p.sheetName}' has ${p.errors.size} error(s); fix them and preview again. First: ${p.errors[0].message}")
        }
        val dup = duplicate(db, c.hash)
        if (dup != null && !allowDuplicate) {
            throw RuleError(
                "'${p.sheetName}' was already imported into '${dup.planName}' on ${dup.importedAt.take(16).replace('T', ' ')}. " +
                    "Tick \"Import it again anyway\" to add it a second time."
            )
        }
    }

    private const val UUID_SQL = """lower(hex(randomblob(4)) || '-' || hex(randomblob(2)) || '-4' || substr(hex(randomblob(2)), 2) || '-' ||
        substr('89ab', 1 + (abs(random()) % 4), 1) || substr(hex(randomblob(2)), 2) || '-' || hex(randomblob(6)))"""

    private fun persist(db: Db, planId: Long, c: Checked, fileName: String): ImportedPlan {
        val now = Dates.nowIso()
        val offset =
            db.first("SELECT COUNT(*) AS n FROM learning_item WHERE plan_id = ? AND parent_id IS NULL", listOf(planId))?.int("n") ?: 0
        var count = 0
        fun save(node: ImportNode, parentId: Long?, order: Int) {
            val done = node.completed && node.type == ItemType.TOPIC && node.children.isEmpty()
            val id = db.run(
                """INSERT INTO learning_item (external_id, plan_id, parent_id, item_type, name, description, priority, is_completed,
                                              completed_at, display_order, version, created_at, updated_at)
                   VALUES ($UUID_SQL, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, ?)""",
                listOf(
                    planId, parentId, (node.type ?: ItemType.TOPIC).name,
                    node.name.take(
                        300
                    ),
                    node.description?.take(4000), node.priority?.name,
                    if (done) 1 else 0, if (done) now else null, order, now, now
                )
            ).lastInsertRowId
            node.note?.let { Notes.save(db, id, it, node.noteFormat ?: NoteFormat.MARKDOWN) }
            node.quiz?.let { Quizzes.save(db, id, com.mylearn.tracker.domain.Quiz.parse(it)) }
            count++
            node.children.forEachIndexed { i, child -> save(child, id, i) }
        }
        c.parsed.roots.forEachIndexed { i, n -> save(n, null, offset + i) }
        db.run(
            "INSERT INTO import_batch (plan_id, file_name, sheet_name, content_sha256, item_count, imported_at) VALUES (?, ?, ?, ?, ?, ?)",
            listOf(planId, fileName, c.parsed.sheetName, c.hash, count, now)
        )
        Items.touchPlan(db, planId)
        val name = db.first("SELECT name FROM learning_plan WHERE id = ?", listOf(planId))?.string("name") ?: ""
        return ImportedPlan(planId, name, c.parsed.sheetName, count)
    }
}

/**
 * A plan as CSV in the desktop's own export format (mobile/src/data/exportCsv.ts, backend ExportService): one row
 * per item in tree order with the stable id, level and note. UTF-8 with a BOM so Excel reads non-Latin text.
 */
object CsvExport {
    val HEADER = listOf("id", "level", "type", "name", "description", "priority", "completed", "version", "note_format", "note")
    private val NEEDS_QUOTES = Regex("[\",\\r\\n]")
    private val EDGE_SPACE = Regex("^${Text.JS_SPACE}|${Text.JS_SPACE}$")
    private val NOT_WORD = Regex("[^\\p{L}\\p{M}\\p{N}]+")

    /** RFC 4180 field: quoted when it holds a comma, quote, line break, or leading/trailing space. */
    fun field(v: Any): String {
        val s = v.toString()
        return if (NEEDS_QUOTES.containsMatchIn(s) || EDGE_SPACE.containsMatchIn(s)) "\"" + s.replace("\"", "\"\"") + "\"" else s
    }

    fun toCsv(rows: List<List<Any>>): String = "" + rows.joinToString("\r\n") { r -> r.joinToString(",") { field(it) } } + "\r\n"

    /** "Core Java 2026" becomes "core-java-2026" (ExportService.slug). */
    fun slug(name: String): String = name.lowercase().replace(NOT_WORD, "-").removePrefix("-").removeSuffix("-").ifEmpty { "export" }

    data class Export(val fileName: String, val content: String)

    fun plan(db: Db, planId: Long): Export {
        val name =
            db.first("SELECT name FROM learning_plan WHERE id = ?", listOf(planId))?.string("name")
                ?: throw RuleError("This plan no longer exists")
        val notes = db.all(
            "SELECT n.item_id, n.content, n.format FROM item_note n JOIN learning_item i ON i.id = n.item_id WHERE i.plan_id = ?",
            listOf(planId)
        )
            .associateBy { it.long("item_id") }
        val rows = mutableListOf<List<Any>>(HEADER)
        fun write(node: TreeNode, level: Int) {
            val note = notes[node.id]
            rows += listOf(
                node.externalId, level, node.type.name, node.name, node.description ?: "", node.priority?.name ?: "",
                if (node.checkable) (if (node.completed) "TRUE" else "FALSE") else "", node.version,
                note?.stringOrNull("format") ?: "", note?.stringOrNull("content") ?: ""
            )
            node.children.forEach { write(it, level + 1) }
        }
        Trees.build(Items.planItems(db, planId)).forEach { write(it, 1) }
        return Export("${slug(name)}.csv", toCsv(rows))
    }
}
