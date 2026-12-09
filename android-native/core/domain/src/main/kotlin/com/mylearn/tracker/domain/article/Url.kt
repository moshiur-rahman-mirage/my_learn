package com.mylearn.tracker.domain.article

import com.mylearn.tracker.domain.Text
import com.mylearn.tracker.domain.jsTrim
import com.mylearn.tracker.domain.jsTrimEnd
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Hard caps for saving an article (mobile/src/article/limits.ts). Shared text and pages are untrusted. */
object ArticleLimits {
    const val FETCH_TIMEOUT_MS = 15_000L
    const val MAX_PAGE_BYTES = 5 * 1024 * 1024
    const val MAX_IMAGES = 12
    const val MAX_IMAGE_BYTES = 2 * 1024 * 1024

    /** Images are stored in the note as data: URIs, so the stored total is far below the download cap. */
    const val MAX_EMBEDDED_IMAGE_BYTES = 150 * 1024
    const val MAX_EMBEDDED_TOTAL_BYTES = 240 * 1024

    /** The lead picture (above the title and the list thumbnail) has its own limit, outside the body budget. */
    const val MAX_LEAD_IMAGE_BYTES = 160 * 1024

    /** The desktop refuses notes over 500,000 characters. */
    const val MAX_NOTE_CHARS = 480_000
    const val MAX_BODY_CHARS = 150_000
    const val MAX_TITLE_CHARS = 300

    /** Less readable text than this is treated as a paywall or an empty extraction. */
    const val MIN_ARTICLE_CHARS = 400
    const val MAX_QUEUE = 50
    const val MAX_QUEUE_ATTEMPTS = 5
    const val MAX_PASTED_CHARS = 200_000
}

/** What an app put in the Share sheet: the first web link, and any other text as a title hint. */
data class SharedLink(val url: String?, val titleHint: String?)

/** Links in shared text (mobile/src/article/url.ts). URLs are parsed with OkHttp's WHATWG-like [HttpUrl]. */
object Urls {
    /** the characters of JavaScript's `\s`, for use inside a [...] class */
    private val WS = Text.JS_SPACE.drop(1).dropLast(1)
    private val URL_IN_TEXT = Regex("\\bhttps?://[^$WS<>\"'`]+", RegexOption.IGNORE_CASE)
    private val TRAILING = Regex("[.,;:!?)\\]}>'\"”’]+$")
    private val CONTROL = Regex("[\\u0000-\\u001f\\u007f\\u200b-\\u200f\\u202a-\\u202e\\ufeff]")
    private val SPACES = Regex("${Text.JS_SPACE}+")
    private val HINT_EDGES = Regex("^[$WS\"'“”‘’\\-–—:|]+|[$WS\"'“”‘’\\-–—:|]+$")
    private val TRACKING = Regex(
        "^(utm_[a-z]+|fbclid|gclid|dclid|msclkid|mc_cid|mc_eid|igshid|yclid|ref|ref_src|ref_url|source|spm|_hsenc|_hsmi|cmpid|ocid|share|s_cid)$",
        RegexOption.IGNORE_CASE
    )
    private val SHORT_HOST = Regex("^(www|m|mobile|amp)\\.")
    private val V4 = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$")

    /** An http(s) URL as the browser would parse it, or null. */
    fun parse(raw: String): HttpUrl? = raw.trim().toHttpUrlOrNull()

    /** Collapses whitespace and cuts to the title limit. */
    fun cleanTitle(raw: String?, max: Int = ArticleLimits.MAX_TITLE_CHARS): String {
        val t = (raw ?: "").replace(CONTROL, " ").replace(SPACES, " ").let(::jsTrim)
        if (t.length <= max) return t
        var cut = t.substring(0, max - 1)
        // never leave half of an emoji (a lone high surrogate) at the cut
        if (cut.last().isHighSurrogate()) cut = cut.dropLast(1)
        return jsTrimEnd(cut) + "…"
    }

