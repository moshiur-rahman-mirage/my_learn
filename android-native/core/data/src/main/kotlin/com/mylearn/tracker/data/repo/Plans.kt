package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.data.db.Row
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.Pace
import com.mylearn.tracker.domain.Plan
import com.mylearn.tracker.domain.PlanStatus
import com.mylearn.tracker.domain.PlanTag
import com.mylearn.tracker.domain.Progress
import com.mylearn.tracker.domain.Progresses
import java.time.Instant

enum class PlanOrder { NAME, STUDIED }

/** Plans with their progress and pace (mobile/src/data/plans.ts). */
object Plans {
    private const val LEAF = Items.IS_LEAF_TOPIC
    private const val COLUMNS = "id, external_id, name, description, status, target_date, tag, version, created_at, updated_at"
    private const val STUDIED_PREFIX = "plan_studied_"

    private fun toPlan(r: Row, progress: Progress, completedRecently: Int = 0): Plan {
        val target = r.stringOrNull("target_date")
        return Plan(
            id = r.long("id"),
            externalId = r.string("external_id"),
            name = r.string("name"),
            description = r.stringOrNull("description"),
            status = PlanStatus.valueOf(r.string("status")),
            targetDate = target,
            tag = PlanTag.parse(r.stringOrNull("tag")),
            version = r.int("version"),
            createdAt = r.string("created_at"),
            updatedAt = r.string("updated_at"),
            progress = progress,
            pace = Pace.of(target, progress, completedRecently, Dates.today())
        )
    }

    /**
     * Topics completed by you in the last 28 days, per plan (imports, ticked within 5 s of being created, don't
     * count). Backend ProgressQueries.completedSinceByPlan.
     */
    fun recentCompletionsByPlan(db: Db, now: Instant = Instant.now()): Map<Long, Int> {
        val since = Dates.iso(now.minusMillis(Pace.RECENT_DAYS * 86_400_000L))
        return db.all(
            """SELECT i.plan_id, COUNT(*) AS n FROM learning_item i
               WHERE i.is_completed = 1 AND i.completed_at >= ?
                 AND abs(julianday(i.completed_at) - julianday(i.created_at)) * 86400 > 5 AND $LEAF
               GROUP BY i.plan_id""",
            listOf(since)
        ).associate { it.long("plan_id") to it.int("n") }
    }

    /** Progress of every plan in one query: completed leaves / all leaves. */
    fun progressByPlan(db: Db): Map<Long, Progress> = db.all(
        "SELECT i.plan_id, COUNT(*) AS total, COALESCE(SUM(i.is_completed), 0) AS done FROM learning_item i WHERE $LEAF GROUP BY i.plan_id"
    ).associate { it.long("plan_id") to Progresses.of(it.int("done"), it.int("total")) }

    /**
     * Remembers that you studied this plan just now (read a note, ticked a topic, reviewed a card). Kept in
     * app_meta: local to this phone, never synced, and it doesn't change the plan itself.
     */
    fun markStudied(db: Db, planId: Long, now: Instant = Instant.now()) {
        db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)", listOf("$STUDIED_PREFIX$planId", Dates.iso(now)))
    }

    /** When each plan was last studied: the remembered time, else its latest completed topic. */
    private fun lastStudiedByPlan(db: Db): Map<Long, String> {
        val out = HashMap<Long, String>()
        db.all(
            "SELECT plan_id, MAX(completed_at) AS at FROM learning_item WHERE is_completed = 1 AND completed_at IS NOT NULL GROUP BY plan_id"
        ).forEach { out[it.long("plan_id")] = it.string("at") }
        db.all("SELECT key, value FROM app_meta WHERE key LIKE ?", listOf("$STUDIED_PREFIX%")).forEach {
            val id = it.string("key").removePrefix(STUDIED_PREFIX).toLongOrNull() ?: return@forEach
            val v = it.string("value")
            if (v > (out[id] ?: "")) out[id] = v
        }
        return out
    }

    /**
     * Plans for the lists, by name, optionally filtered by status and by a case-insensitive substring of the
     * name or description. [PlanOrder.STUDIED] puts the plan studied last first and 100%-done plans last.
     */
    fun list(db: Db, status: PlanStatus? = null, search: String? = null, order: PlanOrder = PlanOrder.NAME): List<Plan> {
        val needle = search?.trim()?.lowercase()?.ifEmpty { null }
        val all = db.all(
            """SELECT $COLUMNS FROM learning_plan
               WHERE (? IS NULL OR status = ?) AND name <> 'Saved articles' COLLATE NOCASE
               ORDER BY lower(name)""",
            listOf(status?.name, status?.name)
        )
        // matched here, not with SQLite's lower(), which folds only A-Z ("физ" must find "Физика")
        val rows = if (needle == null) {
            all
        } else {
            all.filter {
                it.string("name").lowercase().contains(needle) ||
                    (it.stringOrNull("description") ?: "").lowercase().contains(needle)
            }
        }
        val progress = progressByPlan(db)
        val recent = recentCompletionsByPlan(db)
        val plans = rows.map { toPlan(it, progress[it.long("id")] ?: Progresses.NONE, recent[it.long("id")] ?: 0) }
        return if (order == PlanOrder.STUDIED) orderByStudied(plans, lastStudiedByPlan(db)) else plans
    }

    /** Unfinished plans first, most recently studied on top; finished plans (100%) last. */
    fun orderByStudied(plans: List<Plan>, studied: Map<Long, String>): List<Plan> {
        fun finished(p: Plan) = p.progress.total > 0 && p.progress.completed == p.progress.total
        return plans.sortedWith(
            compareBy<Plan> { finished(it) }
                .thenByDescending { studied[it.id] ?: "" }
                .thenBy { it.name.lowercase() }
        )
    }

    fun get(db: Db, id: Long): Plan? {
        val r = db.first("SELECT $COLUMNS FROM learning_plan WHERE id = ?", listOf(id)) ?: return null
        val p = db.first(
            "SELECT COUNT(*) AS total, COALESCE(SUM(i.is_completed), 0) AS done FROM learning_item i WHERE i.plan_id = ? AND $LEAF",
            listOf(id)
        )
        val recent = if (r.stringOrNull("target_date") != null) recentCompletionsByPlan(db)[id] ?: 0 else 0
        return toPlan(r, Progresses.of(p?.int("done") ?: 0, p?.int("total") ?: 0), recent)
    }

    /** Overall progress across ACTIVE plans: sum completed / sum leaves (weighted, not an average of percentages). */
    fun overallProgress(db: Db): Progress {
        val p = db.first(
            """SELECT COUNT(*) AS total, COALESCE(SUM(i.is_completed), 0) AS done
               FROM learning_item i JOIN learning_plan pl ON pl.id = i.plan_id
               WHERE pl.status = 'ACTIVE' AND pl.name <> 'Saved articles' COLLATE NOCASE AND $LEAF"""
        )
        return Progresses.of(p?.int("done") ?: 0, p?.int("total") ?: 0)
    }
}
