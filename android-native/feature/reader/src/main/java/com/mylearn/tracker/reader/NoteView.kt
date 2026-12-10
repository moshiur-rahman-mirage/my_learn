package com.mylearn.tracker.reader

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.mylearn.tracker.domain.HlMark
import com.mylearn.tracker.domain.NoteFormat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

/** How a note is laid out: sized to the note on a card, a whole scrolling page (the reader), or a page in a small box. */
enum class NoteMode(val wire: String) { EMBEDDED("embedded"), PAGE("page"), PREVIEW("preview") }

/**
 * The reading look sent to the page. [font] and [readingTheme] are the prefs' wire values; [fontScale] already includes
 * the system font scale.
 */
data class NoteLook(val dark: Boolean, val font: String, val fontScale: Double, val lineHeight: Double, val readingTheme: String)

/** Text the reader selected in the page, with a little text around it so it can be found again. */
data class PageSelection(val text: String, val before: String, val after: String)

/** Calls into a shown note: hand one to [NoteView] and keep it. */
class NoteViewHandle {
    internal var web: WebView? = null
    internal var pending: CompletableDeferred<String>? = null

    /** Converts rich-text HTML to Markdown with the desktop's converter. */
    suspend fun toMarkdown(html: String): String {
        val view = web ?: throw IllegalStateException("The note viewer is not ready to convert this note.")
        pending?.completeExceptionally(IllegalStateException("A newer note conversion replaced this request."))
        val wait = CompletableDeferred<String>()
        pending = wait
        view.evaluateJavascript("window.convertToMarkdown(${JsonPrimitive(html)}); true;", null)
        return wait.await()
    }

    /** Drops the text selection in the page. */
    fun clearSelection() {
        web?.evaluateJavascript("window.clearSelection(); true;", null)
    }
}

/** Scrolls a page-mode note to where it was left; repeats as the page grows (images, diagrams) for a short while. */
private class RestoreState(private val at: Float?) {
    private var firstAt = 0L

    fun apply(web: WebView?) {
        if (at == null || web == null) return
        val now = android.os.SystemClock.uptimeMillis()
        if (firstAt == 0L) firstAt = now
        if (now - firstAt > 1500) return
        web.evaluateJavascript(
            "(function(){var m=document.documentElement.scrollHeight-window.innerHeight;if(m>0)window.scrollTo(0,m*$at);})();true;",
            null
        )
    }
}

private const val VIEWER = "file:///android_asset/renderer/note-viewer.html"

/** Mermaid's script (a separate 5 MB asset), read once, when a note first shows a diagram. */
private object Mermaid {
    @Volatile private var source: String? = null

    suspend fun load(context: Context): String = source ?: withContext(Dispatchers.IO) {
        context.assets.open("renderer/mermaid.html").bufferedReader().use { it.readText() }.also { source = it }
    }
}

