package com.mylearn.tracker.data.prefs

/**
 * Appearance and reading preferences of THIS phone, ported from mobile/src/state/prefs.ts. Kept in
 * app_meta as `pref_<name>` (never synced: the desktop may well want another theme). Each option's
 * [Option.wire] is the text stored, the same as the React Native app stored, so settings carry over.
 */
sealed interface Option {
    val wire: String
}

enum class ThemeMode(override val wire: String) : Option { SYSTEM("system"), LIGHT("light"), DARK("dark") }

enum class ReadingFont(override val wire: String) : Option { SANS("sans"), SERIF("serif"), MONO("mono") }

enum class ReadingTheme(override val wire: String) : Option { AUTO("auto"), PAPER("paper"), SEPIA("sepia"), NIGHT("night") }

enum class Accent(override val wire: String) : Option { TEAL("teal"), BLUE("blue"), GREEN("green"), AMBER("amber"), VIOLET("violet") }

enum class Design(override val wire: String) : Option {
    CLASSIC("classic"),
    AURORA("aurora"),
    SAGE("sage"),
    PLAYFUL("playful"),
    EDITORIAL("editorial")
}

enum class BookFlow(override val wire: String) : Option { PAGINATED("paginated"), SCROLLED("scrolled") }

enum class BookMargin(override val wire: String) : Option { NARROW("narrow"), NORMAL("normal"), WIDE("wide") }

enum class OnOff(override val wire: String) : Option { OFF("off"), ON("on") }

data class Prefs(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    /** the one accent colour of the app */
    val accent: Accent = Accent.GREEN,
    /** the visual design (layout, shapes, fonts, palette) */
    val design: Design = Design.CLASSIC,
    val readingFont: ReadingFont = ReadingFont.SERIF,
    /** multiplies the reading text size (1 = 17px in the reader) */
    val textScale: Double = 1.0,
    /** reading line height */
    val lineHeight: Double = 1.7,
    val readingTheme: ReadingTheme = ReadingTheme.AUTO,
    /** learning actions a day (ticks + reviews + cards) that count as "goal reached" */
    val dailyGoal: Double = 10.0,
    /** read-aloud speed (1 = normal) */
    val speechRate: Double = 1.0,
    /** read-aloud voice identifier ('' = the phone's default voice) */
    val speechVoice: String = "",
    /** the text to give an AI assistant so it writes a CSV this app can import; empty = the built-in prompt */
    val importPrompt: String = "",
    /** Settings → "Share LLM prompt": the user's own edited prompt file text; empty = the built-in prompt + sample */
    val llmPrompt: String = "",
    /** books: turn pages, or scroll */
    val bookFlow: BookFlow = BookFlow.PAGINATED,
    /** books: justified text */
    val bookJustify: OnOff = OnOff.OFF,
    /** books: side margins */
    val bookMargin: BookMargin = BookMargin.NORMAL,
    /** books: the small clock / battery / time-left line at the bottom */
    val bookInfoLine: OnOff = OnOff.ON,
    /** PDFs: crop the white page margins */
    val bookCrop: OnOff = OnOff.OFF
) {
    companion object {
        val DEFAULT = Prefs()
        val TEXT_SCALES = listOf(0.85, 1.0, 1.15, 1.3, 1.5)
        val LINE_HEIGHTS = listOf(1.45, 1.7, 2.0)
        val SPEECH_RATES = listOf(0.75, 1.0, 1.25, 1.5, 2.0)
        val DAILY_GOALS = listOf(5.0, 10.0, 20.0, 30.0)
    }
}
