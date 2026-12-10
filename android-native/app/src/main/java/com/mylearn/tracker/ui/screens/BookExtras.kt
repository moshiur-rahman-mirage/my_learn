package com.mylearn.tracker.ui.screens

import android.graphics.Color as AndroidColor
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.domain.BookMarks
import com.mylearn.tracker.domain.Highlight
import com.mylearn.tracker.ui.components.ButtonKind
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.TextInput
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.components.TomoSheet
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.delay
import org.json.JSONObject
import org.readium.r2.navigator.Decoration
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.search.search

/** The group of decorations the book screen owns. */
internal const val HIGHLIGHT_GROUP = "highlights"

private const val MENU_HIGHLIGHT = 7001

/** The "Highlight" entry added to the text selection menu of the page. */
internal class SelectionMenu(private val onHighlight: () -> Unit) : ActionMode.Callback {
    override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
        menu.add(Menu.NONE, MENU_HIGHLIGHT, 0, "Highlight").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        return true
    }

    override fun onPrepareActionMode(mode: ActionMode, menu: Menu) = false

    override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
        if (item.itemId != MENU_HIGHLIGHT) return false
        onHighlight()
        mode.finish()
        return true
    }

    override fun onDestroyActionMode(mode: ActionMode) {}
}

/** The locator a highlight was saved with, or null for one made by the React Native app (a CFI the page cannot draw here). */
internal fun locatorOf(h: Highlight): Locator? = runCatching { Locator.fromJSON(JSONObject(h.cfi)) }.getOrNull()

internal fun highlightId(h: Highlight): String = h.cfi.hashCode().toString()

/** What the page draws for the saved highlights. */
internal fun decorationsOf(list: List<Highlight>): List<Decoration> = list.mapNotNull { h ->
    val locator = locatorOf(h) ?: return@mapNotNull null
    val tint = runCatching { AndroidColor.parseColor(h.color) }.getOrDefault(AndroidColor.YELLOW)
    Decoration(highlightId(h), locator, Decoration.Style.Highlight(tint, isActive = false))
}

/** Highlights and notes as text for sharing (the RN formatExport). */
internal fun exportText(title: String, author: String?, highlights: List<Highlight>): String = buildString {
    append(title)
    if (!author.isNullOrBlank()) append(" — ").append(author)
    append("\n\n")
    highlights.forEach { h ->
        append("“").append(h.text.trim()).append("”\n")
        if (!h.note.isNullOrBlank()) append("Note: ").append(h.note).append('\n')
        append('\n')
    }
}.trimEnd()

/** A new highlight (from a selection) or an existing one being edited: colour, a note, and removal. */
@Composable
internal fun HighlightSheet(
    text: String,
    initial: Highlight?,
    onSave: (color: String, note: String) -> Unit,
    onDelete: (() -> Unit)?,
    onClose: () -> Unit
) {
    val c = Tomo.colors
    var color by remember { mutableStateOf(initial?.color ?: BookMarks.HIGHLIGHT_COLORS[0]) }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
    TomoSheet(onClose = onClose) {
        Column(Modifier.padding(horizontal = Space.lg, vertical = Space.md), verticalArrangement = Arrangement.spacedBy(Space.md)) {
            Text(if (initial == null) "Highlight" else "Edit highlight")
            Text("“${text.trim()}”", color = c.muted, maxLines = 4, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                BookMarks.HIGHLIGHT_COLORS.forEach { hex ->
                    val tint = androidx.compose.ui.graphics.Color(AndroidColor.parseColor(hex))
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(tint)
                            .border(if (hex == color) 3.dp else 1.dp, if (hex == color) c.text else c.border, CircleShape)
                            .clickable(role = Role.RadioButton) { color = hex }
                            .semantics { contentDescription = "Colour $hex" }
                    )
                }
            }
            TextInput(
                note,
                { note = it },
                "Add a note (optional)",
                Modifier.fillMaxWidth(),
                singleLine = false,
                minHeight = 72.dp,
                filled = true,
                maxLength = 2000
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                TomoButton("Save", { onSave(color, note.trim()) })
                if (onDelete != null) TomoButton("Delete", { onDelete() }, kind = ButtonKind.DANGER)
                TomoButton("Cancel", { onClose() }, kind = ButtonKind.SECONDARY)
            }
        }
    }
}

