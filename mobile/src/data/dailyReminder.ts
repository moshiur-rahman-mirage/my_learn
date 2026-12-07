import { Platform } from 'react-native'
import * as Notifications from 'expo-notifications'
import { AndroidImportance } from 'expo-notifications'
import type { Db } from '@/db/types'
import { sampleShortReads } from './shortRead'
import { reminderDate, shuffledReminderTopics } from '@/domain/dailyReminder'

const ENABLED_KEY = 'pref_daily_reminder_enabled'
const HOUR_KEY = 'pref_daily_reminder_hour'
const MINUTE_KEY = 'pref_daily_reminder_minute'
const CHANNEL_ID = 'daily-short-read'
const REMINDER_TYPE = 'daily-short-read'
const SCHEDULE_DAYS = 30
const MAX_MINUTES = 15

export interface DailyReminderSettings {
  enabled: boolean
  hour: number
  minute: number
}

export async function readDailyReminderSettings(db: Db): Promise<DailyReminderSettings> {
  const [enabled, hour, minute] = await Promise.all([
    db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [ENABLED_KEY]),
    db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [HOUR_KEY]),
    db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [MINUTE_KEY]),
  ])
  const settings = {
    enabled: enabled?.value === '1',
    hour: Number(hour?.value ?? 20),
    minute: Number(minute?.value ?? 0),
  }
  if (!Number.isInteger(settings.hour) || settings.hour < 0 || settings.hour > 23 ||
      !Number.isInteger(settings.minute) || settings.minute < 0 || settings.minute > 59) {
    throw new RangeError('The saved daily reminder time is invalid.')
  }
  return settings
}

export async function saveDailyReminderSettings(db: Db, settings: DailyReminderSettings): Promise<void> {
  if (!Number.isInteger(settings.hour) || settings.hour < 0 || settings.hour > 23 ||
      !Number.isInteger(settings.minute) || settings.minute < 0 || settings.minute > 59) {
    throw new RangeError('The daily reminder time is invalid.')
  }
  await db.transaction(async () => {
    await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [ENABLED_KEY, settings.enabled ? '1' : '0'])
    await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [HOUR_KEY, String(settings.hour)])
    await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [MINUTE_KEY, String(settings.minute)])
  })
}

export async function initializeDailyReminderNotifications(): Promise<void> {
  if (Platform.OS === 'android') {
    await Notifications.setNotificationChannelAsync(CHANNEL_ID, {
      name: 'Daily Short Read',
      description: 'A daily reminder to read an unread topic.',
      importance: AndroidImportance.DEFAULT,
    })
  }
}

export async function requestDailyReminderPermission(): Promise<boolean> {
  if (Platform.OS === 'web') return false
  const current = await Notifications.getPermissionsAsync()
  if (current.granted) return true
  const requested = await Notifications.requestPermissionsAsync()
  return requested.granted
}

/** Replaces the next 30 local reminders; an empty eligible set intentionally schedules none. */
export async function refreshDailyReminderSchedule(db: Db): Promise<number> {
  if (Platform.OS === 'web') return 0
  const scheduled = await Notifications.getAllScheduledNotificationsAsync()
  await Promise.all(
    scheduled
      .filter((request) => request.content.data?.type === REMINDER_TYPE)
      .map((request) => Notifications.cancelScheduledNotificationAsync(request.identifier)),
  )

  const settings = await readDailyReminderSettings(db)
  if (!settings.enabled) return 0

  const permission = await Notifications.getPermissionsAsync()
  if (!permission.granted) return 0

  const topics = await sampleShortReads(db, SCHEDULE_DAYS, MAX_MINUTES)
  if (!topics.length) return 0

  const selected = shuffledReminderTopics(topics, SCHEDULE_DAYS)
  // the app lock hides what you study: the notification (visible on the lock screen) must too
  let locked = false
  try {
    locked = (await (await import('@/platform/appLock')).loadAppLock()).enabled
  } catch {
    locked = false
  }
  const now = new Date()
  await Promise.all(selected.map((topic, index) => Notifications.scheduleNotificationAsync({
    content: {
      title: 'Your daily Short Read',
      body: locked ? 'A few minutes of reading are ready for you.' : `"${topic.name}" from ${topic.planName} is ready to read.`,
      data: { type: REMINDER_TYPE, itemId: topic.itemId },
    },
    trigger: {
      type: Notifications.SchedulableTriggerInputTypes.DATE,
      date: reminderDate(now, settings.hour, settings.minute, index),
      ...(Platform.OS === 'android' ? { channelId: CHANNEL_ID } : {}),
    },
  })))
  return selected.length
}
