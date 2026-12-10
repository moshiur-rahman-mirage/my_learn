package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.prefs.Design
import com.mylearn.tracker.data.repo.HomeCounts
import com.mylearn.tracker.data.repo.LastRead
import com.mylearn.tracker.data.repo.LearningStats
import com.mylearn.tracker.data.repo.PlanOrder
import com.mylearn.tracker.data.repo.Plans
import com.mylearn.tracker.data.repo.Reading
import com.mylearn.tracker.data.repo.Stats
import com.mylearn.tracker.domain.Gamification
import com.mylearn.tracker.domain.Plan
import com.mylearn.tracker.domain.PlanStatus
import com.mylearn.tracker.domain.ShortReadCandidate
import com.mylearn.tracker.state.ShortReadPicks
import com.mylearn.tracker.state.SyncController
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.sync.SyncClient
import com.mylearn.tracker.ui.components.ArticleCover
import com.mylearn.tracker.ui.components.Card
import com.mylearn.tracker.ui.components.ContinueBookCard
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.GoalRing
import com.mylearn.tracker.ui.components.HomeNudges
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.PlanCover
import com.mylearn.tracker.ui.components.ReadingMinutesCard
import com.mylearn.tracker.ui.components.SectionHeader
import com.mylearn.tracker.ui.components.pressScale
import com.mylearn.tracker.ui.homes.ActivityMap
import com.mylearn.tracker.ui.homes.AuroraHome
import com.mylearn.tracker.ui.homes.EditorialHome
import com.mylearn.tracker.ui.homes.EmptyShelfBody
import com.mylearn.tracker.ui.homes.FLAME
import com.mylearn.tracker.ui.homes.GearButton
import com.mylearn.tracker.ui.homes.HomeScroll
import com.mylearn.tracker.ui.homes.HomeViewProps
import com.mylearn.tracker.ui.homes.Notices
import com.mylearn.tracker.ui.homes.PlayfulHome
import com.mylearn.tracker.ui.homes.SageHome
import com.mylearn.tracker.ui.homes.TodayCard
import com.mylearn.tracker.ui.homes.YearActivity
import com.mylearn.tracker.ui.homes.greeting
import com.mylearn.tracker.ui.homes.lastLeft
import com.mylearn.tracker.ui.homes.lastPct
import com.mylearn.tracker.ui.homes.leftOf
import com.mylearn.tracker.ui.homes.openLast
import com.mylearn.tracker.ui.homes.openPlan
import com.mylearn.tracker.ui.homes.openReader
import com.mylearn.tracker.ui.homes.pctOf
import com.mylearn.tracker.ui.homes.todayLabel
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.nav.Tab
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import java.time.LocalDate
import kotlin.math.max
import kotlinx.coroutines.launch

private class HomeData(
    val counts: HomeCounts,
    val stats: LearningStats,
    val last: LastRead?,
    val plans: List<Plan>,
    val featured: ShortReadCandidate?,
    val paired: Boolean
)

/** Loads Home data once, then draws it in the chosen design (mobile/src/app/(tabs)/index.tsx). */
@Composable
fun HomeScreen() {
    val prefs by AppGraph.prefs.prefs.collectAsStateWithLifecycle()
    val goal = prefs.dailyGoal.toInt()
    val scope = rememberCoroutineScope()
    var activityYear by rememberSaveable { mutableIntStateOf(LocalDate.now().year) }
    val sync by SyncController.sync.collectAsStateWithLifecycle()
    val activity = rememberQuery("activity:$activityYear") { db -> YearActivity(activityYear, Stats.yearActivity(db, activityYear)) }
    val q = rememberQuery("home:$goal") { db ->
        HomeData(
            Stats.homeCounts(db),
            Stats.load(db, goal),
            Reading.lastSummary(db),
            Plans.list(db, PlanStatus.ACTIVE, order = PlanOrder.STUDIED),
            ShortReadPicks.ensureFeatured(db),
            SyncClient.readConfig(db).token != null
        )
    }
    val data = q.data
    if (data == null) {
        if (q.error != null) ErrorText(q.error) else Loading()
        return
    }
    val props = HomeViewProps(
        counts = data.counts,
        stats = data.stats,
        plans = data.plans,
        featured = data.featured,
        last = data.last,
        paired = data.paired,
        cheer = Gamification.encouragement(data.stats.actionsToday, data.stats.goal, data.stats.totals.currentStreak).message,
        activity = activity.data,
        activityYear = activityYear,
        setActivityYear = { activityYear = it },
        activityError = activity.error,
        syncing = sync.running,
        onRefresh = { if (data.paired) scope.launch { SyncController.run() } else q.reload() },
        error = q.error
    )
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            when (prefs.design) {
                Design.AURORA -> AuroraHome(props)
                Design.SAGE -> SageHome(props)
                Design.PLAYFUL -> PlayfulHome(props)
                Design.EDITORIAL -> EditorialHome(props)
                else -> ClassicHome(props)
            }
        }
        HomeNudges()
    }
}

