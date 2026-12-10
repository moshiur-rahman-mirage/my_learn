package com.mylearn.tracker.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.files.LibraryMode
import com.mylearn.tracker.data.files.LibraryView
import com.mylearn.tracker.data.files.LibraryViewStore
import com.mylearn.tracker.domain.Audio
import com.mylearn.tracker.domain.BookFormat
import com.mylearn.tracker.domain.FormatFilter
import com.mylearn.tracker.domain.LibraryBook
import com.mylearn.tracker.domain.LibraryList
import com.mylearn.tracker.domain.SortKey
import com.mylearn.tracker.ui.components.ActionSheet
import com.mylearn.tracker.ui.components.Chip
import com.mylearn.tracker.ui.components.EmptyState
import com.mylearn.tracker.ui.components.GradientTile
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.LibraryHeader
import com.mylearn.tracker.ui.components.LibraryTab
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.SearchField
import com.mylearn.tracker.ui.components.SheetAction
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun formatSize(n: Long) = when {
    n >= 1_048_576 -> "%.1f MB".format(java.util.Locale.US, n / 1_048_576.0)
    n > 0 -> "${maxOf(1L, Math.round(n / 1024.0))} KB"
    else -> ""
}

private fun progressText(b: LibraryBook, pct: Int, done: Boolean): String {
    val duration = b.audio?.durationMs ?: 0L
    return if (done) {
        "Finished"
    } else if (b.format == BookFormat.AUDIO && duration > 0) {
        Audio.formatLeft(duration - (b.audio?.positionMs ?: 0L))
    } else {
        "$pct%"
    }
}

private fun stateWord(b: LibraryBook, pct: Int, done: Boolean): String = when {
    done -> "finished"
    b.format == BookFormat.AUDIO -> if ((b.audio?.durationMs ?: 0L) > 0) progressText(b, pct, done) else "$pct% played"
    else -> "$pct% read"
}

private val FORMATS = listOf(
    FormatFilter.ALL to "All",
    FormatFilter.EPUB to "EPUB",
    FormatFilter.PDF to "PDF",
    FormatFilter.MOBI to "MOBI",
    FormatFilter.AUDIO to "Audio",
    FormatFilter.OTHER to "Other"
)
private val SORTS = listOf(SortKey.RECENT to "Recent", SortKey.TITLE to "Title", SortKey.PROGRESS to "Progress")

private fun displayName(context: Context, uri: Uri): String? =
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    }

