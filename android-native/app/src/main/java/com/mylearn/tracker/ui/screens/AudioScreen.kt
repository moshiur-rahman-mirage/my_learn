package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.domain.Audio
import com.mylearn.tracker.domain.AudioChapters
import com.mylearn.tracker.domain.SleepOption
import com.mylearn.tracker.domain.SleepTimer
import com.mylearn.tracker.platform.AudioPlayback
import com.mylearn.tracker.ui.components.ActionSheet
import com.mylearn.tracker.ui.components.AlertButton
import com.mylearn.tracker.ui.components.ButtonKind
import com.mylearn.tracker.ui.components.EmptyState
import com.mylearn.tracker.ui.components.GradientTile
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.components.ProgressRing
import com.mylearn.tracker.ui.components.SheetAction
import com.mylearn.tracker.ui.components.SwipeRow
import com.mylearn.tracker.ui.components.SwipeSide
import com.mylearn.tracker.ui.components.TextInput
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.delay

private val SLEEP = listOf<Pair<SleepOption?, String>>(
    null to "Off",
    SleepOption.MIN_15 to "15 min",
    SleepOption.MIN_30 to "30 min",
    SleepOption.MIN_60 to "60 min",
    SleepOption.END_OF_FILE to "End of file"
)

/** The audiobook player: a view on the global player in [AudioPlayback], so playback continues when you leave. */
@Composable
fun AudioScreen(id: String) {
    val c = Tomo.colors
    val library = AppGraph.books
    val books by library.books.collectAsStateWithLifecycle()
    val audio by AudioPlayback.state.collectAsStateWithLifecycle()
    var loaded by remember { mutableStateOf(library.loaded) }
    LaunchedEffect(Unit) {
        if (!library.loaded) {
            kotlinx.coroutines.withContext(AppGraph.io) { library.load() }
        }
        loaded = true
    }
    LaunchedEffect(id) { AudioPlayback.load(id, false) }
    if (!loaded) {
        Loading()
        return
    }
    val book = books.firstOrNull { it.id == id }
    if (book == null || book.format != "audio") {
        EmptyState("Audiobook not found", message = "It may have been removed from the library.", icon = "headset-outline")
        return
    }
    val mine = audio.bookId == book.id
    Column(
        Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(Space.lg).padding(bottom = Space.xl * 2),
        verticalArrangement = Arrangement.spacedBy(Space.lg)
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            GradientTile(
                c.primary,
                Modifier.padding(top = Space.md, bottom = Space.sm).size(232.dp),
                RoundedCornerShape(Tomo.design.radius.lg.dp)
            ) {
                Icon("headset", 112.dp, c.primaryText)
            }
            Text(
                book.title.ifEmpty { book.fileName },
                color = c.text,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(book.author.ifEmpty { "Audiobook" }, color = c.muted, maxLines = 1)
        }
        audio.error?.let { Text("This file could not be played: $it", color = c.danger, textAlign = TextAlign.Center) }
        if (mine) Controls(book.id) else Box(Modifier.height(200.dp)) { Loading() }
    }
}

@Composable
private fun Controls(bookId: String) {
    val c = Tomo.colors
    val audio by AudioPlayback.state.collectAsStateWithLifecycle()
    val alerts = LocalAlerts.current
    Column(verticalArrangement = Arrangement.spacedBy(Space.lg)) {
        SeekBar(bookId)
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.xl, Alignment.CenterHorizontally)
        ) {
            SkipButton("play-back", "15 s", "Back 15 seconds") { AudioPlayback.skipBack() }
            ProgressRing(
                Audio.fractionOf(audio.positionMs, audio.durationMs).toFloat(),
                "Listening progress",
                108.dp,
                4.dp,
                c.primary,
                c.track
            ) {
                Box(
                    Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(c.primary)
                        .clickable(role = Role.Button) { AudioPlayback.togglePlay() }
                        .semantics { contentDescription = if (audio.playing) "Pause" else "Play" },
                    contentAlignment = Alignment.Center
                ) { Icon(if (audio.playing) "pause" else "play", 42.dp, c.primaryText) }
            }
            SkipButton("play-forward", "30 s", "Forward 30 seconds") { AudioPlayback.skipForward() }
        }
        QuickRow()
        Chapters()
        Bookmarks(bookId)
        TomoButton("Mark as finished", {
            alerts.show(
                "Mark as finished?",
                "Playback stops and the book moves to “Finished”.",
                listOf(AlertButton("Cancel", cancel = true), AlertButton("Mark finished") { AudioPlayback.finish() })
            )
        }, kind = ButtonKind.SECONDARY, icon = "checkmark-done-outline")
    }
}

@Composable
private fun SkipButton(icon: String, label: String, description: String, onClick: () -> Unit) {
    val c = Tomo.colors
    Column(
        Modifier.clickable(role = Role.Button, onClick = onClick).padding(8.dp).semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, 30.dp, c.text)
        Text(label, color = c.muted, fontSize = 13.sp)
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        Text(title.uppercase(), color = Tomo.colors.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        content()
    }
}

