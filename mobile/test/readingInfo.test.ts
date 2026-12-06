import { describe, expect, it } from 'vitest'
import { defineUrl, formatExport, formatLeft, matchChapter, newPace, recordPace, swipeBrightness, timeLeftMs, translateUrl } from '../src/domain/readingInfo'

describe('time left', () => {
  it('shows nothing until there is enough data', () => {
    let p = recordPace(newPace(), 0, 0.1)
    p = recordPace(p, 20_000, 0.101)
    expect(timeLeftMs(p, 0.101)).toBeNull()
  })
  it('estimates from the pace and ignores jumps and breaks', () => {
    let p = newPace()
    let t = 0
    let f = 0.1
    p = recordPace(p, t, f)
    for (let i = 0; i < 10; i++) { t += 60_000; f += 0.001; p = recordPace(p, t, f) } // 1% in 10 min
    p = recordPace(p, t + 1000, 0.6) // jump: ignored
    p = recordPace(p, t + 3_600_000, 0.601) // break: ignored
    expect(timeLeftMs(p, 0.9)).toBeCloseTo(0.1 / (0.01 / 600_000), -3)
  })
  it('formats', () => {
    expect(formatLeft(30_000)).toBe('1 min left')
    expect(formatLeft(25 * 60_000)).toBe('25 min left')
    expect(formatLeft(80 * 60_000)).toBe('1 h 20 min left')
    expect(formatLeft(120 * 60_000)).toBe('2 h left')
  })
})

describe('chapters', () => {
  const toc = [{ label: 'Cover' }, { label: ' Chapter 1 ' }, { label: 'Chapter 2' }]
  it('matches by label', () => {
    expect(matchChapter(toc, 'chapter 1')).toBe(1)
    expect(matchChapter(toc, 'Nope')).toBe(-1)
    expect(matchChapter(toc, null)).toBe(-1)
  })
})

describe('brightness swipe', () => {
  it('up brightens, down dims, clamped', () => {
    expect(swipeBrightness(0.5, -100, 1000)).toBeGreaterThan(0.5)
    expect(swipeBrightness(0.5, 100, 1000)).toBeLessThan(0.5)
    expect(swipeBrightness(0.5, -5000, 1000)).toBe(1)
    expect(swipeBrightness(0.5, 5000, 1000)).toBe(0.02)
  })
})

describe('urls and export', () => {
  it('builds lookup urls', () => {
    expect(defineUrl('  “Serendipity,” is ')).toBe('https://www.google.com/search?q=define%20Serendipity')
    expect(defineUrl('...')).toBeNull()
    expect(translateUrl('a b&c')).toContain('text=a%20b%26c&op=translate')
  })
  it('formats highlights, notes and bookmarks', () => {
    const s = formatExport('Book', 'Me',
      [{ cfi: 'a', text: 'second', color: 'x', at: 2, note: 'hm' }, { cfi: 'b', text: 'first', color: 'x', at: 1 }],
      [{ id: '1', cfi: 'c', label: 'Ch 1', fraction: 0.25, at: 1 }])
    expect(s.indexOf('first')).toBeLessThan(s.indexOf('second'))
    expect(s).toContain('Note: hm')
    expect(s).toContain('- Ch 1 (25%)')
    expect(formatExport('B', '', [])).toContain('No highlights')
  })
})
