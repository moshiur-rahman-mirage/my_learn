package com.mylearn.tracker.platform

import com.mylearn.tracker.domain.QueueItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ReadQueuePlayerTest {
    private class Spoken(val text: String, val onDone: () -> Unit)

    private val spoken = mutableListOf<Spoken>()
    private val engine = object : SpeechEngine {
        override fun speak(text: String, rate: Double, voice: String, onStart: () -> Unit, onDone: () -> Unit, onError: () -> Unit) {
            spoken += Spoken(text, onDone)
        }

        override fun stop() {
            spoken.clear()
        }
    }
    private val read = mutableListOf<Long>()
    private val texts = mapOf(1L to "First text.", 2L to "", 3L to "Third text.")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private lateinit var audio: AudioSources
    private lateinit var aloud: ReadAloud
    private lateinit var player: ReadQueuePlayer
    private val items = listOf(QueueItem(1, "One"), QueueItem(2, "Two"), QueueItem(3, "Three"))

    @BeforeEach
    fun setUp() {
        spoken.clear()
        read.clear()
        audio = AudioSources()
        aloud = ReadAloud(engine, { "" }, audio)
        player = ReadQueuePlayer(aloud, { texts[it] }, { read += it }, { 1.0 }, scope, audio)
    }

    @AfterEach
    fun tearDown() {
        scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
    }

    @Test
    fun `reads the articles in turn, marks each read and skips one with nothing to say`() {
        player.play(items)
        assertEquals("One.\nFirst text.", spoken.single().text)
        spoken[0].onDone()
        assertEquals(listOf(1L), read)
        // the empty article is skipped, the third is speaking
        assertEquals(2, player.state.value.index)
        assertEquals("Three.\nThird text.", spoken.single().text)
        spoken[0].onDone()
        assertEquals(listOf(1L, 3L), read)
        assertFalse(player.state.value.active)
    }

    @Test
    fun `next and previous move through the queue and stop ends it`() {
        player.play(items, 0)
        player.next() // 2 is empty: on to 3
        assertEquals(2, player.state.value.index)
        player.previous() // 2 is empty: skipped forward again, as in the RN app
        assertEquals(2, player.state.value.index)
        player.stop()
        assertFalse(player.state.value.active)
        assertFalse(aloud.state.value.listening)
        assertTrue(spoken.isEmpty())
    }

    @Test
    fun `reading a single note aloud takes over without cutting its voice off`() {
        player.play(items, 0)
        aloud.setListening(true)
        assertFalse(player.state.value.active)
        aloud.speak("A note.", { 1.0 }, {})
        assertEquals("A note.", spoken.last().text)
        assertTrue(aloud.state.value.listening)
    }
}
