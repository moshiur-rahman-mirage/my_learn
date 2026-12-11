package com.mylearn.tracker.domain

import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Base64
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import org.jsoup.Jsoup
import org.jsoup.parser.Parser

/** FB2 and CBZ books turned into an EPUB, so the EPUB reader can show them (like [MobiToEpub] does for MOBI). */
object OtherBooksToEpub {
    private class Part(val name: String, val mime: String, val data: ByteArray)

    private val IMAGE_EXT = setOf("jpg", "jpeg", "png", "gif", "webp")

    fun fromFb2(source: File, target: File) {
        val raw = source.readBytes()
        val doc = Jsoup.parse(raw.inputStream(), null, "", Parser.xmlParser())
        val title = doc.selectFirst("title-info > book-title")?.text().orEmpty().ifBlank { "Book" }
        val parts = ArrayList<Part>()
        val bodies = StringBuilder()
        val images = HashMap<String, String>()
        for (b in doc.select("binary")) {
            val id = b.attr("id")
            val type = b.attr("content-type").ifEmpty { "image/jpeg" }
            val data = runCatching { Base64.getMimeDecoder().decode(b.text()) }.getOrNull() ?: continue
            val name = "img${images.size + 1}." + type.substringAfter('/').replace("jpeg", "jpg")
            images[id] = name
            parts.add(Part(name, type, data))
        }
        val chapters = ArrayList<Pair<String, String>>()
        val main = doc.select("body").firstOrNull { it.attr("name") != "notes" } ?: doc.selectFirst("body")
        fun render(e: org.jsoup.nodes.Element): String = buildString {
            for (n in e.childNodes()) {
                if (n is org.jsoup.nodes.TextNode) {
                    append(esc(n.text()))
                    continue
                }
                val c = n as? org.jsoup.nodes.Element ?: continue
                when (c.tagName()) {
                    "p" -> append("<p>").append(render(c)).append("</p>")

                    "title" -> append("<h2>").append(render(c).replace(Regex("</?p>"), " ")).append("</h2>")

                    "subtitle" -> append("<h3>").append(render(c)).append("</h3>")

                    "epigraph", "cite", "poem", "stanza" -> append("<blockquote>").append(render(c)).append("</blockquote>")

                    "v" -> append("<p>").append(render(c)).append("</p>")

                    "text-author" -> append("<p><i>").append(render(c)).append("</i></p>")

                    "empty-line" -> append("<p>&#160;</p>")

                    "emphasis" -> append("<i>").append(render(c)).append("</i>")

                    "strong" -> append("<b>").append(render(c)).append("</b>")

                    "strikethrough" -> append("<s>").append(render(c)).append("</s>")

                    "sub" -> append("<sub>").append(render(c)).append("</sub>")

                    "sup" -> append("<sup>").append(render(c)).append("</sup>")

                    "code" -> append("<code>").append(render(c)).append("</code>")

                    "image" -> {
                        val href = c.attributes().firstOrNull { it.key.endsWith("href") }?.value?.removePrefix("#").orEmpty()
                        images[href]?.let { append("<p><img src=\"").append(it).append("\" alt=\"\"/></p>") }
                    }

                    "a" -> append(render(c))

                    else -> append(render(c))
                }
            }
        }
        val sections = main?.select("> section").orEmpty()
        if (sections.isEmpty()) {
            chapters.add(title to render(main ?: doc))
        } else {
            main?.selectFirst("> title")?.let { chapters.add(it.text() to "<h1>${esc(it.text())}</h1>") }
            for (s in sections) chapters.add((s.selectFirst("> title")?.text() ?: "").ifBlank { "Part ${chapters.size + 1}" } to render(s))
        }
        bodies.setLength(0)
        write(target, title, chapters.map { it.first }, chapters.map { it.second }, parts)
    }

