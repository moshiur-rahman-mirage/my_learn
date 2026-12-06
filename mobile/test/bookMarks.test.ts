import { describe, expect, it } from 'vitest'
import { addHighlight, cleanBookmarks, cleanHighlights, findBookmark, removeBookmark, removeHighlight, toggleBookmark } from '../src/domain/bookMarks'

describe('bookmarks', () => {
  it('toggles on and off at the same spot', () => {
    const a = toggleBookmark([], 'epubcfi(/6/4)', 'Ch 1', 0.1, 1)
    expect(a).toHaveLength(1)
    expect(findBookmark(a, 'epubcfi(/6/4)')).toBeTruthy()
    expect(toggleBookmark(a, 'epubcfi(/6/4)', 'Ch 1', 0.1, 2)).toEqual([])
  })
  it('treats any offset on the same PDF page as the same bookmark', () => {
    const a = toggleBookmark([], 'pdf:3:0.2', 'p3', 0.3, 1)
    expect(findBookmark(a, 'pdf:3:0.7')).toBeTruthy()
    expect(findBookmark(a, 'pdf:4:0.2')).toBeUndefined()
  })
  it('sorts by position and removes by id', () => {
    let l = toggleBookmark([], 'b', 'B', 0.5, 1)
    l = toggleBookmark(l, 'a', 'A', 0.1, 2)
    expect(l.map((x) => x.cfi)).toEqual(['a', 'b'])
    expect(removeBookmark(l, l[0].id).map((x) => x.cfi)).toEqual(['b'])
  })
  it('cleans old or junk records', () => {
    expect(cleanBookmarks(undefined)).toEqual([])
    expect(cleanBookmarks([null, { id: 'x' }, { id: 'x', cfi: 'c' }])).toEqual([{ id: 'x', cfi: 'c', label: '', fraction: 0, at: 0 }])
    expect(cleanHighlights('no')).toEqual([])
  })
})

describe('highlights', () => {
  it('replaces by cfi and removes', () => {
    let l = addHighlight([], { cfi: 'c', text: 't', color: 'red', at: 1 })
    l = addHighlight(l, { cfi: 'c', text: 't', color: 'blue', at: 2 })
    expect(l).toHaveLength(1)
    expect(l[0].color).toBe('blue')
    expect(removeHighlight(l, 'c')).toEqual([])
  })
})
