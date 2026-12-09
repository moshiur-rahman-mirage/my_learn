package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.BuildConfig
import com.mylearn.tracker.data.repo.ImportTarget
import com.mylearn.tracker.data.repo.Importer
import com.mylearn.tracker.data.repo.SampleCsv
import com.mylearn.tracker.domain.ImportOptions
import com.mylearn.tracker.domain.Spreadsheet
import com.mylearn.tracker.ui.components.ButtonKind
import com.mylearn.tracker.ui.components.EmptyState
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.RouteArgs
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.nav.Screen
import com.mylearn.tracker.ui.nav.Tab
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo

/** The body of each route. Screens not yet ported show a placeholder (plan phase 6 fills them in). */
@Composable
fun ScreenContent(screen: Screen, args: RouteArgs) {
    when (screen) {
        Screen.DESIGN_PREVIEW -> DesignPreviewScreen()

        Screen.HOME -> HomeScreen()

        Screen.CARDS -> CardsScreen()

        Screen.WEEKLY_REVIEW -> WeeklyReviewScreen()

        Screen.PLANS -> PlansScreen()

        Screen.KNOWLEDGE_MAP -> KnowledgeMapScreen()

        Screen.PAIR -> PairScreen()

        Screen.SYNC -> SyncScreen()

        Screen.ITEM_FORM -> ItemFormScreen(
            args.long("id"),
            args.long("planId"),
            args.long("parentId"),
            args.string("parentName"),
            args.string("position")?.toIntOrNull()
        )

        Screen.PLAN_FORM -> PlanFormScreen(args.long("id"))

        Screen.MOVE -> args.long("id")?.let { MoveScreen(it) } ?: NotYetPorted(screen)

        Screen.PLAN_DELETE -> args.long("id")?.let { PlanDeleteScreen(it) } ?: NotYetPorted(screen)

        Screen.ITEM -> args.long("id")?.let { ItemScreen(it) } ?: NotYetPorted(screen)

        Screen.PLAN -> args.long("id")?.let { PlanScreen(it) } ?: NotYetPorted(screen)

        else -> NotYetPorted(screen)
    }
}

@Composable
private fun NotYetPorted(screen: Screen) {
    Column(
        Modifier
            .fillMaxSize()
            .then(if (screen.ownHeader) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
            .padding(Space.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        if (screen.ownHeader) Text(screen.title.ifEmpty { screen.base }, style = Tomo.type.display, color = Tomo.colors.text)
        EmptyState(title = "Coming soon", message = "This screen is still being ported.", icon = "construct-outline")
        if (screen == Screen.PROFILE) {
            val navigator = LocalNavigator.current
            TomoButton("Design preview", {
                navigator.go(Routes.DESIGN_PREVIEW)
            }, kind = ButtonKind.SECONDARY, icon = "color-palette-outline")
            // until Profile and Settings are ported (P6.6)
            TomoButton("Sync", { navigator.go(Routes.SYNC) }, kind = ButtonKind.SECONDARY, icon = "sync-outline")
            if (BuildConfig.DEBUG) {
                // debug builds start with an empty database: one sample plan to look at the screens with
                TomoButton("Load sample plan", {
                    AppGraph.write { db ->
                        val sheets = listOf(Spreadsheet.readCsvText("sample", SampleCsv.CSV))
                        Importer.confirm(db, "sample.csv", sheets, ImportOptions(), ImportTarget.New("Spring sample"), true)
                    }
                    navigator.tab(Tab.PLANS)
                }, kind = ButtonKind.SECONDARY, icon = "flask-outline")
                // until the app lock settings are ported (P6.6): lock with PIN 1234, delay "Immediately"
                val context = androidx.compose.ui.platform.LocalContext.current
                val alerts = com.mylearn.tracker.ui.components.LocalAlerts.current
                TomoButton("Test app lock (PIN 1234)", {
                    com.mylearn.tracker.platform.AppLockStore.enable(context, "1234")
                    alerts.show("App lock on", "Leave Tomo and come back: it locks. The PIN is 1234.")
                }, kind = ButtonKind.SECONDARY, icon = "lock-closed")
                // until Settings is ported (P6.6): step through the designs to check each Home
                TomoButton("Next design (debug)", {
                    val all = com.mylearn.tracker.data.prefs.Design.entries
                    val next = all[(AppGraph.prefs.prefs.value.design.ordinal + 1) % all.size]
                    AppGraph.write { AppGraph.prefs.set(com.mylearn.tracker.data.prefs.PrefKeys.design, next) }
                    alerts.show("Design: ${next.name.lowercase()}")
                }, kind = ButtonKind.SECONDARY, icon = "color-palette-outline")
                TomoButton("Turn app lock off", {
                    com.mylearn.tracker.platform.AppLockStore.disable(context)
                    alerts.show("App lock off")
                }, kind = ButtonKind.SECONDARY)
            }
        }
    }
}
