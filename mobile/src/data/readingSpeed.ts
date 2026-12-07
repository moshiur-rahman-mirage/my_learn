import type { Db } from '@/db/types'
import { DEFAULT_WPM, nextWpm } from '@/domain/shortRead'

const KEY = 'reading_wpm'

/** Your measured reading speed in words per minute (180 until measured). Local to this phone. */
export async function readingWpm(db: Db): Promise<number> {
  const row = await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [KEY])
  const wpm = Number(row?.value)
  return Number.isFinite(wpm) && wpm > 0 ? wpm : DEFAULT_WPM
}

/** Records a note read start to finish; returns the new speed, or null if the reading didn't count. */
export async function recordReading(db: Db, words: number, seconds: number): Promise<number | null> {
  const row = await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [KEY])
  const current = row ? Number(row.value) : null
  const next = nextWpm(Number.isFinite(current) ? current : null, words, seconds)
  if (next === null) return null
  await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [KEY, String(next)])
  return next
}
