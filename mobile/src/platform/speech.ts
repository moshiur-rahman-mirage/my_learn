import * as Speech from '../../modules/tomo-speech'
import { create } from 'zustand'
import { speechChunks } from '@/domain/speechText'
import { usePrefs } from '@/state/prefs'
import { takeAudio } from './audioFocus'

/**
 * Read aloud with the phone's text-to-speech engine: whichever is the default in Android settings right now (Google's, BookFusion Voice...), including after it is changed while the app is open. `listening` outlives a
 * screen: when a note ends the reader opens the next one, which sees `listening` and carries on.
 * `index`/`total` are the piece being spoken, for a seek bar; `paused` keeps `listening` on.
 */
export const useListening = create<{
  listening: boolean; paused: boolean; index: number; total: number
  /** waiting for the engine to start speaking (a neural voice can take seconds to prepare the first piece) */
  starting: boolean
  set: (v: boolean) => void
}>((set) => ({
  listening: false,
  paused: false,
  starting: false,
  index: 0,
  total: 0,
  set: (listening) => set(listening ? { listening } : { listening, paused: false, starting: false, index: 0, total: 0 }),
}))

let run = 0
/** Set just before the reader moves to another note by itself, so leaving the old screen doesn't stop the voice for good. */
export let handingOver = false
export const setHandingOver = (v: boolean) => { handingOver = v }

/** Short pieces so seeking lands close to where you point. */
const PIECE = 500
/**
 * The first pieces are smaller and grow: a neural engine (BookFusion Voice...) builds a whole piece before
 * it says a word, so a short first piece starts the voice in a second or two instead of ~10, and each
 * next one is ready before the one playing ends (synthesis runs faster than speech).
 */
const RAMP = [150, 300]

/** The text in pieces for the voice: growing at the start (RAMP), then PIECE each. */
export function rampedChunks(text: string): string[] {
  const out: string[] = []
  let rest = text
  for (const size of RAMP) {
    const parts = speechChunks(rest, size)
    if (parts.length <= 1) return [...out, ...parts]
    out.push(parts[0])
    rest = parts.slice(1).join('\n')
  }
  return [...out, ...speechChunks(rest, PIECE)]
}
/** Pieces handed to the engine beyond the one playing, so they are ready when it ends. */
const LOOKAHEAD = 2
let current: { chunks: string[]; getRate: () => number; onDone: () => void; onFail?: () => void } | null = null

function playFrom(i: number): void {
  const s = current
  if (!s) return
  void Speech.stop()
  const id = ++run
  useListening.setState({ paused: false, starting: true })
  // Keep pieces queued ahead of the one playing: slow (neural) engines such as BookFusion Voice then
  // synthesize the next piece while this one is heard, instead of leaving a silent gap between pieces.
  const enqueue = (k: number) => {
    if (id !== run || k >= s.chunks.length) return
    const voice = usePrefs.getState().speechVoice
    Speech.speak(s.chunks[k], {
      rate: s.getRate(),
      ...(voice ? { voice } : {}),
      onStart: () => { if (id === run && useListening.getState().starting) useListening.setState({ starting: false }) },
      onDone: () => {
        if (id !== run) return
        if (k + 1 >= s.chunks.length) { s.onDone(); return }
        useListening.setState({ index: k + 1 })
        enqueue(k + 1 + LOOKAHEAD)
      },
      onError: () => { if (id === run) { useListening.setState({ starting: false }); useListening.getState().set(false); s.onFail?.() } },
    })
  }
  if (i >= s.chunks.length) { s.onDone(); return }
  useListening.setState({ index: i })
  for (let k = i; k <= i + LOOKAHEAD; k++) enqueue(k)
}

/**
 * Speaks the pieces in order, beginning `startFraction` (0..1) of the way in; calls onDone after the
 * last one (not when stopped or replaced).
 */
export function speak(text: string, getRate: () => number, onDone: () => void, onFail?: () => void, startFraction = 0): void {
  takeAudio('speech')
  void Speech.stop()
  run++
  const chunks = rampedChunks(text)
  current = { chunks, getRate, onDone, onFail }
  const start = Math.min(chunks.length - 1, Math.max(0, Math.floor(startFraction * chunks.length)))
  useListening.setState({ total: chunks.length, index: start })
  playFrom(Math.max(0, start))
}

export function pauseSpeaking(): void {
  run++
  void Speech.stop()
  useListening.setState({ paused: true, starting: false })
}

export function resumeSpeaking(): void {
  takeAudio('speech')
  playFrom(useListening.getState().index)
}

/** Jumps to `fraction` (0..1) of the text; stays paused if it was paused. */
export function seekSpeaking(fraction: number): void {
  const { total, paused } = useListening.getState()
  if (!current || total === 0) return
  const i = Math.min(total - 1, Math.max(0, Math.floor(fraction * total)))
  if (paused) useListening.setState({ index: i })
  else playFrom(i)
}

/** Silences the voice. `keep` leaves `listening` on (a hand-over to the next note). */
export function stopSpeaking(keep = false): void {
  run++
  void Speech.stop()
  if (!keep) useListening.getState().set(false)
}

export interface VoiceChoice { id: string; name: string; language: string }

/** The voices installed on the phone, the phone's own language first, as short readable choices. */
export async function listVoices(): Promise<VoiceChoice[]> {
  try {
    const all = await Speech.getAvailableVoicesAsync()
    const mine = (Intl.DateTimeFormat().resolvedOptions().locale || 'en').slice(0, 2).toLowerCase()
    const rank = (l: string) => (l.toLowerCase().startsWith(mine) ? 0 : l.toLowerCase().startsWith('en') ? 1 : 2)
    return all
      .filter((v) => v.identifier && rank(v.language) < 2)
      .map((v) => ({ id: v.identifier, name: v.name || v.identifier, language: v.language }))
      .sort((a, b) => rank(a.language) - rank(b.language) || a.language.localeCompare(b.language) || a.name.localeCompare(b.name))
      .slice(0, 14)
  } catch {
    return []
  }
}

/** Says a short sample in a voice ('' = default), so the voices can be compared. */
export function previewVoice(voice: string, rate: number): void {
  takeAudio('speech')
  void Speech.stop()
  run++
  Speech.speak('This is how I will read your articles and notes aloud.', { rate, ...(voice ? { voice } : {}) })
}
