package com.mylearn.tracker.ui.theme

import com.mylearn.tracker.data.prefs.Accent
import com.mylearn.tracker.data.prefs.Design
import kotlin.math.pow
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Port of mobile/test/palette.test.ts: palette readability (WCAG) and the design palettes. */
class PaletteTest {
    private fun luminance(hex: String): Double {
        val (r, g, b) = listOf(1, 3, 5).map { hex.substring(it, it + 2).toInt(16) / 255.0 }
            .map { c -> if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun contrast(a: String, b: String): Double {
        val (x, y) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (x + 0.05) / (y + 0.05)
    }

    private fun atLeast(min: Double, a: String, b: String, what: String) =
        assertTrue(contrast(a, b) >= min, "$what: $a on $b is ${"%.2f".format(contrast(a, b))}, needs $min")

    @Test
    fun `classic palettes meet WCAG for every accent`() {
        for (dark in listOf(false, true)) {
            for (accent in Accent.entries) {
                val c = Palettes.colorsFor(dark, accent)
                val w = "${if (dark) "dark" else "light"} $accent"
                atLeast(7.0, c.text, c.bg, "$w text/bg")
                atLeast(7.0, c.text, c.card, "$w text/card")
                atLeast(4.5, c.muted, c.card, "$w muted/card")
                atLeast(4.5, c.primaryText, c.primary, "$w primaryText/primary")
                atLeast(3.0, c.primary, c.card, "$w primary/card")
                atLeast(7.0, c.heroText, c.hero, "$w heroText/hero")
                atLeast(4.5, c.heroAccent, c.hero, "$w heroAccent/hero")
            }
        }
    }

    @Test
    fun `dark mode is soft`() {
        val c = Palettes.colorsFor(true, Accent.TEAL)
        assertNotEquals("#ffffff", c.text)
        assertNotEquals("#000000", c.bg)
        assertTrue(contrast(c.text, c.bg) < 21)
    }

    @Test
    fun `design palettes`() {
        val hexRe = Regex("^#[0-9a-f]{6}$", RegexOption.IGNORE_CASE)
        for (design in Design.entries) {
            for (dark in listOf(false, true)) {
                val c = Palettes.colorsFor(dark, Accent.GREEN, design)
                val w = "${if (dark) "dark" else "light"} $design"
                atLeast(7.0, c.text, c.bg, "$w text/bg")
                atLeast(7.0, c.text, c.card, "$w text/card")
                atLeast(4.5, c.muted, c.card, "$w muted/card")
                atLeast(4.5, c.muted, c.bg, "$w muted/bg")
                atLeast(3.0, c.faint, c.bg, "$w faint/bg")
                atLeast(3.0, c.faint, c.card, "$w faint/card")
                atLeast(1.25, c.track, c.bg, "$w track/bg")
                atLeast(1.25, c.track, c.card, "$w track/card")
                atLeast(4.5, c.primaryText, c.primary, "$w primaryText/primary")
                atLeast(3.0, c.primary, c.card, "$w primary/card")
                atLeast(4.5, c.heroText, c.hero, "$w heroText/hero")
                atLeast(3.0, c.heroAccent, c.hero, "$w heroAccent/hero")
                assertTrue(c.tiles.size == 3)
                c.tiles.forEach { atLeast(3.0, it.fg, it.bg, "$w tile") }
                (
                    listOf(c.bg, c.card, c.border, c.text, c.primary, c.hero, c.chipOn, c.done, c.shadowColor) + c.gradient +
                        c.tiles.flatMap { listOf(it.bg, it.fg) }
                    )
                    .forEach { assertTrue(hexRe.matches(it), "$w $it") }
            }
        }
    }

    @Test
    fun `non-classic designs ignore the accent, classic follows it`() {
        assertTrue(Palettes.colorsFor(false, Accent.TEAL, Design.SAGE) == Palettes.colorsFor(false, Accent.VIOLET, Design.SAGE))
        assertNotEquals(Palettes.colorsFor(false, Accent.TEAL).primary, Palettes.colorsFor(false, Accent.VIOLET).primary)
    }
}