/** The original Home as a library: where you left off, something new to read, your shelf, your activity. */
@Composable
private fun ClassicHome(p: HomeViewProps) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val s = p.stats
    HomeScroll(p) {
        // greeting
        Row(
            Modifier.padding(horizontal = Space.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(todayLabel(), style = Tomo.type.caption, color = c.muted)
                Text(greeting(), style = Tomo.type.display, color = c.text)
            }
            GearButton(navigator)
        }

        TodayCard(p)

        Column(Modifier.padding(horizontal = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.md)) {
            Notices(p.error)
            TodayStrip(s.totals.currentStreak, s.actionsToday, s.goal, p.counts.minutesToday, p.cheer)
        }

        p.last?.let { ContinueReading(it) }

        ReadingMinutesCard()
        ContinueBookCard()

        if (p.counts.dueCards > 0) {
            val due = p.counts.dueCards
            val shape = RoundedCornerShape(Tomo.design.radius.card.dp)
            Row(
                Modifier
                    .padding(horizontal = Space.lg)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(c.chipOn)
                    .clickable(role = Role.Button) { navigator.tab(Tab.CARDS) }
                    .padding(Space.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.md)
            ) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.card), contentAlignment = Alignment.Center) {
                    Icon("albums", 20.dp, c.primary)
                }
                Column(Modifier.weight(1f)) {
                    Text("$due flashcard${if (due == 1) "" else "s"} due", style = Tomo.type.heading.copy(fontSize = 15.sp), color = c.text)
                    Text("A few minutes keeps them fresh", style = Tomo.type.caption, color = c.muted)
                }
                Text("Review", color = c.primary, fontWeight = FontWeight.ExtraBold)
            }
        }

        Column(Modifier.padding(horizontal = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.md)) {
            SectionHeader("Suggested for you", actionLabel = "More picks", onAction = { navigator.go(Routes.SHORT_READ) })
            SuggestedRead(p.featured)
        }

        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
            SectionHeader(
                "Your shelf",
                Modifier.padding(horizontal = Space.lg),
                actionLabel = if (p.plans.isNotEmpty()) "See all" else null,
                onAction = if (p.plans.isNotEmpty()) ({ navigator.tab(Tab.PLANS) }) else null
            )
            if (p.plans.isEmpty()) {
                Card(Modifier.padding(horizontal = Space.lg).fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                        EmptyShelfBody(p.paired, navigator) {
                            Text("Your shelf is empty", style = Tomo.type.bookTitle, color = c.text)
                        }
                    }
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = Space.lg),
                    horizontalArrangement = Arrangement.spacedBy(Space.md)
                ) {
                    items(p.plans, key = { it.id }) { ShelfBook(it) }
                }
            }
        }

        // looking back comes after looking forward: the next step is above the fold
        Column(Modifier.padding(horizontal = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.md)) {
            SectionHeader("Activity", actionLabel = "Profile", onAction = { navigator.tab(Tab.PROFILE) })
            Card(Modifier.fillMaxWidth(), padding = Space.md) { ActivityMap(p) }
        }
    }
}

