package com.mylearn.tracker.platform

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.ArrayDeque
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/** A voice installed on the phone, as a short readable choice. */
data class VoiceChoice(val id: String, val name: String, val language: String)

/**
 * Text-to-speech that always follows the phone's current default engine (the TomoSpeechModule of the RN app). A
 * TextToSpeech object keeps its engine until it is shut down, so the default engine is read before every speak / voice
 * listing; when it changed, the old object is shut down and a new one is bound to the new engine by package name.
 * Callbacks are delivered on the main thread.
 */
class AndroidSpeechEngine(context: Context) : SpeechEngine {
    private val context = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val lock = Any()
    private var tts: TextToSpeech? = null
    private var engine: String? = null
    private var ready = false

    // what the engine was last set to: voice / language only when they change (a neural engine may reload its model on every
    // setVoice / setLanguage), and the voice list is a round trip to the engine's service
    private var appliedVoice: String? = null
    private var appliedRate = Float.NaN
    private val heard = java.util.Collections.synchronizedSet(HashSet<String>())
    private val waiting = ArrayDeque<(TextToSpeech?) -> Unit>()
    private val callbacks = java.util.concurrent.ConcurrentHashMap<String, Triple<() -> Unit, () -> Unit, () -> Unit>>()
    private val ids = AtomicInteger(1)

    private fun systemEngine(): String? = try {
        Settings.Secure.getString(context.contentResolver, "tts_default_synth")?.takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }

    /** The name of the phone's current default speech engine, for showing in settings (null if unknown). */
    fun engineLabel(): String? {
        val pkg = systemEngine() ?: return null
        return try {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (_: Exception) {
            pkg
        }
    }

    private fun withTts(block: (TextToSpeech?) -> Unit) {
        synchronized(lock) {
            val want = systemEngine()
            if (tts != null && want != null && want != engine) release()
            if (tts == null) create(want)
            val current = tts
            if (ready && current != null) block(current) else waiting.add(block)
        }
    }

    private fun release() {
        runCatching { tts?.stop() }
        runCatching { tts?.shutdown() }
        tts = null
        ready = false
        appliedVoice = null
        appliedRate = Float.NaN
    }

    private fun fire(id: String, pick: (Triple<() -> Unit, () -> Unit, () -> Unit>) -> () -> Unit, remove: Boolean) {
        val cb = (if (remove) callbacks.remove(id) else callbacks[id]) ?: return
        main.post { pick(cb)() }
    }

    private fun create(want: String?) {
        engine = want
        ready = false
        appliedVoice = null
        appliedRate = Float.NaN
        val listener = TextToSpeech.OnInitListener { status ->
            synchronized(lock) {
                val instance = tts
                if (status == TextToSpeech.SUCCESS && instance != null) {
                    ready = true
                    instance.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String) {}

                        // onStart fires when the engine begins to synthesize; a neural engine may then work for seconds. The first
                        // audio is the moment the voice is about to be heard.
                        override fun onAudioAvailable(utteranceId: String, audio: ByteArray) {
                            if (heard.add(utteranceId)) fire(utteranceId, { it.first }, false)
                        }

                        override fun onDone(utteranceId: String) {
                            heard.remove(utteranceId)
                            fire(utteranceId, { it.second }, true)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String) {
                            fire(utteranceId, { it.third }, true)
                        }

                        override fun onError(utteranceId: String, errorCode: Int) {
                            fire(utteranceId, { it.third }, true)
                        }
                    })
                    while (waiting.isNotEmpty()) waiting.poll()?.invoke(instance)
                } else {
                    // the engine would not start: drop it so the next call tries again
                    tts = null
                    ready = false
                    while (waiting.isNotEmpty()) waiting.poll()?.invoke(null)
                }
            }
        }
        tts = if (want != null) TextToSpeech(context, listener, want) else TextToSpeech(context, listener)
    }

    override fun speak(text: String, rate: Double, voice: String, onStart: () -> Unit, onDone: () -> Unit, onError: () -> Unit) {
        val id = "u${ids.getAndIncrement()}"
        callbacks[id] = Triple(onStart, onDone, onError)
        withTts { t ->
            if (t == null || text.length > TextToSpeech.getMaxSpeechInputLength()) {
                fire(id, { it.third }, true)
                return@withTts
            }
            if (rate.toFloat() != appliedRate) {
                t.setSpeechRate(rate.toFloat())
                appliedRate = rate.toFloat()
            }
            // "" = the phone's language; a voice that is gone falls back to it too
            val want = voice.ifEmpty { "lang:" + Locale.getDefault().toLanguageTag() }
            if (want != appliedVoice) {
                val chosen = if (voice.isNotEmpty()) t.voices?.firstOrNull { it.name == voice } else null
                if (chosen != null) t.voice = chosen else t.language = Locale.getDefault()
                appliedVoice = want
            }
            if (t.speak(text, TextToSpeech.QUEUE_ADD, null, id) != TextToSpeech.SUCCESS) fire(id, { it.third }, true)
        }
    }

    override fun stop() {
        callbacks.clear()
        synchronized(lock) { runCatching { tts?.stop() } }
    }

    /** The voices installed on the phone, the phone's own language first (at most 14). Blocks until the engine is ready. */
    fun voices(callback: (List<VoiceChoice>) -> Unit) {
        withTts { t ->
            val list = try {
                val mine = Locale.getDefault().language.lowercase()
                fun rank(l: String) = if (l.lowercase().startsWith(mine)) {
                    0
                } else if (l.lowercase().startsWith("en")) {
                    1
                } else {
                    2
                }
                (t?.voices ?: emptySet())
                    .map { VoiceChoice(it.name, it.name, it.locale.toLanguageTag()) }
                    .filter { it.id.isNotEmpty() && rank(it.language) < 2 }
                    .sortedWith(compareBy({ rank(it.language) }, { it.language }, { it.name }))
                    .take(14)
            } catch (_: Exception) {
                emptyList()
            }
            main.post { callback(list) }
        }
    }
}

/** Android audio focus for read-aloud: spoken-word usage, so a call or another player pauses the voice (audioFocus.ts' system half). */
class SpeechFocus(context: Context) : ReadAloud.FocusHolder {
    private val manager = context.applicationContext.getSystemService(android.media.AudioManager::class.java)
    private var request: android.media.AudioFocusRequest? = null
    private var onLost: () -> Unit = {}

    override fun take(onLost: () -> Unit) {
        this.onLost = onLost
        if (request != null) return
        val r = android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setOnAudioFocusChangeListener { change ->
                if (change == android.media.AudioManager.AUDIOFOCUS_LOSS ||
                    change == android.media.AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                ) {
                    Handler(Looper.getMainLooper()).post { this.onLost() }
                }
            }
            .build()
        request = r
        manager.requestAudioFocus(r)
    }

    override fun give() {
        request?.let { manager.abandonAudioFocusRequest(it) }
        request = null
    }
}
