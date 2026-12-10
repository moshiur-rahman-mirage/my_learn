package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.Extras
import com.mylearn.tracker.data.repo.ItemDetail
import com.mylearn.tracker.data.repo.Items
import com.mylearn.tracker.data.repo.Notes
import com.mylearn.tracker.data.repo.QuizSummary
import com.mylearn.tracker.data.repo.Quizzes
import com.mylearn.tracker.data.repo.RuleError
import com.mylearn.tracker.domain.ItemType
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.ui.components.ActionSheet
import com.mylearn.tracker.ui.components.ButtonKind
import com.mylearn.tracker.ui.components.Card
import com.mylearn.tracker.ui.components.EmptyState
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.components.Note
import com.mylearn.tracker.ui.components.PlanCover
import com.mylearn.tracker.ui.components.PriorityBadge
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.nav.HeaderIconButton
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.nav.StackHeader
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.launch

private class ItemData(val detail: ItemDetail?, val known: List<String>, val quiz: QuizSummary?)

private fun minutesLabel(m: Int): String = when {
    m < 60 -> "$m min"
    m % 60 > 0 -> "${m / 60} h ${m % 60} min"
    else -> "${m / 60} h"
}

/** One topic or module: where it sits, its note, ticking, confidence, time, tags, links and backlinks (app/item/[id].tsx). */
@Composable
fun ItemScreen(itemId: Long) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    val q =
        rememberQuery("item:$itemId") { db ->
            ItemData(ItemDetail.load(db, itemId), Extras.allTags(db).map { it.name }, Quizzes.summary(db, itemId))
        }
    val data = q.data?.detail

    Column(Modifier.fillMaxSize()) {
        StackHeader(if (data?.item?.type == ItemType.MODULE) "Module" else "Topic") {
            if (data != null) HeaderIconButton("ellipsis-vertical", "Item actions") { menu = true }
        }
        val loaded = q.data
        if (loaded == null) {
            if (q.error != null) ErrorText(q.error) else Loading()
            return@Column
        }
        if (data == null) {
            EmptyState("This topic is gone", message = "It was deleted, maybe on your computer.", icon = "trash-outline")
            return@Column
        }
        val item = data.item
        val hasNote = !data.note.content.isNullOrEmpty()
        val read = { navigator.go(Routes.read(item.id)) }
        val openWiki: (String) -> Unit = { target ->
            scope.launch {
                val found = AppGraph.read { Notes.resolveLink(it, item.planId, target) }
                if (found != null) {
                    navigator.go(Routes.item(found))
                } else {
                    alerts.show("No such topic", "There’s no item named “$target” in this plan.")
                }
            }
        }
        val meta = buildList {
            if (data.minutes > 0) add("${minutesLabel(data.minutes)} spent")
            if (data.flashcards > 0) add("${data.flashcards} flashcard${if (data.flashcards == 1) "" else "s"}")
            data.reviewDueOn?.let { add("review on $it") }
            data.confidence?.takeIf { it > 0 }?.let { add("confidence $it/5") }
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.lg)
        ) {
            Card {
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                        PlanCover(data.planName, 40.dp, 54.dp)
                        Text(
                            (listOf(data.planName) + data.path).joinToString(" › "),
                            Modifier.weight(1f),
                            color = c.muted,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), itemVerticalAlignment = Alignment.CenterVertically) {
                        SelectionContainer { Text(item.name, color = c.text, fontSize = 24.sp, fontFamily = Tomo.type.display.fontFamily) }
                        PriorityBadge(item.priority)
                    }
                    if (meta.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Space.xs),
                            verticalArrangement = Arrangement.spacedBy(Space.xs)
                        ) {
                            meta.forEach { m ->
                                Text(
                                    m,
                                    Modifier.clip(
                                        RoundedCornerShape(999.dp)
                                    ).background(c.chipOn).padding(horizontal = 10.dp, vertical = 3.dp),
                                    color = c.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (hasNote) TomoButton("Read the note", { read() }, Modifier.fillMaxWidth().padding(top = Space.xs), icon = "book")
                    loaded.quiz?.let { quiz ->
                        TomoButton(
                            "Memory test · ${quiz.questions} questions" + (quiz.last?.let { " · last ${it.correct}/${it.total}" } ?: ""),
                            { navigator.go(Routes.quiz(item.id)) },
                            Modifier.fillMaxWidth().padding(top = Space.xs),
                            kind = ButtonKind.SECONDARY,
                            icon = "help-circle-outline"
                        )
                    }
                }
            }

            if (data.checkable) {
                TomoButton(
                    if (item.completed) "Done ✓  (tap to undo)" else "Mark as done",
                    {
                        try {
                            AppGraph.write { Items.setCompletion(it, item.id, !item.completed) }
                        } catch (e: Exception) {
                            alerts.show("Can’t tick this", if (e is RuleError) e.message ?: "" else e.toString())
                        }
                    },
                    Modifier.fillMaxWidth(),
                    kind = if (item.completed || hasNote) ButtonKind.SECONDARY else ButtonKind.PRIMARY,
                    icon = if (item.completed) "checkmark-circle" else "checkmark-circle-outline"
                )
            } else if (data.childCount > 0) {
                Text(
                    "Progress comes from its ${data.childCount} sub-item${if (data.childCount == 1) "" else "s"}.",
                    color = c.muted,
                    fontSize = 13.sp
                )
            }

            item.description?.takeIf { it.isNotEmpty() }?.let { SelectionContainer { Text(it, color = c.text, fontSize = 15.sp) } }

            Card {
                Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Notes", Modifier.weight(1f), color = c.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        if (hasNote) TextAction("book-outline", "Read", "Read the note full screen", Modifier.padding(end = Space.md), read)
                        TextAction("create-outline", if (hasNote) "Edit" else "Write", null) { navigator.go(Routes.note(item.id)) }
                    }
                    val format = data.note.format
                    if (hasNote && format != null) {
                        Note(data.note.content.orEmpty(), format, data.planNames, onWikiLink = openWiki, onTap = read)
                    } else {
                        Text("No notes yet. Write what you learned, as Markdown. “Q: … / A: …” lines become flashcards.", color = c.muted)
                    }
                }
            }

            if (data.checkable) ConfidenceCard(item.id, data.confidence)
            TimeCard(item.id, item.name, data.minutes)
            TagsCard(item.id, data.tags, q.data?.known.orEmpty())
            LinksCard(item.id, data.links)

            if (data.backlinks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Text("Linked from", color = c.muted, fontSize = 13.sp)
                    data.backlinks.forEach { b ->
                        Text(
                            b.name,
                            Modifier.heightIn(min = 36.dp).clickable(role = Role.Button) {
                                navigator.go(Routes.item(b.itemId))
                            }.padding(vertical = 8.dp),
                            color = c.link
                        )
                    }
                }
            }
        }
        ActionSheet(
            menu,
            itemActions(ActionTarget(item.id, item.name, item.planId, item.parentId), navigator, alerts, scope, onDeleted = {
                navigator.back()
            }),
            { menu = false },
            item.name
        )
    }
}

@Composable
private fun TextAction(icon: String, label: String, description: String?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = Tomo.colors
    Row(
        modifier.heightIn(min = 36.dp).clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, 18.dp, c.primary)
        Text(label, color = c.primary, fontWeight = FontWeight.SemiBold)
    }
}
