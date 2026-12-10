package com.mylearn.tracker.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.ItemDetail
import com.mylearn.tracker.data.repo.Items
import com.mylearn.tracker.data.repo.NewHighlight
import com.mylearn.tracker.data.repo.NoteHighlights
import com.mylearn.tracker.data.repo.Notes
import com.mylearn.tracker.data.repo.Peek
import com.mylearn.tracker.data.repo.QuickCards
import com.mylearn.tracker.data.repo.QuizSummary
import com.mylearn.tracker.data.repo.Quizzes
import com.mylearn.tracker.data.repo.Reading
import com.mylearn.tracker.data.repo.RuleError
import com.mylearn.tracker.data.repo.SavedArticles
import com.mylearn.tracker.data.repo.ShortReads
import com.mylearn.tracker.domain.Highlights
import com.mylearn.tracker.domain.HlColor
import com.mylearn.tracker.domain.NoteHighlight
import com.mylearn.tracker.domain.ShortRead
import com.mylearn.tracker.domain.SpeechText
import com.mylearn.tracker.platform.Share
import com.mylearn.tracker.reader.NoteMode
import com.mylearn.tracker.reader.NoteViewHandle
import com.mylearn.tracker.reader.PageSelection
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.ui.components.Chrome
import com.mylearn.tracker.ui.components.EmptyState
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.FlashcardDialog
import com.mylearn.tracker.ui.components.HighlightEditor
import com.mylearn.tracker.ui.components.HighlightsList
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.components.Note
import com.mylearn.tracker.ui.components.ReadAloudBar
import com.mylearn.tracker.ui.components.ReaderIconButton
import com.mylearn.tracker.ui.components.ReaderPage
import com.mylearn.tracker.ui.components.ReaderSheet
import com.mylearn.tracker.ui.components.ReadingPanel
import com.mylearn.tracker.ui.components.SelectionBar
import com.mylearn.tracker.ui.components.VoicePicker
import com.mylearn.tracker.ui.components.chromeFor
import com.mylearn.tracker.ui.components.readerPage
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.theme.Fonts
import com.mylearn.tracker.ui.theme.Space
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The point where a note counts as read to the end. */
private const val END = 0.97

/** Once finished, scrolling back above this brings the normal bar back. */
private const val LEAVE_END = 0.9

private class ReaderData(val detail: ItemDetail?, val shortReadRead: Boolean, val wpm: Int, val quiz: QuizSummary?)

private class Session {
    var activeMs = 0L
    var since: Long? = System.currentTimeMillis()
    var recorded = false
}

/**
 * Reading mode: a topic's note on a full, distraction-free page (app/read/[id].tsx). Tap the page to show or hide the
 * controls; "Aa" sets type and background; reaching the end offers to mark it done and the next note. (Read aloud: P7.6.)
 */
