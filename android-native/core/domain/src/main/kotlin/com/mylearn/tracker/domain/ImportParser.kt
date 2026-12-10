package com.mylearn.tracker.domain

import java.text.NumberFormat
import java.util.Locale

/**
 * Spreadsheet rows -> item hierarchy (mobile/src/domain/importParser.ts, port of backend
 * importer/ImportParser): same layouts, same column aliases, same messages. Pure: no database.
 *
 * Two layouts are understood:
 * 1. Outline by column (Phase | Topic | Subtopic): a row's level is its leftmost filled level column;
 *    repeated parent names in a denormalised sheet reuse the existing parent.
 * 2. Numeric level (this app's export: id | level | type | name | ...).
 * Items with children become MODULEs, items without become TOPICs, unless a type column says otherwise.
 * Ticks on anything but a leaf topic are dropped, with a warning.
 */
enum class ColumnRole { LEVEL, DEPTH, TYPE, ID, DESCRIPTION, PRIORITY, COMPLETED, NOTE, NOTE_FORMAT, QUIZ, IGNORE }

/** One sheet as plain-text cells. A CSV file is a single sheet. */
data class SheetData(val name: String, val rows: List<List<String?>>)

data class ImportOptions(
    /** sheet name (XLSX); null = first sheet with data */
    val sheet: String? = null,
    /** 1-based header row; null = detect */
    val headerRow: Int? = null,
    /** one role per column; null = detect */
    val columnRoles: List<ColumnRole>? = null
)

data class ImportColumn(val index: Int, val header: String, val role: ColumnRole)

/** [row] is the 1-based sheet row (0 = the whole sheet). */
data class ImportIssue(val row: Int, val message: String)

data class ImportStats(
    var modules: Int = 0,
    var topics: Int = 0,
    var leafTopics: Int = 0,
    var completed: Int = 0,
    var notes: Int = 0,
    var quizzes: Int = 0
)

class ImportNode(
    val row: Int,
    val name: String,
    var type: ItemType? = null,
    var description: String? = null,
    var priority: Priority? = null,
    var completed: Boolean = false,
    var externalId: String? = null,
    var note: String? = null,
    var noteFormat: NoteFormat? = null,
    /** the memory test (MCQs) as written in the cell; see [Quiz] */
    var quiz: String? = null,
    val children: MutableList<ImportNode> = mutableListOf()
) {
    override fun toString() = "ImportNode($row, $name, $type, children=${children.size})"
}

data class ParsedSheet(
    val sheetName: String,
    val headerRow: Int,
    val columns: List<ImportColumn>,
    val roots: List<ImportNode>,
    val errors: List<ImportIssue>,
    val warnings: List<ImportIssue>,
    val stats: ImportStats,
    /** text whose SHA-256 identifies the content (duplicate-import check); "" when nothing parsed */
    val hashInput: String
)

object ImportParser {
    private const val HEADER_SCAN_ROWS = 10

    /** Same limit as saving a note in the app. */
    const val MAX_NOTE_LENGTH = 500_000

    private val BULLETS = Regex("^(?:[■□▪▫●○•◦‣►▶·][ \\t\\n\\x0B\\f\\r]*|[-–—*][ \\t\\n\\x0B\\f\\r]+)+")
    private val UUID = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
    private val HTML_START = Regex("^${Text.JS_SPACE}*<(p|h[1-6]|ul|ol|blockquote|pre|div|table|hr|img)\\b", RegexOption.IGNORE_CASE)
    private val TRAILING_COLON = Regex(":$")
    private val ZEROS = Regex("\\.0+$")
    private val INTEGER = Regex("^[+-]?\\d+$")

