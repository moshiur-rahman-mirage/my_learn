package com.mylearn.tracker.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.alarm.WakeAlarmNative
import com.mylearn.tracker.data.repo.WakeAlarms
import com.mylearn.tracker.data.repo.WakePlanChoice
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.WakeAlarm
import com.mylearn.tracker.domain.WakeAlarmSettings
import com.mylearn.tracker.domain.WakeOutcome
import com.mylearn.tracker.platform.Notifier
import com.mylearn.tracker.platform.WakeAlarmSync
import com.mylearn.tracker.ui.components.AlertButton
import com.mylearn.tracker.ui.components.Card
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// Port of mobile/src/app/alarm.tsx and ui/WakeAlarmSettings.tsx: the morning alarm's own page (from Home and Settings).

private val DAY_LABELS = listOf("S", "M", "T", "W", "T", "F", "S")
private val DAY_NAMES = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
private const val TEST_DELAY_MS = 10_000L

private class Perms(val notifications: Boolean, val exact: Boolean, val fullScreen: Boolean, val battery: Boolean)

private class Loaded(
    val settings: WakeAlarmSettings,
    val plans: List<WakePlanChoice>,
    val history: Map<String, WakeOutcome>,
    val morningArticles: Int = 0
)

// last page contents, so reopening the page shows them instantly while the fresh read runs
private var lastLoaded: Loaded? = null

@Composable
fun AlarmScreen() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.lg).padding(bottom = Space.xl * 2)) {
        Card(Modifier.fillMaxWidth(), padding = Space.lg) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.lg)) { WakeAlarmSettingsBody() }
        }
    }
}

