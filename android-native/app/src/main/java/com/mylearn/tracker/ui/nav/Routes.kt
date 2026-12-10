package com.mylearn.tracker.ui.nav

import android.net.Uri

/** How a screen enters (the RN Stack's `animation` / `presentation` options). */
enum class Presentation { PUSH, FADE, MODAL }

/**
 * A screen of the app: the routes of mobile/src/app (expo-router), with their header titles. Paths keep the RN
 * names, so `/plan/12` here is `plan/{id}` with id 12.
 */
enum class Screen(
    val pattern: String,
    val title: String,
    val presentation: Presentation = Presentation.PUSH,
    /** the screen draws its own header (or none) */
    val ownHeader: Boolean = false,
    val tab: Boolean = false
) {
    HOME("home", "Home", ownHeader = true, tab = true),
    PLANS("plans", "Plans", ownHeader = true, tab = true),
    BOOKS("books", "Library", ownHeader = true, tab = true),
    SAVED("saved", "Saved", ownHeader = true, tab = true),
    SHORT_READ("short-read", "Short Read", tab = true),
    CARDS("cards", "Flashcards", ownHeader = true, tab = true),
    PROFILE("profile", "Profile", ownHeader = true, tab = true),

    PLAN("plan/{id}", "Plan", ownHeader = true),
    KNOWLEDGE_MAP("knowledge-map", "Knowledge map"),
    ITEM("item/{id}", "Topic", ownHeader = true),
    READ("read/{id}", "", Presentation.FADE, ownHeader = true),
    BOOK("book/{id}", "", Presentation.FADE, ownHeader = true),
    AUDIO("audio/{id}", ""),
    QUIZ("quiz/{id}", "Memory test"),
    NOTE("note/{id}", "Note", ownHeader = true),
    SETTINGS("settings", "Settings"),
    ALARM("alarm", "Morning alarm"),
    WAKE_ALARM("wake-alarm", "", Presentation.FADE, ownHeader = true),
    SYNC("sync", "Sync"),
    WEEKLY_REVIEW("weekly-review", "Weekly review"),
    ITEM_FORM(
        "item-form?id={id}&planId={planId}&parentId={parentId}&parentName={parentName}&position={position}&type={type}",
        "Item",
        Presentation.MODAL,
        ownHeader = true
    ),
    MOVE("move/{id}", "Move", Presentation.MODAL, ownHeader = true),
    PLAN_FORM("plan-form?id={id}", "Plan", Presentation.MODAL, ownHeader = true),
    PLAN_DELETE("plan-delete/{id}", "Delete plan", Presentation.MODAL, ownHeader = true),
    SHARE("share?url={url}&text={text}&title={title}&fromShare={fromShare}", "Save article", Presentation.MODAL),
    IMPORT("import?planId={planId}", "Import a roadmap", Presentation.MODAL),
    PAIR("pair", "Pair with computer", Presentation.MODAL),
    DESIGN_PREVIEW("design-preview", "Designs")
    ;

    /** The route name without arguments ("plan" for "plan/{id}"). */
    val base: String get() = pattern.substringBefore('/').substringBefore('?')

    companion object {
        private val byBase = entries.associateBy { it.base }

        fun of(route: String?): Screen? = route?.let { byBase[it.substringBefore('/').substringBefore('?')] }
    }
}

/** Builders for the paths screens navigate to. */
object Routes {
    const val HOME = "home"
    const val PLANS = "plans"
    const val BOOKS = "books"
    const val SAVED = "saved"
    const val SHORT_READ = "short-read"
    const val CARDS = "cards"
    const val PROFILE = "profile"
    const val KNOWLEDGE_MAP = "knowledge-map"
    const val SETTINGS = "settings"
    const val ALARM = "alarm"
    const val WAKE_ALARM = "wake-alarm"
    const val SYNC = "sync"
    const val WEEKLY_REVIEW = "weekly-review"
    const val PAIR = "pair"
    const val DESIGN_PREVIEW = "design-preview"

    fun plan(id: Long) = "plan/$id"

    fun item(id: Long) = "item/$id"

    fun read(id: Long) = "read/$id"

    fun quiz(id: Long) = "quiz/$id"

    fun book(id: String) = "book/${Uri.encode(id)}"

    fun audio(id: String) = "audio/${Uri.encode(id)}"

    fun note(id: Long) = "note/$id"

    fun move(id: Long) = "move/$id"

    fun planDelete(id: Long) = "plan-delete/$id"

    fun planForm(id: Long? = null) = "plan-form" + (id?.let { "?id=$it" } ?: "")

    /** [parentId] null with a [planId]: a top-level item. */
    fun itemForm(
        id: Long? = null,
        planId: Long? = null,
        parentId: Long? = null,
        parentName: String? = null,
        position: Int? = null,
        type: String? = null
    ): String = query(
        "item-form",
        "id" to id,
        "planId" to planId,
        "parentId" to parentId,
        "parentName" to parentName,
        "position" to position,
        "type" to type
    )

    fun share(url: String? = null, text: String? = null, title: String? = null, fromShare: Boolean = false) =
        query("share", "url" to url, "text" to text, "title" to title, "fromShare" to if (fromShare) "1" else null)

    fun import(planId: Long? = null) = query("import", "planId" to planId)

    private fun query(base: String, vararg args: Pair<String, Any?>): String {
        val q = args.filter { it.second != null }.joinToString("&") { (k, v) -> "$k=${Uri.encode(v.toString())}" }
        return if (q.isEmpty()) base else "$base?$q"
    }
}
