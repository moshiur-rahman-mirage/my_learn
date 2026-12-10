package com.mylearn.tracker.ui.screens

import android.content.Context
import android.content.ContextWrapper
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.prefs.BookFlow
import com.mylearn.tracker.data.prefs.BookMargin
import com.mylearn.tracker.data.prefs.OnOff
import com.mylearn.tracker.data.repo.Reading
import com.mylearn.tracker.domain.BookMarks
import com.mylearn.tracker.domain.Bookmark
import com.mylearn.tracker.domain.Highlight
import com.mylearn.tracker.domain.LibraryBook
import com.mylearn.tracker.domain.MobiToEpub
import com.mylearn.tracker.domain.OtherBooksToEpub
import com.mylearn.tracker.ui.components.Chrome
import com.mylearn.tracker.ui.components.EmptyState
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.ReaderPage
import com.mylearn.tracker.ui.components.TomoSheet
import com.mylearn.tracker.ui.components.chromeFor
import com.mylearn.tracker.ui.components.readerPage
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import org.json.JSONObject
import org.readium.adapter.pdfium.document.PdfiumDocumentFactory
import org.readium.adapter.pdfium.navigator.PdfiumEngineProvider
import org.readium.r2.navigator.DecorableNavigator
import org.readium.r2.navigator.Navigator
import org.readium.r2.navigator.SelectableNavigator
import org.readium.r2.navigator.epub.EpubNavigatorFactory
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.navigator.pdf.PdfNavigatorFactory
import org.readium.r2.navigator.pdf.PdfNavigatorFragment
import org.readium.r2.navigator.preferences.TextAlign
import org.readium.r2.navigator.preferences.Theme
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.positions
import org.readium.r2.shared.util.asset.AssetRetriever
import org.readium.r2.shared.util.http.DefaultHttpClient
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.DefaultPublicationParser

private tailrec fun Context.fragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.fragmentActivity()
    else -> null
}

/** A selection waiting to become a highlight, or a saved highlight being edited. */
private class HlTarget(val locator: Locator?, val text: String, val existing: Highlight?)

/** Formats the app turns into an EPUB before opening. */
private val CONVERTED = setOf("mobi", "fb2", "cbz")

private class Opened(val publication: Publication, val start: Locator?)

