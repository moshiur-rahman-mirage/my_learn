package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.NoteFormat
import com.mylearn.tracker.domain.ShortRead
import com.mylearn.tracker.domain.ShortReadCandidate
import java.time.LocalDateTime

/** Which notes a pick draws from: ones you haven't read, or ones you have. */
enum class ShortReadKind { UNREAD, READ }

/** Short Read: random unread notes, read markers and reads per day (mobile/src/data/shortRead.ts). */
object ShortReads {
    private const val SEEN_PREFIX = "short_read_seen_"
    private const val PLAN_ENABLED_PREFIX = "short_read_plan_enabled_"

    /**
     * Unread (or read) leaf-topic notes on active plans included in Short Read. Only ids are selected, so SQLite
     * never reads the (often large) note bodies while choosing.
     */
    private fun candidateIds(read: Boolean) = """
        SELECT i.id AS item_id
        FROM learning_item i
        JOIN learning_plan p ON p.id = i.plan_id AND p.status = 'ACTIVE'
        JOIN item_note n ON n.item_id = i.id
        LEFT JOIN app_meta seen ON seen.key = ('$SEEN_PREFIX' || i.id) AND seen.value = n.updated_at
        LEFT JOIN app_meta plan_pref ON plan_pref.key = ('$PLAN_ENABLED_PREFIX' || p.id) AND plan_pref.value = '0'
        WHERE i.item_type = 'TOPIC'
          AND NOT EXISTS (SELECT 1 FROM learning_item child WHERE child.parent_id = i.id)
          AND seen.key IS ${if (read) "NOT NULL" else "NULL"}
          AND plan_pref.key IS NULL"""

    private fun marks(n: Int) = List(n) { "?" }.joinToString(",")

    /** Reads and sizes the notes of these items, keeping the given order and skipping empty notes. */
    private fun describe(db: Db, ids: List<Long>): List<ShortReadCandidate> {
        if (ids.isEmpty()) return emptyList()
        val byId = db.all(
            """SELECT i.id AS item_id, i.name, p.name AS plan_name, parent.name AS parent_name, n.content, n.format
               FROM learning_item i JOIN learning_plan p ON p.id = i.plan_id JOIN item_note n ON n.item_id = i.id
               LEFT JOIN learning_item parent ON parent.id = i.parent_id
               WHERE i.id IN (${marks(ids.size)})""",
            ids
        ).associateBy { it.long("item_id") }
        val wpm = Reading.wpm(db)
        return ids.mapNotNull { id ->
            val r = byId[id] ?: return@mapNotNull null
            val content = r.string("content")
            val format = NoteFormat.valueOf(r.string("format"))
            val e = ShortRead.estimateReadingTime(content, format, wpm)
            if (e.wordCount == 0) {
                null
            } else {
                ShortReadCandidate(
                    e.wordCount,
                    e.minutes,
                    ShortRead.excerptOf(content, format),
                    id,
                    r.string("name"),
                    r.string("plan_name"),
                    r.stringOrNull("parent_name")
                )
            }
        }
    }

    private fun randomIds(db: Db, limit: Int, exclude: List<Long>, kind: ShortReadKind = ShortReadKind.UNREAD): List<Long> {
        val notIn = if (exclude.isNotEmpty()) " AND i.id NOT IN (${marks(exclude.size)})" else ""
        return db.all("${candidateIds(kind == ShortReadKind.READ)}$notIn ORDER BY RANDOM() LIMIT ?", exclude + limit).map {
            it.long("item_id")
        }
    }

    /** Picks [count] random notes; items in [avoid] (the picks being replaced) are used only when there aren't enough others. */
    fun pick(db: Db, count: Int, avoid: List<Long> = emptyList(), kind: ShortReadKind = ShortReadKind.UNREAD): List<ShortReadCandidate> {
        // a little extra so notes that turn out to have no words can be skipped
        val want = count + 3
        var ids = randomIds(db, want, avoid, kind)
        if (ids.size < want && avoid.isNotEmpty()) ids = ids + randomIds(db, want - ids.size, ids, kind)
        return describe(db, ids).take(count)
    }

    /** Random unread notes of at most [maxMinutes], sampled from a bounded set (for reminders). */
    fun sample(db: Db, count: Int, maxMinutes: Int): List<ShortReadCandidate> =
        describe(db, randomIds(db, count * 3, emptyList())).filter { it.minutes in 1..maxMinutes }.take(count)

