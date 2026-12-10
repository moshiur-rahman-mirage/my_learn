package com.mylearn.tracker.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.alarm.AlarmState
import com.mylearn.tracker.alarm.WakeAlarmNative
import com.mylearn.tracker.data.repo.ItemDetail
import com.mylearn.tracker.data.repo.ShortReads
import com.mylearn.tracker.data.repo.WakeAlarms
import com.mylearn.tracker.domain.AsleepReason
import com.mylearn.tracker.domain.AwakeState
import com.mylearn.tracker.domain.NoteFormat
import com.mylearn.tracker.domain.WakeAlarm
import com.mylearn.tracker.domain.WakeAlarmSettings
import com.mylearn.tracker.domain.WakeOutcome
import com.mylearn.tracker.reader.NoteMode
import com.mylearn.tracker.ui.components.ButtonKind
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.Note
import com.mylearn.tracker.ui.components.TextInput
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Port of mobile/src/app/wake-alarm.tsx. While it rings: one button, "Start reading". Then a light note from the chosen
// plans, with a timer that counts only active reading. Doze off (no scrolling, a missed "Still awake?" check, leaving
// the app) and the alarm rings again after the recheck delay. When the timer reaches the target the morning is done.
// No Stop, no Snooze; only an awkward emergency exit.

private const val HEARTBEAT_MS = 20_000L
private const val END = 0.97f
private val DARK = Color(0xFF0B0D0C)

@Composable
private fun clockText(): (LocalDateTime) -> String {
    val locale = LocalConfiguration.current.locales[0]
    val fmt = remember(locale) { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale) }
    return { fmt.format(it) }
}

private fun atMillis(ms: Long): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault())

/** Light status-bar icons while [on] (the dark ringing screen), put back afterwards (RN: StatusBar light-content). */
@Composable
internal fun LightStatusIcons(on: Boolean) {
    val view = LocalView.current
    DisposableEffect(on) {
        val window = (view.context as? android.app.Activity)?.window
        val controller = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        val before = controller?.isAppearanceLightStatusBars
        if (on) controller?.isAppearanceLightStatusBars = false
        onDispose { if (on && before != null) controller.isAppearanceLightStatusBars = before }
    }
}

/** Keeps the screen on while [on] (expo-keep-awake). */
@Composable
private fun KeepAwake(on: Boolean) {
    val view = LocalView.current
    DisposableEffect(on) {
        if (on) view.keepScreenOn = true
        onDispose { if (on) view.keepScreenOn = false }
    }
}

@Composable
fun WakeAlarmScreen() {
    val c = Tomo.colors
    val context = LocalContext.current
    val activity = LocalActivity.current
    val navigator = LocalNavigator.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val changes by WakeAlarmNative.changes.collectAsStateWithLifecycle()

    var nat by remember { mutableStateOf(WakeAlarmNative.state(context)) }
    var settings by remember { mutableStateOf<WakeAlarmSettings?>(null) }
    var finished by remember { mutableStateOf<WakeOutcome?>(null) }
    var emergency by remember { mutableStateOf(false) }

    fun refresh() {
        nat = WakeAlarmNative.state(context)
    }
    LaunchedEffect(changes) { refresh() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh() }
    LaunchedEffect(Unit) { settings = runCatching { AppGraph.read { WakeAlarms.read(it) } }.getOrNull() }

    val inSession = nat.sessionActive && finished == null
    // no way back to the app while the morning is on
    BackHandler(enabled = inSession) {}

    fun leave() {
        // only now: cleared when the morning ended, the result would vanish behind the lock screen
        activity?.let { WakeAlarmNative.showOverLockScreen(it, false) }
        navigator.back()
    }

    fun finish(outcome: WakeOutcome) {
        val state = WakeAlarmNative.state(context)
        WakeAlarmNative.finishSession(context, outcome.wire)
        scope.launch {
            val day = state.day
            if (day != null && !state.test) runCatching { AppGraph.write { WakeAlarms.recordOutcome(it, day, outcome) } }
        }
        finished = outcome
        refresh()
        if (outcome == WakeOutcome.DONE) haptic.performHapticFeedback(HapticFeedbackType.Confirm)
    }

    val done = finished
    if (done != null) {
        Finished(done, ::leave)
        return
    }
    val st = settings
    if (!nat.sessionActive || st == null) {
        Column(
            Modifier.fillMaxSize().background(c.bg).padding(Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.lg, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (nat.sessionActive) {
                CircularProgressIndicator(color = c.primary)
            } else {
                Icon("alarm-outline", 48.dp, c.muted)
                Text("No alarm is ringing", color = c.text, style = Tomo.type.title, textAlign = TextAlign.Center)
                Box(
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(Tomo.design.radius.pill.dp))
                        .background(c.primary)
                        .clickable(role = Role.Button, onClick = ::leave)
                        .padding(horizontal = Space.xl),
                    contentAlignment = Alignment.Center
                ) { Text("Back to Tomo", color = c.primaryText, fontWeight = FontWeight.ExtraBold) }
            }
        }
        return
    }

    val targetMs = st.readMinutes * 60_000L
    LightStatusIcons(!nat.reading)
    Box(Modifier.fillMaxSize().background(DARK)) {
        if (!nat.reading) {
            Ringing(nat, targetMs) {
                WakeAlarmNative.startReading(context)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                refresh()
            }
        } else {
            Reading(nat, st, targetMs, emergency, onFinish = { finish(WakeOutcome.DONE) })
        }
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Text(
            "Emergency exit",
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = Space.lg, bottom = bottom + Space.sm)
                .clickable(role = Role.Button) { emergency = true }
                .padding(Space.sm)
                .semantics { contentDescription = "Emergency exit" },
            // faint on purpose, but readable on both the dark ringing screen and the light page
            color = if (nat.reading) c.faint else Color(0x77FFFFFF),
            fontSize = 12.sp
        )
        if (emergency) {
            EmergencyExit(onCancel = { emergency = false }, onConfirm = {
                emergency = false
                finish(WakeOutcome.SKIPPED)
            })
        }
    }
}

