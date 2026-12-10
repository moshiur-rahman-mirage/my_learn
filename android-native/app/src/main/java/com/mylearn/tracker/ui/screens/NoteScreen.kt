package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.ItemDetail
import com.mylearn.tracker.data.repo.Notes
import com.mylearn.tracker.domain.NoteFormat
import com.mylearn.tracker.reader.NoteMode
import com.mylearn.tracker.reader.NoteViewHandle
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.ui.components.Chip
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.Note
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.nav.StackHeader
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Snippets for things that are fiddly to type on a phone keyboard; `|` marks where the cursor goes. */
private val SNIPPETS = listOf(
    "Q/A" to "\nQ: |\nA: \n",
    "[[ ]]" to "[[|]]",
    "B" to "**|**",
    "` `" to "`|`",
    "☐" to "\n- [ ] |",
    "•" to "\n- |",
    "#" to "\n## |",
    "```" to "\n```\n|\n```\n",
    "\$x\$" to "\$|\$"
)

private const val AUTOSAVE_MS = 1200L

private class NoteLoad(val detail: ItemDetail?)

private enum class SaveStatus { SAVED, DIRTY, SAVING }

/** Holds what is typed and what is stored, and saves it (autosave 1.2 s after typing, on blur, on leaving, in the background). */
private class NoteDraft(private val itemId: Long, private val scope: CoroutineScope) {
    var value by mutableStateOf(TextFieldValue(""))
    var status by mutableStateOf(SaveStatus.SAVED)
    var error by mutableStateOf<String?>(null)
    var saved = ""
    private var timer: Job? = null
    private var inFlight: Job? = null

    val text get() = value.text

    fun load(content: String) {
        value = TextFieldValue(content)
        saved = content
    }

    fun set(next: TextFieldValue) {
        val changed = next.text != value.text
        value = next
        if (!changed) return
        status = SaveStatus.DIRTY
        timer?.cancel()
        timer = scope.launch {
            delay(AUTOSAVE_MS)
            flush()
        }
    }

    fun insert(snippet: String) {
        val caret = snippet.indexOf('|')
        val clean = snippet.replace("|", "")
        val sel = value.selection
        val next = value.text.substring(0, sel.min) + clean + value.text.substring(sel.max)
        val at = sel.min + if (caret < 0) clean.length else caret
        set(TextFieldValue(next, TextRange(at)))
    }

    fun flush() {
        timer?.cancel()
        timer = null
        val content = value.text
        if (content == saved) return
        status = SaveStatus.SAVING
        val previous = inFlight
        inFlight = AppGraph.scope.launch {
            previous?.join()
            try {
                AppGraph.write { db -> Notes.save(db, itemId, content, NoteFormat.MARKDOWN) }
                saved = content
                status = if (value.text == content) SaveStatus.SAVED else SaveStatus.DIRTY
                error = null
            } catch (e: Exception) {
                status = SaveStatus.DIRTY
                error = e.message ?: e.toString()
            }
        }
    }
}

