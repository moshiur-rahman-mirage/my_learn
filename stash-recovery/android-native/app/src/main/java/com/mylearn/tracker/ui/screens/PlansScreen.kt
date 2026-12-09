package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.PlanOrder
import com.mylearn.tracker.data.repo.Plans
import com.mylearn.tracker.data.repo.Search
import com.mylearn.tracker.data.repo.SearchResult
import com.mylearn.tracker.data.repo.Structure
import com.mylearn.tracker.domain.Plan
import com.mylearn.tracker.domain.PlanNames
import com.mylearn.tracker.domain.PlanStatus
import com.mylearn.tracker.domain.Progresses
import com.mylearn.tracker.state.SyncController
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.sync.SyncClient
import com.mylearn.tracker.ui.components.Card
import com.mylearn.tracker.ui.components.Chip
import com.mylearn.tracker.ui.components.EmptyState
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.FadeIn
import com.mylearn.tracker.ui.components.HeaderAction
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.components.PaceBadge
import com.mylearn.tracker.ui.components.PlanCover
import com.mylearn.tracker.ui.components.ProgressRing
import com.mylearn.tracker.ui.components.SearchField
import com.mylearn.tracker.ui.components.SearchHitRow
import com.mylearn.tracker.ui.components.SyncBanner
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.components.pressScale
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.nav.StackHeader
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val FILTERS = listOf("Active" to PlanStatus.ACTIVE, "Archived" to PlanStatus.ARCHIVED, "All" to null)

private class PlansData(val plans: List<Plan>, val overall: com.mylearn.tracker.domain.Progress, val paired: Boolean)