    /**
     * Chrome shares "Title\nhttps://…" (older versions: just the link); other apps add words around it.
     * Only http(s) links count: javascript:, file:, intent: and friends are never picked up.
     */
    fun extractSharedLink(text: String?, metaTitle: String? = null): SharedLink {
        val raw = (text ?: "").take(20_000)
        val m = URL_IN_TEXT.find(raw)
        var url: String? = null
        if (m != null) {
            val candidate = m.value.replace(TRAILING, "")
            if (isFetchable(candidate)) url = candidate
        }
        val hint = (if (m != null) raw.substring(0, m.range.first) + " " + raw.substring(m.range.last + 1) else raw).replace(HINT_EDGES, "")
        val title = cleanTitle(metaTitle).ifEmpty { if (m != null) cleanTitle(hint) else "" }
        return SharedLink(url, title.ifEmpty { null })
    }

    /** http(s) with a host, no embedded credentials, not absurdly long. */
    fun isFetchable(raw: String): Boolean {
        if (raw.length > 2000) return false
        val u = parse(raw) ?: return false
        return u.host.isNotEmpty() && u.username.isEmpty() && u.password.isEmpty()
    }

    /**
     * A host on this phone or the local network (localhost, 10.x, 192.168.x, 172.16-31.x, 169.254.x, .local, IPv6
     * loopback / link-local / unique-local). A link handed in from outside is not fetched from such a host without
     * a tap: a web page could otherwise make the phone send requests into the home network.
     */
    fun isPrivateHost(raw: String): Boolean {
        val host = parse(raw)?.host?.lowercase()?.removePrefix("[")?.removeSuffix("]") ?: return false
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local") || host.endsWith(".lan") ||
            host.endsWith(".home.arpa")
        ) {
            return true
        }
        if ('.' !in host && ':' !in host) return true // a bare name resolves on the local network only
        V4.matchEntire(host)?.let { v4 ->
            val a = v4.groupValues[1].toInt()
            val b = v4.groupValues[2].toInt()
            return a == 10 || a == 127 || a == 0 || (a == 169 && b == 254) || (a == 192 && b == 168) ||
                (a == 172 && b in 16..31) || (a == 100 && b in 64..127)
        }
        if (':' in host) {
            return host == "::1" || host == "::" || Regex("^f[cd]").containsMatchIn(host) ||
                Regex("^fe[89ab]").containsMatchIn(host) || host.startsWith("::ffff:")
        }
        return false
    }

    /** JavaScript's encodeURIComponent. */
    fun encodeUriComponent(s: String): String = buildString {
        for (b in s.toByteArray(Charsets.UTF_8)) {
            val c = b.toInt() and 0xff
            val ch = c.toChar()
            if (ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9' ||
                ch in "-_.!~*'()"
            ) {
                append(ch)
            } else {
                append('%').append("%02X".format(c))
            }
        }
    }

    /**
     * The key two links to the same article share: lower-case host without "www." / "m.", no fragment, no tracking
     * parameters, sorted query, no trailing slash, https and http equal. Used for duplicate detection.
     */
    fun canonical(raw: String): String {
        val u = parse(raw) ?: return raw.trim()
        val host = u.host.lowercase().replace(SHORT_HOST, "")
        val params = (0 until u.querySize).map { u.queryParameterName(it) to (u.queryParameterValue(it) ?: "") }
            .filter { !TRACKING.matches(it.first) }.sortedBy { it.first }
        val query = if (params.isEmpty()) {
            ""
        } else {
            "?" +
                params.joinToString("&") { "${encodeUriComponent(it.first)}=${encodeUriComponent(it.second)}" }
        }
        val path = u.encodedPath.replace(Regex("/+$"), "")
        val port = if (u.port != 80 && u.port != 443) ":${u.port}" else ""
        // "#/page" and "#!/page" are routes in single-page sites (different articles), not in-page anchors
        val fragment = u.encodedFragment
        val route = if (fragment != null && Regex("^!?/").containsMatchIn(fragment)) "#$fragment" else ""
        return "$host$port$path$query$route"
    }

    /** "example.com" for display. */
    fun hostOf(raw: String): String = parse(raw)?.host?.removePrefix("www.") ?: ""
}
