package com.mylearn.tracker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.prefs.Accent
import com.mylearn.tracker.data.prefs.PrefKeys
import com.mylearn.tracker.data.prefs.Prefs
import com.mylearn.tracker.data.prefs.ReadingFont
import com.mylearn.tracker.data.prefs.ReadingTheme
import com.mylearn.tracker.ui.theme.Fonts
import com.mylearn.tracker.ui.theme.Palettes
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import com.mylearn.tracker.ui.theme.hex
import kotlinx.coroutines.launch

// Port of mobile/src/ui/readingChrome.tsx: shared by the note reader and the book reader.

/** Colours of the reader's controls on one reading background. */
class Chrome(val bg: Color, val fg: Color, val muted: Color, val bar: Color, val line: Color, val panel: Color)

enum class ReaderPage { PAPER, SEPIA, NIGHT }

/** Colours of the reader's controls on each reading background; the progress bar follows the accent. */
fun chromeFor(accent: Accent, page: ReaderPage): Chrome = when (page) {
    ReaderPage.PAPER -> Chrome(
        hex("#ffffff"),
        hex("#1c1a17"),
        hex("#6b645a"),
        hex(Palettes.colorsFor(false, accent).primary),
        Color(0x0f000000),
        hex("#f7f5f0")
    )

    ReaderPage.SEPIA -> Chrome(hex("#f6ecd9"), hex("#433422"), hex("#7a6650"), hex("#9c6a22"), Color(0x1a433422), hex("#efe2c9"))

    ReaderPage.NIGHT -> Chrome(
        hex("#15181b"),
        hex("#e6e9eb"),
        hex("#9ba4aa"),
        hex(Palettes.colorsFor(true, accent).primary),
        Color(0x14ffffff),
        hex("#1f2327")
    )
}

/** The page the reader shows: "auto" follows the phone's dark mode. */
fun readerPage(theme: ReadingTheme, systemDark: Boolean): ReaderPage = when (theme) {
    ReadingTheme.AUTO -> if (systemDark) ReaderPage.NIGHT else ReaderPage.PAPER
    ReadingTheme.PAPER -> ReaderPage.PAPER
    ReadingTheme.SEPIA -> ReaderPage.SEPIA
    ReadingTheme.NIGHT -> ReaderPage.NIGHT
}

@Composable
fun ReaderIconButton(name: String, label: String, color: Color, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .alpha(if (enabled) 1f else 0.3f)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics {
                contentDescription = label
                if (!enabled) disabled()
            },
        contentAlignment = Alignment.Center
    ) { Icon(name, 22.dp, color) }
}

