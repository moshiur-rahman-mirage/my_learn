package com.mylearn.tracker.domain.article

import com.mylearn.tracker.domain.Text
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/** What [HtmlToMarkdown.convert] returns: the Markdown, the absolute http(s) image addresses in order, and whether it was cut. */
data class ConvertResult(val markdown: String, val images: List<String>, val truncated: Boolean)

/**
 * HTML -> clean, safe Markdown for the note viewer (mobile/src/article/markdown.ts), on a jsoup tree. The output never
 * contains raw HTML: every character of page text that Markdown could read as syntax is escaped, links are only http(s),
 * images only http(s) (they are replaced by local data: URIs afterwards, or dropped).
 */
object HtmlToMarkdown {
    private val SKIP = setOf(
        "SCRIPT", "STYLE", "NOSCRIPT", "TEMPLATE", "IFRAME", "OBJECT", "EMBED", "SVG", "CANVAS", "AUDIO", "VIDEO", "SOURCE", "TRACK",
        "FORM", "INPUT", "BUTTON", "SELECT", "TEXTAREA", "LABEL", "LINK", "META", "HEAD", "TITLE", "NAV", "DIALOG", "MAP", "AREA"
    )
    private val CONTAINERS = setOf(
        "P", "DIV", "SECTION", "ARTICLE", "MAIN", "HEADER", "FOOTER", "ASIDE", "BODY", "HTML", "FIGURE", "ADDRESS", "DETAILS", "SUMMARY",
        "CENTER", "FIELDSET", "HGROUP", "DD", "DL", "LI"
    )
    private val BLOCK_TAGS = setOf(
        "P", "DIV", "UL", "OL", "BLOCKQUOTE", "PRE", "TABLE", "HR", "H1", "H2", "H3", "H4", "H5", "H6", "FIGURE", "SECTION", "ARTICLE", "DL"
    )
    private val NOISE_CLASS = Regex(
        "(?:^|\\s)(?:reference|reflist|references|mw-editsection|mw-empty-elt|infobox|navbox|vertical-navbox|sidebar|ambox|mbox-small|" +
            "hatnote|noprint|metadata|navigation-not-searchable|mw-cite-backlink|toc|printfooter|catlinks|shortdescription|sr-only|" +
            "visually-hidden)(?:\\s|$)"
    )
    private val STOP_HEADING =
        Regex("^(?:references|notes and references|footnotes|citations|external links|see also|further reading)$", RegexOption.IGNORE_CASE)
    private val LEAD_NOISE = Regex("^(\\d+\\s*(min|mins|minute|minutes)\\s+read|-{1,3}|·)$", RegexOption.IGNORE_CASE)
    private val FOOTNOTE = Regex("^\\[\\s*(?:\\d{1,4}|[a-z])\\s*\\]$", RegexOption.IGNORE_CASE)
    private val HIDDEN_STYLE = Regex("display\\s*:\\s*none", RegexOption.IGNORE_CASE)
    private val HEADING = Regex("^H[1-6]$")
    private val WS = Regex("${Text.JS_SPACE}+")
    private val BACKTICKS = Regex("`+")
    private val LANG = Regex("(?:language|lang)-([a-z0-9+#-]{1,20})", RegexOption.IGNORE_CASE)

    private class Block(val md: String, val list: Boolean = false)

    private class Ctx(val base: String, var budget: Int) {
        val images = ArrayList<String>()
        val seen = HashSet<String>()
        var truncated = false
        var total = 0
    }

    fun convert(root: Element, baseUrl: String, maxChars: Int = 400_000): ConvertResult {
        val ctx = Ctx(baseUrl, maxChars)
        var blocks = blocksOf(root, ctx)
        // a trailing References / External links section is noise in an offline read: cut there (only after real content)
        var seen = 0
        val cutAt = blocks.indexOfFirst { b ->
            val m = Regex("^#{2,6} (.+)$").find(b.md)
            if (m != null && seen > 3000 && STOP_HEADING.matches(m.groupValues[1].replace(Regex("\\\\([^\\\\])"), "$1").trim())) {
                true
            } else {
                seen += b.md.length
                false
            }
        }
        if (cutAt >= 0) blocks = blocks.subList(0, cutAt)
        // the site's own header bits ("9 min read", a lone "--" clap counter) near the top: the reader shows its own reading time
        blocks = blocks.filterIndexed { i, b -> i >= 8 || !LEAD_NOISE.matches(b.md.replace(Regex("\\\\(.)"), "$1").trim()) }
        val md = blocks.joinToString("\n\n") { it.md }.replace(Regex("\n{3,}"), "\n\n").trim()
        return ConvertResult(md, ctx.images, ctx.truncated)
    }

    private fun tag(n: Element) = n.tagName().uppercase()

    private fun attr(n: Element, name: String): String? = if (n.hasAttr(name)) n.attr(name) else null

    private fun text(n: Node): String = when (n) {
        is TextNode -> n.wholeText
        is Element -> n.wholeText()
        else -> ""
    }

