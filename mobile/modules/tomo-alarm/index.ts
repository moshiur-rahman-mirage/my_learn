import { Platform } from 'react-native'
import { requireNativeModule } from 'expo'

/**
 * The wake-up study alarm's native side (Android: TomoAlarmModule.kt). Null elsewhere: the
 * feature is Android-only, and callers check `wakeAlarmSupported` first.
 */

export interface NativeAlarmConfig {
  enabled: boolean
  hour: number
  minute: number
  /** bit d = rings on weekday d (0 = Sunday, as Date.getDay()) */
  daysMask: number
  skipDate: string | null
  recheckMs: number
  maxRings: number
  ringMs: number
  rampMs: number
  vibrate: boolean
}

export interface NativeAlarmState {
  sessionActive: boolean
  test: boolean
  /** yyyy-MM-dd the session started */
  day: string | null
  ringing: boolean
  /** "Start reading" was tapped since the last ring; false after a ring timed out untouched */
  reading: boolean
  ringCount: number
  maxRings: number
  activeMs: number
  /** the note being read; -1 = none yet */
  itemId: number
  /** epoch ms of the next "ring again", 0 = none */
  reringAt: number
  /** epoch ms of the next daily ring, 0 = none */
  nextAt: number
  recheckMs: number
}

type Events = { onChange: () => void }
interface Native {
  addListener<K extends keyof Events>(event: K, listener: Events[K]): { remove(): void }
  configure(config: NativeAlarmConfig): number | null
  getState(): NativeAlarmState
  startReading(): boolean
  keepAlive(delayMs: number): boolean
  saveProgress(activeMs: number, itemId: number): void
  finishSession(outcome: 'done' | 'skipped'): void
  testAlarm(delayMs: number): boolean
  drainOutcomes(): { day: string; outcome: string }[]
  canScheduleExact(): boolean
  openExactAlarmSettings(): void
  canUseFullScreenIntent(): boolean
  openFullScreenIntentSettings(): void
  setShowOverLockScreen(on: boolean): void
  isUninstallProtected(): boolean
  requestUninstallProtection(): void
  removeUninstallProtection(): void
}

function load(): Native | null {
  if (Platform.OS !== 'android') return null
  try {
    return requireNativeModule<Native>('TomoAlarm')
  } catch {
    // an older build without the module: the feature stays hidden
    return null
  }
}

export const nativeAlarm = load()
export const wakeAlarmSupported = nativeAlarm !== null
