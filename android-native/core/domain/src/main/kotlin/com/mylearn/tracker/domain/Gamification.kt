package com.mylearn.tracker.domain

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Gamification, derived entirely from synced learning data (ticked topics, review and flashcard progress,
 * notes, notes read to the end), so levels, streaks and badges are the same on every device
 * (mobile/src/domain/gamification.ts; the computer has a port: backend dashboard/Gamification).
 */
object Xp {
    const val TOPIC = 20
    const val NOTE = 15
    const val REVIEW_STAGE = 10
    const val CARD_STAGE = 5
    const val READ = 5
}

data class LearningTotals(
    /** topics you completed yourself (imports that came in ticked don't count) */
    val topicsDone: Int = 0,
    val notes: Int = 0,
    /** review stages passed (1, 7, 30 days) on topics still under review, plus finished ones */
    val reviewStages: Int = 0,
    /** sum of flashcard stages: each "Remembered" in a row moves a card up a stage */
    val cardStages: Int = 0,
    /** plans with every topic done */
    val plansFinished: Int = 0,
    /** notes read to the end (once per note per day) */
    val reads: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0
)

data class Level(
    val level: Int,
    /** XP earned inside this level, and the XP the level takes */
    val into: Int,
    val span: Int,
    /** total XP needed to reach the next level */
    val nextAt: Int,
    val title: String
)

/** How hard a badge is: bronze is a good start, platinum is rare. */
enum class BadgeTier(val label: String, val color: String, val line: String) {
    BRONZE("Bronze", "#b4743c", "A solid step forward."),
    SILVER("Silver", "#8e99a6", "Real momentum. This one takes consistency."),
    GOLD("Gold", "#d4a017", "Serious dedication. Few get this far."),
    PLATINUM("Platinum", "#6f7fe0", "Elite. You have done something very few ever do.")
}

data class Badge(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val tier: BadgeTier,
    val earned: Boolean,
    /** 0..1 towards earning it */
    val progress: Double,
    /** where you are and what it takes, e.g. 313 of 500 */
    val value: Int,
    val target: Int
)

data class DayActivity(
    /** yyyy-MM-dd */
    val day: String,
    /** learning actions that day (topics ticked, reviews and flashcards done, notes read) */
    val actions: Int
)

data class Encouragement(val title: String, val message: String)

object Gamification {
    fun xpOf(t: LearningTotals): Int =
        t.topicsDone * Xp.TOPIC + t.notes * Xp.NOTE + t.reviewStages * Xp.REVIEW_STAGE + t.cardStages * Xp.CARD_STAGE + t.reads * Xp.READ

    private val TITLES = listOf("Curious", "Learner", "Explorer", "Practitioner", "Scholar", "Expert", "Master", "Sage", "Luminary")

    /** Level n starts at 50*n*(n-1) XP: 0, 100, 300, 600, 1000, ... (each level takes 100 more than the last). */
    fun levelOf(xp: Int): Level {
        val n = max(1, floor((1 + sqrt(1 + 8.0 * max(0, xp) / 100)) / 2).toInt())
        val start = 50 * n * (n - 1)
        val nextAt = 50 * (n + 1) * n
        return Level(n, xp - start, nextAt - start, nextAt, TITLES[min(TITLES.size - 1, (n - 1) / 3)])
    }

    private fun badge(id: String, title: String, description: String, icon: String, tier: BadgeTier, value: Int, target: Int) = Badge(
        id, title, description, icon, tier, value >= target,
        min(
            1.0,
            if (target ==
                0
            ) {
                1.0
            } else {
                value.toDouble() / target
            }
        ),
        value, target
    )

    /** The first 15 badges: celebrations treat only these as 'known' for snapshots saved before the rest existed. */
    val ORIGINAL_BADGE_IDS = listOf(
        "first-step", "topics-10", "topics-50", "topics-100", "topics-500", "streak-3", "streak-7", "streak-30", "notes-10", "notes-100",
        "reads-10", "reads-100", "cards-100", "reviews-50", "plan-done"
    )