@OptIn(ExperimentalReadiumApi::class)
private suspend fun openEpub(context: Context, book: LibraryBook): Opened = withContext(Dispatchers.IO) {
    val http = DefaultHttpClient()
    val retriever = AssetRetriever(context.contentResolver, http)
    val opener = PublicationOpener(DefaultPublicationParser(context, http, retriever, PdfiumDocumentFactory(context)))
    var file = AppGraph.books.bookFile(book)
    if (book.format in CONVERTED) {
        // Readium cannot read these, so it opens an EPUB made from the book (kept in the cache, rebuilt when the book changes)
        val epub = File(context.cacheDir, "mobi/${book.id}.epub")
        if (!epub.exists() || epub.lastModified() < file.lastModified()) {
            try {
                when (book.format) {
                    "fb2" -> OtherBooksToEpub.fromFb2(file, epub)
                    "cbz" -> OtherBooksToEpub.fromCbz(file, epub)
                    else -> MobiToEpub.convert(file, epub)
                }
            } catch (e: MobiToEpub.Unsupported) {
                error(e.message ?: "This book could not be converted.")
            }
        }
        file = epub
    }
    val asset = retriever.retrieve(file).getOrNull() ?: error("This file could not be read.")
    val publication = opener.open(asset, allowUserInteraction = false).getOrNull() ?: error("This book could not be opened.")
    // the saved spot: the exact locator when this app saved one, else the fraction read mapped onto the book's positions
    val saved = (book.record["locator"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        ?.let { runCatching { Locator.fromJSON(JSONObject(it)) }.getOrNull() }
    val start = saved ?: book.fraction.takeIf { it > 0.0 && it < 0.995 }?.let { f ->
        val all = publication.positions()
        all.getOrNull((f * all.size).toInt().coerceIn(0, all.size - 1))
    }
    Opened(publication, start)
}

/** An EPUB opened with the Readium toolkit; the reading position is saved with every page turn (book/[id].tsx). */
@OptIn(ExperimentalReadiumApi::class)
@Composable
fun BookScreen(id: String) {
    val c = Tomo.colors
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val library = AppGraph.books
    val books by library.books.collectAsStateWithLifecycle()
    val prefs by AppGraph.prefs.prefs.collectAsStateWithLifecycle()
    var loaded by remember { mutableStateOf(library.loaded) }
    LaunchedEffect(Unit) {
        if (!library.loaded) withContext(AppGraph.io) { library.load() }
        loaded = true
    }
    if (!loaded) {
        Loading()
        return
    }
    val book = books.firstOrNull { it.id == id }
    if (book == null || book.format == "audio") {
        EmptyState("Book not found", message = "It may have been removed from the library.", icon = "book-outline")
        return
    }
    val page = readerPage(prefs.readingTheme, androidx.compose.foundation.isSystemInDarkTheme())
    val ui = chromeFor(prefs.accent, page)
    LightStatusIcons(page == ReaderPage.NIGHT)
    val isPdf = book.format == "pdf"
    if (book.format != "epub" && book.format !in CONVERTED && !isPdf) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
            Header(ui, book.title.ifEmpty { book.fileName }, null) { navigator.back() }
            EmptyState(
                "${book.format.uppercase()} books are not supported yet",
                message = "This format is not supported.",
                icon = "construct-outline"
            )
        }
        return
    }
    com.mylearn.tracker.ui.components.TrackReadingTime(book.id)
    val activity = remember(context) { context.fragmentActivity() }
    var opened by remember(id) { mutableStateOf<Opened?>(null) }
    var error by remember(id) { mutableStateOf<String?>(null) }
    LaunchedEffect(id) {
        try {
            opened = openEpub(context, book)
        } catch (e: Exception) {
            error = e.message ?: "This book could not be opened."
        }
    }
    val pub = opened?.publication
    var showToc by remember { mutableStateOf(false) }
    var fraction by remember { mutableStateOf(book.fraction.toFloat()) }
    var chapter by remember { mutableStateOf("") }
    var clock by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val fmt = java.time.format.DateTimeFormatter.ofLocalizedTime(java.time.format.FormatStyle.SHORT)
        val battery = context.getSystemService(android.os.BatteryManager::class.java)
        while (true) {
            val level = battery?.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            clock = java.time.LocalTime.now().format(fmt) + if (level in 0..100) " · $level%" else ""
            delay(30_000)
        }
    }
    var loc by remember { mutableStateOf<Locator?>(null) }
    val pref = EpubPreferences(
        fontSize = prefs.textScale,
        theme = when (page) {
            ReaderPage.NIGHT -> Theme.DARK
            ReaderPage.SEPIA -> Theme.SEPIA
            ReaderPage.PAPER -> Theme.LIGHT
        },
        // the reading settings (Settings > Reading): pages or one long scroll, margins, justified text
        scroll = prefs.bookFlow == BookFlow.SCROLLED,
        pageMargins = when (prefs.bookMargin) {
            BookMargin.NARROW -> 0.5
            BookMargin.NORMAL -> 1.0
            BookMargin.WIDE -> 1.75
        },
        textAlign = if (prefs.bookJustify == OnOff.ON) TextAlign.JUSTIFY else null,
        publisherStyles = prefs.bookJustify == OnOff.OFF
    )
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val frag = remember(id) { mutableStateOf<Navigator?>(null) }
    var target by remember(id) { mutableStateOf<HlTarget?>(null) }
    var searching by remember(id) { mutableStateOf(false) }
    val highlights = remember(book.record["highlights"]) { BookMarks.cleanHighlights(book.record["highlights"]) }
    val selectionMenu = remember(id) {
        SelectionMenu {
            scope.launch {
                val sel = (frag.value as? SelectableNavigator)?.currentSelection() ?: return@launch
                target = HlTarget(sel.locator, sel.locator.text.highlight.orEmpty(), null)
                (frag.value as? SelectableNavigator)?.clearSelection()
            }
        }
    }

    Column(Modifier.fillMaxSize().background(ui.bg).windowInsetsPadding(WindowInsets.statusBars)) {
        val marks = BookMarks.cleanBookmarks(book.record["bookmarks"])
        val here = fraction.toDouble()
        val near = marks.firstOrNull { Math.abs(it.fraction - here) < 0.004 }
        Header(
            ui,
            book.title.ifEmpty { book.fileName },
            if (pub != null) ({ showToc = true }) else null,
            onSearch = if (pub != null && !isPdf) ({ searching = true }) else null,
            marked = near != null,
            onMark = if (pub != null && loc != null) {
                {
                    val l = loc!!
                    val list = if (near != null) {
                        BookMarks.removeBookmark(marks, near.id)
                    } else {
                        BookMarks.toggleBookmark(
                            marks,
                            l.toJSON().toString(),
                            chapter.ifEmpty {
                                "Bookmark"
                            },
                            here,
                            System.currentTimeMillis()
                        )
                    }
                    scope.launch(Dispatchers.IO) { library.setBookmarks(id, list) }
                }
            } else {
                null
            }
        ) { navigator.back() }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val err = error
            if (err != null) {
                EmptyState("Couldn’t open this book", message = err, icon = "alert-circle-outline")
            } else if (pub == null || activity == null) {
                Loading()
            } else {
                val containerId = remember { View.generateViewId() }
                val factory = remember(pub) {
                    if (isPdf) {
                        PdfNavigatorFactory(pub, PdfiumEngineProvider()).createFragmentFactory(opened?.start)
                    } else {
                        EpubNavigatorFactory(pub).createFragmentFactory(
                            initialLocator = opened?.start,
                            initialPreferences = pref,
                            configuration = EpubNavigatorFragment.Configuration(selectionActionModeCallback = selectionMenu)
                        )
                    }
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx -> FragmentContainerView(ctx).apply { this.id = containerId } }
                )
                DisposableEffect(pub) {
                    val fm = activity.supportFragmentManager
                    fm.fragmentFactory = factory
                    fm.beginTransaction().replace(
                        containerId,
                        if (isPdf) PdfNavigatorFragment::class.java else EpubNavigatorFragment::class.java,
                        null,
                        "epub"
                    ).commitNowAllowingStateLoss()
                    frag.value = fm.findFragmentByTag("epub") as? Navigator
                    onDispose {
                        fm.findFragmentByTag("epub")?.let { fm.beginTransaction().remove(it).commitNowAllowingStateLoss() }
                        frag.value = null
                    }
                }
                val f = frag.value
                LaunchedEffect(f, pref) { (f as? EpubNavigatorFragment)?.submitPreferences(pref) }
                LaunchedEffect(f, highlights) {
                    (f as? DecorableNavigator)?.applyDecorations(decorationsOf(highlights), HIGHLIGHT_GROUP)
                }
                DisposableEffect(f, highlights) {
                    val nav = f as? DecorableNavigator
                    val listener = object : DecorableNavigator.Listener {
                        override fun onDecorationActivated(event: DecorableNavigator.OnActivatedEvent): Boolean {
                            highlights.firstOrNull { highlightId(it) == event.decoration.id }?.let {
                                target = HlTarget(locatorOf(it), it.text, it)
                            }
                            return true
                        }
                    }
                    nav?.addDecorationListener(HIGHLIGHT_GROUP, listener)
                    onDispose { nav?.removeDecorationListener(listener) }
                }
                LaunchedEffect(f) {
                    val nav = f ?: return@LaunchedEffect
                    var lastSave = 0L
                    // learn your speed (EPUB only): the words really passed between two page positions, over the time they took
                    val count = if (isPdf) null else withContext(Dispatchers.IO) { runCatching { EpubWords.of(pub) }.getOrNull() }
                    var anchorWords = -1.0
                    var anchorAt = 0L
                    var words = 0.0
                    var seconds = 0.0
                    fun flush() {
                        val w = words.toInt()
                        val s = seconds
                        words = 0.0
                        seconds = 0.0
                        if (w >= 80) AppGraph.scope.launch { runCatching { AppGraph.write { Reading.recordReading(it, w, s) } } }
                    }
                    try {
                        nav.currentLocator.collectLatest { here ->
                            loc = here
                            val now0 = System.currentTimeMillis()
                            val at = count?.wordsBefore(here)
                            if (at != null) {
                                val dw = at - anchorWords
                                val dt = (now0 - anchorAt) / 1000.0
                                if (anchorWords < 0 || dw < 0 || dw > 2500) {
                                    anchorWords = at
                                    anchorAt = now0
                                } else if (dt >= 5.0) {
                                    if (dt <= 300.0 && dw > 0) {
                                        words += dw
                                        seconds += dt
                                        if (words >= 600) flush()
                                    }
                                    anchorWords = at
                                    anchorAt = now0
                                }
                            }
                            val p = here.locations.totalProgression ?: return@collectLatest
                            fraction = p.toFloat()
                            chapter = here.title ?: ""
                            delay(1500) // saved once the page has stayed a moment
                            val now = System.currentTimeMillis()
                            lastSave = now
                            withContext(AppGraph.io) {
                                library.update(
                                    id,
                                    mapOf(
                                        "locator" to JsonPrimitive(here.toJSON().toString()),
                                        "fraction" to JsonPrimitive(p),
                                        "openedAt" to JsonPrimitive(now)
                                    )
                                )
                            }
                        }
                    } finally {
                        flush()
                    }
                }
            }
        }
        if (prefs.bookInfoLine == OnOff.ON) {
            Row(
                Modifier.fillMaxWidth().height(28.dp).padding(horizontal = Space.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    chapter,
                    color = ui.muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text("$clock  ·  ${Math.round(fraction * 100)}%", color = ui.muted, fontSize = 12.sp)
            }
        }
    }
    BookSheets(
        pub,
        book,
        highlights,
        target,
        searching,
        onTarget = { target = it },
        onSearching = { searching = it },
        onGo = { l -> scope.launch { frag.value?.go(l, animated = false) } },
        onSave = { list -> scope.launch(Dispatchers.IO) { library.setHighlights(id, list) } }
    )
    if (showToc && pub != null) {
        TomoSheet(onClose = { showToc = false }) {
            Column {
                val saved = BookMarks.cleanBookmarks(book.record["bookmarks"])
                if (saved.isNotEmpty()) {
                    Text(
                        "Bookmarks",
                        Modifier.padding(horizontal = Space.lg, vertical = Space.sm),
                        color = c.text,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    saved.forEach { m ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clickable(role = Role.Button) {
                                    showToc = false
                                    scope.launch { openMark(pub, frag.value, m) }
                                }
                                .padding(horizontal = Space.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.md)
                        ) {
                            Icon("bookmark", 18.dp, c.primary)
                            Text(m.label, Modifier.weight(1f), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${Math.round(m.fraction * 100)}%", color = c.muted, fontSize = 13.sp)
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clickable(role = Role.Button) {
                                        scope.launch(Dispatchers.IO) { library.setBookmarks(id, BookMarks.removeBookmark(saved, m.id)) }
                                    }
                                    .semantics { contentDescription = "Delete bookmark" },
                                contentAlignment = Alignment.Center
                            ) { Icon("trash-outline", 18.dp, c.faint) }
                        }
                    }
                }
                if (highlights.isNotEmpty()) {
                    HighlightsList(
                        highlights,
                        onOpen = { h ->
                            showToc = false
                            locatorOf(h)?.let { l -> scope.launch { frag.value?.go(l, animated = false) } }
                        },
                        onEdit = { h ->
                            showToc = false
                            target = HlTarget(locatorOf(h), h.text, h)
                        },
                        onExport = {
                            val send = android.content.Intent(android.content.Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(android.content.Intent.EXTRA_TEXT, exportText(book.title, book.author, highlights))
                            context.startActivity(android.content.Intent.createChooser(send, "Export highlights"))
                        }
                    )
                }
                val flat = remember(pub) { flattenToc(pub.tableOfContents, 0) }
                Text(
                    "Contents",
                    Modifier.padding(horizontal = Space.lg, vertical = Space.sm),
                    color = c.text,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
                if (flat.isEmpty()) {
                    Text("This book has no table of contents.", Modifier.padding(Space.lg), color = c.muted)
                }
                LazyColumn(Modifier.heightIn(max = 480.dp)) {
                    itemsIndexed(flat) { _, (link, depth) ->
                        Text(
                            link.title ?: link.href.toString(),
                            Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) {
                                    showToc = false
                                    frag.value?.go(link, animated = false)
                                }
                                .heightIn(min = 44.dp)
                                .padding(start = Space.lg + (depth * 16).dp, end = Space.lg, top = 12.dp, bottom = 12.dp),
                            color = c.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BookSheets(
    pub: Publication?,
    book: LibraryBook,
    highlights: List<Highlight>,
    target: HlTarget?,
    searching: Boolean,
    onTarget: (HlTarget?) -> Unit,
    onSearching: (Boolean) -> Unit,
    onGo: (Locator) -> Unit,
    onSave: (List<Highlight>) -> Unit
) {
    if (target != null) {
        HighlightSheet(
            target.text,
            target.existing,
            onSave = { color, note ->
                val loc = target.locator
                val key = target.existing?.cfi ?: loc?.toJSON()?.toString()
                if (key != null) {
                    val h = Highlight(key, target.text, color, System.currentTimeMillis(), note.ifEmpty { null })
                    onSave(BookMarks.addHighlight(highlights, h))
                }
                onTarget(null)
            },
            onDelete = target.existing?.let { old ->
                {
                    onSave(BookMarks.removeHighlight(highlights, old.cfi))
                    onTarget(null)
                }
            },
            onClose = { onTarget(null) }
        )
    }
    if (searching && pub != null) {
        SearchSheet(pub, onGo = {
            onSearching(false)
            onGo(it)
        }, onClose = { onSearching(false) })
    }
}

/** Goes to a bookmark: its saved locator, or (for a mark from another build) the fraction of the book. */
@OptIn(ExperimentalReadiumApi::class)
private suspend fun openMark(pub: Publication, nav: Navigator?, m: Bookmark) {
    nav ?: return
    val exact = runCatching { Locator.fromJSON(JSONObject(m.cfi)) }.getOrNull()
    val target = exact ?: pub.positions().let { all -> all.getOrNull((m.fraction * all.size).toInt().coerceIn(0, all.size - 1)) }
    if (target != null) nav.go(target, animated = false)
}

private fun flattenToc(list: List<Link>, depth: Int): List<Pair<Link, Int>> =
    list.flatMap { listOf(it to depth) + flattenToc(it.children, depth + 1) }

@Composable
private fun Header(
    c: Chrome,
    title: String,
    onToc: (() -> Unit)?,
    onSearch: (() -> Unit)? = null,
    marked: Boolean = false,
    onMark: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = Space.sm), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.height(44.dp).heightIn(min = 44.dp).clickable(role = Role.Button, onClick = onBack).padding(horizontal = 10.dp)
                .semantics { contentDescription = "Back" },
            contentAlignment = Alignment.Center
        ) { Icon("chevron-back", 24.dp, c.fg) }
        Text(title, Modifier.weight(1f), color = c.fg, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (onSearch != null) {
            Box(
                Modifier.height(44.dp).clickable(role = Role.Button, onClick = onSearch).padding(horizontal = 12.dp)
                    .semantics { contentDescription = "Search in this book" },
                contentAlignment = Alignment.Center
            ) { Icon("search", 22.dp, c.fg) }
        }
        if (onMark != null) {
            Box(
                Modifier.height(44.dp).clickable(role = Role.Button, onClick = onMark).padding(horizontal = 12.dp)
                    .semantics { contentDescription = if (marked) "Remove bookmark" else "Bookmark this page" },
                contentAlignment = Alignment.Center
            ) { Icon(if (marked) "bookmark" else "bookmark-outline", 22.dp, c.fg) }
        }
        if (onToc != null) {
            Box(
                Modifier.height(44.dp).clickable(role = Role.Button, onClick = onToc).padding(horizontal = 12.dp)
                    .semantics { contentDescription = "Contents" },
                contentAlignment = Alignment.Center
            ) { Icon("list", 22.dp, c.fg) }
        }
    }
}

/** Words in each chapter file of an EPUB, to tell how many words lie before a reading position. */
@OptIn(ExperimentalReadiumApi::class)
private class EpubWords(private val hrefs: List<String>, private val words: IntArray) {
    private val before = LongArray(words.size + 1).also { for (i in words.indices) it[i + 1] = it[i] + words[i] }

    /** The words before this position in the book (null when the chapter is unknown). */
    fun wordsBefore(l: Locator): Double? {
        val i = hrefs.indexOf(l.href.toString().substringBefore('#'))
        if (i < 0) return null
        return before[i] + (l.locations.progression ?: 0.0).coerceIn(0.0, 1.0) * words[i]
    }

    companion object {
        private val SKIP = Regex("""(?is)<(script|style|head)\b.*?</\1>""")
        private val TAG = Regex("(?s)<[^>]*>")
        private val WORD = Regex("""[\p{L}\p{N}][\p{L}\p{N}'’-]*""")

        suspend fun of(pub: Publication): EpubWords {
            val hrefs = ArrayList<String>()
            val counts = ArrayList<Int>()
            for (link in pub.readingOrder) {
                val html = pub.get(link)?.read()?.getOrNull()?.let { String(it, Charsets.UTF_8) }.orEmpty()
                val text = TAG.replace(SKIP.replace(html, " "), " ")
                hrefs.add(link.url().toString().substringBefore('#'))
                counts.add(WORD.findAll(text).count())
            }
            return EpubWords(hrefs, counts.toIntArray())
        }
    }
}