@Composable
private fun Ringing(state: AlarmState, targetMs: Long, onStart: () -> Unit) {
    val c = Tomo.colors
    val clock = clockText()
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = LocalDateTime.now()
        }
    }
    val resumed = state.activeMs > 0
    Column(
        Modifier.fillMaxSize().padding(Space.xl),
        verticalArrangement = Arrangement.spacedBy(Space.lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            when {
                state.test -> "TEST ALARM"
                state.ringCount > 1 -> "RING ${state.ringCount} OF ${state.maxRings}"
                else -> "GOOD MORNING"
            },
            style = Tomo.type.overline,
            color = c.heroAccent
        )
        Text(clock(now), color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.ExtraLight)
        Text(
            if (resumed) {
                "You dozed off. ${WakeAlarm.formatClock(state.activeMs)} of ${WakeAlarm.formatClock(targetMs)} already read: " +
                    "finish the rest to stop the alarm."
            } else {
                "Read for ${Math.round(targetMs / 60_000.0)} minutes to stop the alarm."
            },
            color = Color(0xCCFFFFFF),
            fontSize = 17.sp,
            lineHeight = 24.sp,
            textAlign = TextAlign.Center
        )
        Row(
            Modifier
                .padding(top = Space.xl)
                .heightIn(min = 72.dp)
                .clip(RoundedCornerShape(Tomo.design.radius.pill.dp))
                .background(c.heroAccent)
                .clickable(role = Role.Button, onClick = onStart)
                .padding(horizontal = Space.xl)
                .semantics { contentDescription = if (resumed) "Continue reading" else "Start reading" },
            horizontalArrangement = Arrangement.spacedBy(Space.md, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon("book-outline", 26.dp, DARK)
            Text(if (resumed) "Continue reading" else "Start reading", color = DARK, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text(
            when {
                state.ringing ->
                    "The sound stops when you start. Doze off and it rings again after ${Math.round(state.recheckMs / 60_000.0)} minutes."

                state.reringAt > 0 -> "Missed it? It rings again at ${clock(atMillis(state.reringAt))} unless you start now."

                else -> "Start now to finish your morning reading."
            },
            color = Color(0x77FFFFFF),
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun Reading(state: AlarmState, settings: WakeAlarmSettings, targetMs: Long, paused: Boolean, onFinish: () -> Unit) {
    val c = Tomo.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val owner = LocalLifecycleOwner.current
    val clock = clockText()
    val recheckMs = state.recheckMs
    var detail by remember { mutableStateOf<ItemDetail?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var atEnd by remember { mutableStateOf(false) }
    var awake by remember { mutableStateOf(WakeAlarm.startAwake(System.currentTimeMillis(), state.activeMs)) }
    var reringAt by remember { mutableStateOf<LocalDateTime?>(null) }
    val seen = remember { mutableListOf<Long>() }
    val lastScroll = remember { longArrayOf(0L) }
    val lastFraction = remember { floatArrayOf(0f) }
    val marked = remember { booleanArrayOf(false) }
    val finishedOnce = remember { booleanArrayOf(false) }
    val pausedNow by rememberUpdatedState(paused)
    val onFinishNow by rememberUpdatedState(onFinish)
    val detailId = detail?.item?.id ?: -1L
    val detailIdNow by rememberUpdatedState(detailId)
    val resumeId = remember { if (state.itemId > 0) state.itemId else null }

    suspend fun fetchNote(fresh: Boolean): Any = try {
        AppGraph.read { db ->
            var found = if (!fresh && resumeId != null) ItemDetail.load(db, resumeId) else null
            if (found == null) {
                val pick = ShortReads.pickWakeRead(db, settings.planIds, seen.toList(), maxOf(10, settings.readMinutes * 2))
                found = pick?.let { ItemDetail.load(db, it.itemId) }
            }
            if (found == null || found.note.content?.trim().isNullOrEmpty() || found.note.format == null) {
                "There is no note to read. Add notes to the chosen plans, or use the emergency exit."
            } else {
                found
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        e.message ?: e.toString()
    }

    fun show(result: Any) {
        if (result is String) {
            loadError = result
            return
        }
        val d = result as ItemDetail
        loadError = null
        seen += d.item.id
        marked[0] = false
        lastScroll[0] = System.currentTimeMillis()
        lastFraction[0] = 0f
        atEnd = false
        detail = d
        WakeAlarmNative.saveProgress(context, awake.activeMs, d.item.id)
    }

    val scope = rememberCoroutineScope()
    fun load(fresh: Boolean) {
        scope.launch { show(fetchNote(fresh)) }
    }
    LaunchedEffect(Unit) { show(fetchNote(false)) }

    // the clock: credit active time, open checks, notice dozing off
    LaunchedEffect(recheckMs) {
        while (true) {
            delay(1000)
            val prev = awake
            if (pausedNow && prev.asleep == null) {
                awake = WakeAlarm.pauseAwake(prev, System.currentTimeMillis())
                continue
            }
            val foreground = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            val next = WakeAlarm.tick(prev, System.currentTimeMillis(), foreground)
            if (next.checkInShownAt != null && prev.checkInShownAt == null) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            if (next.asleep != null && prev.asleep == null) {
                // dozed off: the next ring is set for the recheck delay from now, and the screen may sleep
                WakeAlarmNative.keepAlive(context, recheckMs)
                WakeAlarmNative.saveProgress(context, next.activeMs, detailIdNow)
                reringAt = LocalDateTime.now().plusNanos(recheckMs * 1_000_000)
            }
            awake = next
        }
    }

    // while awake: keep the screen on, keep pushing the next ring back, save progress
    val isAwake = awake.asleep == null
    KeepAwake(isAwake)
    LaunchedEffect(isAwake, recheckMs) {
        if (!isAwake) return@LaunchedEffect
        WakeAlarmNative.keepAlive(context, recheckMs)
        while (true) {
            delay(HEARTBEAT_MS)
            WakeAlarmNative.keepAlive(context, recheckMs)
            WakeAlarmNative.saveProgress(context, awake.activeMs, detailIdNow)
        }
    }

    // the target reached: done
    LaunchedEffect(awake.activeMs >= targetMs) {
        if (awake.activeMs < targetMs || finishedOnce[0]) return@LaunchedEffect
        finishedOnce[0] = true
        onFinishNow()
    }

    fun poke() {
        awake = WakeAlarm.interact(awake, System.currentTimeMillis())
    }

    fun onProgress(fraction: Float) {
        val now = System.currentTimeMillis()
        if (WakeAlarm.scrollCounts(lastFraction[0].toDouble(), fraction.toDouble(), now - lastScroll[0])) poke()
        lastScroll[0] = now
        lastFraction[0] = fraction
        val d = detail
        if (fraction >= END && d != null && !marked[0]) {
            marked[0] = true
            atEnd = true
            scope.launch { runCatching { AppGraph.write { ShortReads.markRead(it, d.item.id) } } }
        }
    }

    val progress = minOf(1f, awake.activeMs.toFloat() / targetMs)
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(Modifier.fillMaxSize().background(c.bg)) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(c.card)
                .padding(top = top + Space.sm, start = Space.lg, end = Space.lg, bottom = Space.md),
            verticalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                Icon("alarm-outline", 20.dp, c.primary)
                Column(Modifier.weight(1f)) {
                    Text(detail?.item?.name ?: "Finding something light…", color = c.text, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    detail?.let { Text(it.planName, color = c.muted, fontSize = 12.sp, maxLines = 1) }
                }
                Text(
                    "${WakeAlarm.formatClock(awake.activeMs)} / ${WakeAlarm.formatClock(targetMs)}",
                    Modifier.semantics {
                        contentDescription = "${WakeAlarm.formatClock(awake.activeMs)} of ${WakeAlarm.formatClock(targetMs)} read"
                    },
                    color = c.text,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(c.track)) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(c.primary))
            }
            Text(
                "Only active reading counts: scroll as you read and answer the “Still awake?” checks.",
                color = c.muted,
                fontSize = 12.sp
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            val err = loadError
            val d = detail
            when {
                err != null -> Column(
                    Modifier.fillMaxSize().padding(Space.xl),
                    verticalArrangement = Arrangement.spacedBy(Space.md, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon("document-outline", 40.dp, c.muted)
                    Text(err, color = c.text, textAlign = TextAlign.Center)
                    Box(
                        Modifier.heightIn(min = 44.dp).clickable(role = Role.Button) {
                            loadError = null
                            load(true)
                        },
                        contentAlignment = Alignment.Center
                    ) { Text("Try again", color = c.primary, fontWeight = FontWeight.ExtraBold) }
                }

                d != null -> androidx.compose.runtime.key(d.item.id) {
                    Note(
                        d.note.content ?: "",
                        d.note.format ?: NoteFormat.MARKDOWN,
                        d.planNames,
                        Modifier.fillMaxSize(),
                        mode = NoteMode.PAGE,
                        onProgress = ::onProgress,
                        onTap = ::poke
                    )
                }

                else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = c.primary) }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .background(c.card)
                .padding(start = Space.lg, end = Space.lg, top = Space.sm, bottom = bottom + Space.xl + Space.md),
            horizontalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(Tomo.design.radius.pill.dp))
                    .background(if (atEnd) c.primary else c.chipOn)
                    .clickable(role = Role.Button) {
                        poke()
                        load(true)
                    },
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(if (atEnd) "arrow-forward" else "shuffle", 18.dp, if (atEnd) c.primaryText else c.text)
                Text(
                    if (atEnd) "Next note" else "Something else",
                    color = if (atEnd) c.primaryText else c.text,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // "Still awake?"
    val shownAt = awake.checkInShownAt
    if (shownAt != null && awake.asleep == null) {
        FullDialog {
            Box(Modifier.fillMaxSize().background(Color(0xAA000000)).padding(Space.xl), contentAlignment = Alignment.Center) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(Tomo.design.radius.card.dp)).background(c.card).padding(Space.xl),
                    verticalArrangement = Arrangement.spacedBy(Space.lg),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Still awake?", color = c.text, style = Tomo.type.title)
                    CheckInCountdown(shownAt)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clip(RoundedCornerShape(Tomo.design.radius.pill.dp))
                            .background(c.primary)
                            .clickable(role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                awake = WakeAlarm.answerCheckIn(awake, System.currentTimeMillis())
                            }
                            .semantics { contentDescription = "Yes, I am awake" },
                        horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon("checkmark", 26.dp, c.primaryText)
                        Text("I’m awake", color = c.primaryText, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }

    // dozed off: dim, and say when it rings again
    val asleep = awake.asleep
    if (asleep != null) {
        FullDialog {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xEE000000))
                    .clickable(role = Role.Button) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val now = System.currentTimeMillis()
                        awake = WakeAlarm.answerCheckIn(WakeAlarm.interact(awake, now), now)
                    }
                    .semantics { contentDescription = "I am awake, keep reading" }
                    .padding(Space.xl),
                verticalArrangement = Arrangement.spacedBy(Space.lg, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon("moon-outline", 44.dp, Color(0xAAFFFFFF))
                Text(
                    if (asleep == AsleepReason.LEFT_APP) "You left the reading" else "Looks like you dozed off",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    "The timer is paused at ${WakeAlarm.formatClock(awake.activeMs)}. " +
                        (reringAt?.let { "The alarm rings again at about ${clock(it)}." } ?: "") +
                        "\nTap anywhere to keep reading.",
                    color = Color(0xAAFFFFFF),
                    textAlign = TextAlign.Center,
                    lineHeight = 21.sp
                )
            }
        }
    }
}

@Composable
private fun FullDialog(content: @Composable BoxScope.() -> Unit) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false)
    ) { Box(Modifier.fillMaxSize(), content = content) }
}

@Composable
private fun CheckInCountdown(shownAt: Long) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(250)
            now = System.currentTimeMillis()
        }
    }
    val left = maxOf(0L, WakeAlarm.AWAKE.checkInWindowMs - (now - shownAt))
    Text("Answer within ${Math.ceil(left / 1000.0).toInt()} s or the timer pauses.", color = Tomo.colors.muted)
}

