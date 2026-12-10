package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.prefs.Design
import com.mylearn.tracker.data.repo.CsvExport
import com.mylearn.tracker.data.repo.Items
import com.mylearn.tracker.data.repo.PlanInput
import com.mylearn.tracker.data.repo.Plans
import com.mylearn.tracker.data.repo.RuleError
import com.mylearn.tracker.data.repo.ShortReads
import com.mylearn.tracker.data.repo.StaleError
import com.mylearn.tracker.data.repo.Stats
import com.mylearn.tracker.data.repo.Structure
import com.mylearn.tracker.data.repo.WakeAlarms
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.Plan
import com.mylearn.tracker.domain.PlanEstimate
import com.mylearn.tracker.domain.PlanStatus
import com.mylearn.tracker.domain.Progresses
import com.mylearn.tracker.domain.TreeNode
import com.mylearn.tracker.domain.Trees
import com.mylearn.tracker.domain.VisibleRows
import com.mylearn.tracker.platform.Share
import com.mylearn.tracker.state.Expanded
import com.mylearn.tracker.state.SyncController
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.sync.Force
import com.mylearn.tracker.sync.SyncClient
import com.mylearn.tracker.ui.components.ActionSheet
import com.mylearn.tracker.ui.components.AlertButton
import com.mylearn.tracker.ui.components.Chip
import com.mylearn.tracker.ui.components.EmptyState
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.components.PaceBadge
import com.mylearn.tracker.ui.components.PlanCover
import com.mylearn.tracker.ui.components.PriorityBadge
import com.mylearn.tracker.ui.components.SheetAction
import com.mylearn.tracker.ui.components.pressScale
import com.mylearn.tracker.ui.nav.HeaderIconButton
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Navigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.nav.StackHeader
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.launch

private class PlanData(val plan: Plan?, val tree: List<TreeNode>, val shortReadIncluded: Boolean, val morningIncluded: Boolean)

private class Sheet(val title: String, val actions: List<SheetAction>)

/** A topic with a note opens in reading mode; anything else opens its details. */
fun openTopic(navigator: Navigator, node: TreeNode) = navigator.go(if (node.hasNotes) Routes.read(node.id) else Routes.item(node.id))

