package com.mylearn.tracker.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.BuildConfig
import com.mylearn.tracker.data.prefs.Accent
import com.mylearn.tracker.data.prefs.Design
import com.mylearn.tracker.data.prefs.PrefKeys
import com.mylearn.tracker.data.prefs.Prefs
import com.mylearn.tracker.data.prefs.ReadingFont
import com.mylearn.tracker.data.prefs.ReadingTheme
import com.mylearn.tracker.data.prefs.ThemeMode
import com.mylearn.tracker.data.repo.BackupReminders
import com.mylearn.tracker.data.repo.DailyReminderSettings
import com.mylearn.tracker.data.repo.DailyReminders
import com.mylearn.tracker.data.repo.SampleCsv
import com.mylearn.tracker.domain.BackupInterval
import com.mylearn.tracker.domain.BackupReminder
import com.mylearn.tracker.domain.NoteFormat
import com.mylearn.tracker.platform.Notifier
import com.mylearn.tracker.platform.PickedFile
import com.mylearn.tracker.platform.ReminderSchedule
import com.mylearn.tracker.platform.Share
import com.mylearn.tracker.platform.Snapshots
import com.mylearn.tracker.reader.NoteMode
import com.mylearn.tracker.ui.components.AlarmLink
import com.mylearn.tracker.ui.components.AlertButton
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.components.Note
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.theme.Designs
import com.mylearn.tracker.ui.theme.Palettes
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import com.mylearn.tracker.ui.theme.hex
import com.mylearn.tracker.ui.theme.isDark
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SAMPLE = """## Why practice beats rereading

Retrieval practice strengthens memory: each time you **recall** an idea, it becomes easier to recall again.

> Read a section, close it, then explain it in your own words."""

private val SECTIONS =
    listOf("Appearance", "Reading", "Daily goal", "Reading reminder", "Wake-up alarm", "Privacy / App lock", "Data", "Sync")

private class Background(val value: ReadingTheme, val label: String, val swatch: String?, val ink: String)

private val BACKGROUNDS = listOf(
    Background(ReadingTheme.AUTO, "Auto", null, "#888888"),
    Background(ReadingTheme.PAPER, "Paper", "#ffffff", "#222222"),
    Background(ReadingTheme.SEPIA, "Sepia", "#f6ecd9", "#433422"),
    Background(ReadingTheme.NIGHT, "Night", "#15181b", "#e6e9eb")
)

private fun mb(n: Long) = if (n >=
    1073741824
) {
    String.format(Locale.US, "%.1f GB", n / 1073741824.0)
} else {
    "${maxOf(1L, (n / 1048576.0).roundToInt().toLong())} MB"
}

private fun s(n: Int) = if (n == 1) "" else "s"

private fun formatTime(hour: Int, minute: Int): String {
    val locale = Locale.getDefault()
    return LocalTime.of(hour, minute).format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "jmm"), locale))
}

@Composable
private fun Section(title: String, onPlaced: (Int) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = Tomo.colors
    val shape = RoundedCornerShape(Tomo.design.radius.card.dp)
    Column(
        Modifier.onGloballyPositioned { onPlaced(it.positionInParent().y.roundToInt()) },
        verticalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        Text(title.uppercase(), color = c.muted, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
        Column(
            Modifier.fillMaxWidth().clip(shape).background(c.card).border(1.dp, c.border, shape).padding(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.lg),
            content = content
        )
    }
}

/** A tiny live preview of a design: its background, a card with a text line, and the accent dot. */
@Composable
private fun DesignSwatch(id: Design, dark: Boolean, accent: Accent) {
    val sc = Palettes.colorsFor(dark, accent, id)
    val t = Designs.of(id)
    val outer = RoundedCornerShape(minOf(t.radius.card, 14).dp)
    val inner = RoundedCornerShape(minOf(t.radius.md, 8).dp)
    Box(Modifier.size(64.dp, 52.dp).clip(outer).background(hex(sc.bg)).border(1.dp, hex(sc.border), outer).padding(6.dp)) {
        Row(
            Modifier
                .fillMaxSize()
                .clip(inner)
                .background(hex(sc.card))
                .border(minOf(t.borderWidth, 2f).dp, hex(sc.border), inner)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                Modifier.size(12.dp).clip(
                    if (id ==
                        Design.EDITORIAL
                    ) {
                        RoundedCornerShape(0.dp)
                    } else {
                        CircleShape
                    }
                ).background(hex(sc.primary))
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(hex(sc.text)))
                Box(Modifier.fillMaxWidth(0.6f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(hex(sc.muted)))
            }
        }
    }
}

