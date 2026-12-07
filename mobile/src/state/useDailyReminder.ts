import { useEffect } from 'react'
import { AppState } from 'react-native'
import * as Notifications from 'expo-notifications'
import { router } from 'expo-router'
import type { Db } from '@/db/types'
import { initializeDailyReminderNotifications, refreshDailyReminderSchedule } from '@/data/dailyReminder'
import { refreshBackupReminderSchedule } from '@/data/backupReminder'

/**
 * Schedules reminders at start-up and when the app is left (at most hourly; Settings reschedules
 * after a change), and routes
 * notification taps to their Short Read topic. It doesn't reschedule after every write: that
 * meant reading notes after every tick.
 */
export function useDailyReminder(db: Db, navigationReady: boolean): void {
  useEffect(() => {
    if (!navigationReady) return
    let active = true
    let refreshing = false
    let refreshAgain = false
    let lastHandledIdentifier: string | null = null

    Notifications.setNotificationHandler({
      handleNotification: async () => ({
        shouldShowBanner: true,
        shouldShowList: true,
        shouldPlaySound: true,
        shouldSetBadge: false,
      }),
    })

    const refresh = async () => {
      if (refreshing) {
        refreshAgain = true
        return
      }
      refreshing = true
      try {
        do {
          refreshAgain = false
          await refreshDailyReminderSchedule(db)
          await refreshBackupReminderSchedule(db).catch((error) => console.error('Could not refresh the backup reminder.', error))
        } while (active && refreshAgain)
      } catch (error) {
        console.error('Could not refresh daily reading reminders.', error)
      } finally {
        refreshing = false
      }
    }

    const handleResponse = (response: Notifications.NotificationResponse) => {
      const { identifier, content } = response.notification.request
      const rawItemId = content.data?.itemId
      const itemId = typeof rawItemId === 'number' ? rawItemId : Number(rawItemId)
      if (!active || identifier === lastHandledIdentifier || !Number.isSafeInteger(itemId) || itemId <= 0) return
      lastHandledIdentifier = identifier
      router.push({ pathname: '/read/[id]', params: { id: String(itemId) } })
      void Notifications.clearLastNotificationResponseAsync().catch((error) => {
        console.error('Could not clear the handled reminder response.', error)
      })
    }

    const responseSubscription = Notifications.addNotificationResponseReceivedListener(handleResponse)
    // reminders are picked days ahead: when you leave the app (at most hourly), pick again, so they
    // don't name notes you have read or deleted since
    let lastRefresh = Date.now()
    const appState = AppState.addEventListener('change', (state) => {
      if (state !== 'background' || Date.now() - lastRefresh < 3_600_000) return
      lastRefresh = Date.now()
      void refresh()
    })
    void (async () => {
      await initializeDailyReminderNotifications()
      if (!active) return
      await refresh()
      const response = await Notifications.getLastNotificationResponseAsync()
      if (response) handleResponse(response)
    })().catch((error: unknown) => {
      if (active) console.error('Could not initialize daily reading reminders.', error)
    })

    return () => {
      active = false
      responseSubscription.remove()
      appState.remove()
    }
  }, [db, navigationReady])
}