/** A plan read like a book: its cover, then a table of contents with chapters and sections (app/plan/[id].tsx). */
@Composable
fun PlanScreen(planId: Long) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val design = Tomo.design
    val sync by SyncController.sync.collectAsStateWithLifecycle()
    var pathMode by rememberSaveable { mutableStateOf(true) }
    var hideDone by rememberSaveable { mutableStateOf(false) }
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    val q = rememberQuery("plan:$planId") { db ->
        PlanData(
            Plans.get(db, planId),
            Items.loadTree(db, planId),
            ShortReads.isPlanIncluded(db, planId),
            WakeAlarms.isMorningPlan(db, planId)
        )
    }
    // reading time left: a separate, slower query so the table of contents appears first
    val estimate = rememberQuery("plan-estimate:$planId") { db -> Stats.planEstimate(db, planId) }.data

    val addTopLevel = { navigator.go(Routes.itemForm(planId = planId)) }
    val data = q.data
    Column(Modifier.fillMaxSize()) {
        StackHeader("") {
            if (data?.plan != null) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.dp, c.border, RoundedCornerShape(999.dp))
                        .clickable(role = Role.Button, onClickLabel = "Add a chapter or topic", onClick = addTopLevel)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon("add", 18.dp, c.text)
                    Text("Add", color = c.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                HeaderIconButton("ellipsis-vertical", "Plan actions") {
                    sheet = Sheet(data.plan.name, planMenu(data, navigator, alerts, scope, context, sync.running, addTopLevel))
                }
            }
        }
        if (data == null) {
            if (q.error != null) ErrorText(q.error) else Loading()
            return@Column
        }
        val plan = data.plan
        if (plan == null) {
            EmptyState("This plan is gone", message = "It was deleted, maybe on your computer.", icon = "trash-outline")
            return@Column
        }
        val tree = data.tree
        val expanded = Expanded.of(planId) ?: remember(tree) { tree.filter { !it.leaf }.map { it.id }.toSet() }
        val rows = remember(tree, expanded, hideDone) { VisibleRows.of(tree, expanded, hideDone) }
        // priority chips earn their place only when a plan mixes priorities
        val mixedPriorities = remember(tree) { Trees.walk(tree).map { it.priority }.toSet().size > 1 }
        // chapter numbers count only top-level chapters, so loose topics between them leave no gaps
        val chapterNo = remember(tree) { tree.filter { !it.leaf }.mapIndexed { i, n -> n.id to i + 1 }.toMap() }
        // the first topic not yet done, in reading order: where "Continue" takes you
        val resume = remember(tree) { Trees.walk(tree).firstOrNull { it.checkable && !it.completed } }

        val onToggle: (TreeNode) -> Unit = { node -> Expanded.toggle(planId, node.id, expanded) }
        val onTick: (TreeNode) -> Unit = { node ->
            haptic.performHapticFeedback(if (!node.completed) HapticFeedbackType.Confirm else HapticFeedbackType.TextHandleMove)
            scope.launch {
                try {
                    AppGraph.write { Items.setCompletion(it, node.id, !node.completed) }
                } catch (e: Exception) {
                    alerts.show("Can’t tick this", if (e is RuleError) e.message else e.toString())
                }
            }
        }
        val onMenu: (TreeNode) -> Unit = { node ->
            sheet = Sheet(
                node.name,
                listOf(
                    SheetAction("Topic details (notes, tags, links)", "information-circle-outline") {
                        navigator.go(Routes.item(node.id))
                    }
                ) +
                    itemActions(ActionTarget(node.id, node.name, planId, node.parentId), navigator, alerts, scope)
            )
        }

        Box(Modifier.weight(1f)) {
            if (design.id == Design.PLAYFUL && pathMode) {
                PlanPathView(
                    tree,
                    title = plan.name,
                    progress = "${Progresses.percentShort(plan.progress)} · ${plan.progress.completed}/${plan.progress.total} topics" +
                        (estimate?.takeIf { it.notesLeft > 0 }?.let { " · ~${PlanEstimate.formatDuration(it.leftMinutes)} left" } ?: ""),
                    onList = { pathMode = false },
                    onTick = onTick,
                    onOpen = { openTopic(navigator, it) },
                    bottomPad = if (resume != null) 96.dp else Space.xl
                )
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = if (resume != null) 96.dp else Space.xl)) {
                    item(key = "header") {
                        PlanHeader(plan, tree, estimate, hideDone, expanded.isNotEmpty(), design.id == Design.PLAYFUL, onPath = {
                            pathMode =
                                true
                        }, onHideDone = {
                            hideDone = !hideDone
                        }, onExpandAll = { Expanded.set(planId, if (expanded.isNotEmpty()) emptyList() else VisibleRows.parentIds(tree)) })
                    }
                    if (rows.isEmpty()) {
                        item(key = "empty") {
                            if (hideDone) {
                                EmptyState("Everything here is done", message = "Nice work.", icon = "checkmark-done-outline")
                            } else {
                                EmptyState(
                                    "This plan is empty",
                                    message = "Tap Add to write the first chapter, or import a roadmap from Plans.",
                                    icon = "list-outline"
                                )
                            }
                        }
                    }
                    items(rows, key = { it.node.id }) { row ->
                        TocRow(
                            row.node,
                            row.depth,
                            chapter = if (row.depth == 0 && !row.node.leaf) chapterNo[row.node.id] else null,
                            expanded = row.node.id in expanded,
                            showPriority = mixedPriorities,
                            onToggle = onToggle,
                            onTick = onTick,
                            onMenu = onMenu,
                            onOpen = { openTopic(navigator, it) }
                        )
                    }
                }
            }
            if (resume != null) ContinueButton(resume, Modifier.align(Alignment.BottomCenter)) { openTopic(navigator, resume) }
        }
    }
    ActionSheet(sheet != null, sheet?.actions.orEmpty(), { sheet = null }, sheet?.title)
}

