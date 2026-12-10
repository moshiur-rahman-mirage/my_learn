package com.mylearn.tracker.domain.article

import net.dankito.readability4j.Readability4J
import net.dankito.readability4j.model.ReadabilityOptions
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

/** What [PageReader.read] returns for one page (mobile/src/article/extract.ts ExtractedArticle). */
class PageArticle(
    val title: String,
    val byline: String?,
    val siteName: String?,
    /** Markdown with absolute http(s) image URLs still in it */
    val markdown: String,
    val images: List<String>,
    /** the page's main picture (og:image / twitter:image, else the first picture of the article) */
    val leadImage: String?,
    /** readable characters, to spot paywalls and empty pages */
    val textLength: Int,
    val truncated: Boolean
)

/**
 * Reads the main article out of a web page, natively (decision 2026-12-08, replacing the hidden extractor WebView):
 * jsoup parses the page as inert data (no script runs, nothing loads), Readability4J picks the content block and
 * [HtmlToMarkdown] turns it into safe Markdown.
 */
object PageReader {
    /** Readability drops class names; the converter needs these to leave page furniture out (as keepClasses did in the WebView). */
    private val KEEP_CLASSES = listOf(
        "reference", "reflist", "references", "mw-editsection", "mw-empty-elt", "infobox", "navbox", "vertical-navbox", "sidebar", "ambox",
        "mbox-small", "hatnote", "noprint", "metadata", "navigation-not-searchable", "mw-cite-backlink", "toc", "printfooter", "catlinks",
        "shortdescription", "sr-only", "visually-hidden"
    )
    private val WS = Regex("\\s+")

    fun read(html: String, url: String, maxChars: Int = ArticleLimits.MAX_BODY_CHARS): PageArticle? {
        val doc: Document = Jsoup.parse(html, url)
        fun meta(sel: String) = doc.selectFirst(sel)?.attr("content")?.takeIf { it.isNotEmpty() }
        val ogTitle = meta("meta[property=og:title]")
        val ogSite = meta("meta[property=og:site_name]")
        val ogImage = meta("meta[property=og:image]") ?: meta("meta[property=og:image:url]") ?: meta("meta[name=twitter:image]")
            ?: meta("meta[property=twitter:image]")
        val result = try {
            Readability4J(url, html, ReadabilityOptions(additionalClassesToPreserve = KEEP_CLASSES + languageClasses(doc))).parse()
        } catch (e: Exception) {
            null
        }
        val content = result?.content?.takeIf { it.isNotEmpty() } ?: return null
        val root = Jsoup.parse(content, url).body()
        val converted = HtmlToMarkdown.convert(root, url, maxChars)
        val text = (result.textContent ?: root.wholeText()).replace(WS, " ").trim()
        return PageArticle(
            title = Urls.cleanTitle(result.title?.takeIf { it.isNotEmpty() } ?: ogTitle ?: doc.title()),
            byline = Urls.cleanTitle(pickByline(meta("meta[name=author]") ?: meta("meta[property=article:author]"), result.byline), 200)
                .ifEmpty { null },
            siteName = Urls.cleanTitle(ogSite, 100).ifEmpty { null },
            markdown = converted.markdown,
            images = converted.images,
            leadImage = absoluteHttpUrl(ogImage, url) ?: converted.images.firstOrNull(),
            textLength = text.length,
            truncated = converted.truncated
        )
    }

    /**
     * The page's declared author when it has one. Readability's own guess also fires on any element whose class mentions
     * "author" (Wikipedia's "Authority control databases" box), so it is kept only when it reads like a name or "By ...".
     */
    private fun pickByline(declared: String?, guess: String?): String? {
        if (!declared.isNullOrBlank() && !declared.startsWith("http")) return declared
        val g = guess?.trim().orEmpty()
        if (g.isEmpty()) return null
        if (Regex("^by\\s", RegexOption.IGNORE_CASE).containsMatchIn(g)) return g
        val words = g.split(WS)
        return g.takeIf { words.size in 1..5 && words.all { it.first().isUpperCase() || it.first().isDigit() } }
    }

    /** The page's own "language-xyz" class names on code, so fenced blocks keep their language. */
    private fun languageClasses(doc: Document): Set<String> = doc.select("pre[class], code[class]").flatMap {
        it.classNames()
    }.filter { it.startsWith("language-") || it.startsWith("lang-") }.toSet()

    /** An http(s) address from a meta tag value, made absolute against the page; anything else is null. */
    fun absoluteHttpUrl(value: String?, base: String): String? {
        val v = value?.trim().orEmpty()
        if (v.isEmpty() || v.length > 2000) return null
        return ArticleMarkdown.safeHttpUrl(v, base)?.takeIf { it.isNotEmpty() }?.let { v2 ->
            // keep the page's own spelling where it was already a fine address
            Urls.parse(v2)?.toString() ?: v2
        }
    }
}
