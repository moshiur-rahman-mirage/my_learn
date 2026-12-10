package com.mylearn.tracker.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.domain.HlMark
import com.mylearn.tracker.domain.NoteFormat
import com.mylearn.tracker.reader.NoteLook
import com.mylearn.tracker.reader.NoteMode
import com.mylearn.tracker.reader.NoteView
import com.mylearn.tracker.reader.NoteViewHandle
import com.mylearn.tracker.reader.PageSelection
import com.mylearn.tracker.ui.theme.Tomo

/** The reading look from the prefs and the app theme (the system font scale is folded in, as PixelRatio did). */
@Composable
fun rememberNoteLook(): NoteLook {
    val prefs by AppGraph.prefs.prefs.collectAsStateWithLifecycle()
    val dark = Tomo.colors.dark
    val systemScale = LocalConfiguration.current.fontScale
    return remember(prefs.readingFont, prefs.textScale, prefs.lineHeight, prefs.readingTheme, dark, systemScale) {
        NoteLook(dark, prefs.readingFont.wire, systemScale * prefs.textScale, prefs.lineHeight, prefs.readingTheme.wire)
    }
}

/** A note rendered by the desktop's renderer, in the app's reading look (see [NoteView]). */
@Composable
fun Note(
    content: String,
    format: NoteFormat,
    names: List<String>,
    modifier: Modifier = Modifier,
    mode: NoteMode = NoteMode.EMBEDDED,
    minHeight: Dp = 40.dp,
    handle: NoteViewHandle? = null,
    highlights: List<HlMark> = emptyList(),
    onWikiLink: ((String) -> Unit)? = null,
    onProgress: ((Float) -> Unit)? = null,
    startAt: Float? = null,
    onTap: (() -> Unit)? = null,
    onSelection: ((PageSelection?) -> Unit)? = null,
    onHighlightTap: ((String) -> Unit)? = null
) = NoteView(
    content, format, names, rememberNoteLook(), modifier, mode, minHeight, handle, highlights, onWikiLink, onProgress, startAt, onTap,
    onSelection, onHighlightTap
)
