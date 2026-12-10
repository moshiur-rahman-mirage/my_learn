package com.mylearn.tracker.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.repo.ArticleScope
import com.mylearn.tracker.data.repo.RuleError
import com.mylearn.tracker.data.repo.SavedArticleRow
import com.mylearn.tracker.data.repo.SavedArticles
import com.mylearn.tracker.data.repo.SavedFolder
import com.mylearn.tracker.data.repo.WakeAlarms
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.QueueItem
import com.mylearn.tracker.ui.components.ActionSheet
import com.mylearn.tracker.ui.components.AlertButton
import com.mylearn.tracker.ui.components.EmptyState
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.FadeIn
import com.mylearn.tracker.ui.components.GradientTile
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.LibraryHeader
import com.mylearn.tracker.ui.components.LibraryTab
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.components.SearchField
import com.mylearn.tracker.ui.components.SheetAction
import com.mylearn.tracker.ui.components.SwipeRow
import com.mylearn.tracker.ui.components.SwipeSide
import com.mylearn.tracker.ui.homes.openReader
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import com.mylearn.tracker.ui.theme.hex
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What is open: Home (every unarchived article), one folder, Unsorted, favourites or the archive. */
private data class SavedView(val scope: ArticleScope, val name: String)

private val HOME = SavedView(ArticleScope.All, "Home")

/** Lead pictures already decoded (null = none, or only a small logo), so scrolling back is instant. */
private val thumbs = HashMap<Long, ImageBitmap?>()

/** Reading minutes per article, for the data version they were counted at: any change may change the text. */
private val minutesCache = HashMap<Long, Int?>()
private var minutesVersion = -1L

private val TILE_COLORS = listOf("#d81b60", "#3949ab", "#00897b", "#f4511e", "#6d4c41", "#8e24aa", "#546e7a")

private val COMPANY = Regex(",?\\s+(Inc|LLC|Ltd|Corp|Co)\\.?$", RegexOption.IGNORE_CASE)
private val SAVED_DAY = Regex("saved (\\d{4})-(\\d\\d)-(\\d\\d)")

/** "Medium · saved 2026-12-07" -> site and a relative day. */
private fun metaOf(description: String?): Pair<String, String> {
    val parts = (description ?: "").split(" · ")
    val raw = parts[0].takeIf { it.isNotEmpty() && !it.startsWith("saved ") && it != "link only" } ?: ""
    // "Wikimedia Foundation, Inc." -> "Wikimedia Foundation"; keep the line short enough for the day and reading time
    val trimmed = raw.replace(COMPANY, "").removePrefix("Encyclopedia ")
    val site = if (trimmed.length > 20) "${trimmed.take(19).trimEnd()}…" else trimmed
    val m = SAVED_DAY.find(description ?: "") ?: return site to ""
    val then = LocalDate.of(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
    val today = LocalDate.parse(Dates.today())
    val diff = ChronoUnit.DAYS.between(then, today)
    val locale = Locale.getDefault()
    val whenText = when {
        diff <= 0 -> "today"

        diff == 1L -> "yesterday"

        diff < 7 -> "$diff days ago"

        else -> {
            val skeleton = if (then.year == today.year) "dMMM" else "dMMMyyyy"
            then.format(DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, skeleton), locale))
        }
    }
    return site to whenText
}

/** A data: URI decoded small, when it is a real photo; a small or very narrow picture is a site logo. */
private fun decodeLead(uri: String): ImageBitmap? {
    val bytes = Base64.decode(uri.substringAfter(','), Base64.DEFAULT)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    val w = bounds.outWidth
    val h = bounds.outHeight
    if (w < 400 || h < 220 || w.toFloat() / h < 1.3f || w.toFloat() / h >= 3f) return null
    var sample = 1
    while (h / (sample * 2) >= 168) sample *= 2
    val bmp: Bitmap =
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
    return bmp.asImageBitmap()
}