    private val ALIASES: Map<String, ColumnRole> = buildMap {
        val levelNames = listOf(
            "phase", "module", "section", "chapter", "part", "unit", "topic",
            "subtopic", "sub-topic", "sub topic", "name", "title", "item", "lesson", "video"
        )
        for (n in levelNames) put(n, ColumnRole.LEVEL)
        put("level", ColumnRole.DEPTH)
        put("depth", ColumnRole.DEPTH)
        put("type", ColumnRole.TYPE)
        put("item type", ColumnRole.TYPE)
        put("id", ColumnRole.ID)
        put("external id", ColumnRole.ID)
        for (n in listOf("what to learn", "description", "details", "notes", "note", "summary")) put(n, ColumnRole.DESCRIPTION)
        put("priority", ColumnRole.PRIORITY)
        put("importance", ColumnRole.PRIORITY)
        for (n in listOf("completed", "complete", "done", "status", "finished", "checked", "✓", "✔")) put(n, ColumnRole.COMPLETED)
        for (n in listOf("code", "serial", "#", "no", "no.", "sl", "s/n", "sn", "version")) put(n, ColumnRole.IGNORE)
        put("note_format", ColumnRole.NOTE_FORMAT)
        put("note format", ColumnRole.NOTE_FORMAT)
        for (n in listOf("quiz", "mcq", "mcqs", "test", "memory test", "questions")) put(n, ColumnRole.QUIZ)
        for (n in listOf(
            "note_content",
            "note content",
            "note body",
            "content",
            "contents",
            "study content",
            "markdown"
        )) {
            put(n, ColumnRole.NOTE)
        }
    }

    /** "Note"/"Notes" mean the item's note when the sheet also has a real description column. */
    private val NOTE_HEADERS = setOf("note", "notes")

    /** Roles of which only the first matching column is used. */
    private val SINGLE = setOf(
        ColumnRole.DEPTH,
        ColumnRole.TYPE,
        ColumnRole.ID,
        ColumnRole.DESCRIPTION,
        ColumnRole.PRIORITY,
        ColumnRole.COMPLETED,
        ColumnRole.NOTE,
        ColumnRole.NOTE_FORMAT,
        ColumnRole.QUIZ
    )

    private fun alias(n: String): ColumnRole? = ALIASES[n]

    fun cell(sheet: SheetData, row: Int, col: Int): String {
        val r = sheet.rows.getOrNull(row) ?: return ""
        return if (col < r.size) r[col] ?: "" else ""
    }

    fun columnCount(sheet: SheetData): Int = sheet.rows.maxOfOrNull { it.size } ?: 0

    fun isBlankSheet(sheet: SheetData): Boolean = sheet.rows.all { r -> r.all { Text.javaIsBlank(it ?: "") } }

    fun parseSheet(sheet: SheetData, options: ImportOptions = ImportOptions()): ParsedSheet = SheetParser(sheet, options).parse()

    private class SheetParser(val sheet: SheetData, val options: ImportOptions) {
        val errors = mutableListOf<ImportIssue>()
        val warnings = mutableListOf<ImportIssue>()
        val roots = mutableListOf<ImportNode>()
        val parentOf = HashMap<ImportNode, ImportNode?>()
        val levelOf = HashMap<ImportNode, Int>()
        var columns: List<ImportColumn> = emptyList()
        var header = -1

        fun result(stats: ImportStats, hashInput: String) =
            ParsedSheet(sheet.name, header + 1, columns, roots, errors, warnings, stats, hashInput)

        fun parse(): ParsedSheet {
            val headerOpt = options.headerRow
            header = if (headerOpt != null) headerOpt - 1 else detectHeader()
            if (header < 0 || header >= sheet.rows.size) {
                errors += ImportIssue(
                    0,
                    if (headerOpt != null) {
                        "Header row $headerOpt does not exist"
                    } else {
                        "No header row found in the first $HEADER_SCAN_ROWS rows. Expected column names such as Name, Phase, Topic, Subtopic, Description, Priority, Completed."
                    }
                )
                return result(ImportStats(), "")
            }
            columns = options.columnRoles?.let(::overriddenColumns) ?: detectColumns()
            val levelCols = indexesOf(ColumnRole.LEVEL)
            if (levelCols.isEmpty()) {
                errors += ImportIssue(header + 1, "No name column. Mark at least one column as LEVEL (e.g. Name, Phase or Topic).")
                return result(ImportStats(), "")
            }
            val depthCol = first(ColumnRole.DEPTH)
            val stack = mutableListOf<ImportNode?>()
            for (r in header + 1 until sheet.rows.size) {
                if (isBlankRow(r)) continue
                if (depthCol != null) parseDepthRow(r, depthCol, levelCols[0], stack) else parseOutlineRow(r, levelCols, stack)
            }
            if (roots.isEmpty() && errors.isEmpty()) errors += ImportIssue(0, "No items found below the header row.")
            val stats = ImportStats()
            val hash = StringBuilder()
            for (root in roots) finish(root, 0, stats, hash)
            return result(stats, if (roots.isNotEmpty()) hash.toString() else "")
        }

