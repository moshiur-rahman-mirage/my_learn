package com.mylearn.tracker.platform

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/** Port of test/readAloudQueue.test.ts. */
class ReadAloudTest {
    private class Spoken(val text: String, val onDone: () -> Unit)

    private val spoken = mutableListOf<Spoken>()
    private val audio = AudioSources()
    private val engine = object : SpeechEngine {
        override fun speak(text: String, rate: Double, voice: String, onStart: () -> Unit, onDone: () -> Unit, onError: () -> Unit) {
            spoken += Spoken(text, onDone)
        }

        override fun stop() {
            spoken.clear()
        }
    }
    private lateinit var aloud: ReadAloud

    private val long = (0 until 6).joinToString("\n") { "Paragraph $it ${"word ".repeat(110)}" }

    @BeforeEach
    fun setUp() {
        spoken.clear()
        aloud = ReadAloud(engine, { "" }, audio)
    }

    @Test
    fun `queues the next pieces while the first plays, so a slow engine has no gap`() {
        aloud.speak(long, { 1.0 }, {})
        assertEquals(3, spoken.size) // the one playing + 2 ahead
        assertTrue(spoken[0].text.contains("Paragraph 0"))
        spoken[0].onDone()
        assertEquals(1, aloud.state.value.index)
        assertEquals(4, spoken.size) // one more queued as one finished
    }

    @Test
    fun `reports the end once, after the last piece`() {
        var done = 0
        aloud.speak("Short text.", { 1.0 }, { done++ })
        assertEquals(1, spoken.size)
        spoken[0].onDone()
        assertEquals(1, done)
    }

    @Test
    fun `finishes at once when there is nothing to say`() {
        var done = 0
        aloud.speak("", { 1.0 }, { done++ })
        assertEquals(1, done)
    }

    @Test
    fun `pausing ignores pieces that end afterwards, and resuming starts at the current piece`() {
        aloud.speak(long, { 1.0 }, {})
        val first = spoken[0]
        aloud.pause()
        assertTrue(aloud.state.value.paused)
        first.onDone()
        assertEquals(0, aloud.state.value.index)
        aloud.resume()
        assertFalse(aloud.state.value.paused)
        assertTrue(spoken[0].text.contains("Paragraph 0"))
    }

    @Test
    fun `seeking while paused only moves the position`() {
        aloud.speak(long, { 1.0 }, {})
        aloud.pause()
        aloud.seek(0.5)
        assertEquals(aloud.state.value.total / 2, aloud.state.value.index)
        assertEquals(0, spoken.size)
    }

    @Test
    fun `starting read aloud silences the audiobook, and the reverse`() {
        var bookPaused = 0
        var voiceStopped = 0
        audio.onTaken(AudioSource.AUDIOBOOK) { bookPaused++ }
        audio.onTaken(AudioSource.SPEECH) { voiceStopped++ }
        aloud.speak("Hello.", { 1.0 }, {})
        assertTrue(bookPaused > 0)
        assertEquals(0, voiceStopped)
        audio.take(AudioSource.AUDIOBOOK)
        assertEquals(1, voiceStopped)
    }

    @Test
    fun `an audiobook starting stops the voice for good`() {
        aloud.setListening(true)
        aloud.speak("Hello there.", { 1.0 }, {})
        audio.take(AudioSource.AUDIOBOOK)
        assertFalse(aloud.state.value.listening)
    }

    @Test
    fun `the first pieces are short and grow, and every word is kept`() {
        val pieces = ReadAloud.rampedChunks(long)
        assertTrue(pieces[0].length <= 150)
        assertTrue(pieces[1].length <= 300)
        pieces.drop(2).forEach { assertTrue(it.length <= 500) }
        assertEquals(
            long.split(Regex("""\s+""")).count {
                it.isNotEmpty()
            },
            pieces.joinToString(" ").split(Regex("""\s+""")).count { it.isNotEmpty() }
        )
        assertEquals(listOf("Hello there."), ReadAloud.rampedChunks("Hello there."))
    }
}
