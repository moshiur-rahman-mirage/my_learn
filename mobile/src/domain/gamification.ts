/**
 * Gamification, derived entirely from synced learning data (ticked topics, review and flashcard
 * progress, notes, notes read to the end), so levels, streaks and badges are the same on every
 * device and can't drift. The computer has a port: backend dashboard/Gamification (keep in step).
 */

export const XP = { topic: 20, note: 15, reviewStage: 10, cardStage: 5, read: 5 } as const

export interface LearningTotals {
  /** topics you completed yourself (imports that came in ticked don't count) */
  topicsDone: number
  notes: number
  /** review stages passed (1, 7, 30 days) on topics still under review, plus finished ones */
  reviewStages: number
  /** sum of flashcard stages: each "Remembered" in a row moves a card up a stage */
  cardStages: number
  /** plans with every topic done */
  plansFinished: number
  /** notes read to the end (once per note per day) */
  reads?: number
  currentStreak: number
  bestStreak: number
}

export function xpOf(t: LearningTotals): number {
  return t.topicsDone * XP.topic + t.notes * XP.note + t.reviewStages * XP.reviewStage + t.cardStages * XP.cardStage + (t.reads ?? 0) * XP.read
}

export interface Level {
  level: number
  /** XP earned inside this level, and the XP the level takes */
  into: number
  span: number
  /** total XP needed to reach the next level */
  nextAt: number
  title: string
}

const TITLES = ['Curious', 'Learner', 'Explorer', 'Practitioner', 'Scholar', 'Expert', 'Master', 'Sage', 'Luminary']

/** Level n starts at 50·n·(n−1) XP: 0, 100, 300, 600, 1000, … (each level takes 100 more than the last). */
export function levelOf(xp: number): Level {
  const n = Math.max(1, Math.floor((1 + Math.sqrt(1 + (8 * Math.max(0, xp)) / 100)) / 2))
  const start = 50 * n * (n - 1)
  const nextAt = 50 * (n + 1) * n
  return { level: n, into: xp - start, span: nextAt - start, nextAt, title: TITLES[Math.min(TITLES.length - 1, Math.floor((n - 1) / 3))] }
}

/** How hard a badge is: bronze is a good start, platinum is rare (thousands of topics, a year of streak). */
export type BadgeTier = 'bronze' | 'silver' | 'gold' | 'platinum'

export const TIER_LABEL: Record<BadgeTier, string> = { bronze: 'Bronze', silver: 'Silver', gold: 'Gold', platinum: 'Platinum' }
export const TIER_COLOR: Record<BadgeTier, string> = { bronze: '#b4743c', silver: '#8e99a6', gold: '#d4a017', platinum: '#6f7fe0' }
/** The line under a badge toast: the harder the badge, the bigger the sentence. */
export const TIER_LINE: Record<BadgeTier, string> = {
  bronze: 'A solid step forward.',
  silver: 'Real momentum. This one takes consistency.',
  gold: 'Serious dedication. Few get this far.',
  platinum: 'Elite. You have done something very few ever do.',
}

export interface Badge {
  id: string
  title: string
  description: string
  icon: string
  tier: BadgeTier
  earned: boolean
  /** 0..1 towards earning it */
  progress: number
  /** where you are and what it takes, e.g. 313 of 500 */
  value: number
  target: number
}

function badge(id: string, title: string, description: string, icon: string, tier: BadgeTier, value: number, target: number): Badge {
  return { id, title, description, icon, tier, earned: value >= target, progress: Math.min(1, target === 0 ? 1 : value / target), value, target }
}

/** The first 15 badges: celebrations treat only these as 'known' for snapshots saved before the rest existed. */
export const ORIGINAL_BADGE_IDS = ['first-step', 'topics-10', 'topics-50', 'topics-100', 'topics-500', 'streak-3', 'streak-7', 'streak-30', 'notes-10', 'notes-100', 'reads-10', 'reads-100', 'cards-100', 'reviews-50', 'plan-done']

