import { describe, expect, it } from 'vitest'
import { readingWpm, recordReading } from '../src/data/readingSpeed'
import { DEFAULT_WPM, estimateReadingTime, nextWpm } from '../src/domain/shortRead'
import { migratedDb } from './nodeDb'

describe('measured reading speed', () => {
  it('ignores implausible sessions and blends real ones in at 30%', () => {
    expect(nextWpm(null, 50, 60)).toBeNull() // too few words
    expect(nextWpm(null, 500, 10)).toBeNull() // too fast to be reading
    expect(nextWpm(null, 300, 600)).toBeNull() // 30 wpm: the phone was left open
    expect(nextWpm(null, 600, 120)).toBe(Math.round(DEFAULT_WPM * 0.7 + 300 * 0.3))
    expect(nextWpm(250, 600, 120)).toBe(Math.round(250 * 0.7 + 300 * 0.3))
  })

  it('is stored per phone and makes estimates follow your pace', async () => {
    const db = await migratedDb()
    expect(await readingWpm(db)).toBe(DEFAULT_WPM)
    expect(await recordReading(db, 600, 120)).toBe(216)
    expect(await readingWpm(db)).toBe(216)
    const words = Array(1080).fill('word').join(' ')
    expect(estimateReadingTime(words, 'MARKDOWN').minutes).toBe(6)
    expect(estimateReadingTime(words, 'MARKDOWN', 216).minutes).toBe(5)
  })
})
