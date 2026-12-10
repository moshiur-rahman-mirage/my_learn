package com.mylearn.tracker.ui.components

import android.graphics.BitmapFactory
import android.text.format.DateFormat
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.BackupReminders
import com.mylearn.tracker.data.repo.WakeAlarms
import com.mylearn.tracker.domain.Audio
import com.mylearn.tracker.domain.BackupReminder
import com.mylearn.tracker.domain.BookFormat
import com.mylearn.tracker.domain.LibraryList
import com.mylearn.tracker.domain.ReadingTime
import com.mylearn.tracker.domain.WakeAlarm
import com.mylearn.tracker.platform.Notifier
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Under Home: a gentle backup nudge when the last snapshot is older than the chosen interval, and links to the weekly
 * review and the morning alarm (ui/HomeNudges.tsx).
 */
@Composable
fun HomeNudges() {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val q = rememberQuery("backup-nudge") { db -> BackupReminders.status(db) }
    var hidden by rememberSaveable { mutableStateOf(false) }
    val data = q.data
    Column(Modifier.padding(start = Space.lg, end = Space.lg, top = Space.xs), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        if (data != null && data.due && !hidden) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Tomo.design.radius.card.dp))
                    .background(c.chipOn)
                    .border(1.dp, c.border, RoundedCornerShape(Tomo.design.radius.card.dp))
                    .padding(start = Space.md, top = Space.sm, bottom = Space.sm, end = Space.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                Icon("cube-outline", 18.dp, c.primary)
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clickable(role = Role.Button) { navigator.go(Routes.SETTINGS) },
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Time for a snapshot", color = c.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    val last = data.last
                    Text(
                        (
                            if (last !=
                                null
                            ) {
                                "Last one was ${BackupReminder.ageLabel(last, Instant.now())}. "
                            } else {
                                "You have not saved one yet. "
                            }
                            ) +
                            "Tap to back up.",
                        color = c.muted,
                        fontSize = 12.sp
                    )
                }
                Box(
                    Modifier
                        .size(44.dp)
                        .clickable(role = Role.Button) { hidden = true }
                        .semantics { contentDescription = "Remind me later" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon("close", 18.dp, c.faint)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
            Row(
                Modifier
                    .heightIn(min = 36.dp)
                    .clickable(role = Role.Button) { navigator.go(Routes.WEEKLY_REVIEW) }
                    .semantics(mergeDescendants = true) { contentDescription = "Open the weekly review" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                Icon("stats-chart-outline", 15.dp, c.primary)
                Text("Weekly review", color = c.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Icon("chevron-forward", 14.dp, c.faint)
            }
            AlarmLink()
        }
    }
}

/** A time like "5:00 AM" or "05:00", as the phone's 12/24-hour setting writes it. */
fun clockTime(t: LocalDateTime): String {
    val pattern = DateFormat.getBestDateTimePattern(
        java.util.Locale.getDefault(),
        if (DateFormat.is24HourFormat(AppGraph.context)) "Hmm" else "hmm"
    )
    return DateFormat.format(pattern, Date.from(t.atZone(ZoneId.systemDefault()).toInstant())).toString()
}

/** "⏰ Alarm 5:00 am" (or "Morning alarm" when off): opens the alarm page. For Home and Settings (ui/AlarmLink.tsx). */
@Composable
fun AlarmLink(row: Boolean = false) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val q = rememberQuery("wake-alarm-link") { db -> WakeAlarms.read(db) }
    val next = q.data?.let { WakeAlarm.next(LocalDateTime.now(), it) }
    val time = next?.let(::clockTime)
    val open = { navigator.go(Routes.ALARM) }
    // an alarm that is on but may not ring (a permission or battery setting is missing) says so on Home
    val context = androidx.compose.ui.platform.LocalContext.current
    var problem by remember { mutableStateOf(false) }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        problem = !(
            Notifier.canNotify(context) &&
                com.mylearn.tracker.alarm.WakeAlarmNative.canScheduleExact(context) &&
                com.mylearn.tracker.alarm.WakeAlarmNative.canUseFullScreenIntent(context) &&
                com.mylearn.tracker.alarm.WakeAlarmNative.batteryUnrestricted(context)
            )
    }
    val warn = next != null && problem
    if (row) {
        val status = if (time != null) "On · $time" else "Off"
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = open)
                .clearAndSetSemantics {
                    contentDescription = "Morning alarm, $status"
                    role = Role.Button
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            Icon("alarm-outline", 20.dp, c.primary)
            Text("Morning alarm", Modifier.weight(1f), color = c.text, fontWeight = FontWeight.SemiBold)
            Text(status, color = if (next != null) c.primary else c.muted, fontWeight = FontWeight.Bold)
            Icon("chevron-forward", 18.dp, c.faint)
        }
        return
    }
    Row(
        Modifier
            .heightIn(min = 36.dp)
            .clickable(role = Role.Button, onClick = open)
            .clearAndSetSemantics {
                contentDescription = if (time != null) {
                    "Morning alarm at $time${if (warn) ". It may not ring: check its settings" else ""}"
                } else {
                    "Set a morning alarm"
                }
                role = Role.Button
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        Icon(if (next != null) "alarm" else "alarm-outline", 15.dp, c.primary)
        Text(
            if (time != null) "Alarm $time${if (warn) " · check settings" else ""}" else "Morning alarm",
            color = if (warn) c.warn else c.primary,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
        Icon("chevron-forward", 14.dp, c.faint)
    }
}

/**
 * A compact card inside Home's scrolling content, just above the plans section: the e-book you opened last and have
 * not finished. Hidden when there is none (ui/ContinueBookCard.tsx).
 */
@Composable
fun ContinueBookCard(padX: Dp = Space.lg) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val library = AppGraph.books
    val books by library.books.collectAsStateWithLifecycle()
    val days by AppGraph.readingTime.days.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            library.load()
            AppGraph.readingTime.load()
        }
    }
    val book = remember(books) { LibraryList.continueBook(books) } ?: return
    // the mini player already shows the audiobook that is loaded
    val loaded by com.mylearn.tracker.platform.AudioPlayback.state.collectAsStateWithLifecycle()
    if (book.format == BookFormat.AUDIO && loaded.bookId == book.id) return
    val readToday = ReadingTime.minutesOn(days, ReadingTime.dayKey(System.currentTimeMillis()))
    val audio = book.format == BookFormat.AUDIO
    val pct = (book.fraction.coerceIn(0.0, 1.0) * 100).roundToInt()
    val durationMs = book.audio?.durationMs ?: 0
    val left = max(0, durationMs - (book.audio?.positionMs ?: 0))
    val sub = if (audio) {
        (if (durationMs > 0) Audio.formatLeft(left) else "$pct%") + (if (readToday > 0) " · Today: $readToday min" else "")
    } else {
        "$pct%" + (if (readToday > 0) " · Read today: $readToday min" else "")
    }
    val title = book.title.ifEmpty { book.fileName }
    val label = "${if (audio) "Continue listening to" else "Continue book"} $title, " +
        (if (audio && durationMs > 0) Audio.formatLeft(left) else "$pct% ${if (audio) "played" else "read"}") +
        (if (readToday > 0) ", read $readToday minutes today" else "")
    val cover by produceState<ImageBitmap?>(null, book.id, book.hasCover) {
        value = if (!audio && book.hasCover) {
            withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(library.coverFile(book).path)?.asImageBitmap() }.getOrNull()
            }
        } else {
            null
        }
    }
    val shape = RoundedCornerShape(Tomo.design.radius.card.dp)
    Box(Modifier.padding(horizontal = padX)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(c.card)
                .border(1.dp, c.border, shape)
                .clickable(role = Role.Button) { navigator.go(if (audio) Routes.audio(book.id) else Routes.book(book.id)) }
                .clearAndSetSemantics {
                    contentDescription = label
                    role = Role.Button
                }
                .padding(start = Space.sm, top = Space.sm, bottom = Space.sm, end = Space.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            val thumb = Modifier.size(36.dp, 50.dp).clip(RoundedCornerShape(4.dp))
            when {
                audio -> Box(thumb.background(c.primary), contentAlignment = Alignment.Center) { Icon("headset", 20.dp, c.primaryText) }

                cover != null -> Image(cover!!, null, thumb.background(c.track), contentScale = ContentScale.Crop)

                book.hasCover -> Box(thumb.background(c.track))

                else -> Box(thumb.background(c.primary), contentAlignment = Alignment.Center) {
                    Text(book.format.uppercase(), color = c.primaryText, fontWeight = FontWeight.Black, fontSize = 10.sp)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(if (audio) "CONTINUE LISTENING" else "CONTINUE BOOK", style = Tomo.type.overline, color = c.primary)
                Text(
                    title,
                    style = Tomo.type.body,
                    color = c.text,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(sub, style = Tomo.type.caption, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon("play-circle", 32.dp, c.primary)
        }
    }
}
