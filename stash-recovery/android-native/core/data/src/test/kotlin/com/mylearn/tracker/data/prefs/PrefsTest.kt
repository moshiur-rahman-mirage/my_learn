package com.mylearn.tracker.data.prefs

import com.mylearn.tracker.data.db.Row
import com.mylearn.tracker.data.db.TestDb
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Port of mobile/test/prefs.test.ts: preferences (local, never synced). */
class PrefsTest {
    @Test
    fun `defaults, saves and reloads`() {
        val db = TestDb.migrated()
        assertEquals(Prefs.DEFAULT, PrefKeys.load(db))
        PrefKeys.save(db, PrefKeys.theme, ThemeMode.DARK)
        PrefKeys.save(db, PrefKeys.textScale, 1.3)
        PrefKeys.save(db, PrefKeys.readingFont, ReadingFont.MONO)
        assertEquals(
            Prefs.DEFAULT.copy(theme = ThemeMode.DARK, textScale = 1.3, readingFont = ReadingFont.MONO),
            PrefKeys.load(db)
        )
    }

    @Test
    fun `ignores junk values and unknown keys`() {
        val db = TestDb.migrated()
        db.run("INSERT INTO app_meta (key, value) VALUES ('pref_theme', 'purple'), ('pref_textScale', 'abc'), ('pref_unknown', 'x')")
        assertEquals(Prefs.DEFAULT, PrefKeys.load(db))
    }

    @Test
    fun `are not recorded for sync`() {
        val db = TestDb.migrated()
        PrefKeys.save(db, PrefKeys.theme, ThemeMode.LIGHT)
        assertEquals(Row(mapOf("n" to 0L)), db.first("SELECT COUNT(*) AS n FROM sync_change"))
    }

    @Test
    fun `reads what the React Native app stored, and stores it the same way`() {
        val db = TestDb.migrated()
        // as String(value) in prefs.ts wrote them
        db.run(
            """INSERT INTO app_meta (key, value) VALUES ('pref_dailyGoal', '20'), ('pref_lineHeight', '1.45'),
               ('pref_speechVoice', 'en-us-x-iol-local'), ('pref_bookCrop', 'on'), ('pref_speechRate', '-1'), ('pref_speechVoice2', 'x')"""
        )
        assertEquals(
            Prefs.DEFAULT.copy(dailyGoal = 20.0, lineHeight = 1.45, speechVoice = "en-us-x-iol-local", bookCrop = OnOff.ON),
            PrefKeys.load(db)
        )
        PrefKeys.save(db, PrefKeys.dailyGoal, 30.0)
        PrefKeys.save(db, PrefKeys.textScale, 1.15)
        assertEquals("30", db.first("SELECT value FROM app_meta WHERE key = 'pref_dailyGoal'")!!.string("value"))
        assertEquals("1.15", db.first("SELECT value FROM app_meta WHERE key = 'pref_textScale'")!!.string("value"))
    }

    @Test
    fun `a voice name with odd characters is refused`() {
        val db = TestDb.migrated()
        db.run("INSERT INTO app_meta (key, value) VALUES ('pref_speechVoice', 'bad<script>')")
        assertEquals("", PrefKeys.load(db).speechVoice)
    }

    @Test
    fun `the store updates its state and the database`() {
        val db = TestDb.migrated()
        val store = PrefsStore(db)
        store.load()
        store.set(PrefKeys.accent, Accent.VIOLET)
        assertEquals(Accent.VIOLET, store.prefs.value.accent)
        assertEquals(Accent.VIOLET, PrefKeys.load(db).accent)
    }
}
