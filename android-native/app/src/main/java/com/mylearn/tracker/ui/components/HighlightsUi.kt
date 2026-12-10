package com.mylearn.tracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mylearn.tracker.domain.Highlights
import com.mylearn.tracker.domain.HlColor
import com.mylearn.tracker.domain.NoteHighlight
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.hex

// Port of mobile/src/ui/highlightsUi.tsx: the pieces of highlighting the note reader and (for flashcards) the book reader share.

private val WS = Regex("\\s+")

private fun oneLine(s: String, max: Int = 160): String {
    val t = s.replace(WS, " ").trim()
    return if (t.length > max) t.take(max - 1) + "…" else t
}

@Composable
private fun Swatches(ui: Chrome, value: HlColor?, onPick: (HlColor) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
        HlColor.entries.forEach { c ->
            val on = value == c
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(hex(c.swatch))
                    .border(if (on) 3.dp else 1.dp, if (on) ui.fg else ui.line, CircleShape)
                    .clickable(role = Role.Button, onClickLabel = "Highlight ${c.wire}") { onPick(c) }
                    .semantics {
                        selected = on
                        contentDescription = "Highlight ${c.wire}"
                    }
            )
        }
    }
}

@Composable
private fun Action(ui: Chrome, icon: String, label: String, onClick: () -> Unit) {
    Column(
        Modifier.width(64.dp).clickable(role = Role.Button, onClickLabel = label, onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(icon, 22.dp, ui.fg)
        Text(label, color = ui.muted, fontSize = 11.sp)
    }
}

/** Shown while text is selected in the page: pick a colour to highlight, add a note, make a flashcard, copy. */
@Composable
fun SelectionBar(
    ui: Chrome,
    onColor: (HlColor) -> Unit,
    onNote: () -> Unit,
    onFlashcard: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .padding(horizontal = Space.md)
            .fillMaxWidth()
            .clip(shape)
            .background(ui.panel)
            .border(1.dp, ui.line, shape)
            .padding(horizontal = Space.md, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
            Icon("color-fill-outline", 18.dp, ui.muted)
            Text("Highlight", color = ui.fg, fontWeight = FontWeight.Bold)
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { Swatches(ui, null, onColor) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            Action(ui, "create-outline", "Add note", onNote)
            Action(ui, "albums-outline", "Flashcard", onFlashcard)
            Action(ui, "copy-outline", "Copy", onCopy)
        }
    }
}

@Composable
private fun Field(
    ui: Chrome,
    value: String,
    onChange: (String) -> Unit,
    label: String,
    placeholder: String,
    min: Int,
    max: Int,
    maxLen: Int,
    focus: Boolean
) {
    val shape = RoundedCornerShape(12.dp)
    val requester = remember { FocusRequester() }
    if (focus) LaunchedEffect(Unit) { requester.requestFocus() }
    Box(Modifier.fillMaxWidth().heightIn(min = min.dp, max = max.dp).clip(shape).border(1.dp, ui.line, shape).padding(10.dp)) {
        if (value.isEmpty() && placeholder.isNotEmpty()) Text(placeholder, color = ui.muted, fontSize = 15.sp)
        BasicTextField(
            value,
            { onChange(it.take(maxLen)) },
            Modifier.fillMaxWidth().focusRequester(requester).semantics { contentDescription = label },
            textStyle = TextStyle(color = ui.fg, fontSize = 15.sp),
            cursorBrush = SolidColor(ui.fg)
        )
    }
}

@Composable
private fun CardDialog(ui: Chrome, onClose: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ui.panel).padding(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.sm)
        ) { content() }
    }
}

