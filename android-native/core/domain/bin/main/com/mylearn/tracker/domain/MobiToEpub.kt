package com.mylearn.tracker.domain

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Entities

/**
 * Turns a classic MOBI / AZW book (MOBI 6, PalmDOC or no compression) into an EPUB, so the EPUB reader can show it.
 * Files that are only KF8 (AZW3) or use HUFF/CDIC compression are not handled: [convert] throws for them.
 */
object MobiToEpub {
    class Unsupported(message: String) : Exception(message)

    private class Image(val name: String, val mime: String, val bytes: ByteArray)

    fun convert(source: File, target: File) {
        val bytes = source.readBytes()
        val epub = convert(bytes)
        target.parentFile?.mkdirs()
        val tmp = File(target.path + ".tmp")
        tmp.writeBytes(epub)
        if (!tmp.renameTo(target)) {
            target.delete()
            check(tmp.renameTo(target)) { "Could not save the converted book." }
        }
    }

    fun convert(d: ByteArray): ByteArray {
        if (d.size < 100 || String(d, 60, 8, Charsets.ISO_8859_1) != "BOOKMOBI") throw Unsupported("This is not a MOBI book.")
        val buf = ByteBuffer.wrap(d)
        val n = buf.getShort(76).toInt() and 0xFFFF
        val offs = IntArray(n + 1) { if (it < n) buf.getInt(78 + 8 * it) else d.size }
        fun record(i: Int) = d.copyOfRange(offs[i], offs[i + 1])
        val r0 = record(0)
        val h = ByteBuffer.wrap(r0)
        val compression = h.getShort(0).toInt() and 0xFFFF
        val textRecords = h.getShort(8).toInt() and 0xFFFF
        if (compression != 1 && compression != 2) throw Unsupported("This MOBI book uses a compression that is not supported.")
        if (String(r0, 16, 4, Charsets.ISO_8859_1) != "MOBI") throw Unsupported("This MOBI book has no header.")
        val headerLen = h.getInt(20)
        val charset = if (h.getInt(28) == 65001) Charsets.UTF_8 else Charset.forName("windows-1252")
        val version = h.getInt(36)
        val firstImage = h.getInt(108)
        val extra = if (headerLen >= 228) h.getShort(242).toInt() and 0xFFFF else 0
        if (version >= 8) throw Unsupported("This is a KF8 (AZW3) book, which is not supported yet.")
        val title = runCatching {
            val off = h.getInt(84)
            val len = h.getInt(88)
            String(r0, off, len, charset)
        }.getOrDefault("").ifBlank { "Book" }

        val text = ByteArrayOutputStream()
        for (i in 1..textRecords) {
            var rec = record(i)
            rec = stripTrailing(rec, extra)
            if (compression == 2) text.write(palmDecompress(rec)) else text.write(rec)
        }
        val images = ArrayList<Image>()
        val imageBy = HashMap<Int, Image>()
        if (firstImage in 1 until n) {
            for (i in firstImage until n) {
                val b = record(i)
                val mime = sniff(b) ?: continue
                val img = Image("img${i - firstImage + 1}.${mime.substringAfter('/').replace("jpeg", "jpg")}", mime, b)
                images.add(img)
                imageBy[i - firstImage + 1] = img
            }
        }
        // one char per byte, so the file positions links point to stay valid
        return build(String(text.toByteArray(), Charsets.ISO_8859_1), charset, title, images, imageBy)
    }

