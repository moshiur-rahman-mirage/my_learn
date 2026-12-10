package com.mylearn.tracker.ui.screens

import android.app.Activity
import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.data.repo.ArticleQueueStore
import com.mylearn.tracker.data.repo.ExistingArticle
import com.mylearn.tracker.data.repo.RuleError
import com.mylearn.tracker.data.repo.SaveInput
import com.mylearn.tracker.data.repo.SavedArticles
import com.mylearn.tracker.data.repo.SavedFolder
import com.mylearn.tracker.domain.article.ArticleError
import com.mylearn.tracker.domain.article.ArticleErrorCode
import com.mylearn.tracker.domain.article.ArticleKind
import com.mylearn.tracker.domain.article.ArticleLimits
import com.mylearn.tracker.domain.article.ArticleMarkdown
import com.mylearn.tracker.domain.article.ArticleNote
import com.mylearn.tracker.domain.article.NotQueued
import com.mylearn.tracker.domain.article.Urls
import com.mylearn.tracker.platform.ArticleQueueRunner
import com.mylearn.tracker.reader.article.ArticleCapture
import com.mylearn.tracker.reader.article.ArticleDraft
import com.mylearn.tracker.reader.article.CaptureProgress
import com.mylearn.tracker.ui.components.ButtonKind
import com.mylearn.tracker.ui.components.Card
import com.mylearn.tracker.ui.components.Chip
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.TextInput
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.nav.Routes
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private sealed interface Phase {
    data object Input : Phase

    data class Duplicate(val existing: ExistingArticle) : Phase

    data class Loading(val progress: CaptureProgress?) : Phase

    data class Ready(val draft: ArticleDraft) : Phase

    data class Failed(val message: String, val offline: Boolean) : Phase

    data object Paste : Phase

    data class Saved(val itemId: Long, val what: String) : Phase
}

/**
 * Save an article: opened by the Share sheet (Chrome -> Share -> this app) or from "Save article by link"
 * (app/share.tsx). Everything shown here is built from untrusted text, so it is only ever displayed as plain Text.
 */
