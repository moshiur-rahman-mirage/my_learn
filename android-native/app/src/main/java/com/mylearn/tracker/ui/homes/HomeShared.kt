package com.mylearn.tracker.ui.homes

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.data.repo.HomeCounts
import com.mylearn.tracker.data.repo.LastRead
import com.mylearn.tracker.data.repo.LearningStats
import com.mylearn.tracker.domain.DayActivity
import com.mylearn.tracker.domain.Plan
import com.mylearn.tracker.domain.ShortReadCandidate
import com.mylearn.tracker.ui.components.ButtonKind
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.FadeIn
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.StatusBarShade
import com.mylearn.tracker.ui.components.SyncBanner
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.components.YearHeatmap
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Navigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.nav.Tab
import com.mylearn.tracker.ui.theme.Fonts
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/** One year of activity, loaded separately so paging through years doesn't reload Home. */
data class YearActivity(val year: Int, val days: List<DayActivity>)

/** Everything a Home layout needs; the screen owns loading, each layout only draws (homes/types.ts). */
class HomeViewProps(
    val counts: HomeCounts,
    val stats: LearningStats,
    val plans: List<Plan>,
    val featured: ShortReadCandidate?,
    val last: LastRead?,
    val paired: Boolean,
    /** encouragement line for today */
    val cheer: String,
    val activity: YearActivity?,
    val activityYear: Int,
    val setActivityYear: (Int) -> Unit,
    val activityError: String?,
    val syncing: Boolean,
    val onRefresh: () -> Unit,
    val error: String?
)

fun Navigator.openItem(id: Long) = go(Routes.item(id))

fun Navigator.openReader(id: Long) = go(Routes.read(id))

fun Navigator.openPlan(plan: Plan) = go(Routes.plan(plan.id))

fun Navigator.openLast(last: LastRead) = if (last.hasNote) openReader(last.id) else openItem(last.id)

fun greeting(now: LocalDateTime = LocalDateTime.now()): String {
    val h = now.hour
    return when {
        h < 5 -> "Good night"
        h < 12 -> "Good morning"
        h < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}

val FLAME = Color(0xFFE8833A)

/**
 * Today as the locale writes it, from a skeleton like Intl's options: "EEEEdMMMM" is weekday long, day numeric,
 * month long ("Wednesday, 9 December").
 */
fun todayLabel(skeleton: String = "EEEEdMMMM"): String {
    val locale = Locale.getDefault()
    return LocalDateTime.now().format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))
}

fun pctOf(plan: Plan): Int = (plan.progress.percent ?: 0.0).roundToInt()

fun leftOf(plan: Plan): Int = plan.progress.total - plan.progress.completed

fun lastPct(last: LastRead): Int = (last.progress * 100).roundToInt()

fun lastLeft(last: LastRead): Int = max(1, (last.minutes * (1 - last.progress)).roundToInt())

/** Pull-to-refresh scroll shell with safe-area padding and the status bar shade. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScroll(
    p: HomeViewProps,
    gap: Dp = Space.xl,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Box(Modifier.fillMaxSize().background(Tomo.colors.bg)) {
        overlay()
        PullToRefreshBox(isRefreshing = p.syncing, onRefresh = p.onRefresh, modifier = Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = Space.md, bottom = Space.xl * 2)
            ) {
                FadeIn {
                    Column(verticalArrangement = Arrangement.spacedBy(gap), content = content)
                }
            }
        }
        StatusBarShade()
    }
}

@Composable
fun GearButton(navigator: Navigator, modifier: Modifier = Modifier, size: Dp = 44.dp, border: Dp = 1.dp) {
    val c = Tomo.colors
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(c.card)
            .border(border, c.border, CircleShape)
            .clickable(role = Role.Button) { navigator.go(Routes.SETTINGS) }
            .semantics { contentDescription = "Settings" },
        contentAlignment = Alignment.Center
    ) {
        Icon("settings-outline", 20.dp, c.text)
    }
}

/** Sync banner and any load error. */
@Composable
fun Notices(error: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        SyncBanner()
        ErrorText(error)
    }
}

/** The year heatmap with its loading / error placeholder. */
@Composable
fun ActivityMap(p: HomeViewProps) {
    val a = p.activity
    if (a != null && a.year == p.activityYear) {
        YearHeatmap(a.days, p.activityYear, p.setActivityYear)
        return
    }
    Box(Modifier.fillMaxWidth().height(104.dp), contentAlignment = Alignment.Center) {
        if (p.activityError != null) {
            ErrorText(p.activityError)
        } else {
            com.mylearn.tracker.ui.components.SkeletonBlock(Modifier.fillMaxSize())
        }
    }
}

/** The body of "Your shelf is empty" with Pair / Browse plans: the same words on every home. */
@Composable
fun EmptyShelfBody(paired: Boolean, navigator: Navigator, title: @Composable () -> Unit) {
    title()
    Text(
        "Pair with your computer to bring your plans and notes here, or start a new plan.",
        style = Tomo.type.body,
        color = Tomo.colors.muted
    )
    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        if (!paired) TomoButton("Pair", { navigator.go(Routes.PAIR) })
        TomoButton("Browse plans", { navigator.tab(Tab.PLANS) }, kind = ButtonKind.SECONDARY)
    }
}

/**
 * A block with a solid offset shadow (homes/shared.tsx HardBlock): a [color] slab [offset] down and right, under a
 * bordered card. The outer box keeps room for the slab, as the RN margins do.
 */
