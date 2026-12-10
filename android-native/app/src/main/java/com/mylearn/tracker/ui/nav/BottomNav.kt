package com.mylearn.tracker.ui.nav

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.rememberTap
import com.mylearn.tracker.ui.theme.NavStyle
import com.mylearn.tracker.ui.theme.Tomo

/** A tab of the bottom bar (mobile/src/ui/BottomNav.tsx TABS). */
enum class Tab(val route: String, val label: String, val on: String, val off: String, val also: Set<String> = emptySet()) {
    HOME(Routes.HOME, "Home", "home", "home-outline"),
    PLANS(Routes.PLANS, "Plans", "library", "library-outline"),
    LIBRARY(Routes.BOOKS, "Library", "bookmarks", "bookmarks-outline", setOf(Routes.SAVED)),
    CARDS(Routes.CARDS, "Flashcards", "albums", "albums-outline"),
    PROFILE(Routes.PROFILE, "Profile", "person-circle", "person-circle-outline")
    ;

    companion object {
        fun of(route: String?): Tab? = entries.firstOrNull { it.route == route || route in it.also }
    }
}

/** Screens that get the whole display (reading mode) or step aside like settings (BottomNav.tsx hiddenOn). */
private val HIDDEN = setOf(
    Screen.WAKE_ALARM, Screen.READ, Screen.BOOK, Screen.SETTINGS, Screen.ALARM, Screen.PLAN_FORM, Screen.ITEM_FORM, Screen.IMPORT,
    Screen.PAIR, Screen.SYNC, Screen.WEEKLY_REVIEW, Screen.KNOWLEDGE_MAP, Screen.DESIGN_PREVIEW
)

fun bottomNavHiddenOn(screen: Screen?): Boolean = screen in HIDDEN

/**
 * The app's bottom navigation, drawn below every screen so it stays put when a plan, topic or note opens; hidden in
 * reading mode and on settings-like screens. [active] is the tab to highlight; [syncFailed] shows a dot on Profile.
 */
@Composable
fun BottomNav(active: Tab, onTabRoot: Boolean, syncFailed: Boolean, onSelect: (Tab) -> Unit) {
    val c = Tomo.colors
    val d = Tomo.design
    val tap = rememberTabTick()
    val nav = d.nav
    val items: @Composable RowScope.() -> Unit = {
        Tab.entries.forEach { tab ->
            val focused = tab == active
            NavItem(tab, focused, nav, syncFailed && tab == Tab.PROFILE) {
                if (onTabRoot && focused) return@NavItem
                tap()
                onSelect(tab)
            }
        }
    }
    val insets = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    if (nav == NavStyle.FLOATING || nav == NavStyle.PILL) {
        val pill = nav == NavStyle.PILL
        val shape = RoundedCornerShape(if (pill) 999.dp else d.radius.lg.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .background(c.bg)
                .then(insets)
                .padding(start = if (pill) 28.dp else 14.dp, end = if (pill) 28.dp else 14.dp, top = 6.dp, bottom = 8.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, shape, ambientColor = c.shadowColor, spotColor = c.shadowColor)
                    .background(c.card, shape)
                    .then(if (pill) Modifier.border(BorderStroke(1.dp, c.border), shape) else Modifier)
                    .padding(vertical = if (pill) 6.dp else 8.dp, horizontal = 6.dp),
                content = items
            )
        }
    } else {
        Column(Modifier.fillMaxWidth().background(if (nav == NavStyle.LINE) c.bg else c.card)) {
            if (d.borderWidth > 0) Box(Modifier.fillMaxWidth().height(d.borderWidth.dp).background(c.border))
            Row(Modifier.fillMaxWidth().then(insets).padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 4.dp), content = items)
        }
    }
}

@Composable
private fun RowScope.NavItem(tab: Tab, focused: Boolean, nav: NavStyle, badge: Boolean, onClick: () -> Unit) {
    val c = Tomo.colors
    val d = Tomo.design
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val iconColor = if (nav == NavStyle.LINE) {
        (if (focused) c.text else c.faint)
    } else if (focused) {
        c.primary
    } else {
        c.faint
    }
    val label = if (badge) "${tab.label}, last sync failed" else tab.label
    val dot: @Composable () -> Unit = {
        if (badge) {
            Box(
                Modifier
                    .offset(x = if (nav == NavStyle.PILL) 14.dp else 18.dp, y = (-10).dp)
                    .size(9.dp)
                    .background(c.danger, CircleShape)
                    .border(1.5.dp, c.card, CircleShape)
            )
        }
    }
    Column(
        Modifier
            .weight(1f)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                selected = focused
            }
            // the whole tab cell is the touch target: at least 56dp tall, so a press does not have to land on the icon
            .heightIn(min = 56.dp)
            .clickable(interaction, indication = null, role = Role.Tab, onClick = onClick)
            .alpha(if (pressed) 0.6f else 1f)
            .scale(if (pressed) 0.94f else 1f)
            .padding(vertical = if (nav == NavStyle.PILL) 0.dp else 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (nav == NavStyle.PILL) 0.dp else 3.dp, Alignment.CenterVertically)
    ) {
        when (nav) {
            NavStyle.PILL -> Box(
                Modifier.size(46.dp, 40.dp).background(if (focused) c.chipOn else Color.Transparent, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(if (focused) tab.on else tab.off, 22.dp, iconColor)
                dot()
            }

            NavStyle.LINE -> {
                Box(Modifier.height(30.dp), contentAlignment = Alignment.Center) {
                    Icon(if (focused) tab.on else tab.off, 22.dp, iconColor)
                    dot()
                }
                TabLabel(tab.label, focused, if (focused) c.text else c.muted)
                Box(Modifier.width(18.dp).height(2.dp).background(if (focused) c.primary else Color.Transparent))
            }

            else -> {
                val radius = if (nav == NavStyle.FLOATING || d.radius.pill == 999) 15.dp else 8.dp
                Box(
                    Modifier.size(52.dp, 30.dp).background(if (focused) c.chipOn else Color.Transparent, RoundedCornerShape(radius)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(if (focused) tab.on else tab.off, 22.dp, iconColor)
                    dot()
                }
                TabLabel(tab.label, focused, if (focused) c.primary else c.muted)
            }
        }
    }
}

@Composable
private fun TabLabel(text: String, focused: Boolean, color: Color) {
    Text(
        text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        color = color,
        fontSize = 12.sp,
        fontWeight = if (focused) FontWeight.ExtraBold else FontWeight.SemiBold
    )
}

/** A short, clearly felt tick for tab presses (the faint text-handle haptic was barely noticeable). */
@Composable
private fun rememberTabTick(): () -> Unit {
    val context = LocalContext.current
    val fallback = rememberTap()
    return remember(context) {
        val vibrator = context.getSystemService(android.os.Vibrator::class.java)
        val tick = {
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(android.os.VibrationEffect.createOneShot(14, 110))
            } else {
                fallback()
            }
        }
        tick
    }
}
