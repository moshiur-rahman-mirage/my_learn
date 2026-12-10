package com.mylearn.tracker.domain

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.util.zip.ZipInputStream

class SpreadsheetError(message: String) : Exception(message)

/**
 * Uploaded CSV / XLSX bytes -> plain-text sheets (mobile/src/domain/spreadsheet.ts, port of backend
 * importer/SpreadsheetReader): CSV is UTF-8 (or Windows-1252 when not valid UTF-8), with a comma, semicolon
 * or tab delimiter; XLSX cells use their stored values (formulas are never evaluated).
 */
object Spreadsheet {
    /** One part of a workbook may not unpack to more than this (a crafted file could otherwise exhaust memory). */
    private const val MAX_XLSX_PART_BYTES = 64L * 1024 * 1024

    fun read(fileName: String, bytes: ByteArray): List<SheetData> {
        val lower = fileName.lowercase()
        try {
            if (lower.endsWith(".xlsx")) return readXlsx(bytes)
            if (lower.endsWith(".md") || lower.endsWith(".markdown")) {
                return listOf(readCsvText(baseName(fileName), MarkdownPlan.toCsv(decode(bytes))))
            }
            if (lower.endsWith(".csv") || lower.endsWith(".txt")) return listOf(readCsvText(baseName(fileName), decode(bytes)))
        } catch (e: Exception) {
            throw SpreadsheetError("Could not read '$fileName': ${e.message ?: e.toString()}")
        }
        throw SpreadsheetError("Unsupported file type. Choose a .csv or .xlsx file.")
    }

    /** Pasted text is read exactly like an uploaded CSV. */
    fun readCsvText(name: String, text: String): SheetData {
        val t = if (text.startsWith("\uFEFF")) text.substring(1) else text // UTF-8 BOM written by Excel
        return SheetData(name, parseCsv(t, guessDelimiter(t)))
    }

    // --- CSV ---------------------------------------------------------------------------------------

    /** Java String.trim(): drops chars <= U+0020 at both ends (what Commons CSV's trim does). */
    private fun javaTrim(s: String): String {
        var start = 0
        var end = s.length
        while (start < end && s[start] <= ' ') start++
        while (end > start && s[end - 1] <= ' ') end--
        return s.substring(start, end)
    }

