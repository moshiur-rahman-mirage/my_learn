package com.mylearn.tracker.platform

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.domain.Audio
import com.mylearn.tracker.domain.AudioBookmark
import com.mylearn.tracker.domain.AudioChapter
import com.mylearn.tracker.domain.AudioChapters
import com.mylearn.tracker.domain.RangeReader
import com.mylearn.tracker.domain.ReadingSession
import com.mylearn.tracker.domain.ReadingTime
import com.mylearn.tracker.domain.SleepOption
import com.mylearn.tracker.domain.SleepTimer
import java.io.File
import java.io.RandomAccessFile
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** What the audiobook player is doing; the Player screen and the mini player are views on this (data/audioPlayer.ts). */
data class AudioState(
    val bookId: String? = null,
    val title: String = "",
    val author: String = "",
    val ready: Boolean = false,
    val playing: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val speed: Double = 1.0,
    val sleep: SleepTimer? = null,
    val sleepOpt: SleepOption? = null,
    val chapters: List<AudioChapter> = emptyList(),
    val error: String? = null
)

/**
 * The one audiobook player of the app. The audio is streamed from the file by ExoPlayer inside [AudioService] (nothing is held
 * in memory); this object drives it through a MediaController, keeps [state] up to date and saves the position, speed and
 * bookmarks into the library. Used from the main thread.
 */
object AudioPlayback {
    private val _state = MutableStateFlow(AudioState())
    val state: StateFlow<AudioState> = _state.asStateFlow()

    private lateinit var context: Context
    private val scope: CoroutineScope get() = AppGraph.scope
    private var controller: MediaController? = null
    private var poll: Job? = null
    private var lastSaveAt = 0L
    private var wasPlaying = false
    private var wantPlay = false
    private var played = false
    private var moved = false
    private var startMs = 0L
    private var session = ReadingSession()
    private var globalSpeed = 1.0
    private var loadToken = 0
    private var inited = false

    private val prefsFile get() = File(File(context.filesDir, "books"), "audio-prefs.json")

    fun init(appContext: Context) {
        if (inited) return
        inited = true
        context = appContext.applicationContext
        // read-aloud starting pauses the audiobook (it keeps its place)
        AudioSources.shared.onTaken(AudioSource.AUDIOBOOK) { pause() }
    }

    private fun loadPrefs() {
        globalSpeed = try {
            val r = kotlinx.serialization.json.Json.parseToJsonElement(prefsFile.readText()) as kotlinx.serialization.json.JsonObject
            Audio.normalizeSpeed((r["speed"] as? JsonPrimitive)?.content?.toDoubleOrNull(), 1.0)
        } catch (_: Exception) {
            1.0
        }
    }

    private fun savePrefs() {
        runCatching {
            prefsFile.parentFile?.mkdirs()
            prefsFile.writeText("{\"speed\":$globalSpeed}")
        }
    }

    /** The last speed chosen for any audiobook (new books start at it). */
    val globalSpeedNow: Double get() = globalSpeed

