import { describe, expect, it } from 'vitest'
import { AUDIO_EXTENSIONS, formatOf, isAudioFile } from '../src/domain/bookFormat'
import { maxBytesFor, MAX_AUDIO_BYTES, MAX_BOOK_BYTES, parseLibrary, sanitizeFileName } from '../src/domain/bookSafety'
import { duplicateIds, filterSortBooks, matchesFormat, continueBook } from '../src/domain/libraryList'
import {
  addAudioMark, cleanAudioMarks, cleanAudioTitle, formatClock, formatLeft, fractionFromX, fractionOf, normalizeAudioFields, normalizeSpeed,
  removeAudioMark, resumePositionMs, shouldSavePosition, skipPosition, sleepExpired, sleepRemainingMs, speedFor, startSleep, sleepLabel, spokenDuration,
} from '../src/domain/audio'

describe('audio format detection', () => {
  it('recognises every audio extension, any case', () => {
    for (const e of AUDIO_EXTENSIONS) expect(formatOf(`x.${e}`)).toBe('audio')
    expect(formatOf('Book.M4B')).toBe('audio')
    expect(isAudioFile('a.mp3')).toBe(true)
    expect(isAudioFile('a.epub')).toBe(false)
    expect(formatOf('a.txt')).toBeNull()
  })
  it('audio is its own filter and not "other"', () => {
    expect(matchesFormat('audio', 'audio')).toBe(true)
    expect(matchesFormat('audio', 'other')).toBe(false)
    expect(matchesFormat('fb2', 'other')).toBe(true)
    expect(matchesFormat('audio', 'epub')).toBe(false)
  })
  it('has a bigger size cap for audio', () => {
    expect(maxBytesFor('audio')).toBe(MAX_AUDIO_BYTES)
    expect(maxBytesFor('epub')).toBe(MAX_BOOK_BYTES)
    expect(MAX_AUDIO_BYTES).toBeGreaterThanOrEqual(2 * 1024 ** 3)
  })
  it('sanitises audio file names', () => {
    expect(sanitizeFileName('../../evil/My:Book?.m4b')).toBe('MyBook.m4b')
  })
})

describe('library parse with audio', () => {
  const rec = (o: object) => ({ id: 'a1', title: 't', author: '', format: 'audio', fileName: 'b.m4b', size: 5, addedAt: 1, openedAt: 0, fraction: 0, cfi: null, hasCover: false, ...o })
  it('keeps audio fields and clamps them', () => {
    const [b] = parseLibrary<{ id: string; [k: string]: unknown }>(JSON.stringify({ books: [rec({ durationMs: 1000.4, positionMs: 5000, speed: 1.5, lastListenedAt: 9, audioMarks: [{ id: 'm', positionMs: 10, note: 'x', at: 1 }, { nope: 1 }] })] }))
    expect(b.durationMs).toBe(1000)
    expect(b.positionMs).toBe(1000)
    expect(b.speed).toBe(1.5)
    expect(b.lastListenedAt).toBe(9)
    expect(b.audioMarks).toEqual([{ id: 'm', positionMs: 10, note: 'x', at: 1 }])
  })
  it('tolerates audio records with junk fields', () => {
    const [b] = parseLibrary<{ id: string; [k: string]: unknown }>(JSON.stringify({ books: [rec({ durationMs: 'x', positionMs: -5, speed: -1, audioMarks: 'no' })] }))
    expect(b).toMatchObject({ durationMs: 0, positionMs: 0, speed: 0, audioMarks: [], lastListenedAt: 0 })
  })
  it('old e-book records still load and get no audio fields', () => {
    const [b] = parseLibrary<{ id: string; [k: string]: unknown }>(JSON.stringify({ books: [{ id: 'e1', format: 'epub', fileName: 'a.epub' }] }))
    expect(b.format).toBe('epub')
    expect('durationMs' in b).toBe(false)
  })
  it('drops unknown formats', () => {
    expect(parseLibrary(JSON.stringify({ books: [rec({ format: 'video' })] }))).toEqual([])
  })
})

describe('library list with audio', () => {
  const mk = (id: string, o: object = {}) => ({ id, title: id, author: '', fileName: id, format: 'audio', addedAt: 1, openedAt: 0, fraction: 0, ...o })
  it('filters by audio and continues with the latest unfinished item, audio included', () => {
    const list = [mk('a', { openedAt: 5 }), mk('b', { format: 'epub', openedAt: 9, finishedAt: 1 }), mk('c', { format: 'epub', openedAt: 3 })]
    expect(filterSortBooks(list, { format: 'audio', query: '', sort: 'recent' }).map((b) => b.id)).toEqual(['a'])
    expect(continueBook(list)?.id).toBe('a')
  })
  it('duplicates still work for audio', () => {
    expect([...duplicateIds([mk('x', { title: 'Same' }), mk('y', { title: 'same' })])].sort()).toEqual(['x', 'y'])
  })
})

