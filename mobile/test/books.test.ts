import { describe, expect, it } from 'vitest'
import { formatOf } from '../src/domain/bookFormat'

describe('formatOf', () => {
  it('maps supported extensions', () => {
    expect(formatOf('a.epub')).toBe('epub')
    expect(formatOf('a.pdf')).toBe('pdf')
    expect(formatOf('a.fb2')).toBe('fb2')
    expect(formatOf('a.cbz')).toBe('cbz')
    for (const e of ['mobi', 'azw', 'azw3', 'prc']) expect(formatOf(`a.${e}`)).toBe('mobi')
  })
  it('is case-insensitive and uses the last extension', () => {
    expect(formatOf('Big Book.EPUB')).toBe('epub')
    expect(formatOf('x.tar.Pdf')).toBe('pdf')
  })
  it('returns null for unsupported or missing extensions', () => {
    expect(formatOf('a.txt')).toBeNull()
    expect(formatOf('noext')).toBeNull()
    expect(formatOf('a.constructor')).toBeNull()
  })
})
