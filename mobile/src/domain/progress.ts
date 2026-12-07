import type { Progress } from './types'

/** Leaf-based progress (backend progress/Progress). Never stored, always computed on read. */
export const NO_PROGRESS: Progress = Object.freeze({ completed: 0, total: 0, percent: null }) as Progress

export function progressOf(completed: number, total: number): Progress {
  if (total === 0) return NO_PROGRESS
  // one decimal place; Java's Math.round and JS's agree for non-negative numbers
  return { completed, total, percent: Math.round((completed * 1000) / total) / 10 }
}

export function plus(a: Progress, b: Progress): Progress {
  return progressOf(a.completed + b.completed, a.total + b.total)
}

export function remaining(p: Progress): number {
  return p.total - p.completed
}

/** Whole percent for lists and summaries ("67%"); a tenth of a percent means nothing at a glance. */
export function percentShort(p: Progress): string {
  if (p.percent === null) return 'N/A'
  // never round a started plan down to 0% or an unfinished one up to 100%
  const r = p.percent > 0 && p.percent < 1 ? 1 : p.percent > 99 && p.percent < 100 ? 99 : Math.round(p.percent)
  return `${r}%`
}

/** "66.7%", or "N/A" for a subtree without checkable topics (frontend lib/format percentLabel). */
export function percentLabel(p: Progress): string {
  return p.percent === null ? 'N/A' : `${p.percent}%`
}