    private suspend fun connect(): MediaController {
        controller?.let { return it }
        val token = SessionToken(context, ComponentName(context, AudioService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        val c = suspendCoroutine { cont ->
            future.addListener({ cont.resume(future.get()) }, androidx.core.content.ContextCompat.getMainExecutor(context))
        }
        c.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) = refresh()

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && !_state.value.ready) onReady(c)
                if (playbackState == Player.STATE_ENDED) onEnded()
                refresh()
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                _state.update { it.copy(error = error.message ?: "The audio file could not be played.") }
            }
        })
        controller = c
        return c
    }

    /** Loads an audiobook into the player (resuming 5 s before where it stopped) and optionally starts it. */
    fun load(bookId: String, play: Boolean = false) {
        val cur = _state.value
        if (cur.bookId == bookId && controller != null) {
            if (play && !cur.playing) togglePlay()
            return
        }
        val mine = ++loadToken
        scope.launch {
            withContext(AppGraph.io) {
                if (!AppGraph.books.loaded) AppGraph.books.load()
                loadPrefs()
            }
            if (mine != loadToken) return@launch
            val book = AppGraph.books.byId(bookId)?.takeIf { it.format == "audio" } ?: return@launch
            if (_state.value.bookId != null) {
                save()
                teardown()
                _state.value = AudioState()
            }
            startMs =
                Audio.resumePositionMs(
                    book.audio?.positionMs ?: 0,
                    book.audio?.durationMs ?: 0,
                    book.finishedAt != null && book.finishedAt != 0L
                )
            wantPlay = play
            played = false
            moved = false
            val speed = Audio.speedFor(book.audio?.speed?.takeIf { it > 0 }, globalSpeed)
            val title = book.title.ifEmpty { book.fileName }
            _state.value = AudioState(
                bookId = bookId,
                title = title,
                author = book.author,
                positionMs = startMs,
                durationMs = book.audio?.durationMs ?: 0,
                speed = speed
            )
            try {
                val c = connect()
                if (mine != loadToken) return@launch
                val item = MediaItem.Builder()
                    .setUri(android.net.Uri.fromFile(AppGraph.books.bookFile(book)))
                    .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(book.author.ifEmpty { "Audiobook" }).build())
                    .build()
                c.setMediaItem(item, startMs)
                c.playbackParameters = PlaybackParameters(speed.toFloat(), 1f)
                c.prepare()
                lastSaveAt = System.currentTimeMillis()
                startPolling()
                launch(Dispatchers.IO) { loadChapters(bookId, AppGraph.books.bookFile(book)) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "The audio file could not be opened.") }
            }
        }
    }

    private fun onReady(c: MediaController) {
        val s = _state.value
        val id = s.bookId ?: return
        val durationMs = c.duration.takeIf { it > 0 } ?: 0L
        _state.update { it.copy(ready = true, durationMs = durationMs, error = null) }
        val known = AppGraph.books.byId(id)?.audio?.durationMs ?: 0L
        if (durationMs > 0 && Math.abs(known - durationMs) > 1000) update(id, mapOf("durationMs" to JsonPrimitive(durationMs)))
        if (wantPlay) {
            AudioSources.shared.take(AudioSource.AUDIOBOOK)
            c.play()
        }
    }

    private fun onEnded() {
        val s = _state.value
        if (s.bookId == null) return
        if (s.sleep != null) clearSleep()
        _state.update { it.copy(playing = false, positionMs = it.durationMs) }
        save(finished = true)
    }

    private fun startPolling() {
        poll?.cancel()
        poll = scope.launch {
            while (true) {
                refresh()
                delay(250)
            }
        }
    }

    /** Copies the controller's state into [state], credits listening time and saves the position now and then. */
    private fun refresh() {
        val c = controller ?: return
        val s = _state.value
        val id = s.bookId ?: return
        if (!s.ready) return
        val now = System.currentTimeMillis()
        val playing = c.isPlaying
        val positionMs = c.currentPosition.coerceAtLeast(0)
        val durationMs = c.duration.takeIf { it > 0 } ?: s.durationMs
        if (playing) {
            played = true
            moved = true
            val prev = session.last
            val ms = ReadingTime.touch(session, now)
            if (ms > 0 && prev != null) AppGraph.readingTime.add(id, prev, ms) // “Read today” counts listening
        } else {
            session.last = null
        }
        if (s.playing != playing || s.positionMs != positionMs || s.durationMs != durationMs) {
            _state.update { it.copy(playing = playing, positionMs = positionMs, durationMs = durationMs) }
        }
        if (wasPlaying && !playing && c.playbackState != Player.STATE_ENDED) {
            save() // paused by us, the lock screen, a call or unplugged headphones
        } else if (playing && Audio.shouldSavePosition(lastSaveAt, now)) {
            save()
        }
        wasPlaying = playing
        if (playing && Audio.sleepExpired(s.sleep, now)) {
            clearSleep()
            c.pause()
        }
    }

    private fun update(id: String, patch: Map<String, JsonElement?>) {
        scope.launch(AppGraph.io) { AppGraph.books.update(id, patch) }
    }

    /** Saves where we are. Immediately on pause/seek/finish, every ~5 s while playing. */
    fun save(finished: Boolean = false) {
        val s = _state.value
        val id = s.bookId ?: return
        if (!s.ready) return
        lastSaveAt = System.currentTimeMillis()
        if (finished) {
            update(
                id,
                mapOf(
                    "positionMs" to JsonPrimitive(s.durationMs),
                    "fraction" to JsonPrimitive(1),
                    "finishedAt" to JsonPrimitive(lastSaveAt),
                    "openedAt" to JsonPrimitive(lastSaveAt),
                    "lastListenedAt" to JsonPrimitive(lastSaveAt)
                )
            )
            return
        }
        // just opening a book (position = resume point minus the 5 s rewind) must not overwrite the saved spot
        if (!moved) return
        val live = controller?.currentPosition?.coerceAtLeast(0) ?: s.positionMs
        val patch = mutableMapOf<String, JsonElement?>(
            "positionMs" to JsonPrimitive(live),
            "fraction" to JsonPrimitive(Audio.fractionOf(live, s.durationMs)),
            "openedAt" to JsonPrimitive(lastSaveAt),
            "lastListenedAt" to JsonPrimitive(lastSaveAt)
        )
        if (played) patch["finishedAt"] = null
        update(id, patch)
        AppGraph.readingTime.save()
    }

    fun togglePlay() {
        val s = _state.value
        val c = controller
        if (c == null || !s.ready) {
            wantPlay = !wantPlay
            return
        }
        if (s.playing) {
            c.pause()
            return
        }
        AudioSources.shared.take(AudioSource.AUDIOBOOK)
        if (s.durationMs > 0 && s.positionMs >= s.durationMs - 1000) c.seekTo(0)
        c.play()
    }

    fun pause() {
        val c = controller ?: return
        if (_state.value.playing) c.pause()
    }

    fun seekTo(ms: Long) {
        val s = _state.value
        val c = controller ?: return
        if (!s.ready) return
        val target = Audio.skipPosition(ms, 0, s.durationMs)
        moved = true
        _state.update { it.copy(positionMs = target) }
        c.seekTo(target)
        save()
    }

    fun skip(deltaMs: Long) {
        val s = _state.value
        val now = controller?.currentPosition ?: s.positionMs
        seekTo(Audio.skipPosition(now, deltaMs, s.durationMs))
    }

    fun skipBack() = skip(-Audio.SKIP_BACK_MS)

    fun skipForward() = skip(Audio.SKIP_FORWARD_MS)

    fun setSpeed(speed: Double) {
        val sp = Audio.normalizeSpeed(speed, 1.0)
        globalSpeed = sp
        scope.launch(Dispatchers.IO) { savePrefs() }
        val id = _state.value.bookId ?: return
        controller?.playbackParameters = PlaybackParameters(sp.toFloat(), 1f)
        _state.update { it.copy(speed = sp) }
        update(id, mapOf("speed" to JsonPrimitive(sp)))
    }

    fun setSleep(opt: SleepOption?) {
        val sleep = Audio.startSleep(opt, System.currentTimeMillis())
        _state.update { it.copy(sleep = sleep, sleepOpt = if (sleep != null) opt else null) }
    }

    private fun clearSleep() {
        _state.update { it.copy(sleep = null, sleepOpt = null) }
    }

    private fun marksJson(list: List<AudioBookmark>) = JsonArray(
        list.map {
            buildJsonObject {
                put("id", it.id)
                put("positionMs", it.positionMs)
                put("note", it.note)
                put("at", it.at)
            }
        }
    )

    private fun marks(id: String) = AppGraph.books.byId(id)?.audio?.audioMarks ?: emptyList()

    /** Bookmarks the current spot; returns the new mark's id (or the one already within a second of it). */
    fun addBookmark(note: String): String? {
        val s = _state.value
        val id = s.bookId ?: return null
        val pos = controller?.currentPosition ?: s.positionMs
        val now = System.currentTimeMillis()
        val list = Audio.addAudioMark(marks(id), pos.toDouble(), note, now)
        update(id, mapOf("audioMarks" to marksJson(list)))
        return (list.firstOrNull { it.at == now } ?: list.firstOrNull { Math.abs(it.positionMs - pos) < 1000 })?.id
    }

    fun setBookmarkNote(bookId: String, markId: String, note: String) {
        val clean = note.trim().take(500)
        update(bookId, mapOf("audioMarks" to marksJson(marks(bookId).map { if (it.id == markId) it.copy(note = clean) else it })))
    }

    fun deleteBookmark(bookId: String, markId: String) {
        update(bookId, mapOf("audioMarks" to marksJson(Audio.removeAudioMark(marks(bookId), markId))))
    }

    private fun loadChapters(bookId: String, file: File) {
        try {
            if (!Regex("""\.(m4b|m4a|mp4|aac)$""", RegexOption.IGNORE_CASE).containsMatchIn(file.name)) return
            RandomAccessFile(file, "r").use { raf ->
                val list = AudioChapters.readMp4Chapters(
                    RangeReader { offset, length ->
                        raf.seek(offset)
                        val buf = ByteArray(minOf(length.toLong(), raf.length() - offset).toInt().coerceAtLeast(0))
                        raf.readFully(buf)
                        buf
                    },
                    file.length()
                )
                scope.launch { if (_state.value.bookId == bookId) _state.update { it.copy(chapters = list) } }
            }
        } catch (_: Exception) {
            // chapters are a bonus
        }
    }

    private fun teardown() {
        poll?.cancel()
        poll = null
        controller?.let {
            runCatching { it.pause() }
            runCatching { it.clearMediaItems() }
        }
        wasPlaying = false
        moved = false
        session = ReadingSession()
    }

    /** Stops and releases the current book (saves the position first). */
    fun unload() {
        loadToken++
        save()
        teardown()
        _state.value = AudioState()
    }

    /** Unloads the player if it holds this book (call before deleting the book). */
    fun unloadIfCurrent(bookId: String) {
        if (_state.value.bookId == bookId) {
            loadToken++
            teardown()
            _state.value = AudioState()
        }
    }

    fun finish() {
        val id = _state.value.bookId ?: return
        loadToken++
        teardown()
        _state.value = AudioState()
        scope.launch(AppGraph.io) { AppGraph.books.setFinished(id, true) }
    }
}
