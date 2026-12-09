package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.ItemInput
import com.mylearn.tracker.data.repo.Items
import com.mylearn.tracker.data.repo.PlanInput
import com.mylearn.tracker.data.repo.Plans
import com.mylearn.tracker.data.repo.StaleError
import com.mylearn.tracker.data.repo.Structure
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.domain.PlanStatus
import com.mylearn.tracker.domain.PlanTag
import com.mylearn.tracker.domain.Priority
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.ui.components.ButtonKind
import com.mylearn.tracker.ui.components.Chip
import com.mylearn.tracker.ui.components.DatePickerSheet
import com.mylearn.tracker.ui.components.EmptyState
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.components.TextInput
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.components.dayLabel
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.nav.StackHeader
import com.mylearn.tracker.ui.nav.Tab
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import java.time.LocalDate
import kotlinx.coroutines.launch

/** A labelled form field: the label above, then the field and any hint. */
@Composable
private fun Field(label: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Text(label, color = Tomo.colors.muted, fontSize = 13.sp)
        content()
    }
}

@Composable
private fun Hint(text: String) = Text(text, color = Tomo.colors.muted, fontSize = 12.sp)

/** A form: a title bar, a scrolling body, and the main button pinned above the keyboard. */
@Composable
private fun FormPage(title: String, button: @Composable () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    val c = Tomo.colors
    Column(Modifier.fillMaxSize().imePadding()) {
        StackHeader(title)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.lg),
            content = body
        )
        Column(Modifier.fillMaxWidth().background(c.bg)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
            Box(Modifier.padding(start = Space.lg, end = Space.lg, top = Space.sm, bottom = Space.lg)) { button() }
        }
    }
}

private class ItemDraft(val name: String, val type: ItemType, val priority: Priority?, val description: String, val version: Int)

/**
 * Add or edit an item (item-form.tsx, the desktop's ItemFormDialog). [id] edits; otherwise [planId], [parentId]
 * (null: top level) and an optional [position].
 */
@Composable
fun ItemFormScreen(id: Long?, planId: Long?, parentId: Long?, parentName: String?, position: Int?) {
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    val editing = id != null
    var loaded by rememberSaveable { mutableStateOf(!editing) }
    var name by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(ItemType.TOPIC) }
    var priority by rememberSaveable { mutableStateOf<Priority?>(null) }
    var description by rememberSaveable { mutableStateOf("") }
    var version by rememberSaveable { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    if (editing && !loaded) {
        LaunchedEffect(id) {
            val item = runCatching { AppGraph.read { Items.get(it, id) } }.getOrElse {
                error = it.message
                return@LaunchedEffect
            }
            if (item == null) {
                error = "This item no longer exists."
                return@LaunchedEffect
            }
            name = item.name
            type = item.type
            priority = item.priority
            description = item.description.orEmpty()
            version = item.version
            loaded = true
        }
        Column(Modifier.fillMaxSize()) {
            StackHeader("Edit item")
            if (error != null) ErrorText(error, Modifier.padding(Space.lg)) else Loading()
        }
        return
    }

    val save: suspend () -> Unit = save@{
        busy = true
        error = null
        try {
            val input = ItemInput(name, type, description, priority)
            AppGraph.write {
                if (id != null) {
                    Structure.updateItem(it, id, input, version)
                } else {
                    Structure.createItem(it, planId ?: error("No plan to add to"), input, parentId, position)
                }
            }
            navigator.back()
        } catch (e: Exception) {
            if (e is StaleError) alerts.show("Changed meanwhile", e.message ?: "") else error = e.message ?: e.toString()
        } finally {
            busy = false
        }
    }

    FormPage(
        if (editing) "Edit item" else "New item",
        { TomoButton(if (editing) "Save" else "Add", save, Modifier.fillMaxWidth(), enabled = name.isNotBlank(), busy = busy) }
    ) {
        if (!editing && !parentName.isNullOrEmpty()) Text("Inside “$parentName”", color = Tomo.colors.muted, fontSize = 13.sp)
        Field("Name") {
            TextInput(
                name, { name = it }, "e.g. Dependency Injection", Modifier.fillMaxWidth(),
                label = "Name", filled = true, fontSize = 16.sp, maxLength = 300, autoFocus = !editing,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done)
            )
        }
        Field("Type") {
            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Chip("Topic", type == ItemType.TOPIC, { type = ItemType.TOPIC })
                Chip("Module", type == ItemType.MODULE, { type = ItemType.MODULE })
            }
            Hint(
                if (type == ItemType.TOPIC) {
                    "Something to learn. Without sub-items it gets a checkbox."
                } else {
                    "A container for topics; its progress comes from them."
                }
            )
        }
        Field("Priority") {
            FlowRow(
                Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
                verticalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                listOf(
                    null to "None",
                    Priority.MUST to "Must",
                    Priority.SHOULD to "Should",
                    Priority.NICE to "Nice"
                ).forEach { (p, label) ->
                    Chip(label, priority == p, { priority = p })
                }
            }
        }
        Field("Description (optional)") {
            TextInput(
                description, { description = it }, "", Modifier.fillMaxWidth(),
                label = "Description", filled = true, fontSize = 16.sp, maxLength = 4000, singleLine = false, minHeight = 96.dp
            )
        }
        ErrorText(error)
    }
}