    /** Which of these items are still unread (their current note revision isn't marked read). */
    fun unreadAmong(db: Db, ids: List<Long>): Set<Long> = among(db, ids, false)

    /** Which of these items are read (current revision marked read, still on an active, included plan). */
    fun readAmong(db: Db, ids: List<Long>): Set<Long> = among(db, ids, true)

    private fun among(db: Db, ids: List<Long>, read: Boolean): Set<Long> {
        if (ids.isEmpty()) return emptySet()
        return db.all("${candidateIds(read)} AND i.id IN (${marks(ids.size)})", ids).map { it.long("item_id") }.toSet()
    }

    /**
     * Marks the current note revision as read, so later edits become unread again, and logs the read for today
     * (once per note per day) so it counts towards XP, the daily goal and the streak.
     */
    fun markRead(db: Db, itemId: Long, now: LocalDateTime = LocalDateTime.now()) {
        db.transaction {
            db.run(
                "INSERT OR REPLACE INTO app_meta (key, value) SELECT ?, updated_at FROM item_note WHERE item_id = ?",
                listOf("$SEEN_PREFIX$itemId", itemId)
            )
            // note_read syncs to the computer (entity 'noteRead'), so reads count there too
            db.run(
                "INSERT OR IGNORE INTO note_read (item_id, read_on, read_at) VALUES (?, ?, ?)",
                listOf(itemId, Dates.today(now), Dates.nowIso())
            )
        }
    }

    /** Notes read to the end, by local day (yyyy-MM-dd to count), optionally from a day on. */
    fun readsByDay(db: Db, from: String? = null): Map<String, Int> = db.all(
        "SELECT read_on AS day, COUNT(*) AS n FROM note_read" + (if (from != null) " WHERE read_on >= ?" else "") + " GROUP BY read_on",
        listOfNotNull(from)
    ).associate { it.string("day") to it.int("n") }

    fun isRead(db: Db, itemId: Long): Boolean = db.first(
        "SELECT 1 FROM item_note n JOIN app_meta m ON m.key = ? AND m.value = n.updated_at WHERE n.item_id = ?",
        listOf("$SEEN_PREFIX$itemId", itemId)
    ) != null

    /** Whether this plan can appear in Short Read suggestions; plans are included by default. */
    fun isPlanIncluded(db: Db, planId: Long): Boolean =
        db.first("SELECT value FROM app_meta WHERE key = ?", listOf("$PLAN_ENABLED_PREFIX$planId"))?.string("value") != "0"

    fun setPlanIncluded(db: Db, planId: Long, included: Boolean) {
        db.run(
            "INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)",
            listOf("$PLAN_ENABLED_PREFIX$planId", if (included) "1" else "0")
        )
    }

    /**
     * One note for the wake-up alarm, from these plans and the saved articles chosen for it (any status, Short Read inclusion ignored). Unread notes
     * first; among a random handful, a light one (at most [maxMinutes]) is preferred, else the shortest. No plans,
     * or nothing in them: any Short Read.
     */
    fun pickWakeRead(db: Db, planIds: List<Long>, avoid: List<Long> = emptyList(), maxMinutes: Int = 10): ShortReadCandidate? {
        val chosen = WakeAlarms.morningArticleIds(db).toList()
        if (planIds.isNotEmpty() || chosen.isNotEmpty()) {
            val notIn = if (avoid.isNotEmpty()) " AND i.id NOT IN (${marks(avoid.size)})" else ""
            val ids = db.all(
                """SELECT i.id AS item_id FROM learning_item i
                   JOIN item_note n ON n.item_id = i.id
                   LEFT JOIN app_meta seen ON seen.key = ('$SEEN_PREFIX' || i.id) AND seen.value = n.updated_at
                   WHERE (i.plan_id IN (${marks(planIds.size)}) OR i.id IN (${marks(chosen.size)})) AND i.item_type = 'TOPIC'
                     AND NOT EXISTS (SELECT 1 FROM learning_item child WHERE child.parent_id = i.id)$notIn
                   ORDER BY (seen.key IS NOT NULL), RANDOM() LIMIT 12""",
                planIds + chosen + avoid
            ).map { it.long("item_id") }
            val found = describe(db, ids)
            found.firstOrNull { it.minutes <= maxMinutes }?.let { return it }
            found.minByOrNull { it.minutes }?.let { return it }
        }
        val any = pick(db, 4, avoid)
        return any.firstOrNull { it.minutes <= maxMinutes } ?: any.firstOrNull()
    }
}