@Composable
fun HardBlock(
    color: Color,
    radius: Dp,
    border: Dp,
    bg: Color,
    modifier: Modifier = Modifier,
    offset: Dp = 4.dp,
    /** stretch to the width given (as RN views do in a column); off for a pill inside a row */
    fill: Boolean = true,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(radius)
    Box(modifier.padding(end = offset, bottom = offset)) {
        Box(Modifier.matchParentSize().offset(offset, offset).clip(shape).background(color))
        Box((if (fill) Modifier.fillMaxWidth() else Modifier).clip(shape).background(bg).border(BorderStroke(border, color), shape)) {
            content()
        }
    }
}

/** Pick a tint for index i. */
fun <T> pick(list: List<T>, i: Int): T = list[i % list.size]

/** How many plans a vertical shelf shows before it collapses behind "Show all". */
const val SHELF_LIMIT = 4

/** A long vertical shelf stays short: the first few plans, then a toggle for the rest. */
class CollapsedShelf(val shown: List<Plan>, val hidden: Int, val open: Boolean, val toggle: () -> Unit)

@Composable
fun rememberCollapsedShelf(plans: List<Plan>, limit: Int = SHELF_LIMIT): CollapsedShelf {
    var open by rememberSaveable { mutableStateOf(false) }
    val hidden = max(0, plans.size - limit)
    return CollapsedShelf(if (open || hidden == 0) plans else plans.take(limit), hidden, open) { open = !open }
}

/** The "Show all (19 more)" / "Show less" row under a collapsed shelf. */
@Composable
fun ShelfToggle(shelf: CollapsedShelf, color: Color) {
    if (shelf.hidden == 0) return
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = shelf.toggle)
            .semantics {
                contentDescription = if (shelf.open) "Show fewer plans" else "Show ${shelf.hidden} more plans"
                stateDescription = if (shelf.open) "Expanded" else "Collapsed"
            }
            .padding(vertical = Space.md),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(if (shelf.open) "Show less" else "Show all (${shelf.hidden} more)", color = color, fontWeight = FontWeight.ExtraBold)
        Icon(if (shelf.open) "chevron-up" else "chevron-down", 16.dp, color)
    }
}

/** A section title with an optional text action on the right; each home sets its own sizes. */
@Composable
fun HomeHeading(
    title: String,
    padX: Dp,
    fontSize: Int,
    actionLabel: String? = null,
    actionColor: Color = Tomo.colors.primary,
    actionSize: Int = 13,
    actionWeight: FontWeight = FontWeight.ExtraBold,
    underline: Boolean = false,
    onAction: (() -> Unit)? = null
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = padX), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            title,
            Modifier.alignByBaseline(),
            fontFamily = Fonts.head(Tomo.design.headFont),
            fontSize = fontSize.sp,
            color = Tomo.colors.text
        )
        if (actionLabel != null && onAction != null) {
            Text(
                actionLabel,
                Modifier
                    .alignByBaseline()
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(4.dp),
                color = actionColor,
                fontWeight = actionWeight,
                fontSize = actionSize.sp,
                textDecoration = if (underline) TextDecoration.Underline else null
            )
        }
    }
}

/** What to do next, in one tap: the note you were reading, else flashcards that are due, else the next unread note or topic. */
@Composable
fun TodayCard(p: HomeViewProps, padX: Dp = Space.lg) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val last = p.last
    val featured = p.featured
    val plan = p.plans.firstOrNull { leftOf(it) > 0 }
    // title, detail, icon, and what a tap does
    val next: Triple<String, String, String>?
    val go: () -> Unit
    when {
        last != null && last.progress > 0.0 && last.progress < 0.95 -> {
            next = Triple("Continue reading", "${last.name} · ${lastPct(last)}% · about ${lastLeft(last)} min left", "book-outline")
            go = { navigator.openLast(last) }
        }

        p.counts.dueCards > 0 -> {
            val n = p.counts.dueCards
            next = Triple("Review flashcards", "$n card${if (n == 1) "" else "s"} due · a few minutes keeps them fresh", "albums-outline")
            go = { navigator.tab(Tab.CARDS) }
        }

        featured != null -> {
            next = Triple("Read next", "${featured.name} · ${featured.minutes} min", "reader-outline")
            go = { navigator.openReader(featured.itemId) }
        }

        plan != null -> {
            next = Triple("Next in your plan", "${plan.name} · ${leftOf(plan)} left", "footsteps-outline")
            go = { navigator.openPlan(plan) }
        }

        else -> {
            next = null
            go = {}
        }
    }
    if (next == null) return
    val shape = RoundedCornerShape(Tomo.design.radius.card.dp)
    Row(
        Modifier
            .padding(horizontal = padX)
            .fillMaxWidth()
            .clip(shape)
            .background(c.primary)
            .clickable(role = Role.Button, onClick = go)
            .clearAndSetSemantics {
                contentDescription = "${next.first}: ${next.second}"
                role = Role.Button
            }
            .padding(Space.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        Icon(next.third, 26.dp, c.primaryText)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("DO NEXT", style = Tomo.type.overline, color = c.primaryText.copy(alpha = 0.8f))
            Text(next.first, color = c.primaryText, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            Text(next.second, color = c.primaryText.copy(alpha = 0.9f), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon("chevron-forward", 20.dp, c.primaryText)
    }
}
