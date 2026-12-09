package com.mylearn.tracker.domain

import kotlin.math.floor
import kotlin.random.Random
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/** File type of a library entry (mobile/src/domain/bookFormat.ts). Formats are the stored strings. */
object BookFormat {
    /** A library entry is an e-book ('epub', 'mobi', 'pdf', 'fb2', 'cbz') or an audiobook ('audio'). */
    const val AUDIO = "audio"

    val EBOOK_EXTENSIONS: Map<String, String> = mapOf(
        "epub" to "epub",
        "mobi" to "mobi",
        "azw" to "mobi",
        "azw3" to "mobi",
        "prc" to "mobi",
        "pdf" to "pdf",
        "fb2" to "fb2",
        "cbz" to "cbz"
    )

    /** Audio containers the player can stream from a local file. */
    val AUDIO_EXTENSIONS = listOf("m4a", "m4b", "mp4", "mp3", "aac", "ogg", "opus", "flac", "wav", "webm", "mka")

    val BOOK_EXTENSIONS: Map<String, String> = EBOOK_EXTENSIONS + AUDIO_EXTENSIONS.associateWith { AUDIO }

    private val EXT = Regex("\\.([a-z0-9]+)$", RegexOption.IGNORE_CASE)

    fun extensionOf(fileName: String): String? = EXT.find(fileName)?.groupValues?.get(1)?.lowercase()

    fun formatOf(fileName: String): String? = extensionOf(fileName)?.let { BOOK_EXTENSIONS[it] }

    fun isAudioFile(fileName: String): Boolean = formatOf(fileName) == AUDIO
}

/** A bookmark in an e-book; [cfi] is an EPUB CFI or 'pdf:<page>:<offset>'. */
data class Bookmark(val id: String, val cfi: String, val label: String, val fraction: Double, val at: Long, val note: String? = null)

data class Highlight(val cfi: String, val text: String, val color: String, val at: Long, val note: String? = null)

/** Pure helpers for a book's bookmarks and highlights (mobile/src/domain/bookMarks.ts). */
object BookMarks {
    val HIGHLIGHT_COLORS = listOf("#f2c744", "#6fcf97", "#56b4e9", "#f2a1c0")

    private val PDF_PAGE = Regex("^pdf:(\\d+):")

    /** Two PDF positions ('pdf:<page>:<offset>') count as the same mark when on the same page. */
    fun sameSpot(a: String, b: String): Boolean {
        if (a == b) return true
        val pa = PDF_PAGE.find(a) ?: return false
        val pb = PDF_PAGE.find(b) ?: return false
        return pa.groupValues[1] == pb.groupValues[1]
    }

    fun findBookmark(list: List<Bookmark>, cfi: String?): Bookmark? =
        if (cfi.isNullOrEmpty()) null else list.firstOrNull { sameSpot(it.cfi, cfi) }

    /** Adds a bookmark at [cfi], or removes the one already there. */
    fun toggleBookmark(
        list: List<Bookmark>,
        cfi: String,
        label: String,
        fraction: Double,
        at: Long,
        random: Random = Random.Default
    ): List<Bookmark> {
        val hit = findBookmark(list, cfi)
        if (hit != null) return list.filter { it !== hit }
        val mark = Bookmark(MediaJs.markId(at, random), cfi, label.ifEmpty { "Bookmark" }, fraction, at)
        return (list + mark).sortedBy { it.fraction }
    }

    fun removeBookmark(list: List<Bookmark>, id: String): List<Bookmark> = list.filter { it.id != id }

    /** Adds a highlight, replacing one with the same cfi (so recolouring doesn't duplicate). */
    fun addHighlight(list: List<Highlight>, h: Highlight): List<Highlight> = list.filter { it.cfi != h.cfi } + h

    fun removeHighlight(list: List<Highlight>, cfi: String): List<Highlight> = list.filter { it.cfi != cfi }

    /** Tolerant reader for old or damaged library records. */
    fun cleanBookmarks(raw: JsonElement?): List<Bookmark> {
        if (raw !is JsonArray) return emptyList()
        return raw.mapNotNull { b ->
            if (b !is JsonObject) return@mapNotNull null
            val id = MediaJs.string(b["id"]) ?: return@mapNotNull null
            val cfi = MediaJs.string(b["cfi"]) ?: return@mapNotNull null
            Bookmark(
                id = id,
                cfi = cfi,
                label = MediaJs.stringOf(b["label"]),
                fraction = MediaJs.numberOrZero(b["fraction"]),
                at = Math.round(MediaJs.numberOrZero(b["at"])),
                note = MediaJs.string(b["note"])
            )
        }
    }

    fun cleanHighlights(raw: JsonElement?): List<Highlight> {
        if (raw !is JsonArray) return emptyList()
        return raw.mapNotNull { h ->
            if (h !is JsonObject) return@mapNotNull null
            val cfi = MediaJs.string(h["cfi"]) ?: return@mapNotNull null
            Highlight(
                cfi = cfi,
                text = MediaJs.stringOf(h["text"]),
                color = MediaJs.string(h["color"]) ?: HIGHLIGHT_COLORS[0],
                at = Math.round(MediaJs.numberOrZero(h["at"])),
                note = MediaJs.string(h["note"])?.takeIf { it.isNotEmpty() }?.take(2000)
            )
        }
    }
}

/** A byte range of a book file the reader may read. */
data class Chunk(val offset: Long, val length: Long)

/**
 * One entry of library.json after [BookSafety.parseLibrary]. [record] is the whole stored object (bookmarks,
 * highlights and any other field stay there); the typed fields are the coerced ones.
 */