private fun planMenu(
    data: PlanData,
    navigator: Navigator,
    alerts: com.mylearn.tracker.ui.components.Alerts,
    scope: kotlinx.coroutines.CoroutineScope,
    context: android.content.Context,
    syncRunning: Boolean,
    addTopLevel: () -> Unit
): List<SheetAction> {
    val plan = data.plan!!
    fun attempt(title: String, block: suspend () -> Unit) = scope.launch {
        try {
            block()
        } catch (e: Exception) {
            alerts.show(if (e is StaleError) "Changed meanwhile" else title, e.message ?: e.toString())
        }
    }
    val toggleArchived = {
        attempt("Can’t change it") {
            AppGraph.write {
                Structure.updatePlan(
                    it,
                    plan.id,
                    PlanInput(plan.name, plan.description, plan.targetDate, plan.tag),
                    if (plan.status == PlanStatus.ACTIVE) PlanStatus.ARCHIVED else PlanStatus.ACTIVE,
                    plan.version
                )
            }
        }
    }
    val toggleShortRead = {
        attempt("Can’t update Short Read") { AppGraph.write { ShortReads.setPlanIncluded(it, plan.id, !data.shortReadIncluded) } }
    }
    val toggleMorning = {
        attempt("Can’t update morning reading") { AppGraph.write { WakeAlarms.setMorningPlan(it, plan.id, !data.morningIncluded) } }
    }
    val exportCsv = {
        attempt("Couldn’t export") {
            val export = AppGraph.read { CsvExport.plan(it, plan.id) }
            Share.textFile(context, export.fileName, export.content, "text/csv")
        }
    }
    val syncPlan = {
        scope.launch {
            val report = SyncController.run(listOf(plan.externalId))
            if (report != null) alerts.show("Plan synced", "Sent ${report.pushed} · received ${report.pulled}")
        }
    }
    val sendPlan = {
        alerts.show(
            "Send this plan to your computer?",
            "Your computer’s copy of “${plan.name}” becomes exactly this phone’s copy: topics, ticks, notes and schedules. " +
                "Anything changed there and not on this phone is overwritten, and topics that exist only there are deleted.",
            listOf(
                AlertButton("Cancel", cancel = true),
                AlertButton("Send and replace", destructive = true) {
                    attempt("Couldn’t send") {
                        val cfg = AppGraph.read { SyncClient.readConfig(it) }
                        if (cfg.url == null || cfg.token == null) {
                            alerts.show("Not paired", "Pair with your computer first (Profile → Sync → Pair).")
                            return@attempt
                        }
                        AppGraph.write { Force.requestSend(it, plan.externalId) }
                        val report = SyncController.run()
                        val lastError = SyncController.sync.value.lastError
                        when {
                            report?.sentPlans?.isNotEmpty() == true ->
                                alerts.show("Plan sent", "Your computer now has this phone’s copy of “${plan.name}”.")

                            report == null -> alerts.show(
                                "Not sent yet",
                                if (lastError != null) {
                                    "$lastError\n\nIt will be sent with the next successful sync."
                                } else {
                                    "A sync was already running. It will be sent with the next sync."
                                }
                            )
                        }
                    }
                }
            )
        )
    }
    return listOf(
        SheetAction("Add a top-level item", "add-circle-outline", onClick = addTopLevel),
        SheetAction("Edit plan (name, target date)", "create-outline") { navigator.go(Routes.planForm(plan.id)) },
        if (data.shortReadIncluded) {
            SheetAction("Leave out of Short Read", "eye-off-outline") { toggleShortRead() }
        } else {
            SheetAction("Include in Short Read", "book-outline") { toggleShortRead() }
        },
        SheetAction(if (data.morningIncluded) "Leave out of morning reading" else "Include in morning reading", "alarm-outline") {
            toggleMorning()
        },
        if (plan.status == PlanStatus.ACTIVE) {
            SheetAction("Archive plan", "archive-outline") { toggleArchived() }
        } else {
            SheetAction("Make active again", "refresh-outline") { toggleArchived() }
        },
        SheetAction("Export as CSV (for the desktop or Excel)", "share-outline") { exportCsv() },
        SheetAction(if (syncRunning) "Syncing this plan…" else "Sync only this plan", "sync-outline") { syncPlan() },
        SheetAction("Send to computer (replace its copy)…", "cloud-upload-outline") { sendPlan() },
        SheetAction("Import rows from CSV / Excel", "cloud-download-outline") { navigator.go(Routes.import(plan.id)) },
        SheetAction("Delete plan…", "trash-outline", destructive = true) { navigator.go(Routes.planDelete(plan.id)) }
    )
}

