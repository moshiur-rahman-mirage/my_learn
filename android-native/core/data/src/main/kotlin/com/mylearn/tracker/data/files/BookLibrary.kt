package com.mylearn.tracker.data.files

import com.mylearn.tracker.domain.Audio
import com.mylearn.tracker.domain.BookFormat
import com.mylearn.tracker.domain.BookMarks
import com.mylearn.tracker.domain.BookSafety
import com.mylearn.tracker.domain.Bookmark
import com.mylearn.tracker.domain.FormatFilter
import com.mylearn.tracker.domain.Highlight
import com.mylearn.tracker.domain.LibraryBook
import com.mylearn.tracker.domain.Minutes
import com.mylearn.tracker.domain.ReadingTime
import com.mylearn.tracker.domain.SortKey
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Base64
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Writes a file through a temporary sibling, so a crash never leaves half a file behind. */
internal fun writeAtomically(f: File, bytes: ByteArray) {
    f.parentFile?.mkdirs()
    val tmp = File(f.parentFile, "${f.name}.tmp")
    tmp.writeBytes(bytes)
    try {
        Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    } catch (_: Exception) {
        Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }
}

/**
 * The Books library (mobile/src/data/books.ts): e-book and audio files in the app's documents folder with a
 * small JSON index. Phone-only: not part of the plan database or sync.
 *
 *     <documents>/books/library.json          the index
 *     <documents>/books/<id>/book.<ext>       the file
 *     <documents>/books/<id>/cover.jpg        the cover, once the reader has extracted it
 *
 * Each entry keeps its whole stored JSON object ([LibraryBook.record]), so fields this version does not know
 * about survive a rewrite. Changes are patches of that object.
 */
class BookLibrary(documents: File, private val now: () -> Long = System::currentTimeMillis, private val random: Random = Random.Default) {
    val root = File(documents, "books")
    private val index = File(root, "library.json")
    private val state = MutableStateFlow<List<LibraryBook>>(emptyList())
    val books: StateFlow<List<LibraryBook>> = state.asStateFlow()

    @Volatile
    var loaded = false
        private set

    fun bookDir(id: String) = File(root, id)

    fun bookFile(b: LibraryBook) =
        File(bookDir(b.id), "book.${if (b.format == BookFormat.AUDIO) BookFormat.extensionOf(b.fileName) ?: "m4a" else b.format}")

    fun coverFile(b: LibraryBook) = File(bookDir(b.id), "cover.jpg")

    /** Reads the index from disk (also drops entries whose file has gone). */
    @Synchronized
    fun load(): List<LibraryBook> {
        val list = try {
            if (index.exists()) BookSafety.parseLibrary(index.readText()) else emptyList()
        } catch (_: Exception) {
            emptyList()
        }.filter { bookFile(it).exists() }
        state.value = list
        loaded = true
        return list
    }

    private fun ensureLoaded() {
        if (!loaded) load()
    }

    /** Makes [list] the library at once, then writes the index (writes are serialized by the lock). */
    private fun persist(list: List<LibraryBook>) {
        state.value = list
        loaded = true
        val json = buildJsonObject {
            put("version", 1)
            put("books", JsonArray(list.map { it.record }))
        }
        writeAtomically(index, json.toString().toByteArray())
    }

    private fun newId() =
        java.lang.Long.toString(now(), 36) + (1..5).map { "0123456789abcdefghijklmnopqrstuvwxyz"[random.nextInt(36)] }.joinToString("")

    /** One record object as a typed entry (the same coercion as loading). */
    private fun typed(record: JsonObject): LibraryBook =
        BookSafety.parseLibrary(buildJsonObject { put("books", JsonArray(listOf(record))) }.toString()).single()