@Composable
fun ReaderScreen(itemId: Long) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val prefs by AppGraph.prefs.prefs.collectAsStateWithLifecycle()
    val q =
        rememberQuery("read:$itemId") { db ->
            ReaderData(ItemDetail.load(db, itemId), ShortReads.isRead(db, itemId), Reading.wpm(db), Quizzes.summary(db, itemId))
        }
    val navQ = rememberQuery("read-nav:$itemId") { db -> Reading.nav(db, itemId) }
    val nav = navQ.data
    val data = q.data

    var progress by remember(itemId) { mutableStateOf(0f) }
    // where you stopped last time (read fresh, not from the cached query): NaN until known, then the page opens there
    var startAt by remember(itemId) { mutableStateOf(Float.NaN) }
    LaunchedEffect(itemId) {
        startAt = runCatching { AppGraph.read { Reading.progress(it, itemId) } }.getOrNull()?.toFloat() ?: 0f
    }
    var finished by remember(itemId) { mutableStateOf(false) }
    var chrome by remember(itemId) { mutableStateOf(true) }
    var panel by remember { mutableStateOf(false) }
    var localCompleted by remember(itemId) { mutableStateOf<Boolean?>(null) }
    var localRead by remember(itemId) { mutableStateOf<Boolean?>(null) }
    var peek by remember { mutableStateOf<Peek?>(null) }
    val viewer = remember(itemId) { NoteViewHandle() }
    var highlights by remember(itemId) { mutableStateOf<List<NoteHighlight>>(emptyList()) }
    var selection by remember(itemId) { mutableStateOf<PageSelection?>(null) }
    var editing by remember(itemId) { mutableStateOf<String?>(null) }
    var listOpen by remember { mutableStateOf(false) }
    var cardText by remember { mutableStateOf<String?>(null) }

    com.mylearn.tracker.ui.components.TrackReadingTime("n$itemId")
    val aloud = AppGraph.readAloud
    val listen by aloud.state.collectAsStateWithLifecycle()
    val listening = listen.listening
    val detail = data?.detail
    val content = detail?.note?.content?.takeIf { it.isNotEmpty() }
    val format = detail?.note?.format
    val estimate = remember(content, format, data?.wpm) {
        if (content != null && format != null) ShortRead.estimateReadingTime(content, format, data?.wpm ?: ShortRead.DEFAULT_WPM) else null
    }
    val minutes = estimate?.minutes ?: 0
    val toast = { m: String -> Toast.makeText(context, m, Toast.LENGTH_SHORT).show() }
    val failure = { e: Throwable -> alerts.show("Can’t do that", e.message ?: e.toString()) }

    // "Continue reading" on Home follows the last opened note
    LaunchedEffect(itemId) { runCatching { AppGraph.write { Reading.remember(it, itemId) } } }
    LaunchedEffect(itemId) { highlights = runCatching { AppGraph.read { NoteHighlights.list(it, itemId) } }.getOrDefault(emptyList()) }
    suspend fun refreshHighlights() {
        highlights = AppGraph.read { NoteHighlights.list(it, itemId) }
    }

    // time actually spent on this note (paused while the app is in the background), to learn your speed
    val session = remember(itemId) { Session() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { if (session.since == null) session.since = System.currentTimeMillis() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        session.since?.let { session.activeMs += System.currentTimeMillis() - it }
        session.since = null
    }
    fun recordSpeed() {
        val words = estimate?.wordCount ?: 0
        if (session.recorded || words == 0) return
        session.recorded = true
        val ms = session.activeMs + (session.since?.let { System.currentTimeMillis() - it } ?: 0L)
        AppGraph.scope.launch { runCatching { AppGraph.write { Reading.recordReading(it, words, ms / 1000.0) } } }
    }

    // remember how far you got, a moment after you stop scrolling; leaving within the pause still saves
    val saver = remember(itemId) { ProgressSaver() }
    DisposableEffect(itemId) {
        onDispose {
            saver.job?.cancel()
            saver.pending?.let { f -> AppGraph.scope.launch { runCatching { AppGraph.write { Reading.saveProgress(it, itemId, f) } } } }
        }
    }
    val onProgress: (Float) -> Unit = { fraction ->
        progress = fraction
        finished = if (finished) fraction >= LEAVE_END else fraction >= END
        if (fraction >= END && content != null) recordSpeed()
        saver.pending = fraction.toDouble()
        saver.job?.cancel()
        saver.job = scope.launch {
            delay(1200)
            val f = saver.pending ?: return@launch
            saver.pending = null
            runCatching { AppGraph.write { Reading.saveProgress(it, itemId, f) } }
        }
    }

    val isRead = localRead ?: data?.shortReadRead ?: false
    val completed = localCompleted ?: detail?.item?.completed ?: false

    fun markDone(target: Boolean) {
        val was = completed
        localCompleted = target
        scope.launch {
            try {
                AppGraph.write { Items.setCompletion(it, itemId, target) }
            } catch (e: Exception) {
                localCompleted = was
                alerts.show("Can’t tick this", e.message ?: e.toString())
            }
        }
    }

    // one "done" for both ideas: ticking it logs the reading and ticks the topic; tapping again undoes the tick
    fun finish() {
        val d = detail ?: return
        if (!d.checkable) {
            if (!isRead) {
                localRead = true
                scope.launch {
                    try {
                        AppGraph.write { ShortReads.markRead(it, itemId) }
                    } catch (e: Exception) {
                        localRead = false
                        alerts.show("Can’t mark as read", e.message ?: e.toString())
                    }
                }
            }
            return
        }
        if (completed) return markDone(false)
        localCompleted = true
        localRead = true
        scope.launch {
            try {
                AppGraph.write { db ->
                    if (!isRead) ShortReads.markRead(db, itemId)
                    Items.setCompletion(db, itemId, true)
                }
            } catch (e: Exception) {
                localCompleted = false
                localRead = isRead
                alerts.show("Can’t mark as done", e.message ?: e.toString())
            }
        }
    }

    // read means done: finishing a note by listening ticks its topic too (the read log stays for streak and XP)
    fun markAsRead() {
        localRead = true
        scope.launch {
            try {
                AppGraph.write { db ->
                    if (!isRead) ShortReads.markRead(db, itemId)
                    val row = Items.get(db, itemId)
                    if (row != null && !row.completed) {
                        try {
                            Items.setCompletion(db, itemId, true)
                            localCompleted = true
                        } catch (e: RuleError) {
                            // a parent topic can't be ticked: only its reading is logged
                        }
                    }
                }
            } catch (e: Exception) {
                localRead = false
                alerts.show("Can’t mark as read", e.message ?: e.toString())
            }
        }
    }

    fun go(target: Long?) {
        if (target != null) {
            if (listening) aloud.handingOver = true
            navigator.replace(Routes.read(target))
        }
    }

    // read aloud: from where the reader is in this note to its end, then on into the next note
    val carried = remember { AppGraph.readAloud.state.value.listening }
    var carriedFlag by remember { mutableStateOf(carried) }
    val latestNav = rememberUpdatedState(nav)
    val latestMark = rememberUpdatedState(::markAsRead)
    val latestProgress = rememberUpdatedState(progress)
    val latestRate = rememberUpdatedState(prefs.speechRate)
    val title = detail?.item?.name.orEmpty()
    LaunchedEffect(listening, content, format, title, itemId) {
        if (!listening || content == null || format == null) return@LaunchedEffect
        aloud.handingOver = false
        val text = SpeechText.speechText(content, format)
        // start where the reader is in the page (not at the top), unless carried over from the last note
        val from = if (carriedFlag) {
            0.0
        } else if (latestProgress.value > 0.02f) {
            latestProgress.value.toDouble()
        } else {
            0.0
        }
        carriedFlag = false
        aloud.speak(
            "$title.\n$text",
            { latestRate.value },
            {
                latestMark.value()
                val next = latestNav.value?.nextId
                if (next == null) {
                    aloud.stop()
                } else {
                    aloud.handingOver = true
                    navigator.replace(Routes.read(next))
                }
            },
            { toast("Couldn’t read aloud. Check the text-to-speech engine in Android Settings › Accessibility › Text-to-speech.") },
            from
        )
    }
    DisposableEffect(Unit) {
        onDispose {
            // the next note's screen has taken over the voice (or there is nothing to say); only a plain leave silences it
            if (aloud.handingOver) {
                aloud.handingOver = false
            } else if (aloud.state.value.listening) {
                aloud.stop()
            }
        }
    }

    fun openWiki(target: String) {
        val d = detail ?: return
        scope.launch {
            val preview = AppGraph.read { db -> Notes.resolveLink(db, d.item.planId, target)?.let { Reading.peek(db, it) } }
            if (preview != null) peek = preview else alerts.show("No such topic", "There’s no item named “$target” in this plan.")
        }
    }

    fun endSelection() {
        selection = null
        viewer.clearSelection()
    }

    fun highlightSelection(color: HlColor, thenEdit: Boolean = false) {
        val s = selection ?: return
        scope.launch {
            try {
                val h = AppGraph.write { NoteHighlights.add(it, itemId, NewHighlight(s.text, s.before, s.after, color)) }
                refreshHighlights()
                endSelection()
                if (thenEdit) editing = h.id
            } catch (e: Exception) {
                failure(e)
            }
        }
    }

    val page = readerPage(prefs.readingTheme, isSystemInDarkTheme())
    val ui = chromeFor(prefs.accent, page)
    SystemBars(visible = chrome, lightIcons = page == ReaderPage.NIGHT)

    if (data == null) {
        Box(Modifier.fillMaxSize().background(ui.bg)) { if (q.error != null) ErrorText(q.error) else Loading() }
        return
    }
    if (detail == null) {
        Box(Modifier.fillMaxSize().background(ui.bg)) { EmptyState(title = "This topic is gone", icon = "trash-outline") }
        return
    }
    val item = detail.item
    val minutesLeft = max(1, (minutes * (1 - progress)).roundToInt())
    val statusTop = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
    val navBottom = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }

    Box(Modifier.fillMaxSize().background(ui.bg)) {
        // The page fills the screen and never changes size: the bars float over it, so the scroll fraction never jumps.
        Box(Modifier.fillMaxSize()) {
            if (content != null && format != null && !startAt.isNaN()) {
                Note(
                    content,
                    format,
                    detail.planNames,
                    Modifier.fillMaxSize(),
                    mode = NoteMode.PAGE,
                    handle = viewer,
                    highlights = Highlights.toMarks(highlights),
                    onWikiLink = ::openWiki,
                    onProgress = onProgress,
                    startAt = startAt,
                    onTap = { chrome = !chrome },
                    onSelection = { selection = it },
                    onHighlightTap = { editing = it }
                )
            } else {
                EmptyState(
                    title = "No notes for this topic yet",
                    message = "Write one from the topic screen; it appears here as a full page.",
                    icon = "document-text-outline"
                )
            }
        }

        // top: progress line, and the title bar while the controls are shown
        Column(Modifier.align(Alignment.TopStart).fillMaxWidth().background(if (chrome) ui.bg else Color.Transparent)) {
            Box(Modifier.padding(top = if (chrome) statusTop else 0.dp).fillMaxWidth().height(3.dp)) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(3.dp).clip(RoundedCornerShape(2.dp)).background(ui.bar))
            }
            if (chrome) {
                Row(
                    Modifier.padding(horizontal = Space.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.xs)
                ) {
                    ReaderIconButton("chevron-back", "Back", ui.fg) { navigator.back() }
                    Column(Modifier.weight(1f)) {
                        Text(
                            detail.path.lastOrNull() ?: detail.planName,
                            color = ui.muted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            item.name,
                            color = ui.fg,
                            fontSize = 15.sp,
                            fontFamily = Fonts.serif,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (content != null) {
                        val n = highlights.size
                        ReaderIconButton(
                            if (n > 0) "bookmarks" else "bookmarks-outline",
                            "Highlights and notes" + if (n > 0) ", $n" else "",
                            if (n > 0) ui.bar else ui.fg
                        ) { listOpen = true }
                    }
                    if (content != null) {
                        ReaderIconButton(
                            if (listening) "volume-high" else "headset-outline",
                            if (listening) "Stop reading aloud" else "Read aloud",
                            if (listening) ui.bar else ui.fg
                        ) { if (listening) aloud.stop() else aloud.setListening(true) }
                    }
                    Box(
                        Modifier
                            .padding(end = Space.sm)
                            .height(36.dp)
                            .clip(CircleShape)
                            .border(1.dp, ui.line, CircleShape)
                            .clickable(role = Role.Button, onClickLabel = "Text and page settings") { panel = true }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) { Text("Aa", color = ui.fg, fontFamily = Fonts.serif, fontSize = 16.sp) }
                }
            }
        }

        // bottom: the finish card at the end of the note, otherwise the controls
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth()) {
            if (listening) ReadAloudBar(ui, navBottom)
            if (finished && content != null && !listening) {
                FinishedCard(ui, navBottom, minutes, if (detail.checkable) completed else isRead, ::finish, nav?.nextId, data?.quiz, {
                    navigator.go(Routes.quiz(itemId))
                }, {
                    go(nav?.nextId)
                }) {
                    navigator.back()
                }
            } else if (chrome && !listening) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(ui.bg)
                        .border(1.dp, ui.line)
                        .padding(start = Space.sm, end = Space.sm, top = Space.xs, bottom = navBottom + Space.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    ReaderIconButton("chevron-back-circle-outline", "Previous note", ui.fg, nav?.prevId != null) { go(nav?.prevId) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (content != null) {
                            Text(
                                if (progress > 0.01f) "$minutesLeft min left" else "$minutes min read",
                                color = ui.fg,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val where = when {
                            nav == null || nav.index <= 0 -> " "
                            detail.planName == SavedArticles.PLAN_NAME -> "Article ${nav.index} of ${nav.count}"
                            else -> "Note ${nav.index} of ${nav.count} in this plan"
                        }
                        Text(where, color = ui.muted, fontSize = 11.sp)
                    }
                    if (detail.checkable) {
                        val shape = RoundedCornerShape(18.dp)
                        Row(
                            Modifier
                                .height(36.dp)
                                .clip(shape)
                                .background(if (completed) Color.Transparent else ui.bar)
                                .then(if (completed) Modifier.border(1.dp, ui.line, shape) else Modifier)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = if (completed) "Read. Tap to mark as not read" else "Mark as read"
                                ) {
                                    finish()
                                }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(if (completed) "checkmark-circle" else "checkmark", 16.dp, if (completed) ui.bar else ui.bg)
                            Text(
                                if (completed) "Read" else "Mark read",
                                color = if (completed) ui.fg else ui.bg,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                    ReaderIconButton("chevron-forward-circle-outline", "Next note", ui.fg, nav?.nextId != null) { go(nav?.nextId) }
                }
            }
        }

        val sel = selection
        if (sel != null && !panel && !listOpen && editing == null && cardText == null) {
            SelectionBar(
                ui,
                onColor = { highlightSelection(it) },
                onNote = { highlightSelection(HlColor.YELLOW, true) },
                onFlashcard = { cardText = sel.text },
                onCopy = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Tomo", sel.text.replace(Regex("\\s+"), " ").trim()))
                    toast("Copied")
                    endSelection()
                },
                modifier = Modifier.align(Alignment.BottomStart).padding(bottom = navBottom + if (chrome) 72.dp else Space.lg)
            )
        }
    }

    if (listOpen) {
        HighlightsList(
            ui,
            highlights,
            { listOpen = false },
            { h ->
                listOpen = false
                editing = h.id
            },
            { Share.text(context, Highlights.markdown(item.name, highlights)) }
        )
    }
    HighlightEditor(
        ui,
        highlights.firstOrNull { it.id == editing },
        { editing = null },
        { id, color, note, setNote ->
            scope.launch {
                try {
                    AppGraph.write { NoteHighlights.update(it, itemId, id, color, note, setNote) }
                    refreshHighlights()
                } catch (e: Exception) {
                    failure(e)
                }
            }
        },
        { id ->
            scope.launch {
                try {
                    AppGraph.write { NoteHighlights.delete(it, itemId, id) }
                    refreshHighlights()
                } catch (e: Exception) {
                    failure(e)
                }
            }
        },
        { cardText = it }
    )
    FlashcardDialog(ui, cardText, { cardText = null }) { question, answer ->
        scope.launch {
            try {
                AppGraph.write { QuickCards.add(it, itemId, question, answer) }
                cardText = null
                endSelection()
                toast("Flashcard added to this note")
            } catch (e: Exception) {
                failure(e)
            }
        }
    }
    peek?.let { p ->
        PeekSheet(p, ui, { peek = null }) { route ->
            peek = null
            navigator.go(route)
        }
    }
    if (panel) ReadingPanel(ui, page, { panel = false }, extra = { VoicePicker(ui) })
}