    /**
     * RFC 4180 as Commons CSV's DEFAULT format reads it: a quote starts a quoted value only at the start of a
     * value, "" inside quotes is one quote, CR, LF and CRLF end a record, empty lines are kept (as one empty
     * value) and values are trimmed.
     */
    fun parseCsv(text: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var started = false // the current record has content (so EOF ends it)
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
                i++
                continue
            }
            if (ch == '"' && javaTrim(field.toString()) == "") {
                inQuotes = true
                field.clear()
                started = true
            } else if (ch == delimiter) {
                row += javaTrim(field.toString())
                field.clear()
                started = true
            } else if (ch == '\r' || ch == '\n') {
                row += javaTrim(field.toString())
                rows += row
                row = mutableListOf()
                field.clear()
                started = false
                if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
            } else {
                field.append(ch)
                started = true
            }
            i++
        }
        if (inQuotes) throw SpreadsheetError("A quoted value is never closed (a stray \" in the file). Fix or remove it and try again.")
        if (started || field.isNotEmpty()) {
            row += javaTrim(field.toString())
            rows += row
        }
        return rows
    }

    private val LINE_BREAK = Regex("\r\n|\r|\n")

    /** Comma, semicolon (European Excel) or tab, whichever is most frequent in the first non-blank line. */
    fun guessDelimiter(text: String): Char {
        // JS String#trim removes Unicode white space
        val firstLine = text.split(LINE_BREAK).firstOrNull { it.replace(Regex("^${Text.JS_SPACE}+|${Text.JS_SPACE}+$"), "") != "" } ?: ""
        fun count(c: Char) = firstLine.count { it == c }
        var best = ','
        var bestCount = count(',')
        for (candidate in listOf(';', '\t')) {
            val n = count(candidate)
            if (n > bestCount) {
                best = candidate
                bestCount = n
            }
        }
        return best
    }

    /** UTF-8 if valid, otherwise Windows-1252 (what older Excel versions write). */
    fun decode(bytes: ByteArray): String = decodeUtf8Strict(bytes) ?: decodeWindows1252(bytes)

    private fun decodeUtf8Strict(b: ByteArray): String? {
        val out = StringBuilder(b.size)
        var i = 0
        while (i < b.size) {
            val c = b[i].toInt() and 0xff
            var cp: Int
            val need: Int
            when {
                c < 0x80 -> {
                    cp = c
                    need = 0
                }

                c in 0xc2..0xdf -> {
                    cp = c and 0x1f
                    need = 1
                }

                c in 0xe0..0xef -> {
                    cp = c and 0x0f
                    need = 2
                }

                c in 0xf0..0xf4 -> {
                    cp = c and 0x07
                    need = 3
                }

                else -> return null
            }
            for (k in 1..need) {
                if (i + k >= b.size) return null
                val n = b[i + k].toInt() and 0xff
                if (n and 0xc0 != 0x80) return null
                cp = (cp shl 6) or (n and 0x3f)
            }
            if ((need == 2 && (cp < 0x800 || cp in 0xd800..0xdfff)) || (need == 3 && (cp < 0x10000 || cp > 0x10ffff))) return null
            out.appendCodePoint(cp)
            i += need + 1
        }
        return out.toString()
    }

    private val CP1252 = mapOf(
        0x80 to 0x20ac, 0x82 to 0x201a, 0x83 to 0x0192, 0x84 to 0x201e, 0x85 to 0x2026, 0x86 to 0x2020, 0x87 to 0x2021, 0x88 to 0x02c6,
        0x89 to 0x2030, 0x8a to 0x0160, 0x8b to 0x2039, 0x8c to 0x0152, 0x8e to 0x017d, 0x91 to 0x2018, 0x92 to 0x2019, 0x93 to 0x201c,
        0x94 to 0x201d, 0x95 to 0x2022, 0x96 to 0x2013, 0x97 to 0x2014, 0x98 to 0x02dc, 0x99 to 0x2122, 0x9a to 0x0161, 0x9b to 0x203a,
        0x9c to 0x0153, 0x9e to 0x017e, 0x9f to 0x0178
    )

    private fun decodeWindows1252(b: ByteArray): String {
        val out = StringBuilder(b.size)
        for (x in b) {
            val v = x.toInt() and 0xff
            out.append((CP1252[v] ?: v).toChar())
        }
        return out.toString()
    }

    private fun baseName(fileName: String): String {
        val name = fileName.replace(Regex(".*[/\\\\]"), "")
        val dot = name.lastIndexOf('.')
        return if (dot > 0) name.substring(0, dot) else name
    }

    // --- XLSX --------------------------------------------------------------------------------------

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> {
        val files = HashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                val name = e.name
                if (e.isDirectory || !((name.startsWith("xl/") && name.endsWith(".xml")) || name.endsWith(".rels"))) continue
                val out = ByteArrayOutputStream()
                val buf = ByteArray(64 * 1024)
                var total = 0L
                var tooBig = false
                while (true) {
                    val n = zip.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > MAX_XLSX_PART_BYTES) {
                        tooBig = true // skipped, like fflate's filter on originalSize
                        break
                    }
                    out.write(buf, 0, n)
                }
                if (!tooBig) files[name] = out.toByteArray()
            }
        }
        if (files.isEmpty() && !looksLikeZip(bytes)) throw IllegalArgumentException("invalid zip data")
        return files
    }

    private fun looksLikeZip(b: ByteArray) = b.size >= 4 && b[0] == 'P'.code.toByte() && b[1] == 'K'.code.toByte()

    private val RELATIONSHIP = Regex("<Relationship\\b([^>]*)/?>")
    private val SI = Regex("<si\\b[^>]*>([\\s\\S]*?)</si>|<si\\b[^>]*/>")
    private val SHEET = Regex("<sheet\\b([^>]*)/?>")
    private val ROW = Regex("<row\\b([^>]*?)(?:/>|>([\\s\\S]*?)</row>)")
    private val CELL = Regex("<c\\b([^>]*?)(?:/>|>([\\s\\S]*?)</c>)")
    private val VALUE = Regex("<v\\b[^>]*>([\\s\\S]*?)</v>")
    private val INLINE = Regex("<is\\b[^>]*>([\\s\\S]*?)</is>")
    private val PHONETIC = Regex("<rPh\\b[\\s\\S]*?</rPh>")
    private val RUN = Regex("<t\\b[^>]*>([\\s\\S]*?)</t>")

    private fun readXlsx(bytes: ByteArray): List<SheetData> {
        val files = unzip(bytes)
        fun text(path: String): String? = files[path]?.toString(Charsets.UTF_8)
        val workbook = text("xl/workbook.xml") ?: throw IllegalStateException("not an Excel workbook (xl/workbook.xml missing)")

        val targets = HashMap<String, String>()
        for (m in RELATIONSHIP.findAll(text("xl/_rels/workbook.xml.rels") ?: "")) {
            val id = attr(m.groupValues[1], "Id")
            val target = attr(m.groupValues[1], "Target")
            if (!id.isNullOrEmpty() &&
                !target.isNullOrEmpty()
            ) {
                targets[id] = if (target.startsWith("/")) target.substring(1) else "xl/$target"
            }
        }

        val shared = SI.findAll(text("xl/sharedStrings.xml") ?: "").map { runText(it.groups[1]?.value ?: "") }.toList()

        val sheets = mutableListOf<SheetData>()
        for (m in SHEET.findAll(workbook)) {
            val name = xmlDecode(attr(m.groupValues[1], "name") ?: "Sheet${sheets.size + 1}")
            val relId = attr(m.groupValues[1], "r:id") ?: attr(m.groupValues[1], "id")
            val path = relId?.let { targets[it] }
            val xml = path?.let(::text)
            sheets += SheetData(name, if (xml != null) sheetRows(xml, shared) else emptyList())
        }
        return sheets
    }

    private fun sheetRows(xml: String, shared: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var nextRow = 0
        for (rm in ROW.findAll(xml)) {
            val r = attr(rm.groupValues[1], "r")
            val index = if (!r.isNullOrEmpty()) jsParseInt(r) - 1 else nextRow
            while (rows.size < index) rows += emptyList<String>()
            val cells = mutableListOf<String>()
            var nextCol = 0
            for (cm in CELL.findAll(rm.groups[2]?.value ?: "")) {
                val ref = attr(cm.groupValues[1], "r")
                val col = if (!ref.isNullOrEmpty()) columnIndex(ref) else nextCol
                nextCol = col + 1
                while (cells.size <= col) cells += ""
                cells[col] = cellValue(attr(cm.groupValues[1], "t"), cm.groups[2]?.value ?: "", shared)
            }
            if (index < rows.size) rows[index] = cells else rows += cells
            nextRow = index + 1
        }
        return rows
    }

    private fun jsParseInt(s: String): Int = Regex("^\\s*([+-]?\\d+)").find(s)?.groupValues?.get(1)?.toIntOrNull() ?: 0

    private fun cellValue(type: String?, inner: String, shared: List<String>): String {
        val v = VALUE.find(inner)?.groupValues?.get(1)
        return when (type) {
            "s" -> Text.javaStrip(
                v?.let {
                    jsNumberOrNull(it)
                }?.let { if (it == Math.rint(it) && it >= 0) shared.getOrNull(it.toInt()) else null } ?: ""
            )

            "inlineStr" -> Text.javaStrip(runText(INLINE.find(inner)?.groupValues?.get(1) ?: ""))

            "str" -> Text.javaStrip(xmlDecode(v ?: ""))

            "b" -> if (v == null) {
                ""
            } else if (v.trim() == "1") {
                "TRUE"
            } else {
                "FALSE"
            }

            "e" -> ""

            else -> {
                if (v == null || v.trim() == "") return ""
                val d = jsNumberOrNull(v)
                if (d == null || !d.isFinite()) Text.javaStrip(xmlDecode(v)) else jsNumberString(d) // 3 -> "3", 2.5 -> "2.5"
            }
        }
    }

    /** JS Number(text): trimmed decimal (or hex/binary/octal) literal, "" is 0; NaN -> null. */
    private fun jsNumberOrNull(raw: String): Double? {
        val s = raw.replace(Regex("^${Text.JS_SPACE}+|${Text.JS_SPACE}+$"), "")
        if (s.isEmpty()) return 0.0
        Regex("^0[xX]([0-9a-fA-F]+)$").find(s)?.let { return it.groupValues[1].toBigInteger(16).toDouble() }
        Regex("^0[bB]([01]+)$").find(s)?.let { return it.groupValues[1].toBigInteger(2).toDouble() }
        Regex("^0[oO]([0-7]+)$").find(s)?.let { return it.groupValues[1].toBigInteger(8).toDouble() }
        if (s == "Infinity" || s == "+Infinity") return Double.POSITIVE_INFINITY
        if (s == "-Infinity") return Double.NEGATIVE_INFINITY
        if (!Regex("^[+-]?(\\d+\\.?\\d*|\\.\\d+)([eE][+-]?\\d+)?$").matches(s)) return null
        return s.toDouble()
    }

    /** JS String(number) for a finite number. */
    internal fun jsNumberString(d: Double): String {
        if (d == 0.0) return "0"
        val a = kotlin.math.abs(d)
        if (a >= 1e-6 && a < 1e21) return BigDecimal(d.toString()).stripTrailingZeros().toPlainString()
        // exponent form, as JS writes it: 1e+21, 1.5e-7
        val bd = BigDecimal(d.toString()).stripTrailingZeros()
        val digits = bd.unscaledValue().abs().toString()
        val exp = digits.length - 1 - bd.scale()
        val mantissa = if (digits.length == 1) digits else digits[0] + "." + digits.substring(1)
        return (if (d < 0) "-" else "") + mantissa + "e" + (if (exp >= 0) "+" else "-") + kotlin.math.abs(exp)
    }

    /** Text of a shared or inline string: every <t> run, minus phonetic guides. */
    private fun runText(si: String): String {
        val body = si.replace(PHONETIC, "")
        return RUN.findAll(body).joinToString("") { xmlDecode(it.groupValues[1]) }
    }

    private fun columnIndex(ref: String): Int {
        var n = 0
        for (ch in ref.uppercase()) {
            if (ch < 'A' || ch > 'Z') break
            n = n * 26 + (ch - 'A' + 1)
        }
        return n - 1
    }

    private fun attr(attrs: String, name: String): String? {
        val m = Regex("(?:^|\\s)${Regex.escape(name)}\\s*=\\s*(\"([^\"]*)\"|'([^']*)')").find(attrs) ?: return null
        return m.groups[2]?.value ?: m.groups[3]?.value
    }

    private fun xmlDecode(s: String): String = s
        .replace(Regex("_x([0-9A-Fa-f]{4})_")) { it.groupValues[1].toInt(16).toChar().toString() }
        .replace(Regex("&#x([0-9a-fA-F]+);")) { String(Character.toChars(it.groupValues[1].toInt(16))) }
        .replace(Regex("&#(\\d+);")) { String(Character.toChars(it.groupValues[1].toInt())) }
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")
}
