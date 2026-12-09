package com.mylearn.tracker.ui.components

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The glyph map holds only the icons the app uses: every icon name written in the app's code must be in it. */
class IconNamesTest {
    // Icon("name", ...), icon = "name", and the bottom bar's tab icons ("home", "home-outline")
    private val uses = listOf(
        Regex("""\bIcon\(\s*"([a-z0-9-]+)""""),
        Regex("""\bicon\s*=\s*"([a-z0-9-]+)""""),
        Regex("""HeaderIconButton\(\s*"([a-z0-9-]+)""""),
        Regex("""SheetAction\(\s*"[^"]*",\s*"([a-z0-9-]+)""""),
        Regex("""SwipeSide\(\s*"([a-z0-9-]+)""""),
        Regex("""NavArrow\(\s*"([a-z0-9-]+)""""),
        Regex("""PaceLook\(\s*"([a-z0-9-]+)"""")
    )

    @Test
    fun `every icon the code names is in the glyph map`() {
        val root = File("src/main/java")
        assertTrue(root.isDirectory, "run from the app module")
        val names = root.walkTopDown().filter { it.extension == "kt" }.flatMap { f ->
            val text = f.readText()
            uses.flatMap { re -> re.findAll(text).map { it.groupValues[1] to f.name } }
        }.toList()
        val tabs = com.mylearn.tracker.ui.nav.Tab.entries.flatMap { listOf(it.on to "BottomNav.kt", it.off to "BottomNav.kt") }
        assertTrue(names.isNotEmpty())
        val covers = COVER_ICONS.map { it.second to "Fancy.kt" } + ("book" to "Fancy.kt")
        val missing = (names + tabs + covers).filter { it.first !in ION_GLYPHS }.distinct()
        assertEquals(emptyList<Pair<String, String>>(), missing)
    }
}
