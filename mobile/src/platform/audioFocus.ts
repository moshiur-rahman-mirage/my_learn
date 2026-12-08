/**
 * One sound source at a time inside the app: the audiobook player and read-aloud (a single note or the
 * Saved queue) would otherwise talk over each other. Each source registers how to silence it; starting
 * one silences the others. A registry, so the two modules don't import each other.
 */
export type AudioSource = 'audiobook' | 'speech'

const stoppers = new Map<AudioSource, () => void>()

export function onAudioTaken(source: AudioSource, stop: () => void): void {
  stoppers.set(source, stop)
}

/** Call when `source` starts making sound. */
export function takeAudio(source: AudioSource): void {
  for (const [other, stop] of stoppers) {
    if (other === source) continue
    try { stop() } catch { /* silencing is best effort */ }
  }
}