/** One highlight: change its colour, write or edit a note, make a flashcard from it, delete it. */
@Composable
fun HighlightEditor(
    ui: Chrome,
    highlight: NoteHighlight?,
    onClose: () -> Unit,
    onSave: (id: String, color: HlColor?, note: String?, setNote: Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onFlashcard: (String) -> Unit
) {
    if (highlight == null) return
    var note by remember(highlight.id, highlight.note) { mutableStateOf(highlight.note.orEmpty()) }
    CardDialog(ui, onClose) {
        ReaderLabel(ui, "HIGHLIGHT")
        Row(Modifier.heightIn(max = 140.dp)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(hex(highlight.color.swatch)))
            Text(
                oneLine(highlight.text, 400),
                Modifier.padding(start = 10.dp),
                color = ui.fg,
                fontSize = 14.sp,
                fontStyle = FontStyle.Italic,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
        }
        Swatches(ui, highlight.color) { onSave(highlight.id, it, null, false) }
        Field(ui, note, { note = it }, "Highlight note", "Your note (optional)", 70, 160, Highlights.MAX_HL_NOTE, false)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row {
                Action(ui, "albums-outline", "Flashcard") {
                    onClose()
                    onFlashcard(highlight.text)
                }
                Action(ui, "trash-outline", "Delete") {
                    onDelete(highlight.id)
                    onClose()
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.md), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Close",
                    Modifier.clickable(role = Role.Button, onClick = onClose).padding(Space.sm),
                    color = ui.muted,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Save note",
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ui.bar)
                        .clickable(role = Role.Button) {
                            onSave(highlight.id, null, note.trim().ifEmpty { null }, true)
                            onClose()
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    color = ui.bg,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

/** All highlights of this note, in the order they were made; tap one to edit it. */
@Composable
fun HighlightsList(ui: Chrome, list: List<NoteHighlight>, onClose: () -> Unit, onOpen: (NoteHighlight) -> Unit, onExport: () -> Unit) {
    ReaderSheet(ui, onClose) {
        Column(Modifier.fillMaxWidth().padding(Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "Highlights" + if (list.isEmpty()) "" else " (${list.size})",
                    color = ui.fg,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (list.isNotEmpty()) {
                    Row(
                        Modifier.clickable(
                            role = Role.Button,
                            onClickLabel = "Share highlights and notes",
                            onClick = onExport
                        ).padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon("share-outline", 18.dp, ui.bar)
                        Text("Share", color = ui.bar, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            if (list.isEmpty()) {
                Text(
                    "No highlights yet. Press and hold a word, drag to select, then pick a colour.",
                    Modifier.padding(vertical = Space.md),
                    color = ui.muted
                )
            } else {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(list, key = { it.id }) { h ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button, onClickLabel = "Highlight: ${oneLine(h.text, 80)}") { onOpen(h) }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(Modifier.width(6.dp).heightIn(min = 24.dp).clip(RoundedCornerShape(3.dp)).background(hex(h.color.swatch)))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(oneLine(h.text, 300), color = ui.fg, fontSize = 14.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                                if (!h.note.isNullOrEmpty()) {
                                    Text(
                                        h.note.orEmpty(),
                                        color = ui.muted,
                                        fontSize = 13.sp,
                                        fontStyle = FontStyle.Italic,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Make a card: the selected text is the answer, you write the question. */
@Composable
fun FlashcardDialog(ui: Chrome, answer: String?, onClose: () -> Unit, onSave: (question: String, answer: String) -> Unit) {
    if (answer == null) return
    var q by remember(answer) { mutableStateOf("") }
    var a by remember(answer) { mutableStateOf(answer.replace(WS, " ").trim()) }
    val ok = q.isNotBlank() && a.isNotBlank()
    CardDialog(ui, onClose) {
        ReaderLabel(ui, "NEW FLASHCARD")
        Text("Question", color = ui.muted, fontSize = 12.sp)
        Field(ui, q, { q = it }, "Flashcard question", "What do you want to recall?", 56, 120, Int.MAX_VALUE, true)
        Text("Answer (the text you selected)", color = ui.muted, fontSize = 12.sp)
        Field(ui, a, { a = it }, "Flashcard answer", "", 70, 160, Int.MAX_VALUE, false)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.md, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Cancel",
                Modifier.clickable(role = Role.Button, onClick = onClose).padding(Space.sm),
                color = ui.muted,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Add card",
                Modifier
                    .alpha(if (ok) 1f else 0.4f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ui.bar)
                    .clickable(enabled = ok, role = Role.Button) { onSave(q, a) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                color = ui.bg,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
