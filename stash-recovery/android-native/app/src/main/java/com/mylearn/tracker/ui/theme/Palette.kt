package com.mylearn.tracker.ui.theme

import com.mylearn.tracker.data.prefs.Accent
import com.mylearn.tracker.data.prefs.Design

/**
 * A calm, reading-first palette (mobile/src/ui/palette.ts): warm paper by day, soft ink at night (never
 * pure white on black), and one accent the user chooses in Settings. Colour is kept for meaning:
 * progress, done, the thing to tap. Colours are "#rrggbb" strings, so this file is plain Kotlin
 * (tested on the JVM); Compose reads them through [AppColors].
 */
data class Tile(val bg: String, val fg: String)

data class Palette(
    val bg: String,
    val card: String,
    val border: String,
    val text: String,
    val muted: String,
    val faint: String,
    val track: String,
    val danger: String,
    val warn: String,
    val link: String,
    val must: String,
    val should: String,
    val nice: String,
    /** the dark feature surfaces (Continue reading, focus timer) */
    val hero: String,
    val heroText: String,
    val heroMuted: String,
    val primary: String,
    val primaryText: String,
    /** soft tinted background for selected chips, banners, icon circles */
    val chipOn: String,
    /** completed / progress fill */
    val done: String,
    /** the accent as it reads on the dark hero cards (always the soft dark-mode shade) */
    val heroAccent: String,
    /** hero card gradient (classic: flat, both stops the hero colour) */
    val gradient: List<String>,
    /** three tinted tiles (stat tiles, quick actions) */
    val tiles: List<Tile>,
    val shadowColor: String
)

private data class Base(
    val bg: String,
    val card: String,
    val border: String,
    val text: String,
    val muted: String,
    val faint: String,
    val track: String,
    val danger: String,
    val warn: String,
    val link: String,
    val must: String,
    val should: String,
    val nice: String,
    val hero: String,
    val heroText: String,
    val heroMuted: String
)

data class AccentShades(val primary: String, val primaryText: String, val chipOn: String)

data class AccentDef(val label: String, val light: AccentShades, val dark: AccentShades)

object Palettes {
    private val lightBase = Base(
        bg = "#f7f5f0", card = "#ffffff", border = "#e9e4da", text = "#1c1a17", muted = "#6b645a", faint = "#968d80",
        track = "#e0d8c8", danger = "#c62828", warn = "#b45309", link = "#047857", must = "#c62828", should = "#b45309",
        nice = "#0369a1", hero = "#22201c", heroText = "#f7f5f0", heroMuted = "#b8b0a4"
    )

    private val darkBase = Base(
        bg = "#131211", card = "#1d1c1a", border = "#2d2b28", text = "#ece8e1", muted = "#a8a196", faint = "#79736a",
        track = "#34312e", danger = "#f87171", warn = "#fbbf24", link = "#34d399", must = "#f87171", should = "#fbbf24",
        nice = "#38bdf8", hero = "#262421", heroText = "#f3efe8", heroMuted = "#b0a89c"
    )

    private const val CLASSIC_SHADOW = "#000000"

    /** Each accent: light mode, dark mode. */
    val ACCENTS: Map<Accent, AccentDef> = mapOf(
        Accent.TEAL to AccentDef("Teal", AccentShades("#087f8c", "#ffffff", "#ddf4f2"), AccentShades("#62d3c8", "#092523", "#153835")),
        Accent.BLUE to AccentDef("Blue", AccentShades("#315fc1", "#ffffff", "#e5edff"), AccentShades("#96b5ff", "#101d38", "#1b2b47")),
        Accent.GREEN to AccentDef("Green", AccentShades("#047857", "#ffffff", "#d1fae5"), AccentShades("#10b981", "#062e1b", "#064e3b")),
        Accent.AMBER to AccentDef("Amber", AccentShades("#9c570d", "#ffffff", "#f8ecdc"), AccentShades("#efb96d", "#2a1c0c", "#382a1b")),
        Accent.VIOLET to AccentDef("Violet", AccentShades("#6852c6", "#ffffff", "#eeebff"), AccentShades("#b7a9ff", "#21183f", "#292445"))
    )

