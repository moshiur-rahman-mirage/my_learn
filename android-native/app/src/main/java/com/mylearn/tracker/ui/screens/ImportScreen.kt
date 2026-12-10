package com.mylearn.tracker.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.prefs.PrefKeys
import com.mylearn.tracker.data.repo.ImportPreview
import com.mylearn.tracker.data.repo.ImportTarget
import com.mylearn.tracker.data.repo.Importer
import com.mylearn.tracker.data.repo.Plans
import com.mylearn.tracker.domain.ColumnRole
import com.mylearn.tracker.domain.ImportIssue
import com.mylearn.tracker.domain.ImportNode
import com.mylearn.tracker.domain.ImportOptions
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.MarkdownPlan
import com.mylearn.tracker.domain.SheetData
import com.mylearn.tracker.domain.Spreadsheet
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.ui.components.ActionSheet
import com.mylearn.tracker.ui.components.ButtonKind
import com.mylearn.tracker.ui.components.Card
import com.mylearn.tracker.ui.components.Chip
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.components.SheetAction
import com.mylearn.tracker.ui.components.TextInput
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Port of mobile/src/app/import.tsx: import a roadmap from CSV / Excel (.xlsx) or pasted text. Same columns, same
// preview (mapping, errors, warnings, duplicate check), and the same rule: import only adds, it never changes
// existing content.

private enum class TargetKind { NEW, EXISTING, ALL_SHEETS }

private enum class Source { FILE, PASTE }

private const val PASTED = "pasted.csv"
private const val MAX_BYTES = 10L * 1024 * 1024
private const val TREE_ROWS = 300

private val ROLES = listOf(
    ColumnRole.LEVEL to "Hierarchy level / name",
    ColumnRole.DEPTH to "Level number (1, 2, 3…)",
    ColumnRole.DESCRIPTION to "Description",
    ColumnRole.PRIORITY to "Priority",
    ColumnRole.COMPLETED to "Completed",
    ColumnRole.NOTE to "Note (Markdown / rich text)",
    ColumnRole.NOTE_FORMAT to "Note format",
    ColumnRole.QUIZ to "Memory test (MCQs)",
    ColumnRole.TYPE to "Type (module/topic)",
    ColumnRole.ID to "Id (from an export)",
    ColumnRole.IGNORE to "Ignore"
)

private fun roleLabel(role: ColumnRole) = ROLES.firstOrNull { it.first == role }?.second.orEmpty()

private val COLUMNS_HELP = listOf(
    "level" to "Required. 1 = top level, 2 = inside the row above it with level 1, and so on.",
    "type" to "MODULE (a group) or TOPIC. Leave empty: rows with sub-rows become modules.",
    "name" to "Required. The title of the module or topic.",
    "description" to "Optional. What to learn, notes, links.",
    "priority" to "Optional. MUST, SHOULD or NICE.",
    "completed" to "Optional. TRUE if already done (topics without sub-rows only).",
    "content" to "Optional. The topic’s note in Markdown. Multi-line text goes in one cell wrapped in double quotes, " +
        "with \" written as \"\".",
    "note_format" to "Optional. MARKDOWN or HTML; detected when empty.",
    "quiz" to "Optional. A memory test for the topic: lines \"Q: …\", options \"A) …\" to \"D) …\", \"Answer: B\", " +
        "optional \"Why: …\". Questions are separated by a blank line. Offered after you finish reading the note."
)

private const val EXAMPLE = "level,type,name,priority,completed,content,quiz\n1,MODULE,Spring Core,MUST,,,\n" +
    "2,TOPIC,Dependency injection,MUST,TRUE,\"# DI\n\n- constructor injection\"," +
    "\"Q: What does dependency injection do?\nA) Supplies an object's dependencies from outside\nB) Deletes unused beans\n" +
    "C) Compile the project\nD) Opens a database\nAnswer: A\nWhy: the container creates and passes in the collaborators.\"\n" +
    "2,TOPIC,Bean scopes,SHOULD,,,"