@Composable
private fun Finished(outcome: WakeOutcome, onClose: () -> Unit) {
    val c = Tomo.colors
    val done = outcome == WakeOutcome.DONE
    Column(
        Modifier.fillMaxSize().background(c.bg).padding(Space.xl),
        verticalArrangement = Arrangement.spacedBy(Space.lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(if (done) "sunny" else "close-circle-outline", 64.dp, if (done) c.primary else c.muted)
        Text(if (done) "You’re up ✓" else "Alarm skipped", color = c.text, style = Tomo.type.display, textAlign = TextAlign.Center)
        Text(
            if (done) {
                "Morning reading done. The alarm is off until next time."
            } else {
                "The alarm is off for today. This morning is recorded as skipped."
            },
            color = c.muted,
            textAlign = TextAlign.Center,
            lineHeight = 21.sp
        )
        Box(
            Modifier
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(Tomo.design.radius.pill.dp))
                .background(c.primary)
                .clickable(role = Role.Button, onClick = onClose)
                .padding(horizontal = Space.xl),
            contentAlignment = Alignment.Center
        ) { Text("Continue to Tomo", color = c.primaryText, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
    }
}

/** Leaving without reading: hold a button for 10 seconds, then type a sentence. */
@Composable
private fun EmergencyExit(onCancel: () -> Unit, onConfirm: () -> Unit) {
    val c = Tomo.colors
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val phrase = remember { WakeAlarm.emergencyPhrase() }
    var heldMs by remember { mutableStateOf(0L) }
    var unlocked by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    val shape = RoundedCornerShape(Tomo.design.radius.md.dp)
    val keyboard = LocalSoftwareKeyboardController.current
    // the stop button sits under the field: once the sentence is right, put the keyboard away so nothing hides it
    val sentenceRight = unlocked && WakeAlarm.phraseMatches(typed, phrase)
    LaunchedEffect(sentenceRight) { if (sentenceRight) keyboard?.hide() }
    Dialog(onDismissRequest = onCancel) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Tomo.design.radius.card.dp))
                .background(c.card)
                .verticalScroll(rememberScrollState())
                .padding(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            Text("Emergency exit", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "For when you really can’t read now. The alarm stops for today and this morning is recorded as skipped.",
                color = c.muted,
                lineHeight = 20.sp
            )
            if (!unlocked) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(shape)
                        .background(c.track)
                        .pointerInput(Unit) {
                            detectTapGestures(onPress = {
                                val job: Job = scope.launch {
                                    val started = System.currentTimeMillis()
                                    while (true) {
                                        val ms = System.currentTimeMillis() - started
                                        heldMs = ms
                                        if (ms >= WakeAlarm.EMERGENCY_HOLD_MS) {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            unlocked = true
                                            break
                                        }
                                        delay(100)
                                    }
                                }
                                tryAwaitRelease()
                                job.cancel()
                                if (!unlocked) heldMs = 0
                            })
                        }
                        .semantics { contentDescription = "Hold for 10 seconds" },
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.matchParentSize()) {
                        Box(
                            Modifier
                                .fillMaxWidth(minOf(1f, heldMs.toFloat() / WakeAlarm.EMERGENCY_HOLD_MS))
                                .fillMaxHeight()
                                .background(c.danger)
                        )
                    }
                    Text(
                        if (heldMs >
                            0
                        ) {
                            "Keep holding… ${Math.ceil((WakeAlarm.EMERGENCY_HOLD_MS - heldMs) / 1000.0).toInt()} s"
                        } else {
                            "Hold for 10 seconds"
                        },
                        color = c.text,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Text("Type: $phrase", color = c.text, fontWeight = FontWeight.ExtraBold)
                TextInput(
                    typed,
                    { typed = it },
                    "",
                    Modifier.fillMaxWidth(),
                    label = "Type the sentence shown",
                    onSubmit = { keyboard?.hide() }
                )
                val ok = WakeAlarm.phraseMatches(typed, phrase)
                TomoButton(
                    "Stop the alarm for today",
                    { onConfirm() },
                    Modifier.fillMaxWidth(),
                    kind = ButtonKind.DANGER,
                    enabled = ok
                )
            }
            Box(
                Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.Button, onClick = onCancel),
                contentAlignment = Alignment.Center
            ) { Text("Back to reading", color = c.primary, fontWeight = FontWeight.ExtraBold) }
        }
    }
}