/** An icon, a title with a line under it, and an optional trailing icon: the action rows of the Data section. */
@Composable
private fun ActionRow(icon: String, title: String, detail: String?, trailing: String?, enabled: Boolean = true, onClick: () -> Unit) {
    val c = Tomo.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        Icon(icon, 20.dp, c.primary)
        Column(Modifier.weight(1f)) {
            Text(title, color = c.text, fontWeight = FontWeight.SemiBold)
            if (detail != null) Text(detail, color = c.muted, fontSize = 12.sp)
        }
        if (trailing != null) Icon(trailing, 18.dp, c.faint)
    }
}

/** Theme, design, reading look, daily goal, reminders, app lock, backups and restore (app/settings.tsx). */
@Composable
fun SettingsScreen() {
    val c = Tomo.colors
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val p by AppGraph.prefs.prefs.collectAsStateWithLifecycle()
    val dark = isDark(p.theme)
    val scroll = rememberScrollState()
    val sectionY = remember { mutableStateMapOf<String, Int>() }
    fun <T : Any> set(pref: com.mylearn.tracker.data.prefs.Pref<T>, v: T) = scope.launch { AppGraph.write { AppGraph.prefs.set(pref, v) } }

    var reminder by remember { mutableStateOf<DailyReminderSettings?>(null) }
    var reminderBusy by remember { mutableStateOf(false) }
    var showReminderTime by remember { mutableStateOf(false) }
    var showPromptEdit by remember { mutableStateOf(false) }
    var promptForParameters by remember { mutableStateOf<String?>(null) }
    var snapBusy by remember { mutableStateOf<String?>(null) }
    var canCancel by remember { mutableStateOf(false) }
    val cancel = remember { AtomicBoolean(false) }
    var lastSnap by remember { mutableStateOf<Instant?>(null) }
    var backupInterval by remember { mutableStateOf(BackupInterval.OFF) }
    var folder by remember { mutableStateOf<Uri?>(null) }

    val loadBackup: suspend () -> Unit = {
        val st = AppGraph.read { BackupReminders.status(it) }
        lastSnap = st.last
        backupInterval = st.interval
        folder = AppGraph.read { Snapshots.folderUri(it) }?.takeIf { Snapshots.folderUsable(context, it) }
    }
    LaunchedEffect(Unit) {
        try {
            reminder = AppGraph.read { DailyReminders.read(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            alerts.show("Couldn’t load reminder settings", e.message ?: e.toString())
        }
        runCatching { loadBackup() }
    }

    // a long snapshot job keeps the screen on, as RN's keep-awake did
    val view = LocalView.current
    DisposableEffect(snapBusy != null) {
        view.keepScreenOn = snapBusy != null
        onDispose { view.keepScreenOn = false }
    }

    fun fail(title: String, e: Throwable, tail: String = "") = alerts.show(title, (e.message ?: e.toString()) + tail)

    fun shareLlmPrompt(prompt: String) {
        runCatching {
            Share.textFile(context, "learning-tracker-llm-prompt.md", prompt, "text/markdown")
        }.onFailure { fail("Couldn’t share", it) }
    }

    /** Runs a long snapshot job off the main thread: shows its progress line and always clears the busy state. */
    fun longTask(label: String, cancellable: Boolean, job: suspend () -> Unit) {
        if (snapBusy != null) return
        cancel.set(false)
        canCancel = cancellable
        snapBusy = label
        scope.launch {
            try {
                job()
            } finally {
                snapBusy = null
                canCancel = false
                runCatching { loadBackup() }
            }
        }
    }
    val progress = { text: (Long, Long) -> String ->
        { d: Long, t: Long ->
            scope.launch {
                if (snapBusy !=
                    null
                ) {
                    snapBusy = text(d, t)
                }
            }
            Unit
        }
    }

    // --- daily reminder ---
    fun updateReminder(patch: (DailyReminderSettings) -> DailyReminderSettings) {
        val current = reminder ?: return
        if (reminderBusy) return
        val next = patch(current)
        reminderBusy = true
        scope.launch {
            try {
                AppGraph.write { DailyReminders.save(it, next) }
                reminder = next
                val count = ReminderSchedule.refreshDaily(context)
                if (next.enabled && count == 0) {
                    alerts.show(
                        "No Short Reads available",
                        "The reminder will start when an unread note of 15 minutes or less is available."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                alerts.show("Couldn’t update reminder", e.message ?: e.toString())
            } finally {
                reminderBusy = false
            }
        }
    }
    val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            updateReminder { it.copy(enabled = true) }
        } else {
            alerts.show("Notifications are off", "Allow notifications in system settings to receive reading reminders.")
        }
    }
    fun notifyOffAlert() = alerts.show(
        "Notifications are off",
        "You will still see a reminder on the Home screen. Allow notifications in system settings to get one outside the app too."
    )

    fun toggleReminder(enabled: Boolean) {
        val has = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (enabled &&
            !has
        ) {
            notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            updateReminder { it.copy(enabled = enabled) }
        }
    }

    // --- snapshots ---
    var afterFolderPick by remember { mutableStateOf<((Uri) -> Unit)?>(null) }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        val then = afterFolderPick
        afterFolderPick = null
        if (tree != null && then != null) {
            scope.launch {
                AppGraph.read { Snapshots.rememberFolder(context, it, tree) }
                folder = tree
                then(tree)
            }
        }
    }

    fun saveInto(tree: Uri, label: (Long, Long) -> String = { d, t -> "Saving ${mb(d)} of ${mb(t)}…" }, then: suspend () -> Unit = {}) =
        longTask("Preparing…", false) {
            try {
                val r = withContext(Dispatchers.IO) { Snapshots.saveSnapshotToFolder(context, tree, progress(label)) }
                alerts.show("Snapshot saved", "${r.name} is in “${r.folder}” (${r.files} book file${s(r.files)}, ${mb(r.bytes)} of books).")
                then()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail("Could not save the snapshot", e, "\n\nTry “Full snapshot” (share sheet) instead.")
            }
        }

    fun saveToFolder(change: Boolean) {
        if (snapBusy != null) return
        val f = folder
        if (!change && f != null) {
            saveInto(f)
        } else {
            afterFolderPick = { saveInto(it) }
            folderPicker.launch(null)
        }
    }

    fun snapshot() = longTask("Preparing…", false) {
        try {
            val info =
                withContext(Dispatchers.IO) { Snapshots.shareSnapshot(context, progress { d, t -> "Packing ${mb(d)} of ${mb(t)}…" }) }
            alerts.show(
                "Snapshot ready",
                "It holds your data and ${info.files} book file${s(
                    info.files
                )} (${mb(info.bytes)}). If you saved it from the share sheet, it is now " +
                    "your latest snapshot. Tip: Check a snapshot file confirms it is readable."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            fail("Snapshot failed", e)
        }
    }

    fun runRestore(picked: PickedFile) {
        val info = Snapshots.restore(context, picked, { d, t ->
            scope.launch { snapBusy = if (d >= t) "Installing…" else "Restoring ${(d * 100.0 / maxOf(1L, t)).roundToInt()}%…" }
        }) { cancel.get() }
        val paired = Snapshots.isPaired(AppGraph.db)
        scope.launch {
            alerts.show(
                "Restored",
                "Your data and ${info.files} book file${s(info.files)} are back. If the Books tab looks stale, close and reopen Tomo." +
                    if (paired) {
                        "\n\nThis phone is still paired with your computer as it was when the snapshot was made. " +
                            "Sync once now; if the computer’s data has changed since, it will replace the phone’s data with the computer’s."
                    } else {
                        ""
                    }
            )
        }
    }

    suspend fun restoreSnapshot(picked: PickedFile) {
        try {
            withContext(AppGraph.io) { runRestore(picked) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            fail("Restore failed", e, "\n\nYour current data was left unchanged.")
        }
    }

    fun restorePicked(picked: PickedFile) {
        if (picked.isSnapshot) {
            alerts.show(
                "Restore this snapshot?",
                "“${picked.name}” will REPLACE everything on this phone: plans, notes, progress, books and audiobooks. " +
                    "Your current data is kept " +
                    "until the restore has finished and is put back if it fails or the app is closed half way. Tip: run “Check a snapshot file” first.",
                listOf(
                    AlertButton("Cancel", cancel = true),
                    AlertButton("Back up first, then replace") {
                        // a snapshot of what is on the phone now, so nothing is lost if the restored data is not what was expected
                        val first: (Uri) -> Unit = { tree ->
                            longTask("Backing up first…", true) {
                                try {
                                    withContext(Dispatchers.IO) {
                                        Snapshots.saveSnapshotToFolder(
                                            context,
                                            tree,
                                            progress { d, t ->
                                                "Backing up first: ${mb(d)} of ${mb(t)}…"
                                            }
                                        )
                                    }
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    fail("Backup failed, so nothing was restored", e)
                                    return@longTask
                                }
                                restoreSnapshot(picked)
                            }
                        }
                        val f = folder
                        if (f != null) {
                            first(f)
                        } else {
                            afterFolderPick = first
                            folderPicker.launch(null)
                        }
                    },
                    AlertButton("Replace everything", destructive = true) { longTask("Restoring 0%…", true) { restoreSnapshot(picked) } }
                )
            )
            return
        }
        alerts.show(
            "Restore this backup?",
            "“${picked.name}” will REPLACE everything on this phone (plans, notes, progress). A safety copy is kept and used automatically if the restore fails.",
            listOf(
                AlertButton("Cancel", cancel = true),
                AlertButton("Replace my data", destructive = true) {
                    scope.launch {
                        try {
                            withContext(AppGraph.io) { Snapshots.restoreDataBackup(context, picked) }
                            alerts.show("Restored", "Your backup is back on this phone.")
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            fail("Restore failed", e, "\n\nYour current data was left unchanged.")
                        }
                    }
                }
            )
        )
    }

    fun checkPicked(picked: PickedFile) {
        if (!picked.isSnapshot) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { runCatching { Snapshots.looksLikeSqlite(context, picked) }.getOrDefault(false) }
                if (ok) {
                    alerts.show(
                        "Data backup looks fine",
                        "“${picked.name}” is a data-only backup (${mb(
                            picked.size
                        )}). It has the SQLite header; it is fully checked when restored."
                    )
                } else {
                    alerts.show("Not a Tomo backup", "“${picked.name}” is not a Tomo snapshot or data backup.")
                }
            }
            return
        }
        longTask("Checking 0%…", true) {
            try {
                val rep = withContext(Dispatchers.IO) {
                    Snapshots.verify(
                        context,
                        picked,
                        progress { d, t ->
                            "Checking ${(d * 100.0 / maxOf(1L, t)).roundToInt()}%…"
                        }
                    ) { cancel.get() }
                }
                val made = rep.createdAt?.let { runCatching { Instant.parse(it) }.getOrNull() }?.let {
                    val local = LocalDateTime.ofInstant(it, ZoneId.systemDefault())
                    val locale = Locale.getDefault()
                    val text = local.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "dMMMyyyyjmm"), locale))
                    "\nMade $text (${BackupReminder.ageLabel(it, Instant.now())})."
                } ?: ""
                alerts.show(
                    "Snapshot is intact",
                    "“${picked.name}”\n\n${rep.files} book file${s(rep.files)} (${mb(rep.bytes)}), database ${mb(rep.dbBytes)}.$made\n\n" +
                        "The whole file was read to the end and the database header is valid. Nothing was changed."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail("Snapshot problem", e, "\n\nDo not rely on this file.")
            }
        }
    }

    var afterFilePick by remember { mutableStateOf<((PickedFile) -> Unit)?>(null) }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val then = afterFilePick
        afterFilePick = null
        if (uri != null && then != null) {
            scope.launch {
                try {
                    then(withContext(Dispatchers.IO) { Snapshots.describe(context, uri) })
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    fail("Could not read the file", e)
                }
            }
        }
    }
    fun pick(then: (PickedFile) -> Unit) {
        if (snapBusy != null) return
        afterFilePick = then
        filePicker.launch(arrayOf("*/*"))
    }

    val backupPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) scope.launch { runCatching { ReminderSchedule.refreshBackup(context) } } else notifyOffAlert()
    }

    fun changeBackupInterval(next: BackupInterval) {
        backupInterval = next
        scope.launch {
            try {
                AppGraph.write { BackupReminders.saveInterval(it, next) }
                if (next != BackupInterval.OFF && !Notifier.canNotify(context)) {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        notifyOffAlert()
                    } else {
                        backupPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                ReminderSchedule.refreshBackup(context)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail("Could not save the reminder", e)
            }
            runCatching { loadBackup() }
        }
    }

    val jump = { title: String ->
        scope.launch { scroll.animateScrollTo(maxOf(0, (sectionY[title] ?: 0) - with(density) { Space.sm.roundToPx() })) }
        Unit
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(start = Space.lg, end = Space.lg, top = Space.lg, bottom = Space.xl * 2),
        verticalArrangement = Arrangement.spacedBy(Space.xl)
    ) {
        // a long page: jump links instead of scrolling past everything
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            for (t in SECTIONS) {
                Box(
                    Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.card)
                        .border(1.dp, c.border, RoundedCornerShape(999.dp))
                        .clickable(role = Role.Button) { jump(t) }
                        .semantics { contentDescription = "Jump to $t" }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) { Text(t, color = c.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
            }
        }

        Section("Appearance", { sectionY["Appearance"] = it }) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text("Design", color = c.text, fontWeight = FontWeight.SemiBold)
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    for (id in Design.entries) {
                        val on = p.design == id
                        val shape = RoundedCornerShape(Tomo.design.radius.md.dp)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(if (on) c.chipOn else Color.Transparent)
                                .border(if (on) 2.dp else 1.dp, if (on) c.primary else c.border, shape)
                                .clickable(role = Role.RadioButton) { set(PrefKeys.design, id) }
                                .semantics {
                                    selected = on
                                    contentDescription = "${Designs.of(id).label} design"
                                }
                                .padding(Space.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.md)
                        ) {
                            DesignSwatch(id, dark, p.accent)
                            Column(Modifier.weight(1f)) {
                                Text(Designs.of(id).label, color = c.text, fontWeight = FontWeight.Bold)
                                Text(Designs.of(id).blurb, color = c.muted, fontSize = 12.sp)
                            }
                            if (on) Icon("checkmark-circle", 22.dp, c.primary)
                        }
                    }
                }
            }
            Segmented(
                "Theme",
                p.theme,
                listOf(
                    SegOption(ThemeMode.SYSTEM, "System", "phone-portrait-outline"),
                    SegOption(ThemeMode.LIGHT, "Light", "sunny-outline"),
                    SegOption(ThemeMode.DARK, "Dark", "moon-outline")
                )
            ) { set(PrefKeys.theme, it) }
            if (p.design != Design.CLASSIC) {
                Text("This design has its own colours.", color = c.muted, fontSize = 13.sp)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Text("Accent colour", color = c.text, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        for (a in Accent.entries) {
                            val on = p.accent == a
                            val def = Palettes.ACCENTS.getValue(a)
                            val shades = if (dark) def.dark else def.light
                            Column(
                                Modifier
                                    .widthIn(min = 52.dp)
                                    .clickable(role = Role.RadioButton) { set(PrefKeys.accent, a) }
                                    .semantics {
                                        selected = on
                                        contentDescription = "${def.label} accent"
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(hex(shades.primary))
                                        .then(if (on) Modifier.border(3.dp, c.text, CircleShape) else Modifier),
                                    contentAlignment = Alignment.Center
                                ) { if (on) Icon("checkmark", 20.dp, hex(shades.primaryText)) }
                                Text(
                                    def.label,
                                    color = if (on) c.text else c.muted,
                                    fontSize = 12.sp,
                                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        Section("Reading", { sectionY["Reading"] = it }) {
            Segmented(
                "Font",
                p.readingFont,
                listOf(SegOption(ReadingFont.SANS, "Sans"), SegOption(ReadingFont.SERIF, "Serif"), SegOption(ReadingFont.MONO, "Mono"))
            ) { set(PrefKeys.readingFont, it) }
            Segmented(
                "Text size",
                p.textScale,
                Prefs.TEXT_SCALES.map { SegOption(it, "A", size = (15 * it).roundToInt(), a11y = "${(it * 100).roundToInt()}% text size") }
            ) { set(PrefKeys.textScale, it) }
            Segmented(
                "Line spacing",
                p.lineHeight,
                Prefs.LINE_HEIGHTS.mapIndexed { i, h -> SegOption(h, listOf("Compact", "Comfortable", "Airy")[i]) }
            ) { set(PrefKeys.lineHeight, it) }
            Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text("Reading background", color = c.text, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                    for (b in BACKGROUNDS) {
                        val on = p.readingTheme == b.value
                        Column(
                            Modifier
                                .weight(1f)
                                .clickable(role = Role.RadioButton) { set(PrefKeys.readingTheme, b.value) }
                                .semantics {
                                    selected = on
                                    contentDescription = "${b.label} background"
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(b.swatch?.let(::hex) ?: c.bg)
                                    .border(if (on) 3.dp else 1.dp, if (on) c.primary else c.border, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (b.value == ReadingTheme.AUTO) "A" else "Aa",
                                    color = if (b.value == ReadingTheme.AUTO) c.text else hex(b.ink),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                b.label,
                                color = if (on) c.text else c.muted,
                                fontSize = 12.sp,
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
            val shape = RoundedCornerShape(Tomo.design.radius.md.dp)
            Box(Modifier.fillMaxWidth().height(260.dp).clip(shape).border(1.dp, c.border, shape)) {
                Note(SAMPLE, NoteFormat.MARKDOWN, emptyList(), Modifier.fillMaxSize(), mode = NoteMode.PREVIEW)
            }
            Text(
                "Read aloud voice engine: ${AppGraph.speechEngine.engineLabel() ?: "phone default"} (change it in Android settings > Text-to-speech)",
                color = c.muted,
                fontSize = 12.sp
            )
            var wpm by remember { mutableStateOf<Int?>(null) }
            LaunchedEffect(Unit) { wpm = runCatching { AppGraph.read { com.mylearn.tracker.data.repo.Reading.wpm(it) } }.getOrNull() }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                Column(Modifier.weight(1f)) {
                    Text("Your reading speed", color = c.text, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${wpm ?: "…"} words a minute, learned from your notes, books and PDFs. Used for time estimates.",
                        color = c.muted,
                        fontSize = 12.sp
                    )
                }
                com.mylearn.tracker.ui.components.TomoButton(
                    "Reset",
                    {
                        AppGraph.write { com.mylearn.tracker.data.repo.Reading.resetWpm(it) }
                        wpm = AppGraph.read { com.mylearn.tracker.data.repo.Reading.wpm(it) }
                    },
                    kind = com.mylearn.tracker.ui.components.ButtonKind.SECONDARY
                )
            }
        }

        Section("Daily goal", { sectionY["Daily goal"] = it }) {
            Segmented(
                "Learning actions a day",
                p.dailyGoal,
                Prefs.DAILY_GOALS.map {
                    SegOption(it, "${it.toInt()}")
                }
            ) { set(PrefKeys.dailyGoal, it) }
            Text("Each ticked topic, review and flashcard counts as one action.", color = c.muted, fontSize = 13.sp)
        }

        Section("Reading reminder", { sectionY["Reading reminder"] = it }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                Column(Modifier.weight(1f)) {
                    Text("Daily Short Read reminder", color = c.text, fontWeight = FontWeight.Bold)
                    Text(
                        "Suggests a random unread note of 15 minutes or less. Pauses when none are available.",
                        color = c.muted,
                        fontSize = 12.sp
                    )
                }
                TomoSwitch(
                    reminder?.enabled ?: false,
                    { toggleReminder(it) },
                    "Daily Short Read reminder",
                    enabled =
                        reminder != null && !reminderBusy
                )
            }
            val r = reminder
            val time = formatTime(r?.hour ?: 20, r?.minute ?: 0)
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .alpha(if (reminderBusy) 0.5f else 1f)
                    .clickable(enabled = r != null && !reminderBusy, role = Role.Button) { showReminderTime = true }
                    .semantics { contentDescription = "Choose reminder time, currently $time" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.md)
            ) {
                Icon("time-outline", 20.dp, c.primary)
                Text("Reminder time", Modifier.weight(1f), color = c.text, fontWeight = FontWeight.SemiBold)
                Text(time, color = c.primary, fontWeight = FontWeight.ExtraBold)
                Icon("chevron-forward", 18.dp, c.faint)
            }
            if (showReminderTime && r != null) {
                ReminderTimeDialog(r.hour, r.minute, onClose = { showReminderTime = false }) { h, m ->
                    showReminderTime = false
                    updateReminder { it.copy(hour = h, minute = m) }
                }
            }
            Text("Uses local time. Android may deliver a little later.", color = c.muted, fontSize = 12.sp)
        }

        Section("Wake-up alarm", { sectionY["Wake-up alarm"] = it }) {
            AlarmLink(row = true)
            Text("A study alarm you turn off by reading. Also on Home.", color = c.muted, fontSize = 12.sp)
        }

        Section("Privacy / App lock", { sectionY["Privacy / App lock"] = it }) {
            AppLockSettings()
        }

        Section("Data", { sectionY["Data"] = it }) {
            val busy = snapBusy != null
            ActionRow(
                "archive-outline",
                "Back up data only",
                "Small file: plans, notes, progress and saved articles (no books)",
                "share-outline"
            ) {
                scope.launch {
                    try {
                        withContext(AppGraph.io) { Snapshots.sharePhoneBackup(context) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        fail("Backup failed", e)
                    }
                }
            }
            ActionRow(
                "cube-outline",
                snapBusy ?: "Full snapshot",
                "Everything: data plus all books, audiobooks, covers and reading positions. Needs free space for a temporary copy",
                "share-outline",
                enabled = !busy
            ) { snapshot() }
            if (busy && canCancel) {
                Box(
                    Modifier.heightIn(min = 44.dp).clickable(role = Role.Button) {
                        cancel.set(true)
                    },
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text("Cancel (nothing is changed)", color = c.danger, fontWeight = FontWeight.Bold)
                }
            }
            ActionRow(
                "folder-outline",
                "Save snapshot to a folder",
                "Writes the .tomo file straight into a folder you choose (Drive, SD card, Downloads) with no temporary copy",
                null,
                enabled = !busy
            ) { saveToFolder(false) }
            if (folder != null) {
                Box(
                    Modifier.heightIn(min = 44.dp).alpha(if (busy) 0.5f else 1f).clickable(enabled = !busy, role = Role.Button) {
                        saveToFolder(true)
                    },
                    contentAlignment = Alignment.CenterStart
                ) { Text("Choose a different snapshot folder", color = c.primary, fontWeight = FontWeight.SemiBold) }
            }
            val last = lastSnap
            Text(
                if (last != null) {
                    val locale = LocalConfiguration.current.locales[0]
                    val day = LocalDateTime.ofInstant(last, ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "dMMMyyyy"), locale))
                    "Last snapshot: $day (${BackupReminder.ageLabel(last, Instant.now())})"
                } else {
                    "Last snapshot: never"
                },
                color = if (last != null) c.muted else c.faint,
                fontSize = 13.sp
            )
            Segmented(
                "Remind me to back up",
                backupInterval,
                listOf(
                    SegOption(BackupInterval.OFF, "Off"),
                    SegOption(BackupInterval.WEEKLY, "Weekly"),
                    SegOption(BackupInterval.MONTHLY, "Monthly")
                )
            ) { changeBackupInterval(it) }
            ActionRow(
                "shield-checkmark-outline",
                "Check a snapshot file",
                "Reads a .tomo file to the end and reports what is inside, without restoring it",
                null,
                enabled = !busy
            ) { pick(::checkPicked) }
            ActionRow(
                "download-outline",
                "Restore from a backup",
                "Pick a data backup (.db) or a full snapshot (.tomo); it replaces what is on this phone",
                "folder-open-outline",
                enabled = !busy
            ) { pick(::restorePicked) }
            ActionRow(
                "document-text-outline",
                "Share sample CSV",
                "A full example plan (all columns, notes, flashcards) to give to an LLM",
                "share-outline"
            ) {
                runCatching {
                    Share.textFile(context, "learning-tracker-sample.csv", SampleCsv.CSV, "text/csv")
                }.onFailure { fail("Couldn’t share", it) }
            }
            ActionRow(
                "sparkles-outline",
                "Share LLM prompt + sample",
                "Set the topic and other prompt inputs, then share the instructions and sample",
                "share-outline"
            ) {
                val prompt = p.llmPrompt.ifBlank { SampleCsv.LLM_PROMPT }
                if (SampleCsv.parameters(prompt).isEmpty()) shareLlmPrompt(prompt) else promptForParameters = prompt
            }
            ActionRow(
                "create-outline",
                "Edit LLM prompt",
                if (p.llmPrompt.isBlank()) "Using the built-in prompt. Change it and it is saved for next time" else "Using your saved prompt",
                null
            ) { showPromptEdit = true }
            if (showPromptEdit) {
                LlmPromptDialog(
                    p.llmPrompt.ifBlank { SampleCsv.LLM_PROMPT },
                    onClose = { showPromptEdit = false },
                    onSave = { text ->
                        showPromptEdit = false
                        set(PrefKeys.llmPrompt, if (text.trim() == SampleCsv.LLM_PROMPT.trim()) "" else text)
                    },
                    onReset = {
                        showPromptEdit = false
                        set(PrefKeys.llmPrompt, "")
                    }
                )
            }
            promptForParameters?.let { prompt ->
                LlmPromptParametersDialog(
                    prompt = prompt,
                    onClose = { promptForParameters = null },
                    onShare = { filledPrompt ->
                        promptForParameters = null
                        shareLlmPrompt(filledPrompt)
                    }
                )
            }
            Text(
                "To export one plan as CSV (for the desktop or Excel), open the plan → ⋯ → Export as CSV.",
                color = c.muted,
                fontSize = 12.sp
            )
        }

        Section("Sync", { sectionY["Sync"] = it }) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.Button) { navigator.go(Routes.SYNC) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.md)
            ) {
                Icon("sync", 20.dp, c.primary)
                Text("Phone ⇄ computer sync", Modifier.weight(1f), color = c.text, fontWeight = FontWeight.SemiBold)
                Icon("chevron-forward", 18.dp, c.faint)
            }
        }

        Text(
            "Tomo ${BuildConfig.VERSION_NAME} · your data stays on this phone and your computer",
            Modifier.fillMaxWidth(),
            color = c.muted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}

/** 24-hour HH:MM entry for the reminder time, as the RN modal. */
@Composable
internal fun ReminderTimeDialog(
    hour: Int,
    minute: Int,
    onClose: () -> Unit,
    title: String = "Reminder time",
    a11y: String = "Reminder time in 24-hour format",
    onSave: (Int, Int) -> Unit
) {
    val c = Tomo.colors
    val alerts = LocalAlerts.current
    val state = rememberTextFieldState()
    LaunchedEffect(Unit) { state.setTextAndPlaceCursorAtEnd("%02d:%02d".format(Locale.US, hour, minute)) }
    val save = {
        val m = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$").find(state.text.toString().trim())
        if (m == null) {
            alerts.show("Invalid time", "Enter a time in 24-hour HH:MM format, for example 20:00.")
        } else {
            onSave(m.groupValues[1].toInt(), m.groupValues[2].toInt())
        }
    }
    Dialog(onDismissRequest = onClose) {
        val shape = RoundedCornerShape(Tomo.design.radius.card.dp)
        Column(
            Modifier.fillMaxWidth().clip(shape).background(c.card).border(1.dp, c.border, shape).padding(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            Text(title, color = c.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text("Use 24-hour HH:MM format.", color = c.muted, fontSize = 13.sp)
            val field = RoundedCornerShape(Tomo.design.radius.md.dp)
            androidx.compose.foundation.text.BasicTextField(
                state,
                Modifier
                    .fillMaxWidth()
                    .clip(field)
                    .background(c.bg)
                    .border(1.dp, c.border, field)
                    .padding(Space.md)
                    .semantics { contentDescription = a11y },
                inputTransformation = InputTransformation.maxLength(5),
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = TextStyle(color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(c.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.End)) {
                Box(
                    Modifier.heightIn(min = 44.dp).clickable(role = Role.Button, onClick = onClose).padding(horizontal = Space.md),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cancel", color = c.muted, fontWeight = FontWeight.Bold)
                }
                Box(
                    Modifier.heightIn(min = 44.dp).clickable(role = Role.Button, onClick = save).padding(horizontal = Space.md),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Save", color = c.primary, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

/** Edit the prompt shared by "Share LLM prompt + sample"; Save keeps it for next time, Reset returns to the built-in one. */
@Composable
private fun LlmPromptDialog(initial: String, onClose: () -> Unit, onSave: (String) -> Unit, onReset: () -> Unit) {
    val c = Tomo.colors
    var draft by remember { mutableStateOf(initial) }
    Dialog(onDismissRequest = onClose) {
        val shape = RoundedCornerShape(Tomo.design.radius.card.dp)
        Column(
            Modifier.fillMaxWidth().clip(shape).background(c.card).border(1.dp, c.border, shape).padding(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            Text("LLM prompt", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text("Saved on this phone and used every time you share the prompt.", color = c.muted, fontSize = 13.sp)
            com.mylearn.tracker.ui.components.TextInput(
                draft,
                { draft = it },
                "",
                Modifier.fillMaxWidth().heightIn(max = 380.dp),
                label = "Prompt text",
                filled = true,
                singleLine = false,
                minHeight = 200.dp,
                maxLength = 60000
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.End)) {
                Box(Modifier.heightIn(min = 44.dp).clickable(role = Role.Button, onClick = onClose).padding(horizontal = Space.md), contentAlignment = Alignment.Center) {
                    Text("Cancel", color = c.muted, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.heightIn(min = 44.dp).clickable(role = Role.Button, onClick = onReset).padding(horizontal = Space.md), contentAlignment = Alignment.Center) {
                    Text("Reset", color = c.muted, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.heightIn(min = 44.dp).clickable(role = Role.Button) { onSave(draft) }.padding(horizontal = Space.md), contentAlignment = Alignment.Center) {
                    Text("Save", color = c.primary, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun LlmPromptParametersDialog(prompt: String, onClose: () -> Unit, onShare: (String) -> Unit) {
    val c = Tomo.colors
    val parameters = remember(prompt) { SampleCsv.parameters(prompt) }
    val values = remember(prompt) {
        mutableStateMapOf<String, String>().apply { parameters.forEach { this[it] = "" } }
    }
    var error by remember(prompt) { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = onClose) {
        val shape = RoundedCornerShape(Tomo.design.radius.card.dp)
        Column(
            Modifier.fillMaxWidth().heightIn(max = 760.dp).clip(shape).background(c.card).border(1.dp, c.border, shape).padding(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            Text("Set prompt inputs", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text("These values are used for this share only. They are not saved.", color = c.muted, fontSize = 13.sp)
            Column(
                Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                parameters.forEach { parameter ->
                    val label = parameter.split('_').joinToString(" ") {
                        it.lowercase(Locale.ROOT).replaceFirstChar { c -> c.titlecase(Locale.ROOT) }
                    }
                    val isCustom = parameter == "CUSTOM_INSTRUCTIONS"
                    com.mylearn.tracker.ui.components.TextInput(
                        value = values[parameter].orEmpty(),
                        onValueChange = { values[parameter] = it },
                        placeholder = llmParameterExample(parameter, label),
                        modifier = Modifier.fillMaxWidth(),
                        label = label,
                        singleLine = !isCustom,
                        minHeight = if (isCustom) 88.dp else 48.dp,
                        filled = true,
                        maxLength = 4000
                    )
                }
            }

            error?.let { Text(it, color = c.danger, fontSize = 13.sp) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.End)) {
                Box(
                    Modifier.heightIn(min = 44.dp).clickable(role = Role.Button, onClick = onClose).padding(horizontal = Space.md),
                    contentAlignment = Alignment.Center
                ) { Text("Cancel", color = c.muted, fontWeight = FontWeight.Bold) }
                Box(
                    Modifier.heightIn(min = 44.dp).clickable(role = Role.Button) {
                        val topicRequired = parameters.any { it == "TOPIC" || it == "SUBJECT" }
                        if (topicRequired && parameters.filter { it == "TOPIC" || it == "SUBJECT" }.all { values[it].isNullOrBlank() }) {
                            error = "Enter a topic or subject to continue."
                        } else {
                            onShare(SampleCsv.fillParameters(prompt, values))
                        }
                    }.padding(horizontal = Space.md),
                    contentAlignment = Alignment.Center
                ) { Text("Share", color = c.primary, fontWeight = FontWeight.ExtraBold) }
            }
        }

    }
}

private fun llmParameterExample(parameter: String, label: String): String =
    "$label: e.g. ${
        when (parameter) {
            "TOPIC", "SUBJECT" -> "Spring Boot security"
            "LEVEL" -> "Intermediate"
            "MODULE_COUNT" -> "6"
            "AUDIENCE" -> "Junior Java developers"
            "TONE" -> "Clear and practical"
            "OUTPUT_DETAIL" -> "Detailed, with hands-on examples"
            "CUSTOM_INSTRUCTIONS" -> "Include exercises and quizzes"
            else -> label.lowercase(Locale.ROOT)
        }
    }"