@Composable
private fun PlanHeader(
    plan: Plan,
    tree: List<TreeNode>,
    estimate: PlanEstimate?,
    hideDone: Boolean,
    anyExpanded: Boolean,
    playful: Boolean,
    onPath: () -> Unit,
    onHideDone: () -> Unit,
    onExpandAll: () -> Unit
) {
    val c = Tomo.colors
    Column(
        Modifier.padding(start = Space.lg, end = Space.lg, top = Space.sm, bottom = Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.lg)
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            PlanCover(plan.name, 72.dp, 98.dp)
            Text(
                plan.name,
                style = Tomo.type.display.copy(fontSize = 26.sp, lineHeight = 32.sp),
                color = c.text,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            plan.description?.takeIf { it.isNotEmpty() }?.let {
                Text(
                    it,
                    style = Tomo.type.body,
                    color = c.muted,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        val shape = RoundedCornerShape(Tomo.design.radius.card.dp)
        Row(Modifier.fillMaxWidth().clip(shape).background(c.card).border(1.dp, c.border, shape)) {
            Fact(Progresses.percentShort(plan.progress), "${plan.progress.completed} of ${plan.progress.total} read", accent = true)
            Fact(tree.size.toString(), "chapters")
            if (estimate != null && estimate.notes > 0) {
                Fact(
                    if (estimate.notesLeft == 0) "Done" else "~${PlanEstimate.formatDuration(estimate.leftMinutes)}",
                    if (estimate.notesLeft == 0) "all notes read" else "left to read"
                )
            }
        }
        if (estimate != null && estimate.notes > 0 && estimate.notesLeft > 0) {
            val noNote = plan.progress.total - estimate.notes
            Text(
                "Estimated from ${estimate.notesLeft} note${if (estimate.notesLeft == 1) "" else "s"} at your reading speed" +
                    if (estimate.notes < plan.progress.total) " · $noNote topics have no note" else "",
                Modifier.fillMaxWidth(),
                style = Tomo.type.caption,
                color = c.muted,
                textAlign = TextAlign.Center
            )
        }
        PaceBadge(plan.pace, detailed = true)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("CONTENTS", Modifier.weight(1f), style = Tomo.type.overline, color = c.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                if (playful) Chip("Path", false, onPath)
                Chip("Hide done", hideDone, onHideDone)
                Chip(if (anyExpanded) "Collapse" else "Expand", false, onExpandAll)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Fact(value: String, label: String, accent: Boolean = false) {
    val c = Tomo.colors
    Column(
        Modifier.weight(1f).padding(vertical = Space.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(value, color = if (accent) c.primary else c.text, fontSize = 18.sp, fontWeight = FontWeight.Black)
        Text(label, style = Tomo.type.caption, color = c.muted)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TocRow(
    node: TreeNode,
    depth: Int,
    chapter: Int?,
    expanded: Boolean,
    showPriority: Boolean,
    onToggle: (TreeNode) -> Unit,
    onTick: (TreeNode) -> Unit,
    onMenu: (TreeNode) -> Unit,
    onOpen: (TreeNode) -> Unit
) {
    val c = Tomo.colors
    val done = VisibleRows.isDone(node)
    val menuAction = listOf(
        CustomAccessibilityAction("Edit, move or delete") {
            onMenu(node)
            true
        }
    )

    if (chapter != null) {
        Column {
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
            Row(
                Modifier
                    .fillMaxWidth()
                    .combinedClickable(role = Role.Button, onLongClick = { onMenu(node) }) { onToggle(node) }
                    .semantics {
                        contentDescription =
                            "Chapter $chapter, ${node.name}, ${Progresses.percentLabel(
                                node.progress
                            )}. ${if (expanded) "Collapse" else "Expand"}"
                        customActions = menuAction
                    }
                    .padding(start = Space.lg, end = Space.lg, top = Space.lg, bottom = Space.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.md)
            ) {
                Text(
                    chapter.toString().padStart(2, '0'),
                    Modifier.width(44.dp),
                    style = Tomo.type.display.copy(fontSize = 28.sp, lineHeight = 32.sp),
                    color = if (done) c.primary else c.faint
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            node.name,
                            Modifier.weight(1f, fill = false),
                            style = Tomo.type.bookTitle,
                            color = if (done) c.muted else c.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (done) Icon("checkmark-circle", 16.dp, c.done, contentDescription = "finished")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                        val pct = ((node.progress.percent ?: 0.0) / 100).toFloat().coerceIn(0f, 1f)
                        Box(
                            Modifier.weight(
                                1f,
                                fill = false
                            ).widthIn(max = 140.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(c.track)
                        ) {
                            Box(Modifier.fillMaxWidth(pct).height(3.dp).background(c.primary))
                        }
                        Text("${node.progress.completed}/${node.progress.total}", style = Tomo.type.caption, color = c.muted)
                    }
                }
                Icon(if (expanded) "chevron-up" else "chevron-down", 18.dp, c.muted)
                MenuDots(node, onMenu, 32.dp, 40.dp)
            }
        }
        return
    }

    val indent = Space.lg + (maxOf(0, depth - 1) * 16).dp + if (depth > 0) 44.dp else 0.dp
    Row(
        Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(start = indent, end = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        when {
            node.checkable -> Box(
                Modifier
                    .size(34.dp, 40.dp)
                    .clickable(role = Role.Checkbox) { onTick(node) }
                    .semantics {
                        contentDescription = node.name
                        toggleableState = if (node.completed) ToggleableState.On else ToggleableState.Off
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(if (node.completed) "checkmark-circle" else "ellipse-outline", 22.dp, if (node.completed) c.done else c.faint)
            }

            node.leaf -> Box(Modifier.width(34.dp))

            else -> Box(
                Modifier.size(
                    34.dp,
                    40.dp
                ).clickable(role = Role.Button, onClickLabel = "${if (expanded) "Collapse" else "Expand"} ${node.name}") {
                    onToggle(node)
                },
                contentAlignment = Alignment.Center
            ) {
                Icon(if (expanded) "chevron-down" else "chevron-forward", 17.dp, c.muted)
            }
        }
        Column(
            Modifier
                .weight(1f)
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = if (node.hasNotes) "Open the note in reading mode" else "Open the topic",
                    onLongClickLabel = "Edit, move or delete",
                    onLongClick = { onMenu(node) }
                ) { if (node.leaf) onOpen(node) else onToggle(node) }
                .semantics { customActions = menuAction }
                .padding(vertical = Space.sm),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.xs), itemVerticalAlignment = Alignment.CenterVertically) {
                Text(
                    node.name,
                    color = if (done) c.muted else c.text,
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    fontWeight = if (node.type == ItemType.MODULE) FontWeight.Bold else FontWeight.Normal
                )
                if (showPriority) PriorityBadge(node.priority)
            }
            when {
                !node.leaf -> Text(
                    "${Progresses.percentLabel(node.progress)} · ${node.progress.completed}/${node.progress.total}",
                    style = Tomo.type.caption,
                    color = c.muted
                )

                node.type == ItemType.MODULE -> Text("Empty module", style = Tomo.type.caption, color = c.muted)
            }
        }
        if (node.hasNotes) Icon("book-outline", 15.dp, c.faint, contentDescription = "has a note")
        if (node.flashcards > 0) {
            Row(
                Modifier.padding(start = 6.dp).semantics(mergeDescendants = true) { contentDescription = "${node.flashcards} flashcards" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon("albums-outline", 13.dp, c.faint)
                Text(node.flashcards.toString(), color = c.muted, fontSize = 11.sp)
            }
        }
        MenuDots(node, onMenu, 34.dp, 44.dp)
    }
}

@Composable
private fun MenuDots(node: TreeNode, onMenu: (TreeNode) -> Unit, w: androidx.compose.ui.unit.Dp, h: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.size(w, h).clickable(role = Role.Button, onClickLabel = "Actions for ${node.name}") { onMenu(node) },
        contentAlignment = Alignment.Center
    ) {
        Icon("ellipsis-vertical", 16.dp, Tomo.colors.faint, contentDescription = "Actions for ${node.name}")
    }
}

/** "Continue" with the first unread topic, floating over the list. */
@Composable
private fun ContinueButton(resume: TreeNode, modifier: Modifier, onClick: () -> Unit) {
    val c = Tomo.colors
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier
            .padding(Space.lg)
            .fillMaxWidth()
            .pressScale(interaction, 0.98f)
            .shadow(6.dp, shape)
            .clip(shape)
            .background(c.primary)
            .clickable(interaction, null, role = Role.Button) { onClick() }
            .semantics(mergeDescendants = true) {
                contentDescription = "Continue with ${resume.name}"
                stateDescription = ""
            }
            .padding(vertical = 14.dp, horizontal = Space.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        Icon(if (resume.hasNotes) "book" else "play", 18.dp, c.primaryText)
        Column(Modifier.weight(1f)) {
            Text(
                "CONTINUE",
                color = c.primaryText.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
            Text(
                resume.name,
                color = c.primaryText,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon("arrow-forward", 18.dp, c.primaryText)
    }
}