@Composable
fun ShareScreen(sharedText: String?, sharedTitle: String?, fromShare: Boolean) {
    val c = Tomo.colors
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val shared = remember { Urls.extractSharedLink(sharedText, sharedTitle) }
    // a link into the local network is filled in, not fetched: it waits for "Fetch article"
    val autoFetch = shared.url != null && !Urls.isPrivateHost(shared.url!!)
    var typed by remember { mutableStateOf(if (shared.url != null && !autoFetch) shared.url!! else "") }
    var url by remember { mutableStateOf(shared.url) }
    var hint by remember { mutableStateOf(shared.titleHint) }
    var phase by remember { mutableStateOf<Phase>(if (autoFetch) Phase.Loading(null) else Phase.Input) }
    var title by remember { mutableStateOf("") }
    var pasted by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var waiting by remember { mutableStateOf(0) }
    var folders by remember { mutableStateOf<List<SavedFolder>>(emptyList()) }
    var folderId by remember { mutableStateOf<Long?>(null) }
    var newFolder by remember { mutableStateOf<String?>(null) }
    // set when the user chose "Save it again anyway": the later save must not refuse the duplicate
    var allowDup by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    var generation by remember { mutableStateOf(0) }
    val toast = { m: String -> Toast.makeText(context, m, Toast.LENGTH_SHORT).show() }

    fun load(target: String, titleHint: String?, allowDuplicate: Boolean) {
        val mine = ++generation
        allowDup = allowDuplicate
        job?.cancel()
        error = null
        job = scope.launch {
            try {
                if (!allowDuplicate) {
                    val existing = AppGraph.read { SavedArticles.find(it, target) }
                    if (mine != generation) return@launch
                    if (existing != null) {
                        phase = Phase.Duplicate(existing)
                        return@launch
                    }
                }
                phase = Phase.Loading(null)
                val draft = ArticleCapture.capture(target, titleHint, ArticleQueueRunner.deps(context)) { p ->
                    if (mine == generation) phase = Phase.Loading(p)
                }
                if (mine != generation) return@launch
                title = draft.title
                phase = Phase.Ready(draft)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (mine != generation || (e is ArticleError && e.code == ArticleErrorCode.CANCELLED)) return@launch
                val code = (e as? ArticleError)?.code
                phase = Phase.Failed(ArticleError.describe(e), code == ArticleErrorCode.OFFLINE || code == ArticleErrorCode.TIMEOUT)
            }
        }
    }

    LaunchedEffect(Unit) {
        waiting = AppGraph.read { ArticleQueueStore.load(it).size }
        val f = AppGraph.read { SavedArticles.folders(it).folders to SavedArticles.lastFolder(it) }
        folders = f.first
        folderId = f.second
        if (autoFetch) load(shared.url!!, shared.titleHint, false)
    }
    DisposableEffect(Unit) {
        onDispose {
            generation++
            job?.cancel()
        }
    }

    fun finish() {
        if (fromShare) (context as? Activity)?.finish() else navigator.back() // back to the browser the link came from
    }

    fun save(kind: ArticleKind, body: String, draft: ArticleDraft? = null, open: Boolean = false) {
        val link = url ?: return
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                val name = Urls.cleanTitle(title).ifEmpty {
                    draft?.title.orEmpty()
                }.ifEmpty { hint.orEmpty() }.ifEmpty { Urls.hostOf(link) }
                val ids = AppGraph.write { db ->
                    val r = SavedArticles.save(
                        db,
                        SaveInput(
                            title = name,
                            url = link,
                            body = body,
                            byline = draft?.byline,
                            siteName = draft?.siteName,
                            leadImage = draft?.leadImage,
                            kind = kind,
                            allowDuplicate = allowDup,
                            folderId = folderId
                        )
                    )
                    SavedArticles.rememberFolder(db, folderId)
                    r
                }
                toast("Saved to ${SavedArticles.PLAN_NAME}")
                if (open) navigator.replace(Routes.read(ids.itemId)) else phase = Phase.Saved(ids.itemId, name)
            } catch (e: Exception) {
                error = e.message ?: e.toString()
            } finally {
                busy = false
            }
        }
    }

    fun readLater() {
        val link = url ?: return
        if (busy) return
        busy = true
        scope.launch {
            try {
                val r = AppGraph.write { ArticleQueueStore.add(it, link, hint) }
                when {
                    !r.added && r.reason == NotQueued.FULL -> error = "Too many links are waiting. Open the app online first."

                    !r.added && r.reason == NotQueued.INVALID -> error = "This is not a valid web link."

                    else -> {
                        toast(if (r.added) "Link saved. It downloads when you are online." else "This link is already waiting.")
                        finish()
                    }
                }
            } catch (e: Exception) {
                error = e.message ?: e.toString()
            } finally {
                busy = false
            }
        }
    }

    fun addFolder() {
        val name = newFolder.orEmpty()
        newFolder = null
        if (name.isBlank()) return
        scope.launch {
            try {
                val id = AppGraph.write { SavedArticles.createFolder(it, name) }
                folders = AppGraph.read { SavedArticles.folders(it).folders }
                folderId = id
            } catch (e: Exception) {
                error = e.message ?: e.toString()
            }
        }
    }

    fun submitTyped() {
        val link = Urls.extractSharedLink(typed)
        val target = link.url
        if (target == null || !Urls.isFetchable(target)) {
            error = "Paste a web link that starts with http:// or https://"
            return
        }
        url = target
        hint = link.titleHint
        load(target, link.titleHint, false)
    }

    val plan = SavedArticles.PLAN_NAME
    val label = Tomo.type.overline
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(Space.lg).padding(bottom = Space.xl * 3),
        verticalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        url?.let {
            Card {
                Text("LINK", style = label, color = c.muted)
                Text(it, style = Tomo.type.body, color = c.text, maxLines = 3)
            }
        }

        @Composable
        fun FolderPicker() {
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                Text("FOLDER", style = label, color = c.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Chip("Unsorted", folderId == null, { folderId = null })
                    folders.forEach { f -> Chip(f.name, folderId == f.id, { folderId = f.id }) }
                    Chip("+ New folder", newFolder != null, { newFolder = if (newFolder == null) "" else null })
                }
                newFolder?.let {
                    TextInput(
                        it,
                        { v -> newFolder = v },
                        "Folder name, then Done",
                        label = "New folder name",
                        filled = true,
                        maxLength = 80,
                        autoFocus = true,
                        onSubmit = { addFolder() }
                    )
                }
            }
        }

        when (val p = phase) {
            Phase.Input -> Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                Text(
                    "Paste the link of an article. It is saved as a topic in the “$plan” plan and can be read offline.",
                    style = Tomo.type.body,
                    color = c.text
                )
                TextInput(
                    typed,
                    { typed = it },
                    "https://…",
                    label = "Article link",
                    filled = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                        autoCorrectEnabled = false
                    ),
                    onSubmit = { submitTyped() }
                )
                TomoButton("Fetch article", { submitTyped() }, enabled = typed.isNotBlank())
                ErrorText(error)
                if (waiting > 0) {
                    Text(
                        "$waiting link${if (waiting == 1) "" else "s"} waiting to download when you are online.",
                        style = Tomo.type.caption,
                        color = c.muted
                    )
                }
            }

            is Phase.Duplicate -> Card {
                Text("Already saved", style = Tomo.type.title, color = c.text)
                Text("“${p.existing.name}” is already in $plan.", style = Tomo.type.body, color = c.muted)
                Column(Modifier.padding(top = Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    TomoButton("Open the saved article", { navigator.replace(Routes.read(p.existing.itemId)) })
                    TomoButton("Save it again anyway", { url?.let { load(it, hint, true) } }, kind = ButtonKind.SECONDARY)
                    TomoButton("Close", { finish() }, kind = ButtonKind.SECONDARY)
                }
            }

            is Phase.Loading -> Card {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                    CircularProgressIndicator(Modifier.height(24.dp), color = c.primary, strokeWidth = 2.dp)
                    Text(
                        when (val g = p.progress) {
                            is CaptureProgress.Images -> "Saving pictures (${minOf(g.done, g.total)} of ${g.total})…"
                            CaptureProgress.Reading -> "Reading the article…"
                            else -> "Downloading the page…"
                        },
                        Modifier.weight(1f),
                        style = Tomo.type.body,
                        color = c.text
                    )
                }
                Column(Modifier.padding(top = Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    TomoButton("Read later (fetch when online)", { readLater() }, kind = ButtonKind.SECONDARY, busy = busy)
                    TomoButton(
                        "Cancel",
                        {
                            generation++
                            job?.cancel()
                            finish()
                        },
                        kind = ButtonKind.SECONDARY
                    )
                }
            }

            is Phase.Ready -> {
                val d = p.draft
                Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                    if (d.thin) {
                        Card {
                            Text("Very little text found", style = Tomo.type.title, color = c.text)
                            Text(
                                "This page may be behind a paywall or login, or it needs scripts to show its text. " +
                                    "You can paste the article " +
                                    "text yourself, or save just the link.",
                                style = Tomo.type.body,
                                color = c.muted
                            )
                        }
                    }
                    d.leadImage?.let { LeadPicture(it) }
                    Text("TITLE", style = label, color = c.muted)
                    TextInput(title, { title = it }, "Title", filled = true, singleLine = false, maxLength = 300)
                    d.byline?.let { Text(it, style = Tomo.type.caption, color = c.muted) }
                    FolderPicker()
                    if (d.body.isNotBlank()) {
                        Card {
                            Text("PREVIEW", style = label, color = c.muted)
                            Text(ArticleNote.previewText(d.body), style = Tomo.type.body, color = c.text, maxLines = 9)
                            Text(
                                "${d.imagesEmbedded} picture${if (d.imagesEmbedded == 1) "" else "s"} saved" +
                                    (if (d.imagesSkipped > 0) ", ${d.imagesSkipped} skipped (too large or unavailable)" else "") +
                                    (if (d.truncated) ". A very long article was shortened." else ""),
                                Modifier.padding(top = Space.xs),
                                style = Tomo.type.caption,
                                color = c.muted
                            )
                        }
                    }
                    ErrorText(error)
                    if (d.thin) {
                        Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                            TomoButton("Paste the text instead", { phase = Phase.Paste })
                            TomoButton("Save the link only", { save(ArticleKind.LINK, "", d) }, kind = ButtonKind.SECONDARY, busy = busy)
                            if (d.body.isNotBlank()) {
                                TomoButton("Save what was found", {
                                    save(ArticleKind.ARTICLE, d.body, d)
                                }, kind = ButtonKind.SECONDARY, busy = busy)
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                            TomoButton("Save to $plan", { save(ArticleKind.ARTICLE, d.body, d) }, busy = busy)
                            TomoButton("Save & read now", {
                                save(ArticleKind.ARTICLE, d.body, d, open = true)
                            }, kind = ButtonKind.SECONDARY, busy = busy)
                        }
                    }
                }
            }

            is Phase.Failed -> Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                Card {
                    Text(
                        if (p.offline) "Could not reach the site" else "Could not save the article",
                        style = Tomo.type.title,
                        color = c.text
                    )
                    Text(
                        p.message +
                            if (p.offline) " Save the link now; the article is downloaded when the app next opens online." else "",
                        style = Tomo.type.body,
                        color = c.muted
                    )
                }
                ErrorText(error)
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    if (p.offline) TomoButton("Read later (fetch when online)", { readLater() }, busy = busy)
                    if (!p.offline) TomoButton("Try again", { url?.let { load(it, hint, false) } })
                    TomoButton("Paste the text instead", { phase = Phase.Paste }, kind = ButtonKind.SECONDARY)
                    TomoButton(
                        "Save the link only",
                        {
                            if (title.isBlank()) title = hint ?: url?.let { Urls.hostOf(it) }.orEmpty()
                            save(ArticleKind.LINK, "")
                        },
                        kind = ButtonKind.SECONDARY,
                        busy = busy
                    )
                    TomoButton("Close", { finish() }, kind = ButtonKind.SECONDARY)
                }
            }

            Phase.Paste -> Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                Text("TITLE", style = label, color = c.muted)
                TextInput(title, { title = it }, hint ?: "Title", label = "Title", filled = true, maxLength = 300)
                Text("ARTICLE TEXT", style = label, color = c.muted)
                TextInput(
                    pasted,
                    { pasted = it.take(ArticleLimits.MAX_PASTED_CHARS) },
                    "Paste the article text here",
                    label = "Article text",
                    modifier = Modifier.fillMaxWidth(),
                    filled = true,
                    singleLine = false,
                    minHeight = 220.dp
                )
                ErrorText(error)
                TomoButton(
                    "Save to $plan",
                    {
                        if (title.isBlank()) title = hint ?: url?.let { Urls.hostOf(it) }.orEmpty()
                        save(ArticleKind.PASTED, ArticleMarkdown.plainTextToMarkdown(pasted))
                    },
                    busy = busy,
                    enabled = pasted.trim().length >= 20
                )
                TomoButton(
                    "Back",
                    {
                        phase = if (url != null) Phase.Failed("You can paste the text, or save just the link.", false) else Phase.Input
                    },
                    kind = ButtonKind.SECONDARY
                )
            }

            is Phase.Saved -> Card {
                Text("Saved", style = Tomo.type.title, color = c.text)
                Text("“${p.what}” is in $plan. You can read it offline.", style = Tomo.type.body, color = c.muted, maxLines = 3)
                Column(Modifier.padding(top = Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    TomoButton("Read now", { navigator.replace(Routes.read(p.itemId)) })
                    TomoButton(if (fromShare) "Back to browser" else "Done", { finish() }, kind = ButtonKind.SECONDARY)
                }
            }
        }
    }
}

/** The page's lead picture (a data: URI built by the capture, so already checked to be a plain raster image). */
@Composable
private fun LeadPicture(dataUri: String) {
    val bitmap = remember(dataUri) {
        runCatching {
            val bytes = Base64.decode(dataUri.substringAfter("base64,"), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap,
            contentDescription = "Lead picture",
            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(Tomo.design.radius.md.dp)),
            contentScale = ContentScale.Crop
        )
    }
}