/** The text given to an AI assistant (Claude, ChatGPT) so it answers with a CSV this screen can import. */
private const val DEFAULT_PROMPT = """Make a study roadmap about: <TOPIC>.
Answer with only a CSV file (inside one code block), nothing else, with this header row:
level,type,name,description,priority,completed,content,quiz
- level: 1 = top level; 2 = inside the nearest row above with level 1; and so on.
- type: MODULE for a group, TOPIC for a leaf.
- name: a short title (required).
- description: one line on what to learn.
- priority: MUST, SHOULD or NICE.
- completed: leave empty.
- content: a short note in Markdown for each TOPIC.
- quiz: a memory test for each TOPIC that has a note: 4 to 6 multiple-choice questions that check understanding of that note, not trivia. Use exactly this layout, one blank line between questions:
Q: the question
A) option
B) option
C) option
D) option
Answer: the letter of the one right option
Why: one short line explaining the answer
Put every multi-line cell (content and quiz) in one cell wrapped in double quotes and write each " inside it as "". Leave quiz empty for MODULE rows.
Use 3 to 6 modules with 3 to 8 topics each, ordered from basics to advanced."""

private class Input(val name: String, val sheets: List<SheetData>)

private class TreeRow(val node: ImportNode, val depth: Int)

private fun flatten(nodes: List<ImportNode>, depth: Int = 0, out: MutableList<TreeRow> = mutableListOf()): List<TreeRow> {
    for (n in nodes) {
        if (out.size >= TREE_ROWS) break
        out += TreeRow(n, depth)
        flatten(n.children, depth + 1, out)
    }
    return out
}

private fun suggestedName(p: ImportPreview): String = when {
    p.sheets.size > 1 -> p.sheet
    p.fileName == PASTED -> if (p.tree.size == 1) p.tree[0].name else "Pasted plan"
    else -> p.fileName.replace(Regex("\\.[^.]+$"), "")
}

private fun columnLetter(index: Int) = ('A' + index % 26).toString()

private fun displayName(context: Context, uri: Uri): String? = context.contentResolver
    .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null
    }

private fun fileSize(context: Context, uri: Uri): Long = context.contentResolver
    .query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
        if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else 0L
    } ?: 0L