private class ProgressSaver {
    var job: Job? = null
    var pending: Double? = null
}

/** Hides the system bars with the controls; light status icons on the night page. */
@Composable
private fun SystemBars(visible: Boolean, lightIcons: Boolean) {
    val view = LocalView.current
    DisposableEffect(visible, lightIcons) {
        val window = (view.context as? android.app.Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val before = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = !lightIcons
        if (visible) controller?.show(WindowInsetsCompat.Type.statusBars()) else controller?.hide(WindowInsetsCompat.Type.statusBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.statusBars())
            if (before != null) controller.isAppearanceLightStatusBars = before
        }
    }
}

/** The end of a note: a quiet moment of done, then where to go next. */
@Composable
private fun FinishedCard(
    ui: Chrome,
    bottom: Dp,
    minutes: Int,
    completed: Boolean,
    onDone: () -> Unit,
    nextId: Long?,
    quiz: QuizSummary?,
    onTest: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(ui.panel)
            .padding(start = Space.lg, end = Space.lg, top = Space.lg, bottom = bottom + Space.md),
        verticalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(ui.bar), contentAlignment = Alignment.Center) {
                Icon("checkmark", 24.dp, ui.bg)
            }
            Column(Modifier.weight(1f)) {
                Text("You finished this note", color = ui.fg, fontFamily = Fonts.serif, fontSize = 20.sp)
                Text("About $minutes min", color = ui.muted, fontSize = 12.sp)
            }
        }
        if (quiz != null) {
            // a memory test was written for this note: take it now, or skip it with "Next note" below
            val card = RoundedCornerShape(16.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(card)
                    .border(1.5.dp, ui.bar, card)
                    .clickable(role = Role.Button, onClick = onTest)
                    .semantics { contentDescription = "Take the memory test, ${quiz.questions} questions" }
                    .padding(horizontal = Space.md, vertical = Space.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.md)
            ) {
                Icon("help-circle-outline", 24.dp, ui.bar)
                Column(Modifier.weight(1f)) {
                    Text("Test your memory", color = ui.fg, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "${quiz.questions} questions" + (quiz.last?.let { " · last result ${it.correct}/${it.total}" } ?: ""),
                        color = ui.muted,
                        fontSize = 12.sp
                    )
                }
                Text("Take it", color = ui.bar, fontWeight = FontWeight.ExtraBold)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            val pill = RoundedCornerShape(999.dp)
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(pill)
                    .border(1.5.dp, ui.bar, pill)
                    .clickable(role = Role.Checkbox, onClick = onDone)
                    .semantics { stateDescription = if (completed) "Done" else "Not done" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
            ) {
                Icon(if (completed) "checkmark-circle" else "checkmark-done-outline", 18.dp, ui.bar)
                Text(if (completed) "Done" else "Mark as done", color = ui.bar, fontWeight = FontWeight.ExtraBold)
            }
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(pill)
                    .background(ui.bar)
                    .clickable(role = Role.Button) { if (nextId != null) onNext() else onBack() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
            ) {
                Text(if (nextId != null) "Next note" else "Back", color = ui.bg, fontWeight = FontWeight.ExtraBold)
                Icon(if (nextId != null) "arrow-forward" else "arrow-undo", 18.dp, ui.bg)
            }
        }
    }
}