data class LibraryBook(
    override val id: String,
    override val title: String,
    override val author: String,
    override val format: String,
    override val fileName: String,
    val size: Long,
    override val addedAt: Long,
    override val openedAt: Long,
    override val fraction: Double,
    val cfi: String?,
    val hasCover: Boolean,
    override val finishedAt: Long?,
    /** only for format 'audio' */
    val audio: AudioFields?,
    val record: JsonObject
) : ListBook

/** Pure checks for the e-book import and the reader bridge (mobile/src/domain/bookSafety.ts). */
object BookSafety {
    /** Largest file the library accepts (the reader holds the whole file in memory while opening it). */
    const val MAX_BOOK_BYTES = 300L * 1024 * 1024

    /** Audiobooks are streamed from the file (never loaded into memory), so they may be much larger. */
    const val MAX_AUDIO_BYTES = 2L * 1024 * 1024 * 1024

    fun maxBytesFor(format: String): Long = if (format == BookFormat.AUDIO) MAX_AUDIO_BYTES else MAX_BOOK_BYTES

    /** Largest piece of a book the reader may ask for in one request. */
    const val MAX_CHUNK_BYTES = 1024L * 1024

    /** Largest cover image we store (a data URL's base64 text). */
    const val MAX_COVER_B64 = 2 * 1024 * 1024

    private fun isInteger(d: Double) = d.isFinite() && d == floor(d)

    /** Validates an {offset, length} request against the file size; clamps the length. Null = reject. */
    fun clampChunk(offset: Double?, length: Double?, size: Long): Chunk? {
        if (offset == null || length == null || !isInteger(offset) || !isInteger(length)) return null
        if (size < 0 || offset < 0 || length <= 0 || offset >= size) return null
        val o = offset.toLong()
        return Chunk(o, minOf(minOf(length, MAX_CHUNK_BYTES.toDouble()).toLong(), size - o))
    }

    /** [clampChunk] for values straight from a JSON message (strings and other non-numbers are rejected). */
    fun clampChunk(offset: JsonElement?, length: JsonElement?, size: Long): Chunk? {
        fun num(e: JsonElement?): Double? {
            val p = e as? JsonPrimitive ?: return null
            if (p.isString || p.content == "null" || p.booleanOrNull != null) return null
            return p.content.toDoubleOrNull()
        }
        return clampChunk(num(offset), num(length), size)
    }

    private val PATH_SEP = Regex("[/\\\\]")
    private val UNSAFE = Regex("[\\u0000-\\u001f\\u007f<>:\"|?*]")
    private val DOTS = Regex("^\\.+$")
    private val EXT = Regex("\\.[a-z0-9]{1,8}$", RegexOption.IGNORE_CASE)

    /** A file name safe to show and store: no path parts or control characters, bounded length. */
    fun sanitizeFileName(name: String?): String {
        val base = (name ?: "").split(PATH_SEP).last()
        val clean = MediaJs.trim(base.replace(UNSAFE, ""))
        if (clean.isEmpty() || DOTS.matches(clean)) return "book"
        if (clean.length <= 120) return clean
        val ext = EXT.find(clean)?.value ?: ""
        return clean.substring(0, 120 - ext.length) + ext
    }

    private val COVER = Regex("^data:image/(?:jpeg|png|webp);base64,([A-Za-z0-9+/]+={0,2})$")

    /** The base64 of a data:image/(jpeg|png|webp);base64 URL, or null if it is anything else or too big. */
    fun coverBase64(dataUrl: String?): String? {
        if (dataUrl == null || dataUrl.length > MAX_COVER_B64 + 40) return null
        val m = COVER.find(dataUrl) ?: return null
        return m.groupValues[1].takeIf { it.length <= MAX_COVER_B64 }
    }

    private val FORMATS = setOf("epub", "mobi", "pdf", "fb2", "cbz", "audio")
    private val ID = Regex("^[a-z0-9]{1,40}$", RegexOption.IGNORE_CASE)
    private val json = Json { ignoreUnknownKeys = true }

    /** Reads library.json text tolerantly: bad JSON or bad entries are dropped, fields are coerced. */
    fun parseLibrary(text: String): List<LibraryBook> {
        val raw = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonObject ?: return emptyList()
        val list = raw["books"] as? JsonArray ?: return emptyList()
        val seen = HashSet<String>()
        val out = mutableListOf<LibraryBook>()
        fun num(v: JsonElement?) = MediaJs.finiteNumber(v) ?: 0.0
        fun str(v: JsonElement?) = MediaJs.string(v) ?: ""
        for (b in list) {
            if (b !is JsonObject) continue
            val id = str(b["id"])
            val format = str(b["format"])
            if (!ID.matches(id) || id in seen || format !in FORMATS) continue
            seen += id
            val finished = MediaJs.finiteNumber(b["finishedAt"])?.takeIf { it > 0 }
            out += LibraryBook(
                id = id,
                title = str(b["title"]),
                author = str(b["author"]),
                format = format,
                fileName = sanitizeFileName(MediaJs.string(b["fileName"]) ?: b["fileName"]?.let { MediaJs.stringOf(it) }),
                size = Math.round(maxOf(0.0, num(b["size"]))),
                addedAt = Math.round(num(b["addedAt"])),
                openedAt = Math.round(num(b["openedAt"])),
                fraction = num(b["fraction"]).coerceIn(0.0, 1.0),
                cfi = MediaJs.string(b["cfi"]),
                hasCover = (b["hasCover"] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull == true,
                finishedAt = finished?.let { Math.round(it) },
                audio = if (format == BookFormat.AUDIO) Audio.normalizeAudioFields(b) else null,
                record = b
            )
        }
        return out
    }
}
