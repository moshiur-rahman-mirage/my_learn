package com.mylearn.tracker.ui.nav

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mylearn.tracker.state.LocalScreenActive
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo

/** What screens use to move around (expo-router's `router` in the RN app). */
class Navigator(private val nav: NavHostController) {
    /** Library reopens on the side it was left on (Books or Articles). */
    var lastLibrary: String = Routes.BOOKS

    fun go(route: String) = nav.navigate(route) { launchSingleTop = true }

    /** Back, or Home when there is nothing to go back to. */
    fun back() {
        if (!nav.popBackStack()) nav.navigate(Routes.HOME)
    }

    /** Replaces the current screen (router.replace). */
    fun replace(route: String) {
        val current = nav.currentBackStackEntry?.destination?.id
        nav.navigate(route) {
            if (current != null) popUpTo(current) { inclusive = true }
            launchSingleTop = true
        }
    }

    /** Opens a tab: closes whatever is open above the tabs first (router.dismissAll + navigate). */
    fun tab(tab: Tab) {
        val route = if (tab == Tab.LIBRARY) lastLibrary else tab.route
        nav.navigate(route) {
            popUpTo(nav.graph.findStartDestination().id)
            launchSingleTop = true
        }
    }
}

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("No Navigator") }

/** Arguments of the current route, read by screens. */
class RouteArgs(private val entry: NavBackStackEntry?) {
    fun string(name: String): String? = entry?.arguments?.getString(name)

    fun long(name: String): Long? = string(name)?.toLongOrNull()
}

private const val DURATION = 280
private const val HIDDEN_X = 100_000

private fun presentationOf(entry: NavBackStackEntry): Presentation = Screen.of(entry.destination.route)?.presentation ?: Presentation.PUSH

/** Moving from one tab to another swaps at once, as the RN tab navigator does (no slide or fade). */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.betweenTabs(): Boolean =
    Screen.of(initialState.destination.route)?.tab == true && Screen.of(targetState.destination.route)?.tab == true

private fun AnimatedContentTransitionScope<NavBackStackEntry>.enter(): EnterTransition = if (betweenTabs()) {
    EnterTransition.None
} else {
    when (presentationOf(targetState)) {
        Presentation.PUSH -> slideInHorizontally(tween(DURATION)) { it }
        Presentation.FADE -> fadeIn(tween(DURATION))
        Presentation.MODAL -> slideInVertically(tween(DURATION)) { it }
    }
}

