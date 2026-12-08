import { create } from 'zustand'
import type { Db } from '@/db/types'
import { getNote } from '@/data/notes'
import { markShortRead } from '@/data/shortRead'
import { advance, back, currentItem, idleQueue, startQueue, type QueueItem, type QueueState } from '@/domain/readQueue'
import { speechText } from '@/domain/speechText'
import { usePrefs } from '@/state/prefs'
import { useDataVersion } from '@/state/stores'
import { onAudioTaken } from './audioFocus'
import { speak, stopSpeaking, useListening } from './speech'

/**
 * "Play all": reads saved articles one after another with the phone's text-to-speech engine. It lives
 * outside any screen, so it keeps going while you browse, and the mini bar controls it. Each article is
 * marked read when it has been read to the end.
 *
 * Limit: expo-speech has no background service. The voice itself is the phone's TTS service, and it keeps
 * talking with the screen off as long as Android keeps this app alive, but the hop from one article to the
 * next is JavaScript, which Android may suspend after a while in the background (battery saver, doze).
 */
export const useReadQueue = create<QueueState>(() => idleQueue)

let db: Db | null = null
/** Bumped on every start, skip and stop; a callback from an older article sees a new token and does nothing. */
let token = 0

const set = (q: QueueState) => useReadQueue.setState(q, true)

export function playQueue(database: Db, items: QueueItem[], start = 0): void {
  db = database
  stopSpeaking() // also turns the single-note "listening" off
  set(startQueue(items, start))
  void playCurrent()
}

async function playCurrent(): Promise<void> {
  const mine = ++token
  const q = useReadQueue.getState()
  const item = currentItem(q)
  if (!item || !db) return
  const database = db
  const next = () => {
    if (mine !== token) return
    set(advance(useReadQueue.getState()))
    void playCurrent()
  }
  let text = ''
  try {
    const note = await getNote(database, item.id)
    if (mine !== token) return
    if (note.content && note.format) text = speechText(note.content, note.format)
  } catch {
    text = ''
  }
  if (!text.trim()) { next(); return }
  speak(`${item.title}.\n${text}`, () => usePrefs.getState().speechRate, () => {
    if (mine !== token) return
    void markShortRead(database, item.id).then(() => useDataVersion.getState().bump(), () => {})
    next()
  }, () => {
    // the voice failed on this article: skip to the next instead of going silent
    if (mine === token) next()
  })
}

export function nextInQueue(): void {
  if (!useReadQueue.getState().active) return
  set(advance(useReadQueue.getState()))
  void playCurrent()
}

export function previousInQueue(): void {
  if (!useReadQueue.getState().active) return
  set(back(useReadQueue.getState()))
  void playCurrent()
}

export function stopQueue(): void {
  token++
  const wasActive = useReadQueue.getState().active
  set(idleQueue)
  if (wasActive) stopSpeaking()
}

// reading a single note aloud takes over the voice: the queue steps aside without cutting that voice off
useListening.subscribe((s) => {
  if (s.listening && useReadQueue.getState().active) {
    token++
    set(idleQueue)
  }
})

// an audiobook starting silences read-aloud, whether a single note or this queue
onAudioTaken('speech', () => {
  if (useReadQueue.getState().active) stopQueue()
  else if (useListening.getState().listening || useListening.getState().paused) stopSpeaking()
})