/** A day [n] months from today, kept within the month (the 31st becomes the 30th, not the 1st after). */
private fun monthsFromNow(n: Long): String = Dates.formatDay(LocalDate.now().plusMonths(n))

/** New plan, or edit its name, description, finish date and subject (plan-form.tsx). */
@Composable
fun PlanFormScreen(id: Long?) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    val focus = LocalFocusManager.current
    val editing = id != null
    var loaded by rememberSaveable { mutableStateOf(!editing) }
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var targetDate by rememberSaveable { mutableStateOf("") }
    var tag by rememberSaveable { mutableStateOf<PlanTag?>(null) }
    var status by rememberSaveable { mutableStateOf(PlanStatus.ACTIVE) }
    var version by rememberSaveable { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    if (editing && !loaded) {
        LaunchedEffect(id) {
            val p = runCatching { AppGraph.read { Plans.get(it, id) } }.getOrElse {
                error = it.message
                return@LaunchedEffect
            }
            if (p == null) {
                error = "This plan no longer exists."
                return@LaunchedEffect
            }
            name = p.name
            description = p.description.orEmpty()
            targetDate = p.targetDate.orEmpty()
            tag = p.tag
            status = p.status
            version = p.version
            loaded = true
        }
        Column(Modifier.fillMaxSize()) {
            StackHeader("Edit plan")
            if (error != null) {
                Column(Modifier.padding(Space.lg), verticalArrangement = Arrangement.spacedBy(Space.lg)) {
                    ErrorText(error)
                    TomoButton("Go back", { navigator.back() }, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
                }
            } else {
                Loading()
            }
        }
        return
    }

    val save: suspend () -> Unit = {
        busy = true
        error = null
        try {
            val input = PlanInput(name, description, targetDate.trim().ifEmpty { null }, tag)
            if (id != null) {
                AppGraph.write { Structure.updatePlan(it, id, input, status, version) }
                navigator.back()
            } else {
                val newId = AppGraph.write { Structure.createPlan(it, input) }
                navigator.replace(Routes.plan(newId))
            }
        } catch (e: Exception) {
            if (e is StaleError) alerts.show("Changed meanwhile", e.message ?: "") else error = e.message ?: e.toString()
        } finally {
            busy = false
        }
    }

    FormPage(
        if (editing) "Edit plan" else "New plan",
        { TomoButton(if (editing) "Save" else "Create plan", save, Modifier.fillMaxWidth(), enabled = name.isNotBlank(), busy = busy) }
    ) {
        Field("Name") {
            TextInput(
                name, { name = it }, "e.g. Kubernetes", Modifier.fillMaxWidth(),
                label = "Plan name", filled = true, fontSize = 16.sp, maxLength = 200, autoFocus = !editing,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next)
            )
        }
        Field("Description (optional)") {
            TextInput(
                description, { description = it }, "", Modifier.fillMaxWidth(),
                label = "Description", filled = true, fontSize = 16.sp, maxLength = 4000, singleLine = false, minHeight = 80.dp
            )
        }
        Field("Finish by (optional)") {
            val shape = RoundedCornerShape(Tomo.design.radius.md.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(c.card)
                    .border(1.dp, c.border, shape)
                    .clickable(role = Role.Button) {
                        focus.clearFocus()
                        picking = true
                    }
                    .semantics {
                        contentDescription =
                            if (targetDate.isNotEmpty()) "Finish by ${dayLabel(targetDate)}. Change the date" else "Pick a finish date"
                    }
                    .padding(Space.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                Icon("calendar-outline", 18.dp, c.muted)
                Text(
                    if (targetDate.isNotEmpty()) dayLabel(targetDate) else "Pick a date",
                    Modifier.weight(1f),
                    color = if (targetDate.isNotEmpty()) c.text else c.faint,
                    fontSize = 16.sp
                )
                Icon("chevron-down", 16.dp, c.muted)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                listOf(1L, 3L, 6L).forEach { m ->
                    val day = monthsFromNow(m)
                    Chip("+$m month${if (m == 1L) "" else "s"}", targetDate == day, { targetDate = day })
                }
                Chip("No date", targetDate.isBlank(), { targetDate = "" })
            }
            Hint("With a date, the plan shows whether your pace will finish it on time.")
        }
        Field("Subject") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                Chip("Auto", tag == null, { tag = null })
                PlanTag.entries.forEach { t -> Chip(t.label, tag == t, { tag = t }) }
            }
            Hint("Auto guesses from the name")
        }
        ErrorText(error)
    }
    DatePickerSheet(picking, targetDate, { targetDate = it }, { picking = false }, min = Dates.today())
}

