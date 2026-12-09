package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.data.repo.PlanOrder
import com.mylearn.tracker.data.repo.Plans
import com.mylearn.tracker.domain.Plan
import com.mylearn.tracker.domain.PlanStatus
import com.mylearn.tracker.domain.RegionStat
import com.mylearn.tracker.domain.Regions
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.ui.components.EmptyState
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.homes.HardBlock
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.theme.Fonts
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import com.mylearn.tracker.ui.theme.hex
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Every plan (archived too) grouped into regions of knowledge (mobile/src/app/knowledge-map.tsx). */
@Composable
fun KnowledgeMapScreen() {
    val q = rememberQuery("knowledge-map") { db -> Plans.list(db, status = null, order = PlanOrder.STUDIED) }
    val data = q.data
    if (data == null) {
        if (q.error != null) ErrorText(q.error) else Loading()
        return
    }
    if (data.isEmpty()) {
        EmptyState(
            "Nothing to map yet",
            message = "Add or sync some plans and they will appear here, grouped by subject.",
            icon = "git-network-outline"
        )
        return
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = Space.lg, end = Space.lg, top = Space.lg, bottom = Space.xl * 2)
    ) {
        KnowledgeMap(data)
    }
}

private const val MAP_W = 390f
private const val MAP_H = 480f

private fun statusWord(p: Plan): String = when {
    p.status == PlanStatus.ARCHIVED -> "Paused"
    p.progress.total > 0 && p.progress.completed >= p.progress.total -> "Done"
    p.progress.completed > 0 -> "In progress"
    else -> "Not started"
}

/** Constellation of regions (one bubble each) with the selected region's plans listed below (ui/KnowledgeMap.tsx). */
@Composable
fun KnowledgeMap(plans: List<Plan>) {
    val c = Tomo.colors
    val d = Tomo.design
    val navigator = LocalNavigator.current
    val stats = remember(plans) { Regions.regionStats(plans) }
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    // the region furthest along is shown until one is picked (first one wins a tie, as reduce with '>')
    val best = remember(stats) { stats.fold<RegionStat, RegionStat?>(null) { b, s -> if (b == null || s.pct > b.pct) s else b } }
    val selected = stats.firstOrNull { it.def.id.name == picked } ?: best
    val done = stats.sumOf { it.done }
    val total = stats.sumOf { it.topics }
    val bw = max(2f, d.borderWidth).dp

    Column(verticalArrangement = Arrangement.spacedBy(Space.lg)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Your knowledge map", fontFamily = Fonts.head(d.headFont), fontSize = 26.sp, color = c.text)
            Text(
                "${stats.size} regions, ${plans.size} plans · $done of $total topics",
                style = Tomo.type.caption,
                color = c.muted
            )
        }

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val mapW = maxWidth
            val sx = mapW.value / MAP_W
            val measurer = rememberTextMeasurer()
            val byId = remember(stats) { stats.associateBy { it.def.id } }
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(mapW * (MAP_H / MAP_W))
                    .clearAndSetSemantics { }
            ) {
                // draw in the map's 390 x 480 units, as the SVG viewBox does
                val k = size.width / MAP_W
                fun p(x: Int, y: Int) = Offset(x * k, y * k)
                val dotted = PathEffect.dashPathEffect(floatArrayOf(2 * k, 5 * k))
                for ((a, b) in Regions.REGION_LINKS) {
                    val from = byId[a] ?: continue
                    val to = byId[b] ?: continue
                    drawLine(c.faint, p(from.def.x, from.def.y), p(to.def.x, to.def.y), 1.5f * k, StrokeCap.Round, dotted)
                }
                for (s in stats) {
                    val r = Regions.bubbleRadius(s.topics.toDouble()).toFloat()
                    val center = p(s.def.x, s.def.y)
                    val color = hex(s.def.color)
                    if (selected?.def?.id == s.def.id) {
                        drawCircle(
                            color,
                            (r + 9) * k,
                            center,
                            style = Stroke(2 * k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5 * k, 5 * k)))
                        )
                    }
                    drawCircle(c.card, r * k, center)
                    drawCircle(c.track, r * k, center, style = Stroke(6 * k))
                    val ringR = (r - 3) * k
                    val sweep = (360.0 * min(1.0, s.pct)).toFloat()
                    if (sweep > 0f) {
                        drawArc(
                            color,
                            -90f,
                            sweep,
                            false,
                            Offset(center.x - ringR, center.y - ringR),
                            androidx.compose.ui.geometry.Size(ringR * 2, ringR * 2),
                            style = Stroke(6 * k, cap = StrokeCap.Round)
                        )
                    }
                    fun label(text: String, size: Float, fill: androidx.compose.ui.graphics.Color, baselineY: Float) {
                        val layout = measurer.measure(
                            text,
                            TextStyle(
                                fontSize = (size * k).toSp(),
                                fontWeight = FontWeight.Bold,
                                color = fill,
                                textAlign = TextAlign.Center
                            )
                        )
                        drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, baselineY * k - layout.firstBaseline))
                    }
                    label("${(s.pct * 100).roundToInt()}%", 14f, c.text, s.def.y + 5f)
                    label(s.def.short, 12f, c.muted, s.def.y + r + 20f)
                }
            }
            // tap targets over each bubble, at least 44dp
            for (s in stats) {
                val r = Regions.bubbleRadius(s.topics.toDouble()).toFloat() + 9
                val tapSize = max(44f, r * 2 * sx)
                val isSel = selected?.def?.id == s.def.id
                Box(
                    Modifier
                        .offset((s.def.x * sx - tapSize / 2).dp, (s.def.y * sx - tapSize / 2).dp)
                        .size(tapSize.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { picked = s.def.id.name }
                        .semantics {
                            contentDescription = "${s.def.name}, ${s.done} of ${s.topics} topics done"
                            this.selected = isSel
                        }
                )
            }
        }

        if (selected != null) {
            val region = hex(selected.def.color)
            HardBlock(color = c.border, radius = d.radius.card.dp, border = bw, bg = c.card) {
                Column(Modifier.padding(Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                        Box(Modifier.size(14.dp).clip(CircleShape).background(region).border(2.dp, c.border, CircleShape))
                        Text(
                            selected.def.name,
                            Modifier.weight(1f),
                            fontFamily = Fonts.head(d.headFont),
                            fontSize = 18.sp,
                            color = c.text
                        )
                        Text("${selected.done} / ${selected.topics}", style = Tomo.type.caption, color = c.muted)
                    }
                    for (p in selected.plans) {
                        val pct = if (p.progress.total > 0) min(1f, p.progress.completed.toFloat() / p.progress.total) else 0f
                        val name = Regions.prettyPlanName(p.name)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clickable(role = Role.Button) { navigator.go(Routes.plan(p.id)) }
                                .semantics(mergeDescendants = true) {
                                    contentDescription = "$name, ${p.progress.completed} of ${p.progress.total} topics, ${statusWord(p)}"
                                }
                                .padding(vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                                Text(
                                    name,
                                    Modifier.weight(1f).alignByBaseline(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = c.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${p.progress.completed} / ${p.progress.total}",
                                    Modifier.alignByBaseline(),
                                    style = Tomo.type.caption,
                                    color = c.muted
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(c.track)
                                ) {
                                    Box(Modifier.fillMaxWidth(pct).height(4.dp).background(region))
                                }
                                Text(
                                    statusWord(p),
                                    Modifier.widthIn(min = 68.dp),
                                    style = Tomo.type.caption,
                                    color = c.muted,
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