    /** Every badge, earned or not, grouped by kind, in a stable order. */
    fun badgesOf(t: LearningTotals): List<Badge> {
        val xp = xpOf(t)
        val level = levelOf(xp).level
        val all4 = minOf(t.topicsDone, t.notes, t.reads, t.cardStages)
        val bronze = BadgeTier.BRONZE
        val silver = BadgeTier.SILVER
        val gold = BadgeTier.GOLD
        val platinum = BadgeTier.PLATINUM
        return listOf(
            badge("first-step", "First step", "Complete your first topic", "footsteps-outline", bronze, t.topicsDone, 1),
            badge("topics-10", "Getting going", "Complete 10 topics", "checkmark-done-outline", bronze, t.topicsDone, 10),
            badge("topics-50", "On a roll", "Complete 50 topics", "rocket-outline", bronze, t.topicsDone, 50),
            badge("topics-100", "Centurion", "Complete 100 topics", "medal-outline", silver, t.topicsDone, 100),
            badge("topics-500", "Unstoppable", "Complete 500 topics", "trophy-outline", silver, t.topicsDone, 500),
            badge("topics-1000", "Thousand strong", "Complete 1,000 topics", "diamond-outline", gold, t.topicsDone, 1000),
            badge("topics-2500", "Summit in sight", "Complete 2,500 topics", "flag-outline", gold, t.topicsDone, 2500),
            badge("topics-5000", "Five thousand", "Complete 5,000 topics", "trending-up-outline", platinum, t.topicsDone, 5000),
            badge("topics-10000", "Ten thousand", "Complete 10,000 topics", "planet-outline", platinum, t.topicsDone, 10000),
            badge("streak-3", "Warming up", "A 3-day streak", "flame-outline", bronze, t.bestStreak, 3),
            badge("streak-7", "One week strong", "A 7-day streak", "flame", bronze, t.bestStreak, 7),
            badge("streak-30", "Habit formed", "A 30-day streak", "bonfire-outline", silver, t.bestStreak, 30),
            badge("streak-60", "Iron routine", "A 60-day streak", "barbell-outline", silver, t.bestStreak, 60),
            badge("streak-100", "Century streak", "A 100-day streak", "infinite-outline", gold, t.bestStreak, 100),
            badge("streak-180", "Half a year", "A 180-day streak", "calendar-outline", gold, t.bestStreak, 180),
            badge("streak-365", "A year of learning", "A 365-day streak", "sunny-outline", platinum, t.bestStreak, 365),
            badge("streak-730", "Two years running", "A 730-day streak", "infinite", platinum, t.bestStreak, 730),
            badge("notes-10", "Note taker", "Write 10 notes", "create-outline", bronze, t.notes, 10),
            badge("notes-100", "Author", "Write 100 notes", "library-outline", silver, t.notes, 100),
            badge("notes-250", "Archivist", "Write 250 notes", "archive-outline", silver, t.notes, 250),
            badge("notes-500", "Encyclopedist", "Write 500 notes", "journal-outline", gold, t.notes, 500),
            badge("notes-1000", "Thousand notes", "Write 1,000 notes", "document-text-outline", platinum, t.notes, 1000),
            badge("reads-10", "Bookworm", "Read 10 notes to the end", "book-outline", bronze, t.reads, 10),
            badge("reads-100", "Well read", "Read 100 notes to the end", "glasses-outline", silver, t.reads, 100),
            badge("reads-250", "Deep reader", "Read 250 notes to the end", "reader-outline", silver, t.reads, 250),
            badge("reads-500", "Library card", "Read 500 notes to the end", "school-outline", gold, t.reads, 500),
            badge("reads-1000", "Living library", "Read 1,000 notes to the end", "telescope-outline", gold, t.reads, 1000),
            badge("reads-2500", "Reading marathon", "Read 2,500 notes to the end", "earth-outline", platinum, t.reads, 2500),
            badge("cards-100", "Card shark", "Move flashcards up 100 stages", "albums-outline", bronze, t.cardStages, 100),
            badge("cards-500", "Card master", "Move flashcards up 500 stages", "sparkles-outline", silver, t.cardStages, 500),
            badge("cards-2000", "Photographic memory", "Move flashcards up 2,000 stages", "eye-outline", gold, t.cardStages, 2000),
            badge("cards-5000", "Deck architect", "Move flashcards up 5,000 stages", "copy-outline", platinum, t.cardStages, 5000),
            badge(
                "cards-10000",
                "Unshakeable recall",
                "Move flashcards up 10,000 stages",
                "shield-checkmark-outline",
                platinum,
                t.cardStages,
                10000
            ),
            badge("reviews-50", "Memory keeper", "Pass 50 topic reviews", "refresh-circle-outline", bronze, t.reviewStages, 50),
            badge("reviews-200", "Long memory", "Pass 200 topic reviews", "hourglass-outline", silver, t.reviewStages, 200),
            badge("reviews-500", "Elephant memory", "Pass 500 topic reviews", "paw-outline", gold, t.reviewStages, 500),
            badge("reviews-1000", "Never forget", "Pass 1,000 topic reviews", "repeat-outline", platinum, t.reviewStages, 1000),
            badge("plan-done", "Finisher", "Finish a whole plan", "ribbon-outline", silver, t.plansFinished, 1),
            badge("plans-3", "Triple finisher", "Finish 3 plans", "checkmark-circle-outline", silver, t.plansFinished, 3),
            badge("plans-5", "Serial finisher", "Finish 5 plans", "flag-outline", gold, t.plansFinished, 5),
            badge("plans-10", "Ten plans down", "Finish 10 plans", "ribbon", platinum, t.plansFinished, 10),
            badge("xp-10000", "Ten thousand XP", "Earn 10,000 XP", "flash-outline", gold, xp, 10000),
            badge("xp-50000", "Fifty thousand XP", "Earn 50,000 XP", "bulb-outline", gold, xp, 50000),
            badge("xp-100000", "A hundred thousand XP", "Earn 100,000 XP", "star-outline", platinum, xp, 100000),
            badge("level-20", "Level 20", "Reach level 20", "rose-outline", gold, level, 20),
            badge("level-30", "Level 30", "Reach level 30", "leaf-outline", platinum, level, 30),
            badge("level-40", "Level 40", "Reach level 40", "sparkles", platinum, level, 40),
            badge("all-rounder", "All-rounder", "100 of each: topics, notes, reads and card stages", "apps-outline", gold, all4, 100),
            badge("polymath", "Polymath", "500 of each: topics, notes, reads and card stages", "color-palette-outline", platinum, all4, 500)
        )
    }

    private val ELEVEN = Regex("^(11|18)(\\d{3})*$")

    /** "a" or "an" before a number as it's spoken: an 8, an 11, an 18, an 80, an 11000; a 1, a 7, a 100. */
    fun article(n: Long): String {
        val s = abs(n).toString()
        return if (s.startsWith("8") || ELEVEN.matches(s)) "an" else "a"
    }

    /** A friendly line for the dashboard banner. */
    fun encouragement(actionsToday: Int, goal: Int, streak: Int): Encouragement = when {
        actionsToday >= goal -> Encouragement(
            "Goal reached!",
            if (streak > 1) "$streak days in a row. Keep the streak alive tomorrow." else "Great work today."
        )

        actionsToday > 0 -> Encouragement("Nice progress", "${goal - actionsToday} more to reach today's goal.")

        streak > 0 -> Encouragement(
            "Keep your streak",
            "You're on ${article(streak.toLong())} $streak-day streak. One topic or a few cards keeps it going."
        )

        else -> Encouragement("Ready to learn?", "Start with a short read, a few flashcards or the next topic.")
    }
}
