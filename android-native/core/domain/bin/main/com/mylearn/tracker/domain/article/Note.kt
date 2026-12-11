package com.mylearn.tracker.domain.article

import com.mylearn.tracker.domain.Text
import com.mylearn.tracker.domain.jsTrim
import com.mylearn.tracker.domain.jsTrimEnd
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * The Markdown escaping helpers of mobile/src/article/markdown.ts. The HTML-to-Markdown converter itself
 * comes with article capture (plan P7.3).
 */
object ArticleMarkdown {
    private val INLINE = Regex("[\\\\`*_{}\\[\\]<>#|~$&]")
    private val LIST = Regex("^(\\s*)([-+])(\\s|$)")
    private val ORDERED = Regex("^(\\s*)(\\d{1,9})([.)])(\\s|$)")
    private val SETEXT = Regex("^(\\s*)(=+\\s*)$")
    private val CARD = Regex("^(\\s*)(?:(\\*\\*|__)?)([QqAa])(\\2?)(\\s*[:：])")
    private val RULE = Regex("^(\\s*)(---+|___+|\\*\\*\\*+)\\s*$")
    private val SCHEME = Regex("^[a-z][a-z0-9+.-]*:", RegexOption.IGNORE_CASE)
    private val HTTP = Regex("^https?:", RegexOption.IGNORE_CASE)
    private val WS = "${Text.JS_SPACE}+".toRegex()

    fun escapeInline(text: String): String = text.replace(INLINE) { if (it.value == "&") "&amp;" else "\\" + it.value }

    /** Escapes what only matters at the start of a line (list markers, quotes, setext rules, Q:/A: flashcard lines). */
    fun escapeLineStart(line: String): String = line
        .replaceFirst(LIST, "$1\\\\$2$3")
        .replaceFirst(ORDERED, "$1$2\\\\$3$4")
        .replaceFirst(SETEXT, "$1\\\\$2")
        .let { s ->
            CARD.find(s)?.let { m -> m.groupValues.let { g -> s.replaceRange(m.range, "${g[1]}${g[2]}\\${g[3]}${g[4]}${g[5]}") } }
                ?: s
        }
        .replaceFirst(RULE, "$1\\\\$2")

    /** A URL that is safe inside a Markdown link: absolute http(s) only, no characters that end the link early. */
    fun safeHttpUrl(raw: String?, base: String? = null): String? {
        if (raw == null) return null
        val t = jsTrim(raw)
        if (t.isEmpty() || t.startsWith("#")) return null
        if (SCHEME.containsMatchIn(t) && !HTTP.containsMatchIn(t)) return null
        val u = (if (base != null) base.toHttpUrlOrNull()?.resolve(t) else t.toHttpUrlOrNull()) ?: return null
        if (u.host.isEmpty() || u.username.isNotEmpty() || u.password.isNotEmpty()) return null
        val href = u.toString()
        if (href.length > 2000) return null
        return href.replace(Regex("[()<>\"\\\\${Text.JS_SPACE.drop(1).dropLast(1)}]")) { "%" + "%02X".format(it.value[0].code) }
    }

    internal fun finishParagraph(inline: String): String {
        val t = jsTrim(
            inline.replace(Regex("[ \\t]+\\\\\\n"), "\\\\\n").replace(Regex("\\\\\\n[ \\t]+"), "\\\\\n")
                .replace(Regex("(?:\\\\\\n)+$"), "").replace(Regex("^(?:\\\\\\n)+"), "").replace(Regex(" {2,}"), " ")
        )
        if (t.isEmpty()) return ""
        return t.split("\n").joinToString("\n") { escapeLineStart(it) }
    }

    /** Pasted plain text as safe Markdown paragraphs. */
    fun plainTextToMarkdown(text: String, maxChars: Int = 200_000): String {
        val clean = text.replace(
            Regex("\\r\\n?"),
            "\n"
        ).replace(Regex("[\\u0000-\\u0008\\u000b\\u000c\\u000e-\\u001f\\u007f]"), "").take(maxChars)
        val parts = if (Regex("\\n[ \\t]*\\n").containsMatchIn(clean)) clean.split(Regex("\\n[ \\t]*\\n+")) else clean.split("\n")
        return parts.map { finishParagraph(escapeInline(it.replace(WS, " "))) }.filter { it.isNotEmpty() }.joinToString("\n\n")
    }
}

enum class ArticleKind { ARTICLE, PASTED, LINK }

data class NoteParts(
    val title: String,
    val url: String,
    /** yyyy-MM-dd */
    val day: String,
    val byline: String? = null,
    val siteName: String? = null,
    /** Markdown, already safe (from the converter or [ArticleMarkdown.plainTextToMarkdown]) */
    val body: String,
    /** lead picture as a data: URI, shown above the title */
    val leadImage: String? = null,
    val kind: ArticleKind = ArticleKind.ARTICLE
)

