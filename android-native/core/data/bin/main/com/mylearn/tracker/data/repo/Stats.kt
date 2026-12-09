package com.mylearn.tracker.data.repo

import com.mylearn.tracker.data.db.Db
import com.mylearn.tracker.domain.Badge
import com.mylearn.tracker.domain.Completion
import com.mylearn.tracker.domain.Dates
import com.mylearn.tracker.domain.DayActivity
import com.mylearn.tracker.domain.Gamification
import com.mylearn.tracker.domain.LeafTimes
import com.mylearn.tracker.domain.LearningTotals
import com.mylearn.tracker.domain.Level
import com.mylearn.tracker.domain.Minutes
import com.mylearn.tracker.domain.NextTopic
import com.mylearn.tracker.domain.NoteFormat
import com.mylearn.tracker.domain.PlanEstimate
import com.mylearn.tracker.domain.ShortRead
import com.mylearn.tracker.domain.TodayRules
import com.mylearn.tracker.domain.Trees
import com.mylearn.tracker.domain.WeekInputs
import com.mylearn.tracker.domain.WeeklyReview
import com.mylearn.tracker.domain.WeeklyReviews
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs

data class LearningStats(
    val totals: LearningTotals,
    val xp: Int,
    val level: Level,
    val badges: List<Badge>,
    val goal: Int,
    val actionsToday: Int,
    /** the last 7 days, oldest first, today last */
    val week: List<DayActivity>,
    /** topics completed per day over the last 7 days, oldest first */
    val topicsWeek: List<DayActivity>
)

data class PlanNext(val planId: Long, val planName: String, val topics: List<NextTopic>)

data class Today(
    val dueReviews: List<DueReview>,
    val dueCards: Int,
    val nextUp: List<PlanNext>,
    val minutesToday: Int,
    val minutesLast7Days: Int,
    val completedToday: Int,
    val completedLast7Days: Int,
    val currentStreak: Int,
    val bestStreak: Int
)

data class HomeCounts(val minutesToday: Int, val dueCards: Int)

/**
 * Stats, Today, the weekly review, the year of activity and plan reading estimates (mobile/src/data/stats.ts,
 * today.ts, weeklyReview.ts, yearTrend.ts, planEstimate.ts).
 */
object Stats {
    private const val LEAF = Items.IS_LEAF_TOPIC
    const val SAVED_PLAN_NAME = "Saved articles"
    private const val DAY_MS = 86_400_000L

    private fun dayOf(iso: String) = TodayRules.localDay(iso)

    private fun imported(createdAt: String, completedAt: String) =
        abs(TodayRules.epochMs(completedAt) - TodayRules.epochMs(createdAt)) <= TodayRules.IMPORTED_TOLERANCE_MS

    private fun isoAgo(now: LocalDateTime, ms: Long, zone: ZoneId = ZoneId.systemDefault()) =
        Dates.iso(now.atZone(zone).toInstant().minusMillis(ms))

    /** Activity by local calendar day for one year, using the timestamps the database still keeps. */
    fun yearActivity(db: Db, year: Int, zone: ZoneId = ZoneId.systemDefault()): List<DayActivity> {
        if (year < 1 || year > 9998) throw IllegalArgumentException("Activity year must be between 1 and 9998.")
        val start = LocalDate.of(year, 1, 1)
        val end = LocalDate.of(year + 1, 1, 1)
        val from = Dates.iso(start.atStartOfDay(zone).toInstant())
        val until = Dates.iso(end.atStartOfDay(zone).toInstant())
        val actions = HashMap<String, Int>()
        db.all(
            """SELECT i.created_at, i.completed_at FROM learning_item i
               WHERE i.is_completed = 1 AND i.completed_at IS NOT NULL AND i.completed_at >= ? AND i.completed_at < ? AND $LEAF""",
            listOf(from, until)
        ).forEach {
            if (!imported(it.string("created_at"), it.string("completed_at"))) actions.merge(dayOf(it.string("completed_at")), 1, Int::plus)
        }
        val y = year.toString().padStart(4, '0')
        ShortReads.readsByDay(db, "$y-01-01").forEach { (day, n) -> if (day.startsWith(y)) actions.merge(day, n, Int::plus) }
        db.all(
            """SELECT last_reviewed_at AS at FROM flashcard WHERE last_reviewed_at >= ? AND last_reviewed_at < ?
               UNION ALL SELECT last_reviewed_at AS at FROM item_review WHERE last_reviewed_at >= ? AND last_reviewed_at < ?""",
            listOf(from, until, from, until)
        ).forEach { actions.merge(dayOf(it.string("at")), 1, Int::plus) }
        return generateSequence(start) { it.plusDays(1) }.takeWhile { it < end }
            .map {
                val d = Dates.formatDay(it)
                DayActivity(d, actions[d] ?: 0)
            }.toList()
    }

    /** The last two calendar years plus this one, oldest first (yearTrend.ts loadDays). */
    fun yearTrendDays(db: Db, now: LocalDateTime = LocalDateTime.now()): List<DayActivity> =
        (now.year - 2..now.year).flatMap { yearActivity(db, it) }

