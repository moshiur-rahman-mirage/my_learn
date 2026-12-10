package com.mylearn.tracker.platform

import com.mylearn.tracker.domain.SpeechText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** The text-to-speech engine behind [ReadAloud]; callbacks arrive on the thread [ReadAloud] is used from. */
interface SpeechEngine {
    fun speak(text: String, rate: Double, voice: String, onStart: () -> Unit, onDone: () -> Unit, onError: () -> Unit)

    fun stop()
}

/**
 * What read-aloud is doing: [index] / [total] are the piece being spoken (for a seek bar); [paused] keeps [listening] on;
 * [starting] is "waiting for the engine to start speaking" (a neural voice can take seconds to prepare the first piece).
 */
data class ListenState(
    val listening: Boolean = false,
    val paused: Boolean = false,
    val index: Int = 0,
    val total: Int = 0,
    val starting: Boolean = false
)

/**
 * Read aloud with the phone's text-to-speech engine (mobile/src/platform/speech.ts). `listening` outlives a screen: when a
 * note ends the reader opens the next one, which sees `listening` and carries on. Use from one thread (the main thread).
 */
class ReadAloud(
    private val engine: SpeechEngine,
    private val voice: () -> String,
    private val audio: AudioSources = AudioSources.shared,
    private val focus: FocusHolder? = null
) {
    private val _state = MutableStateFlow(ListenState())
    val state: StateFlow<ListenState> = _state.asStateFlow()

    /** Bumped on every start, pause, seek and stop: a callback from an older piece sees a new number and does nothing. */
    private var run = 0

    /** Set just before the reader moves to another note by itself, so leaving the old screen doesn't stop the voice for good. */
    var handingOver = false

    private class Session(val chunks: List<String>, val getRate: () -> Double, val onDone: () -> Unit, val onFail: (() -> Unit)?)

    private var current: Session? = null

    /** Takes and gives back Android audio focus for the voice; a loss (phone call, another player) pauses reading. */
    interface FocusHolder {
        fun take(onLost: () -> Unit)

        fun give()
    }

    init {
        audio.onTaken(AudioSource.SPEECH) {
            val s = _state.value
            if (s.listening || s.paused) stop()
        }
    }

    fun setListening(on: Boolean) {
        _state.update { if (on) it.copy(listening = true) else ListenState() }
    }

    private fun playFrom(i: Int) {
        val s = current ?: return
        engine.stop()
        focus?.take { pause() }
        val id = ++run
        _state.update { it.copy(paused = false, starting = true) }
        // Keep pieces queued ahead of the one playing: slow (neural) engines then synthesize the next piece while this one is
        // heard, instead of leaving a silent gap between pieces.
        fun enqueue(k: Int) {
            if (id != run || k >= s.chunks.size) return
            engine.speak(
                s.chunks[k],
                s.getRate(),
                voice(),
                onStart = { if (id == run && _state.value.starting) _state.update { it.copy(starting = false) } },
                onDone = {
                    if (id == run) {
                        if (k + 1 >= s.chunks.size) {
                            focus?.give()
                            s.onDone()
                        } else {
                            _state.update { it.copy(index = k + 1) }
                            enqueue(k + 1 + LOOKAHEAD)
                        }
                    }
                },
                onError = {
                    if (id == run) {
                        _state.update { it.copy(starting = false) }
                        setListening(false)
                        s.onFail?.invoke()
                    }
                }
            )
        }
        if (i >= s.chunks.size) {
            s.onDone()
            return
        }
        _state.update { it.copy(index = i) }
        for (k in i..i + LOOKAHEAD) enqueue(k)
    }

    /** Speaks the pieces in order, beginning [startFraction] (0..1) of the way in; calls [onDone] after the last one (not when stopped or replaced). */
    fun speak(text: String, getRate: () -> Double, onDone: () -> Unit, onFail: (() -> Unit)? = null, startFraction: Double = 0.0) {
        audio.take(AudioSource.SPEECH)
        engine.stop()
        run++
        val chunks = rampedChunks(text)
        current = Session(chunks, getRate, onDone, onFail)
        val start = if (chunks.isEmpty()) 0 else (startFraction * chunks.size).toInt().coerceIn(0, chunks.size - 1)
        _state.update { it.copy(total = chunks.size, index = start) }
        playFrom(start)
    }

    fun pause() {
        focus?.give()
        run++
        engine.stop()
        _state.update { it.copy(paused = true, starting = false) }
    }

    fun resume() {
        audio.take(AudioSource.SPEECH)
        playFrom(_state.value.index)
    }

    /** Jumps to [fraction] (0..1) of the text; stays paused if it was paused. */
    fun seek(fraction: Double) {
        val st = _state.value
        if (current == null || st.total == 0) return
        val i = (fraction * st.total).toInt().coerceIn(0, st.total - 1)
        if (st.paused) _state.update { it.copy(index = i) } else playFrom(i)
    }

    /** Silences the voice. [keep] leaves `listening` on (a hand-over to the next note). */
    fun stop(keep: Boolean = false) {
        if (!keep) focus?.give()
        run++
        engine.stop()
        if (!keep) setListening(false)
    }

    /** Says a short sample in a voice ('' = default), so the voices can be compared. */
    fun preview(voice: String, rate: Double) {
        audio.take(AudioSource.SPEECH)
        engine.stop()
        run++
        engine.speak("This is how I will read your articles and notes aloud.", rate, voice, {}, {}, {})
    }

    companion object {
        /** Pieces handed to the engine beyond the one playing, so they are ready when it ends. */
        const val LOOKAHEAD = 2

        /** Short pieces so seeking lands close to where you point. */
        private const val PIECE = 500

        /** The first pieces are smaller and grow: a neural engine builds a whole piece before it says a word. */
        private val RAMP = listOf(150, 300)

        /** The text in pieces for the voice: growing at the start, then [PIECE] each. */
        fun rampedChunks(text: String): List<String> {
            val out = mutableListOf<String>()
            var rest = text
            for (size in RAMP) {
                val parts = SpeechText.speechChunks(rest, size)
                if (parts.size <= 1) return out + parts
                out += parts[0]
                rest = parts.drop(1).joinToString("\n")
            }
            return out + SpeechText.speechChunks(rest, PIECE)
        }
    }
}
