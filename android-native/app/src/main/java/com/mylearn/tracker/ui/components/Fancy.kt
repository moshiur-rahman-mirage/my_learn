package com.mylearn.tracker.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.data.prefs.Design
import com.mylearn.tracker.domain.Pace
import com.mylearn.tracker.domain.PaceStatus
import com.mylearn.tracker.domain.jsNumber
import com.mylearn.tracker.ui.theme.Shadow
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import com.mylearn.tracker.ui.theme.hex
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

// Ports of mobile/src/ui/Fancy.tsx, Gradient.tsx, ProgressRing.tsx, PlanCover.tsx and PaceBadge.tsx.

/** Scales a colour (f < 1 darker, f > 1 lighter), as shade() did for #rrggbb. */
fun shade(color: Color, f: Float): Color {
    fun ch(v: Float) = (v * 255 * f).roundToInt().coerceIn(0, 255) / 255f
    return Color(ch(color.red), ch(color.green), ch(color.blue), color.alpha)
}

/** Whether the user asked the system for less motion (animator duration scale 0). */
@Composable
fun reduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** A diagonal two-colour gradient behind the content (Gradient.tsx). */
fun Modifier.gradient(from: Color, to: Color, shape: Shape? = null): Modifier = then(
    if (shape !=
        null
    ) {
        Modifier.clip(shape)
    } else {
        Modifier
    }
).background(Brush.linearGradient(listOf(from, to), Offset.Zero, Offset.Infinite))

/** A rounded tile filled with a soft diagonal gradient of one colour; children are centred on top. */
@Composable
fun GradientTile(
    color: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Tomo.design.radius.md.dp),
    content: @Composable BoxScope.() -> Unit = {}
) {
    val d = Tomo.design
    val c = Tomo.colors
    val flat = d.id == Design.EDITORIAL
    // Playful wears a bold outline like its cards; Editorial stays flat and solid
    val outline = if (d.shadow == Shadow.HARD) Modifier.border(d.borderWidth.dp, c.border, shape) else Modifier
    Box(
        modifier
            .clip(shape)
            .then(if (flat) Modifier.background(color) else Modifier.gradient(shade(color, 1.18f), shade(color, 0.68f)))
            .then(outline),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/** A circular progress indicator; [fraction] is 0..1 and [content] sits in the middle. */
@Composable
fun ProgressRing(
    fraction: Float,
    label: String,
    size: Dp = 44.dp,
    stroke: Dp = 5.dp,
    color: Color = Tomo.colors.primary,
    track: Color = Tomo.colors.track,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val f = if (fraction.isFinite()) fraction.coerceIn(0f, 1f) else 0f
    Box(
        Modifier
            .size(size)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(f, 0f..1f)
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val inset = w / 2
            val arcSize = Size(this.size.width - w, this.size.height - w)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(w))
            if (f > 0) drawArc(color, -90f, 360f * f, false, Offset(inset, inset), arcSize, style = Stroke(w, cap = StrokeCap.Round))
        }
        content()
    }
}

/** Dips slightly while pressed (PressScale). Pass the same [interaction] to the clickable. */
@Composable
fun Modifier.pressScale(interaction: MutableInteractionSource, scale: Float = 0.97f): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    return this.scale(if (pressed) scale else 1f).alpha(if (pressed) 0.92f else 1f)
}

/** Fades (and lifts 6dp) its content in when first shown. */
@Composable
fun FadeIn(modifier: Modifier = Modifier, delayMs: Int = 0, content: @Composable () -> Unit) {
    val reduce = reduceMotion()
    val v = remember { Animatable(if (reduce) 1f else 0f) }
    val lift = with(LocalDensity.current) { 6.dp.toPx() }
    LaunchedEffect(Unit) { if (!reduce) v.animateTo(1f, tween(260, delayMs)) }
    Box(
        modifier.graphicsLayer {
            alpha = v.value
            translationY = (1 - v.value) * lift
        }
    ) { content() }
}

enum class ShadowSize(val elevation: Dp) { LG(8.dp), MD(5.dp), SM(3.dp) }

