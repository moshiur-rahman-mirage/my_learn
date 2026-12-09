package com.mylearn.tracker.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.Extras
import com.mylearn.tracker.domain.Link
import com.mylearn.tracker.state.Pomodoro
import com.mylearn.tracker.ui.components.AlertButton
import com.mylearn.tracker.ui.components.Alerts
import com.mylearn.tracker.ui.components.Card
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.components.TextInput
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.launch

// The topic screen's tool cards (mobile/src/ui/itemTools.tsx).

private fun Alerts.fail(e: Exception) = show("Couldn’t save", e.message ?: e.toString())

@Composable
private fun CardTitle(icon: String, text: String, right: String? = null) {
    val c = Tomo.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        Icon(icon, 18.dp, c.primary)
        Text(text, Modifier.weight(1f), color = c.text, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        if (right != null) Text(right, color = c.muted, fontSize = 13.sp)
    }
}

private val LEVELS = listOf("Shaky", "Unsure", "OK", "Good", "Solid")

/** How well you know it, 1–5; a low rating on a finished topic brings its review forward. */
@Composable
fun ConfidenceCard(itemId: Long, level: Int?) {
    val c = Tomo.colors
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    Card {
        CardTitle("pulse", "How well do you know it?", level?.let { LEVELS[it - 1] })
        Row(Modifier.padding(top = Space.md).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            LEVELS.forEachIndexed { i, label ->
                val n = i + 1
                val on = level != null && n <= level
                Box(
                    Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(Tomo.design.radius.sm.dp))
                        .background(if (on) c.primary else c.track)
                        .selectable(level == n, role = Role.RadioButton) {
                            scope.launch {
                                try {
                                    val reviewOn = AppGraph.write { Extras.rateConfidence(it, itemId, if (n == level) null else n) }
                                    if (reviewOn != null) alerts.show("Review moved up", "It comes back for review tomorrow.")
                                } catch (e: Exception) {
                                    alerts.fail(e)
                                }
                            }
                        }
                        .semantics { contentDescription = "$n: $label" },
                    contentAlignment = Alignment.Center
                ) {
                    Text(n.toString(), color = if (on) c.primaryText else c.muted, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

/** Time spent: quick logging and a focus (Pomodoro) timer. */
@Composable
fun TimeCard(itemId: Long, itemName: String, minutes: Int) {
    val c = Tomo.colors
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val running by Pomodoro.running.collectAsStateWithLifecycle()
    // the last quick log on this screen, so a mistaken tap can be taken back
    var last by remember { mutableStateOf<Pair<Long, Int>?>(null) }
    val total = if (minutes < 60) "$minutes min" else "${minutes / 60} h ${if (minutes % 60 > 0) "${minutes % 60} min" else ""}".trim()
    val pill = RoundedCornerShape(999.dp)
    Card {
        CardTitle("time", "Time spent", if (minutes > 0) total else "none yet")
        Row(Modifier.padding(top = Space.md), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            listOf(15, 25, 50).forEach { m ->
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(pill)
                        .border(1.dp, c.border, pill)
                        .clickable(role = Role.Button, onClickLabel = "Log $m minutes") {
                            scope.launch {
                                try {
                                    last = AppGraph.write { Extras.logTime(it, itemId, m) } to m
                                } catch (e: Exception) {
                                    alerts.fail(e)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+$m′", color = c.text, fontWeight = FontWeight.Bold)
                }
            }
        }
        last?.let { (id, m) ->
            Row(
                Modifier
                    .padding(top = Space.md)
                    .heightIn(min = 36.dp)
                    .clickable(role = Role.Button, onClickLabel = "Undo: remove the $m minutes just logged") {
                        scope.launch {
                            try {
                                AppGraph.write { Extras.deleteTime(it, id) }
                                last = null
                            } catch (e: Exception) {
                                alerts.fail(e)
                            }
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon("arrow-undo-outline", 16.dp, c.primary)
                Text("Undo +$m′", color = c.primary, fontWeight = FontWeight.Bold)
            }
        }
        val r = running
        Row(
            Modifier
                .padding(top = Space.md)
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(Tomo.design.radius.md.dp))
                .background(if (r != null) c.track else c.chipOn)
                .clickable(enabled = r == null, role = Role.Button) { scope.launch { Pomodoro.start(itemId, itemName, 25) } },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.CenterHorizontally)
        ) {
            Icon("timer-outline", 20.dp, c.primary)
            Text(
                when {
                    r == null -> "Start a 25-minute focus session"
                    r.itemId == itemId -> "Focus timer running…"
                    else -> "Timer running on “${r.itemName}”"
                },
                color = c.primary,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

/** Tags as removable chips, an add field, and suggestions from tags already in use. */
@Composable
fun TagsCard(itemId: Long, tags: List<String>, known: List<String>) {
    val c = Tomo.colors
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    val pill = RoundedCornerShape(999.dp)
    fun save(next: List<String>) = scope.launch {
        try {
            AppGraph.write { Extras.setTags(it, itemId, next) }
            text = ""
        } catch (e: Exception) {
            alerts.fail(e)
        }
    }
    val lower = tags.map { it.lowercase() }.toSet()
    val typed = text.trim().lowercase().removePrefix("#")
    val suggestions = known.filter { it.lowercase() !in lower && (text.isEmpty() || it.lowercase().startsWith(typed)) }.take(6)
    Card {
        CardTitle("pricetags", "Tags")
        if (tags.isNotEmpty()) {
            FlowRow(
                Modifier.padding(top = Space.md),
                horizontalArrangement = Arrangement.spacedBy(Space.xs),
                verticalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                tags.forEach { t ->
                    Row(
                        Modifier
                            .clip(pill)
                            .background(c.chipOn)
                            .clickable(role = Role.Button, onClickLabel = "Remove tag $t") { save(tags - t) }
                            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("#$t", color = c.primary, fontWeight = FontWeight.Bold)
                        Icon("close", 14.dp, c.primary)
                    }
                }
            }
        }
        TextInput(
            text,
            { text = it },
            "Add a tag, e.g. interview",
            Modifier.padding(top = Space.md).fillMaxWidth(),
            label = "Add a tag",
            pill = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done
            ),
            onSubmit = { if (text.isNotBlank()) save(tags + text) }
        )
        if (suggestions.isNotEmpty()) {
            FlowRow(
                Modifier.padding(top = Space.md),
                horizontalArrangement = Arrangement.spacedBy(Space.xs),
                verticalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                suggestions.forEach { s ->
                    Text(
                        "+ $s",
                        Modifier
                            .clip(pill)
                            .border(1.dp, c.border, pill)
                            .clickable(role = Role.Button, onClickLabel = "Add tag $s") { save(tags + s) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        color = c.muted
                    )
                }
            }
        }
    }
}

/** Web links: open, add, long-press to delete. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LinksCard(itemId: Long, links: List<Link>) {
    val c = Tomo.colors
    val alerts = LocalAlerts.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    fun add() = scope.launch {
        try {
            AppGraph.write { Extras.addLink(it, itemId, url, title) }
            url = ""
            title = ""
        } catch (e: Exception) {
            alerts.fail(e)
        }
    }
    fun remove(l: Link) = alerts.show(
        "Remove link?",
        l.title?.takeIf { it.isNotEmpty() } ?: l.url,
        listOf(
            AlertButton("Cancel", cancel = true),
            AlertButton("Remove", destructive = true) {
                scope.launch {
                    try {
                        AppGraph.write { Extras.deleteLink(it, l.id) }
                    } catch (e: Exception) {
                        alerts.fail(e)
                    }
                }
            }
        )
    )
    Card {
        CardTitle("link", "Links", if (links.isNotEmpty()) links.size.toString() else null)
        links.forEach { l ->
            Row(
                Modifier
                    .padding(top = Space.sm)
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .combinedClickable(
                        role = Role.Button,
                        onLongClickLabel = "Remove",
                        onLongClick = { remove(l) }
                    ) { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(l.url))) } },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                Icon("open-outline", 16.dp, c.link)
                Text(
                    l.title?.takeIf {
                        it.isNotEmpty()
                    } ?: l.url,
                    Modifier.weight(1f),
                    color = c.link,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        TextInput(
            url,
            { url = it },
            "https://…",
            Modifier.padding(top = Space.md).fillMaxWidth(),
            label = "Link address",
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri)
        )
        if (url.isNotBlank()) {
            Row(Modifier.padding(top = Space.md), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                TextInput(title, { title = it }, "Title (optional)", Modifier.weight(1f), label = "Link title")
                Box(
                    Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(Tomo.design.radius.md.dp))
                        .background(c.primary)
                        .clickable(role = Role.Button, onClickLabel = "Add link") { add() }
                        .padding(horizontal = Space.lg),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Add", color = c.primaryText, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