    private fun build(raw: String, charset: Charset, title: String, images: List<Image>, imageBy: Map<Int, Image>): ByteArray {
        // chunk boundaries at page breaks (small pieces are merged so a book is not hundreds of files)
        val breaks = Regex("<mbp:pagebreak\\s*/?>", RegexOption.IGNORE_CASE).findAll(raw).map { it.range.first }.toList()
        val starts = arrayListOf(0)
        for (p in breaks) if (p - starts.last() >= 6000) starts.add(p)
        val ends = starts.drop(1) + raw.length
        fun chunkOf(pos: Int): Int {
            var lo = 0
            var hi = starts.size - 1
            while (lo < hi) {
                val mid = (lo + hi + 1) / 2
                if (starts[mid] <= pos) lo = mid else hi = mid - 1
            }
            return lo
        }
        val targets = Regex("filepos=\"?(\\d+)\"?", RegexOption.IGNORE_CASE).findAll(raw)
            .mapNotNull { it.groupValues[1].toIntOrNull() }.filter { it in 0 until raw.length }.toSortedSet()
        val files = ArrayList<Pair<String, String>>() // file name -> xhtml
        val heads = ArrayList<String>()
        for (c in starts.indices) {
            val a = starts[c]
            val b = ends[c]
            val sb = StringBuilder()
            var at = a
            for (t in targets.subSet(a, b)) {
                var cut = t
                val lt = raw.lastIndexOf('<', t)
                val gt = raw.lastIndexOf('>', t)
                if (raw.getOrNull(t) != '<' && lt > gt && lt >= a) cut = lt
                if (cut < at) continue
                sb.append(raw, at, cut).append("<a id=\"fp").append(t).append("\"></a>")
                at = cut
            }
            sb.append(raw, at, b)
            var part = sb.toString()
            part = part.replace(Regex("<head\\b.*?</head>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
                .replace(Regex("<guide\\b.*?</guide>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
                .replace(Regex("</?mbp:[^>]*>", RegexOption.IGNORE_CASE), "")
                .replace(Regex("filepos=\"?(\\d+)\"?", RegexOption.IGNORE_CASE)) {
                    val t = it.groupValues[1].toIntOrNull() ?: 0
                    "href=\"c${chunkOf(t.coerceIn(0, raw.length - 1))}.xhtml#fp$t\""
                }
                .replace(Regex("(?:hi|lo)?recindex=\"?(\\d+)\"?", RegexOption.IGNORE_CASE)) { m ->
                    val img = imageBy[m.groupValues[1].toIntOrNull() ?: -1]
                    if (m.value.startsWith("recindex", ignoreCase = true) && img != null) "src=\"${img.name}\"" else ""
                }
            val decoded = String(part.toByteArray(Charsets.ISO_8859_1), charset)
            val doc = Jsoup.parseBodyFragment(decoded)
            val heading = doc.body().select("h1,h2,h3").firstOrNull()?.text()?.trim().orEmpty()
            heads.add(heading.take(80))
            files.add("c$c.xhtml" to xhtml(doc, title))
        }

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            val mime = "application/epub+zip".toByteArray()
            val crc = CRC32().apply { update(mime) }
            z.putNextEntry(
                ZipEntry("mimetype").apply {
                    method = ZipEntry.STORED
                    size = mime.size.toLong()
                    compressedSize = mime.size.toLong()
                    this.crc = crc.value
                }
            )
            z.write(mime)
            z.closeEntry()
            fun put(name: String, data: ByteArray) {
                z.putNextEntry(ZipEntry(name))
                z.write(data)
                z.closeEntry()
            }
            put(
                "META-INF/container.xml",
                (
                    "<?xml version=\"1.0\"?><container version=\"1.0\" xmlns=\"urn:oasis:names:tc:opendocument:xmlns:container\">" +
                        "<rootfiles><rootfile full-path=\"content.opf\" media-type=\"application/oebps-package+xml\"/></rootfiles></container>"
                    ).toByteArray()
            )
            val manifest = StringBuilder("<item id=\"nav\" href=\"nav.xhtml\" media-type=\"application/xhtml+xml\" properties=\"nav\"/>")
            val spine = StringBuilder()
            files.forEachIndexed { i, (name, _) ->
                manifest.append("<item id=\"c$i\" href=\"$name\" media-type=\"application/xhtml+xml\"/>")
                spine.append("<itemref idref=\"c$i\"/>")
            }
            images.forEachIndexed { i, img -> manifest.append("<item id=\"i$i\" href=\"${img.name}\" media-type=\"${img.mime}\"/>") }
            put(
                "content.opf",
                (
                    "<?xml version=\"1.0\" encoding=\"UTF-8\"?><package xmlns=\"http://www.idpf.org/2007/opf\" version=\"3.0\" " +
                        "unique-identifier=\"id\"><metadata xmlns:dc=\"http://purl.org/dc/elements/1.1/\">" +
                        "<dc:identifier id=\"id\">mobi-${title.hashCode()}</dc:identifier><dc:title>${esc(title)}</dc:title>" +
                        "<dc:language>en</dc:language></metadata><manifest>$manifest</manifest><spine>$spine</spine></package>"
                    ).toByteArray()
            )
            val nav = StringBuilder()
            files.forEachIndexed { i, (name, _) ->
                nav.append("<li><a href=\"$name\">${esc(heads[i].ifEmpty { if (i == 0) title else "Part ${i + 1}" })}</a></li>")
            }
            put(
                "nav.xhtml",
                (
                    "<?xml version=\"1.0\" encoding=\"UTF-8\"?><html xmlns=\"http://www.w3.org/1999/xhtml\" " +
                        "xmlns:epub=\"http://www.idpf.org/2007/ops\"><head><title>Contents</title></head><body>" +
                        "<nav epub:type=\"toc\"><ol>$nav</ol></nav></body></html>"
                    ).toByteArray()
            )
            for ((name, x) in files) put(name, x.toByteArray())
            for (img in images) put(img.name, img.bytes)
        }
        return out.toByteArray()
    }

    private fun xhtml(doc: Document, title: String): String {
        doc.outputSettings().syntax(Document.OutputSettings.Syntax.xml).escapeMode(Entities.EscapeMode.xhtml).charset("UTF-8")
        doc.body().select("script,style,link,meta").remove()
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><html xmlns=\"http://www.w3.org/1999/xhtml\"><head><title>${esc(title)}</title>" +
            "</head><body>${doc.body().html()}</body></html>"
    }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun sniff(b: ByteArray): String? = when {
        b.size > 3 && b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte() -> "image/jpeg"
        b.size > 4 && b[0] == 0x89.toByte() && b[1] == 'P'.code.toByte() -> "image/png"
        b.size > 4 && b[0] == 'G'.code.toByte() && b[1] == 'I'.code.toByte() && b[2] == 'F'.code.toByte() -> "image/gif"
        else -> null
    }

    /** Drops the extra data some records carry after the text (multibyte overlaps and other trailing entries). */
    private fun stripTrailing(rec: ByteArray, flags: Int): ByteArray {
        var end = rec.size
        for (bit in 15 downTo 1) {
            if (flags and (1 shl bit) == 0) continue
            var size = 0
            var shift = 0
            var p = end - 1
            while (p >= 0) {
                val v = rec[p].toInt() and 0xFF
                size = size or ((v and 0x7F) shl shift)
                shift += 7
                p--
                if (v and 0x80 != 0 || shift > 28) break
            }
            end = (end - size).coerceAtLeast(0)
        }
        if (flags and 1 != 0 && end > 0) end = (end - ((rec[end - 1].toInt() and 3) + 1)).coerceAtLeast(0)
        return rec.copyOf(end)
    }

    /** PalmDOC LZ77. */
    private fun palmDecompress(src: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(src.size * 3)
        var buf = ByteArray(src.size * 4 + 16)
        var n = 0
        fun put(b: Int) {
            if (n == buf.size) buf = buf.copyOf(buf.size * 2)
            buf[n++] = b.toByte()
        }
        var i = 0
        while (i < src.size) {
            val c = src[i++].toInt() and 0xFF
            when {
                c == 0 || c in 0x09..0x7F -> put(c)

                c in 0x01..0x08 -> repeat(c) { if (i < src.size) put(src[i++].toInt() and 0xFF) }

                c >= 0xC0 -> {
                    put(' '.code)
                    put(c xor 0x80)
                }

                else -> {
                    if (i >= src.size) break
                    val pair = ((c shl 8) or (src[i++].toInt() and 0xFF)) and 0x3FFF
                    val dist = pair shr 3
                    val len = (pair and 7) + 3
                    if (dist == 0 || dist > n) continue
                    repeat(len) { put(buf[n - dist].toInt() and 0xFF) }
                }
            }
        }
        out.write(buf, 0, n)
        return out.toByteArray()
    }
}