/** "Move to…": pick a new parent in the same plan; the item's own subtree isn't offered (move/[id].tsx). */
@Composable
fun MoveScreen(itemId: Long) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    var moving by remember { mutableStateOf(false) }
    val q = rememberQuery("move:$itemId") { db -> Items.get(db, itemId) to Structure.moveTargets(db, itemId) }
    val data = q.data
    Column(Modifier.fillMaxSize()) {
        StackHeader(data?.first?.let { "Move “${it.name}”" } ?: "Move")
        if (data == null) {
            if (q.error != null) ErrorText(q.error) else Loading()
            return@Column
        }
        if (data.first == null) {
            EmptyState("This item is gone", icon = "trash-outline")
            return@Column
        }
        val move = { parentId: Long? ->
            // a double tap would move it twice and go back two screens
            if (!moving) {
                moving = true
                scope.launch {
                    try {
                        AppGraph.write { Structure.moveItem(it, itemId, parentId) } // appended as the last child
                        navigator.back()
                    } catch (e: Exception) {
                        moving = false
                        alerts.show("Can’t move it there", e.message ?: e.toString())
                    }
                }
            }
        }
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Text("Choose its new parent. It goes to the end, with everything below it.", Modifier.padding(Space.lg), color = c.muted)
            }
            if (data.second.isEmpty()) {
                item { EmptyState("Nowhere else to move it", message = "This plan has no other items.", icon = "swap-horizontal-outline") }
            }
            items(data.second, key = { it.id ?: -1L }) { t ->
                Column {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) { move(t.id) }
                            .padding(start = Space.lg + (t.depth * 18).dp, end = Space.lg),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space.sm)
                    ) {
                        Icon(if (t.id == null) "home-outline" else "folder-outline", 18.dp, c.muted)
                        Text(
                            t.name,
                            color = c.text,
                            fontSize = 15.sp,
                            fontWeight = if (t.id ==
                                null
                            ) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Normal
                            }
                        )
                    }
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))
                }
            }
        }
    }
}

/** Deleting a whole plan needs its name typed, like the desktop: it deletes every topic and note in it. */
@Composable
fun PlanDeleteScreen(planId: Long) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    var typed by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val q = rememberQuery("plan-delete:$planId") { db -> listOf(Plans.get(db, planId)) }
    Column(Modifier.fillMaxSize().imePadding()) {
        StackHeader("Delete plan")
        val loaded = q.data
        if (loaded == null) {
            if (q.error != null) ErrorText(q.error) else Loading()
            return@Column
        }
        val plan = loaded.first()
        if (plan == null) {
            ErrorText("This plan no longer exists.", Modifier.padding(Space.lg))
            return@Column
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(Space.lg), verticalArrangement = Arrangement.spacedBy(Space.lg)) {
            Text(
                "This permanently deletes “${plan.name}” with all ${plan.progress.total} topics, their notes, flashcards and history, " +
                    "on this phone and, after the next sync, on your computer.",
                color = c.text,
                fontSize = 16.sp
            )
            Text("Archiving keeps everything but hides it. To delete, type the plan’s name:", color = c.muted)
            TextInput(
                typed,
                { typed = it },
                plan.name,
                Modifier.fillMaxWidth(),
                label = "Type the plan name to confirm",
                filled = true,
                fontSize = 16.sp,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false)
            )
            TomoButton(
                "Delete plan",
                {
                    busy = true
                    try {
                        AppGraph.write { Structure.deletePlan(it, plan.id) }
                        navigator.tab(Tab.PLANS)
                    } catch (e: Exception) {
                        busy = false
                        alerts.show("Couldn’t delete the plan", e.message ?: e.toString())
                    }
                },
                Modifier.fillMaxWidth(),
                kind = ButtonKind.DANGER,
                enabled = typed.trim() == plan.name,
                busy = busy
            )
        }
    }
}