/** Write a topic's note as Markdown (note/[id].tsx), with a live preview and a rich-text note converter. */
@Composable
fun NoteScreen(itemId: Long) {
    val c = Tomo.colors
    val q = rememberQuery("note:$itemId") { db -> NoteLoad(ItemDetail.load(db, itemId)) }
    val scope = rememberCoroutineScope()
    val draft = remember(itemId) { NoteDraft(itemId, scope) }
    var htmlSource by remember(itemId) { mutableStateOf<String?>(null) }
    var seeded by remember(itemId) { mutableStateOf(false) }
    var preview by remember(itemId) { mutableStateOf(false) }
    val viewer = remember { NoteViewHandle() }
    val detail = q.data?.detail

    // the stored note is read once; later reloads (our own saves) must not replace what is being typed
    LaunchedEffect(detail?.item?.id) {
        if (seeded || detail == null) return@LaunchedEffect
        seeded = true
        val note = detail.note
        if (note.format == NoteFormat.HTML &&
            !note.content.isNullOrEmpty()
        ) {
            htmlSource = note.content
        } else {
            draft.load(note.content.orEmpty())
        }
    }
    DisposableEffect(draft) { onDispose { draft.flush() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { draft.flush() }

    val status = draft.status
    Column(Modifier.fillMaxSize().imePadding()) {
        StackHeader(detail?.item?.name ?: "Note") {
            val label = when (status) {
                SaveStatus.SAVING -> "Saving…"
                SaveStatus.DIRTY -> "Unsaved"
                SaveStatus.SAVED -> "Saved"
            }
            Text(label, color = if (status == SaveStatus.SAVED) c.muted else c.warn, fontSize = 13.sp)
        }
        when {
            q.error != null && detail == null -> ErrorText(q.error, Modifier.padding(Space.lg))

            q.data == null -> Loading()

            detail == null -> ErrorText("This topic no longer exists.", Modifier.padding(Space.lg))

            !seeded -> Loading()

            htmlSource != null -> ConvertBody(htmlSource.orEmpty(), detail.planNames, viewer, draft) { htmlSource = null }

            else -> Column(Modifier.weight(1f).fillMaxWidth()) {
                Row(
                    Modifier.padding(horizontal = Space.lg, vertical = Space.sm).semantics { role = Role.RadioButton },
                    horizontalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    Chip("Write", !preview, { preview = false })
                    Chip("Preview", preview, { preview = true })
                }
                ErrorText(draft.error)
                if (!preview) {
                    Editor(draft, Modifier.weight(1f))
                    SnippetBar(draft)
                } else {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(Space.lg)) {
                        if (draft.text.isBlank()) {
                            Text("Nothing to preview yet.", color = c.muted)
                        } else {
                            Note(draft.text, NoteFormat.MARKDOWN, detail.planNames)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConvertBody(html: String, names: List<String>, viewer: NoteViewHandle, draft: NoteDraft, done: () -> Unit) {
    val c = Tomo.colors
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.lg)
    ) {
        Text(
            "This note was written with the rich-text editor on your computer. On the phone, notes are edited as Markdown: converting " +
                "keeps headings, lists, code, links and highlights. The desktop shows the converted note in its Markdown editor.",
            color = c.text
        )
        TomoButton("Convert to Markdown and edit", {
            scope.launch {
                try {
                    val md = viewer.toMarkdown(html)
                    // shown for editing, but stored only once you change something (as the screen promises)
                    draft.load(md)
                    done()
                } catch (e: Exception) {
                    error = e.message ?: e.toString()
                }
            }
        })
        Text("Nothing changes until you edit and the note saves.", color = c.muted, fontSize = 13.sp)
        ErrorText(error)
        Note(html, NoteFormat.HTML, names, handle = viewer)
    }
}

@Composable
private fun Editor(draft: NoteDraft, modifier: Modifier) {
    val c = Tomo.colors
    var hadFocus by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth().background(c.card).padding(horizontal = Space.lg, vertical = Space.md)) {
        val placeholder = "What did you learn?\n\nQ: A question\nA: Its answer   ← becomes a flashcard\n\n[[Other topic]] links a note"
        val style = TextStyle(color = c.text, fontSize = 15.sp, lineHeight = 22.sp, fontFamily = FontFamily.Monospace)
        if (draft.text.isEmpty()) Text(placeholder, color = c.faint, style = style)
        BasicTextField(
            draft.value,
            draft::set,
            Modifier
                .fillMaxSize()
                .semantics { contentDescription = "Note text (Markdown)" }
                .onFocusChanged { focused ->
                    if (hadFocus && !focused.isFocused) draft.flush()
                    hadFocus = focused.isFocused
                },
            textStyle = style,
            cursorBrush = SolidColor(c.text)
        )
    }
}

@Composable
private fun SnippetBar(draft: NoteDraft) {
    val c = Tomo.colors
    Column(Modifier.fillMaxWidth().background(c.card)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SNIPPETS.forEach { (label, text) ->
                Box(
                    Modifier
                        .defaultMinSize(minWidth = 44.dp, minHeight = 40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(BorderStroke(1.dp, c.border), RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClickLabel = "Insert $label") { draft.insert(text) }
                        .padding(horizontal = Space.sm),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = c.text, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                }
            }
        }
    }
}
