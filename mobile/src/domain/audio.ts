/** Pure logic for audiobooks: time text, resume position, sleep timer, bookmarks, record normalizers. */

export const SKIP_BACK_MS = 15_000
export const SKIP_FORWARD_MS = 30_000
export const RESUME_REWIND_MS = 5_000
export const SAVE_EVERY_MS = 5_000
export const SPEEDS = [0.75, 1, 1.25, 1.5, 1.75, 2] as const
export const MAX_AUDIO_MARKS = 500

const clamp = (v: number, lo: number, hi: number) => Math.min(hi, Math.max(lo, v))
const num = (v: unknown, d = 0) => (typeof v === 'number' && Number.isFinite(v) ? v : d)

// ---------- time text ----------

/** 3725000 -> "1:02:05"; 65000 -> "1:05". */
export function formatClock(ms: number): string {
  const total = Math.max(0, Math.floor((Number.isFinite(ms) ? ms : 0) / 1000))
  const h = Math.floor(total / 3600), m = Math.floor((total % 3600) / 60), s = total % 60
  const ss = String(s).padStart(2, '0')
  return h > 0 ? `${h}:${String(m).padStart(2, '0')}:${ss}` : `${m}:${ss}`
}

/** "2h 5m left", "12m left"; minutes round up so the last seconds read "1m left". */
export function formatLeft(ms: number): string {
  if (!(ms > 0)) return 'Finished'
  const mins = Math.ceil(ms / 60_000)
  const h = Math.floor(mins / 60), m = mins % 60
  return h > 0 ? `${h}h ${m}m left` : `${m}m left`
}

/** Spoken form for screen readers: "2 hours 5 minutes". */
export function spokenDuration(ms: number): string {
  const total = Math.max(0, Math.floor(ms / 1000))
  const h = Math.floor(total / 3600), m = Math.floor((total % 3600) / 60), s = total % 60
  const parts = [h && `${h} ${h === 1 ? 'hour' : 'hours'}`, m && `${m} ${m === 1 ? 'minute' : 'minutes'}`, (!h && !m || (!h && s)) && `${s} ${s === 1 ? 'second' : 'seconds'}`]
  return parts.filter(Boolean).join(' ')
}

export const formatSpeed = (s: number) => `${Number(s.toFixed(2))}x`

/** Title from a file name: no extension, underscores to spaces, collapsed spaces. */
export function cleanAudioTitle(fileName: string): string {
  const t = fileName.replace(/\.[a-z0-9]{1,5}$/i, '').replace(/_+/g, ' ').replace(/\s+/g, ' ').trim()
  return t || 'Audiobook'
}

// ---------- position ----------

export const fractionOf = (positionMs: number, durationMs: number) =>
  durationMs > 0 ? clamp(positionMs / durationMs, 0, 1) : 0

/** Where to start when reopening: 5 s before the saved spot; from the start when finished or at the very end. */
export function resumePositionMs(positionMs: number, durationMs: number, finished = false, rewindMs = RESUME_REWIND_MS): number {
  if (finished || !(positionMs > 0)) return 0
  if (durationMs > 0 && positionMs >= durationMs - 2000) return 0
  return Math.max(0, positionMs - rewindMs)
}

export const shouldSavePosition = (lastSaveAt: number, now: number, everyMs = SAVE_EVERY_MS) => now - lastSaveAt >= everyMs

/** New position after skipping by `deltaMs` (negative = back), kept inside the file. */
export function skipPosition(positionMs: number, deltaMs: number, durationMs: number): number {
  const max = durationMs > 0 ? durationMs : Number.MAX_SAFE_INTEGER
  return clamp(positionMs + deltaMs, 0, max)
}

/** A touch/drag x on a bar of `width` px -> 0..1. */
export const fractionFromX = (x: number, width: number) => (width > 0 ? clamp(x / width, 0, 1) : 0)

// ---------- speed ----------

export function normalizeSpeed(v: unknown, fallback = 1): number {
  return typeof v === 'number' && Number.isFinite(v) && v > 0 ? clamp(Math.round(v * 100) / 100, 0.5, 3) : fallback
}
/** A book's own speed, else the last global one, else 1. */
export const speedFor = (bookSpeed: unknown, globalSpeed: unknown) => normalizeSpeed(bookSpeed, normalizeSpeed(globalSpeed, 1))

