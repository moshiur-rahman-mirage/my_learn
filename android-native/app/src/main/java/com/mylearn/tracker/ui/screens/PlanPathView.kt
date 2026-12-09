package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.domain.BadgeTier
import com.mylearn.tracker.domain.PlanPath
import com.mylearn.tracker.domain.TreeNode
import com.mylearn.tracker.domain.VisibleRows
import com.mylearn.tracker.domain.Xp
import com.mylearn.tracker.ui.components.Chip
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.pressScale
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import com.mylearn.tracker.ui.theme.hex
import kotlin.math.max

private val GOLD = hex(BadgeTier.GOLD.color)
private const val STEP = 104f
private const val TOP = 70f
private const val BASE_R = 28f

private fun starText(s: Int) = "★".repeat(s) + "☆".repeat(3 - s)

/**
 * Playful's view of a plan (mobile/src/ui/PlanPath.tsx): every top-level module is a level on a winding path, with
 * stars for progress and a "now" marker on the first unfinished one. Nothing is locked; ticks go through [onTick].
 */
@Composable
fun PlanPathView(
    tree: List<TreeNode>,
    title: String,
    progress: String,
    onList: () -> Unit,
    onTick: (TreeNode) -> Unit,
    onOpen: (TreeNode) -> Unit,
    bottomPad: Dp
) {
    val c = Tomo.colors
    val d = Tomo.design
    val head = Tomo.type.display.fontFamily
    var selId by rememberSaveable { mutableStateOf<Long?>(null) }
    val levels = tree
    val cur = remember(levels) { PlanPath.currentLevelIndex(levels) }
    val stars = levels.sumOf { PlanPath.starsOf(it) }
    val bw = max(2f, d.borderWidth).dp

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = Space.lg, vertical = Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Text(
                title,
                fontFamily = head,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                color = c.text,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    buildAnnotatedString {
                        append("$progress · ")
                        withStyle(SpanStyle(color = GOLD, fontWeight = FontWeight.ExtraBold)) { append("★ $stars/${levels.size * 3}") }
                    },
                    Modifier.weight(1f),
                    style = Tomo.type.caption,
                    color = c.muted
                )
                Chip("List", false, onList)
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val density = LocalDensity.current
            val w = maxWidth.value
            val viewH = maxHeight.value
            val pts =
                remember(levels.size, w) { PlanPath.pathPoints(levels.size, w.toDouble(), STEP.toDouble(), TOP.toDouble(), reverse = true) }
            val h = TOP + max(0, levels.size - 1) * STEP + 120
            val scroll = rememberScrollState()
            // open on the current level (a bit below the middle, so what's next shows above it); all done: the top
            LaunchedEffect(cur, levels.size, w) {
                val y = if (cur >= levels.size) 0f else max(0f, pts[cur].y.toFloat() - viewH * 0.6f)
                scroll.scrollTo(with(density) { y.dp.roundToPx() })
            }
            Box(Modifier.fillMaxWidth().verticalScroll(scroll).padding(bottom = bottomPad)) {
                Box(Modifier.fillMaxWidth().height(h.dp)) {
                    Canvas(Modifier.fillMaxSize()) {
                        val px = density.density
                        for (i in 0 until pts.size - 1) {
                            val a = pts[i]
                            val b = pts[i + 1]
                            val m = (a.y + b.y) / 2
                            val path = Path().apply {
                                moveTo(a.x.toFloat() * px, a.y.toFloat() * px)
                                cubicTo(
                                    a.x.toFloat() * px,
                                    m.toFloat() * px,
                                    b.x.toFloat() * px,
                                    m.toFloat() * px,
                                    b.x.toFloat() * px,
                                    b.y.toFloat() * px
                                )
                            }
                            val cleared = i < cur
                            drawPath(path, c.track, style = Stroke(22 * px, cap = StrokeCap.Round))
                            drawPath(
                                path,
                                if (cleared) c.primary else c.faint,
                                style = Stroke(
                                    5 * px,
                                    cap = StrokeCap.Round,
                                    pathEffect = if (cleared) {
                                        null
                                    } else {
                                        PathEffect.dashPathEffect(floatArrayOf(2 * px, 10 * px))
                                    }
                                )
                            )
                        }
                        levels.forEachIndexed { i, n ->
                            val r = ((if (i == cur) BASE_R + 5 else BASE_R) + 8) * px
                            val center = Offset(pts[i].x.toFloat() * px, pts[i].y.toFloat() * px)
                            drawCircle(c.track, r, center, style = Stroke(5 * px))
                            val p = if (n.progress.total > 0) n.progress.completed.toFloat() / n.progress.total else 0f
                            if (p > 0) {
                                drawArc(
                                    if (p >= 1) GOLD else c.primary,
                                    -90f,
                                    360f * max(p, 0.02f),
                                    false,
                                    Offset(center.x - r, center.y - r),
                                    androidx.compose.ui.geometry.Size(r * 2, r * 2),
                                    style = Stroke(5 * px, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }
                    levels.forEachIndexed { i, n ->
                        val x = pts[i].x.toFloat()
                        val y = pts[i].y.toFloat()
                        val isCur = i == cur
                        val r = if (isCur) BASE_R + 5 else BASE_R
                        val done = n.progress.total > 0 && VisibleRows.isDone(n)
                        val last = i == levels.size - 1
                        val st = PlanPath.starsOf(n)
                        val lab = PlanPath.levelLabel(n.name, i)
                        val right = x <= w / 2
                        val fg = if (done) {
                            Color(0xff2a1f00)
                        } else if (isCur) {
                            c.primaryText
                        } else {
                            c.text
                        }
                        // the node's offset shadow
                        Box(Modifier.offset((x - r + 3).dp, (y - r + 3).dp).size((r * 2).dp).background(c.border, CircleShape))
                        val interaction = remember { MutableInteractionSource() }
                        Box(
                            Modifier
                                .offset((x - r).dp, (y - r).dp)
                                .size((r * 2).dp)
                                .pressScale(interaction, 0.95f)
                                .clip(CircleShape)
                                .background(
                                    if (done) {
                                        GOLD
                                    } else if (isCur) {
                                        c.primary
                                    } else {
                                        c.card
                                    }
                                )
                                .border(bw, c.border, CircleShape)
                                .clickable(interaction, null, role = Role.Button) { selId = n.id }
                                .semantics {
                                    contentDescription =
                                        "Level ${lab.num}, ${lab.title}, ${n.progress.completed} of ${n.progress.total} topics, " +
                                        "$st of 3 stars" + if (isCur) ", current level" else ""
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                last && !done -> Icon("trophy", 22.dp, fg)
                                done -> Icon("checkmark", 26.dp, fg)
                                else -> Text(lab.num.toString(), fontFamily = head, fontSize = if (isCur) 24.sp else 19.sp, color = fg)
                            }
                        }
                        val labelLeft = if (right) x + r + 18 else 12f
                        val labelWidth = if (right) max(80f, w - 12 - (x + r + 18)) else max(80f, x - r - 18 - 12)
                        Column(
                            Modifier.offset(labelLeft.dp, (y - 24).dp).width(labelWidth.dp),
                            horizontalAlignment = if (right) Alignment.Start else Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            if (isCur) Text("NOW", color = c.primary, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                            Text(
                                lab.title,
                                fontFamily = head,
                                fontSize = 15.sp,
                                lineHeight = 19.sp,
                                color = c.text,
                                textAlign = if (right) TextAlign.Start else TextAlign.End,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                buildAnnotatedString {
                                    append("${n.progress.completed}/${n.progress.total} · ")
                                    withStyle(SpanStyle(color = GOLD)) { append(starText(st)) }
                                },
                                style = Tomo.type.caption,
                                color = c.muted
                            )
                        }
                    }
                }
            }
        }
    }
    val sel = selId?.let { id -> levels.firstOrNull { it.id == id } }
    if (sel != null) LevelSheet(sel, levels.indexOf(sel), { selId = null }, onTick, onOpen)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LevelSheet(level: TreeNode, index: Int, onClose: () -> Unit, onTick: (TreeNode) -> Unit, onOpen: (TreeNode) -> Unit) {
    val c = Tomo.colors
    val d = Tomo.design
    val head = Tomo.type.display.fontFamily
    val bw = max(2f, d.borderWidth).dp
    val stages = PlanPath.stagesOf(level)
    val topics = stages.flatMap { it.topics }
    val total = topics.size
    val completed = topics.count { it.completed }
    val next = topics.firstOrNull { !it.completed }
    val label = PlanPath.levelLabel(level.name, index)
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = d.radius.lg.dp, topEnd = d.radius.lg.dp),
        containerColor = c.bg,
        dragHandle = null
    ) {
        Column(Modifier.padding(horizontal = Space.lg).padding(top = Space.lg), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "LEVEL ${label.num}",
                    Modifier.weight(1f),
                    color = c.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                Box(Modifier.clickable(role = Role.Button, onClickLabel = "Close", onClick = onClose)) {
                    Icon("close", 24.dp, c.text, contentDescription = "Close")
                }
            }
            Text(label.title, fontFamily = head, fontSize = 22.sp, lineHeight = 28.sp, color = c.text)
            Row(
                Modifier.padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.md)
            ) {
                Text(starText(PlanPath.starsOf(level)), color = GOLD, fontSize = 18.sp, letterSpacing = 2.sp)
                Box(
                    Modifier.weight(
                        1f
                    ).height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.track).border(1.dp, c.border, RoundedCornerShape(4.dp))
                ) {
                    Box(Modifier.fillMaxWidth(if (total > 0) completed.toFloat() / total else 0f).height(8.dp).background(GOLD))
                }
                Text("$completed/$total · ${completed * Xp.TOPIC}/${total * Xp.TOPIC} XP", style = Tomo.type.caption, color = c.muted)
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = Space.lg, end = Space.lg, top = Space.lg, bottom = Space.xl * 2),
            verticalArrangement = Arrangement.spacedBy(Space.lg)
        ) {
            if (stages.isEmpty()) item { Text("No topics in this level yet.", style = Tomo.type.body, color = c.muted) }
            items(stages, key = { it.id }) { s ->
                val shape = RoundedCornerShape(d.radius.card.dp)
                Column(Modifier.fillMaxWidth().clip(shape).border(bw, c.border, shape).background(c.card)) {
                    Row(Modifier.fillMaxWidth().background(c.chipOn).padding(horizontal = Space.md, vertical = Space.sm)) {
                        Text(
                            s.name,
                            Modifier.weight(1f),
                            fontFamily = head,
                            fontSize = 14.sp,
                            color = c.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("${s.topics.count { it.completed }}/${s.topics.size}", style = Tomo.type.caption, color = c.muted)
                    }
                    s.topics.forEach { t ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = Space.sm, end = Space.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .clickable(role = Role.Checkbox) { onTick(t) }
                                    .semantics {
                                        contentDescription = t.name
                                        toggleableState = if (t.completed) ToggleableState.On else ToggleableState.Off
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (t.completed) "checkmark-circle" else "ellipse-outline",
                                    26.dp,
                                    if (t.completed) {
                                        GOLD
                                    } else if (next?.id == t.id) {
                                        c.primary
                                    } else {
                                        c.faint
                                    }
                                )
                            }
                            Text(
                                t.name,
                                Modifier.weight(1f).clickable(role = Role.Button) { onOpen(t) }.padding(vertical = Space.sm),
                                color = if (t.completed) c.faint else c.text,
                                fontSize = 15.sp,
                                textDecoration = if (t.completed) TextDecoration.LineThrough else null
                            )
                            if (next?.id ==
                                t.id
                            ) {
                                Text("NEXT", color = c.primary, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