@Composable
private fun WakeAlarmSettingsBody() {
    val c = Tomo.colors
    val context = LocalContext.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val locale = LocalConfiguration.current.locales[0]
    val timeFmt = remember(locale) { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale) }
    val weekday = remember(locale) { DateTimeFormatter.ofPattern("EEE", locale) }
    fun whenText(d: LocalDateTime) = "${weekday.format(d)} ${timeFmt.format(d)}"

    var loaded by remember { mutableStateOf(lastLoaded) }
    var perms by remember { mutableStateOf<Perms?>(null) }
    var busy by remember { mutableStateOf(false) }
    var timeDialog by remember { mutableStateOf(false) }
    var testAt by remember { mutableStateOf<LocalDateTime?>(null) }
    var visits by remember { mutableIntStateOf(0) }
    val changed by AppGraph.changed.collectAsStateWithLifecycle()
    val nativeChanges by WakeAlarmNative.changes.collectAsStateWithLifecycle()

    fun readPerms() = Perms(
        Notifier.canNotify(context),
        WakeAlarmNative.canScheduleExact(context),
        WakeAlarmNative.canUseFullScreenIntent(context),
        WakeAlarmNative.batteryUnrestricted(context)
    )

    // reloaded on every visit: a plan's menu may have changed the morning plans meanwhile; and coming back from the
    // system's permission screens
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        visits++
        perms = readPerms()
    }
    LaunchedEffect(visits, changed) {
        try {
            val from = Dates.addDays(Dates.today(), -6)
            suspend fun read() = AppGraph.read { db ->
                Loaded(WakeAlarms.read(db), WakeAlarms.plans(db), WakeAlarms.outcomes(db, from), WakeAlarms.morningArticleIds(db).size)
            }
            // show the page right away; housekeeping happens after, and re-reads only if it changed something
            loaded = read().also { lastLoaded = it }
            perms = readPerms()
            val synced = runCatching { WakeAlarmSync.syncOutcomes(context) }.getOrDefault(false)
            val migrated = runCatching { AppGraph.write { WakeAlarms.migrateSavedSwitch(it) } }.isSuccess
            if (synced || migrated) loaded = read().also { lastLoaded = it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            alerts.show("Couldn’t load the wake-up alarm", e.message ?: e.toString())
        }
    }

    val l = loaded
    if (l == null) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
            com.mylearn.tracker.ui.components.SkeletonBlock(Modifier.fillMaxWidth(0.5f).height(22.dp))
            com.mylearn.tracker.ui.components.SkeletonBlock(Modifier.fillMaxWidth().height(64.dp))
            com.mylearn.tracker.ui.components.SkeletonBlock(Modifier.fillMaxWidth().height(110.dp))
        }
        return
    }
    val s = l.settings
    val session = remember(nativeChanges, visits) { WakeAlarmNative.state(context).sessionActive }

    fun update(patch: (WakeAlarmSettings) -> WakeAlarmSettings) {
        if (busy) return
        val next = patch(s)
        busy = true
        scope.launch {
            try {
                AppGraph.write { WakeAlarms.save(it, next) }
                loaded = Loaded(next, l.plans, l.history, l.morningArticles)
                WakeAlarmSync.apply(context, next)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                alerts.show("Couldn’t update the alarm", e.message ?: e.toString())
            } finally {
                busy = false
            }
        }
    }

    val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            alerts.show(
                "Notifications are off",
                "The alarm shows itself through a notification. Allow notifications for Tomo in system settings."
            )
            return@rememberLauncherForActivityResult
        }
        val p = readPerms()
        perms = p
        if (!p.exact) {
            alerts.show(
                "Allow alarms",
                "Tomo needs “Alarms & reminders” permission to ring at an exact time.",
                listOf(
                    AlertButton("Later", cancel = true),
                    AlertButton("Open settings") { WakeAlarmNative.openExactAlarmSettings(context) }
                )
            )
        }
        update { it.copy(enabled = true) }
    }

    fun toggle(enabled: Boolean) {
        if (!enabled) {
            update { it.copy(enabled = false) }
        } else if (!Notifier.canNotify(context)) {
            notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val p = readPerms()
            perms = p
            if (!p.exact) {
                alerts.show(
                    "Allow alarms",
                    "Tomo needs “Alarms & reminders” permission to ring at an exact time.",
                    listOf(
                        AlertButton("Later", cancel = true),
                        AlertButton("Open settings") { WakeAlarmNative.openExactAlarmSettings(context) }
                    )
                )
            }
            update { it.copy(enabled = true) }
        }
    }

    fun toggleDay(d: Int) {
        val days = if (d in s.days) s.days.filter { it != d } else (s.days + d).sorted()
        if (days.isEmpty()) {
            alerts.show("Choose at least one day", "Turn the alarm off instead to stop it on every day.")
            return
        }
        update { it.copy(days = days) }
    }

    fun togglePlan(id: Long) = update { it.copy(planIds = if (id in it.planIds) it.planIds.filter { x -> x != id } else it.planIds + id) }

    val chosen = l.plans.filter { !it.saved && it.id in s.planIds }
    val now = LocalDateTime.now()
    val next = WakeAlarm.next(now, s)
    val upcoming = WakeAlarm.upcoming(now, s)
    val skipping = !s.skipDate.isNullOrEmpty()
    val clock = remember(s.hour, s.minute, timeFmt) { timeFmt.format(java.time.LocalTime.of(s.hour, s.minute)) }

    // the title row
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
        Column(Modifier.weight(1f)) {
            Text("Study alarm", color = c.text, fontWeight = FontWeight.Bold)
            Text(
                "No snooze, no stop: read for a few minutes to turn it off. Doze off and it rings again.",
                color = c.muted,
                fontSize = 12.sp
            )
        }
        TomoSwitch(s.enabled, { toggle(it) }, "Wake-up study alarm", enabled = !busy && !session)
    }

    val p = perms
    if (s.enabled && p != null && (!p.exact || !p.fullScreen || !p.notifications || !p.battery)) {
        Column(
            Modifier.fillMaxWidth().border(1.dp, c.warn, RoundedCornerShape(Tomo.design.radius.md.dp)).padding(Space.md),
            verticalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            Text("The alarm may not ring properly", color = c.warn, fontWeight = FontWeight.Bold)
            if (!p.notifications) {
                Text("• Notifications are off for Tomo (system settings → Apps → Tomo).", color = c.text, fontSize = 13.sp)
            }
            if (!p.exact) {
                LinkRow("• Allow “Alarms & reminders” →") { WakeAlarmNative.openExactAlarmSettings(context) }
            }
            if (!p.battery) {
                LinkRow("• Set Tomo to “Unrestricted” battery use, so the phone does not delay it →") {
                    WakeAlarmNative.openBatterySettings(context)
                }
            }
            if (!p.fullScreen) {
                LinkRow("• Allow full-screen alerts (shows over the lock screen) →") {
                    WakeAlarmNative.openFullScreenIntentSettings(context)
                }
            }
        }
    }

    // the time
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = !busy && !session, role = Role.Button) { timeDialog = true }
            .semantics { contentDescription = "Alarm time, currently $clock" },
        horizontalArrangement = Arrangement.spacedBy(Space.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon("alarm-outline", 20.dp, c.primary)
        Text("Alarm time", Modifier.weight(1f), color = c.text, fontWeight = FontWeight.SemiBold)
        Text(clock, color = c.primary, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        Icon("chevron-forward", 18.dp, c.faint)
    }

    // the days
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Text("Days", color = c.text, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            DAY_LABELS.forEachIndexed { d, label ->
                val on = d in s.days
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (on) c.primary else c.track)
                        .clickable(enabled = !busy, role = Role.Checkbox) { toggleDay(d) }
                        .semantics {
                            contentDescription = "${DAY_NAMES[d]}, ${if (on) "on" else "off"}"
                            selected = on
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (on) c.primaryText else c.muted, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }

    // what to read
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        Text("Morning reading", color = c.text, fontWeight = FontWeight.SemiBold)
        Text(
            when {
                chosen.isNotEmpty() -> "Plans: ${chosen.joinToString(", ") { it.name }}"
                l.morningArticles > 0 -> "${l.morningArticles} saved article${if (l.morningArticles == 1) "" else "s"} chosen."
                else -> "No plans chosen: any Short Read note is used."
            },
            color = c.muted,
            fontSize = 13.sp
        )
        Text(
            "To add a plan, open it and choose ⋯ → Include in morning reading. For a saved article, open its menu in Saved " +
                "and choose Include in morning reading. Pick something light.",
            color = c.faint,
            fontSize = 12.sp
        )
    }

    Segmented(
        "Read for",
        s.readMinutes,
        WakeAlarm.READ_MINUTES.map { SegOption(it, "$it min") },
        { v -> if (!busy && !session) update { it.copy(readMinutes = v) } }
    )
    Segmented(
        "If I doze off, ring again after",
        s.recheckMinutes,
        WakeAlarm.RECHECK_MINUTES.map { SegOption(it, "$it min") },
        { v -> if (!busy) update { it.copy(recheckMinutes = v) } }
    )
    Segmented(
        "Get louder over",
        s.rampSeconds,
        WakeAlarm.RAMP_SECONDS.map { SegOption(it, if (it == 0) "Full at once" else "$it s") },
        { v -> if (!busy) update { it.copy(rampSeconds = v) } }
    )

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
        Text("Vibrate", Modifier.weight(1f), color = c.text, fontWeight = FontWeight.SemiBold)
        TomoSwitch(s.vibrate, { v -> update { it.copy(vibrate = v) } }, "Vibrate", enabled = !busy)
    }

    if (s.enabled) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text(if (next != null) "Next alarm: ${whenText(next)}" else "No alarm scheduled", color = c.text, fontWeight = FontWeight.Bold)
            if (upcoming != null) {
                val skipText = if (skipping) {
                    val day = LocalDate.parse(s.skipDate)
                    val label = DateTimeFormatter.ofPattern("EEEE, d MMM", locale).format(day)
                    "Skipping $label · undo"
                } else {
                    "Skip only the next alarm (${whenText(upcoming)})"
                }
                Box(
                    Modifier
                        .heightIn(min = 40.dp)
                        .clickable(enabled = !busy && !session, role = Role.Button) {
                            val day = Dates.formatDay(upcoming.toLocalDate())
                            update { it.copy(skipDate = if (skipping) null else day) }
                        },
                    contentAlignment = Alignment.CenterStart
                ) { Text(skipText, color = c.primary, fontWeight = FontWeight.Bold) }
            }
        }
    }

    // the test
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable(enabled = !busy, role = Role.Button) {
                if (!WakeAlarmNative.testAlarm(context, TEST_DELAY_MS)) {
                    alerts.show("Not now", "A morning alarm is in progress.")
                } else {
                    // a line on the page, not a dialog: a dialog would still be open on top of the ringing screen
                    testAt = LocalDateTime.now().plusNanos(TEST_DELAY_MS * 1_000_000)
                }
            },
        horizontalArrangement = Arrangement.spacedBy(Space.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon("play-circle-outline", 20.dp, c.primary)
        Column(Modifier.weight(1f)) {
            Text("Test the alarm", color = c.text, fontWeight = FontWeight.SemiBold)
            val t = testAt
            Text(
                if (t != null) {
                    val at = DateTimeFormatter.ofLocalizedTime(FormatStyle.MEDIUM).withLocale(locale).format(t)
                    "Rings at $at. Lock the phone to see it as at 5 am. Tests are not recorded."
                } else {
                    "Rings in 10 seconds and runs the whole wake-up flow"
                },
                color = if (t != null) c.primary else c.muted,
                fontSize = 12.sp
            )
        }
    }

    // the last week
    val days = WakeAlarm.history(l.history, Dates.today(now), 7)
    val doneCount = days.count { it.outcome == WakeOutcome.DONE }
    val rang = days.count { it.outcome != null }
    if (rang > 0) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text("Last 7 mornings · up on time $doneCount of $rang", color = c.text, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (d in days) {
                    val color = when (d.outcome) {
                        WakeOutcome.DONE -> c.primary
                        WakeOutcome.SKIPPED -> c.warn
                        WakeOutcome.GAVE_UP -> c.danger
                        null -> c.track
                    }
                    val date = LocalDate.parse(d.day)
                    Column(
                        Modifier.semantics { contentDescription = "$date: ${d.outcome?.wire ?: "no alarm"}" },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(Modifier.size(14.dp).clip(CircleShape).background(color))
                        Text(DAY_LABELS[date.dayOfWeek.value % 7], color = c.faint, fontSize = 11.sp)
                    }
                }
            }
            Text("Green: read · amber: emergency exit · red: slept through", color = c.faint, fontSize = 11.sp)
        }
    }

    Text(
        "Rings on the alarm volume even in silent mode. After ${WakeAlarm.MAX_RINGS} rings without a finished reading it stops for the day.",
        color = c.muted,
        fontSize = 12.sp
    )

    UninstallProtection()

    if (timeDialog) {
        ReminderTimeDialog(
            s.hour,
            s.minute,
            { timeDialog = false },
            title = "Alarm time",
            a11y = "Alarm time in 24-hour format"
        ) { h, m ->
            timeDialog = false
            update { it.copy(hour = h, minute = m) }
        }
    }
}

