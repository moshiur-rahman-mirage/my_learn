import { Platform } from 'react-native'
import { requireNativeModule } from 'expo'
import * as ExpoSpeech from 'expo-speech'

/**
 * Text-to-speech that follows the phone's current default engine (see TomoSpeechModule.kt). Same shape
 * as the bits of expo-speech the app uses; other platforms fall back to expo-speech.
 */

export interface Voice { identifier: string; name: string; language: string; quality: string }
export interface SpeakOptions {
  rate?: number
  voice?: string
  /** the engine began to speak this text (synthesis of a neural voice may take a while before that) */
  onStart?: () => void
  onDone?: () => void
  onError?: (e: Error) => void
}

type Events = { onSpeakStart: (e: { id: string }) => void; onSpeakDone: (e: { id: string }) => void; onSpeakError: (e: { id: string }) => void }
interface Native {
  addListener<K extends keyof Events>(event: K, listener: Events[K]): { remove(): void }
  speak(id: string, text: string, rate: number, voice: string): Promise<void>
  stop(): Promise<void>
  getVoices(): Promise<Voice[]>
  getEngine(): Promise<string | null>
}

const native = Platform.OS === 'android' ? requireNativeModule<Native>('TomoSpeech') : null
const callbacks = new Map<string, SpeakOptions>()
let nextId = 1
/**
 * Native calls run strictly in the order they were made: a stop() must not reach the engine after the
 * speak() calls that followed it (it would flush them and leave the reader silent).
 */
let chain: Promise<unknown> = Promise.resolve()
function inOrder<T>(call: () => Promise<T>): Promise<T> {
  const run = chain.then(call, call)
  chain = run.catch(() => undefined)
  return run
}

if (native) {
  native.addListener('onSpeakStart', ({ id }) => { callbacks.get(id)?.onStart?.() })
  native.addListener('onSpeakDone', ({ id }) => {
    const cb = callbacks.get(id)
    callbacks.delete(id)
    cb?.onDone?.()
  })
  native.addListener('onSpeakError', ({ id }) => {
    const cb = callbacks.get(id)
    callbacks.delete(id)
    cb?.onError?.(new Error('Speech failed'))
  })
}

export function speak(text: string, options: SpeakOptions = {}): void {
  if (!native) {
    ExpoSpeech.speak(text, { rate: options.rate, voice: options.voice, onStart: options.onStart, onDone: options.onDone, onError: options.onError })
    return
  }
  const id = String(nextId++)
  callbacks.set(id, options)
  inOrder(() => native.speak(id, text, options.rate ?? 1, options.voice ?? '')).catch((e: unknown) => {
    callbacks.delete(id)
    options.onError?.(e instanceof Error ? e : new Error(String(e)))
  })
}

export async function stop(): Promise<void> {
  if (!native) return ExpoSpeech.stop()
  callbacks.clear()
  const n = native
  await inOrder(() => n.stop())
}

export async function getAvailableVoicesAsync(): Promise<Voice[]> {
  if (!native) return (await ExpoSpeech.getAvailableVoicesAsync()).map((v) => ({ identifier: v.identifier, name: v.name, language: v.language, quality: String(v.quality) }))
  return native.getVoices()
}

/** Package name of the engine in use, e.g. "com.bookfusion.voice" (null when unknown). */
export async function currentEngine(): Promise<string | null> {
  return native ? native.getEngine() : null
}