    /**
     * Stats for Home and the profile. Past days count topics you completed and the last review of each card or
     * topic (only the latest review time is stored); today is exact enough for a daily goal.
     */
    fun load(db: Db, goal: Int, now: LocalDateTime = LocalDateTime.now()): LearningStats {
        val day = Dates.today(now)
        val since = isoAgo(now, 8 * DAY_MS)
        val mine = db.all(
            "SELECT i.created_at, i.completed_at FROM learning_item i WHERE i.is_completed = 1 AND i.completed_at IS NOT NULL AND $LEAF"
        )
            .filter { !imported(it.string("created_at"), it.string("completed_at")) }
        val topicDays = HashMap<String, Int>()
        val actionDays = HashMap<String, Int>()
        for (c in mine) {
            val d = dayOf(c.string("completed_at"))
            topicDays.merge(d, 1, Int::plus)
            actionDays.merge(d, 1, Int::plus)
        }
        db.all(
            "SELECT last_reviewed_at AS at FROM flashcard WHERE last_reviewed_at >= ? UNION ALL SELECT last_reviewed_at FROM item_review WHERE last_reviewed_at >= ?",
            listOf(since, since)
        ).forEach { actionDays.merge(dayOf(it.string("at")), 1, Int::plus) }
        // notes read to the end count as a learning action too (kept for every day, so they also hold up streaks)
        var readsTotal = 0
        ShortReads.readsByDay(db).forEach { (d, n) ->
            actionDays.merge(d, n, Int::plus)
            readsTotal += n
        }
        val activeDays = actionDays.keys.toSet()
        val week = mutableListOf<DayActivity>()
        val topicsWeek = mutableListOf<DayActivity>()
        var d = Dates.addDays(day, -6)
        while (d <= day) {
            week += DayActivity(d, actionDays[d] ?: 0)
            topicsWeek += DayActivity(d, topicDays[d] ?: 0)
            d = Dates.addDays(d, 1)
        }
        // notes you wrote: saved at least a minute after their topic was created (imports arrive with their notes)
        val notes = db.first(
            """SELECT COUNT(*) AS n FROM item_note n JOIN learning_item i ON i.id = n.item_id
               WHERE (julianday(n.updated_at) - julianday(i.created_at)) * 86400 > 60"""
        )?.int("n") ?: 0
        // levels the cards hold now, plus levels earned before an "Again" reset them
        val cardStages = db.first(
            """SELECT COALESCE((SELECT SUM(stage) FROM flashcard), 0)
                    + COALESCE((SELECT CAST(value AS INTEGER) FROM app_meta WHERE key = '${Cards.CARD_LEVELS_BANKED_KEY}'), 0) AS n"""
        )?.int("n") ?: 0
        // topics still under review: their stage; topics done and no longer under review: all 3 stages passed
        val reviewStages = db.first(
            """SELECT COALESCE((SELECT SUM(stage) FROM item_review), 0)
                    + 3 * (SELECT COUNT(*) FROM learning_item i WHERE i.is_completed = 1 AND $LEAF
                           AND abs(julianday(i.completed_at) - julianday(i.created_at)) * 86400 > 5
                           AND NOT EXISTS (SELECT 1 FROM item_review r WHERE r.item_id = i.id)
                           AND i.completed_at < ?) AS n""",
            listOf(isoAgo(now, 37 * DAY_MS)) // finished reviews take at least 1+7+30 days
        )?.int("n") ?: 0
        val finished = db.first(
            """SELECT COUNT(*) AS n FROM (
                 SELECT i.plan_id FROM learning_item i WHERE $LEAF
                 GROUP BY i.plan_id HAVING COUNT(*) > 0 AND SUM(i.is_completed) = COUNT(*)
                   AND SUM(CASE WHEN i.is_completed = 1 AND abs(julianday(i.completed_at) - julianday(i.created_at)) * 86400 > 5 THEN 1 ELSE 0 END) > 0)"""
        )?.int("n") ?: 0
        val totals = LearningTotals(
            topicsDone = mine.size,
            notes = notes,
            reviewStages = reviewStages,
            cardStages = cardStages,
            plansFinished = finished,
            reads = readsTotal,
            currentStreak = TodayRules.currentStreak(activeDays, day),
            bestStreak = TodayRules.bestStreak(activeDays)
        )
        val xp = Gamification.xpOf(totals)
        return LearningStats(
            totals,
            xp,
            Gamification.levelOf(xp),
            Gamification.badgesOf(totals),
            goal,
            actionDays[day] ?: 0,
            week,
            topicsWeek
        )
    }

    private fun startOfToday(now: LocalDateTime, zone: ZoneId = ZoneId.systemDefault()) =
        Dates.iso(now.toLocalDate().atStartOfDay(zone).toInstant())

