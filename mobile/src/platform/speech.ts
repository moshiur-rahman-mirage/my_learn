import * as Speech from 'expo-speech'
import { create } from 'zustand'
import { speechChunks } from '@/domain/speechText'

/**
 * Read aloud with the phone's text-to-speech engine (Google's, normally). `listening` outlives a
 * screen: when a note ends the reader opens the next one, which sees `listening` and carries on.
 */
export const useListening = create<{ listening: boolean; set: (v: boolean) => void }>((set) => ({
  listening: false,
  set: (listening) => set({ listening }),
}))

let run = 0
/** Set just before the reader moves to another note by itself, so leaving the old screen doesn't stop the voice for good. */
export let handingOver = false
export const setHandingOver = (v: boolean) => { handingOver = v }

/** Speaks the pieces in order; calls onDone after the last one (not when stopped or replaced). */
export function speak(text: string, getRate: () => number, onDone: () => void): void {
  Speech.stop()
  const id = ++run
  const chunks = speechChunks(text)
  const next = (i: number) => {
    if (id !== run) return
    if (i >= chunks.length) { onDone(); return }
    Speech.speak(chunks[i], { rate: getRate(), onDone: () => next(i + 1), onError: () => { if (id === run) useListening.getState().set(false) } })
  }
  next(0)
}

/** Silences the voice. `keep` leaves `listening` on (a hand-over to the next note). */
export function stopSpeaking(keep = false): void {
  run++
  Speech.stop()
  if (!keep) useListening.getState().set(false)
}