// ---------- sleep timer ----------

export type SleepOption = 15 | 30 | 60 | 'eof' | null
export type SleepTimer = { kind: 'timer'; endsAt: number } | { kind: 'eof' } | null

export function startSleep(opt: SleepOption, now: number): SleepTimer {
  if (opt === null) return null
  return opt === 'eof' ? { kind: 'eof' } : { kind: 'timer', endsAt: now + opt * 60_000 }
}

/** Time left on the timer in real milliseconds (end of file: what remains divided by the speed). Null = no timer. */
export function sleepRemainingMs(t: SleepTimer, now: number, positionMs: number, durationMs: number, speed = 1): number | null {
  if (!t) return null
  if (t.kind === 'timer') return Math.max(0, t.endsAt - now)
  return Math.max(0, (durationMs - positionMs) / (speed > 0 ? speed : 1))
}

export const sleepExpired = (t: SleepTimer, now: number) => !!t && t.kind === 'timer' && now >= t.endsAt

export function sleepLabel(t: SleepTimer, remainingMs: number | null): string {
  if (!t) return 'Sleep timer off'
  if (t.kind === 'eof') return 'Stops at end of file'
  return `Stops in ${formatClock(remainingMs ?? 0)}`
}

// ---------- bookmarks ----------

export interface AudioBookmark { id: string; positionMs: number; note: string; at: number }

/** Adds a bookmark at `positionMs`; one within 1 s of an existing mark is merged (the note is updated if given). */
export function addAudioMark(list: AudioBookmark[], positionMs: number, note: string, at: number): AudioBookmark[] {
  const pos = Math.max(0, Math.round(positionMs))
  const clean = note.trim().slice(0, 500)
  const near = list.find((m) => Math.abs(m.positionMs - pos) < 1000)
  if (near) return clean ? list.map((m) => (m === near ? { ...m, note: clean } : m)) : list
  if (list.length >= MAX_AUDIO_MARKS) return list
  const id = `${at.toString(36)}${Math.random().toString(36).slice(2, 6)}`
  return [...list, { id, positionMs: pos, note: clean, at }].sort((a, b) => a.positionMs - b.positionMs)
}

export const removeAudioMark = (list: AudioBookmark[], id: string): AudioBookmark[] => list.filter((m) => m.id !== id)

export function cleanAudioMarks(raw: unknown): AudioBookmark[] {
  if (!Array.isArray(raw)) return []
  const out: AudioBookmark[] = []
  const seen = new Set<string>()
  for (const m of raw) {
    if (!m || typeof m !== 'object') continue
    const r = m as Record<string, unknown>
    if (typeof r.id !== 'string' || !r.id || seen.has(r.id)) continue
    seen.add(r.id)
    out.push({ id: r.id, positionMs: Math.max(0, num(r.positionMs)), note: typeof r.note === 'string' ? r.note.slice(0, 500) : '', at: num(r.at) })
    if (out.length >= MAX_AUDIO_MARKS) break
  }
  return out.sort((a, b) => a.positionMs - b.positionMs)
}

// ---------- record normalizer ----------

export interface AudioFields {
  durationMs: number
  positionMs: number
  /** this book's last speed; 0 = none chosen yet (the global speed applies) */
  speed: number
  audioMarks: AudioBookmark[]
  lastListenedAt: number
}

/** Coerces the audio part of a library record (old or damaged records yield zeros/empties). */
export function normalizeAudioFields(r: Record<string, unknown>): AudioFields {
  const durationMs = Math.max(0, Math.round(num(r.durationMs)))
  let positionMs = Math.max(0, Math.round(num(r.positionMs)))
  if (durationMs > 0) positionMs = Math.min(positionMs, durationMs)
  return {
    durationMs, positionMs,
    speed: typeof r.speed === 'number' && r.speed > 0 ? normalizeSpeed(r.speed, 0) : 0,
    audioMarks: cleanAudioMarks(r.audioMarks),
    lastListenedAt: Math.max(0, num(r.lastListenedAt)),
  }
}