/** Every badge, earned or not, grouped by kind, in a stable order. */
export function badgesOf(t: LearningTotals): Badge[] {
  const xp = xpOf(t)
  return [
    badge('first-step', 'First step', 'Complete your first topic', 'footsteps-outline', 'bronze', t.topicsDone, 1),
    badge('topics-10', 'Getting going', 'Complete 10 topics', 'checkmark-done-outline', 'bronze', t.topicsDone, 10),
    badge('topics-50', 'On a roll', 'Complete 50 topics', 'rocket-outline', 'bronze', t.topicsDone, 50),
    badge('topics-100', 'Centurion', 'Complete 100 topics', 'medal-outline', 'silver', t.topicsDone, 100),
    badge('topics-500', 'Unstoppable', 'Complete 500 topics', 'trophy-outline', 'silver', t.topicsDone, 500),
    badge('topics-1000', 'Thousand strong', 'Complete 1,000 topics', 'diamond-outline', 'gold', t.topicsDone, 1000),
    badge('topics-2500', 'Summit in sight', 'Complete 2,500 topics', 'flag-outline', 'gold', t.topicsDone, 2500),
    badge('topics-5000', 'Five thousand', 'Complete 5,000 topics', 'trending-up-outline', 'platinum', t.topicsDone, 5000),
    badge('topics-10000', 'Ten thousand', 'Complete 10,000 topics', 'planet-outline', 'platinum', t.topicsDone, 10000),
    badge('streak-3', 'Warming up', 'A 3-day streak', 'flame-outline', 'bronze', t.bestStreak, 3),
    badge('streak-7', 'One week strong', 'A 7-day streak', 'flame', 'bronze', t.bestStreak, 7),
    badge('streak-30', 'Habit formed', 'A 30-day streak', 'bonfire-outline', 'silver', t.bestStreak, 30),
    badge('streak-60', 'Iron routine', 'A 60-day streak', 'barbell-outline', 'silver', t.bestStreak, 60),
    badge('streak-100', 'Century streak', 'A 100-day streak', 'infinite-outline', 'gold', t.bestStreak, 100),
    badge('streak-180', 'Half a year', 'A 180-day streak', 'calendar-outline', 'gold', t.bestStreak, 180),
    badge('streak-365', 'A year of learning', 'A 365-day streak', 'sunny-outline', 'platinum', t.bestStreak, 365),
    badge('streak-730', 'Two years running', 'A 730-day streak', 'infinite', 'platinum', t.bestStreak, 730),
    badge('notes-10', 'Note taker', 'Write 10 notes', 'create-outline', 'bronze', t.notes, 10),
    badge('notes-100', 'Author', 'Write 100 notes', 'library-outline', 'silver', t.notes, 100),
    badge('notes-250', 'Archivist', 'Write 250 notes', 'archive-outline', 'silver', t.notes, 250),
    badge('notes-500', 'Encyclopedist', 'Write 500 notes', 'journal-outline', 'gold', t.notes, 500),
    badge('notes-1000', 'Thousand notes', 'Write 1,000 notes', 'document-text-outline', 'platinum', t.notes, 1000),
    badge('reads-10', 'Bookworm', 'Read 10 notes to the end', 'book-outline', 'bronze', (t.reads ?? 0), 10),
    badge('reads-100', 'Well read', 'Read 100 notes to the end', 'glasses-outline', 'silver', (t.reads ?? 0), 100),
    badge('reads-250', 'Deep reader', 'Read 250 notes to the end', 'reader-outline', 'silver', (t.reads ?? 0), 250),
    badge('reads-500', 'Library card', 'Read 500 notes to the end', 'school-outline', 'gold', (t.reads ?? 0), 500),
    badge('reads-1000', 'Living library', 'Read 1,000 notes to the end', 'telescope-outline', 'gold', (t.reads ?? 0), 1000),
    badge('reads-2500', 'Reading marathon', 'Read 2,500 notes to the end', 'earth-outline', 'platinum', (t.reads ?? 0), 2500),
    badge('cards-100', 'Card shark', 'Move flashcards up 100 stages', 'albums-outline', 'bronze', t.cardStages, 100),
    badge('cards-500', 'Card master', 'Move flashcards up 500 stages', 'sparkles-outline', 'silver', t.cardStages, 500),
    badge('cards-2000', 'Photographic memory', 'Move flashcards up 2,000 stages', 'eye-outline', 'gold', t.cardStages, 2000),
    badge('cards-5000', 'Deck architect', 'Move flashcards up 5,000 stages', 'copy-outline', 'platinum', t.cardStages, 5000),
    badge('cards-10000', 'Unshakeable recall', 'Move flashcards up 10,000 stages', 'shield-checkmark-outline', 'platinum', t.cardStages, 10000),
    badge('reviews-50', 'Memory keeper', 'Pass 50 topic reviews', 'refresh-circle-outline', 'bronze', t.reviewStages, 50),
    badge('reviews-200', 'Long memory', 'Pass 200 topic reviews', 'hourglass-outline', 'silver', t.reviewStages, 200),
    badge('reviews-500', 'Elephant memory', 'Pass 500 topic reviews', 'paw-outline', 'gold', t.reviewStages, 500),
    badge('reviews-1000', 'Never forget', 'Pass 1,000 topic reviews', 'repeat-outline', 'platinum', t.reviewStages, 1000),
    badge('plan-done', 'Finisher', 'Finish a whole plan', 'ribbon-outline', 'silver', t.plansFinished, 1),
    badge('plans-3', 'Triple finisher', 'Finish 3 plans', 'checkmark-circle-outline', 'silver', t.plansFinished, 3),
    badge('plans-5', 'Serial finisher', 'Finish 5 plans', 'flag-outline', 'gold', t.plansFinished, 5),
    badge('plans-10', 'Ten plans down', 'Finish 10 plans', 'ribbon', 'platinum', t.plansFinished, 10),
    badge('xp-10000', 'Ten thousand XP', 'Earn 10,000 XP', 'flash-outline', 'gold', xp, 10000),
    badge('xp-50000', 'Fifty thousand XP', 'Earn 50,000 XP', 'bulb-outline', 'gold', xp, 50000),
    badge('xp-100000', 'A hundred thousand XP', 'Earn 100,000 XP', 'star-outline', 'platinum', xp, 100000),
    badge('level-20', 'Level 20', 'Reach level 20', 'rose-outline', 'gold', levelOf(xp).level, 20),
    badge('level-30', 'Level 30', 'Reach level 30', 'leaf-outline', 'platinum', levelOf(xp).level, 30),
    badge('level-40', 'Level 40', 'Reach level 40', 'sparkles', 'platinum', levelOf(xp).level, 40),
    badge('all-rounder', 'All-rounder', '100 of each: topics, notes, reads and card stages', 'apps-outline', 'gold', Math.min(t.topicsDone, t.notes, t.reads ?? 0, t.cardStages), 100),
    badge('polymath', 'Polymath', '500 of each: topics, notes, reads and card stages', 'color-palette-outline', 'platinum', Math.min(t.topicsDone, t.notes, t.reads ?? 0, t.cardStages), 500),
  ]
}

export interface DayActivity {
  /** yyyy-MM-dd */
  day: string
  /** learning actions that day (topics ticked, reviews and flashcards done, notes read) */
  actions: number
}

/** "a" or "an" before a number as it's spoken: an 8, an 11, an 18, an 80, an 11000; a 1, a 7, a 100. */
export function article(n: number): 'a' | 'an' {
  const s = String(Math.abs(Math.trunc(n)))
  return s.startsWith('8') || /^(11|18)(\d{3})*$/.test(s) ? 'an' : 'a'
}

/** A friendly line for the dashboard banner. */
export function encouragement(actionsToday: number, goal: number, streak: number): { title: string; message: string } {
  if (actionsToday >= goal) return { title: 'Goal reached!', message: streak > 1 ? `${streak} days in a row. Keep the streak alive tomorrow.` : 'Great work today.' }
  if (actionsToday > 0) return { title: 'Nice progress', message: `${goal - actionsToday} more to reach today's goal.` }
  if (streak > 0) return { title: 'Keep your streak', message: `You're on ${article(streak)} ${streak}-day streak. One topic or a few cards keeps it going.` }
  return { title: 'Ready to learn?', message: 'Start with a short read, a few flashcards or the next topic.' }
}
