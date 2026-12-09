package com.mylearn.tracker.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.R
import com.mylearn.tracker.domain.Priority
import com.mylearn.tracker.domain.Progress
import com.mylearn.tracker.domain.Progresses
import com.mylearn.tracker.ui.theme.Shadow
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.launch

private val ionicons = FontFamily(Font(R.font.ionicons))

/** An Ionicons glyph by its name ("add", "search", "close-circle"), the same icons as the RN app. */
@Composable
fun Icon(
    name: String,
    size: Dp = 20.dp,
    color: Color = Tomo.colors.text,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    // an icon missing from the generated map shows the help glyph rather than crashing the screen
    val cp = ION_GLYPHS[name] ?: ION_GLYPHS["help-circle-outline"] ?: 0x3f
    val sem = if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier
    Text(
        String(Character.toChars(cp)),
        modifier.then(sem),
        style = TextStyle(fontFamily = ionicons, fontSize = size.value.sp, lineHeight = size.value.sp, color = color)
    )
}

/** A light tap feel for buttons and chips (haptic.tap in the TS). */
@Composable
fun rememberTap(): () -> Unit {
    val h = LocalHapticFeedback.current
    return remember(h) { { h.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }
}

/** Thin progress bar; an N/A subtree shows a faded empty track, like the desktop. */
@Composable
fun ProgressBar(progress: Progress, height: Dp = 6.dp, modifier: Modifier = Modifier) {
    val c = Tomo.colors
    val pct = (progress.percent ?: 0.0).toFloat()
    val anim by animateFloatAsState(pct.coerceIn(0f, 100f), tween(450), label = "progress")
    val label = Progresses.percentLabel(progress)
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .alpha(if (progress.percent == null) 0.5f else 1f)
            .clip(RoundedCornerShape(height / 2))
            .background(c.track)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo((progress.percent ?: 0.0).toFloat(), 0f..100f)
                stateDescription = label
            }
    ) {
        if (anim > 0f) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(anim / 100f)
                    .widthIn(min = height)
                    .clip(RoundedCornerShape(height / 2))
                    .background(if (pct >= 100f) c.done else c.primary)
            )
        }
    }
}

