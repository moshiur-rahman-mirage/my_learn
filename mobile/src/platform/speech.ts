import * as Speech from 'expo-speech'
import { create } from 'zustand'
import { speechChunks } from '@/domain/speechText'
import { usePrefs } from '@/state/prefs'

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
export function speak(text: string, getRate: () => number, onDone: () => void, onFail?: () => void): void {
  void Speech.stop()
  const id = ++run
  const chunks = speechChunks(text)
  const next = (i: number) => {
    if (id !== run) return
    if (i >= chunks.length) { onDone(); return }
    const voice = usePrefs.getState().speechVoice
    Speech.speak(chunks[i], { rate: getRate(), ...(voice ? { voice } : {}), onDone: () => next(i + 1), onError: () => { if (id === run) { useListening.getState().set(false); onFail?.() } } })
  }
  next(0)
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
  void Speech.stop()
  run++
  Speech.speak('This is how I will read your articles and notes aloud.', { rate, ...(voice ? { voice } : {}) })
}
