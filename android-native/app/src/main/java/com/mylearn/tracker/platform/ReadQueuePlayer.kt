package com.mylearn.tracker.platform

import com.mylearn.tracker.domain.QueueItem
import com.mylearn.tracker.domain.QueueState
import com.mylearn.tracker.domain.ReadQueue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * "Play all": reads saved articles one after another with [ReadAloud] (mobile/src/platform/readQueue.ts). It lives outside any
 * screen, so it keeps going while you browse, and the mini bar controls it. Each article is marked read when it has been read
 * to the end. [loadText] gives the speakable text of an article (null/blank: nothing to say, skipped).
 */
class ReadQueuePlayer(
    private val aloud: ReadAloud,
    private val loadText: suspend (Long) -> String?,
    private val markRead: suspend (Long) -> Unit,
    private val rate: () -> Double,
    private val scope: CoroutineScope,
    audio: AudioSources = AudioSources.shared
) {
    private val _state = MutableStateFlow(ReadQueue.IDLE)
    val state: StateFlow<QueueState> = _state.asStateFlow()

    /** Bumped on every start, skip and stop; a callback from an older article sees a new token and does nothing. */
    private var token = 0

    init {
        // reading a single note aloud takes over the voice: the queue steps aside without cutting that voice off
        scope.launch {
            aloud.state.map { it.listening }.distinctUntilChanged().collect { listening ->
                if (listening && _state.value.active) {
                    token++
                    _state.value = ReadQueue.IDLE
                }
            }
        }
        // an audiobook starting silences read-aloud, whether a single note or this queue
        audio.onTaken(AudioSource.SPEECH) {
            if (_state.value.active) {
                stop()
            } else if (aloud.state.value.listening || aloud.state.value.paused) {
                aloud.stop()
            }
        }
    }

    fun play(items: List<QueueItem>, start: Int = 0) {
        aloud.stop() // also turns the single-note "listening" off
        _state.value = ReadQueue.start(items, start)
        playCurrent()
    }

    private fun playCurrent() {
        val mine = ++token
        val item = ReadQueue.current(_state.value) ?: return
        fun next() {
            if (mine != token) return
            _state.value = ReadQueue.advance(_state.value)
            playCurrent()
        }
        scope.launch {
            val text = runCatching { loadText(item.id) }.getOrNull().orEmpty()
            if (mine != token) return@launch
            if (text.isBlank()) {
                next()
                return@launch
            }
            aloud.speak(
                "${item.title}.\n$text",
                rate,
                {
                    if (mine == token) {
                        scope.launch { runCatching { markRead(item.id) } }
                        next()
                    }
                },
                {
                    // the voice failed on this article: skip to the next instead of going silent
                    if (mine == token) next()
                }
            )
        }
    }

    fun next() {
        if (!_state.value.active) return
        _state.value = ReadQueue.advance(_state.value)
        playCurrent()
    }

    fun previous() {
        if (!_state.value.active) return
        _state.value = ReadQueue.back(_state.value)
        playCurrent()
    }

    fun stop() {
        token++
        val wasActive = _state.value.active
        _state.value = ReadQueue.IDLE
        if (wasActive) aloud.stop()
    }
}
