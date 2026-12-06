import { describe, expect, it } from 'vitest'
import { columnBounds, detectContentBox, extractTitle, medianCrop, smartZoom, type TextBox } from '../src/domain/pdfLayout'
import { continueBook, duplicateIds, filterSortBooks, isFinished, type ListBook } from '../src/domain/libraryList'
import { addMs, dayKey, minutesOn, parseMinutes, touch, MAX_GAP_MS } from '../src/domain/readingTime'
import { parseLibrary } from '../src/domain/bookSafety'

const t = (str: string, y: number, h: number, x = 50, w = 100): TextBox => ({ str, x, y, w, h })

describe('extractTitle', () => {
  it('joins consecutive items of the largest size in the top half', () => {
    const items = [t('Journal 2020', 20, 9), t('The Great', 100, 28), t('Gatsby', 130, 28), t('by someone', 160, 12), t('body', 500, 40)]
    expect(extractTitle(items, 800)).toBe('The Great Gatsby')
  })
  it('ignores bigger text in the bottom half, empty and numeric results', () => {
    expect(extractTitle([t('small', 50, 10), t('HUGE', 700, 50)], 800)).toBe('small')
    expect(extractTitle([t('12', 50, 30)], 800)).toBe('')
    expect(extractTitle([], 800)).toBe('')
  })
  it('trims to 120 characters', () => {
    expect(extractTitle([t('x'.repeat(300), 50, 20)], 800).length).toBe(120)
  })
})

describe('detectContentBox / medianCrop', () => {
  const img = (w: number, h: number, rect: [number, number, number, number]) => {
    const px = new Uint8ClampedArray(w * h * 4).fill(255)
    for (let y = rect[1]; y < rect[3]; y++) for (let x = rect[0]; x < rect[2]; x++) { const i = (y * w + x) * 4; px[i] = px[i + 1] = px[i + 2] = 0 }
    return px
  }
  it('finds the dark block as fractions of the image', () => {
    const b = detectContentBox(img(100, 200, [10, 20, 90, 180]), 100, 200)!
    expect(b.l).toBeCloseTo(0.1); expect(b.t).toBeCloseTo(0.1)
    expect(b.r).toBeCloseTo(0.1); expect(b.b).toBeCloseTo(0.1)
  })
  it('is null for a blank page and ignores a single speck', () => {
    expect(detectContentBox(img(50, 50, [0, 0, 0, 0]), 50, 50)).toBeNull()
    expect(detectContentBox(img(50, 50, [5, 5, 6, 6]), 50, 50)).toBeNull()
  })
  it('takes the median across pages and skips tiny crops', () => {
    const boxes = [{ l: 0.1, t: 0.1, r: 0.1, b: 0.1 }, { l: 0.12, t: 0.08, r: 0.1, b: 0.1 }, { l: 0, t: 0, r: 0, b: 0 }, null]
    const c = medianCrop(boxes, 0)!
    expect(c.l).toBeCloseTo(0.1); expect(c.t).toBeCloseTo(0.08)
    expect(medianCrop([{ l: 0.005, t: 0.005, r: 0.005, b: 0.005 }])).toBeNull()
    expect(medianCrop([null])).toBeNull()
  })
})

describe('columnBounds / smartZoom', () => {
  const two = [t('left a', 100, 10, 40, 220), t('left b', 120, 10, 45, 215), t('right a', 100, 10, 340, 220), t('right b', 120, 10, 345, 215)]
  it('finds the column under the tap', () => {
    expect(columnBounds(two, 100, 110, 600, 800)).toEqual({ left: 40, right: 260 })
    expect(columnBounds(two, 400, 110, 600, 800)).toEqual({ left: 340, right: 560 })
    expect(columnBounds([], 1, 1, 600, 800)).toBeNull()
  })
  it('zooms to fill the width, with a fallback', () => {
    expect(smartZoom(0.4, 5)).toBeCloseTo(2.4)
    expect(smartZoom(0.9, 5)).toBe(2.2)
    expect(smartZoom(null, 5)).toBe(2.2)
    expect(smartZoom(0.05, 5)).toBe(5)
  })
})