        // --- header & columns ----------------------------------------------------------------

        fun detectHeader(): Int {
            val limit = minOf(HEADER_SCAN_ROWS, sheet.rows.size)
            for (minMatches in 2 downTo 1) {
                for (r in 0 until limit) {
                    val matches = sheet.rows[r].count { alias(normalize(it)) != null }
                    if (matches >= minMatches) return r
                }
            }
            return -1
        }

        fun detectColumns(): List<ImportColumn> {
            val out = mutableListOf<ImportColumn>()
            val used = mutableSetOf<ColumnRole>()
            val count = columnCount(sheet)
            var realDescription = false
            for (c in 0 until count) {
                val n = normalize(cell(sheet, header, c))
                realDescription = realDescription || (alias(n) == ColumnRole.DESCRIPTION && n !in NOTE_HEADERS)
            }
            for (c in 0 until count) {
                val headerText = cell(sheet, header, c)
                val n = normalize(headerText)
                var role = alias(n)
                if (realDescription && n in NOTE_HEADERS) role = ColumnRole.NOTE
                if (role ==
                    null
                ) {
                    role = if (ColumnRole.COMPLETED !in used && isBooleanColumn(c)) ColumnRole.COMPLETED else ColumnRole.IGNORE
                }
                if (role in SINGLE) {
                    if (role in used) role = ColumnRole.IGNORE else used += role
                }
                out += ImportColumn(c, headerText, role)
            }
            return out
        }

        fun overriddenColumns(roles: List<ColumnRole>): List<ImportColumn> {
            val out = mutableListOf<ImportColumn>()
            val used = mutableSetOf<ColumnRole>()
            for (c in 0 until columnCount(sheet)) {
                var role = roles.getOrNull(c) ?: ColumnRole.IGNORE
                if (role in SINGLE) {
                    if (role in used) {
                        warnings += ImportIssue(header + 1, "Only one $role column is used; column ${c + 1} ignored")
                        role = ColumnRole.IGNORE
                    } else {
                        used += role
                    }
                }
                out += ImportColumn(c, cell(sheet, header, c), role)
            }
            return out
        }

        fun isBooleanColumn(c: Int): Boolean {
            var values = 0
            var booleans = 0
            for (r in header + 1 until sheet.rows.size) {
                val v = cell(sheet, r, c)
                if (!Text.javaIsBlank(v)) {
                    values++
                    if (parseBoolean(v) != null) booleans++
                }
            }
            return values > 0 && booleans >= values * 0.8
        }

        // --- rows ------------------------------------------------------------------------------

        fun parseOutlineRow(r: Int, cols: List<Int>, stk: MutableList<ImportNode?>) {
            val names = cols.map { cleanName(cell(sheet, r, it)) }
            val filled = names.indices.filter { names[it].isNotEmpty() }
            if (filled.isEmpty()) {
                reportNameless(r)
                return
            }
            var deepest: ImportNode? = null
            for (k in filled.indices) {
                val level = filled[k]
                val last = k == filled.size - 1
                val parent = nearestAbove(stk, level)
                val existing = if (level < stk.size) stk[level] else null
                if (!last && existing != null && existing.name == names[level] && parentOf[existing] == parent) {
                    deepest = existing // repeated parent name in a denormalised sheet
                    continue
                }
                if (k == 0) warnAboutGaps(r, level, parent, names[level])
                deepest = add(r, names[level], parent, level, stk)
            }
            applyDetails(r, deepest!!)
        }

        fun parseDepthRow(r: Int, depthCol: Int, nameCol: Int, stk: MutableList<ImportNode?>) {
            val name = cleanName(cell(sheet, r, nameCol))
            if (name.isEmpty()) {
                reportNameless(r)
                return
            }
            val rawDepth = Text.javaStrip(cell(sheet, r, depthCol))
            val digits = rawDepth.replace(ZEROS, "")
            // parseInt of a huge number is still a number in JS; Int is plenty for a nesting level
            val level = if (INTEGER.matches(digits)) (digits.toIntOrNull()?.minus(1) ?: Int.MAX_VALUE) else -1
            if (level < 0 || level == Int.MAX_VALUE) {
                errors += ImportIssue(r + 1, "Level '$rawDepth' is not a whole number of 1 or more")
                return
            }
            val parent = nearestAbove(stk, level)
            warnAboutGaps(r, level, parent, name)
            applyDetails(r, add(r, name, parent, level, stk))
        }

