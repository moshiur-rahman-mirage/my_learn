import { beforeEach, describe, expect, it, vi } from 'vitest'

// the native TTS module: records what was handed to the engine and lets the test finish pieces
const spoken: { text: string; onDone?: () => void }[] = []
vi.mock('../modules/tomo-speech', () => ({
  speak: (text: string, o: { onDone?: () => void }) => { spoken.push({ text, onDone: o.onDone }) },
  stop: async () => { spoken.length = 0 },
  getAvailableVoicesAsync: async () => [],
}))
vi.mock('@/state/prefs', () => ({ usePrefs: { getState: () => ({ speechVoice: '' }) } }))

const { speak, stopSpeaking, useListening } = await import('@/platform/speech')
const { onAudioTaken, takeAudio } = await import('@/platform/audioFocus')

const long = Array.from({ length: 6 }, (_, i) => `Paragraph ${i} ${'word '.repeat(110)}`).join('\n')

describe('read aloud hands pieces to the engine ahead of time', () => {
  beforeEach(() => { stopSpeaking(); spoken.length = 0 })

  it('queues the next pieces while the first plays, so a slow engine has no gap', () => {
    speak(long, () => 1, () => {})
    expect(spoken.length).toBe(3) // the one playing + 2 ahead
    expect(spoken[0].text).toContain('Paragraph 0')
    spoken[0].onDone?.()
    expect(useListening.getState().index).toBe(1)
    expect(spoken.length).toBe(4) // one more queued as one finished
  })

  it('reports the end once, after the last piece', () => {
    const done = vi.fn()
    speak('Short text.', () => 1, done)
    expect(spoken.length).toBe(1)
    spoken[0].onDone?.()
    expect(done).toHaveBeenCalledTimes(1)
  })

  it('finishes at once when there is nothing to say', () => {
    const done = vi.fn()
    speak('', () => 1, done)
    expect(done).toHaveBeenCalledTimes(1)
  })
})

describe('one sound source at a time', () => {
  it('starting read aloud silences the audiobook, and the reverse', () => {
    const pauseBook = vi.fn()
    const stopVoice = vi.fn()
    onAudioTaken('audiobook', pauseBook)
    onAudioTaken('speech', stopVoice)
    speak('Hello.', () => 1, () => {})
    expect(pauseBook).toHaveBeenCalled()
    expect(stopVoice).not.toHaveBeenCalled()
    takeAudio('audiobook')
    expect(stopVoice).toHaveBeenCalledTimes(1)
  })
})

describe('the first pieces are short, so a slow neural voice starts soon', async () => {
  const { rampedChunks } = await import('@/platform/speech')
  it('grows 150 → 300 → 500 and keeps every word', () => {
    const pieces = rampedChunks(long)
    expect(pieces[0].length).toBeLessThanOrEqual(150)
    expect(pieces[1].length).toBeLessThanOrEqual(300)
    for (const p of pieces.slice(2)) expect(p.length).toBeLessThanOrEqual(500)
    expect(pieces.join(' ').split(/\s+/).filter(Boolean).length).toBe(long.split(/\s+/).filter(Boolean).length)
  })
  it('a short text stays one piece', () => {
    expect(rampedChunks('Hello there.')).toEqual(['Hello there.'])
  })
})
