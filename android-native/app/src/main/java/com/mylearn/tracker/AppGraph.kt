package com.mylearn.tracker

import android.content.Context
import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.files.BookLibrary
import com.mylearn.tracker.data.files.ReadingTimeStore
import com.mylearn.tracker.data.prefs.PrefsStore
import com.mylearn.tracker.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * The app's long-lived objects (DbProvider and PrefsLoader in the RN app): the database, the preferences, and a
 * scope for work that outlives a screen. Everything that touches the database runs on [io].
 */
object AppGraph {
    lateinit var context: Context
        private set

    /** One thread for the database: the connection is not shared between threads (the JS app had one thread too). */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val io = Dispatchers.IO.limitedParallelism(1)

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val ready = MutableStateFlow(false)

    /** True once the database is open and the preferences are loaded. */
    val isReady: StateFlow<Boolean> = ready.asStateFlow()

    val db: Db get() = AppDatabase.get(context)

    lateinit var prefs: PrefsStore
        private set

    /** The e-book and audiobook library, in expo's documentDirectory (filesDir) like the RN app's. */
    val books: BookLibrary by lazy { BookLibrary(context.filesDir) }

    /** The phone's text-to-speech engine and read-aloud on top of it (notes, articles and the Saved queue). */
    val speechEngine: com.mylearn.tracker.platform.AndroidSpeechEngine by lazy { com.mylearn.tracker.platform.AndroidSpeechEngine(context) }
    val readAloud: com.mylearn.tracker.platform.ReadAloud by lazy {
        com.mylearn.tracker.platform.ReadAloud(
            speechEngine,
            { prefs.prefs.value.speechVoice },
            focus = com.mylearn.tracker.platform.SpeechFocus(context)
        )
    }

    /** "Play all" in Saved: the read-aloud queue and its mini bar. */
    val readQueue: com.mylearn.tracker.platform.ReadQueuePlayer by lazy {
        com.mylearn.tracker.platform.ReadQueuePlayer(
            readAloud,
            { id ->
                read { db ->
                    val note = com.mylearn.tracker.data.repo.Notes.get(db, id)
                    val format = note.format
                    if (note.content != null &&
                        format != null
                    ) {
                        com.mylearn.tracker.domain.SpeechText.speechText(note.content!!, format)
                    } else {
                        null
                    }
                }
            },
            { id -> write { db -> com.mylearn.tracker.data.repo.ShortReads.markRead(db, id) } },
            { prefs.prefs.value.speechRate },
            scope
        )
    }

    /** Minutes spent in books per day (reading-time.json). */
    val readingTime: ReadingTimeStore by lazy { ReadingTimeStore(context.filesDir) }

    /** A change counter screens watch to reload after any write (the RN app re-ran its queries on focus). */
    private val changes = MutableStateFlow(0L)
    val changed: StateFlow<Long> = changes.asStateFlow()

    fun init(appContext: Context) {
        if (::context.isInitialized) return
        context = appContext.applicationContext
        com.mylearn.tracker.platform.AudioPlayback.init(context)
    }

    /** Opens the database and loads the preferences; safe to call again. */
    suspend fun start() {
        if (ready.value) return
        withContext(io) {
            // a restore cut short (app killed, battery out) is finished or undone before anything reads the data
            if (!::prefs.isInitialized) {
                runCatching { com.mylearn.tracker.platform.Snapshots.recoverInterruptedRestore(context) }
            }
            if (!::prefs.isInitialized) prefs = PrefsStore { db }
            if (!prefs.isLoaded) prefs.load()
            com.mylearn.tracker.state.Pomodoro.load(db)
            runCatching { com.mylearn.tracker.data.repo.WakeAlarms.migrateSavedSwitch(db) }
            runCatching { com.mylearn.tracker.platform.CacheCleanup.cleanShareLeftovers(context) }
        }
        ready.value = true
    }

    /** Runs a read on the database thread. */
    suspend fun <T> read(block: (Db) -> T): T = withContext(io) { block(db) }

    /** Runs a write on the database thread, then tells screens to reload. */
    suspend fun <T> write(block: (Db) -> T): T = withContext(io) { block(db) }.also { changes.value++ }

    /** Tells screens to reload (after a write made elsewhere, e.g. a sync). */
    fun touch() {
        changes.value++
    }
}