/** The "Highlights & notes" list in the contents sheet. */
@Composable
internal fun HighlightsList(list: List<Highlight>, onOpen: (Highlight) -> Unit, onEdit: (Highlight) -> Unit, onExport: () -> Unit) {
    val c = Tomo.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.lg, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Highlights", Modifier.weight(1f), color = c.text, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        Text(
            "Export",
            Modifier.clickable(role = Role.Button, onClick = onExport).padding(8.dp),
            color = c.primary,
            fontWeight = FontWeight.SemiBold
        )
    }
    list.forEach { h ->
        val tint = androidx.compose.ui.graphics.Color(runCatching { AndroidColor.parseColor(h.color) }.getOrDefault(AndroidColor.YELLOW))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.Button) {
                onOpen(h)
            }.padding(horizontal = Space.lg, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(tint))
            Column(Modifier.weight(1f)) {
                Text(h.text.trim(), color = c.text, maxLines = 3, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                if (!h.note.isNullOrBlank()) {
                    Text(
                        h.note.orEmpty(),
                        color = c.muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 13.sp
                    )
                }
            }
            Box(
                Modifier.size(36.dp).clickable(role = Role.Button) { onEdit(h) }.semantics { contentDescription = "Edit highlight" },
                contentAlignment = Alignment.Center
            ) { Icon("create-outline", 18.dp, c.faint) }
        }
    }
}

private class Hit(val locator: Locator, val before: String, val match: String, val after: String)

/** Full-text search of the book: matches in reading order, each with the words around it. */
@OptIn(ExperimentalReadiumApi::class)
@Composable
internal fun SearchSheet(pub: Publication, onGo: (Locator) -> Unit, onClose: () -> Unit) {
    val c = Tomo.colors
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    var query by remember { mutableStateOf("") }
    var run by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<Hit>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(run) {
        if (run.isBlank()) return@LaunchedEffect
        searching = true
        failed = null
        hits = emptyList()
        val found = ArrayList<Hit>()
        try {
            val iterator = pub.search(run)
            if (iterator == null) {
                failed = "This book can't be searched."
            } else {
                try {
                    while (found.size < 300) {
                        val page = iterator.next().getOrNull() ?: break
                        page.locators.forEach { l ->
                            found +=
                                Hit(l, l.text.before.orEmpty().takeLast(40), l.text.highlight.orEmpty(), l.text.after.orEmpty().take(60))
                        }
                        hits = found.toList()
                        delay(1)
                    }
                } finally {
                    iterator.close()
                }
            }
        } catch (e: Exception) {
            failed = e.message ?: "The search failed."
        }
        searching = false
    }
    TomoSheet(onClose = onClose) {
        Column(Modifier.padding(horizontal = Space.lg, vertical = Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            TextInput(
                query,
                { query = it },
                "Search in this book",
                Modifier.fillMaxWidth(),
                autoFocus = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onSubmit = {
                    keyboard?.hide()
                    run = query.trim()
                }
            )
            when {
                failed != null -> Text(failed.orEmpty(), color = c.danger)

                searching && hits.isEmpty() -> Text("Searching…", color = c.muted)

                run.isNotEmpty() && !searching && hits.isEmpty() -> Text("No matches for “$run”.", color = c.muted)

                hits.isNotEmpty() -> Text(
                    "${hits.size}${if (hits.size >= 300) "+" else ""} matches${if (searching) " so far…" else ""}",
                    color = c.muted,
                    fontSize = 13.sp
                )
            }
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(hits) { h ->
                    Column(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { onGo(h.locator) }.padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        h.locator.title?.let { Text(it, color = c.faint, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        Text(
                            androidx.compose.ui.text.buildAnnotatedString {
                                append("…" + h.before)
                                pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = c.primary))
                                append(h.match)
                                pop()
                                append(h.after + "…")
                            },
                            color = c.text,
                            fontSize = 14.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