/**
 * The library (mobile/src/app/(tabs)/plans.tsx): every plan as a "book" with its cover, progress and pace. Its search
 * finds plans and, below them, topics and words inside notes (prefix matching: "sprin boo").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansScreen() {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    var status by rememberSaveable { mutableStateOf<PlanStatus?>(PlanStatus.ACTIVE) }
    var search by rememberSaveable { mutableStateOf("") }
    val q = rememberQuery("$status:$search") { db ->
        PlansData(
            Plans.list(db, status, search, PlanOrder.STUDIED),
            Plans.overallProgress(db),
            SyncClient.readConfig(db).token != null
        )
    }
    val sync by SyncController.sync.collectAsStateWithLifecycle()
    val query = search.trim()
    // topics and notes, searched a moment after typing stops
    var found by remember { mutableStateOf<Pair<String, SearchResult>?>(null) }
    var searchError by remember { mutableStateOf<Pair<String, String>?>(null) }
    LaunchedEffect(query) {
        if (query.isEmpty()) return@LaunchedEffect
        delay(200)
        try {
            found = query to AppGraph.read { Search.run(it, query) }
            searchError = null
        } catch (e: Exception) {
            searchError = query to (e.message ?: e.toString())
        }
    }
    val hits = found?.takeIf { query.isNotEmpty() && it.first == query }?.second
    val hitsError = searchError?.takeIf { query.isNotEmpty() && it.first == query }?.second

    Column(Modifier.fillMaxSize()) {
        StackHeader("Plans", showBack = false) {
            HeaderAction("document-attach-outline", "Import", {
                navigator.go(Routes.import())
            }, accessibilityLabel = "Import a plan from CSV or Excel")
            HeaderAction("add", "New", { navigator.go(Routes.planForm()) }, primary = true, accessibilityLabel = "New plan")
        }
        val data = q.data
        if (data == null) {
            if (q.error != null) ErrorText(q.error) else Loading()
            return@Column
        }
        val slugs = data.plans.filter { PlanNames.looksLikeSlug(it.name) }
        val tidy: () -> Unit = {
            scope.launch {
                try {
                    val n = AppGraph.write { Structure.tidyPlanNames(it) }
                    alerts.show(
                        "Plan names tidied",
                        if (n > 0) {
                            "$n plan${if (n == 1) "" else "s"} renamed. The new names go to your computer with the next sync."
                        } else {
                            "Nothing could be renamed (those names are taken)."
                        }
                    )
                } catch (e: Exception) {
                    alerts.show("Couldn’t rename", e.message ?: e.toString())
                }
            }
        }
        PullToRefreshBox(
            isRefreshing = sync.running,
            onRefresh = { if (data.paired) scope.launch { SyncController.run() } else q.reload() },
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = Space.lg, end = Space.lg, top = Space.sm, bottom = Space.xl * 2),
                verticalArrangement = Arrangement.spacedBy(Space.md)
            ) {
                item(key = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                        SyncBanner()
                        FadeIn { OverallCard(data.overall) }
                        if (slugs.isNotEmpty() && search.isEmpty()) TidyCard(slugs.size, slugs.first().name, tidy)
                        SearchField(search, { search = it }, "Search plans, topics and notes")
                        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                            FILTERS.forEach { (label, value) -> Chip(label, status == value, { status = value }) }
                        }
                    }
                }
                if (data.plans.isEmpty()) {
                    item(key = "empty") {
                        when {
                            sync.running -> EmptyState(
                                "Downloading your plans…",
                                message = "They appear here as they arrive. The first sync can take a minute.",
                                icon = "cloud-download-outline"
                            )

                            search.isNotEmpty() -> if (hits?.hits?.isNotEmpty() == true) {
                                Text("No plan is named like “$query”.", style = Tomo.type.caption, color = c.muted)
                            } else {
                                EmptyState(
                                    "Nothing found",
                                    message = "No plan, topic or note matches “$query”. " +
                                        "Words match as prefixes: “sprin boo” finds “Spring Boot”.",
                                    icon = "search-outline"
                                )
                            }

                            data.paired -> EmptyState(
                                "No plans here",
                                message = "Pull down to sync with your computer, or tap + to start one.",
                                icon = "library-outline"
                            )

                            else -> EmptyState(
                                "No plans on this phone yet",
                                message = "Pair with the Learning Tracker on your computer to bring your plans and notes here, " +
                                    "then read them offline.",
                                icon = "phone-portrait-outline",
                                action = { TomoButton("Pair with computer", { navigator.go(Routes.PAIR) }) }
                            )
                        }
                    }
                }
                items(data.plans, key = { it.id }) { plan -> PlanRow(plan) { navigator.go(Routes.plan(plan.id)) } }
                if (query.isNotEmpty()) {
                    item(key = "hits") {
                        Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                            ErrorText(hitsError)
                            when {
                                hits != null && hits.hits.isNotEmpty() -> {
                                    Text(
                                        "TOPICS AND NOTES · ${hits.hits.size}${if (hits.more) "+" else ""}",
                                        style = Tomo.type.overline,
                                        color = c.muted
                                    )
                                    hits.hits.forEach { SearchHitRow(it) }
                                    if (hits.more) {
                                        Text(
                                            "More matches: type more words to narrow it down.",
                                            Modifier.fillMaxWidth(),
                                            style = Tomo.type.caption,
                                            color = c.muted,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                hits == null && hitsError == null ->
                                    Text("Searching topics and notes…", style = Tomo.type.caption, color = c.muted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverallCard(overall: com.mylearn.tracker.domain.Progress) {
    val c = Tomo.colors
    Card {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
            ProgressRing(((overall.percent ?: 0.0) / 100).toFloat(), "Overall progress", size = 64.dp, stroke = 6.dp) {
                Text(Progresses.percentShort(overall), color = c.primary, fontWeight = FontWeight.Black, fontSize = 15.sp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    buildAnnotatedString {
                        append("${overall.completed} ")
                        withStyle(Tomo.type.body.toSpanStyle().copy(color = c.muted)) { append("of ${overall.total} topics read") }
                    },
                    style = Tomo.type.title,
                    color = c.text
                )
                Text("in your active plans", style = Tomo.type.caption, color = c.muted)
            }
        }
    }
}

@Composable
private fun TidyCard(count: Int, example: String, onTidy: () -> Unit) {
    val c = Tomo.colors
    Card(padding = Space.md) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
            Icon("color-wand-outline", 22.dp, c.primary)
            Text(
                "$count plan${if (count == 1) " has a" else "s have"} file-style name${if (count == 1) "" else "s"} (like “$example”).",
                Modifier.weight(1f),
                style = Tomo.type.caption,
                color = c.text
            )
            HeaderAction("sparkles-outline", "Tidy", onTidy, primary = true, accessibilityLabel = "Tidy plan names")
        }
    }
}

/** A plan in the list: its cover, title in serif, progress and pace. */
@Composable
private fun PlanRow(plan: Plan, onOpen: () -> Unit) {
    val c = Tomo.colors
    val left = Progresses.remaining(plan.progress)
    val pct = ((plan.progress.percent ?: 0.0) / 100).toFloat().coerceIn(0f, 1f)
    val interaction = remember { MutableInteractionSource() }
    FadeIn {
        Box(
            Modifier
                .pressScale(interaction, 0.98f)
                .clickable(interaction, null, role = Role.Button, onClick = onOpen)
                .semantics(mergeDescendants = true) {
                    contentDescription = "${plan.name}, ${Progresses.percentLabel(plan.progress)} done, $left topics left"
                }
        ) {
            Card(padding = Space.md) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
                    PlanCover(plan.name, 60.dp, 82.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(plan.name, style = Tomo.type.bookTitle, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        plan.description?.takeIf { it.isNotEmpty() }?.let {
                            Text(it, style = Tomo.type.caption, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(c.track)) {
                            Box(Modifier.fillMaxWidth(pct).height(6.dp).clip(RoundedCornerShape(3.dp)).background(c.primary))
                        }
                        FlowRow(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                buildAnnotatedString {
                                    withStyle(SpanStyle(color = c.primary, fontWeight = FontWeight.ExtraBold)) {
                                        append(Progresses.percentShort(plan.progress))
                                    }
                                    append(
                                        if (plan.progress.total > 0) {
                                            " · " + if (left == 0) "finished" else "$left topic${if (left == 1) "" else "s"} left"
                                        } else {
                                            " · no topics yet"
                                        }
                                    )
                                    if (plan.status == PlanStatus.ARCHIVED) append(" · archived")
                                },
                                style = Tomo.type.caption,
                                color = c.muted
                            )
                            PaceBadge(plan.pace)
                        }
                    }
                    Icon("chevron-forward", 18.dp, c.faint)
                }
            }
        }
    }
}