/** Drag or tap to seek. The thumb follows the finger while dragging; the seek happens on release. */
@Composable
private fun SeekBar(bookId: String) {
    val c = Tomo.colors
    val audio by AudioPlayback.state.collectAsStateWithLifecycle()
    val books by AppGraph.books.books.collectAsStateWithLifecycle()
    val marks = books.firstOrNull { it.id == bookId }?.audio?.audioMarks ?: emptyList()
    var drag by remember { mutableStateOf<Float?>(null) }
    var width by remember { mutableStateOf(1f) }
    val dur = audio.durationMs
    val frac = drag ?: Audio.fractionOf(audio.positionMs, dur).toFloat()
    val shown = if (drag != null) (drag!! * dur).toLong() else audio.positionMs
    val left = maxOf(0L, dur - shown)
    fun at(x: Float) = Audio.fractionFromX(x.toDouble(), width.toDouble()).toFloat()
    val density = LocalDensity.current
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(dur) { detectTapGestures { AudioPlayback.seekTo((at(it.x) * dur).toLong()) } }
                .pointerInput(dur) {
                    detectDragGestures(
                        onDragStart = { drag = at(it.x) },
                        onDragEnd = {
                            drag?.let { f -> AudioPlayback.seekTo((f * dur).toLong()) }
                            drag = null
                        },
                        onDragCancel = { drag = null },
                        onDrag = { change, _ -> drag = at(change.position.x) }
                    )
                }
                .semantics {
                    contentDescription = "Seek"
                    stateDescription = "${Audio.spokenDuration(shown)} of ${Audio.spokenDuration(dur)}"
                },
            contentAlignment = Alignment.CenterStart
        ) {
            if (dur > 0) {
                marks.forEach { m ->
                    val x = with(density) { (width * Audio.fractionOf(m.positionMs, dur).toFloat()).toDp() }
                    Box(
                        Modifier.offset(
                            x = x - 1.5.dp
                        ).width(3.dp).height(18.dp).clip(RoundedCornerShape(2.dp)).background(c.text.copy(alpha = 0.45f))
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.track)) {
                Box(Modifier.fillMaxWidth(frac).height(8.dp).background(c.primary))
            }
            val size = if (drag != null) 30.dp else 20.dp
            val x = with(density) { (width * frac).toDp() }
            Box(Modifier.offset(x = x - size / 2).size(size).clip(CircleShape).background(c.primary).border(3.dp, c.bg, CircleShape))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val mono = TextStyle(fontFeatureSettings = "tnum")
            Text(Audio.formatClock(shown), color = c.muted, fontSize = 13.sp, style = mono)
            Text(if (dur > 0) Audio.formatLeft((left / audio.speed).toLong()) else "", color = c.muted, fontSize = 13.sp)
            Text("-${Audio.formatClock(left)}", color = c.muted, fontSize = 13.sp, style = mono)
        }
    }
}

/** Chapters read from the file (m4b/m4a with a chapter list); hidden when it has none. Tap to jump. */
@Composable
private fun Chapters() {
    val c = Tomo.colors
    val audio by AudioPlayback.state.collectAsStateWithLifecycle()
    val chapters = audio.chapters
    if (chapters.isEmpty()) return
    val index = AudioChapters.chapterIndexAt(chapters, audio.positionMs)
    Section("Chapters (${chapters.size})") {
        Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
            chapters.forEachIndexed { i, ch ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clickable(role = Role.Button) { AudioPlayback.seekTo(ch.startMs) }
                        .semantics {
                            selected = i == index
                            contentDescription = "${ch.title}, starts at ${Audio.spokenDuration(ch.startMs)}"
                        }
                        .border(0.5.dp, c.border.copy(alpha = 0f))
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.md)
                ) {
                    Text(Audio.formatClock(ch.startMs), Modifier.width(56.dp), color = c.muted, fontSize = 13.sp)
                    Text(
                        ch.title,
                        Modifier.weight(1f),
                        color = if (i == index) c.primary else c.text,
                        fontWeight = if (i == index) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (i == index) Icon("volume-medium", 16.dp, c.primary)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
            }
        }
    }
}