/**
 * Shows a note exactly as the desktop does (mobile/src/note/NoteView.tsx): the desktop's own Markdown renderer
 * (marked, highlight.js, KaTeX, Mermaid) bundled into assets/renderer/note-viewer.html and run in a WebView, fully
 * offline. In [NoteMode.EMBEDDED] it sizes itself to the note, so it can sit in a scrolling column.
 *
 * The page talks back through `window.ReactNativeWebView.postMessage`, the bridge name the bundle was built for.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NoteView(
    content: String,
    format: NoteFormat,
    /** wikiKey()s of the plan's item names, so [[links]] to missing items look different */
    names: List<String>,
    look: NoteLook,
    modifier: Modifier = Modifier,
    mode: NoteMode = NoteMode.EMBEDDED,
    minHeight: Dp = 40.dp,
    handle: NoteViewHandle? = null,
    /** highlights to draw over the text (page mode) */
    highlights: List<HlMark> = emptyList(),
    onWikiLink: ((String) -> Unit)? = null,
    /** page mode: how far through the note (0..1) */
    onProgress: ((Float) -> Unit)? = null,
    /** page mode: scroll here (0..1) once the note is laid out, as when reading again later */
    startAt: Float? = null,
    /** a tap on the text (not on a link) */
    onTap: (() -> Unit)? = null,
    onSelection: ((PageSelection?) -> Unit)? = null,
    onHighlightTap: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    var ready by remember { mutableStateOf(false) }
    var height by remember { mutableFloatStateOf(minHeight.value) }
    val ownHandle = remember { handle ?: NoteViewHandle() }
    val wiki by rememberUpdatedState(onWikiLink)
    val progress by rememberUpdatedState(onProgress)
    val restore = remember { RestoreState(startAt?.takeIf { it > 0.01f && it < 0.99f }) }
    val tap by rememberUpdatedState(onTap)
    val selection by rememberUpdatedState(onSelection)
    val highlightTap by rememberUpdatedState(onHighlightTap)
    var needMermaid by remember { mutableStateOf(false) }

    val onMessage: (String) -> Unit = remember {
        { raw ->
            val msg = runCatching { Json.parseToJsonElement(raw).jsonObject }.getOrNull()
            fun str(key: String) = (msg?.get(key) as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
            fun num(key: String) = (msg?.get(key) as? JsonPrimitive)?.doubleOrNull
            when (str("type")) {
                "ready" -> ready = true

                "needMermaid" -> needMermaid = true

                "height" -> num("value")?.let {
                    height = maxOf(minHeight.value, it.toFloat())
                    restore.apply(ownHandle.web)
                    // a note that fits the screen never scrolls, so it would never report reaching its end
                    if (progress != null) {
                        ownHandle.web?.evaluateJavascript(
                            "(function(){return document.documentElement.scrollHeight-window.innerHeight<=2;})();"
                        ) { fits -> if (fits == "true") progress?.invoke(1f) }
                    }
                }

                "progress" -> num("value")?.let { progress?.invoke(it.toFloat()) }

                "tap" -> tap?.invoke()

                "selection" -> {
                    val text = str("text")?.take(2000).orEmpty()
                    selection?.invoke(
                        if (text.isBlank()) {
                            null
                        } else {
                            PageSelection(
                                text,
                                str("before").orEmpty().takeLast(40),
                                str("after").orEmpty().take(40)
                            )
                        }
                    )
                }

                "highlight" -> str("id")?.let { highlightTap?.invoke(it.take(40)) }

                "wiki" -> str("target")?.let { wiki?.invoke(it) }

                "link" -> str("href")?.takeIf { Regex("^(https?:|mailto:)", RegexOption.IGNORE_CASE).containsMatchIn(it) }?.let { href ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(href)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }

                "markdown" -> str("value")?.let {
                    ownHandle.pending?.complete(it)
                    ownHandle.pending = null
                }
            }
        }
    }

    val web = remember {
        val main = Handler(Looper.getMainLooper())
        WebView(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
            settings.javaScriptEnabled = true
            settings.textZoom = 100
            settings.setSupportMultipleWindows(false)
            isVerticalScrollBarEnabled = mode != NoteMode.EMBEDDED
            addJavascriptInterface(
                object {
                    @JavascriptInterface
                    fun postMessage(message: String) {
                        main.post { onMessage(message) }
                    }
                },
                "ReactNativeWebView"
            )
            // only the viewer itself may load; links go through the bridge
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = request.url.toString() != VIEWER
            }
            loadUrl(VIEWER)
        }
    }
    DisposableEffect(web) {
        ownHandle.web = web
        onDispose {
            ownHandle.pending?.completeExceptionally(IllegalStateException("The note viewer closed before conversion finished."))
            ownHandle.pending = null
            ownHandle.web = null
            web.destroy()
        }
    }

    LaunchedEffect(needMermaid) {
        if (needMermaid) runCatching { web.evaluateJavascript(Mermaid.load(context) + "\n;true;", null) }
    }
    // (re)render whenever the note or its look changes
    val payload = remember(content, format, names, look, mode) {
        buildJsonObject {
            put("content", content)
            put("format", format.name)
            put("dark", look.dark)
            put("names", buildJsonArray { names.forEach { add(JsonPrimitive(it)) } })
            put("mode", mode.wire)
            put("font", look.font)
            put("lineHeight", look.lineHeight)
            put("fontScale", if (mode != NoteMode.EMBEDDED) look.fontScale else minOf(look.fontScale, 1.15))
            // embedded notes sit on the app's cards, so only the reader (and its preview) paints a reading background
            put("readingTheme", if (mode != NoteMode.EMBEDDED) look.readingTheme else "auto")
        }.toString()
    }
    LaunchedEffect(ready, payload) {
        if (ready) web.evaluateJavascript("window.renderNote($payload); true;", null)
    }
    // highlights are painted after every (re)render of the note, so send them whenever either changes
    val marks = remember(highlights) { highlightsJson(highlights) }
    LaunchedEffect(ready, marks, payload) {
        if (ready) web.evaluateJavascript("window.setHighlights($marks); true;", null)
    }

    val sized = if (mode == NoteMode.EMBEDDED) modifier.fillMaxWidth().height(height.dp) else modifier.fillMaxSize()
    Box(sized) {
        AndroidView({ web }, Modifier.fillMaxSize())
        if (!ready) CircularProgressIndicator(Modifier.align(Alignment.Center))
    }
}

private fun highlightsJson(list: List<HlMark>): String = buildJsonArray {
    list.forEach { m ->
        add(
            JsonObject(
                mapOf(
                    "id" to JsonPrimitive(m.id),
                    "text" to JsonPrimitive(m.text),
                    "before" to JsonPrimitive(m.before),
                    "after" to JsonPrimitive(m.after),
                    "color" to JsonPrimitive(m.color.wire),
                    "hasNote" to JsonPrimitive(m.hasNote)
                )
            )
        )
    }
}.toString()
