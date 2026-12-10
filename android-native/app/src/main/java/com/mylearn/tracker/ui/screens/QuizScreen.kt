package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth as fillW
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.Quizzes
import com.mylearn.tracker.data.repo.Reading
import com.mylearn.tracker.domain.McqQuestion
import com.mylearn.tracker.domain.Quiz
import com.mylearn.tracker.state.rememberQuery
import com.mylearn.tracker.ui.components.ButtonKind
import com.mylearn.tracker.ui.components.EmptyState
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.Loading
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.CancellationException

private class QuizData(val name: String, val questions: List<McqQuestion>, val nextId: Long?)

private val LETTERS = "ABCDEF"

/**
 * The memory test of a note: multiple-choice questions one at a time, a result only after every question is
 * answered and "Mark my result" is tapped, then a review with the right answers and the reasons.
 */
@Composable
fun QuizScreen(itemId: Long) {
    val c = Tomo.colors
    val navigator = LocalNavigator.current
    val q = rememberQuery("quiz:$itemId") { db ->
        QuizData(
            db.first("SELECT name FROM learning_item WHERE id = ?", listOf(itemId))?.string("name").orEmpty(),
            Quizzes.questions(db, itemId),
            Reading.nav(db, itemId)?.nextId
        )
    }
    val data = q.data
    if (data == null) {
        Loading()
        return
    }
    if (data.questions.isEmpty()) {
        EmptyState("No memory test for this note", message = "Add a quiz column when you import a plan.", icon = "help-circle-outline")
        return
    }
    val questions = data.questions
    val answers = remember(itemId, questions.size) { mutableStateListOf<Int?>().apply { repeat(questions.size) { add(null) } } }
    var index by remember(itemId, questions.size) { mutableIntStateOf(0) }
    var correct by remember(itemId, questions.size) { mutableStateOf<Int?>(null) }

    fun leave() {
        val next = data.nextId
        if (next != null) navigator.replace(Routes.read(next)) else navigator.back()
    }

    val shape = RoundedCornerShape(Tomo.design.radius.md.dp)
    val haptic = LocalHapticFeedback.current
    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            // swipe left / right to move between questions while taking the test
            .pointerInput(questions.size) {
                var dx = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dx = 0f },
                    onDragEnd = {
                        if (correct == null) {
                            if (dx < -120f && index < questions.lastIndex) {
                                index++
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            } else if (dx > 120f && index > 0) {
                                index--
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            }
                        }
                    },
                    onHorizontalDrag = { _, d -> dx += d }
                )
            }
            .verticalScroll(rememberScrollState())
            .padding(Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        Text(data.name.uppercase(), style = Tomo.type.overline, color = c.primary, maxLines = 2)
        val done = correct
        if (done == null) {
            // --- taking the test ---
            val answered = answers.count { it != null }
            Text("Question ${index + 1} of ${questions.size}  ·  $answered answered", color = c.muted, fontSize = 13.sp)
            Box(
                Modifier.fillW().height(6.dp).clip(CircleShape).background(c.track).semantics {
                    contentDescription = "$answered of ${questions.size} questions answered"
                }
            ) {
                Box(Modifier.fillMaxWidth(answered / questions.size.toFloat()).height(6.dp).clip(CircleShape).background(c.primary))
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in questions.indices) {
                    val here = i == index
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { index = i }
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(if (answers[i] != null) c.primary else c.track)
                            .border(if (here) 2.dp else 0.dp, c.text, CircleShape)
                            .semantics {
                                contentDescription = "Question ${i + 1}, ${if (answers[i] != null) "answered" else "not answered"}"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${i + 1}",
                            color = if (answers[i] !=
                                null
                            ) {
                                c.primaryText
                            } else {
                                c.muted
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            val cur = questions[index]
            Text(
                cur.text,
                color = c.text,
                fontSize = 19.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = Space.sm)
            )
            cur.options.forEachIndexed { oi, option ->
                val on = answers[index] == oi
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(shape)
                        .background(if (on) c.chipOn else c.card)
                        .border(if (on) 2.dp else 1.dp, if (on) c.primary else c.border, shape)
                        .clickable(role = Role.RadioButton) {
                            answers[index] = oi
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        }
                        .semantics {
                            selected = on
                            contentDescription = "Option ${LETTERS[oi]}: $option"
                        }
                        .padding(Space.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.md)
                ) {
                    Box(
                        Modifier.size(28.dp).clip(CircleShape).background(if (on) c.primary else c.track),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${LETTERS[oi]}",
                            color = if (on) c.primaryText else c.muted,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }
                    Text(option, Modifier.weight(1f), color = c.text, fontSize = 15.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm), modifier = Modifier.padding(top = Space.sm)) {
                TomoButton("Previous", { index-- }, Modifier.weight(1f), kind = ButtonKind.SECONDARY, enabled = index > 0)
                if (index < questions.lastIndex) {
                    TomoButton("Next", { index++ }, Modifier.weight(1f))
                } else {
                    TomoButton(
                        "Mark my result",
                        {
                            try {
                                val score = Quiz.score(questions, answers.toList())
                                AppGraph.write { Quizzes.record(it, itemId, score, questions.size) }
                                correct = score
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                // the score is still shown; only the history could not be saved
                                correct = Quiz.score(questions, answers.toList())
                            }
                        },
                        Modifier.weight(1f),
                        enabled = answered == questions.size
                    )
                }
            }
            if (answered < questions.size) {
                Text(
                    "Answer all ${questions.size} questions to mark your result (${questions.size - answered} left).",
                    color = c.muted,
                    fontSize = 13.sp
                )
            }
            Text(
                "Not now? Leave the test: you can retake it any time from the note's finish card or the topic page.",
                color = c.faint,
                fontSize = 12.sp,
                modifier = Modifier.clickable(role = Role.Button) { leave() }.padding(vertical = Space.sm)
            )
        } else {
            // --- the result and the review ---
            val total = questions.size
            val pct = Math.round(done * 100.0 / total).toInt()
            Column(
                Modifier.fillMaxWidth().clip(shape).background(c.primary).padding(Space.lg),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("YOUR RESULT", style = Tomo.type.overline, color = c.primaryText.copy(alpha = 0.8f))
                Text("$done / $total  ·  $pct%", color = c.primaryText, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    when {
                        pct >= 80 -> "Strong recall."
                        pct >= 50 -> "Getting there. Check the ones you missed."
                        else -> "Worth reading this note again."
                    },
                    color = c.primaryText.copy(alpha = 0.9f),
                    fontSize = 15.sp
                )
            }
            questions.forEachIndexed { i, cur ->
                val mine = answers[i]
                val right = mine == cur.answer
                Column(
                    Modifier.fillMaxWidth().clip(shape).background(c.card).border(1.dp, c.border, shape).padding(Space.md),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (right) "checkmark-circle" else "close-circle", 20.dp, if (right) c.done else c.danger)
                        Text("${i + 1}. ${cur.text}", Modifier.weight(1f), color = c.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    if (!right) {
                        Text(
                            "You chose: ${mine?.let { "${LETTERS[it]}) ${cur.options[it]}" } ?: "no answer"}",
                            color = c.danger,
                            fontSize = 13.sp
                        )
                    }
                    Text("Right answer: ${LETTERS[cur.answer]}) ${cur.options[cur.answer]}", color = c.done, fontSize = 13.sp)
                    cur.why?.let { Text(it, color = c.muted, fontSize = 13.sp) }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm), modifier = Modifier.padding(top = Space.sm)) {
                TomoButton(if (data.nextId != null) "Next note" else "Done", { leave() }, Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    TomoButton("Try again", {
                        for (i in answers.indices) answers[i] = null
                        index = 0
                        correct = null
                    }, Modifier.weight(1f), kind = ButtonKind.SECONDARY)
                    TomoButton("Read the note", {
                        navigator.replace(Routes.read(itemId))
                    }, Modifier.weight(1f), kind = ButtonKind.SECONDARY)
                }
            }
        }
        Box(Modifier.height(Space.xl))
    }
}