/** A soft drop shadow for the current design: none for the flat and outlined designs and dark glass. */
@Composable
fun Modifier.designShadow(shape: Shape, size: ShadowSize = ShadowSize.LG): Modifier {
    val d = Tomo.design
    return if (d.shadow == Shadow.HARD || d.id == Design.EDITORIAL || d.glass) this else shadow(size.elevation, shape)
}

// --- plan covers ---

/** Pairs of gradient colours; a plan always gets the same one (hash of its name). */
private val GRADIENTS = listOf(
    "#3f7f78" to "#2c5c57", // deep teal
    "#4f6d9a" to "#384f73", // slate blue
    "#6f7f4a" to "#525f35", // olive
    "#b0694a" to "#8a4f36", // terracotta
    "#7a5a83" to "#5b4262", // plum
    "#3d7a96" to "#2b5a6f", // ocean
    "#a8874f" to "#7f6538", // ochre
    "#5c6670" to "#434b53", // graphite
    "#4f8a66" to "#3a684c", // forest
    "#9a5f6f" to "#764654" // rosewood
)

private val I = RegexOption.IGNORE_CASE

/** A fitting icon from words in the plan name; a book otherwise. */
internal val COVER_ICONS = listOf(
    Regex("java|spring|kotlin", I) to "cafe",
    Regex("aws|cloud|azure|gcp|devops|docker|kubernetes", I) to "cloud",
    Regex("math|calculus|algebra|geometry|trigonometry|statistic|probability|linear", I) to "calculator",
    Regex("dsa|algorithm|data struct|leetcode", I) to "git-network",
    Regex("node|javascript|typescript|react|vue|web", I) to "logo-nodejs",
    Regex("python|django|flask", I) to "logo-python",
    Regex("design|architect|system", I) to "construct",
    Regex("account|finance|mba|business|odoo|economics", I) to "briefcase",
    Regex("analyst|data|sql|bi\\b", I) to "stats-chart",
    Regex("manager|leader|engineering-manager", I) to "people",
    Regex("language|english|french|spanish|german", I) to "language"
)

/** The JS string hash `(h * 31 + code) | 0` over UTF-16 units, made positive (a Long, as Math.abs of -2^31 is 2^31). */
fun hashOf(s: String): Long {
    var h = 0
    for (ch in s) h = h * 31 + ch.code
    return abs(h.toLong())
}

data class Cover(val from: Color, val to: Color, val icon: String)

fun coverFor(name: String): Cover {
    val (from, to) = GRADIENTS[(hashOf(name) % GRADIENTS.size).toInt()]
    return Cover(hex(from), hex(to), COVER_ICONS.firstOrNull { it.first.containsMatchIn(name) }?.second ?: "book")
}

private val LETTER_OR_DIGIT = Regex("[\\p{L}\\p{N}]")
private val STARTS_WITH_LETTER = Regex("^\\p{L}")

/** Two letters for a cover: "Odoo 19 Developer" is OD, not O1 (which reads as "01"). */
fun initials(name: String): String {
    val all = name.replace(Regex("[-_]"), " ").split(Regex("\\s+")).filter { LETTER_OR_DIGIT.containsMatchIn(it) }
    val lettered = all.filter { STARTS_WITH_LETTER.containsMatchIn(it) }
    val words = lettered.ifEmpty { all }
    fun codePoints(w: String) = w.codePoints().toArray().map { String(Character.toChars(it)) }
    val text = if (words.size >= 2) {
        codePoints(words[0]).first() + codePoints(words[1]).first()
    } else {
        codePoints(words.firstOrNull() ?: "?").take(2).joinToString("")
    }
    return text.uppercase()
}