// pushed screens slide in with a slight parallax, like turning to a new page
private fun AnimatedContentTransitionScope<NavBackStackEntry>.exit(): ExitTransition = if (betweenTabs()) {
    ExitTransition.None
} else {
    when (presentationOf(targetState)) {
        Presentation.PUSH -> slideOutHorizontally(tween(DURATION)) { -it / 4 }
        else -> fadeOut(tween(DURATION), targetAlpha = 0.9f)
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnter(): EnterTransition = if (betweenTabs()) {
    EnterTransition.None
} else {
    when (presentationOf(initialState)) {
        Presentation.PUSH -> slideInHorizontally(tween(DURATION)) { -it / 4 }
        else -> fadeIn(tween(DURATION), initialAlpha = 0.9f)
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit(): ExitTransition = if (betweenTabs()) {
    ExitTransition.None
} else {
    when (presentationOf(initialState)) {
        Presentation.PUSH -> slideOutHorizontally(tween(DURATION)) { it }
        Presentation.FADE -> fadeOut(tween(DURATION))
        Presentation.MODAL -> slideOutVertically(tween(DURATION)) { it }
    }
}

/**
 * The app frame (mobile/src/app/_layout.tsx AppStack): every route in one NavHost, the bottom navigation below them,
 * and the overlays. [content] draws a route's body; [overlays] draws the bars that float over every screen.
 */
@Composable
fun AppShell(
    syncFailed: Boolean,
    startRoute: String = Routes.HOME,
    content: @Composable (Screen, RouteArgs) -> Unit,
    overlays: @Composable BoxScope.(Screen?) -> Unit = {},
    onNavigator: (Navigator) -> Unit = {}
) {
    val c = Tomo.colors
    val nav = rememberNavController()
    val navigator = remember(nav) { Navigator(nav).also(onNavigator) }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val screen = Screen.of(route)
    val currentTab = Tab.of(screen?.base)
    if (screen == Screen.BOOKS || screen == Screen.SAVED) navigator.lastLibrary = screen.base
    // the tab you came from stays highlighted on deeper screens (a plan opened from Plans)
    val lastTab = remember { arrayOf(Tab.HOME) }
    val lastTabScreen = remember { arrayOfNulls<Screen>(1) }
    val visitedTabs = remember { LinkedHashSet<Screen>() }
    if (currentTab != null) lastTab[0] = currentTab

    CompositionLocalProvider(LocalNavigator provides navigator) {
        Column(Modifier.fillMaxSize().background(c.bg)) {
            Box(Modifier.weight(1f).imePadding()) {
                // tab screens stay composed once opened: a tab switch then shows the existing screen instead of building it again
                val tabScreen = if (screen?.tab == true) screen else lastTabScreen[0]
                if (screen?.tab == true) lastTabScreen[0] = screen
                tabScreen?.let { visitedTabs.add(it) }
                @Composable
                fun Body(s: Screen, args: RouteArgs) {
                    Box(Modifier.fillMaxSize().background(c.bg)) {
                        if (s.ownHeader) {
                            content(s, args)
                        } else {
                            Column(Modifier.fillMaxSize()) {
                                StackHeader(s.title, showBack = s != Screen.PLANS)
                                Box(Modifier.weight(1f)) { content(s, args) }
                            }
                        }
                    }
                }
                for (t in visitedTabs.toList()) {
                    key(t) {
                        val shown = t == tabScreen
                        CompositionLocalProvider(LocalScreenActive provides (shown && screen?.tab == true)) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .zIndex(0f)
                                    .then(
                                        if (shown && screen?.tab == true) {
                                            Modifier
                                        } else if (shown) {
                                            // a pushed screen covers this tab: it stays drawn for the slide back, but is not reachable
                                            Modifier.clearAndSetSemantics { }
                                        } else {
                                            // composed but off screen: no touches, no screen reader
                                            Modifier.layout { m, cs ->
                                                val p = m.measure(cs)
                                                layout(p.width, p.height) { p.place(HIDDEN_X, 0) }
                                            }.clearAndSetSemantics { }
                                        }
                                    )
                            ) { Body(t, RouteArgs(null)) }
                        }
                    }
                }
                if (screen?.tab != true) {
                    // swallows touches that a pushed screen leaves unused, so they cannot reach the tab underneath
                    Box(
                        Modifier.fillMaxSize().zIndex(0.5f).pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) awaitPointerEvent().changes.forEach { it.consume() }
                            }
                        }
                    )
                }
                NavHost(
                    nav,
                    startDestination = startRoute,
                    modifier = Modifier.zIndex(1f),
                    enterTransition = { enter() },
                    exitTransition = { exit() },
                    popEnterTransition = { popEnter() },
                    popExitTransition = { popExit() }
                ) {
                    for (s in Screen.entries) {
                        composable(s.pattern, arguments = argumentsOf(s.pattern)) { e ->
                            // a tab's body lives in the layer below; this entry is a transparent stand-in
                            if (s.tab) Box(Modifier.fillMaxSize()) else Body(s, RouteArgs(e))
                        }
                    }
                }
                overlays(screen)
            }
            if (!bottomNavHiddenOn(screen) && !imeVisible()) {
                BottomNav(lastTab[0], onTabRoot = currentTab != null, syncFailed = syncFailed) { navigator.tab(it) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun imeVisible(): Boolean = WindowInsets.isImeVisible

/** Every `{name}` of a pattern as an optional string argument. */
private fun argumentsOf(pattern: String) = Regex("\\{(\\w+)\\}").findAll(pattern).map { m ->
    navArgument(m.groupValues[1]) {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    }
}.toList()

/** The header of a pushed screen: back arrow, title in the design's head font, actions on the right. */
@Composable
fun StackHeader(title: String, showBack: Boolean = true, actions: @Composable RowScope.() -> Unit = {}) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .heightIn(min = 56.dp)
            .padding(horizontal = Space.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        if (showBack) {
            Box(
                Modifier
                    .clickable(role = Role.Button, onClickLabel = "Back") { navigator.back() }
                    .padding(end = Space.sm)
            ) {
                Icon("arrow-back", 24.dp, c.text, contentDescription = "Back")
            }
        }
        Text(
            title,
            Modifier.weight(1f).semantics { heading() },
            style = if (showBack) Tomo.type.title else Tomo.type.display,
            color = c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/** A round icon button used in headers. */
@Composable
fun HeaderIconButton(icon: String, label: String, onClick: () -> Unit) {
    Box(
        Modifier.clickable(
            role = Role.Button,
            onClickLabel = label,
            onClick = onClick
        ).padding(6.dp).background(Tomo.colors.bg, CircleShape)
    ) {
        Icon(icon, 22.dp, Tomo.colors.text, contentDescription = label)
    }
}
