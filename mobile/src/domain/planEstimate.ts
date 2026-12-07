export interface PlanEstimate {
  /** reading time of every note in the plan, minutes */
  totalMinutes: number
  /** reading time of the notes of topics not yet completed, minutes */
  leftMinutes: number
  /** how many topics have a note (only those can be estimated) */
  notes: number
  notesLeft: number
}

export const EMPTY_ESTIMATE: PlanEstimate = { totalMinutes: 0, leftMinutes: 0, notes: 0, notesLeft: 0 }

/** Adds up per-note estimates. A completed topic counts toward the total but no longer toward what is left. */
export function summarizeEstimate(rows: { completed: boolean; minutes: number }[]): PlanEstimate {
  const out = { ...EMPTY_ESTIMATE }
  for (const r of rows) {
    if (r.minutes <= 0) continue
    out.notes++
    out.totalMinutes += r.minutes
    if (!r.completed) { out.notesLeft++; out.leftMinutes += r.minutes }
  }
  return out
}

/** "40 min", "3 h 20 min", "12 h"; two days or more as "2 d 4 h". Rounded, never "0 min" for something left. */
export function formatDuration(minutes: number): string {
  const m = Math.max(0, Math.round(minutes))
  if (m < 60) return `${Math.max(m, 1)} min`
  const h = Math.floor(m / 60)
  const rest = m % 60
  if (h >= 48) {
    const d = Math.floor(h / 24)
    const hh = h % 24
    return hh ? `${d} d ${hh} h` : `${d} d`
  }
  // past ten hours the minutes are noise
  return h >= 10 || rest === 0 ? `${h} h` : `${h} h ${rest} min`
}