    /**
     * Copies a picked file into the library; [copy] writes its bytes to the given file. Throws [IllegalArgumentException]
     * with a readable message for unsupported, too large or empty files.
     */
    @Synchronized
    fun add(rawFileName: String, size: Long, copy: (File) -> Unit): LibraryBook {
        val fileName = BookSafety.sanitizeFileName(rawFileName)
        val format = BookFormat.formatOf(fileName)
            ?: throw IllegalArgumentException(
                "“$fileName” is not a supported book. Use EPUB, MOBI, AZW3, PDF, FB2, CBZ or an audio file (M4B, M4A, MP3, AAC, OGG, OPUS, FLAC, WAV)."
            )
        ensureLoaded()
        val limit = BookSafety.maxBytesFor(format)
        if (size > limit) {
            val shown = if (limit >= 1_073_741_824L) "${limit / 1_073_741_824L} GB" else "${Math.round(limit / 1_048_576.0)} MB"
            throw IllegalArgumentException("“$fileName” is too large (limit $shown).")
        }
        if (size == 0L) throw IllegalArgumentException("“$fileName” is empty.")
        val audio = format == BookFormat.AUDIO
        val record = buildJsonObject {
            put("id", newId())
            put("title", if (audio) Audio.cleanAudioTitle(fileName) else fileName.replace(Regex("\\.[^.]+$"), ""))
            put("author", "")
            put("format", format)
            put("fileName", fileName)
            put("size", size)
            put("addedAt", now())
            put("openedAt", 0)
            put("fraction", 0)
            put("cfi", JsonNull)
            put("hasCover", false)
            put("bookmarks", JsonArray(emptyList()))
            put("highlights", JsonArray(emptyList()))
            if (audio) {
                put("durationMs", 0)
                put("positionMs", 0)
                put("speed", 0)
                put("audioMarks", JsonArray(emptyList()))
                put("lastListenedAt", 0)
            }
        }
        val book = typed(record)
        bookDir(book.id).mkdirs()
        try {
            copy(bookFile(book))
        } catch (e: Exception) {
            bookDir(book.id).deleteRecursively()
            throw e
        }
        persist(listOf(book) + state.value)
        return book
    }

    /** Changes one book's record; a null value removes the field (title/author/cover, progress, last opened). */
    @Synchronized
    fun update(id: String, patch: Map<String, JsonElement?>) {
        val list = state.value
        if (list.none { it.id == id }) return
        persist(
            list.map { b ->
                if (b.id != id) return@map b
                val merged = b.record.toMutableMap()
                for ((k, v) in patch) if (v == null) merged.remove(k) else merged[k] = v
                merged["id"] = JsonPrimitive(id)
                typed(JsonObject(merged))
            }
        )
    }

    /** Marks a book finished (fraction 1) or unread again (fraction 0, position cleared). */
    fun setFinished(id: String, finished: Boolean) {
        val audio = byId(id)?.format == BookFormat.AUDIO
        val patch = if (finished) {
            mapOf("fraction" to JsonPrimitive(1), "finishedAt" to JsonPrimitive(now()))
        } else {
            mapOf("fraction" to JsonPrimitive(0), "cfi" to JsonNull, "finishedAt" to null)
        }
        update(id, if (audio) patch + ("positionMs" to JsonPrimitive(0)) else patch)
    }

    @Synchronized
    fun remove(id: String) {
        // the id is checked like the index's ids, so a bad one can never point outside the library
        if (Regex("^[a-z0-9]{1,40}$", RegexOption.IGNORE_CASE).matches(id)) bookDir(id).deleteRecursively()
        persist(state.value.filter { it.id != id })
    }

    /** Saves the cover the reader extracted (a data:image/jpeg;base64,… URL). */
    @Synchronized
    fun saveCover(id: String, dataUrl: String) {
        val book = byId(id) ?: return
        val b64 = BookSafety.coverBase64(dataUrl) ?: return
        val bytes = try {
            Base64.getDecoder().decode(b64)
        } catch (_: IllegalArgumentException) {
            return
        }
        writeAtomically(coverFile(book), bytes)
        update(id, mapOf("hasCover" to JsonPrimitive(true)))
    }

    fun byId(id: String): LibraryBook? = state.value.firstOrNull { it.id == id }