/** Speed and sleep timer as compact pills; each opens a sheet to choose. */
@Composable
private fun QuickRow() {
    val c = Tomo.colors
    val audio by AudioPlayback.state.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf<String?>(null) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(audio.sleep) {
        while (audio.sleep != null) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val remaining = Audio.sleepRemainingMs(audio.sleep, now, audio.positionMs, audio.durationMs, audio.speed)

    @Composable
    fun Pill(icon: String, label: String, description: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
        Row(
            modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (on) c.chipOn else c.card)
                .border(1.dp, if (on) c.primary else c.border, RoundedCornerShape(999.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = description }
                .padding(horizontal = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Icon(icon, 18.dp, if (on) c.primary else c.text)
            Text(label, color = if (on) c.primary else c.text, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        Pill(
            "speedometer-outline",
            Audio.formatSpeed(audio.speed),
            "Playback speed ${Audio.formatSpeed(audio.speed)}",
            Math.abs(audio.speed - 1) > 0.01,
            Modifier.weight(1f)
        ) { sheet = "speed" }
        Pill(
            "moon-outline",
            when (val s = audio.sleep) {
                null -> "Sleep"
                SleepTimer.EndOfFile -> "End of file"
                is SleepTimer.Timer -> Audio.formatClock(remaining ?: 0)
            },
            Audio.sleepLabel(audio.sleep, remaining),
            audio.sleep != null,
            Modifier.weight(1f)
        ) { sheet = "sleep" }
    }
    ActionSheet(
        visible = sheet == "speed",
        title = "Playback speed",
        onClose = { sheet = null },
        actions = Audio.SPEEDS.map { s ->
            SheetAction(
                Audio.formatSpeed(s),
                if (Math.abs(audio.speed - s) <
                    0.01
                ) {
                    "radio-button-on"
                } else {
                    "radio-button-off"
                }
            ) { AudioPlayback.setSpeed(s) }
        }
    )
    ActionSheet(
        visible = sheet == "sleep",
        title = "Sleep timer",
        onClose = { sheet = null },
        actions = SLEEP.map { (k, l) ->
            SheetAction(l, if (audio.sleepOpt == k) "radio-button-on" else "radio-button-off") { AudioPlayback.setSleep(k) }
        }
    )
}

@Composable
private fun Bookmarks(bookId: String) {
    val c = Tomo.colors
    val audio by AudioPlayback.state.collectAsStateWithLifecycle()
    val books by AppGraph.books.books.collectAsStateWithLifecycle()
    val list = books.firstOrNull { it.id == bookId }?.audio?.audioMarks ?: emptyList()
    var editing by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    fun finish(id: String) {
        AudioPlayback.setBookmarkNote(bookId, id, draft)
        editing = null
    }
    Section("Bookmarks (${list.size})") {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(c.chipOn)
                .border(1.5.dp, c.primary, RoundedCornerShape(999.dp))
                .clickable(role = Role.Button) {
                    AudioPlayback.addBookmark("")?.let {
                        draft = ""
                        editing = it
                    }
                }
                .semantics { contentDescription = "Add a bookmark at ${Audio.spokenDuration(audio.positionMs)}" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.CenterHorizontally)
        ) {
            Icon("bookmark", 18.dp, c.primary)
            Text("Bookmark this spot · ${Audio.formatClock(audio.positionMs)}", color = c.primary, fontWeight = FontWeight.ExtraBold)
        }
        if (list.isEmpty()) {
            Text(
                "Mark a moment, add a note if you like, and jump back to it any time.",
                Modifier.fillMaxWidth(),
                color = c.muted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
        list.forEach { m ->
            val chapter = audio.chapters.getOrNull(AudioChapters.chapterIndexAt(audio.chapters, m.positionMs))?.title
            val isEditing = editing == m.id
            SwipeRow(left = SwipeSide("trash", c.danger) { AudioPlayback.deleteBookmark(bookId, m.id) }) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(c.card, RoundedCornerShape(Tomo.design.radius.md.dp))
                        .border(1.dp, c.border, RoundedCornerShape(Tomo.design.radius.md.dp))
                        .padding(Space.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.md)
                ) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.chipOn)
                            .clickable(role = Role.Button) { AudioPlayback.seekTo(m.positionMs) }
                            .semantics {
                                contentDescription =
                                    "Jump to ${Audio.spokenDuration(m.positionMs)}${if (m.note.isNotEmpty()) ", ${m.note}" else ""}"
                            }
                            .padding(vertical = 6.dp, horizontal = Space.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon("play", 12.dp, c.primary)
                        Text(Audio.formatClock(m.positionMs), color = c.primary, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (isEditing) {
                            TextInput(draft, {
                                draft = it
                            }, "Add a note…", label = "Bookmark note", maxLength = 200, autoFocus = true, onSubmit = { finish(m.id) })
                        } else {
                            Text(
                                m.note.ifEmpty { "Add a note…" },
                                Modifier.clickable(role = Role.Button) {
                                    draft = m.note
                                    editing = m.id
                                },
                                color = if (m.note.isNotEmpty()) c.text else c.faint,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (chapter != null) Text(chapter, color = c.muted, fontSize = 13.sp, maxLines = 1)
                    }
                    Box(
                        Modifier.size(32.dp).clickable(role = Role.Button) { AudioPlayback.deleteBookmark(bookId, m.id) }
                            .semantics { contentDescription = "Delete bookmark at ${Audio.spokenDuration(m.positionMs)}" },
                        contentAlignment = Alignment.Center
                    ) { Icon("trash-outline", 20.dp, c.faint) }
                }
            }
        }
    }
}