/** The lead picture when it is a real photo, else a coloured tile with the site's first letter. */
@Composable
private fun Thumb(id: Long, site: String) {
    val image by produceState(thumbs[id], id) {
        if (thumbs.containsKey(id)) return@produceState
        val t = try {
            AppGraph.read { SavedArticles.thumbnail(it, id) }?.let { withContext(Dispatchers.Default) { decodeLead(it) } }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (thumbs.size > 80) thumbs.clear()
        thumbs[id] = t
        value = t
    }
    val shape = RoundedCornerShape(Tomo.design.radius.md.dp)
    val img = image
    if (img != null) {
        Image(img, null, Modifier.size(84.dp).clip(shape), contentScale = ContentScale.Crop)
        return
    }
    val letter = (site.firstOrNull { it.isLetterOrDigit() && it.code < 128 } ?: '•').uppercaseChar()
    val color = hex(TILE_COLORS[site.sumOf { it.code } % TILE_COLORS.size])
    GradientTile(color, Modifier.size(84.dp).clearAndSetSemantics {}, shape) {
        Text("$letter", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun rememberReadMinutes(id: Long): Int? {
    val version by AppGraph.changed.collectAsStateWithLifecycle()
    val m by produceState(minutesCache[id].takeIf { minutesVersion == version }, id, version) {
        if (minutesVersion != version) {
            minutesCache.clear()
            minutesVersion = version
        }
        if (minutesCache.containsKey(id)) {
            value = minutesCache[id]
            return@produceState
        }
        val v = try {
            AppGraph.read { SavedArticles.readMinutes(it, id) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return@produceState
        }
        if (minutesCache.size > 300) minutesCache.clear()
        minutesCache[id] = v
        value = v
    }
    return m
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArticleRow(item: SavedArticleRow, onOpen: () -> Unit, onMenu: () -> Unit, onArchive: () -> Unit, onFavourite: () -> Unit) {
    val c = Tomo.colors
    val mins = rememberReadMinutes(item.id)
    val (site, whenSaved) = metaOf(item.description)
    val meta = listOfNotNull(
        site.ifEmpty {
            null
        },
        whenSaved.ifEmpty { null },
        mins?.takeIf { it > 0 }?.let { "$it min" }
    ).joinToString(" · ")
    val label =
        item.name + (if (item.done) ", read" else "") + (if (item.favourite) ", favourite" else "") +
            (if (item.archived) ", archived" else "")
    FadeIn {
        SwipeRow(
            right = SwipeSide(if (item.archived) "arrow-undo" else "archive", hex("#00897b"), onArchive),
            left = SwipeSide(if (item.favourite) "star-outline" else "star", hex("#f59e0b"), onFavourite)
        ) {
            Column(Modifier.background(c.bg)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .combinedClickable(role = Role.Button, onLongClick = onMenu, onClick = onOpen)
                        .semantics { contentDescription = label }
                        .padding(vertical = Space.md),
                    horizontalArrangement = Arrangement.spacedBy(Space.md)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            item.name,
                            Modifier.alpha(if (item.done || item.archived) 0.55f else 1f),
                            style = Tomo.type.title.copy(fontSize = 18.sp, lineHeight = 24.sp),
                            color = c.text,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        item.snippet?.let { snippet ->
                            Text(
                                buildAnnotatedString {
                                    for (p in snippet) {
                                        if (p.hit) {
                                            withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = c.text)) {
                                                append(p.text)
                                            }
                                        } else {
                                            append(p.text)
                                        }
                                    }
                                },
                                style = Tomo.type.caption,
                                color = c.muted,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            Modifier.padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (item.favourite) Icon("star", 13.dp, c.primary)
                            if (item.done) Icon("checkmark-circle", 14.dp, c.primary)
                            if (item.duplicate) {
                                Row(
                                    Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .border(1.dp, c.danger, RoundedCornerShape(999.dp))
                                        .combinedClickable(role = Role.Button, onClick = onMenu)
                                        .semantics { contentDescription = "Duplicate of another saved article. Options" }
                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text("Duplicate", style = Tomo.type.caption, color = c.danger, fontWeight = FontWeight.Bold)
                                    Icon("chevron-down", 11.dp, c.danger)
                                }
                            }
                            Text(
                                meta,
                                Modifier.weight(1f),
                                style = Tomo.type.caption,
                                color = c.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .combinedClickable(role = Role.Button, onClick = onMenu)
                                    .semantics { contentDescription = "${item.name} options" },
                                contentAlignment = Alignment.Center
                            ) { Icon("ellipsis-horizontal", 20.dp, c.faint) }
                        }
                    }
                    Thumb(item.id, site)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
            }
        }
    }
}

private sealed interface Naming {
    data object New : Naming

    data class Rename(val id: Long) : Naming
}

private class SavedData(
    val folders: List<SavedFolder>,
    val unsorted: Int,
    val total: Int,
    val favourites: Int,
    val archived: Int,
    val articles: List<SavedArticleRow>
)

/**
 * The Saved section: articles saved from the Share menu, kept in folders ((tabs)/saved.tsx). Opening an article reads
 * it in the notes reader (offline, with read aloud). Folders are ordinary topics of a plan underneath, so they sync to
 * the computer, but they are managed here rather than in Plans.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen() {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var view by remember { mutableStateOf(HOME) }
    var error by remember { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf<Pair<String, List<SheetAction>>?>(null) }
    var naming by remember { mutableStateOf<Naming?>(null) }
    var nameText by remember { mutableStateOf("") }
    var moving by remember { mutableStateOf<SavedArticleRow?>(null) }
    var typed by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(typed) {
        delay(250)
        query = typed.trim()
    }
    val searching = query.isNotEmpty()
    LaunchedEffect(view) { error = null }

    val q = com.mylearn.tracker.state.rememberQuery("folder:${view.scope}|$query") { db ->
        val f = SavedArticles.folders(db)
        val articles = if (query.isNotEmpty()) SavedArticles.search(db, query) else SavedArticles.list(db, view.scope)
        SavedData(f.folders, f.unsorted, f.total, f.favourites, f.archived, articles)
    }
    val data = q.data

    // Android back clears the search first, then returns from a folder to Home instead of leaving the tab
    BackHandler(enabled = com.mylearn.tracker.state.LocalScreenActive.current && (view != HOME || typed.isNotEmpty())) {
        if (typed.isNotEmpty()) typed = "" else view = HOME
    }

    val toast = { m: String -> Toast.makeText(context, m, Toast.LENGTH_SHORT).show() }
    val run = { job: (Db) -> Unit ->
        error = null
        scope.launch {
            try {
                AppGraph.write(job)
            } catch (e: CancellationException) {
                throw e
            } catch (e: RuleError) {
                error = e.message
            } catch (e: Exception) {
                error = e.message ?: e.toString()
            }
        }
        Unit
    }

    val submitName = {
        val text = nameText
        val target = naming
        val movingNow = moving
        naming = null
        nameText = ""
        if (target != null) {
            when (target) {
                Naming.New -> run { db ->
                    val id = SavedArticles.createFolder(db, text)
                    if (movingNow != null) {
                        SavedArticles.move(db, movingNow.id, id)
                        scope.launch {
                            moving = null
                            toast("Moved to the new folder")
                        }
                    }
                }

                is Naming.Rename -> {
                    run { db -> SavedArticles.renameFolder(db, target.id, text) }
                    // the open folder's title follows the new name
                    val s = view.scope
                    if (s is ArticleScope.Folder && s.id == target.id) view = view.copy(name = text.trim())
                }
            }
        }
    }

    val folderMenu = { f: SavedFolder ->
        menu = f.name to listOf(
            SheetAction("Rename folder", "create-outline") {
                nameText = f.name
                naming = Naming.Rename(f.id)
            },
            SheetAction("Delete folder", "trash-outline", destructive = true) {
                alerts.show(
                    "Delete \"${f.name}\"?",
                    if (f.count >
                        0
                    ) {
                        "Its ${f.count} article${if (f.count == 1) "" else "s"} stay saved, in Unsorted."
                    } else {
                        "The folder is empty."
                    },
                    listOf(
                        AlertButton("Cancel", cancel = true),
                        AlertButton("Delete folder", destructive = true) { run { db -> SavedArticles.deleteFolder(db, f.id) } }
                    )
                )
            }
        )
    }

    val articleMenu = { a: SavedArticleRow ->
        menu = a.name to listOf(
            SheetAction("Open", "book-outline") { navigator.openReader(a.id) },
            SheetAction("Read aloud from here", "headset-outline") {
                val list = data?.articles ?: listOf(a)
                val from = list.indexOfFirst { it.id == a.id }.coerceAtLeast(0)
                AppGraph.readQueue.play(list.map { QueueItem(it.id, it.name) }, from)
            },
            SheetAction(if (a.favourite) "Remove from favourites" else "Add to favourites", if (a.favourite) "star" else "star-outline") {
                run { db -> SavedArticles.setFavourite(db, a.id, !a.favourite) }
            },
            SheetAction(
                if (a.morning) "Leave out of morning reading" else "Include in morning reading",
                "alarm-outline"
            ) { run { db -> WakeAlarms.setMorningArticle(db, a.id, !a.morning) } },
            SheetAction(
                if (a.archived) "Move back from archive" else "Archive",
                if (a.archived) "arrow-undo-outline" else "archive-outline"
            ) { run { db -> SavedArticles.setArchived(db, a.id, !a.archived) } },
            SheetAction("Move to folder…", "folder-open-outline") { moving = a },
            SheetAction("Delete article", "trash-outline", destructive = true) {
                alerts.show(
                    "Delete this article?",
                    "\"${a.name}\" is removed from this phone (and from your computer after the next sync).",
                    listOf(
                        AlertButton("Cancel", cancel = true),
                        AlertButton("Delete", destructive = true) { run { db -> SavedArticles.delete(db, a.id) } }
                    )
                )
            }
        )
    }

    val dupCount = data?.articles?.count { it.duplicate } ?: 0
    val moreMenu = {
        menu = "Saved articles" to buildList {
            if (dupCount > 0) {
                // the count in this view leaves out archived copies, which are removed too: no number here
                add(
                    SheetAction("Remove duplicates", "copy-outline") {
                        alerts.show(
                            "Remove duplicates?",
                            "The older copy of each page saved twice is deleted, in every folder and the archive; the newest stays.",
                            listOf(
                                AlertButton("Cancel", cancel = true),
                                AlertButton("Remove", destructive = true) {
                                    run { db ->
                                        val n = SavedArticles.deleteDuplicates(db)
                                        scope.launch { toast("$n duplicate${if (n == 1) "" else "s"} removed") }
                                    }
                                }
                            )
                        )
                    }
                )
            }
            add(
                SheetAction("Archive articles I have read", "archive-outline") {
                    run { db ->
                        val n = SavedArticles.archiveRead(db)
                        scope.launch { toast(if (n > 0) "$n article${if (n == 1) "" else "s"} archived" else "Nothing read to archive") }
                    }
                }
            )
        }
    }

    Column(Modifier.fillMaxSize().background(c.bg)) {
        LibraryHeader(
            title = if (searching) {
                "Search"
            } else if (view.name == "Home") {
                "Library"
            } else {
                view.name
            },
            active = LibraryTab.SAVED,
            onSwitch = { if (it == LibraryTab.BOOKS) navigator.replace(Routes.BOOKS) },
            onAdd = { navigator.go(Routes.share()) },
            addLabel = "Save an article by link",
            topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        ) {
            if (!searching && data != null && data.articles.isNotEmpty()) {
                Row(
                    Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, c.border, RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button, onClickLabel = null) {
                            AppGraph.readQueue.play(data.articles.map { QueueItem(it.id, it.name) })
                        }
                        .semantics { contentDescription = "Listen, read these articles aloud one after another" }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon("headset-outline", 18.dp, c.primary)
                    Text("Listen", color = c.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            if (!searching) {
                Box(
                    Modifier
                        .size(32.dp, 36.dp)
                        .combinedClickable(role = Role.Button, onClick = moreMenu)
                        .semantics { contentDescription = "More" },
                    contentAlignment = Alignment.Center
                ) { Icon("ellipsis-vertical", 22.dp, c.muted) }
            }
        }
        Column(
            Modifier.padding(start = Space.lg, end = Space.lg, bottom = Space.sm),
            verticalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            SearchField(typed, { typed = it }, "Search saved articles", Modifier.fillMaxWidth())
            if (!searching && data != null) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    Chip("All", data.total, view.scope == ArticleScope.All, { view = HOME })
                    if (data.favourites > 0 || view.scope == ArticleScope.Favourites) {
                        Chip("Favourites", data.favourites, view.scope == ArticleScope.Favourites, {
                            view =
                                SavedView(ArticleScope.Favourites, "Favourites")
                        })
                    }
                    if (data.folders.isNotEmpty() && data.unsorted > 0) {
                        Chip("Unsorted", data.unsorted, view.scope == ArticleScope.Unsorted, {
                            view =
                                SavedView(ArticleScope.Unsorted, "Unsorted")
                        })
                    }
                    for (f in data.folders) {
                        Chip(
                            f.name,
                            f.count,
                            view.scope == ArticleScope.Folder(f.id),
                            { view = SavedView(ArticleScope.Folder(f.id), f.name) },
                            { folderMenu(f) },
                            "folder-outline"
                        )
                    }
                    if (data.archived > 0 || view.scope == ArticleScope.Archive) {
                        Chip("Archive", data.archived, view.scope == ArticleScope.Archive, {
                            view =
                                SavedView(ArticleScope.Archive, "Archive")
                        }, null, "archive-outline")
                    }
                    NewFolderChip {
                        nameText = ""
                        naming = Naming.New
                    }
                }
            }
            if (naming != null) {
                FolderNameField(nameText, { nameText = it }, submitName) {
                    naming = null
                    nameText = ""
                    moving = null
                }
            }
            ErrorText(error ?: q.error)
        }

        if (data == null) {
            Loading()
            return@Column
        }
        PullToRefreshBox(isRefreshing = false, onRefresh = { q.reload() }, modifier = Modifier.weight(1f)) {
            // a new folder or search starts at the top, as RN's FlatList does with new data
            val listState = remember(view, query) { LazyListState() }
            LazyColumn(
                Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(start = Space.lg, end = Space.lg, bottom = Space.xl * 3)
            ) {
                if (data.articles.isEmpty()) {
                    item {
                        when {
                            searching -> EmptyState(
                                "No matches",
                                message = "Try other words. The search looks at titles and the full text of every saved article, " +
                                    "archived ones too.",
                                icon = "search-outline"
                            )

                            view.scope == ArticleScope.All -> EmptyState(
                                "Nothing saved yet",
                                message = "In Chrome (or any app) tap Share, then Tomo. Or tap + above and paste a web address.",
                                icon = "newspaper-outline"
                            )

                            else -> EmptyState(
                                "Nothing here yet",
                                message = when (view.scope) {
                                    ArticleScope.Favourites -> "Open an article’s menu (⋯) and choose Add to favourites."
                                    ArticleScope.Archive -> "Archived articles are kept here, out of your folders."
                                    else -> "Open an article’s menu (⋯) and choose Move to folder, or pick this folder when you save."
                                },
                                icon = "folder-open-outline"
                            )
                        }
                    }
                }
                items(data.articles, key = { it.id }) { item ->
                    ArticleRow(
                        item,
                        onOpen = { navigator.openReader(item.id) },
                        onMenu = { articleMenu(item) },
                        onArchive = { run { db -> SavedArticles.setArchived(db, item.id, !item.archived) } },
                        onFavourite = { run { db -> SavedArticles.setFavourite(db, item.id, !item.favourite) } }
                    )
                }
            }
        }

        val movingNow = moving
        val moveActions = if (movingNow == null) {
            emptyList()
        } else {
            buildList {
                if (movingNow.folderId !=
                    null
                ) {
                    add(SheetAction("Unsorted", "file-tray-outline") { run { db -> SavedArticles.move(db, movingNow.id, null) } })
                }
                for (f in data.folders.filter { it.id != movingNow.folderId }) {
                    add(SheetAction(f.name, "folder-outline") { run { db -> SavedArticles.move(db, movingNow.id, f.id) } })
                }
                add(
                    SheetAction("New folder…", "add-circle-outline") {
                        nameText = ""
                        naming = Naming.New
                    }
                )
            }
        }
        ActionSheet(menu != null, menu?.second.orEmpty(), { menu = null }, menu?.first)
        ActionSheet(movingNow != null && naming == null, moveActions, { if (naming == null) moving = null }, "Move to…")
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Chip(title: String, count: Int, on: Boolean, onClick: () -> Unit, onLong: (() -> Unit)? = null, icon: String? = null) {
    val c = Tomo.colors
    Row(
        Modifier
            .clip(RoundedCornerShape(Tomo.design.radius.pill.dp))
            .background(if (on) c.primary else c.chipOn)
            .combinedClickable(role = Role.Button, onLongClick = onLong, onClick = onClick)
            .semantics {
                selected = on
                contentDescription = "$title, $count article${if (count == 1) "" else "s"}"
            }
            .padding(horizontal = Space.md, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) Icon(icon, 14.dp, if (on) Color.White else c.muted)
        Text(title, style = Tomo.type.caption, fontWeight = FontWeight.Bold, color = if (on) Color.White else c.text, maxLines = 1)
        Text("$count", style = Tomo.type.caption, color = if (on) Color(0xccffffff) else c.faint)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NewFolderChip(onClick: () -> Unit) {
    val c = Tomo.colors
    val radius = Tomo.design.radius.pill.dp
    Row(
        Modifier
            .clip(RoundedCornerShape(radius))
            .combinedClickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "New folder" }
            .drawDashedBorder(c.border, radius)
            .padding(horizontal = Space.md, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon("add", 16.dp, c.muted)
        Text("Folder", style = Tomo.type.caption, color = c.muted, fontWeight = FontWeight.Bold)
    }
}

private fun Modifier.drawDashedBorder(color: Color, radius: androidx.compose.ui.unit.Dp) = this.then(
    Modifier.drawBehind {
        val r = radius.toPx().coerceAtMost(size.height / 2)
        drawRoundRect(
            color,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(r),
            style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
        )
    }
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderNameField(value: String, onChange: (String) -> Unit, onSubmit: () -> Unit, onCancel: () -> Unit) {
    val c = Tomo.colors
    val shape = RoundedCornerShape(Tomo.design.radius.md.dp)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    // starts from the name being edited, cursor at the end (as RN's TextInput); every change goes up to [onChange]
    val state = rememberTextFieldState(value)
    LaunchedEffect(state) { snapshotFlow { state.text.toString() }.collect { onChange(it) } }
    val submit = {
        onChange(state.text.toString())
        onSubmit()
    }
    Row(
        Modifier.fillMaxWidth().clip(shape).background(c.card).border(1.dp, c.border, shape).padding(horizontal = Space.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        Icon("folder-outline", 18.dp, c.faint)
        Box(Modifier.weight(1f).padding(vertical = 10.dp)) {
            if (state.text.isEmpty()) Text("Folder name", color = c.faint, fontSize = 16.sp)
            BasicTextField(
                state,
                Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = "Folder name" },
                inputTransformation = InputTransformation.maxLength(80),
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = TextStyle(color = c.text, fontSize = 16.sp),
                cursorBrush = SolidColor(c.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onKeyboardAction = { submit() }
            )
        }
        Box(
            Modifier.combinedClickable(role = Role.Button, onClick = submit).semantics {
                contentDescription = "Save folder name"
            }.padding(4.dp)
        ) { Icon("checkmark-circle", 26.dp, c.primary) }
        Box(
            Modifier.combinedClickable(role = Role.Button, onClick = onCancel).semantics { contentDescription = "Cancel" }.padding(4.dp)
        ) { Icon("close-circle", 24.dp, c.faint) }
    }
}
