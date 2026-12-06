import { describe, expect, it } from 'vitest'
import { cleanHighlights, highlightsMarkdown, locateHighlight, newHighlightId, resolveRanges, toMarks } from '@/domain/highlights'

describe('locating highlights in the page text', () => {
  const full = 'The tide rises. The tide falls. Then the tide rises again.'

  it('finds a unique text', () => {
    expect(locateHighlight(full, { text: 'falls', before: '', after: '' })).toEqual({ start: 25, end: 30 })
    expect(locateHighlight(full, { text: 'missing', before: '', after: '' })).toBeNull()
    expect(locateHighlight(full, { text: '', before: '', after: '' })).toBeNull()
  })

  it('picks the occurrence whose surroundings match', () => {
    const second = locateHighlight(full, { text: 'The tide', before: 'rises. ', after: ' falls.' })!
    expect(full.slice(second.start - 7, second.start)).toBe('rises. ')
    const third = locateHighlight(full, { text: 'tide', before: 'Then the ', after: ' rises again' })!
    expect(third.start).toBe(full.lastIndexOf('tide'))
    const first = locateHighlight(full, { text: 'tide', before: 'The ', after: ' rises.' })!
    expect(first.start).toBe(4)
  })

  it('still finds the text after the surroundings changed', () => {
    const page = 'Intro. A new sentence about falls here.'
    expect(locateHighlight(page, { text: 'falls', before: 'tide ', after: '. Then' })).toEqual({ start: page.indexOf('falls'), end: page.indexOf('falls') + 5 })
  })

  it('resolveRanges sorts by position and drops overlaps (the earlier highlight wins)', () => {
    const list = [
      { id: 'b', text: 'tide falls', before: 'The ', after: '. Then' },
      { id: 'a', text: 'The tide rises', before: '', after: '. The' },
      { id: 'c', text: 'falls. Then', before: 'tide ', after: ' the' },
      { id: 'd', text: 'gone', before: '', after: '' },
    ]
    expect(resolveRanges(full, list).map((r) => r.id)).toEqual(['a', 'b'])
  })
})

describe('highlight values', () => {
  it('cleanHighlights keeps only well-formed entries and caps the fields', () => {
    const out = cleanHighlights([
      { id: 'a', text: 'x'.repeat(5000), before: 'y'.repeat(100), color: 'blue', note: ' n ' },
      { id: 'a', text: 'dup' }, { id: 'b', text: '  ' }, null, 'str', { id: 'c', text: 'ok', color: 'red' },
    ])
    expect(out.map((h) => h.id)).toEqual(['a', 'c'])
    expect(out[0].text).toHaveLength(2000)
    expect(out[0].before).toHaveLength(40)
    expect(out[0].note).toBe('n')
    expect(out[1].color).toBe('yellow')
    expect(cleanHighlights('nope')).toEqual([])
  })

  it('toMarks, ids and the exported text', () => {
    const list = cleanHighlights([{ id: 'a', text: 'two\nlines', color: 'pink', note: 'why' }, { id: 'b', text: 'plain' }])
    expect(toMarks(list)).toEqual([
      { id: 'a', text: 'two\nlines', before: '', after: '', color: 'pink', hasNote: true },
      { id: 'b', text: 'plain', before: '', after: '', color: 'yellow', hasNote: false },
    ])
    expect(newHighlightId(1)).not.toBe(newHighlightId(1))
    expect(highlightsMarkdown('Tides', list)).toBe('# Highlights: Tides\n\n> two lines\n\nwhy\n\n> plain\n')
  })
})

import { advance, back, currentItem, idleQueue, MAX_QUEUE_ITEMS, startQueue } from '@/domain/readQueue'

describe('read-aloud queue', () => {
  const items = [1, 2, 3].map((id) => ({ id, title: `A${id}` }))

  it('starts at the chosen article, moves on and ends', () => {
    let q = startQueue(items, 1)
    expect(currentItem(q)?.id).toBe(2)
    q = advance(q)
    expect(currentItem(q)?.id).toBe(3)
    expect(advance(q)).toBe(idleQueue)
    expect(currentItem(advance(q))).toBeNull()
  })

  it('goes back, never before the first, and ignores controls when idle', () => {
    const q = startQueue(items, 1)
    expect(currentItem(back(q))?.id).toBe(1)
    expect(currentItem(back(back(q)))?.id).toBe(1)
    expect(back(idleQueue)).toBe(idleQueue)
    expect(advance(idleQueue)).toBe(idleQueue)
  })

  it('an empty list is idle, a bad start is clamped and the list is capped', () => {
    expect(startQueue([])).toBe(idleQueue)
    expect(startQueue(items, 99).index).toBe(2)
    expect(startQueue(items, -4).index).toBe(0)
    expect(startQueue(Array.from({ length: 500 }, (_, i) => ({ id: i + 1, title: 't' }))).items).toHaveLength(MAX_QUEUE_ITEMS)
  })
})
