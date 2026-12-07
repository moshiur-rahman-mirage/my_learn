import { useEffect } from 'react'
import { AppState } from 'react-native'
import { Directory, File, Paths } from 'expo-file-system'
import { create } from 'zustand'
import { useLibrary } from '@/data/books'
import { addMs, dayKey, minutesOn, parseMinutes, touch, type Minutes, type Session } from '@/domain/readingTime'

/**
 * Minutes read per book per day, kept in books/reading-time.json (phone-only; not in the plan database or sync).
 * Time counts while the reader is open, the app is in the foreground and the page keeps moving
 * (a gap of more than 2 minutes between page changes is not counted).
 */
export const useReadingTime = create<{ days: Minutes; loaded: boolean }>(() => ({ days: {}, loaded: false }))
const file = () => new File(Paths.document, 'books', 'reading-time.json')

export async function loadReadingTime(): Promise<void> {
  if (useReadingTime.getState().loaded) return
  let days: Minutes = {}
  try {
    const f = file()
    if (f.exists) days = parseMinutes(await f.text())
  } catch { /* start empty */ }
  useReadingTime.setState((s) => ({ days: merge(days, s.days), loaded: true }))
}

const merge = (a: Minutes, b: Minutes): Minutes => {
  const out: Minutes = { ...a }
  for (const [id, d] of Object.entries(b)) out[id] = { ...(out[id] ?? {}), ...d }
  return out
}

function save(): void {
  try {
    new Directory(Paths.document, 'books').create({ intermediates: true, idempotent: true })
    const f = file()
    if (!f.exists) f.create({ intermediates: true })
    void f.write(JSON.stringify({ version: 1, days: useReadingTime.getState().days })).catch(() => undefined)
  } catch { /* losing a few minutes is fine */ }
}

let saveTimer: ReturnType<typeof setTimeout> | null = null
/** Credits `ms` of listening (starting at `from`) to a book, e.g. an audiobook; saved a few seconds later. */
export function creditMs(bookId: string, from: number, ms: number): void {
  if (!(ms > 0)) return
  useReadingTime.setState((s) => ({ days: addMs(s.days, bookId, from, ms) }))
  if (saveTimer) return
  saveTimer = setTimeout(() => { saveTimer = null; save() }, 15000)
}

/** Minutes read today (all books, or one). */
export const useMinutesToday = (bookId?: string) => useReadingTime((s) => minutesOn(s.days, dayKey(Date.now()), bookId))

/** Call once in the reader screen: counts reading time for `bookId` while it is open and active. */
export function useReadingTimer(bookId: string | undefined): void {
  useEffect(() => {
    if (!bookId) return
    void loadReadingTime()
    const session: Session = { last: Date.now() }
    let active = AppState.currentState === 'active'
    let dirty = false
    const credit = (now: number) => {
      const prev = session.last
      const ms = touch(session, now)
      if (active && ms > 0 && prev != null) {
        useReadingTime.setState((s) => ({ days: addMs(s.days, bookId, prev, ms) }))
        dirty = true
      }
    }
    const flush = () => { if (dirty) { dirty = false; save() } }
    const book = (id: string) => useLibrary.getState().books.find((b) => b.id === id)
    let pos = book(bookId)?.cfi ?? null
    const unsub = useLibrary.subscribe((s) => {
      const cfi = s.books.find((b) => b.id === bookId)?.cfi ?? null
      if (cfi !== pos) { pos = cfi; credit(Date.now()) }
    })
    const sub = AppState.addEventListener('change', (st) => {
      credit(Date.now())
      active = st === 'active'
      session.last = Date.now() // the time in the background never counts
      if (!active) flush()
    })
    const timer = setInterval(flush, 30000)
    return () => {
      credit(Date.now())
      flush()
      clearInterval(timer)
      unsub()
      sub.remove()
    }
  }, [bookId])
}
