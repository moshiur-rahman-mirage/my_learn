package com.mylearn.tracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.mylearn.tracker.state.SyncController
import com.mylearn.tracker.ui.components.AlertHost
import com.mylearn.tracker.ui.components.AppLockGate
import com.mylearn.tracker.ui.components.CelebrationToasts
import com.mylearn.tracker.ui.components.PomodoroBar
import com.mylearn.tracker.ui.nav.AppShell
import com.mylearn.tracker.ui.nav.Screen
import com.mylearn.tracker.ui.screens.ScreenContent
import com.mylearn.tracker.ui.theme.Tomo
import com.mylearn.tracker.ui.theme.TomoTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        AppGraph.init(this)
        // the splash stays until the database is open and the preferences are loaded (PrefsLoader.tsx)
        installSplashScreen().setKeepOnScreenCondition { !AppGraph.isReady.value }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch { AppGraph.start() }
        setContent { TomoRoot() }
    }
}

/** The app: theme from the preferences, then the shell with every route (mobile/src/app/_layout.tsx). */
@Composable
fun TomoRoot() {
    val ready by AppGraph.isReady.collectAsStateWithLifecycle()
    if (!ready) return
    val prefs by AppGraph.prefs.prefs.collectAsStateWithLifecycle()
    TomoTheme(prefs) {
        Box(Modifier.fillMaxSize().background(Tomo.colors.bg)) {
            AppLockGate {
                AlertHost {
                    val sync by SyncController.sync.collectAsStateWithLifecycle()
                    AppShell(
                        syncFailed = sync.lastError != null,
                        content = { screen, args -> ScreenContent(screen, args) },
                        overlays = { screen ->
                            // MiniPlayer and ReadQueueBar come with audio and read-aloud (P7.5, P7.6)
                            PomodoroBar(hidden = screen == Screen.WAKE_ALARM)
                            CelebrationToasts()
                        }
                    )
                }
            }
        }
    }
}
