package com.mylearn.tracker.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.Cards
import com.mylearn.tracker.data.repo.DueCard
import com.mylearn.tracker.data.repo.FlashcardPlan
import com.mylearn.tracker.domain.NoteFormat
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.ui.components.ActionSheet
import com.mylearn.tracker.ui.components.AlertButton
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.components.Note
import com.mylearn.tracker.ui.components.SheetAction
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.nav.Tab
import com.mylearn.tracker.ui.theme.Fonts
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import java.text.NumberFormat
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** "Java · 5 due · 20 new": what a plan has waiting. */
private fun chipLabel(plan: FlashcardPlan): String {
    val parts = mutableListOf(plan.name)
    if (plan.due > 0) parts += "${plan.due} due"
    if (plan.fresh > 0) parts += "${plan.fresh} new"
    return parts.joinToString(" · ")
}

/** What's still waiting in the plan after a finished batch. */
private fun batchLeftText(plan: FlashcardPlan?): String {
    if (plan == null || plan.due + plan.fresh == 0) return "Nothing left in this plan for today."
    return listOf(if (plan.due > 0) "${plan.due} due" else "", if (plan.fresh > 0) "${plan.fresh} new" else "")
        .filter { it.isNotEmpty() }
        .joinToString(" and ") + " still waiting."
}

/** A question is plain text, but `like this` marks code: shown in a code font without the backticks. */
private fun withCode(text: String): AnnotatedString = buildAnnotatedString {
    val parts = text.split("`")
    // an odd number of backticks means a stray one: leave the text as it is
    if (parts.size % 2 == 0) {
        append(text)
        return@buildAnnotatedString
    }
    parts.forEachIndexed { i, part ->
        if (i % 2 == 1) {
            withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0x1F808080))) { append(part) }
        } else {
            append(part)
        }
    }
}

/** How far a card must be dragged (dp) to count as an answer. */
private const val SWIPE = 110f

/** One loaded batch: the cards of [planId], in study order. */
private class Batch(val planId: Long, val cards: List<DueCard>)

/**
 * Flashcard study (mobile/src/app/(tabs)/cards.tsx): a batch from one active plan, one card at a time: cards due again
 * first, then new ones. Tap to flip; once the answer shows, swipe right for "Got it" or left for "Again" (or use the
 * buttons). The batch loads once into a local queue, so answering is instant: the write happens in the background.
 */