/** The note of a saved article (mobile/src/article/note.ts). */
object ArticleNote {
    private val DATA_IMAGE = Regex("^data:image/(?:png|jpeg|gif|webp);base64,[A-Za-z0-9+/=]+$")
    private val EMPTY_LINK = Regex("\\[\\s*]\\([^)\\s]*\\)")
    private val LEAD = Regex("^!\\[]\\((data:image/[a-z]+;base64,[A-Za-z0-9+/=]+)\\)")
    private val EMBEDDED = Regex("!\\[(?:\\\\.|[^\\]\\\\])*]\\(data:image/[a-z]+;base64,[A-Za-z0-9+/=]+\\)")
    private val EMPTY_BYLINE = Regex("^(?:by\\s+)?(?:contributors?|staff|admin|editors?|unknown|anonymous)", RegexOption.IGNORE_CASE)
    private val BY = Regex("^by\\s+", RegexOption.IGNORE_CASE)

    /** The page's own name when it matches the domain, otherwise the domain ("Wikimedia Foundation, Inc." becomes wikipedia.org). */
    fun displaySite(siteName: String?, url: String): String {
        val host = Urls.hostOf(url).removePrefix("www.")
        val parts = host.split(".")
        val label = (if (parts.size >= 2) parts[parts.size - 2] else "").lowercase()
        val name = jsTrim(siteName ?: "")
        val alnum = Regex("[^a-z0-9]")
        if (name.isNotEmpty() && label.isNotEmpty() && name.lowercase().replace(alnum, "").contains(label.replace(alnum, ""))) return name
        return host.ifEmpty { name.ifEmpty { "the web" } }
    }

    /** Bylines that say nothing ("Contributors to Wikimedia projects", "Staff", "admin") are left out. */
    fun usefulByline(byline: String?): String? {
        val t = jsTrim((byline ?: "").replace(Regex("${Text.JS_SPACE}+"), " "))
        if (t.isEmpty() || EMPTY_BYLINE.containsMatchIn(t)) return null
        return Urls.cleanTitle(t.replaceFirst(BY, ""), 120)
    }

    /** A reader-view layout: title, then site · author · date, then the text. */
    fun build(p: NoteParts): String {
        val href = ArticleMarkdown.safeHttpUrl(p.url)
        val host = ArticleMarkdown.escapeInline(displaySite(p.siteName, p.url))
        val parts = mutableListOf(if (href != null) "[$host]($href)" else host)
        usefulByline(p.byline)?.let { parts += "by ${ArticleMarkdown.escapeInline(it)}" }
        parts += "saved ${p.day}"
        val lead = if (safeDataImage(p.leadImage)) "![](${p.leadImage})\n\n" else ""
        val head = "$lead# ${ArticleMarkdown.escapeInline(
            Urls.cleanTitle(p.title).ifEmpty {
                "Untitled"
            }
        )}\n\n*${parts.joinToString(" · ")}*\n\n---\n\n"
        var body = jsTrim(p.body)
        if (p.kind == ArticleKind.LINK && body.isEmpty()) {
            body = if (href != null) {
                "Only the link was saved. Open the source to read it online:\n\n[${ArticleMarkdown.escapeInline(href)}]($href)"
            } else {
                "Only the link was saved."
            }
        }
        return head + fitBody(body, ArticleLimits.MAX_NOTE_CHARS - head.length)
    }

    /** Only a plain base64 raster data: URI may be embedded as the lead picture. */
    fun safeDataImage(uri: String?): Boolean = uri != null && DATA_IMAGE.matches(uri)

    /** The lead picture (data: URI) a saved note starts with, or null. */
    fun leadImageOf(markdown: String?): String? = LEAD.find(markdown ?: "")?.groupValues?.get(1)

    /** Keeps the note under the size the desktop accepts: drops embedded images (largest first), then cuts text at a paragraph. */
    fun fitBody(body: String, max: Int): String {
        var text = body
        while (text.length > max) {
            val img = EMBEDDED.findAll(text).maxByOrNull { it.value.length } ?: break
            // a picture that was the text of a link leaves an empty link behind: drop that too
            text = text.removeRange(img.range).replace(EMPTY_LINK, "")
        }
        if (text.length <= max) return text
        val cut = text.lastIndexOf("\n\n", max - 80)
        return jsTrimEnd(text.substring(0, if (cut > max / 2) cut else max - 80)) +
            "\n\n*(The rest of the article was too long to keep; open the source link to read on.)*"
    }

    /** The first lines of a Markdown body as plain text, for the preview. */
    fun previewText(markdown: String, maxChars: Int = 420): String {
        val plain = jsTrim(
            markdown.replace(Regex("!\\[(?:\\\\.|[^\\]\\\\])*]\\([^)]*\\)"), "")
                .replace(Regex("\\[([^\\]]*)]\\([^)]*\\)"), "$1")
                .replace(Regex("^[#>\\-*+${Text.JS_SPACE.drop(1).dropLast(1)}]+", RegexOption.MULTILINE), "")
                .replace(Regex("\\\\(.)"), "$1")
                .replace(Regex("[*_`~]"), "")
                .replace(Regex("[ \\t]+$", RegexOption.MULTILINE), "")
                .replace(Regex("\\n{2,}"), "\n")
        )
        return if (plain.length > maxChars) jsTrimEnd(plain.substring(0, maxChars)) + "…" else plain
    }
}