    fun fromCbz(source: File, target: File) {
        val pages = ArrayList<Part>()
        ZipFile(source).use { z ->
            val names = z.entries().asSequence().filter { !it.isDirectory && it.name.substringAfterLast('.').lowercase() in IMAGE_EXT }
                .map { it.name }.sortedWith(naturalOrder()).toList()
            names.forEachIndexed { i, n ->
                val ext = n.substringAfterLast('.').lowercase().replace("jpeg", "jpg")
                val mime = if (ext == "jpg") "image/jpeg" else "image/$ext"
                pages.add(Part("p${i + 1}.$ext", mime, z.getInputStream(z.getEntry(n)).use { it.readBytes() }))
            }
        }
        if (pages.isEmpty()) throw MobiToEpub.Unsupported("This comic has no pages.")
        val title = source.parentFile?.name ?: "Comic"
        val bodies = pages.map {
            "<div style=\"text-align:center\"><img src=\"${it.name}\" alt=\"\" style=\"max-width:100%;height:auto\"/></div>"
        }
        write(target, title, pages.indices.map { "Page ${it + 1}" }, bodies, pages)
    }

    private val naturalOrder = Comparator<String> { a, b ->
        val x = Regex("\\d+|\\D+").findAll(a.lowercase()).map { it.value }.toList()
        val y = Regex("\\d+|\\D+").findAll(b.lowercase()).map { it.value }.toList()
        var r = 0
        for (i in 0 until minOf(x.size, y.size)) {
            val p = x[i]
            val q = y[i]
            r = if (p[0].isDigit() && q[0].isDigit()) {
                p.toBigInteger().compareTo(q.toBigInteger())
            } else {
                p.compareTo(q)
            }
            if (r != 0) break
        }
        if (r != 0) r else x.size - y.size
    }

    private fun write(target: File, title: String, heads: List<String>, bodies: List<String>, media: List<Part>) {
        target.parentFile?.mkdirs()
        val tmp = File(target.path + ".tmp")
        ZipOutputStream(tmp.outputStream()).use { z ->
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
            val nav = StringBuilder()
            bodies.indices.forEach { i ->
                manifest.append("<item id=\"c$i\" href=\"c$i.xhtml\" media-type=\"application/xhtml+xml\"/>")
                spine.append("<itemref idref=\"c$i\"/>")
                nav.append("<li><a href=\"c$i.xhtml\">${esc(heads.getOrNull(i).orEmpty().ifBlank { "Part ${i + 1}" })}</a></li>")
            }
            media.forEachIndexed { i, m -> manifest.append("<item id=\"m$i\" href=\"${m.name}\" media-type=\"${m.mime}\"/>") }
            put(
                "content.opf",
                (
                    "<?xml version=\"1.0\" encoding=\"UTF-8\"?><package xmlns=\"http://www.idpf.org/2007/opf\" version=\"3.0\" " +
                        "unique-identifier=\"id\"><metadata xmlns:dc=\"http://purl.org/dc/elements/1.1/\">" +
                        "<dc:identifier id=\"id\">book-${title.hashCode()}</dc:identifier><dc:title>${esc(title)}</dc:title>" +
                        "<dc:language>en</dc:language></metadata><manifest>$manifest</manifest><spine>$spine</spine></package>"
                    ).toByteArray()
            )
            put(
                "nav.xhtml",
                (
                    "<?xml version=\"1.0\" encoding=\"UTF-8\"?><html xmlns=\"http://www.w3.org/1999/xhtml\" " +
                        "xmlns:epub=\"http://www.idpf.org/2007/ops\"><head><title>Contents</title></head><body>" +
                        "<nav epub:type=\"toc\"><ol>$nav</ol></nav></body></html>"
                    ).toByteArray()
            )
            bodies.forEachIndexed { i, b ->
                val out = ByteArrayOutputStream()
                out.write(
                    (
                        "<?xml version=\"1.0\" encoding=\"UTF-8\"?><html xmlns=\"http://www.w3.org/1999/xhtml\"><head><title>${esc(
                            title
                        )}" +
                            "</title></head><body>$b</body></html>"
                        ).toByteArray()
                )
                put("c$i.xhtml", out.toByteArray())
            }
            for (m in media) put(m.name, m.data)
        }
        if (!tmp.renameTo(target)) {
            target.delete()
            check(tmp.renameTo(target)) { "Could not save the converted book." }
        }
    }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}