@Composable
fun CardsScreen() {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val plansQ = rememberQuery("flashcard-plans") { db -> Cards.plans(db) }
    val plans = plansQ.data

    // the first plan (most due cards) is picked once and then kept: counts change as you answer, and the plan you're
    // studying mustn't switch under you or vanish once its last card is done
    var selectedChoice by rememberSaveable { mutableStateOf<Long?>(null) }
    if (selectedChoice == null && !plans.isNullOrEmpty()) selectedChoice = plans.first().id
    var queuePlanId by remember { mutableStateOf<Long?>(null) }
    val selectedPlanId = selectedChoice?.takeIf { ch -> ch == queuePlanId || plans?.any { it.id == ch } == true }
        ?: plans?.firstOrNull()?.id

    // not live: answering writes to the database, and the batch must not reload under you
    var batchNonce by remember { mutableIntStateOf(0) }
    var batch by remember { mutableStateOf<Batch?>(null) }
    var cardsError by remember { mutableStateOf<String?>(null) }
    var queue by remember { mutableStateOf<List<DueCard>?>(null) }
    var shown by remember { mutableStateOf(false) }
    var deckOpen by remember { mutableStateOf(false) }
    var doneCount by remember { mutableIntStateOf(0) }
    var rememberedCount by remember { mutableIntStateOf(0) }
    var answering by remember { mutableStateOf(false) }

    LaunchedEffect(selectedPlanId, batchNonce) {
        val id = selectedPlanId ?: return@LaunchedEffect
        try {
            val loaded = Batch(id, AppGraph.read { Cards.studyBatch(it, id) })
            cardsError = null
            batch = loaded
            queue = loaded.cards
            queuePlanId = loaded.planId
            shown = false
            doneCount = 0
            rememberedCount = 0
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            cardsError = e.message ?: e.toString()
        }
    }

    fun resetQueue() {
        queue = null
        queuePlanId = null
        shown = false
        doneCount = 0
        rememberedCount = 0
    }

    val choosePlan = { planId: Long ->
        resetQueue()
        if (planId == selectedPlanId) batchNonce++ else selectedChoice = planId
    }
    val selected = plans?.firstOrNull { it.id == selectedPlanId }

    val flip = remember { Animatable(0f) }
    val drag = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val card = queue?.firstOrNull()

    val reveal: () -> Unit = {
        if (!shown && card != null) {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            scope.launch {
                flip.animateTo(1f, tween(140))
                shown = true
                flip.snapTo(-1f)
                flip.animateTo(0f, tween(160))
            }
        }
    }

    fun commit(remembered: Boolean) {
        answering = false
        val current = card ?: return
        haptic.performHapticFeedback(if (remembered) HapticFeedbackType.Confirm else HapticFeedbackType.VirtualKey)
        // a forgotten card comes back at the end of today's queue
        queue = queue?.let { q -> if (remembered) q.drop(1) else q.drop(1) + q.first() }
        shown = false
        doneCount++
        if (remembered) rememberedCount++
        scope.launch {
            drag.snapTo(Offset.Zero)
            try {
                AppGraph.write { Cards.review(it, current.id, remembered) }
            } catch (e: Exception) {
                alerts.show("Couldn’t save the review", e.message ?: e.toString())
            }
        }
    }

    // set from the card's measured width, so a fly-out leaves the screen
    var flyOut by remember { mutableStateOf(1000f) }

    // one answer per card: a second tap during the 200 ms fly-out would review the same card twice and skip the next one
    val answer = { remembered: Boolean ->
        if (card != null && shown && !answering) {
            answering = true
            scope.launch {
                drag.animateTo(Offset((if (remembered) 1 else -1) * flyOut * 1.2f, 0f), tween(200))
                commit(remembered)
            }
        }
    }

    val retire = {
        val current = card
        if (current != null) {
            alerts.show(
                "Stop reviewing this card?",
                "It will no longer appear in your flashcard queue on this phone.",
                listOf(
                    AlertButton("Cancel", cancel = true),
                    AlertButton("Don't show again", destructive = true) {
                        queue = queue?.drop(1)
                        shown = false
                        scope.launch {
                            try {
                                AppGraph.write { Cards.retire(it, current.id) }
                            } catch (e: Exception) {
                                alerts.show("Couldn’t hide this card", e.message ?: e.toString())
                            }
                        }
                    }
                )
            )
        }
    }

    if (plans == null) {
        if (plansQ.error != null) ErrorText(plansQ.error) else Loading()
        return
    }

    if (plans.isEmpty()) {
        Column(
            Modifier.fillMaxSize().background(c.bg).padding(Space.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.lg, Alignment.CenterVertically)
        ) {
            Text("All caught up", style = Tomo.type.title, color = c.text, textAlign = TextAlign.Center)
            Text(
                "No cards are due and every card has been seen. Write Q: / A: lines in a note to add more.",
                style = Tomo.type.body,
                color = c.muted,
                textAlign = TextAlign.Center
            )
            TomoButton("Browse plans", { navigator.tab(Tab.PLANS) })
        }
        return
    }

    // a dropdown, not a row of chips: with long plan names only one chip fit and the others hid off-screen
    val planSelector: @Composable () -> Unit = {
        DeckSelector(selected, plans.size) { deckOpen = true }
        ActionSheet(
            deckOpen,
            plans.map { plan ->
                SheetAction(
                    chipLabel(plan),
                    if (plan.id ==
                        selectedPlanId
                    ) {
                        "checkmark-circle"
                    } else {
                        "albums-outline"
                    }
                ) { choosePlan(plan.id) }
            },
            onClose = { deckOpen = false },
            title = "Study which plan?"
        )
    }

    val page = Modifier
        .fillMaxSize()
        .background(c.bg)
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(start = Space.lg, end = Space.lg, top = Space.md, bottom = Space.lg)

    if (selectedPlanId == null) {
        Column(page, verticalArrangement = Arrangement.spacedBy(Space.lg)) {
            planSelector()
            Text("Choose a plan to study.", Modifier.fillMaxWidth(), style = Tomo.type.body, color = c.muted, textAlign = TextAlign.Center)
        }
        return
    }

    val q = queue
    if (batch?.planId != selectedPlanId || queuePlanId != selectedPlanId || q == null) {
        Column(page, verticalArrangement = Arrangement.spacedBy(Space.lg)) {
            planSelector()
            if (cardsError != null) ErrorText(cardsError) else Loading()
        }
        return
    }

    if (card == null) {
        Column(page, verticalArrangement = Arrangement.spacedBy(Space.lg)) {
            planSelector()
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(Space.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.lg, Alignment.CenterVertically)
            ) {
                Box(Modifier.size(96.dp).clip(CircleShape).background(c.chipOn), contentAlignment = Alignment.Center) {
                    Icon(if (doneCount > 0) "trophy" else "albums-outline", 44.dp, c.primary)
                }
                Text(
                    if (doneCount > 0) "$doneCount card${if (doneCount == 1) "" else "s"} reviewed" else "Nothing to study here",
                    style = Tomo.type.title,
                    color = c.text,
                    textAlign = TextAlign.Center
                )
                Text(
                    if (doneCount > 0) {
                        "$rememberedCount remembered · ${doneCount - rememberedCount} to see again. ${batchLeftText(selected)}"
                    } else {
                        "${selected?.name ?: "This plan"} has no cards due and none new."
                    },
                    style = Tomo.type.body,
                    color = c.muted,
                    textAlign = TextAlign.Center
                )
                if (doneCount > 0 && selected != null && selected.due + selected.fresh > 0) {
                    TomoButton("Load another ${min(Cards.BATCH_SIZE, selected.due + selected.fresh)}", {
                        resetQueue()
                        batchNonce++
                    })
                }
                if (doneCount == 0) TomoButton("Browse plans", { navigator.tab(Tab.PLANS) })
            }
        }
        return
    }

    val total = q.size + doneCount
    val radius = Tomo.design.radius.lg.dp
    Column(page, verticalArrangement = Arrangement.spacedBy(Space.lg)) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "Flashcards",
                    Modifier.alignByBaseline().semantics { heading() },
                    style = Tomo.type.display,
                    color = c.text
                )
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = c.primary, fontWeight = FontWeight.ExtraBold)) { append("$doneCount") }
                        append(" done · ${NumberFormat.getIntegerInstance().format(q.size)} left in this deck")
                    },
                    Modifier.alignByBaseline(),
                    style = Tomo.type.caption,
                    color = c.muted
                )
            }
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(c.track)) {
                Box(
                    Modifier
                        .fillMaxWidth((doneCount.toFloat() / max(1, total) * 100).roundToInt() / 100f)
                        .height(4.dp)
                        .background(c.primary)
                )
            }
        }

        planSelector()

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            flyOut = widthPx
            val swipePx = with(density) { SWIPE.dp.toPx() }
            // the next card peeks out underneath, like a stack
            if (q.size > 1) {
                Box(
                    Modifier
                        .padding(start = 14.dp, end = 14.dp, top = 14.dp)
                        .offset(y = 10.dp)
                        .fillMaxSize()
                        .alpha(0.7f)
                        .clip(RoundedCornerShape(radius))
                        .background(c.card)
                        .border(1.dp, c.border, RoundedCornerShape(radius))
                )
            }
            val dx = drag.value.x
            val gotIt = (dx / swipePx).coerceIn(0f, 1f)
            val again = (-dx / swipePx).coerceIn(0f, 1f)
            Column(
                Modifier
                    .fillMaxSize()
                    .offset { IntOffset(drag.value.x.roundToInt(), drag.value.y.roundToInt()) }
                    .graphicsLayer {
                        rotationZ = (dx / widthPx * 12f).coerceIn(-12f, 12f)
                        rotationY = flip.value * 90f
                        cameraDistance = 12f * density.density
                    }
                    .pointerInput(shown) {
                        if (!shown) return@pointerInput
                        var total = Offset.Zero
                        detectHorizontalDragGestures(
                            onDragStart = { total = Offset.Zero },
                            onDragEnd = {
                                if (abs(total.x) > swipePx) {
                                    answer(total.x > 0)
                                } else {
                                    scope.launch { drag.animateTo(Offset.Zero, spring(dampingRatio = Spring.DampingRatioLowBouncy)) }
                                }
                            },
                            onDragCancel = { scope.launch { drag.animateTo(Offset.Zero) } }
                        ) { change, amount ->
                            change.consume()
                            total += Offset(amount, 0f)
                            scope.launch { drag.snapTo(Offset(total.x, 0f)) }
                        }
                    }
                    .shadow(
                        4.dp,
                        RoundedCornerShape(radius),
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.08f)
                    )
                    .clip(RoundedCornerShape(radius))
                    .background(c.card)
                    .border(1.dp, c.border, RoundedCornerShape(radius))
                    .clickable(enabled = !shown, role = Role.Button, onClick = reveal)
                    .semantics {
                        contentDescription = if (shown) {
                            "Answer shown"
                        } else {
                            "Question: ${card.question.replace("`", "")}. Tap to show the answer"
                        }
                    }
                    .padding(Space.xl),
                verticalArrangement = Arrangement.spacedBy(Space.lg)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Text(
                        card.itemName,
                        Modifier
                            .weight(1f)
                            .clickable(role = Role.Button) { navigator.go(Routes.item(card.itemId)) },
                        color = c.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(if (card.isNew) "NEW" else "REVIEW", style = Tomo.type.overline, color = if (card.isNew) c.muted else c.warn)
                    Box(
                        Modifier
                            .offset(x = 8.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = retire)
                            .semantics { contentDescription = "Card options: stop reviewing this card" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon("ellipsis-vertical", 18.dp, c.muted)
                    }
                }

                if (shown) {
                    SelectionContainer {
                        Text(withCode(card.question), fontFamily = Fonts.serif, fontSize = 17.sp, lineHeight = 23.sp, color = c.text)
                    }
                    Text("ANSWER", Modifier.offset(y = Space.sm / 2), style = Tomo.type.overline, color = c.muted)
                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
                    // answers are Markdown in Markdown notes; HTML notes' answers are plain lines
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        Note(card.answer, NoteFormat.MARKDOWN, emptyList(), Modifier.fillMaxSize())
                    }
                } else {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        SelectionContainer {
                            Text(
                                withCode(card.question),
                                fontFamily = Fonts.serif,
                                fontSize = 26.sp,
                                lineHeight = 34.sp,
                                color = c.text,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon("sync-outline", 14.dp, c.faint)
                        Text("Tap to flip", style = Tomo.type.caption, color = c.muted)
                    }
                }
            }
            // swipe labels
            if (gotIt > 0f) SwipeStamp("GOT IT", c.primary, 12f, gotIt, Modifier.align(Alignment.TopEnd).padding(Space.xl))
            if (again > 0f) SwipeStamp("AGAIN", c.warn, -12f, again, Modifier.align(Alignment.TopStart).padding(Space.xl))
        }

        if (shown) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                val pill = RoundedCornerShape(Tomo.design.radius.pill.dp)
                Row(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(pill)
                        .border(1.5.dp, c.warn, pill)
                        .clickable(role = Role.Button) { answer(false) }
                        .clearAndSetSemantics {
                            contentDescription = "Again: show this card later today"
                            role = Role.Button
                        },
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon("refresh", 18.dp, c.warn)
                    Text("Again", color = c.warn, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }
                Row(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(pill)
                        .background(c.primary)
                        .clickable(role = Role.Button) { answer(true) }
                        .clearAndSetSemantics {
                            contentDescription = "Got it"
                            role = Role.Button
                        },
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon("checkmark", 20.dp, c.primaryText)
                    Text("Got it", color = c.primaryText, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }
            }
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(Tomo.design.radius.pill.dp))
                    .background(c.primary)
                    .clickable(role = Role.Button, onClick = reveal),
                contentAlignment = Alignment.Center
            ) {
                Text("Show answer", color = c.primaryText, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            }
        }
    }
}

/** "Deck: Java · 5 due" with a chevron: opens the plan chooser. */
@Composable
private fun DeckSelector(selected: FlashcardPlan?, count: Int, onClick: () -> Unit) {
    val c = Tomo.colors
    val pill = RoundedCornerShape(Tomo.design.radius.pill.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(pill)
            .background(c.card)
            .border(1.dp, c.border, pill)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = "Deck: ${selected?.let(::chipLabel) ?: "none chosen"}. Change deck"
                role = Role.Button
            }
            .padding(horizontal = Space.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        Icon("albums-outline", 18.dp, c.primary)
        Text("Deck", color = c.muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(
            selected?.let(::chipLabel) ?: "Choose a plan",
            Modifier.weight(1f),
            color = c.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (count > 1) Text("$count decks", color = c.muted, fontSize = 12.sp)
        Icon("chevron-down", 18.dp, c.muted)
    }
}

/** The tilted "GOT IT" / "AGAIN" stamp that fades in as the card is dragged. */
@Composable
private fun SwipeStamp(text: String, color: Color, angle: Float, alpha: Float, modifier: Modifier) {
    Box(
        modifier
            .alpha(alpha)
            .rotate(angle)
            .border(2.dp, color, RoundedCornerShape(Tomo.design.radius.sm.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .clearAndSetSemantics { }
    ) {
        Text(text, color = color, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
    }
}
