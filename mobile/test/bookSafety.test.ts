import { describe, expect, it } from 'vitest'
import { clampChunk, coverBase64, MAX_CHUNK_BYTES, parseLibrary, sanitizeFileName } from '../src/domain/bookSafety'

describe('clampChunk', () => {
  it('clamps to file end and max chunk', () => {
    expect(clampChunk(0, 10, 100)).toEqual({ offset: 0, length: 10 })
    expect(clampChunk(90, 50, 100)).toEqual({ offset: 90, length: 10 })
    expect(clampChunk(0, 1e9, 1e9)?.length).toBe(MAX_CHUNK_BYTES)
  })
  it('rejects bad input', () => {
    for (const [o, l] of [[-1, 5], [100, 5], [0, 0], [0, -3], [1.5, 2], [0, NaN], ['0', 5], [0, Infinity]] as const)
      expect(clampChunk(o, l, 100)).toBeNull()
    expect(clampChunk(0, 5, 0)).toBeNull()
  })
})
describe('sanitizeFileName', () => {
  it('removes paths and control chars', () => {
    expect(sanitizeFileName('../../etc/passwd.epub')).toBe('passwd.epub')
    expect(sanitizeFileName('C:' + String.fromCharCode(92) + 'x' + String.fromCharCode(92) + 'a<b>.pdf')).toBe('ab.pdf')
    expect(sanitizeFileName('..')).toBe('book')
    expect(sanitizeFileName(undefined)).toBe('book')
  })
  it('bounds length, keeping the extension', () => {
    const n = sanitizeFileName('a'.repeat(500) + '.epub')
    expect(n.length).toBe(120)
    expect(n.endsWith('.epub')).toBe(true)
  })
})
describe('coverBase64', () => {
  it('accepts images only', () => {
    expect(coverBase64('data:image/jpeg;base64,AAAA')).toBe('AAAA')
    expect(coverBase64('data:text/html;base64,AAAA')).toBeNull()
    expect(coverBase64('data:image/svg+xml;base64,AAAA')).toBeNull()
    expect(coverBase64('data:image/jpeg;base64,AA"><script>')).toBeNull()
    expect(coverBase64(5)).toBeNull()
  })
})
describe('parseLibrary', () => {
  const good = { id: 'abc1', title: 'T', author: 'A', format: 'epub', fileName: 'a.epub', size: 5, addedAt: 1, openedAt: 0, fraction: 0.5, cfi: null, hasCover: false }
  it('survives corruption', () => {
    expect(parseLibrary('not json')).toEqual([])
    expect(parseLibrary('null')).toEqual([])
    expect(parseLibrary('{"books":5}')).toEqual([])
  })
  it('drops bad entries, dedupes, coerces fields', () => {
    const out = parseLibrary<{ id: string; fraction: number }>(JSON.stringify({ books: [good, good, null, { ...good, id: '../x' }, { ...good, id: 'z', format: 'exe' }, { ...good, id: 'q', fraction: 9 }] }))
    expect(out.map((b) => b.id)).toEqual(['abc1', 'q'])
    expect(out[1].fraction).toBe(1)
  })
})