/** One calm line about today: streak, goal ring, minutes. */
@Composable
private fun TodayStrip(streak: Int, actions: Int, goal: Int, minutes: Int, message: String) {
    val c = Tomo.colors
    val shape = RoundedCornerShape(Tomo.design.radius.card.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.card)
            .border(1.dp, c.border, shape)
            .padding(Space.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        GoalRing(actions, goal, 52.dp) {
            if (actions >= goal) {
                Box(Modifier.clearAndSetSemantics { contentDescription = "Today's goal met" }) { Icon("checkmark", 22.dp, c.primary) }
            } else {
                Text("$actions", color = c.text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon("flame", 15.dp, if (streak > 0) FLAME else c.faint)
                    Text("$streak-day streak", color = c.text, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
                if (minutes > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon("time-outline", 15.dp, c.muted)
                        Text("$minutes min read", color = c.text, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                }
            }
            Text(
                if (actions >= goal) "Daily goal met: $actions of $goal learning actions" else "$actions of $goal learning actions today",
                color = c.muted,
                fontSize = 13.sp
            )
            Text(message, style = Tomo.type.caption, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Where you left off, front and centre, like an open book on the table. */
@Composable
private fun ContinueReading(last: LastRead) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val pct = lastPct(last)
    val left = lastLeft(last)
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(Tomo.design.radius.lg.dp)
    Box(Modifier.padding(horizontal = Space.lg)) {
        Box(
            Modifier
                .fillMaxWidth()
                .pressScale(interaction, 0.985f)
                .clip(shape)
                .background(c.hero)
                .clickable(interaction, null, role = Role.Button) { navigator.openLast(last) }
                .clearAndSetSemantics {
                    contentDescription = "Continue reading ${last.name}, $pct% read"
                    role = Role.Button
                }
        ) {
            Box(Modifier.align(Alignment.TopEnd).offset(50.dp, (-60).dp).size(180.dp).alpha(0.1f).background(c.heroAccent, CircleShape))
            Row(Modifier.padding(Space.lg), horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
                PlanCover(last.planName, 76.dp, 104.dp)
                Column(Modifier.weight(1f).align(Alignment.CenterVertically), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("CONTINUE READING", style = Tomo.type.overline, color = c.heroAccent)
                    Text(
                        last.name,
                        style = Tomo.type.bookTitle.copy(fontSize = 19.sp, lineHeight = 24.sp),
                        color = c.heroText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(last.planName, style = Tomo.type.caption, color = c.heroMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (last.hasNote) {
                        Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x22ffffff))) {
                                Box(Modifier.fillMaxWidth(max(3, pct) / 100f).height(4.dp).background(c.heroAccent))
                            }
                            Text(if (pct >= 97) "Finished" else "$pct% · $left min left", style = Tomo.type.caption, color = c.heroMuted)
                        }
                    }
                }
            }
        }
    }
}

/** A random unread note from Short Read; tapping it opens reading mode straight away. */
@Composable
private fun SuggestedRead(item: ShortReadCandidate?) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    if (item == null) {
        Card(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                Icon("checkmark-done-circle-outline", 28.dp, c.primary)
                Column(Modifier.weight(1f)) {
                    Text("All caught up", style = Tomo.type.heading, color = c.text)
                    Text("Every note on your active plans has been read.", style = Tomo.type.caption, color = c.muted)
                }
            }
        }
        return
    }
    val radius = Tomo.design.radius.lg.dp
    val shape = RoundedCornerShape(radius)
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.985f)
            .clip(shape)
            .background(c.card)
            .border(1.dp, c.border, shape)
            .clickable(interaction, null, role = Role.Button) { navigator.openReader(item.itemId) }
            .clearAndSetSemantics {
                contentDescription = "Read ${item.name}, ${item.minutes} minutes"
                role = Role.Button
            }
    ) {
        ArticleCover(item.planName, 110.dp, radius) {
            Row(
                Modifier
                    .padding(Space.lg)
                    .clip(RoundedCornerShape(Tomo.design.radius.pill.dp))
                    .background(Color(0x33000000))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon("time-outline", 12.dp, Color.White)
                Text("${item.minutes} MIN READ", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Column(Modifier.padding(Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Text(item.planName.uppercase(), style = Tomo.type.overline, color = c.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.name, style = Tomo.type.title, color = c.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (item.excerpt.isNotEmpty()) {
                Text(item.excerpt, style = Tomo.type.body, color = c.muted, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Row(
                Modifier.padding(top = Space.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Start reading", color = c.primary, fontWeight = FontWeight.ExtraBold)
                Icon("arrow-forward", 16.dp, c.primary)
            }
        }
    }
}

/** A plan as a book on the shelf: cover, title, progress. */
@Composable
private fun ShelfBook(plan: Plan) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val pct = pctOf(plan)
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier
            .width(112.dp)
            .pressScale(interaction)
            .clickable(interaction, null, role = Role.Button) { navigator.openPlan(plan) }
            .clearAndSetSemantics {
                contentDescription = "${plan.name}, $pct% done"
                role = Role.Button
            },
        verticalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        PlanCover(plan.name, 112.dp, 152.dp)
        Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(c.track)) {
            Box(Modifier.fillMaxWidth(pct / 100f).height(3.dp).background(c.primary))
        }
        Text(
            plan.name,
            style = Tomo.type.bookTitle.copy(fontSize = 14.sp, lineHeight = 18.sp),
            color = c.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text("$pct% · ${leftOf(plan)} left", style = Tomo.type.caption, color = c.muted)
    }
}
