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

    /** @param tier bronze, silver, gold or platinum; @param progress 0..1 towards earning it; @param value where you are, @param target what it takes */
    public record Badge(String id, String title, String description, String icon, String tier, boolean earned, double progress,
                        int value, int target) {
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
        int xp = xpOf(t);
        return List.of(
                badge("first-step", "First step", "Complete your first topic", "footsteps", "bronze", t.topicsDone(), 1),
                badge("topics-10", "Getting going", "Complete 10 topics", "check-check", "bronze", t.topicsDone(), 10),
                badge("topics-50", "On a roll", "Complete 50 topics", "rocket", "bronze", t.topicsDone(), 50),
                badge("topics-100", "Centurion", "Complete 100 topics", "medal", "silver", t.topicsDone(), 100),
                badge("topics-500", "Unstoppable", "Complete 500 topics", "trophy", "silver", t.topicsDone(), 500),
                badge("topics-1000", "Thousand strong", "Complete 1,000 topics", "gem", "gold", t.topicsDone(), 1000),
                badge("topics-2500", "Summit in sight", "Complete 2,500 topics", "flag", "gold", t.topicsDone(), 2500),
                badge("topics-5000", "Five thousand", "Complete 5,000 topics", "trending-up", "platinum", t.topicsDone(), 5000),
                badge("topics-10000", "Ten thousand", "Complete 10,000 topics", "globe", "platinum", t.topicsDone(), 10000),
                badge("streak-3", "Warming up", "A 3-day streak", "flame", "bronze", t.bestStreak(), 3),
                badge("streak-7", "One week strong", "A 7-day streak", "flame", "bronze", t.bestStreak(), 7),
                badge("streak-30", "Habit formed", "A 30-day streak", "flame-kindling", "silver", t.bestStreak(), 30),
                badge("streak-60", "Iron routine", "A 60-day streak", "dumbbell", "silver", t.bestStreak(), 60),
                badge("streak-100", "Century streak", "A 100-day streak", "infinity", "gold", t.bestStreak(), 100),
                badge("streak-180", "Half a year", "A 180-day streak", "calendar-check", "gold", t.bestStreak(), 180),
                badge("streak-365", "A year of learning", "A 365-day streak", "sun", "platinum", t.bestStreak(), 365),
                badge("streak-730", "Two years running", "A 730-day streak", "crown", "platinum", t.bestStreak(), 730),
                badge("notes-10", "Note taker", "Write 10 notes", "pencil", "bronze", t.notes(), 10),
                badge("notes-100", "Author", "Write 100 notes", "library", "silver", t.notes(), 100),
                badge("notes-250", "Archivist", "Write 250 notes", "archive", "silver", t.notes(), 250),
                badge("notes-500", "Encyclopedist", "Write 500 notes", "notebook-pen", "gold", t.notes(), 500),
                badge("notes-1000", "Thousand notes", "Write 1,000 notes", "file-text", "platinum", t.notes(), 1000),
                badge("reads-10", "Bookworm", "Read 10 notes to the end", "book-open", "bronze", t.reads(), 10),
                badge("reads-100", "Well read", "Read 100 notes to the end", "glasses", "silver", t.reads(), 100),
                badge("reads-250", "Deep reader", "Read 250 notes to the end", "scroll-text", "silver", t.reads(), 250),
                badge("reads-500", "Library card", "Read 500 notes to the end", "graduation-cap", "gold", t.reads(), 500),
                badge("reads-1000", "Living library", "Read 1,000 notes to the end", "telescope", "gold", t.reads(), 1000),
                badge("reads-2500", "Reading marathon", "Read 2,500 notes to the end", "earth", "platinum", t.reads(), 2500),
                badge("cards-100", "Card shark", "Move flashcards up 100 stages", "layers", "bronze", t.cardStages(), 100),
                badge("cards-500", "Card master", "Move flashcards up 500 stages", "sparkles", "silver", t.cardStages(), 500),
                badge("cards-2000", "Photographic memory", "Move flashcards up 2,000 stages", "eye", "gold", t.cardStages(), 2000),
                badge("cards-5000", "Deck architect", "Move flashcards up 5,000 stages", "copy", "platinum", t.cardStages(), 5000),
                badge("cards-10000", "Unshakeable recall", "Move flashcards up 10,000 stages", "shield-check", "platinum", t.cardStages(), 10000),
                badge("reviews-50", "Memory keeper", "Pass 50 topic reviews", "brain", "bronze", t.reviewStages(), 50),
                badge("reviews-200", "Long memory", "Pass 200 topic reviews", "hourglass", "silver", t.reviewStages(), 200),
                badge("reviews-500", "Elephant memory", "Pass 500 topic reviews", "paw-print", "gold", t.reviewStages(), 500),
                badge("reviews-1000", "Never forget", "Pass 1,000 topic reviews", "repeat", "platinum", t.reviewStages(), 1000),
                badge("plan-done", "Finisher", "Finish a whole plan", "award", "silver", t.plansFinished(), 1),
                badge("plans-3", "Triple finisher", "Finish 3 plans", "circle-check", "silver", t.plansFinished(), 3),
                badge("plans-5", "Serial finisher", "Finish 5 plans", "target", "gold", t.plansFinished(), 5),
                badge("plans-10", "Ten plans down", "Finish 10 plans", "award", "platinum", t.plansFinished(), 10),
                badge("xp-10000", "Ten thousand XP", "Earn 10,000 XP", "zap", "gold", xp, 10000),
                badge("xp-50000", "Fifty thousand XP", "Earn 50,000 XP", "lightbulb", "gold", xp, 50000),
                badge("xp-100000", "A hundred thousand XP", "Earn 100,000 XP", "star", "platinum", xp, 100000),
                badge("level-20", "Level 20", "Reach level 20", "flower", "gold", levelOf(xp).level(), 20),
                badge("level-30", "Level 30", "Reach level 30", "leaf", "platinum", levelOf(xp).level(), 30),
                badge("level-40", "Level 40", "Reach level 40", "gem", "platinum", levelOf(xp).level(), 40),
                badge("all-rounder", "All-rounder", "100 of each: topics, notes, reads and card stages", "layout-grid", "gold", Math.min(Math.min(t.topicsDone(), t.notes()), Math.min(t.reads(), t.cardStages())), 100),
                badge("polymath", "Polymath", "500 of each: topics, notes, reads and card stages", "palette", "platinum", Math.min(Math.min(t.topicsDone(), t.notes()), Math.min(t.reads(), t.cardStages())), 500));
    }

    private static Badge badge(String id, String title, String description, String icon, String tier, int value, int target) {
        return new Badge(id, title, description, icon, tier, value >= target, Math.min(1.0, target == 0 ? 1.0 : (double) value / target), value, target);
    }
}
