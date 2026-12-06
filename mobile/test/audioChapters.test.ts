import { describe, expect, it } from 'vitest'
import { chapterIndexAt, parseChplPayload, readMp4Chapters, type RangeReader } from '@/domain/audioChapters'
import { addAudioMark, resumePositionMs, sleepExpired, sleepRemainingMs, startSleep } from '@/domain/audio'

const enc = (s: string) => new TextEncoder().encode(s)
function box(type: string, ...payload: Uint8Array[]): Uint8Array {
  const len = payload.reduce((n, p) => n + p.length, 0)
  const out = new Uint8Array(8 + len)
  new DataView(out.buffer).setUint32(0, out.length)
  out.set(enc(type), 4)
  let at = 8
  for (const p of payload) { out.set(p, at); at += p.length }
  return out
}
function chplPayload(chapters: [number, string][], version = 1): Uint8Array {
  const parts: number[] = [version, 0, 0, 0]
  if (version) parts.push(0, 0, 0, 0)
  parts.push(chapters.length)
  for (const [ms, title] of chapters) {
    const t = BigInt(ms) * 10000n
    for (let i = 7; i >= 0; i--) parts.push(Number((t >> BigInt(i * 8)) & 0xffn))
    const name = enc(title)
    parts.push(name.length, ...name)
  }
  return Uint8Array.from(parts)
}
const concat = (...a: Uint8Array[]) => { const o = new Uint8Array(a.reduce((n, p) => n + p.length, 0)); let at = 0; for (const p of a) { o.set(p, at); at += p.length } return o }
const reader = (file: Uint8Array): RangeReader => async (off, len) => file.slice(off, off + len)

describe('audiobook chapters', () => {
  const ftyp = box('ftyp', enc('M4B \0\0\0\0M4B isom'))
  const chapters: [number, string][] = [[0, 'Intro'], [65_000, 'Chapter 1: Café'], [3_600_500, '']]

  it('reads chapters from moov/udta/chpl, after a big mdat', async () => {
    const mdat = box('mdat', new Uint8Array(5000))
    const file = concat(ftyp, mdat, box('moov', box('mvhd', new Uint8Array(100)), box('udta', box('chpl', chplPayload(chapters)))))
    const got = await readMp4Chapters(reader(file), file.length)
    expect(got).toEqual([{ startMs: 0, title: 'Intro' }, { startMs: 65000, title: 'Chapter 1: Café' }, { startMs: 3_600_500, title: 'Chapter 3' }])
  })
  it('handles version 0 and a missing chapter box', async () => {
    expect(parseChplPayload(chplPayload([[1000, 'A']], 0))).toEqual([{ startMs: 1000, title: 'A' }])
    const file = concat(ftyp, box('moov', box('udta', box('meta', new Uint8Array(20)))))
    expect(await readMp4Chapters(reader(file), file.length)).toEqual([])
  })
  it('returns nothing for non-MP4 or damaged files and never throws', async () => {
    const mp3 = enc('ID3\u0004\0\0\0\0\0\0 not an mp4 at all')
    expect(await readMp4Chapters(reader(mp3), mp3.length)).toEqual([])
    const cut = concat(ftyp, box('moov', box('udta', box('chpl', chplPayload(chapters))))).slice(0, 60)
    expect(await readMp4Chapters(reader(cut), cut.length)).toEqual([])
    expect(await readMp4Chapters(async () => { throw new Error('io') }, 100)).toEqual([])
  })
  it('finds the current chapter', () => {
    const list = parseChplPayload(chplPayload(chapters))
    expect(chapterIndexAt(list, 0)).toBe(0)
    expect(chapterIndexAt(list, 64_900)).toBe(1) // within the 250 ms tolerance of the boundary
    expect(chapterIndexAt(list, 4_000_000)).toBe(2)
    expect(chapterIndexAt([], 5)).toBe(-1)
  })
})

describe('audiobook playback rules', () => {
  it('a timer expires only after its end; the end-of-file timer never expires by clock', () => {
    const t = startSleep(15, 1000)
    expect(sleepExpired(t, 1000 + 15 * 60_000 - 1)).toBe(false)
    expect(sleepExpired(t, 1000 + 15 * 60_000)).toBe(true)
    expect(sleepExpired(startSleep('eof', 0), 1e12)).toBe(false)
    expect(sleepRemainingMs(startSleep('eof', 0), 0, 50_000, 110_000, 2)).toBe(30_000)
    expect(startSleep(null, 0)).toBeNull()
  })
  it('resume rewinds but never drifts below zero or repeats at the end', () => {
    expect(resumePositionMs(4000, 100_000)).toBe(0)
    expect(resumePositionMs(99_000, 100_000)).toBe(0)
  })
  it('a bookmark within a second of another updates it instead of duplicating', () => {
    const one = addAudioMark([], 10_000, 'a', 1)
    expect(addAudioMark(one, 10_400, 'b', 2)).toHaveLength(1)
    expect(addAudioMark(one, 10_400, 'b', 2)[0].note).toBe('b')
    expect(addAudioMark(one, 12_000, '', 3)).toHaveLength(2)
  })
})
