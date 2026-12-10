package com.mylearn.tracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.prefs.PrefKeys
import com.mylearn.tracker.platform.VoiceChoice
import com.mylearn.tracker.ui.theme.Space
import kotlinx.coroutines.launch

/** Media-style controls while reading aloud: play/pause, a seekable progress bar, and stop (ReadAloudBar in read/[id].tsx). */
@Composable
fun ReadAloudBar(ui: Chrome, bottom: Dp) {
    val aloud = AppGraph.readAloud
    val s by aloud.state.collectAsStateWithLifecycle()
    var width by remember { mutableStateOf(1f) }
    var drag by remember { mutableStateOf<Float?>(null) }
    val shown = drag ?: if (s.total > 1) s.index.toFloat() / (s.total - 1) else 0f
    fun at(x: Float) = (x / width).coerceIn(0f, 1f)
    Row(
        Modifier
            .fillMaxWidth()
            .background(ui.panel)
            .border(1.dp, ui.line)
            .padding(start = Space.sm, end = Space.sm, top = Space.xs, bottom = bottom + Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        ReaderIconButton(
            if (s.paused) "play-circle" else "pause-circle",
            if (s.paused) "Resume reading aloud" else "Pause reading aloud",
            ui.bar
        ) { if (s.paused) aloud.resume() else aloud.pause() }
        Box(
            Modifier
                .weight(1f)
                .height(36.dp)
                .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectTapGestures { aloud.seek(at(it.x).toDouble()) }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { drag = at(it.x) },
                        onDragEnd = {
                            drag?.let { f -> aloud.seek(f.toDouble()) }
                            drag = null
                        },
                        onDragCancel = { drag = null },
                        onDrag = { change, _ -> drag = at(change.position.x) }
                    )
                }
                .semantics {
                    contentDescription = "Reading aloud position"
                    stateDescription = "Part ${s.index + 1} of ${maxOf(1, s.total)}"
                    progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f)
                },
            contentAlignment = Alignment.CenterStart
        ) {
            if (s.starting && !s.paused) {
                Text(
                    "Preparing voice…",
                    Modifier.align(Alignment.TopStart).offset(y = (-2).dp),
                    color = ui.fg.copy(alpha = 0.7f),
                    fontSize = 11.sp
                )
            }
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(ui.line)) {
                Box(Modifier.fillMaxWidth(shown).height(4.dp).clip(RoundedCornerShape(2.dp)).background(ui.bar))
            }
            val dp = with(LocalDensity.current) { (width * shown).toDp() }
            Box(Modifier.offset(x = dp - 7.dp).size(14.dp).clip(CircleShape).background(ui.bar))
        }
        ReaderIconButton("stop-circle-outline", "Stop reading aloud", ui.fg) { aloud.stop() }
    }
}

/** Read-aloud voice choice: "Phone default" plus the installed voices, one per row; tapping one selects it and plays a sample. */
@Composable
fun VoicePicker(ui: Chrome) {
    val p by AppGraph.prefs.prefs.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var voices by remember { mutableStateOf<List<VoiceChoice>>(emptyList()) }
    LaunchedEffect(Unit) { AppGraph.speechEngine.voices { voices = it } }
    if (voices.isEmpty()) return
    // "en-us-x-sfg-network" is not a name a person can choose by: label them "EN-US · Voice 2 · online"
    val seen = HashMap<String, Int>()
    val rows = voices.map { v ->
        val lang = v.language.replace('_', '-').uppercase()
        val n = (seen[lang] ?: 0) + 1
        seen[lang] = n
        v.id to "$lang · Voice $n" + if (Regex("network", RegexOption.IGNORE_CASE).containsMatchIn(v.id)) " · online" else ""
    }

    @Composable
    fun VoiceRow(id: String, label: String) {
        val on = p.speechVoice == id
        val shape = RoundedCornerShape(Space.sm + 4.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(shape)
                .background(if (on) ui.bg else androidx.compose.ui.graphics.Color.Transparent)
                .then(if (on) Modifier.border(1.5.dp, ui.bar, shape) else Modifier)
                .clickable(role = Role.RadioButton) {
                    scope.launch { AppGraph.write { AppGraph.prefs.set(PrefKeys.speechVoice, id) } }
                    AppGraph.readAloud.preview(id, p.speechRate)
                }
                .padding(horizontal = Space.md)
                .semantics {
                    selected = on
                    contentDescription = label
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            Icon(if (on) "radio-button-on" else "radio-button-off", 18.dp, if (on) ui.bar else ui.muted)
            Text(label, Modifier.weight(1f), color = ui.fg, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Medium)
            Icon("volume-medium-outline", 16.dp, ui.muted)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        ReaderLabel(ui, "READ ALOUD VOICE")
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            VoiceRow("", "Phone default")
            rows.take(8).forEach { (id, label) -> VoiceRow(id, label) }
        }
    }
}
