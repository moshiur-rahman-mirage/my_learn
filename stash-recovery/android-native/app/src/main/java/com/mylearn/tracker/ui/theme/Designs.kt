package com.mylearn.tracker.ui.theme

import com.mylearn.tracker.data.prefs.Design

/** The five visual designs (mobile/src/ui/theme.ts DESIGNS): shapes, borders, fonts, navigation style. */
enum class Shadow { NONE, SOFT, HARD }

enum class NavStyle { BAR, FLOATING, PILL, LINE }

/** Bundled head fonts (res/font). */
enum class HeadFont { LITERATA, PLUS_JAKARTA, SPACE_GROTESK, FRAUNCES }

data class Radii(val sm: Int, val md: Int, val card: Int, val lg: Int, val pill: Int)

data class DesignTokens(
    val id: Design,
    val label: String,
    val blurb: String,
    val radius: Radii,
    val borderWidth: Float,
    val shadow: Shadow,
    val headFont: HeadFont,
    val nav: NavStyle,
    /** translucent "glass" surfaces */
    val glass: Boolean
)

object Designs {
    val ALL: Map<Design, DesignTokens> = listOf(
        DesignTokens(
            Design.CLASSIC, "Classic", "Warm paper, the original",
            Radii(
                8,
                12,
                16,
                22,
                999
            ),
            1f, Shadow.NONE, HeadFont.LITERATA, NavStyle.BAR, false
        ),
        DesignTokens(
            Design.AURORA, "Aurora", "Dark glass, violet and blue",
            Radii(
                10,
                14,
                22,
                28,
                999
            ),
            1f, Shadow.NONE, HeadFont.PLUS_JAKARTA, NavStyle.PILL, true
        ),
        DesignTokens(
            Design.SAGE, "Sage", "Soft pastels, calm",
            Radii(
                12,
                18,
                26,
                32,
                999
            ),
            0f, Shadow.SOFT, HeadFont.PLUS_JAKARTA, NavStyle.FLOATING, false
        ),
        DesignTokens(
            Design.PLAYFUL, "Playful", "Bold outlines, bright colours",
            Radii(
                10,
                14,
                18,
                22,
                999
            ),
            2.5f, Shadow.HARD, HeadFont.SPACE_GROTESK, NavStyle.BAR, false
        ),
        DesignTokens(
            Design.EDITORIAL, "Editorial", "Black, white, one coral accent",
            Radii(
                2,
                2,
                0,
                0,
                4
            ),
            1f, Shadow.NONE, HeadFont.FRAUNCES, NavStyle.LINE, false
        )
    ).associateBy { it.id }

    fun of(design: Design): DesignTokens = ALL[design] ?: ALL.getValue(Design.CLASSIC)
}