@Composable
fun ImportScreen(startPlanId: Long?) {
    val c = Tomo.colors
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val plans = rememberQuery("import-plans") { db -> Plans.list(db) }.data.orEmpty()

    var target by remember { mutableStateOf(if (startPlanId != null) TargetKind.EXISTING else TargetKind.NEW) }
    var planId by remember { mutableStateOf(startPlanId) }
    var newPlanName by remember { mutableStateOf("") }
    var lastSuggested by remember { mutableStateOf("") }
    var source by remember { mutableStateOf(Source.FILE) }
    var pasteText by remember { mutableStateOf("") }
    var file by remember { mutableStateOf<Input?>(null) }
    var sheet by remember { mutableStateOf<String?>(null) }
    var headerRow by remember { mutableStateOf("") }
    var roles by remember { mutableStateOf<List<ColumnRole>?>(null) }
    var preview by remember { mutableStateOf<ImportPreview?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reading by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var allowDuplicate by remember { mutableStateOf(false) }
    var allWarnings by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var sheetMenu by remember { mutableStateOf<Pair<String, List<SheetAction>>?>(null) }

    fun resetMapping() {
        sheet = null
        headerRow = ""
        roles = null
        allowDuplicate = false
    }

    // preview: re-run whenever the input or the mapping changes
    suspend fun runPreview(input: Input?, optSheet: String?, optHeader: String, optRoles: List<ColumnRole>?) {
        if (input == null) {
            preview = null
            return
        }
        error = null
        try {
            val hr = optHeader.trim().toIntOrNull()
            val p = AppGraph.read { db ->
                Importer.preview(db, input.name, input.sheets, ImportOptions(optSheet, hr?.takeIf { it > 0 }, optRoles))
            }
            preview = p
            if (optSheet == null) sheet = p.sheet
            if (optHeader.isBlank() && p.headerRow > 0) headerRow = p.headerRow.toString()
            if (newPlanName.isEmpty() || newPlanName == lastSuggested) {
                lastSuggested = suggestedName(p)
                newPlanName = lastSuggested
            }
        } catch (e: Exception) {
            preview = null
            error = e.message ?: e.toString()
        }
    }

    // pasted text: read like a CSV file, 400 ms after typing stops
    LaunchedEffect(pasteText, source) {
        if (source != Source.PASTE) return@LaunchedEffect
        delay(400)
        val text = pasteText.trim()
        resetMapping()
        val csv = if (MarkdownPlan.looksLike(text)) MarkdownPlan.toCsv(text) else text
        val input = if (text.isNotEmpty()) Input(PASTED, listOf(Spreadsheet.readCsvText("pasted", csv + "\n"))) else null
        file = input
        runPreview(input, null, "", null)
    }

    fun switchSource(s: Source) {
        if (s == source) return
        source = s
        file = null
        preview = null
        error = null
        resetMapping()
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            error = null
            try {
                val name = displayName(context, uri) ?: "file.csv"
                if (!Regex("\\.(csv|txt|xlsx|md|markdown)$", RegexOption.IGNORE_CASE).containsMatchIn(name)) {
                    throw IllegalArgumentException("Choose a .csv, .xlsx or .md file.")
                }
                if (fileSize(context, uri) > MAX_BYTES) throw IllegalArgumentException("The file is larger than 10 MB.")
                reading = true
                val input = withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Could not open that file.")
                    if (bytes.size > MAX_BYTES) throw IllegalArgumentException("The file is larger than 10 MB.")
                    Input(name, Spreadsheet.read(name, bytes))
                }
                resetMapping()
                file = input
                runPreview(input, null, "", null)
            } catch (e: Exception) {
                file = null
                preview = null
                error = e.message ?: e.toString()
            } finally {
                reading = false
            }
        }
    }

    fun changeSheet(name: String) {
        sheet = name
        headerRow = ""
        roles = null
        scope.launch { runPreview(file, name, "", null) }
    }

    fun applyHeaderRow() {
        roles = null // re-detect the columns for the new header row
        scope.launch { runPreview(file, sheet, headerRow, null) }
    }

    fun setRole(index: Int, role: ColumnRole) {
        val next = (roles ?: preview?.columns?.map { it.role } ?: return).toMutableList()
        next[index] = role
        roles = next
        scope.launch { runPreview(file, sheet, headerRow, next) }
    }

    fun pickRole(index: Int, header: String) {
        sheetMenu = "Column ${columnLetter(index)}${if (header.isNotEmpty()) " · $header" else ""}: use as" to
            ROLES.map { (role, label) -> SheetAction(label, "pricetag-outline") { setRole(index, role) } }
    }

    // a CSV shared from another app (Claude, Files): read it now; pick the new or existing plan below
    LaunchedEffect(Unit) {
        val shared = com.mylearn.tracker.platform.ImportInbox.take() ?: return@LaunchedEffect
        if (shared.text != null) {
            source = Source.PASTE
            pasteText = shared.text
        } else if (shared.bytes != null) {
            try {
                reading = true
                val input = withContext(Dispatchers.IO) { Input(shared.name, Spreadsheet.read(shared.name, shared.bytes)) }
                resetMapping()
                file = input
                runPreview(input, null, "", null)
            } catch (e: Exception) {
                error = e.message ?: e.toString()
            } finally {
                reading = false
            }
        }
    }

    val appPrefs by AppGraph.prefs.prefs.collectAsStateWithLifecycle()
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var showPrompt by remember { mutableStateOf(false) }
    var promptDraft by remember(appPrefs.importPrompt) { mutableStateOf(appPrefs.importPrompt.ifEmpty { DEFAULT_PROMPT }) }

    val p = preview
    val canConfirm = p != null && p.canImport && (p.duplicateOf == null || allowDuplicate) &&
        (target != TargetKind.EXISTING || planId != null) && !importing

    val doImport: suspend () -> Unit = doImport@{
        val input = file ?: return@doImport
        val pv = preview ?: return@doImport
        if (!canConfirm) return@doImport
        importing = true
        try {
            // the header row the preview was built with, not a number typed but never applied
            val hr = pv.headerRow
            val t = when (target) {
                TargetKind.EXISTING -> ImportTarget.Existing(planId!!)
                TargetKind.ALL_SHEETS -> ImportTarget.AllSheets
                TargetKind.NEW -> ImportTarget.New(newPlanName)
            }
            val opts = ImportOptions(sheet, hr.takeIf { it > 0 }, roles)
            val result = AppGraph.write { db -> Importer.confirm(db, input.name, input.sheets, opts, t, allowDuplicate) }
            val total = result.sumOf { it.itemsCreated }
            alerts.show(
                "Imported",
                "$total items into ${result.joinToString(", ") { "“${it.planName}”" }}. They go to your computer with the next sync."
            )
            if (result.size == 1) navigator.replace(Routes.plan(result[0].planId)) else navigator.back()
        } catch (e: Exception) {
            alerts.show("Couldn’t import", e.message ?: e.toString())
        } finally {
            importing = false
        }
    }

    val tree = remember(p) { if (p != null) flatten(p.tree) else emptyList() }
    val totalNodes = if (p != null) p.stats.modules + p.stats.topics else 0

    val labelStyle = @Composable { text: String -> Text(text, color = c.muted, fontSize = 13.sp) }
    val h2 = @Composable { text: String -> Text(text, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
    val shape = RoundedCornerShape(Tomo.design.radius.md.dp)

    ActionSheet(sheetMenu != null, sheetMenu?.second.orEmpty(), { sheetMenu = null }, sheetMenu?.first)
    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.lg).padding(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(Space.lg)
        ) {
            Text(
                "CSV, Excel (.xlsx) or Markdown (# headings and - lists). Hierarchy, descriptions, priorities, ticks and notes are kept. Existing content is never changed.",
                color = c.muted,
                fontSize = 14.sp
            )

            // template help
            Card {
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { showHelp = !showHelp },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) { h2("How to fill in the columns") }
                        Icon(if (showHelp) "chevron-up" else "chevron-down", 18.dp, c.muted)
                    }
                    if (showHelp) {
                        COLUMNS_HELP.forEach { (name, help) ->
                            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                                Text(name, Modifier.width(92.dp), color = c.text, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                                Text(help, Modifier.weight(1f), color = c.muted, fontSize = 13.sp)
                            }
                        }
                        TomoButton("Paste an example", {
                            switchSource(Source.PASTE)
                            pasteText = EXAMPLE
                        }, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
                    }
                }
            }

            // the prompt for an AI assistant, editable
            Card {
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { showPrompt = !showPrompt },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            h2("Prompt for Claude or ChatGPT")
                            labelStyle("Copy it, replace <TOPIC>, then share the CSV it makes back to Tomo.")
                        }
                        Icon(if (showPrompt) "chevron-up" else "chevron-down", 18.dp, c.muted)
                    }
                    if (showPrompt) {
                        TextInput(
                            promptDraft,
                            { promptDraft = it },
                            "",
                            Modifier.fillMaxWidth(),
                            label = "Prompt text",
                            filled = true,
                            singleLine = false,
                            minHeight = 160.dp,
                            maxLength = 8000
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                            TomoButton("Copy", {
                                clipboard.setText(androidx.compose.ui.text.AnnotatedString(promptDraft))
                                Toast.makeText(context, "Prompt copied", Toast.LENGTH_SHORT).show()
                            }, Modifier.weight(1f), kind = ButtonKind.SECONDARY)
                            TomoButton("Save", {
                                val text = if (promptDraft.trim() == DEFAULT_PROMPT) "" else promptDraft
                                AppGraph.write { AppGraph.prefs.set(PrefKeys.importPrompt, text) }
                                Toast.makeText(context, "Prompt saved", Toast.LENGTH_SHORT).show()
                            }, Modifier.weight(1f))
                            TomoButton("Reset", {
                                promptDraft = DEFAULT_PROMPT
                                AppGraph.write { AppGraph.prefs.set(PrefKeys.importPrompt, "") }
                            }, Modifier.weight(1f), kind = ButtonKind.SECONDARY)
                        }
                    }
                }
            }

            // 1. target
            Card {
                Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                    h2("1. Where should it go?")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                        Chip("A new plan", target == TargetKind.NEW, { target = TargetKind.NEW })
                        Chip("An existing plan", target == TargetKind.EXISTING, { target = TargetKind.EXISTING })
                        Chip("One plan per sheet", target == TargetKind.ALL_SHEETS, { target = TargetKind.ALL_SHEETS })
                    }
                    when (target) {
                        TargetKind.NEW -> Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                            labelStyle("Plan name")
                            TextInput(
                                newPlanName,
                                { newPlanName = it },
                                "Defaults to the sheet or file name",
                                Modifier.fillMaxWidth(),
                                label = "New plan name",
                                filled = true,
                                maxLength = 200
                            )
                        }

                        TargetKind.EXISTING -> Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                            labelStyle("Appends after the plan’s current items")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(Space.sm),
                                verticalArrangement = Arrangement.spacedBy(Space.sm)
                            ) {
                                plans.forEach { pl -> Chip(pl.name, planId == pl.id, { planId = pl.id }) }
                                if (plans.isEmpty()) labelStyle("No plans yet.")
                            }
                        }

                        TargetKind.ALL_SHEETS -> labelStyle(
                            "Each sheet with data becomes a plan named after the sheet. Layouts are detected per sheet."
                        )
                    }
                }
            }

            // 2. source
            Card {
                Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                    h2(if (source == Source.FILE) "2. Choose the file" else "2. Paste the CSV")
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                        Chip("File", source == Source.FILE, { switchSource(Source.FILE) })
                        Chip("Paste text", source == Source.PASTE, { switchSource(Source.PASTE) })
                    }
                    if (source == Source.FILE) {
                        val dash = c.border
                        val radius = Tomo.design.radius.md.dp
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .drawBehind {
                                    drawRoundRect(
                                        dash,
                                        cornerRadius = CornerRadius(radius.toPx()),
                                        style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)))
                                    )
                                }
                                .clip(shape)
                                .clickable(role = Role.Button) { picker.launch(arrayOf("*/*")) }
                                .semantics { contentDescription = "Choose a CSV or Excel file" }
                                .padding(Space.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Space.sm)
                        ) {
                            Icon("document-text-outline", 32.dp, c.faint)
                            Text(
                                when {
                                    reading -> "Reading file…"
                                    file != null -> file!!.name
                                    else -> "Tap to choose a .csv, .xlsx or .md file"
                                },
                                color = c.text,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text("Up to 10 MB · from Files, Drive, Downloads…", color = c.muted, fontSize = 12.sp)
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                            TextInput(
                                pasteText,
                                { pasteText = it },
                                EXAMPLE,
                                Modifier.fillMaxWidth(),
                                label = "CSV text",
                                singleLine = false,
                                minHeight = 180.dp,
                                filled = true,
                                fontSize = 12.sp,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.None,
                                    autoCorrectEnabled = false,
                                    keyboardType = KeyboardType.Ascii
                                )
                            )
                            Text(
                                "CSV with a header row, or a Markdown outline. Cells copied from Excel or Google Sheets work too. The preview updates as you type.",
                                color = c.muted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            ErrorText(error)

            // 3. preview
            if (p != null) {
                Card {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                        h2("3. Check the preview")
                        if (p.sheets.size > 1) {
                            Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                                labelStyle(if (target == TargetKind.ALL_SHEETS) "Sheet (preview only)" else "Sheet")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(Space.sm),
                                    verticalArrangement = Arrangement.spacedBy(Space.sm)
                                ) {
                                    p.sheets.forEach { s -> Chip(s, sheet == s, { changeSheet(s) }) }
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                            labelStyle("Header row")
                            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalAlignment = Alignment.CenterVertically) {
                                TextInput(
                                    headerRow,
                                    { v -> headerRow = v.filter { it.isDigit() } },
                                    "",
                                    Modifier.width(90.dp),
                                    label = "Header row number",
                                    filled = true,
                                    maxLength = 4,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                                TomoButton("Apply", { applyHeaderRow() }, kind = ButtonKind.SECONDARY)
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Space.sm),
                            verticalArrangement = Arrangement.spacedBy(Space.sm)
                        ) {
                            StatChip("${p.stats.modules} modules")
                            StatChip("${p.stats.topics} topics")
                            StatChip("${p.stats.leafTopics} checkable")
                            StatChip("${p.stats.completed} already done")
                            if (p.stats.notes > 0) StatChip("${p.stats.notes} with notes")
                            if (p.stats.quizzes > 0) StatChip("${p.stats.quizzes} with a memory test")
                        }

                        if (p.columns.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                labelStyle("Columns (tap to change how one is used)")
                                p.columns.forEach { col ->
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable(role = Role.Button) { pickRole(col.index, col.header) }
                                            .semantics {
                                                contentDescription = "Column ${col.index + 1}, ${col.header.ifEmpty { "no header" }}, " +
                                                    "used as ${roleLabel(col.role)}"
                                            }
                                            .padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(Space.sm),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            columnLetter(col.index),
                                            Modifier.width(18.dp),
                                            color = c.muted,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            col.header.ifEmpty { "—" },
                                            Modifier.weight(1f),
                                            color = c.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            roleLabel(col.role),
                                            color = if (col.role == ColumnRole.IGNORE) c.faint else c.primary,
                                            fontSize = 13.sp
                                        )
                                        Icon("chevron-down", 14.dp, c.faint)
                                    }
                                }
                            }
                        }

                        if (p.errors.isNotEmpty()) {
                            IssueBox(
                                "${p.errors.size} error(s): fix these in the ${if (source == Source.PASTE) "text" else "file"} " +
                                    "(or change the mapping) before importing",
                                p.errors,
                                danger = true
                            )
                        }

                        if (p.warnings.isNotEmpty()) {
                            IssueBox(
                                "${p.warnings.size} warning(s): import will still work",
                                if (allWarnings) p.warnings else p.warnings.take(5),
                                danger = false
                            ) {
                                if (p.warnings.size > 5) {
                                    Text(
                                        if (allWarnings) "Show fewer" else "Show all ${p.warnings.size}",
                                        Modifier.clickable(role = Role.Button) { allWarnings = !allWarnings },
                                        color = c.warn,
                                        fontSize = 13.sp,
                                        textDecoration = TextDecoration.Underline
                                    )
                                }
                            }
                        }

                        p.duplicateOf?.let { dup ->
                            Column(
                                Modifier.fillMaxWidth().border(1.dp, c.warn, shape).padding(Space.md),
                                verticalArrangement = Arrangement.spacedBy(Space.sm)
                            ) {
                                Text(
                                    "This content was already imported into ${dup.planName} on " +
                                        "${dup.importedAt.take(16).replace('T', ' ')}.",
                                    color = c.text
                                )
                                Row(
                                    Modifier
                                        .clickable(role = Role.Checkbox) { allowDuplicate = !allowDuplicate }
                                        .semantics {
                                            val state = if (allowDuplicate) "checked" else "not checked"
                                            contentDescription = "Import it again anyway, $state"
                                        },
                                    horizontalArrangement = Arrangement.spacedBy(Space.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(if (allowDuplicate) "checkbox" else "square-outline", 22.dp, c.primary)
                                    Text("Import it again anyway", color = c.text)
                                }
                            }
                        }

                        if (tree.isNotEmpty()) {
                            Column(
                                Modifier.fillMaxWidth().border(1.dp, c.border, shape).padding(Space.sm),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                tree.forEach { r ->
                                    val n = r.node
                                    val module = n.type == ItemType.MODULE
                                    Row(
                                        Modifier.padding(start = (r.depth * 14).dp, top = 2.dp, bottom = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            when {
                                                module -> "folder-outline"
                                                n.completed -> "checkmark-circle"
                                                else -> "ellipse-outline"
                                            },
                                            14.dp,
                                            if (n.completed) c.done else c.muted
                                        )
                                        Text(
                                            n.name,
                                            Modifier.weight(1f),
                                            color = c.text,
                                            fontSize = 13.sp,
                                            fontWeight = if (module) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (n.note != null) Icon("document-text-outline", 12.dp, c.faint)
                                        n.priority?.let { Text(it.name, color = c.muted, fontSize = 11.sp) }
                                    }
                                }
                                if (totalNodes > tree.size) {
                                    Text("…and ${totalNodes - tree.size} more", Modifier.padding(4.dp), color = c.muted, fontSize = 12.sp)
                                }
                            }
                        }

                        TomoButton(
                            if (target == TargetKind.ALL_SHEETS) "Import all ${p.sheets.size} sheets" else "Import",
                            doImport,
                            Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            enabled = canConfirm,
                            busy = importing,
                            icon = "cloud-download-outline"
                        )
                        if (target == TargetKind.EXISTING && planId == null) labelStyle("Choose the plan to add to (step 1).")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(text: String) {
    val c = Tomo.colors
    Text(
        text,
        Modifier
            .clip(RoundedCornerShape(Tomo.design.radius.pill.dp))
            .drawBehind { drawRect(c.track) }
            .padding(horizontal = Space.md, vertical = 4.dp),
        color = c.text,
        fontSize = 12.sp
    )
}

@Composable
private fun IssueBox(title: String, issues: List<ImportIssue>, danger: Boolean, more: @Composable () -> Unit = {}) {
    val c = Tomo.colors
    val tint = if (danger) c.danger else c.warn
    Column(
        Modifier.fillMaxWidth().border(1.dp, tint, RoundedCornerShape(Tomo.design.radius.md.dp)).padding(Space.md),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, color = tint, fontWeight = FontWeight.Bold)
        issues.forEach { e ->
            Text("• ${if (e.row > 0) "Row ${e.row}: " else ""}${e.message}", color = tint, fontSize = 13.sp)
        }
        more()
    }
}