/** A bottom sheet in the reader's colours (the Modals of the RN reader). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderSheet(ui: Chrome, onClose: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = ui.panel,
        scrimColor = Color(0x40000000),
        dragHandle = {
            Box(
                Modifier.padding(
                    top = Space.md
                ).width(40.dp).size(width = 40.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(ui.line)
            )
        }
    ) {
        Box(Modifier.navigationBarsPadding()) { content() }
    }
}

@Composable
fun ReaderLabel(ui: Chrome, text: String) {
    Text(text, color = ui.muted, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
}

@Composable
fun ReaderSegment(ui: Chrome, on: Boolean, label: String, modifier: Modifier, family: FontFamily? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Tomo.design.radius.md.dp)
    Box(
        modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(if (on) ui.bg else Color.Transparent)
            .then(if (on) Modifier.border(BorderStroke(1.5.dp, ui.bar), shape) else Modifier)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { selected = on },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = ui.fg, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Medium, fontFamily = family)
    }
}

/** "Aa": text size, typeface, line spacing, read-aloud speed and page colour, in one sheet. */
@Composable
fun ReadingPanel(ui: Chrome, page: ReaderPage, onClose: () -> Unit, hideText: Boolean = false, extra: @Composable () -> Unit = {}) {
    val p by AppGraph.prefs.prefs.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    fun <T : Any> set(pref: com.mylearn.tracker.data.prefs.Pref<T>, v: T) {
        scope.launch { AppGraph.write { AppGraph.prefs.set(pref, v) } }
    }
    val sizeIndex = Prefs.TEXT_SCALES.indexOf(p.textScale).coerceAtLeast(0)
    fun setSize(i: Int) = set(PrefKeys.textScale, Prefs.TEXT_SCALES[i.coerceIn(0, Prefs.TEXT_SCALES.lastIndex)])
    ReaderSheet(ui, onClose) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.lg)
        ) {
            if (!hideText) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    ReaderLabel(ui, "TEXT SIZE")
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                        SizeButton(ui, 14, "Smaller text") { setSize(sizeIndex - 1) }
                        Row(
                            Modifier.weight(1f),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Prefs.TEXT_SCALES.forEachIndexed { i, _ ->
                                val d = if (i == sizeIndex) 14.dp else 8.dp
                                Box(
                                    Modifier
                                        .size(d)
                                        .clip(CircleShape)
                                        .background(if (i <= sizeIndex) ui.bar else ui.line)
                                        .clickable(role = Role.RadioButton, onClickLabel = "Text size ${i + 1}") { setSize(i) }
                                )
                            }
                        }
                        SizeButton(ui, 22, "Larger text") { setSize(sizeIndex + 1) }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    ReaderLabel(ui, "TYPEFACE")
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                        listOf(
                            Triple(ReadingFont.SERIF, "Serif", Fonts.serifText),
                            Triple(ReadingFont.SANS, "Sans", null),
                            Triple(ReadingFont.MONO, "Mono", FontFamily.Monospace)
                        ).forEach { (f, label, family) ->
                            ReaderSegment(ui, p.readingFont == f, label, Modifier.weight(1f), family) { set(PrefKeys.readingFont, f) }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    ReaderLabel(ui, "LINE SPACING")
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                        Prefs.LINE_HEIGHTS.forEachIndexed { i, h ->
                            ReaderSegment(ui, p.lineHeight == h, listOf("Compact", "Normal", "Airy")[i], Modifier.weight(1f)) {
                                set(PrefKeys.lineHeight, h)
                            }
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                ReaderLabel(ui, "READ ALOUD SPEED")
                Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Prefs.SPEECH_RATES.forEach { r ->
                        ReaderSegment(ui, p.speechRate == r, "$r×", Modifier.weight(1f)) { set(PrefKeys.speechRate, r) }
                    }
                }
            }
            extra()
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                ReaderLabel(ui, "PAGE")
                Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                    listOf(
                        Triple(ReaderPage.PAPER, ReadingTheme.PAPER, "Paper"),
                        Triple(ReaderPage.SEPIA, ReadingTheme.SEPIA, "Sepia"),
                        Triple(ReaderPage.NIGHT, ReadingTheme.NIGHT, "Night")
                    ).forEach { (pg, theme, label) ->
                        val on = page == pg && p.readingTheme != ReadingTheme.AUTO
                        val look = chromeFor(p.accent, pg)
                        val shape = RoundedCornerShape(Tomo.design.radius.md.dp)
                        Column(
                            Modifier.weight(1f).clickable(role = Role.RadioButton) { set(PrefKeys.readingTheme, theme) }.semantics {
                                selected =
                                    on
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier.fillMaxWidth().size(
                                    width = 0.dp,
                                    height = 52.dp
                                ).heightIn(min = 52.dp).clip(shape).background(look.bg)
                                    .border(if (on) 2.dp else 1.dp, if (on) ui.bar else ui.line, shape),
                                contentAlignment = Alignment.Center
                            ) { Text("Aa", color = look.fg, fontFamily = Fonts.serif, fontSize = 18.sp) }
                            Text(label, color = ui.fg, fontSize = 12.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Medium)
                        }
                    }
                }
                val auto = p.readingTheme == ReadingTheme.AUTO
                Row(
                    Modifier.clickable(role = Role.Checkbox) { set(PrefKeys.readingTheme, ReadingTheme.AUTO) }.padding(vertical = Space.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    Icon(if (auto) "checkbox" else "square-outline", 20.dp, ui.bar)
                    Text("Match the phone (paper by day, night when dark)", color = ui.fg)
                }
            }
        }
    }
}

@Composable
private fun SizeButton(ui: Chrome, size: Int, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(width = 48.dp, height = 44.dp)
            .clip(RoundedCornerShape(Tomo.design.radius.md.dp))
            .background(ui.bg)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text("A", color = ui.fg, fontFamily = Fonts.serif, fontSize = size.sp) }
}