/** A generated "book cover" for a plan: gradient, icon and initials. */
@Composable
fun PlanCover(name: String, width: Dp = 64.dp, height: Dp = 86.dp) {
    val cover = coverFor(name)
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .size(width, height)
            .shadow(4.dp, shape)
            .gradient(cover.from, cover.to, shape)
            .drawBehind { drawRect(Color(0x22000000), size = Size(5.dp.toPx(), size.height)) }
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(cover.icon, min(52f, (width.value * 0.38f).roundToInt().toFloat()).dp, Color(0xeeffffff))
            Text(
                initials(name),
                color = Color(0xccffffff),
                fontWeight = FontWeight.Black,
                fontSize = min(24f, (width.value * 0.17f).roundToInt().toFloat()).sp,
                letterSpacing = 1.5.sp
            )
        }
    }
}

/**
 * A wide cover for a note or article: its plan's gradient and icon with soft shapes, so notes from one plan look like
 * they belong together. [content] sits on top.
 */
@Composable
fun ArticleCover(seed: String, height: Dp, radiusTop: Dp = 18.dp, content: @Composable BoxScope.() -> Unit = {}) {
    val cover = coverFor(seed)
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .gradient(cover.from, cover.to, RoundedCornerShape(topStart = radiusTop, topEnd = radiusTop))
    ) {
        Box(Modifier.align(Alignment.TopEnd).offset(40.dp, (-50).dp).size(180.dp).background(Color(0x14ffffff), CircleShape))
        Box(Modifier.align(Alignment.BottomStart).offset((-30).dp, 70.dp).size(150.dp).background(Color(0x1a000000), CircleShape))
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 14.dp).clearAndSetSemantics {}) {
            Icon(cover.icon, min(64f, height.value * 0.4f).dp, Color(0x38ffffff))
        }
        content()
    }
}

// --- pace ---

/** "11 Dec 2026" from yyyy-MM-dd, in the phone's language. */
fun dayLabel(day: String): String = LocalDate.parse(day).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

private data class PaceLook(val icon: String, val text: String, val bg: Color, val fg: Color)

/** Target-date status of a plan (the desktop's PaceBadge): a pill, plus the numbers when [detailed]. */
@Composable
fun PaceBadge(pace: Pace?, detailed: Boolean = false) {
    if (pace == null) return
    val c = Tomo.colors
    val dark = c.dark
    fun pick(light: String, darkHex: String) = hex(if (dark) darkHex else light)
    val look = when (pace.status) {
        PaceStatus.ON_TRACK -> PaceLook("checkmark-circle", "On track", pick("#d1fae5", "#064e3b"), pick("#065f46", "#6ee7b7"))
        PaceStatus.DONE -> PaceLook("trophy", "Done", pick("#d1fae5", "#064e3b"), pick("#065f46", "#6ee7b7"))
        PaceStatus.BEHIND -> PaceLook("time", "Behind", pick("#fef3c7", "#78350f"), pick("#92400e", "#fcd34d"))
        PaceStatus.OVERDUE -> PaceLook("alert-circle", "Overdue", pick("#fee2e2", "#7f1d1d"), pick("#991b1b", "#fca5a5"))
        PaceStatus.NO_TOPICS -> PaceLook("calendar-outline", "No topics", c.track, c.text)
    }
    val days = when {
        pace.status == PaceStatus.DONE -> "target ${dayLabel(pace.targetDate)}"
        pace.daysLeft == 0 -> "was due ${dayLabel(pace.targetDate)}"
        pace.daysLeft == 1 -> "due today"
        else -> "${pace.daysLeft} days left"
    }
    val details = buildList {
        if (detailed && pace.status != PaceStatus.DONE && pace.status != PaceStatus.NO_TOPICS) {
            pace.perWeekNeeded?.let { add("need ${jsNumber(it)}/week") }
            add("your pace ${jsNumber(pace.perWeekRecent)}/week (last 4 weeks)")
            pace.projectedFinish?.let { add("at this pace done by ${dayLabel(it)}") }
        }
    }
    FlowRow(
        Modifier.semantics(mergeDescendants = true) { contentDescription = "${look.text}, $days" },
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
        verticalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier.background(look.bg, RoundedCornerShape(999.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(look.icon, 12.dp, look.fg)
            Text(look.text, color = look.fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(days, color = c.muted, fontSize = 12.sp)
        details.forEach { Text("· $it", color = c.muted, fontSize = 12.sp) }
    }
}
