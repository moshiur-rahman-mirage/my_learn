package com.mylearn.tracker.platform

enum class AudioSource { AUDIOBOOK, SPEECH }

/**
 * One sound source at a time inside the app (mobile/src/platform/audioFocus.ts): the audiobook player and read-aloud (a
 * single note or the Saved queue) would otherwise talk over each other. Each source registers how to silence it;
 * starting one silences the others. A registry, so the two modules don't depend on each other. (System audio focus
 * against other apps is P7.7.)
 */
class AudioSources {
    private val stoppers = LinkedHashMap<AudioSource, () -> Unit>()

    fun onTaken(source: AudioSource, stop: () -> Unit) {
        stoppers[source] = stop
    }

    /** Call when [source] starts making sound. */
    fun take(source: AudioSource) {
        for ((other, stop) in stoppers.toList()) {
            if (other == source) continue
            runCatching { stop() } // silencing is best effort
        }
    }

    companion object {
        val shared = AudioSources()
    }
}