@Composable
fun PriorityBadge(priority: Priority?) {
    if (priority == null) return
    val c = Tomo.colors
    val (color, label) = when (priority) {
        Priority.MUST -> c.must to "Must"
        Priority.SHOULD -> c.should to "Should"
        else -> c.nice to "Nice"
    }
    Row(
        Modifier.clip(RoundedCornerShape(Tomo.design.radius.pill.dp)).background(c.chipOn).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

enum class ButtonKind { PRIMARY, SECONDARY, DANGER }

/**
 * The app's button. A suspending [onClick] runs once at a time: a second tap while it is still running is
 * ignored (the TS guarded an async save the same way).
 */
@Composable
fun TomoButton(
    title: String,
    onClick: suspend () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.PRIMARY,
    enabled: Boolean = true,
    busy: Boolean = false,
    icon: String? = null
) {
    val c = Tomo.colors
    val d = Tomo.design
    val scope = rememberCoroutineScope()
    val running = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    val tap = rememberTap()
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val bg = if (kind == ButtonKind.PRIMARY) c.primary else Color.Transparent
    val fg = when (kind) {
        ButtonKind.PRIMARY -> c.primaryText
        ButtonKind.DANGER -> c.danger
        ButtonKind.SECONDARY -> c.text
    }
    val bw = when {
        kind != ButtonKind.PRIMARY -> d.borderWidth
        d.shadow == Shadow.HARD -> d.borderWidth
        else -> 0f
    }
    val shape = RoundedCornerShape(d.radius.md.dp)
    Row(
        modifier
            .scale(if (pressed) 0.97f else 1f)
            .alpha(
                if (!enabled) {
                    0.5f
                } else if (pressed) {
                    0.85f
                } else {
                    1f
                }
            )
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(bg)
            .then(if (bw > 0f) Modifier.border(bw.dp, if (kind == ButtonKind.DANGER) c.danger else c.border, shape) else Modifier)
            .clickable(src, null, enabled = enabled && !busy, role = Role.Button) {
                if (!running.compareAndSet(false, true)) return@clickable
                tap()
                scope.launch {
                    try {
                        onClick()
                    } finally {
                        running.set(false)
                    }
                }
            }
            .padding(horizontal = Space.lg, vertical = Space.md),
        horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(20.dp), color = fg, strokeWidth = 2.dp)
        } else if (icon != null) {
            Icon(icon, 20.dp, fg)
        }
        Text(title, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}

@Composable
fun Chip(label: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Tomo.colors
    val d = Tomo.design
    val tap = rememberTap()
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val shape = RoundedCornerShape(d.radius.pill.dp)
    Box(
        modifier
            .scale(if (pressed) 0.95f else 1f)
            .clip(shape)
            .background(if (on) c.chipOn else Color.Transparent)
            .border(d.borderWidth.coerceAtLeast(1f).dp, if (on) c.primary else c.border, shape)
            .semantics { selected = on }
            .clickable(src, null, role = Role.RadioButton) {
                tap()
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(label, color = c.text, fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
    }
}

/** A card in the current design: flat (classic), soft shadow (sage), or a hard offset block (playful). */
@Composable
fun Card(modifier: Modifier = Modifier, padding: Dp = Space.lg, content: @Composable ColumnScope.() -> Unit) {
    val c = Tomo.colors
    val d = Tomo.design
    val shape = RoundedCornerShape(d.radius.card.dp)
    val bg = if (d.id == com.mylearn.tracker.data.prefs.Design.EDITORIAL) Color.Transparent else c.card
    val body = Modifier
        .clip(shape)
        .background(bg)
        .then(if (d.borderWidth > 0f) Modifier.border(BorderStroke(d.borderWidth.dp, c.border), shape) else Modifier)
        .padding(padding)
    when (d.shadow) {
        Shadow.SOFT -> Column(
            modifier.shadow(6.dp, shape, ambientColor = c.shadowColor, spotColor = c.shadowColor).then(body),
            content = content
        )

        Shadow.HARD -> Box(modifier) {
            // a 4dp offset solid block behind the card; the layout size is that of the card
            Box(Modifier.matchParentSize().offset(4.dp, 4.dp).clip(shape).background(c.border))
            Column(body, content = content)
        }

        Shadow.NONE -> Column(modifier.then(body), content = content)
    }
}

/** A section heading: small caps label, optional action on the right. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    val c = Tomo.colors
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title.uppercase(), Modifier.weight(1f).semantics { heading() }, style = Tomo.type.overline, color = c.muted)
        if (actionLabel != null && onAction != null) {
            Text(
                actionLabel,
                Modifier.clickable(role = Role.Button, onClick = onAction).padding(4.dp),
                color = c.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    icon: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    val c = Tomo.colors
    Column(
        modifier.fillMaxWidth().padding(Space.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        if (icon != null) {
            Box(
                Modifier.padding(bottom = Space.xs).size(64.dp).clip(CircleShape).background(c.chipOn),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, 28.dp, c.primary)
            }
        }
        Text(title, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        if (message != null) Text(message, color = c.muted, textAlign = TextAlign.Center)
        action?.invoke()
    }
}

/** A softly pulsing placeholder block. */
@Composable
fun SkeletonBlock(modifier: Modifier, radius: Dp = 10.dp) {
    val t = rememberInfiniteTransition(label = "skeleton")
    val a by t.animateFloat(0.5f, 1f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "pulse")
    Box(modifier.alpha(a).clip(RoundedCornerShape(radius)).background(Tomo.colors.track))
}

/** Loading state: the rough shape of a page instead of a spinner, so screens feel instant. */
@Composable
fun Loading() {
    val d = Tomo.design
    Column(
        Modifier.fillMaxSize().background(Tomo.colors.bg).padding(Space.lg).semantics { contentDescription = "Loading" },
        verticalArrangement = Arrangement.spacedBy(Space.lg)
    ) {
        SkeletonBlock(Modifier.fillMaxWidth(0.55f).height(26.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(150.dp), d.radius.lg.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
            repeat(3) { SkeletonBlock(Modifier.width(110.dp).height(150.dp), d.radius.card.dp) }
        }
        SkeletonBlock(Modifier.fillMaxWidth(0.8f).height(16.dp))
        SkeletonBlock(Modifier.fillMaxWidth(0.65f).height(16.dp))
    }
}

@Composable
fun ErrorText(message: String?, modifier: Modifier = Modifier) {
    if (message == null) return
    val c = Tomo.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Tomo.design.radius.md.dp))
            .background(c.chipOn)
            .semantics { liveRegion = LiveRegionMode.Assertive }
    ) {
        Box(Modifier.width(3.dp).heightIn(min = 44.dp).background(c.danger))
        Row(Modifier.padding(Space.md), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            Icon("alert-circle", 18.dp, c.danger, Modifier.padding(top = 1.dp))
            SelectionContainer(Modifier.weight(1f)) { Text(message, color = c.danger) }
        }
    }
}

/** The one search field of the app (Plans, Books, Saved): a pill with a clear button. */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    autoFocus: Boolean = false
) {
    val c = Tomo.colors
    val shape = RoundedCornerShape(Tomo.design.radius.pill.dp)
    val focus = remember { FocusRequester() }
    if (autoFocus) LaunchedEffect(Unit) { focus.requestFocus() }
    Row(
        modifier.heightIn(min = 46.dp).clip(shape).background(c.card).border(1.dp, c.border, shape).padding(horizontal = Space.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        Icon("search", 18.dp, c.muted)
        Box(Modifier.weight(1f).padding(vertical = 10.dp)) {
            if (value.isEmpty()) Text(placeholder, color = c.faint, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicTextField(
                value,
                onValueChange,
                Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = label ?: placeholder },
                singleLine = true,
                textStyle = TextStyle(color = c.text, fontSize = 15.sp),
                cursorBrush = SolidColor(c.primary),
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search)
            )
        }
        if (value.isNotEmpty()) {
            Box(
                Modifier.clickable(role = Role.Button) {
                    onValueChange("")
                }.semantics { contentDescription = "Clear search" }.padding(4.dp)
            ) {
                Icon("close-circle", 18.dp, c.faint)
            }
        }
    }
}

/** A labelled header button: a clear target instead of a bare glyph. [primary] is the screen's main action. */
@Composable
fun HeaderAction(icon: String, label: String, onClick: () -> Unit, primary: Boolean = false, accessibilityLabel: String? = null) {
    val c = Tomo.colors
    val tap = rememberTap()
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val shape = RoundedCornerShape(Tomo.design.radius.pill.dp)
    Row(
        Modifier
            .scale(if (pressed) 0.96f else 1f)
            .heightIn(min = 36.dp)
            .clip(shape)
            .background(if (primary) c.primary else Color.Transparent)
            .then(if (primary) Modifier else Modifier.border(1.dp, c.border, shape))
            .clickable(src, null, role = Role.Button) {
                tap()
                onClick()
            }
            .semantics { contentDescription = accessibilityLabel ?: label }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val fg = if (primary) c.primaryText else c.text
        Icon(icon, 18.dp, fg)
        Text(label, color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

enum class LibraryTab { BOOKS, SAVED }

/**
 * The top of both Library screens (Books and Articles): one layout, so switching between them does not
 * make the title or the Add button jump. [extras] sit left of Add, which stays last.
 */
@Composable
fun LibraryHeader(
    title: String,
    active: LibraryTab,
    onSwitch: (LibraryTab) -> Unit,
    onAdd: () -> Unit,
    addLabel: String,
    topInset: Dp,
    extras: @Composable RowScope.() -> Unit = {}
) {
    Column(
        Modifier.padding(start = Space.lg, end = Space.lg, top = topInset + Space.md, bottom = Space.sm),
        verticalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        Row(
            Modifier.heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            Text(
                title,
                Modifier.weight(1f).semantics {
                    heading()
                },
                style = Tomo.type.display,
                color = Tomo.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            extras()
            HeaderAction("add", "Add", onAdd, primary = true, accessibilityLabel = addLabel)
        }
        LibrarySwitch(active, onSwitch)
    }
}

/** Library = books and saved articles: a two-way switch shown at the top of both screens. */
@Composable
fun LibrarySwitch(active: LibraryTab, onSwitch: (LibraryTab) -> Unit) {
    val c = Tomo.colors
    val shape = RoundedCornerShape(Tomo.design.radius.pill.dp)
    val tap = rememberTap()
    Row(Modifier.fillMaxWidth().clip(shape).background(c.track).padding(3.dp)) {
        for ((tab, label, icon) in listOf(
            Triple(LibraryTab.BOOKS, "Books", "bookmarks-outline"),
            Triple(LibraryTab.SAVED, "Articles", "newspaper-outline")
        )) {
            val on = tab == active
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .then(if (on) Modifier.shadow(1.dp, shape) else Modifier)
                    .clip(shape)
                    .background(if (on) c.card else Color.Transparent)
                    .semantics { selected = on }
                    .clickable(role = Role.Tab) {
                        if (!on) {
                            tap()
                            onSwitch(tab)
                        }
                    },
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, 16.dp, if (on) c.primary else c.muted)
                Text(
                    label,
                    color = if (on) c.text else c.muted,
                    fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }
        }
    }
}