const book = (o: Partial<ListBook> & { id: string }): ListBook => ({ title: o.id, author: '', fileName: `${o.id}.epub`, format: 'epub', addedAt: 1, openedAt: 0, fraction: 0, ...o })
describe('library list', () => {
  const bs = [book({ id: 'a', title: 'Zebra', openedAt: 5, fraction: 0.2 }), book({ id: 'b', title: 'apple', format: 'pdf', openedAt: 9, fraction: 0.9, author: 'Ann' }), book({ id: 'c', title: 'Mango', format: 'fb2', addedAt: 7 })]
  it('filters by format and query, sorts', () => {
    expect(filterSortBooks(bs, { format: 'all', query: '', sort: 'recent' }).map((b) => b.id)).toEqual(['b', 'a', 'c'])
    expect(filterSortBooks(bs, { format: 'all', query: '', sort: 'title' }).map((b) => b.id)).toEqual(['b', 'c', 'a'])
    expect(filterSortBooks(bs, { format: 'all', query: '', sort: 'progress' }).map((b) => b.id)).toEqual(['b', 'a', 'c'])
    expect(filterSortBooks(bs, { format: 'other', query: '', sort: 'recent' }).map((b) => b.id)).toEqual(['c'])
    expect(filterSortBooks(bs, { format: 'all', query: 'ann', sort: 'recent' }).map((b) => b.id)).toEqual(['b'])
  })
  it('flags duplicates and picks the continue book', () => {
    const d = [book({ id: 'x', title: 'Dune ', author: 'Frank' }), book({ id: 'y', title: 'dune', author: 'frank' }), book({ id: 'z', title: 'Dune', author: 'Other' })]
    expect([...duplicateIds(d)].sort()).toEqual(['x', 'y'])
    expect(continueBook(bs)?.id).toBe('b')
    expect(continueBook([book({ id: 'f', openedAt: 3, finishedAt: 4, fraction: 1 }), book({ id: 'n' })])).toBeNull()
    expect(isFinished({ fraction: 0, finishedAt: 1 })).toBe(true)
  })
  it('parseLibrary keeps a valid finishedAt and drops junk', () => {
    const [a, b] = parseLibrary<ListBook>(JSON.stringify({ books: [{ id: 'a', format: 'pdf', finishedAt: 123 }, { id: 'b', format: 'pdf', finishedAt: 'x' }] }))
    expect(a.finishedAt).toBe(123)
    expect(b.finishedAt).toBeUndefined()
  })
})

describe('reading time', () => {
  it('credits gaps up to 2 minutes only', () => {
    const s = { last: null as number | null }
    expect(touch(s, 1000)).toBe(0)
    expect(touch(s, 31000)).toBe(30000)
    expect(touch(s, 31000 + MAX_GAP_MS + 1)).toBe(0)
    expect(touch(s, 31000 + MAX_GAP_MS + 1 + MAX_GAP_MS)).toBe(MAX_GAP_MS)
  })
  it('accumulates per day and splits at midnight', () => {
    const from = new Date(2026, 0, 1, 23, 59, 0).getTime()
    const m = addMs(addMs({}, 'b1', from, 120000), 'b1', from, 60000)
    expect(m.b1['2026-01-01']).toBe(120000)
    expect(m.b1['2026-01-02']).toBe(60000)
    expect(minutesOn(m, '2026-01-01')).toBe(2)
    expect(dayKey(from)).toBe('2026-01-01')
  })
  it('parses tolerantly', () => {
    expect(parseMinutes('nope')).toEqual({})
    expect(parseMinutes(JSON.stringify({ days: { a1: { '2026-01-01': 5000, bad: 1, '2026-01-02': -1 }, '../x': {} } }))).toEqual({ a1: { '2026-01-01': 5000 } })
  })
})
