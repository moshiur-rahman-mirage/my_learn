package com.mylearn.tracker

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.mylearn.tracker.alarm.WakeAlarmNative
import com.mylearn.tracker.domain.MarkdownPlan
import com.mylearn.tracker.platform.ArticleQueueRunner
import com.mylearn.tracker.platform.ImportInbox
import com.mylearn.tracker.platform.Notifier
import com.mylearn.tracker.platform.ReminderSchedule
import com.mylearn.tracker.platform.WakeAlarmSync
import com.mylearn.tracker.state.SyncController
import com.mylearn.tracker.ui.components.AlertHost
import com.mylearn.tracker.ui.components.AppLockGate
import com.mylearn.tracker.ui.components.CelebrationToasts
import com.mylearn.tracker.ui.components.MiniPlayer
import com.mylearn.tracker.ui.components.PomodoroBar
import com.mylearn.tracker.ui.components.ReadQueueBar
import com.mylearn.tracker.ui.nav.AppShell
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Navigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.nav.Screen
import com.mylearn.tracker.ui.screens.ScreenContent
import com.mylearn.tracker.ui.theme.Tomo
import com.mylearn.tracker.ui.theme.TomoTheme
import kotlinx.coroutines.launch

class MainActivity : androidx.fragment.app.FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        AppGraph.init(this)
        // the splash stays until the database is open and the preferences are loaded (PrefsLoader.tsx)
        installSplashScreen().setKeepOnScreenCondition { !AppGraph.isReady.value }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // no autofill suggestions in any field: Android offered the account holder's own name for "Plan name" and similar fields
        window.decorView.importantForAutofill = android.view.View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        // portrait on phones, free rotation on tablets and unfolded foldables (smallest side 600 dp or more)
        requestedOrientation = if (resources.configuration.smallestScreenWidthDp >= 600) {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        lifecycleScope.launch { AppGraph.start() }
        routeFrom(intent)
        WakeAlarmNative.syncLockScreen(this)
        setContent { TomoRoot() }
    }

    override fun onResume() {
        super.onResume()
        WakeAlarmNative.syncLockScreen(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        routeFrom(intent)
        WakeAlarmNative.syncLockScreen(this)
    }

    /** A CSV or spreadsheet file shared to Tomo: read it (up to 10 MB) and open the Import screen with it. */
    private fun importSharedFile(intent: Intent) {
        @Suppress("DEPRECATION")
        val uri = intent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM) ?: return
        val type = intent.type.orEmpty()
        lifecycleScope.launch {
            try {
                val shared = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val name = contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { if (it.moveToFirst() && !it.isNull(0)) it.getString(0) else null }
                        ?: if (type.contains("sheet") || type.contains("excel")) {
                            "shared.xlsx"
                        } else if (type.contains("markdown")) {
                            "shared.md"
                        } else {
                            "shared.csv"
                        }
                    val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Could not open the shared file.")
                    if (bytes.size > 10 * 1024 * 1024) error("The file is larger than 10 MB.")
                    ImportInbox.Item(name, bytes, null)
                }
                ImportInbox.pending.value = shared
                Notifier.requestOpen(Routes.import())
            } catch (e: Exception) {
                android.util.Log.w("TomoShare", "shared file failed", e)
                android.widget.Toast.makeText(
                    this@MainActivity,
                    e.message ?: "Could not read the shared file.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    /** A reminder notification's tap asks for a route (its Short Read topic). */
    private fun routeFrom(intent: Intent?) {
        // another app's Share sheet delivers text or a link: open the Save screen with it
        if (intent?.action == Intent.ACTION_SEND && intent.type != null && intent.type != "text/plain") {
            importSharedFile(intent)
            intent.action = null
        }
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.take(20_000)
            if (!text.isNullOrBlank() && (ImportInbox.looksLikePlanCsv(text) || MarkdownPlan.looksLike(text))) {
                // CSV or Markdown outline shared as plain text (a chat's Share/Copy): the Import screen
                ImportInbox.pending.value = ImportInbox.Item("pasted.csv", null, text)
                Notifier.requestOpen(Routes.import())
            } else if (!text.isNullOrBlank()) {
                val title = intent.getStringExtra(Intent.EXTRA_SUBJECT) ?: intent.getStringExtra(Intent.EXTRA_TITLE)
                Notifier.requestOpen(Routes.share(text = text, title = title, fromShare = true))
            }
            intent.action = null
        }
        intent?.getStringExtra(Notifier.EXTRA_ROUTE)?.let {
            Notifier.requestOpen(it)
            intent.removeExtra(Notifier.EXTRA_ROUTE)
        }
    }
}

/** The app: theme from the preferences, then the shell with every route (mobile/src/app/_layout.tsx). */
@Composable
fun TomoRoot() {
    val ready by AppGraph.isReady.collectAsStateWithLifecycle()
    if (!ready) return
    val prefs by AppGraph.prefs.prefs.collectAsStateWithLifecycle()
    ReminderEffects()
    QueueEffects()
    var navigator by remember { mutableStateOf<Navigator?>(null) }
    val open by Notifier.pendingOpen.collectAsStateWithLifecycle()
    LaunchedEffect(open, navigator) {
        val route = open
        val nav = navigator
        if (route != null && nav != null) {
            nav.go(route)
            Notifier.consumeOpen()
        }
    }
    TomoTheme(prefs) {
        Box(Modifier.fillMaxSize().background(Tomo.colors.bg)) {
            AppLockGate {
                AlertHost {
                    val sync by SyncController.sync.collectAsStateWithLifecycle()
                    AppShell(
                        syncFailed = sync.lastError != null,
                        onNavigator = { navigator = it },
                        content = { screen, args -> ScreenContent(screen, args) },
                        overlays = { screen ->
                            val hideBars =
                                screen == Screen.WAKE_ALARM || screen == Screen.READ || screen == Screen.BOOK || screen == Screen.AUDIO
                            MiniPlayer(hidden = hideBars)
                            ReadQueueBar(hidden = screen == Screen.WAKE_ALARM)
                            WakeAlarmEffects(screen)
                            PomodoroBar(hidden = screen == Screen.WAKE_ALARM)
                            CelebrationToasts()
                        }
                    )
                }
            }
        }
    }
}

/** Downloads the links saved while offline, a few seconds after start and whenever the app comes back (ShareIntentHandler). */
@Composable
private fun QueueEffects() {
    val context = LocalContext.current.applicationContext
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(4000)
        runCatching { ArticleQueueRunner.run(context) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        AppGraph.scope.launch { runCatching { ArticleQueueRunner.run(context) } }
    }
}

/**
 * Sets the reminders at start-up and when the app is left (at most hourly; Settings reschedules after a change), so
 * they don't name notes you have read or deleted since (state/useDailyReminder.ts).
 */
@Composable
private fun ReminderEffects() {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) {
        Notifier.ensureChannels(context)
        ReminderSchedule.refreshAll(context)
    }
    DisposableEffect(owner) {
        var last = System.currentTimeMillis()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && System.currentTimeMillis() - last >= 3_600_000L) {
                last = System.currentTimeMillis()
                AppGraph.scope.launch { ReminderSchedule.refreshAll(context) }
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
}

/**
 * Keeps the phone's alarm in step with the saved schedule (at start-up), records mornings that ended while the app was
 * closed, and, whenever a morning session is on (ringing, or reading not yet finished), brings the wake-up screen
 * forward: the app can't be used to dodge it (state/useWakeAlarm.ts).
 */
@Composable
private fun WakeAlarmEffects(screen: Screen?) {
    val context = LocalContext.current.applicationContext
    val navigator = LocalNavigator.current
    val changes by WakeAlarmNative.changes.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        runCatching {
            WakeAlarmSync.syncOutcomes(context)
            WakeAlarmSync.apply(context)
        }
    }
    LaunchedEffect(screen, changes) {
        if (screen != null && screen != Screen.WAKE_ALARM && WakeAlarmNative.state(context).sessionActive) {
            navigator.go(Routes.WAKE_ALARM)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (screen != null && screen != Screen.WAKE_ALARM && WakeAlarmNative.state(context).sessionActive) {
            navigator.go(Routes.WAKE_ALARM)
        }
    }
}