@Composable
private fun LinkRow(text: String, onClick: () -> Unit) {
    Box(Modifier.heightIn(min = 36.dp).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.CenterStart) {
        Text(text, color = Tomo.colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * Uninstall protection: Tomo becomes a device admin app (no policies), so Android won't uninstall it until that is
 * switched off. Off from here needs the emergency exit's typed sentence.
 */
@Composable
private fun UninstallProtection() {
    val c = Tomo.colors
    val context = LocalContext.current
    var visits by remember { mutableIntStateOf(0) }
    val nativeChanges by WakeAlarmNative.changes.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { visits++ }
    var overridden by remember { mutableStateOf<Boolean?>(null) }
    val on = remember(nativeChanges, visits, overridden) { overridden ?: WakeAlarmNative.isUninstallProtected(context) }
    var phrase by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
            Icon(if (on) "lock-closed" else "lock-open-outline", 20.dp, c.primary)
            Column(Modifier.weight(1f)) {
                Text("Uninstall protection", color = c.text, fontWeight = FontWeight.SemiBold)
                Text(
                    if (on) {
                        "On: Tomo can’t be uninstalled until you turn this off."
                    } else {
                        "Stops you uninstalling Tomo half asleep to get rid of the alarm."
                    },
                    color = c.muted,
                    fontSize = 12.sp
                )
            }
            TomoSwitch(on, { next ->
                if (next) {
                    overridden = null
                    WakeAlarmNative.requestUninstallProtection(context)
                } else {
                    phrase = WakeAlarm.emergencyPhrase()
                }
            }, "Uninstall protection")
        }
    }
    val ph = phrase
    if (ph != null) {
        TypedConfirmDialog(
            title = "Turn off uninstall protection?",
            body = "Tomo, and the morning alarm with it, can then be uninstalled. To confirm, type:",
            phrase = ph,
            keepLabel = "Keep it on",
            confirmLabel = "Turn off",
            onKeep = { phrase = null },
            onConfirm = {
                WakeAlarmNative.removeUninstallProtection(context)
                phrase = null
                overridden = false
            }
        )
    }
}

/** A dialog that wants a sentence typed before its destructive button works (the emergency exit's rule). */
@Composable
internal fun TypedConfirmDialog(
    title: String,
    body: String,
    phrase: String,
    keepLabel: String,
    confirmLabel: String,
    onKeep: () -> Unit,
    onConfirm: () -> Unit
) {
    val c = Tomo.colors
    var typed by remember { mutableStateOf("") }
    val ok = WakeAlarm.phraseMatches(typed, phrase)
    Dialog(onDismissRequest = onKeep) {
        val shape = RoundedCornerShape(Tomo.design.radius.card.dp)
        Column(
            Modifier.fillMaxWidth().clip(shape).background(c.card).border(1.dp, c.border, shape).padding(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            Text(title, color = c.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(body, color = c.muted, lineHeight = 20.sp)
            Text(phrase, color = c.text, fontWeight = FontWeight.ExtraBold)
            com.mylearn.tracker.ui.components.TextInput(
                typed,
                { typed = it },
                "",
                Modifier.fillMaxWidth(),
                label = "Type the sentence shown",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, autoCorrectEnabled = false)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.End)) {
                Box(
                    Modifier.heightIn(min = 44.dp).clickable(role = Role.Button, onClick = onKeep).padding(horizontal = Space.md),
                    contentAlignment = Alignment.Center
                ) { Text(keepLabel, color = c.primary, fontWeight = FontWeight.ExtraBold) }
                Box(
                    Modifier
                        .heightIn(min = 44.dp)
                        .clickable(enabled = ok, role = Role.Button, onClick = onConfirm)
                        .padding(horizontal = Space.md)
                        .semantics { role = Role.Button },
                    contentAlignment = Alignment.Center
                ) { Text(confirmLabel, color = if (ok) c.danger else c.faint, fontWeight = FontWeight.ExtraBold) }
            }
        }
    }
}
