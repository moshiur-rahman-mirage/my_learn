import * as Notifications from 'expo-notifications'
import type { Db } from '@/db/types'
import { readWakeAlarm, recordWakeOutcome, saveWakeAlarm } from '@/data/wakeAlarm'
import { toNativeConfig, withoutStaleSkip, type WakeAlarmSettings, type WakeOutcome } from '@/domain/wakeAlarm'
import { nativeAlarm, wakeAlarmSupported, type NativeAlarmState } from '../../modules/tomo-alarm'

export { nativeAlarm, wakeAlarmSupported, type NativeAlarmState }

/** Hands the saved schedule to the phone's alarm; returns the next ring (null = none). */
export async function applyWakeAlarm(db: Db, settings?: WakeAlarmSettings): Promise<Date | null> {
  if (!nativeAlarm) return null
  const loaded = settings ?? (await readWakeAlarm(db))
  const current = withoutStaleSkip(loaded, new Date())
  if (current !== loaded) await saveWakeAlarm(db, current)
  const at = nativeAlarm.configure(toNativeConfig(current))
  return at ? new Date(at) : null
}

/** Moves mornings that ended while the app was closed (the alarm gave up) into the history. */
export async function syncWakeOutcomes(db: Db): Promise<void> {
  if (!nativeAlarm) return
  for (const { day, outcome } of nativeAlarm.drainOutcomes()) {
    await recordWakeOutcome(db, day, outcome as WakeOutcome)
  }
}

export function alarmState(): NativeAlarmState | null {
  return nativeAlarm?.getState() ?? null
}

export interface AlarmPermissions {
  notifications: boolean
  exact: boolean
  fullScreen: boolean
}

export async function alarmPermissions(): Promise<AlarmPermissions> {
  const notifications = (await Notifications.getPermissionsAsync()).granted
  return {
    notifications,
    exact: nativeAlarm?.canScheduleExact() ?? false,
    fullScreen: nativeAlarm?.canUseFullScreenIntent() ?? false,
  }
}

export async function requestAlarmNotifications(): Promise<boolean> {
  const current = await Notifications.getPermissionsAsync()
  if (current.granted) return true
  return (await Notifications.requestPermissionsAsync()).granted
}