describe('position save / resume', () => {
  it('rewinds 5 s on resume', () => expect(resumePositionMs(60_000, 600_000)).toBe(55_000))
  it('never goes below 0', () => expect(resumePositionMs(3000, 600_000)).toBe(0))
  it('restarts a finished book or one at the very end', () => {
    expect(resumePositionMs(60_000, 600_000, true)).toBe(0)
    expect(resumePositionMs(599_000, 600_000)).toBe(0)
    expect(resumePositionMs(0, 600_000)).toBe(0)
  })
  it('works while the duration is unknown', () => expect(resumePositionMs(60_000, 0)).toBe(55_000))
  it('saves every 5 seconds', () => {
    expect(shouldSavePosition(1000, 5999)).toBe(false)
    expect(shouldSavePosition(1000, 6000)).toBe(true)
  })
  it('skips within the file', () => {
    expect(skipPosition(10_000, -15_000, 100_000)).toBe(0)
    expect(skipPosition(95_000, 30_000, 100_000)).toBe(100_000)
    expect(skipPosition(50_000, 30_000, 100_000)).toBe(80_000)
  })
  it('maps bar x to a fraction', () => {
    expect(fractionFromX(50, 200)).toBe(0.25)
    expect(fractionFromX(-5, 200)).toBe(0)
    expect(fractionFromX(999, 200)).toBe(1)
    expect(fractionFromX(1, 0)).toBe(0)
    expect(fractionOf(50, 0)).toBe(0)
    expect(fractionOf(150, 100)).toBe(1)
  })
})

describe('speed', () => {
  it('uses the book speed, then the global one, then 1', () => {
    expect(speedFor(1.5, 2)).toBe(1.5)
    expect(speedFor(0, 1.25)).toBe(1.25)
    expect(speedFor(undefined, undefined)).toBe(1)
  })
  it('clamps silly values', () => {
    expect(normalizeSpeed(10)).toBe(3)
    expect(normalizeSpeed(0.1)).toBe(0.5)
    expect(normalizeSpeed('x', 1)).toBe(1)
    expect(normalizeAudioFields({ speed: 0 }).speed).toBe(0)
  })
})

describe('sleep timer', () => {
  it('counts down in real time', () => {
    const t = startSleep(15, 1000)
    expect(t).toEqual({ kind: 'timer', endsAt: 1000 + 15 * 60_000 })
    expect(sleepRemainingMs(t, 1000 + 60_000, 0, 0)).toBe(14 * 60_000)
    expect(sleepExpired(t, 1000 + 15 * 60_000 - 1)).toBe(false)
    expect(sleepExpired(t, 1000 + 15 * 60_000)).toBe(true)
    expect(sleepRemainingMs(t, 10 ** 9, 0, 0)).toBe(0)
  })
  it('end of file uses what is left divided by the speed', () => {
    const t = startSleep('eof', 0)
    expect(sleepRemainingMs(t, 5, 40_000, 100_000, 2)).toBe(30_000)
    expect(sleepExpired(t, 10 ** 12)).toBe(false)
  })
  it('off', () => {
    expect(startSleep(null, 0)).toBeNull()
    expect(sleepRemainingMs(null, 0, 0, 0)).toBeNull()
    expect(sleepExpired(null, 0)).toBe(false)
    expect(sleepLabel(null, null)).toBe('Sleep timer off')
    expect(sleepLabel(startSleep(30, 0), 90_000)).toBe('Stops in 1:30')
    expect(sleepLabel({ kind: 'eof' }, 1)).toBe('Stops at end of file')
  })
})

describe('audio bookmarks', () => {
  it('adds sorted, merges near duplicates, trims notes', () => {
    let l = addAudioMark([], 50_000, '  hello ', 1)
    l = addAudioMark(l, 10_000, '', 2)
    expect(l.map((m) => m.positionMs)).toEqual([10_000, 50_000])
    expect(l[1].note).toBe('hello')
    const merged = addAudioMark(l, 50_400, 'new note', 3)
    expect(merged).toHaveLength(2)
    expect(merged[1].note).toBe('new note')
    expect(addAudioMark(l, 50_400, '', 3)).toBe(l)
  })
  it('removes by id', () => {
    const l = addAudioMark([], 1000, '', 1)
    expect(removeAudioMark(l, l[0].id)).toEqual([])
    expect(removeAudioMark(l, 'zzz')).toEqual(l)
  })
  it('cleans damaged lists', () => {
    expect(cleanAudioMarks(null)).toEqual([])
    const out = cleanAudioMarks([{ id: 'a', positionMs: 5 }, { id: 'a', positionMs: 6 }, { positionMs: 1 }, null, { id: 'b', positionMs: -3, note: 7 }])
    expect(out.map((m) => m.id)).toEqual(['b', 'a'])
    expect(out[0]).toMatchObject({ positionMs: 0, note: '' })
  })
})

describe('time formatting', () => {
  it('formats clocks', () => {
    expect(formatClock(0)).toBe('0:00')
    expect(formatClock(65_000)).toBe('1:05')
    expect(formatClock(3_725_000)).toBe('1:02:05')
    expect(formatClock(-5)).toBe('0:00')
    expect(formatClock(NaN)).toBe('0:00')
  })
  it('formats time left', () => {
    expect(formatLeft(2 * 3_600_000 + 5 * 60_000)).toBe('2h 5m left')
    expect(formatLeft(12 * 60_000)).toBe('12m left')
    expect(formatLeft(5_000)).toBe('1m left')
    expect(formatLeft(0)).toBe('Finished')
  })
  it('speaks durations', () => {
    expect(spokenDuration(3_725_000)).toBe('1 hour 2 minutes')
    expect(spokenDuration(45_000)).toBe('45 seconds')
  })
  it('cleans titles', () => {
    expect(cleanAudioTitle('The_Hobbit__Part_1.m4b')).toBe('The Hobbit Part 1')
    expect(cleanAudioTitle('.mp3')).toBe('Audiobook')
  })
})