/** The library of e-books and audiobooks kept on this phone only (books.tsx). */
@Composable
fun BooksScreen() {
    val c = Tomo.colors
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val alerts = com.mylearn.tracker.ui.components.LocalAlerts.current
    val scope = rememberCoroutineScope()
    val library = AppGraph.books
    val books by library.books.collectAsStateWithLifecycle()
    var loaded by remember { mutableStateOf(library.loaded) }
    var adding by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf<LibraryBook?>(null) }
    var sortOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val viewStore = remember { LibraryViewStore(context.filesDir) }
    var view by remember { mutableStateOf(LibraryView()) }
    LaunchedEffect(Unit) {
        withContext(AppGraph.io) {
            if (!library.loaded) library.load()
            view = viewStore.load()
        }
        loaded = true
    }
    fun setView(v: LibraryView) {
        view = v
        scope.launch(Dispatchers.IO) { viewStore.save(v) }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty() || adding > 0) return@rememberLauncherForActivityResult
        adding = uris.size
        scope.launch {
            val failures = mutableListOf<String>()
            for (uri in uris) {
                val name = displayName(context, uri) ?: "book"
                try {
                    withContext(Dispatchers.IO) {
                        val size = context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: 0L
                        library.add(name, size) { dest ->
                            val input =
                                context.contentResolver.openInputStream(uri) ?: throw IllegalStateException("Could not open “$name”.")
                            input.use { i -> dest.outputStream().use { o -> i.copyTo(o) } }
                        }
                    }
                } catch (e: Exception) {
                    failures += e.message ?: "“$name” could not be added."
                }
            }
            adding = 0
            if (failures.isNotEmpty()) {
                alerts.show(
                    if (failures.size ==
                        uris.size
                    ) {
                        "Nothing was added"
                    } else {
                        "Some files were skipped"
                    },
                    failures.joinToString("\n\n")
                )
            }
        }
    }
    val add = { picker.launch(arrayOf("*/*")) }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val header = @Composable {
        LibraryHeader(
            title = "Library",
            active = LibraryTab.BOOKS,
            onSwitch = { if (it == LibraryTab.SAVED) navigator.replace(Routes.SAVED) },
            onAdd = add,
            addLabel = "Add book or audiobook",
            topInset = top
        )
    }
    if (!loaded) {
        Column(Modifier.fillMaxSize()) {
            header()
            Loading()
        }
        return
    }

    val sorted by remember(books, view, query) { derivedStateOf { LibraryList.filterSort(books, view.format, query, view.sort) } }
    val dups = remember(books) { LibraryList.duplicateIds(books) }
    // only the formats this library really holds, so a library of one kind shows no filter row at all
    val formats = remember(books, view.format) {
        FORMATS.filter { (k, _) ->
            k == FormatFilter.ALL || k == view.format ||
                LibraryList.filterSort(books, k, "", SortKey.RECENT).isNotEmpty()
        }
    }
    val grid = view.mode == LibraryMode.GRID
    val open = { b: LibraryBook -> navigator.go(if (b.format == BookFormat.AUDIO) Routes.audio(b.id) else Routes.book(b.id)) }

    Column(Modifier.fillMaxSize()) {
        header()
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = Space.lg, end = Space.lg, bottom = Space.xl * 2),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    if (adding > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                            Icon("hourglass-outline", 18.dp, c.muted)
                            Text(
                                "Adding ${if (adding == 1) "a file" else "$adding files"}… large files take a moment.",
                                color = c.muted,
                                fontSize = 13.sp
                            )
                        }
                    }
                    if (books.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                            SearchField(query, {
                                query = it
                            }, "Search title or author", Modifier.weight(1f), label = "Search books by title or author")
                            RoundButton("swap-vertical", "Sort by ${SORTS.first { it.first == view.sort }.second}") { sortOpen = true }
                            RoundButton(
                                if (grid) "list" else "grid-outline",
                                if (grid) "Switch to list view" else "Switch to grid view"
                            ) { setView(view.copy(mode = if (grid) LibraryMode.LIST else LibraryMode.GRID)) }
                        }
                        if (formats.size > 2 || view.format != FormatFilter.ALL) {
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(Space.sm)
                            ) {
                                formats.forEach { (k, l) -> Chip(l, view.format == k, { setView(view.copy(format = k)) }) }
                            }
                        }
                    }
                }
            }
            if (sorted.isEmpty()) {
                item {
                    if (books.isNotEmpty()) {
                        EmptyState("No matching items", message = "Try another search or filter.", icon = "search-outline")
                    } else {
                        EmptyState(
                            "No books or audiobooks yet",
                            message =
                                "Add EPUB, MOBI, AZW3, PDF, FB2 or CBZ books, or audio files (M4B, M4A, MP3, AAC, OGG, OPUS, FLAC, WAV), " +
                                    "from your phone. They stay on this phone only and are not synced.",
                            icon = "bookmarks-outline",
                            action = { TomoButton("Add a book or audiobook", { add() }, busy = adding > 0) }
                        )
                    }
                }
            } else if (grid) {
                items(sorted.chunked(3), key = { it.first().id }) { rowBooks ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                        rowBooks.forEach { b -> BookTile(b, b.id in dups, { open(b) }, { menu = b }, Modifier.weight(1f)) }
                        repeat(3 - rowBooks.size) { Box(Modifier.weight(1f)) }
                    }
                }
            } else {
                items(sorted, key = { it.id }) { b -> BookRow(b, b.id in dups, { open(b) }, { menu = b }) }
            }
        }
    }

    ActionSheet(
        visible = sortOpen,
        title = "Sort by",
        onClose = { sortOpen = false },
        actions = SORTS.map { (k, l) ->
            SheetAction(l, if (view.sort == k) "radio-button-on" else "radio-button-off") { setView(view.copy(sort = k)) }
        }
    )
    val m = menu
    ActionSheet(
        visible = m != null,
        title = m?.let { it.title.ifEmpty { it.fileName } },
        onClose = { menu = null },
        actions = if (m == null) {
            emptyList()
        } else {
            listOf(
                if (LibraryList.isFinished(m)) {
                    SheetAction("Mark as unread", "refresh-outline") { scope.launch(Dispatchers.IO) { library.setFinished(m.id, false) } }
                } else {
                    SheetAction("Mark as finished", "checkmark-done-outline") {
                        scope.launch(Dispatchers.IO) { library.setFinished(m.id, true) }
                    }
                },
                SheetAction("Remove from library", "trash-outline", destructive = true) {
                    alerts.show(
                        "Remove from library?",
                        "“${m.title.ifEmpty { m.fileName }}” and its reading position will be deleted from this phone.",
                        listOf(
                            com.mylearn.tracker.ui.components.AlertButton("Cancel", cancel = true),
                            com.mylearn.tracker.ui.components.AlertButton("Remove", destructive = true) {
                                com.mylearn.tracker.platform.AudioPlayback.unloadIfCurrent(m.id)
                                scope.launch(Dispatchers.IO) { library.remove(m.id) }
                            }
                        )
                    )
                }
            )
        }
    )
}

@Composable
private fun RoundButton(icon: String, label: String, onClick: () -> Unit) {
    val c = Tomo.colors
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(c.card)
            .border(1.dp, c.border, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) { Icon(icon, 20.dp, c.text) }
}

