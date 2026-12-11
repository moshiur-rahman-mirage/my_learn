package com.mylearn.tracker.data.prefs

import com.mylearn.tracker.data.db.Db
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * One preference: its name in app_meta (after `pref_`), how to read it from [Prefs], and how to put a
 * parsed value back. Ported from `parse` / `loadPrefs` / `savePref` in mobile/src/state/prefs.ts.
 */
class Pref<T : Any> internal constructor(
    val name: String,
    internal val get: (Prefs) -> T,
    internal val set: (Prefs, T) -> Prefs,
    /** the stored text back to a value; null when it is junk (then the default stays) */
    internal val parse: (String) -> T?,
    internal val format: (T) -> String
)

object PrefKeys {
    private const val KEY = "pref_"

    private inline fun <reified E> option(
        name: String,
        noinline get: (Prefs) -> E,
        noinline set: (Prefs, E) -> Prefs
    ): Pref<E>
        where E : Enum<E>, E : Option =
        Pref(name, get, set, { raw -> enumValues<E>().firstOrNull { it.wire == raw } }, { it.wire })

    /** Positive numbers only, as `Number(raw) > 0` in the TS. */
    private fun number(name: String, get: (Prefs) -> Double, set: (Prefs, Double) -> Prefs): Pref<Double> =
        Pref(name, get, set, { raw -> raw.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 } }, ::jsNumber)

    private val VOICE = Regex("""^[\w .:@/+#-]{0,160}$""")

    val theme = option("theme", Prefs::theme) { p, v -> p.copy(theme = v) }
    val accent = option("accent", Prefs::accent) { p, v -> p.copy(accent = v) }
    val design = option("design", Prefs::design) { p, v -> p.copy(design = v) }
    val readingFont = option("readingFont", Prefs::readingFont) { p, v -> p.copy(readingFont = v) }
    val textScale = number("textScale", Prefs::textScale) { p, v -> p.copy(textScale = v) }
    val lineHeight = number("lineHeight", Prefs::lineHeight) { p, v -> p.copy(lineHeight = v) }
    val readingTheme = option("readingTheme", Prefs::readingTheme) { p, v -> p.copy(readingTheme = v) }
    val dailyGoal = number("dailyGoal", Prefs::dailyGoal) { p, v -> p.copy(dailyGoal = v) }
    val speechRate = number("speechRate", Prefs::speechRate) { p, v -> p.copy(speechRate = v) }
    val speechVoice =
        Pref("speechVoice", Prefs::speechVoice, { p, v -> p.copy(speechVoice = v) }, { raw -> raw.takeIf(VOICE::matches) }, { it })
    val importPrompt =
        Pref("importPrompt", Prefs::importPrompt, { p, v -> p.copy(importPrompt = v) }, { raw -> raw.take(8000) }, { it.take(8000) })
    val llmPrompt =
        Pref("llmPrompt", Prefs::llmPrompt, { p, v -> p.copy(llmPrompt = v) }, { raw -> raw.take(60000) }, { it.take(60000) })
    val bookFlow = option("bookFlow", Prefs::bookFlow) { p, v -> p.copy(bookFlow = v) }
    val bookJustify = option("bookJustify", Prefs::bookJustify) { p, v -> p.copy(bookJustify = v) }
    val bookMargin = option("bookMargin", Prefs::bookMargin) { p, v -> p.copy(bookMargin = v) }
    val bookInfoLine = option("bookInfoLine", Prefs::bookInfoLine) { p, v -> p.copy(bookInfoLine = v) }
    val bookCrop = option("bookCrop", Prefs::bookCrop) { p, v -> p.copy(bookCrop = v) }

    val ALL: List<Pref<*>> = listOf(
        theme, accent, design, readingFont, textScale, lineHeight, readingTheme, dailyGoal, speechRate, speechVoice, importPrompt,
        llmPrompt, bookFlow, bookJustify, bookMargin, bookInfoLine, bookCrop
    )
    private val byName = ALL.associateBy { it.name }

    fun load(db: Db): Prefs {
        var prefs = Prefs.DEFAULT
        for (row in db.all("SELECT key, value FROM app_meta WHERE key LIKE 'pref\\_%' ESCAPE '\\'")) {
            val pref = byName[row.string("key").removePrefix(KEY)] ?: continue
            prefs = apply(prefs, pref, row.stringOrNull("value") ?: continue)
        }
        return prefs
    }

    fun <T : Any> save(db: Db, pref: Pref<T>, value: T) {
        db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf(KEY + pref.name, pref.format(value)))
    }

    private fun <T : Any> apply(prefs: Prefs, pref: Pref<T>, raw: String): Prefs = pref.parse(raw)?.let { pref.set(prefs, it) } ?: prefs

    /** A number written as JavaScript's String(n) does (1 not 1.0), so stored values look as they always did. */
    internal fun jsNumber(n: Double): String = if (n == Math.rint(n) && kotlin.math.abs(n) < 1e15) n.toLong().toString() else n.toString()
}

/**
 * The preferences as app state (the zustand store `usePrefs`): load once, then every change updates the
 * state at once and is written to the database. Database calls block; use from a background thread.
 */
class PrefsStore(private val dbOf: () -> Db) {
    /** A fixed connection (tests). The app passes a provider: a restore closes and reopens the database. */
    constructor(db: Db) : this({ db })

    private val state = MutableStateFlow(Prefs.DEFAULT)
    private var loaded = false

    val prefs: StateFlow<Prefs> = state.asStateFlow()

    fun load(): Prefs {
        val p = PrefKeys.load(dbOf())
        state.value = p
        loaded = true
        return p
    }

    val isLoaded: Boolean get() = loaded

    fun <T : Any> set(pref: Pref<T>, value: T) {
        state.update { pref.set(it, value) }
        PrefKeys.save(dbOf(), pref, value)
    }
}
