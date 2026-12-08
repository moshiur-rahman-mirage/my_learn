package expo.modules.tomospeech

import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import expo.modules.kotlin.Promise
import expo.modules.kotlin.exception.Exceptions
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import java.util.ArrayDeque
import java.util.Locale

/**
 * Text-to-speech that always follows the phone's current default engine.
 *
 * expo-speech makes one TextToSpeech object per app process and keeps it, so an engine chosen in
 * Android settings (BookFusion Voice, say) is ignored until the process is killed. Here the default
 * engine is read before every speak / voice listing; when it changed, the old object is shut down
 * and a new one is bound to the new engine by package name.
 */
class TomoSpeechModule : Module() {
  private val lock = Any()
  private var tts: TextToSpeech? = null
  private var engine: String? = null
  private var ready = false
  // what the engine was last set to: voice / language are applied only when they change, because a
  // neural engine (BookFusion Voice...) may reload its model on every setVoice / setLanguage, and
  // listing the voices is a round trip to the engine's service
  private var appliedVoice: String? = null
  private var appliedRate = Float.NaN
  // utterances whose first audio was reported (onAudioAvailable arrives many times per utterance)
  private val heard = java.util.Collections.synchronizedSet(HashSet<String>())
  // work waiting for the engine to finish starting; null = the engine failed to start
  private val waiting = ArrayDeque<(TextToSpeech?) -> Unit>()

  private val context
    get() = appContext.reactContext ?: throw Exceptions.ReactContextLost()

  private fun systemEngine(): String? = try {
    Settings.Secure.getString(context.contentResolver, "tts_default_synth")?.takeIf { it.isNotBlank() }
  } catch (_: Exception) {
    null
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
    try { tts?.stop() } catch (_: Exception) {}
    try { tts?.shutdown() } catch (_: Exception) {}
    tts = null
    ready = false
    appliedVoice = null
    appliedRate = Float.NaN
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
            // onStart fires when the engine begins to synthesize; a neural engine may then work for
            // seconds. The first audio is the moment the voice is about to be heard.
            override fun onAudioAvailable(utteranceId: String, audio: ByteArray) {
              if (heard.add(utteranceId)) sendEvent("onSpeakStart", mapOf("id" to utteranceId))
            }
            override fun onDone(utteranceId: String) { heard.remove(utteranceId); sendEvent("onSpeakDone", mapOf("id" to utteranceId)) }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String) { sendEvent("onSpeakError", mapOf("id" to utteranceId)) }
            override fun onError(utteranceId: String, errorCode: Int) { sendEvent("onSpeakError", mapOf("id" to utteranceId)) }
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

  override fun definition() = ModuleDefinition {
    Name("TomoSpeech")

    Events("onSpeakStart", "onSpeakDone", "onSpeakError")

    OnDestroy {
      synchronized(lock) { release() }
    }

    /** The package name of the engine speaking right now (null if none is set). */
    AsyncFunction("getEngine") { systemEngine() ?: engine }

    AsyncFunction("stop") {
      synchronized(lock) { try { tts?.stop() } catch (_: Exception) {} }
      Unit
    }

    AsyncFunction("speak") { id: String, text: String, rate: Double, voice: String ->
      withTts { t ->
        if (t == null) {
          sendEvent("onSpeakError", mapOf("id" to id))
          return@withTts
        }
        if (text.length > TextToSpeech.getMaxSpeechInputLength()) {
          sendEvent("onSpeakError", mapOf("id" to id))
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
        val result = t.speak(text, TextToSpeech.QUEUE_ADD, null, id)
        if (result != TextToSpeech.SUCCESS) sendEvent("onSpeakError", mapOf("id" to id))
      }
      Unit
    }

    AsyncFunction("getVoices") { promise: Promise ->
      withTts { t ->
        if (t == null) {
          promise.resolve(emptyList<Map<String, String>>())
          return@withTts
        }
        val list = try {
          (t.voices ?: emptySet()).map {
            mapOf("identifier" to it.name, "name" to it.name, "language" to it.locale.toLanguageTag(), "quality" to if (it.quality > android.speech.tts.Voice.QUALITY_NORMAL) "Enhanced" else "Default")
          }
        } catch (_: Exception) {
          emptyList()
        }
        promise.resolve(list)
      }
    }
  }
}
