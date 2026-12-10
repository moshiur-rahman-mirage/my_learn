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

        Screen.SHORT_READ -> ShortReadScreen()

        Screen.SAVED -> SavedScreen()

        Screen.BOOKS -> BooksScreen()

        Screen.BOOK -> args.string("id")?.let { BookScreen(it) }

        Screen.AUDIO -> args.string("id")?.let { AudioScreen(it) }

        Screen.PROFILE -> ProfileScreen()

        Screen.SETTINGS -> SettingsScreen()

        Screen.ALARM -> AlarmScreen()

        Screen.WAKE_ALARM -> WakeAlarmScreen()

        Screen.IMPORT -> ImportScreen(args.long("planId"))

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

        Screen.SHARE -> ShareScreen(args.string("text") ?: args.string("url"), args.string("title"), args.string("fromShare") == "1")

        Screen.READ -> args.long("id")?.let { ReaderScreen(it) } ?: NotYetPorted(screen)

        Screen.QUIZ -> args.long("id")?.let { QuizScreen(it) } ?: NotYetPorted(screen)

        Screen.NOTE -> args.long("id")?.let { NoteScreen(it) } ?: NotYetPorted(screen)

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
        if (screen == Screen.BOOKS) {
            // until Books is ported: the way over to Articles (Saved)
            val navigator = LocalNavigator.current
            com.mylearn.tracker.ui.components.LibrarySwitch(com.mylearn.tracker.ui.components.LibraryTab.BOOKS) {
                if (it == com.mylearn.tracker.ui.components.LibraryTab.SAVED) navigator.replace(Routes.SAVED)
            }
        }
    }
}
