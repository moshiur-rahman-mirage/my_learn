package com.mylearn.tracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.R
import com.mylearn.tracker.data.prefs.Prefs
import com.mylearn.tracker.data.prefs.ThemeMode

/** "#rrggbb" to a Compose colour. */
fun hex(s: String): Color = Color(0xff000000 or s.removePrefix("#").toLong(16))

/** The palette as Compose colours (useColors() in the TS). */
@Immutable
data class AppColors(
    val dark: Boolean,
    val bg: Color,
    val card: Color,
    val border: Color,
    val text: Color,
    val muted: Color,
    val faint: Color,
    val track: Color,
    val danger: Color,
    val warn: Color,
    val link: Color,
    val must: Color,
    val should: Color,
    val nice: Color,
    val hero: Color,
    val heroText: Color,
    val heroMuted: Color,
    val primary: Color,
    val primaryText: Color,
    val chipOn: Color,
    val done: Color,
    val heroAccent: Color,
    val gradient: List<Color>,
    val tiles: List<Pair<Color, Color>>,
    val shadowColor: Color
) {
    companion object {
        fun of(p: Palette, dark: Boolean) = AppColors(
            dark, hex(p.bg), hex(p.card), hex(p.border), hex(p.text), hex(p.muted), hex(p.faint), hex(p.track), hex(p.danger),
            hex(p.warn), hex(p.link), hex(p.must), hex(p.should), hex(p.nice), hex(p.hero), hex(p.heroText), hex(p.heroMuted),
            hex(p.primary), hex(p.primaryText), hex(p.chipOn), hex(p.done), hex(p.heroAccent), p.gradient.map(::hex),
            p.tiles.map { hex(it.bg) to hex(it.fg) }, hex(p.shadowColor)
        )
    }
}

/** The bundled faces (mobile/src/ui/theme.ts SERIF, SERIF_TEXT and the designs' head fonts). */
object Fonts {
    val literata = FontFamily(Font(R.font.literata_regular, FontWeight.Normal), Font(R.font.literata_bold, FontWeight.Bold))
    val serifText = FontFamily(Font(R.font.literata_regular, FontWeight.Normal))
    val serif = FontFamily(Font(R.font.literata_bold, FontWeight.Bold))
    val plusJakarta = FontFamily(Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold))
    val spaceGrotesk = FontFamily(Font(R.font.space_grotesk_bold, FontWeight.Bold))
    val fraunces = FontFamily(Font(R.font.fraunces_bold, FontWeight.Bold))

    fun head(f: HeadFont): FontFamily = when (f) {
        HeadFont.LITERATA -> serif
        HeadFont.PLUS_JAKARTA -> plusJakarta
        HeadFont.SPACE_GROTESK -> spaceGrotesk
        HeadFont.FRAUNCES -> fraunces
    }
}

/**
 * The type scale (theme.ts `type`): content you read is set in the serif / head font, the interface in the
 * system sans. Add the colour where used.
 */
@Immutable
data class TypeScale(
    val display: TextStyle,
    val title: TextStyle,
    val bookTitle: TextStyle,
    val heading: TextStyle,
    val body: TextStyle,
    val caption: TextStyle,
    val overline: TextStyle
) {
    companion object {
        fun of(d: DesignTokens): TypeScale {
            val head = Fonts.head(d.headFont)
            return TypeScale(
                display = TextStyle(fontFamily = head, fontSize = 30.sp, lineHeight = 36.sp),
                title = TextStyle(fontFamily = head, fontSize = 22.sp, lineHeight = 28.sp),
                bookTitle = TextStyle(fontFamily = head, fontSize = 17.sp, lineHeight = 22.sp),
                heading = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
                body = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
                caption = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
                overline = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
            )
        }
    }
}

/** Spacing (theme.ts `space`). */
object Space {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp
}

val LocalColors = staticCompositionLocalOf { AppColors.of(Palettes.colorsFor(false, Prefs.DEFAULT.accent), false) }
val LocalDesign = staticCompositionLocalOf { Designs.of(Prefs.DEFAULT.design) }
val LocalType = staticCompositionLocalOf { TypeScale.of(Designs.of(Prefs.DEFAULT.design)) }

/** Shortcuts used by every screen: `Tomo.colors.text`, `Tomo.design.radius.card`, `Tomo.type.title`. */
object Tomo {
    val colors: AppColors
        @Composable @ReadOnlyComposable
        get() = LocalColors.current
    val design: DesignTokens
        @Composable @ReadOnlyComposable
        get() = LocalDesign.current
    val type: TypeScale
        @Composable @ReadOnlyComposable
        get() = LocalType.current
}

private val RN_TEXT = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
private val RN_TYPOGRAPHY = androidx.compose.material3.Typography(bodyLarge = RN_TEXT, bodyMedium = RN_TEXT)

/** Whether the app is dark: an explicit Light / Dark overrides the system setting (PrefsLoader.tsx). */
@Composable
fun isDark(theme: ThemeMode): Boolean = when (theme) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

/** The app theme for the given preferences: colours, design tokens, type scale, and a matching Material theme. */
@Composable
fun TomoTheme(prefs: Prefs, content: @Composable () -> Unit) {
    val dark = isDark(prefs.theme)
    val colors = remember(dark, prefs.accent, prefs.design) { AppColors.of(Palettes.colorsFor(dark, prefs.accent, prefs.design), dark) }
    val design = Designs.of(prefs.design)
    val typeScale = remember(design) { TypeScale.of(design) }
    val material = if (dark) {
        darkColorScheme(
            primary = colors.primary, onPrimary = colors.primaryText, background = colors.bg, onBackground = colors.text,
            surface = colors.card, onSurface = colors.text, onSurfaceVariant = colors.muted, outline = colors.border, error = colors.danger,
            primaryContainer = colors.chipOn, surfaceVariant = colors.card
        )
    } else {
        lightColorScheme(
            primary = colors.primary, onPrimary = colors.primaryText, background = colors.bg, onBackground = colors.text,
            surface = colors.card, onSurface = colors.text, onSurfaceVariant = colors.muted, outline = colors.border, error = colors.danger,
            primaryContainer = colors.chipOn, surfaceVariant = colors.card
        )
    }
    CompositionLocalProvider(LocalColors provides colors, LocalDesign provides design, LocalType provides typeScale) {
        // React Native's unstyled <Text> is 14 with no letter spacing; Material's default body style is 16 with 0.5 spacing
        MaterialTheme(colorScheme = material, typography = RN_TYPOGRAPHY, content = content)
    }
}