    private fun isNoise(n: Element): Boolean {
        if (n.hasAttr("hidden") || attr(n, "aria-hidden") == "true") return true
        if (HIDDEN_STYLE.containsMatchIn(attr(n, "style").orEmpty())) return true
        if (NOISE_CLASS.containsMatchIn(attr(n, "class").orEmpty())) return true
        // a bare footnote marker like [12]
        return tag(n) == "SUP" && FOOTNOTE.matches(text(n).trim())
    }

    private fun blocksOf(node: Element, ctx: Ctx): List<Block> {
        val out = ArrayList<Block>()
        var inline = StringBuilder()
        fun push(b: Block) {
            if (ctx.budget <= 0) {
                ctx.truncated = true
                return
            }
            ctx.budget -= b.md.length
            ctx.total += b.md.length
            out.add(b)
        }
        fun flush() {
            val p = finishParagraph(inline.toString())
            inline = StringBuilder()
            if (p.isNotEmpty()) push(Block(p))
        }
        for (child in node.childNodes()) {
            if (ctx.budget <= 0) {
                ctx.truncated = true
                break
            }
            if (child is TextNode) {
                inline.append(inlineNode(child, ctx))
                continue
            }
            if (child !is Element) continue
            val t = tag(child)
            if (t in SKIP || isNoise(child)) continue
            when {
                HEADING.matches(t) -> {
                    flush()
                    val text = finishParagraph(inlineOf(child, ctx)).replace("\n", " ")
                    if (text.isNotEmpty()) push(Block("#".repeat(minOf(6, t[1] - '0' + 1)) + " " + text))
                }

                t == "UL" || t == "OL" -> {
                    flush()
                    val list = listMd(child, ctx)
                    if (list.isNotEmpty()) push(Block(list, list = true))
                }

                t == "BLOCKQUOTE" -> {
                    flush()
                    val inner = blocksOf(child, ctx).joinToString("\n\n") { it.md }
                    if (inner.isNotBlank()) push(Block(inner.split("\n").joinToString("\n") { if (it.isNotEmpty()) "> $it" else ">" }))
                }

                t == "PRE" -> {
                    flush()
                    val code = codeBlock(child)
                    if (code.isNotEmpty()) push(Block(code))
                }

                t == "TABLE" -> {
                    flush()
                    val tbl = tableMd(child, ctx)
                    if (tbl.isNotEmpty()) push(Block(tbl))
                }

                t == "HR" -> {
                    flush()
                    push(Block("---"))
                }

                t == "DT" -> {
                    flush()
                    val text = finishParagraph(inlineOf(child, ctx))
                    if (text.isNotEmpty()) push(Block("**" + text.replace("\n", " ") + "**"))
                }

                t == "FIGCAPTION" || t == "CAPTION" -> {
                    flush()
                    val text = finishParagraph(inlineOf(child, ctx))
                    if (text.isNotEmpty()) push(Block("*" + text.replace("\n", " ") + "*"))
                }

                t == "IMG" -> inline.append(imageMd(child, ctx))

                t in CONTAINERS || hasBlockChild(child) -> {
                    // a container: its own paragraphs. Already counted against the budget where they were made: forward without counting again
                    flush()
                    if (ctx.budget > 0) out.addAll(blocksOf(child, ctx)) else ctx.truncated = true
                }

                else -> inline.append(inlineNode(child, ctx))
            }
        }
        flush()
        return out
    }

    private fun hasBlockChild(n: Element): Boolean = n.children().any { c -> tag(c) in BLOCK_TAGS || (tag(c) !in SKIP && hasBlockChild(c)) }

    private fun inlineOf(node: Element, ctx: Ctx): String {
        val sb = StringBuilder()
        for (child in node.childNodes()) sb.append(inlineNode(child, ctx))
        return sb.toString()
    }

    private fun inlineNode(child: Node, ctx: Ctx): String {
        if (child is TextNode) return ArticleMarkdown.escapeInline(child.wholeText.replace(WS, " "))
        if (child !is Element) return ""
        val t = tag(child)
        if (t in SKIP || isNoise(child)) return ""
        return when (t) {
            "BR" -> "\\\n"

            "STRONG", "B" -> wrap("**", inlineOf(child, ctx))

            "EM", "I", "CITE", "DFN" -> wrap("*", inlineOf(child, ctx))

            "DEL", "S", "STRIKE" -> wrap("~~", inlineOf(child, ctx))

            "CODE", "KBD", "SAMP", "TT" -> inlineCode(text(child))

            "A" -> {
                val text = inlineOf(child, ctx)
                val href = ArticleMarkdown.safeHttpUrl(attr(child, "href"), ctx.base)
                if (href != null && text.isNotBlank()) "[${text.trim().replace("\n", " ")}]($href)" else text
            }

            "IMG" -> imageMd(child, ctx)

            else -> if (t in BLOCK_TAGS || HEADING.matches(t) || t == "LI") " " + inlineOf(child, ctx) + " " else inlineOf(child, ctx)
        }
    }