    private fun mk(
        b: Base,
        primary: String,
        primaryText: String,
        chipOn: String,
        done: String,
        heroAccent: String,
        gradient: List<String>,
        shadowColor: String,
        tiles: List<Tile>
    ) = Palette(
        b.bg, b.card, b.border, b.text, b.muted, b.faint, b.track, b.danger, b.warn, b.link, b.must, b.should, b.nice,
        b.hero, b.heroText, b.heroMuted, primary, primaryText, chipOn, done, heroAccent, gradient, tiles, shadowColor
    )

    private fun base(vararg c: String) =
        Base(c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7], c[8], c[9], c[10], c[11], c[12], c[13], c[14], c[15])

    /** Palettes of the non-classic designs: they bring their own accent, so the accent pref is ignored. Light to dark. */
    private val DESIGN_PALETTES: Map<Design, Pair<Palette, Palette>> = mapOf(
        Design.AURORA to Pair(
            mk(
                base(
                    "#f3f1ff", "#ffffff", "#dcd8f5", "#1a1838", "#5c5a85", "#8a87b2", "#d7d1f7", "#c62850",
                    "#b45309", "#5a3fd6", "#c62850", "#b45309", "#0369a1", "#4631c9", "#ffffff", "#d0c9f5"
                ),
                "#6a4cf0", "#ffffff", "#ebe6ff", "#6a4cf0", "#d6ccff", listOf("#6a4cf0", "#2f6fe0"), "#4631c9",
                listOf(Tile("#ebe6ff", "#5b3fd6"), Tile("#e0ecff", "#2a5bc4"), Tile("#dff5f7", "#0e7490"))
            ),
            mk(
                base(
                    "#0a0b1a", "#14162e", "#262a52", "#eceefc", "#9aa0c8", "#6e749c", "#272b51", "#ff7a93",
                    "#fbbf24", "#8fbaff", "#ff7a93", "#fbbf24", "#7fd0ff", "#3a2c9e", "#ffffff", "#c4c0f0"
                ),
                "#9b85ff", "#12082e", "#272255", "#9b85ff", "#d6ccff", listOf("#5b3df5", "#2563eb"), "#000000",
                listOf(Tile("#221f4d", "#b9a9ff"), Tile("#1a2b55", "#8fbaff"), Tile("#163a4a", "#7fe0e8"))
            )
        ),
        Design.SAGE to Pair(
            mk(
                base(
                    "#f4f1e9", "#ffffff", "#e6e1d4", "#26302b", "#5f6b64", "#808e86", "#dbd4c2", "#b93b3b",
                    "#a8560f", "#3f7a57", "#b93b3b", "#a8560f", "#2b6f8f", "#3d6350", "#fbf8ef", "#c8d8cd"
                ),
                "#4f7a63", "#ffffff", "#dfeadf", "#4f7a63", "#bfe3cb", listOf("#5a8a70", "#3d6350"), "#3d6350",
                listOf(Tile("#fde6d6", "#9a4a1c"), Tile("#e7e2f8", "#5a49a8"), Tile("#d8efe2", "#2f6b4a"))
            ),
            mk(
                base(
                    "#121a16", "#1b2520", "#2a3730", "#e8efe9", "#a2b2a8", "#74857b", "#2c3a33", "#f08a8a",
                    "#f0b45a", "#8fc4a3", "#f08a8a", "#f0b45a", "#7cc0dc", "#2d4a3b", "#f2f7f3", "#b5c9bc"
                ),
                "#8fc4a3", "#0f2318", "#243a2e", "#8fc4a3", "#b5e0c3", listOf("#3b6350", "#2d4a3b"), "#000000",
                listOf(Tile("#3a2c22", "#f2b88c"), Tile("#2c2943", "#c3b8f2"), Tile("#1f3a2c", "#a6dcb8"))
            )
        ),
        Design.PLAYFUL to Pair(
            mk(
                base(
                    "#fffaf0", "#ffffff", "#161616", "#161616", "#5a5348", "#8f8778", "#e8dcbf", "#c8102e",
                    "#a8560f", "#1f5fd6", "#c8102e", "#a8560f", "#1f5fd6", "#ffd23f", "#161616", "#4a4230"
                ),
                "#d81b5e", "#ffffff", "#ffe0ec", "#0f9d6b", "#b3123f", listOf("#ffd23f", "#ffb340"), "#161616",
                listOf(Tile("#ffd23f", "#161616"), Tile("#ff8fb1", "#161616"), Tile("#8ecbff", "#161616"))
            ),
            mk(
                base(
                    "#1a1612", "#26201a", "#f3e9d2", "#f6efe0", "#b8ad98", "#8a8070", "#3c3329", "#ff7a8a",
                    "#ffb347", "#8ecbff", "#ff7a8a", "#ffb347", "#8ecbff", "#ffd23f", "#161616", "#4a4230"
                ),
                "#ff6b9c", "#1a0a10", "#4a2a38", "#3fcf9a", "#b3123f", listOf("#ffd23f", "#ffb340"), "#f3e9d2",
                listOf(Tile("#ffd23f", "#161616"), Tile("#ff8fb1", "#161616"), Tile("#8ecbff", "#161616"))
            )
        ),
        Design.EDITORIAL to Pair(
            mk(
                base(
                    "#fafaf8", "#fafaf8", "#e4e4df", "#111111", "#5b5b55", "#8d8d86", "#dcdcd5", "#b3261e",
                    "#a8560f", "#d93a18", "#b3261e", "#a8560f", "#1f5f8b", "#111111", "#fafaf8", "#b5b5ae"
                ),
                "#d93a18", "#ffffff", "#f6e3de", "#d93a18", "#ff7a5c", listOf("#111111", "#111111"), "#111111",
                List(3) { Tile("#f6e3de", "#d93a18") }
            ),
            mk(
                base(
                    "#0d0d0c", "#0d0d0c", "#2b2b28", "#f2f2ee", "#a3a39b", "#76766f", "#292926", "#ff8a80",
                    "#f0b45a", "#ff6a4a", "#ff8a80", "#f0b45a", "#7cb8e0", "#1a1a18", "#f2f2ee", "#a3a39b"
                ),
                "#ff6a4a", "#1a0a05", "#2e1b16", "#ff6a4a", "#ff8a6e", listOf("#1a1a18", "#1a1a18"), "#000000",
                List(3) { Tile("#2e1b16", "#ff6a4a") }
            )
        )
    )

    private val cache = HashMap<Triple<Boolean, Accent, Design>, Palette>()

    /** The colours for a scheme, accent and design; the same object is returned each time. */
    fun colorsFor(dark: Boolean, accent: Accent, design: Design = Design.CLASSIC): Palette = synchronized(cache) {
        cache.getOrPut(Triple(dark, accent, design)) {
            DESIGN_PALETTES[design]?.let { if (dark) it.second else it.first } ?: run {
                val b = if (dark) darkBase else lightBase
                val a = ACCENTS[accent] ?: ACCENTS.getValue(Accent.TEAL)
                val shades = if (dark) a.dark else a.light
                mk(
                    b, shades.primary, shades.primaryText, shades.chipOn, done = shades.primary, heroAccent = a.dark.primary,
                    gradient = listOf(b.hero, b.hero), shadowColor = CLASSIC_SHADOW,
                    tiles = List(3) {
                        Tile(shades.chipOn, shades.primary)
                    }
                )
            }
        }
    }
}
