package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.domain.Celebration
import com.mylearn.tracker.domain.CelebrationSnapshot
import com.mylearn.tracker.domain.Celebrations
import com.mylearn.tracker.domain.Dates
import java.time.LocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * What was last celebrated (app_meta 'celebrated', the same JSON as the RN app) and the check that finds new
 * milestones after a write (mobile/src/ui/Celebrations.tsx readSnapshot / checkMilestones).
 */
object Milestones {
    const val KEY = "celebrated"

    fun encode(s: CelebrationSnapshot): String = JsonObject(
        linkedMapOf(
            "level" to JsonPrimitive(s.level),
            "badges" to JsonArray(s.badges.map(::JsonPrimitive)),
            "known" to (s.known?.let { k -> JsonArray(k.map(::JsonPrimitive)) } ?: JsonNull),
            "goalDay" to (s.goalDay?.let(::JsonPrimitive) ?: JsonNull)
        )
    ).toString()

    /** null when missing or damaged (then the next check records quietly, like a first run). */
    fun decode(raw: String?): CelebrationSnapshot? {
        if (raw == null) return null
        return try {
            val o = Json.parseToJsonElement(raw).jsonObject
            val level = (o["level"] as? JsonPrimitive)?.takeIf { !it.isString }?.int ?: return null
            val badges = (o["badges"] as? JsonArray)?.map { it.jsonPrimitive.content } ?: return null
            val known = (o["known"] as? JsonArray)?.map { it.jsonPrimitive.content }
            CelebrationSnapshot(level, badges, known, (o["goalDay"] as? JsonPrimitive)?.contentOrNull)
        } catch (_: Exception) {
            null
        }
    }

    fun read(db: Db): CelebrationSnapshot? = decode(db.first("SELECT value FROM app_meta WHERE key = ?", listOf(KEY))?.string("value"))

    /** Compares fresh stats with what was last celebrated, saves the new snapshot and returns what's new. */
    fun check(db: Db, goal: Int, now: LocalDateTime = LocalDateTime.now()): List<Celebration> {
        val stats = Stats.load(db, goal, now)
        val previous = read(db)
        val next = Celebrations.snapshotOf(stats.level, stats.badges, stats.actionsToday >= stats.goal, Dates.today(now), previous)
        val found = Celebrations.between(previous, next, stats.level, stats.badges, stats.totals.currentStreak)
        db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf(KEY, encode(next)))
        return found
    }
}