    private fun wrap(marker: String, inner: String): String {
        if (inner.isBlank()) return inner
        val lead = inner.takeWhile { it.isWhitespace() }
        val trail = inner.takeLastWhile { it.isWhitespace() }
        return lead + marker + inner.trim() + marker + trail
    }

    private fun inlineCode(raw: String): String {
        val t = raw.replace(WS, " ").trim()
        if (t.isEmpty()) return ""
        val longest = BACKTICKS.findAll(t).maxOfOrNull { it.value.length } ?: 0
        val fence = "`".repeat(longest + 1)
        return fence + (if (t.startsWith("`") || t.endsWith("`")) " $t " else t) + fence
    }

    private fun imageMd(img: Element, ctx: Ctx): String {
        val w = attr(img, "width")?.trim()?.toDoubleOrNull() ?: 0.0
        val h = attr(img, "height")?.trim()?.toDoubleOrNull() ?: 0.0
        if ((w > 0 && w <= 40) || (h > 0 && h <= 40)) return ""
        var src = listOf("src", "data-src", "data-original", "data-lazy-src").firstNotNullOfOrNull {
            attr(img, it)?.takeIf { v -> v.isNotEmpty() }
        }
        if (src == null || src.startsWith("data:")) {
            val srcset = attr(img, "srcset")?.takeIf { it.isNotEmpty() } ?: attr(img, "data-srcset")?.takeIf { it.isNotEmpty() }
            if (srcset != null) src = srcset.split(",").last().trim().split(WS).first()
        }
        val url = ArticleMarkdown.safeHttpUrl(src, ctx.base) ?: return ""
        val alt = ArticleMarkdown.escapeInline((attr(img, "alt") ?: "").replace(WS, " ").trim()).take(200)
        if (ctx.seen.add(url)) ctx.images.add(url)
        return "![$alt]($url)"
    }

    private fun finishParagraph(inline: String): String = ArticleMarkdown.finishParagraph(inline)

    private fun codeBlock(pre: Element): String {
        val code = pre.children().firstOrNull { tag(it) == "CODE" }
        val lang = LANG.find((code?.let { attr(it, "class") }) ?: attr(pre, "class") ?: "")?.groupValues?.get(1)?.lowercase() ?: ""
        val text = text(pre).replace(Regex("\r\n?"), "\n").replace(Regex("^\n+"), "").trimEnd()
        if (text.isBlank()) return ""
        val body = if (text.length > 60_000) text.take(60_000) + "\n…" else text
        val longest = maxOf(2, BACKTICKS.findAll(body).maxOfOrNull { it.value.length } ?: 0)
        val fence = "`".repeat(longest + 1)
        return "$fence$lang\n$body\n$fence"
    }

    private fun listMd(list: Element, ctx: Ctx): String {
        val ordered = tag(list) == "OL"
        var n = attr(list, "start")?.trim()?.toDoubleOrNull()?.toInt()?.takeIf { it != 0 } ?: 1
        val items = ArrayList<String>()
        for (li in list.children()) {
            if (tag(li) != "LI") continue
            val blocks = blocksOf(li, ctx)
            if (blocks.isEmpty()) continue
            val marker = if (ordered) "${n++}. " else "- "
            val pad = " ".repeat(marker.length)
            val body = StringBuilder(blocks[0].md)
            for (i in 1 until blocks.size) body.append(if (blocks[i].list) "\n" else "\n\n").append(blocks[i].md)
            items.add(
                body.split("\n").mapIndexed { i, l ->
                    if (i ==
                        0
                    ) {
                        marker + l
                    } else if (l.isNotEmpty()) {
                        pad + l
                    } else {
                        ""
                    }
                }.joinToString("\n")
            )
        }
        return items.joinToString("\n")
    }

    private fun tableMd(table: Element, ctx: Ctx): String {
        val rows = ArrayList<List<String>>()
        fun collect(n: Element) {
            for (c in n.children()) {
                when (tag(c)) {
                    "TR" -> rows.add(
                        c.children().filter { tag(it) == "TD" || tag(it) == "TH" }
                            .map { finishParagraph(inlineOf(it, ctx)).replace(Regex("\n|\\\\$"), " ").trim() }
                    )

                    "THEAD", "TBODY", "TFOOT" -> collect(c)
                }
            }
        }
        collect(table)
        val filled = rows.filter { r -> r.any { it.isNotEmpty() } }
        val width = filled.maxOfOrNull { it.size } ?: 0
        // a one-column "table" is page layout, not data: show its cells as paragraphs
        if (width < 2) return filled.map { it[0] }.filter { it.isNotEmpty() }.joinToString("\n\n")
        fun line(r: List<String>) = "| " + (0 until width).joinToString(" | ") { r.getOrElse(it) { "" } } + " |"
        return (listOf(line(filled[0]), "|" + " --- |".repeat(width)) + filled.drop(1).take(300).map(::line)).joinToString("\n")
    }
}
