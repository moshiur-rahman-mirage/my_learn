import { ref } from 'vue'
import { dashboardApi } from '../api'
import type { LearningStats } from '../types/api'
import { todayIso } from '../lib/format'
import { useToast } from './useToast'

/**
 * Level, XP, badges, the learning streak and the daily goal, shared by every view, plus the
 * celebrations: after each write the stats are compared with what was last celebrated (kept in
 * localStorage), and a level-up, a new badge or reaching today's goal is announced once (port of
 * mobile domain/celebrate.ts and ui/Celebrations.tsx).
 */
const GOAL_KEY = 'lt.dailyGoal'
const SNAPSHOT_KEY = 'lt.celebrated'
const DEFAULT_GOAL = 10
/** Wait for a burst of writes (answering cards quickly) to settle before checking. */
const SETTLE_MS = 700
const MAX_CELEBRATIONS = 3

interface Snapshot {
  level: number
  badges: string[]
  /** yyyy-MM-dd of the last day the goal was announced */
  goalDay: string | null
}

function readGoal(): number {
  const n = Number(localStorage.getItem(GOAL_KEY))
  return Number.isInteger(n) && n >= 1 && n <= 500 ? n : DEFAULT_GOAL
}

function readSnapshot(): Snapshot | null {
  try {
    const v = JSON.parse(localStorage.getItem(SNAPSHOT_KEY) ?? 'null') as Snapshot | null
    return v && typeof v.level === 'number' && Array.isArray(v.badges) ? v : null
  } catch {
    return null
  }
}

const stats = ref<LearningStats | null>(null)
const goal = ref(readGoal())
let timer: ReturnType<typeof setTimeout> | undefined
let running = false
let again = false

/** What's new since the last snapshot, biggest first; nothing on the first run (what you had isn't news). */
function celebrate(s: LearningStats) {
  const previous = readSnapshot()
  const day = todayIso()
  const reached = s.actionsToday >= s.goal
  const next: Snapshot = {
    level: s.level.level,
    badges: s.badges.filter((b) => b.earned).map((b) => b.id),
    goalDay: reached ? day : previous?.goalDay ?? null,
  }
  localStorage.setItem(SNAPSHOT_KEY, JSON.stringify(next))
  if (!previous) return
  const found: [string, string][] = []
  if (next.level > previous.level) {
    found.push([`Level ${next.level}: ${s.level.title}`, `You levelled up. ${s.level.span - s.level.into} XP to level ${next.level + 1}.`])
  }
  const had = new Set(previous.badges)
  for (const b of s.badges) if (b.earned && !had.has(b.id)) found.push([`Badge earned: ${b.title}`, b.description])
  if (next.goalDay !== null && next.goalDay !== previous.goalDay) {
    const streak = s.totals.currentStreak
    found.push(["Today's goal reached", streak > 1 ? `${streak} days in a row. See you tomorrow.` : 'Nice work. Come back tomorrow to start a streak.'])
  }
  const toast = useToast()
  found.slice(0, MAX_CELEBRATIONS).forEach(([title, message]) => toast.celebrate(title, message))
}

async function refresh(): Promise<void> {
  if (running) {
    again = true // a write landed mid-check: look once more afterwards
    return
  }
  running = true
  try {
    const s = await dashboardApi.stats(goal.value)
    stats.value = s
    celebrate(s)
  } catch {
    /* stats are non-essential: the views show what they have */
  } finally {
    running = false
    if (again) {
      again = false
      void refresh()
    }
  }
}

/** Debounced refresh, for after writes. */
function refreshSoon() {
  clearTimeout(timer)
  timer = setTimeout(() => void refresh(), SETTLE_MS)
}

function setGoal(n: number) {
  if (!Number.isInteger(n) || n < 1 || n > 500) return
  goal.value = n
  localStorage.setItem(GOAL_KEY, String(n))
  void refresh()
}

export function useLearningStats() {
  return { stats, goal, refresh, refreshSoon, setGoal }
}
