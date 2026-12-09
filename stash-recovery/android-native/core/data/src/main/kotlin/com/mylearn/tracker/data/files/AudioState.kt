package com.mylearn.tracker.data.files

import com.mylearn.tracker.domain.Audio
import com.mylearn.tracker.domain.AudioChapter
import com.mylearn.tracker.domain.SleepOption
import com.mylearn.tracker.domain.SleepTimer
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.put

/**
 * What the one audiobook player shows (mobile/src/data/audioPlayer.ts AudioState). The Player screen and the
 * mini-player are views on it; the Media3 player that fills it is plan P7.5.
 */
data class AudioState(
    val bookId: String? = null,
    val title: String = "",
    val author: String = "",
    /** the file is loaded and ready */
    val ready: Boolean = false,
    val playing: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val speed: Double = 1.0,
    val sleep: SleepTimer? = null,
    /** which sleep chip was picked (null = off) */
    val sleepOpt: SleepOption? = null,
    /** chapters read from the file (empty when it has none) */
    val chapters: List<AudioChapter> = emptyList(),
    val error: String? = null
) {
    companion object {
        val IDLE = AudioState()
    }
}

/** The last speed chosen for any audiobook (new books start at it), in books/audio-prefs.json. */
class AudioPrefsStore(documents: File) {
    private val file = File(File(documents, "books"), "audio-prefs.json")

    fun speed(): Double = runCatching {
        val raw = (Json.parseToJsonElement(file.readText()) as JsonObject)["speed"] as? JsonPrimitive
        Audio.normalizeSpeed(raw?.takeIf { !it.isString }?.doubleOrNull, 1.0)
    }.getOrDefault(1.0)

    /** A preference is not worth an error: failures are ignored. */
    fun saveSpeed(speed: Double) {
        runCatching { writeAtomically(file, buildJsonObject { put("speed", speed) }.toString().toByteArray()) }
    }
}