    /** What to do today: due reviews and cards, the next topics of each active plan, and streaks (TodayService). */
    fun today(db: Db, now: LocalDateTime = LocalDateTime.now()): Today {
        val day = Dates.today(now)
        val nextUp = db.all("SELECT id, name FROM learning_plan WHERE status = 'ACTIVE' ORDER BY lower(name)").mapNotNull { p ->
            val topics = TodayRules.nextTopics(Trees.build(Items.planItems(db, p.long("id"))))
            if (topics.isEmpty()) null else PlanNext(p.long("id"), p.string("name"), topics)
        }
        val minutes = db.first(
            """SELECT COALESCE(SUM(CASE WHEN logged_at >= ? THEN minutes END), 0) AS today,
                      COALESCE(SUM(CASE WHEN logged_at >= ? THEN minutes END), 0) AS week FROM time_log""",
            listOf(startOfToday(now), isoAgo(now, 7 * DAY_MS))
        )
        val leaves = db.all("SELECT i.created_at, i.completed_at FROM learning_item i WHERE i.is_completed = 1 AND $LEAF")
            .map { LeafTimes(it.string("created_at"), it.stringOrNull("completed_at")) }
        val cards = db.first(
            """SELECT COUNT(*) AS n FROM flashcard f JOIN learning_item i ON i.id = f.item_id JOIN learning_plan p ON p.id = i.plan_id
               WHERE p.status = 'ACTIVE' AND f.due_on <= ?""",
            listOf(day)
        )?.int("n") ?: 0
        val days = TodayRules.activeDays(leaves)
        return Today(
            dueReviews = Reviews.due(db),
            dueCards = cards,
            nextUp = nextUp,
            minutesToday = minutes?.int("today") ?: 0,
            minutesLast7Days = minutes?.int("week") ?: 0,
            completedToday = TodayRules.completedBetween(leaves, day, day),
            completedLast7Days = TodayRules.completedBetween(leaves, Dates.addDays(day, -6), day),
            currentStreak = TodayRules.currentStreak(days, day),
            bestStreak = TodayRules.bestStreak(days)
        )
    }

    /** The two Today numbers Home shows, without building every plan's tree. */
    fun homeCounts(db: Db, now: LocalDateTime = LocalDateTime.now()): HomeCounts = HomeCounts(
        db.first("SELECT COALESCE(SUM(minutes), 0) AS n FROM time_log WHERE logged_at >= ?", listOf(startOfToday(now)))?.int("n") ?: 0,
        Cards.countDue(db, Dates.today(now))
    )

    /** Everything for the weekly review screen, from the database plus the phone-only reading-time file. */
    fun weeklyReview(db: Db, minutes: Minutes, audioIds: Set<String>, goal: Int, now: LocalDateTime = LocalDateTime.now()): WeeklyReview {
        val day = Dates.today(now)
        val since = WeeklyReviews.reviewSinceIso(day)
        val completions = db.all(
            """SELECT i.created_at, i.completed_at FROM learning_item i
               WHERE i.is_completed = 1 AND i.completed_at IS NOT NULL AND i.completed_at >= ? AND $LEAF""",
            listOf(since)
        ).map { Completion(it.string("created_at"), it.string("completed_at")) }
        val reviewed = db.all(
            "SELECT last_reviewed_at AS at FROM flashcard WHERE last_reviewed_at >= ? UNION ALL SELECT last_reviewed_at FROM item_review WHERE last_reviewed_at >= ?",
            listOf(since, since)
        ).map { it.string("at") }
        val saved = db.all(
            """SELECT i.created_at AS at FROM learning_item i JOIN learning_plan p ON p.id = i.plan_id
               WHERE p.name = ? COLLATE NOCASE AND i.item_type = 'TOPIC' AND i.created_at >= ?""",
            listOf(SAVED_PLAN_NAME, since)
        ).map { it.string("at") }
        return WeeklyReviews.build(
            WeekInputs(
                today = day,
                minutes = minutes,
                audioIds = audioIds,
                completions = completions,
                reviewedAt = reviewed,
                savedAt = saved,
                reads = ShortReads.readsByDay(db, Dates.addDays(day, -13)),
                streak = load(db, goal, now).totals.currentStreak
            )
        )
    }

    /**
     * How long a plan's notes take to read (at your measured speed), and how much is still ahead: completed topics
     * drop out of "left". Topics without a note cannot be estimated and are not counted.
     */
    fun planEstimate(db: Db, planId: Long): PlanEstimate {
        // a topic with sub-topics is rarely ticked itself: its note counts as read once all of them are done
        val rows = db.all(
            """SELECT i.id, n.content, n.format,
                      CASE WHEN i.is_completed = 1 THEN 1
                           WHEN EXISTS (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id)
                            AND NOT EXISTS (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id AND c.is_completed = 0) THEN 1
                           ELSE 0 END AS done
               FROM learning_item i JOIN item_note n ON n.item_id = i.id
               WHERE i.plan_id = ? AND i.item_type = 'TOPIC'""",
            listOf(planId)
        )
        if (rows.isEmpty()) return PlanEstimate.EMPTY
        val wpm = Reading.wpm(db)
        return PlanEstimate.summarize(
            rows.map {
                it.bool("done") to
                    ShortRead.estimateReadingTime(it.string("content"), NoteFormat.valueOf(it.string("format")), wpm).minutes.toDouble()
            }
        )
    }
}
