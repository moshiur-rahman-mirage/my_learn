package com.mylearn.tracker.platform

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * A CSV or spreadsheet another app (Claude, a file manager) shared to Tomo, waiting for the Import screen to pick it up.
 * Either [bytes] (a file) or [text] (CSV text shared as plain text) is set.
 */
object ImportInbox {
    class Item(val name: String, val bytes: ByteArray?, val text: String?)

    val pending = MutableStateFlow<Item?>(null)

    /** Takes the waiting item, if any. */
    fun take(): Item? = pending.value.also { pending.value = null }

    /** True when shared text looks like one of our CSV plans: a header row with level and name columns. */
    fun looksLikePlanCsv(text: String): Boolean {
        val header = text.trimStart('﻿', ' ', '\n', '\r').lineSequence().firstOrNull()?.lowercase() ?: return false
        val cols = header.split(',', ';', '\t').map { it.trim().trim('"') }
        return cols.size >= 2 && "level" in cols && "name" in cols
    }
}