        fun add(r: Int, name: String, parent: ImportNode?, level: Int, stk: MutableList<ImportNode?>): ImportNode {
            val node = ImportNode(row = r + 1, name = name)
            (parent?.children ?: roots).add(node)
            parentOf[node] = parent
            levelOf[node] = level
            while (stk.size <= level) stk.add(null)
            stk[level] = node
            for (i in level + 1 until stk.size) stk[i] = null
            return node
        }

        fun warnAboutGaps(r: Int, level: Int, parent: ImportNode?, name: String) {
            val parentLevel = if (parent == null) -1 else levelOf.getValue(parent)
            if (level > parentLevel + 1) {
                warnings += ImportIssue(
                    r + 1,
                    if (parent ==
                        null
                    ) {
                        "'$name' has no parent row above it; added at the top level"
                    } else {
                        "'$name' skips a level; added under '${parent.name}'"
                    }
                )
            }
        }

        fun reportNameless(r: Int) {
            val hasDetails = columns
                .filter { it.role == ColumnRole.DESCRIPTION || it.role == ColumnRole.PRIORITY || it.role == ColumnRole.NOTE }
                .any { !Text.javaIsBlank(cell(sheet, r, it.index)) }
            if (hasDetails) errors += ImportIssue(r + 1, "Row has a description or priority but no name")
        }

        fun applyDetails(r: Int, node: ImportNode) {
            var description = text(r, ColumnRole.DESCRIPTION)
            if (description != null && isHeaderLabel(description)) {
                warnings += ImportIssue(r + 1, "Description '$description' looks like a column header; ignored")
                description = null
            }
            node.description = description

            text(r, ColumnRole.PRIORITY)?.let { priority ->
                node.priority = parsePriority(priority)
                if (node.priority == null) warnings += ImportIssue(r + 1, "Unknown priority '$priority' ignored (use Must, Should or Nice)")
            }
            text(r, ColumnRole.COMPLETED)?.let { completed ->
                val value = parseBoolean(completed)
                if (value == null) {
                    warnings += ImportIssue(r + 1, "Completion value '$completed' not understood; treated as not completed")
                } else {
                    node.completed = value
                }
            }
            text(r, ColumnRole.TYPE)?.let { type ->
                node.type = parseType(type)
                if (node.type == null) warnings += ImportIssue(r + 1, "Unknown type '$type'; detected from structure instead")
            }
            applyNote(r, node)
            applyQuiz(r, node)
            text(r, ColumnRole.ID)?.let { id ->
                if (UUID.matches(id)) {
                    node.externalId = id.lowercase()
                } else {
                    warnings += ImportIssue(r + 1, "Id '$id' is not a valid id; ignored")
                }
            }
        }

        fun applyNote(r: Int, node: ImportNode) {
            val col = first(ColumnRole.NOTE) ?: return
            val note = cell(sheet, r, col).replace("\r\n", "\n").replace("\r", "\n")
            if (Text.javaIsBlank(note)) return
            if (note.length > MAX_NOTE_LENGTH) {
                val limit = NumberFormat.getIntegerInstance(Locale.US).format(MAX_NOTE_LENGTH)
                warnings += ImportIssue(r + 1, "The note of '${node.name}' is longer than $limit characters; skipped")
                return
            }
            val format = text(r, ColumnRole.NOTE_FORMAT)
            val parsed = format?.let(::parseNoteFormat)
            if (format != null &&
                parsed == null
            ) {
                warnings += ImportIssue(r + 1, "Unknown note format '$format'; detected from the content instead")
            }
            node.note = note
            node.noteFormat = parsed ?: guessNoteFormat(note)
        }

        fun applyQuiz(r: Int, node: ImportNode) {
            val col = first(ColumnRole.QUIZ) ?: return
            val raw = cell(sheet, r, col).replace("\r\n", "\n").replace("\r", "\n")
            if (Text.javaIsBlank(raw)) return
            if (Quiz.parse(raw).isEmpty()) {
                warnings += ImportIssue(r + 1, "The test of '${node.name}' has no complete question (Q:, options A) B), Answer:); skipped")
                return
            }
            node.quiz = raw
        }