/** The cover picture, or a tile with the format (a headset for audiobooks). */
@Composable
private fun Cover(book: LibraryBook, pct: Int, modifier: Modifier, textSize: Int) {
    val c = Tomo.colors
    val file = AppGraph.books.coverFile(book)
    val bitmap by produceCover(book.hasCover, file)
    Box(modifier.clip(RoundedCornerShape(8.dp))) {
        val bmp = bitmap
        if (bmp != null) {
            Image(bmp, null, Modifier.fillMaxSize().background(c.track), contentScale = ContentScale.Crop)
        } else {
            GradientTile(c.primary, Modifier.fillMaxSize()) {
                if (book.format == BookFormat.AUDIO) {
                    Icon("headset", (textSize * 2).dp, c.primaryText)
                } else {
                    Text(book.format.uppercase(), color = c.primaryText, fontWeight = FontWeight.Black, fontSize = textSize.sp)
                }
            }
        }
        if (pct > 0) {
            Box(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().height(4.dp).background(androidx.compose.ui.graphics.Color(0x40000000))
            ) {
                Box(Modifier.fillMaxWidth(pct / 100f).height(4.dp).background(c.primaryText))
            }
        }
    }
}

@Composable
private fun produceCover(has: Boolean, file: java.io.File) =
    androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, has, file.lastModified()) {
        value = if (has && file.exists()) {
            withContext(Dispatchers.IO) { BitmapFactory.decodeFile(file.path)?.asImageBitmap() }
        } else {
            null
        }
    }

@Composable
private fun BookRow(book: LibraryBook, dup: Boolean, onOpen: () -> Unit, onMenu: () -> Unit) {
    val c = Tomo.colors
    val pct = Math.round(LibraryList.progressOf(book) * 100).toInt()
    val done = LibraryList.isFinished(book)
    val meta = listOf(if (book.format == BookFormat.AUDIO) "Audiobook" else book.format.uppercase(), formatSize(book.size))
        .filter { it.isNotEmpty() }.joinToString(" · ")
    val label = "${book.title.ifEmpty { book.fileName }}${if (book.author.isNotEmpty()) " by ${book.author}" else ""}, " +
        stateWord(book, pct, done) + if (dup) ", possible duplicate" else ""
    com.mylearn.tracker.ui.components.Card(
        Modifier
            .combinedClickable(role = Role.Button, onClick = onOpen, onLongClick = onMenu)
            .semantics { contentDescription = label }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
            Cover(book, if (done) 100 else pct, Modifier.size(56.dp, 80.dp), 13)
            Column(Modifier.weight(1f).align(Alignment.CenterVertically), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    book.title.ifEmpty { book.fileName },
                    color = c.text,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (book.author.isNotEmpty()) {
                    Text(
                        book.author,
                        color = c.muted,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(meta + if (dup) " · duplicate" else "", color = c.muted, fontSize = 13.sp, maxLines = 1)
                Row(
                    Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(c.track)) {
                        Box(Modifier.fillMaxWidth(pct / 100f).height(3.dp).background(c.primary))
                    }
                    Text(
                        progressText(book, pct, done),
                        color = if (done) c.primary else c.muted,
                        fontSize = 13.sp,
                        fontWeight = if (done) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
            Box(
                Modifier.size(32.dp).clickable(role = Role.Button, onClick = onMenu).semantics { contentDescription = "Book actions" },
                contentAlignment = Alignment.TopCenter
            ) { Icon("ellipsis-vertical", 20.dp, c.faint) }
        }
    }
}

@Composable
private fun BookTile(book: LibraryBook, dup: Boolean, onOpen: () -> Unit, onMenu: () -> Unit, modifier: Modifier) {
    val c = Tomo.colors
    val pct = Math.round(LibraryList.progressOf(book) * 100).toInt()
    val done = LibraryList.isFinished(book)
    val label = "${book.title.ifEmpty { book.fileName }}${if (book.author.isNotEmpty()) " by ${book.author}" else ""}, " +
        stateWord(book, pct, done) + if (dup) ", possible duplicate" else ""
    Column(
        modifier
            .combinedClickable(role = Role.Button, onClick = onOpen, onLongClick = onMenu)
            .semantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Cover(book, if (done) 100 else pct, Modifier.fillMaxWidth().aspectRatio(0.7f), 15)
        Text(
            book.title.ifEmpty {
                book.fileName
            },
            color = c.text,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        val extra = listOf(
            if (pct > 0 ||
                done
            ) {
                progressText(book, pct, done)
            } else {
                ""
            },
            if (dup) "duplicate" else ""
        ).filter { it.isNotEmpty() }
        if (extra.isNotEmpty()) Text(extra.joinToString(" · "), color = if (done) c.primary else c.muted, fontSize = 13.sp, maxLines = 1)
    }
}
