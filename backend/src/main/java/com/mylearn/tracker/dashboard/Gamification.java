package com.mylearn.tracker.dashboard;

import java.util.List;

/**
 * XP, levels and badges, derived from learning data (port of mobile {@code domain/gamification.ts};
 * keep the two in step so the phone and the computer show the same level and badges).
 */
public final class Gamification {

    public static final int XP_TOPIC = 20;
    public static final int XP_NOTE = 15;
    public static final int XP_REVIEW_STAGE = 10;
    public static final int XP_CARD_STAGE = 5;
    public static final int XP_READ = 5;

    private static final String[] TITLES = {"Curious", "Learner", "Explorer", "Practitioner", "Scholar", "Expert", "Master", "Sage", "Luminary"};

    private Gamification() {
    }

    /**
     * @param topicsDone    topics you completed yourself (imports that came in ticked don't count)
     * @param notes         notes you wrote (saved a minute or more after their topic was created)
     * @param reviewStages  topic review stages passed
     * @param cardStages    sum of flashcard stages
     * @param plansFinished plans with every topic done
     * @param reads         notes read to the end (once per note per day)
     */
    public record Totals(int topicsDone, int notes, int reviewStages, int cardStages, int plansFinished, int reads,
                         int currentStreak, int bestStreak) {
    }

    /**
     * @param into    XP earned inside this level
     * @param span    XP the level takes
     * @param nextAt  total XP needed for the next level
     */
    public record Level(int level, int into, int span, int nextAt, String title) {
    }

    /** @param progress 0..1 towards earning it */
    public record Badge(String id, String title, String description, String icon, boolean earned, double progress) {
    }

    public static int xpOf(Totals t) {
        return t.topicsDone() * XP_TOPIC + t.notes() * XP_NOTE + t.reviewStages() * XP_REVIEW_STAGE
                + t.cardStages() * XP_CARD_STAGE + t.reads() * XP_READ;
    }

    /** Level n starts at 50·n·(n−1) XP: 0, 100, 300, 600, 1000, … (each level takes 100 more than the last). */
    public static Level levelOf(int xp) {
        int n = Math.max(1, (int) Math.floor((1 + Math.sqrt(1 + (8.0 * Math.max(0, xp)) / 100)) / 2));
        int start = 50 * n * (n - 1);
        int nextAt = 50 * (n + 1) * n;
        return new Level(n, xp - start, nextAt - start, nextAt, TITLES[Math.min(TITLES.length - 1, (n - 1) / 3)]);
    }

    /** Every badge, earned or not, in a stable order (the same ids as on the phone). */
    public static List<Badge> badgesOf(Totals t) {
        return List.of(
                badge("first-step", "First step", "Complete your first topic", "footsteps", t.topicsDone(), 1),
                badge("topics-10", "Getting going", "Complete 10 topics", "check-check", t.topicsDone(), 10),
                badge("topics-50", "On a roll", "Complete 50 topics", "rocket", t.topicsDone(), 50),
                badge("topics-100", "Centurion", "Complete 100 topics", "medal", t.topicsDone(), 100),
                badge("topics-500", "Unstoppable", "Complete 500 topics", "trophy", t.topicsDone(), 500),
                badge("streak-3", "Warming up", "A 3-day streak", "flame", t.bestStreak(), 3),
                badge("streak-7", "One week strong", "A 7-day streak", "flame", t.bestStreak(), 7),
                badge("streak-30", "Habit formed", "A 30-day streak", "flame-kindling", t.bestStreak(), 30),
                badge("notes-10", "Note taker", "Write 10 notes", "pencil", t.notes(), 10),
                badge("notes-100", "Author", "Write 100 notes", "library", t.notes(), 100),
                badge("reads-10", "Bookworm", "Read 10 notes to the end", "book-open", t.reads(), 10),
                badge("reads-100", "Well read", "Read 100 notes to the end", "glasses", t.reads(), 100),
                badge("cards-100", "Card shark", "Move flashcards up 100 stages", "layers", t.cardStages(), 100),
                badge("reviews-50", "Memory keeper", "Pass 50 topic reviews", "brain", t.reviewStages(), 50),
                badge("plan-done", "Finisher", "Finish a whole plan", "award", t.plansFinished(), 1));
    }

    private static Badge badge(String id, String title, String description, String icon, int value, int target) {
        return new Badge(id, title, description, icon, value >= target, Math.min(1.0, target == 0 ? 1.0 : (double) value / target));
    }
}