    fun bookmarks(b: LibraryBook): List<Bookmark> = BookMarks.cleanBookmarks(b.record["bookmarks"])

    fun highlights(b: LibraryBook): List<Highlight> = BookMarks.cleanHighlights(b.record["highlights"])

    fun setBookmarks(id: String, list: List<Bookmark>) = update(
        id,
        mapOf(
            "bookmarks" to JsonArray(
                list.map {
                    buildJsonObject {
                        put("id", it.id)
                        put("cfi", it.cfi)
                        put("label", it.label)
                        put("fraction", it.fraction)
                        put("at", it.at)
                        if (it.note != null) put("note", it.note)
                    }
                }
            )
        )
    )

    fun setHighlights(id: String, list: List<Highlight>) = update(
        id,
        mapOf(
            "highlights" to JsonArray(
                list.map {
                    buildJsonObject {
                        put("cfi", it.cfi)
                        put("text", it.text)
                        put("color", it.color)
                        put("at", it.at)
                        if (it.note != null) put("note", it.note)
                    }
                }
            )
        )
    )
}

enum class LibraryMode { LIST, GRID }

/** How the library list looks; books/view.json, phone-only like the library (mobile/src/data/libraryView.ts). */
data class LibraryView(
    val mode: LibraryMode = LibraryMode.LIST,
    val format: FormatFilter = FormatFilter.ALL,
    val sort: SortKey = SortKey.RECENT
)

class LibraryViewStore(documents: File) {
    private val file = File(File(documents, "books"), "view.json")

    fun load(): LibraryView = try {
        val r = Json.parseToJsonElement(file.readText()) as JsonObject
        fun s(k: String) = (r[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
        LibraryView(
            if (s("mode") == "grid") LibraryMode.GRID else LibraryMode.LIST,
            FormatFilter.entries.firstOrNull { it.name.lowercase() == s("format") } ?: FormatFilter.ALL,
            SortKey.entries.firstOrNull { it.name.lowercase() == s("sort") } ?: SortKey.RECENT
        )
    } catch (_: Exception) {
        LibraryView()
    }

    /** A view preference is not worth an error: failures are ignored. */
    fun save(v: LibraryView) {
        val json = buildJsonObject {
            put("mode", v.mode.name.lowercase())
            put("format", v.format.name.lowercase())
            put("sort", v.sort.name.lowercase())
        }
        runCatching { writeAtomically(file, json.toString().toByteArray()) }
    }
}

/**
 * Minutes read per book per day, kept in books/reading-time.json (phone-only; mobile/src/data/readingTime.ts).
 * The reader adds time with [add] and calls [save] now and then; losing a few minutes is fine.
 */
class ReadingTimeStore(documents: File) {
    private val file = File(File(documents, "books"), "reading-time.json")
    private val state = MutableStateFlow<Minutes>(emptyMap())
    val days: StateFlow<Minutes> = state.asStateFlow()
    private var loaded = false
    private var dirty = false

    @Synchronized
    fun load() {
        if (loaded) return
        val disk = runCatching { if (file.exists()) ReadingTime.parse(file.readText()) else emptyMap() }.getOrDefault(emptyMap())
        // time added before loading finished is kept on top of what was on disk
        val out = disk.toMutableMap()
        for ((id, d) in state.value) out[id] = (out[id] ?: emptyMap()) + d
        state.value = out
        loaded = true
    }

    /** Credits [ms] (starting at [from]) to a book, e.g. reading or listening. */
    @Synchronized
    fun add(bookId: String, from: Long, ms: Long) {
        if (ms <= 0) return
        state.value = ReadingTime.addMs(state.value, bookId, from, ms)
        dirty = true
    }

    @Synchronized
    fun save() {
        if (!dirty) return
        dirty = false
        runCatching { writeAtomically(file, ReadingTime.stringify(state.value).toByteArray()) }
    }

    fun minutesOn(day: String, bookId: String? = null): Long = ReadingTime.minutesOn(state.value, day, bookId)
}