/** A [[link]] previewed in place: where it lives, how long it is and how it starts. */
@Composable
private fun PeekSheet(peek: Peek, ui: Chrome, onClose: () -> Unit, onOpen: (String) -> Unit) {
    val pill = RoundedCornerShape(999.dp)
    ReaderSheet(ui, onClose) {
        Column(Modifier.fillMaxWidth().padding(Space.lg), verticalArrangement = Arrangement.spacedBy(Space.md)) {
            Text(
                (listOf(peek.planName) + peek.path).joinToString(" › ").uppercase(),
                color = ui.muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(peek.name, color = ui.fg, fontFamily = Fonts.serif, fontSize = 24.sp, lineHeight = 30.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                if (peek.excerpt != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon("time-outline", 14.dp, ui.muted)
                        Text("${peek.minutes} min read", color = ui.muted, fontSize = 12.sp)
                    }
                }
                if (peek.completed) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon("checkmark-circle", 14.dp, ui.bar)
                        Text("Done", color = ui.bar, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(
                peek.excerpt ?: "This topic has no note yet.",
                color = ui.fg,
                fontFamily = Fonts.serifText,
                fontSize = 16.sp,
                lineHeight = 25.sp,
                maxLines = 8,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Box(
                    Modifier.weight(
                        1f
                    ).heightIn(min = 48.dp).clip(pill).border(1.5.dp, ui.line, pill).clickable(role = Role.Button, onClick = onClose),
                    contentAlignment = Alignment.Center
                ) { Text("Keep reading", color = ui.fg, fontWeight = FontWeight.Bold) }
                Row(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(pill)
                        .background(ui.bar)
                        .clickable(role = Role.Button) { onOpen(if (peek.excerpt != null) Routes.read(peek.id) else Routes.item(peek.id)) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    Text(if (peek.excerpt != null) "Open note" else "Open topic", color = ui.bg, fontWeight = FontWeight.ExtraBold)
                    Icon("arrow-forward", 16.dp, ui.bg)
                }
            }
        }
    }
}
