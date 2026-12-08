import { useEffect, useRef } from 'react'
import { AppState } from 'react-native'
import { router, usePathname, type Href } from 'expo-router'
import type { Db } from '@/db/types'
import { alarmState, applyWakeAlarm, nativeAlarm, syncWakeOutcomes } from '@/platform/wakeAlarm'

const ROUTE = '/wake-alarm'
/** typed routes list it once Expo regenerates .expo/types */
const HREF = ROUTE as Href

/**
 * Keeps the phone's alarm in step with the saved schedule (at start-up), records mornings that
 * ended while the app was closed, and, whenever a morning session is on (ringing, or reading not
 * yet finished), brings the wake-up screen forward: the app can't be used to dodge it.
 */
export function useWakeAlarm(db: Db, navigationReady: boolean): void {
  const pathname = usePathname()
  const path = useRef(pathname)
  useEffect(() => { path.current = pathname }, [pathname])

  useEffect(() => {
    if (!navigationReady || !nativeAlarm) return
    let active = true
    const bringForward = () => {
      if (!active) return
      try {
        if (alarmState()?.sessionActive && path.current !== ROUTE) router.navigate(HREF)
      } catch (error) {
        console.error('Could not read the wake-up alarm state.', error)
      }
    }
    void (async () => {
      await syncWakeOutcomes(db)
      await applyWakeAlarm(db)
    })().catch((error: unknown) => console.error('Could not set up the wake-up alarm.', error))
    bringForward()
    const appState = AppState.addEventListener('change', (state) => {
      if (state !== 'active') return
      bringForward()
      void syncWakeOutcomes(db).catch(() => undefined)
    })
    const changes = nativeAlarm.addListener('onChange', bringForward)
    return () => {
      active = false
      appState.remove()
      changes.remove()
    }
  }, [db, navigationReady])

  // navigating away during a session (a notification tap, a deep link) lands back on the alarm
  useEffect(() => {
    if (!navigationReady || !nativeAlarm || pathname === ROUTE) return
    try {
      if (alarmState()?.sessionActive) router.navigate(HREF)
    } catch { /* state unreadable: leave navigation alone */ }
  }, [navigationReady, pathname])
}
