import { useEffect } from 'react'
import * as Notifications from 'expo-notifications'
import { router } from 'expo-router'
import type { Db } from '@/db/types'
import { useDataVersion } from './stores'
import { initializeDailyReminderNotifications, refreshDailyReminderSchedule } from '@/data/dailyReminder'

/** Maintains scheduled reminders and routes notification taps to their Short Read topic. */
export function useDailyReminder(db: Db, navigationReady: boolean): void {
  useEffect(() => {
    if (!navigationReady) return
    let active = true
    let timer: ReturnType<typeof setTimeout> | null = null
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
    const unsubscribe = useDataVersion.subscribe((state, previous) => {
      if (state.version === previous.version) return
      if (timer) clearTimeout(timer)
      timer = setTimeout(() => {
        timer = null
        void refresh()
      }, 500)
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
      if (timer) clearTimeout(timer)
      responseSubscription.remove()
      unsubscribe()
    }
  }, [db, navigationReady])
}
