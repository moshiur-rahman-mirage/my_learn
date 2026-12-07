import { Platform } from 'react-native'
import * as Notifications from 'expo-notifications'
import { AndroidImportance } from 'expo-notifications'
import type { Db } from '@/db/types'
import { isBackupDue, parseBackupInterval, reminderTimes, type BackupInterval } from '@/domain/backupReminder'

const INTERVAL_KEY = 'pref_backup_reminder'
const SINCE_KEY = 'pref_backup_reminder_since'
const LAST_KEY = 'last_snapshot_at'
const CHANNEL_ID = 'backup-reminder'
const TYPE = 'backup-reminder'

const getMeta = async (db: Db, key: string) => (await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [key]))?.value ?? null
const setMeta = (db: Db, key: string, value: string) => db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [key, value])
const asDate = (v: string | null) => { const d = v ? new Date(v) : null; return d && !Number.isNaN(d.getTime()) ? d : null }

export interface BackupStatus { interval: BackupInterval; last: Date | null; since: Date | null; due: boolean }

export async function readBackupStatus(db: Db, now = new Date()): Promise<BackupStatus> {
  const [i, l, s] = await Promise.all([getMeta(db, INTERVAL_KEY), getMeta(db, LAST_KEY), getMeta(db, SINCE_KEY)])
  const interval = parseBackupInterval(i)
  const last = asDate(l)
  const since = asDate(s)
  return { interval, last, since, due: isBackupDue(last, since, interval, now) }
}

/** Call after a snapshot was shared or saved. */
export async function recordSnapshotDone(db: Db, when = new Date()): Promise<void> {
  await setMeta(db, LAST_KEY, when.toISOString())
  await refreshBackupReminderSchedule(db).catch(() => undefined)
}

export async function saveBackupInterval(db: Db, interval: BackupInterval, now = new Date()): Promise<void> {
  await setMeta(db, INTERVAL_KEY, interval)
  if (interval !== 'off') await setMeta(db, SINCE_KEY, now.toISOString())
}

export async function requestBackupNotificationPermission(): Promise<boolean> {
  if (Platform.OS === 'web') return false
  const current = await Notifications.getPermissionsAsync()
  if (current.granted) return true
  return (await Notifications.requestPermissionsAsync()).granted
}

/** Replaces the scheduled backup reminders (none when off or without notification permission). */
export async function refreshBackupReminderSchedule(db: Db): Promise<number> {
  if (Platform.OS === 'web') return 0
  const scheduled = await Notifications.getAllScheduledNotificationsAsync()
  await Promise.all(scheduled.filter((r) => r.content.data?.type === TYPE).map((r) => Notifications.cancelScheduledNotificationAsync(r.identifier)))
  const { interval, last, since } = await readBackupStatus(db)
  if (interval === 'off') return 0
  if (!(await Notifications.getPermissionsAsync()).granted) return 0
  if (Platform.OS === 'android') {
    await Notifications.setNotificationChannelAsync(CHANNEL_ID, { name: 'Backup reminder', description: 'A gentle reminder to save a full snapshot.', importance: AndroidImportance.DEFAULT })
  }
  const times = reminderTimes(last, since, interval, new Date())
  await Promise.all(times.map((date) => Notifications.scheduleNotificationAsync({
    content: { title: 'Time for a Tomo snapshot', body: 'Save a full snapshot of your plans, notes and books to Drive or a folder so nothing is lost.', data: { type: TYPE } },
    trigger: { type: Notifications.SchedulableTriggerInputTypes.DATE, date, ...(Platform.OS === 'android' ? { channelId: CHANNEL_ID } : {}) },
  })))
  return times.length
}