        // --- post-processing -----------------------------------------------------------------

        fun finish(node: ImportNode, depth: Int, s: ImportStats, h: StringBuilder) {
            val leaf = node.children.isEmpty()
            if (node.type == null) node.type = if (leaf) ItemType.TOPIC else ItemType.MODULE
            val checkable = leaf && node.type == ItemType.TOPIC
            if (node.completed && !checkable) {
                warnings += ImportIssue(
                    node.row,
                    "'${node.name}' ${if (leaf) "is a module" else "has sub-items"}, so its tick is ignored; its progress is calculated from its contents"
                )
                node.completed = false
            }
            if (node.type == ItemType.MODULE) s.modules++ else s.topics++
            if (checkable) {
                s.leafTopics++
                if (node.completed) s.completed++
            }
            if (node.note != null) s.notes++
            if (node.quiz != null) s.quizzes++
            h.append("$depth|${node.type}|${node.name}|${node.description}|${node.priority}|${node.completed}")
            if (node.note != null) h.append("|${node.noteFormat}|${node.note}")
            if (node.quiz != null) h.append("|quiz|${node.quiz}")
            h.append('\n')
            for (child in node.children) finish(child, depth + 1, s, h)
        }

        // --- helpers ---------------------------------------------------------------------------

        fun nearestAbove(stk: List<ImportNode?>, level: Int): ImportNode? {
            for (l in minOf(level, stk.size) - 1 downTo 0) stk[l]?.let { return it }
            return null
        }

        fun isBlankRow(r: Int): Boolean = sheet.rows[r].all { it == null || Text.javaIsBlank(it) }

        fun text(r: Int, role: ColumnRole): String? {
            val col = first(role) ?: return null
            return Text.javaStrip(cell(sheet, r, col)).ifEmpty { null }
        }

        fun first(role: ColumnRole): Int? = columns.firstOrNull { it.role == role }?.index

        fun indexesOf(role: ColumnRole): List<Int> = columns.filter { it.role == role }.map { it.index }

        fun isHeaderLabel(value: String): Boolean {
            val n = normalize(value)
            return alias(n) == ColumnRole.DESCRIPTION || columns.any { normalize(it.header) == n }
        }
    }

    // --- value parsing ---------------------------------------------------------------------------

    fun normalize(s: String?): String =
        if (s == null) "" else Text.collapseJavaSpaces(Text.javaStrip(s).lowercase()).replace(TRAILING_COLON, "")

    fun cleanName(s: String?): String = if (s == null) "" else Text.javaStrip(Text.javaStrip(s).replace(BULLETS, ""))

    fun parseBoolean(s: String): Boolean? = when (normalize(s)) {
        "true", "yes", "y", "1", "x", "✓", "✔", "✅", "done", "completed", "complete" -> true
        "false", "no", "n", "0", "", "pending", "todo", "to do", "not done" -> false
        else -> null
    }

    fun parsePriority(s: String): Priority? = when (normalize(s)) {
        "must", "must have", "must-have", "high" -> Priority.MUST
        "should", "should have", "should-have", "medium" -> Priority.SHOULD
        "nice", "nice to have", "nice-to-have", "could", "low" -> Priority.NICE
        else -> null
    }

    fun parseType(s: String): ItemType? = when (normalize(s)) {
        "module", "phase", "section", "chapter" -> ItemType.MODULE
        "topic", "subtopic", "sub-topic", "lesson" -> ItemType.TOPIC
        else -> null
    }

    fun parseNoteFormat(s: String): NoteFormat? = when (normalize(s)) {
        "markdown", "md" -> NoteFormat.MARKDOWN
        "html", "rich text", "rich-text", "richtext" -> NoteFormat.HTML
        else -> null
    }

    /** Rich-text notes start with an HTML block element; anything else is Markdown. */
    fun guessNoteFormat(note: String): NoteFormat = if (HTML_START.containsMatchIn(note)) NoteFormat.HTML else NoteFormat.MARKDOWN

    /** Every UUID found in an `id` column (an edited export), for the "already exists" check. */
    fun collectIds(nodes: List<ImportNode>, into: MutableSet<String> = mutableSetOf()): MutableSet<String> {
        for (n in nodes) {
            n.externalId?.let { into += it }
            collectIds(n.children, into)
        }
        return into
    }
}
