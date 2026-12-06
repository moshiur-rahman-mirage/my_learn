import { useEffect, useRef } from 'react'
import { AppState } from 'react-native'
import { router, useRootNavigationState } from 'expo-router'
import { useShareIntent } from 'expo-share-intent'
import { useDb } from '@/db/DbProvider'
import { processQueue } from '@/data/articleQueue'
import { liveDeps } from '@/article/deps'
import { useDataVersion } from '@/state/stores'

/**
 * Invisible. (1) Another app's Share sheet delivers text or a link (cold start and warm start): open the
 * Save screen with it. (2) When the app starts or returns to the foreground, download links that were
 * queued while offline.
 */
export function ShareIntentHandler() {
  const db = useDb()
  const nav = useRootNavigationState()
  const ready = Boolean(nav?.key)
  const bump = useDataVersion((s) => s.bump)
  const { hasShareIntent, shareIntent, resetShareIntent } = useShareIntent({ resetOnBackground: false })

  useEffect(() => {
    if (!hasShareIntent || !ready) return
    const text = shareIntent.text || shareIntent.webUrl
    const title = shareIntent.meta?.title ?? ''
    resetShareIntent()
    if (text) router.push({ pathname: '/share', params: { text: text.slice(0, 20_000), title, fromShare: '1' } } as never)
  }, [hasShareIntent, ready, shareIntent, resetShareIntent])

  const running = useRef(false)
  useEffect(() => {
    if (!ready) return
    const run = () => {
      if (running.current) return
      running.current = true
      processQueue(db, liveDeps)
        .then((r) => r.saved > 0 && bump())
        .catch(() => undefined)
        .finally(() => {
          running.current = false
        })
    }
    const t = setTimeout(run, 4000)
    const sub = AppState.addEventListener('change', (s) => s === 'active' && run())
    return () => {
      clearTimeout(t)
      sub.remove()
    }
  }, [db, ready, bump])

  return null
}
