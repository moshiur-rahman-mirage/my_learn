import { useCallback, useEffect, useLayoutEffect, useRef, useState } from 'react'
import { useFocusEffect } from 'expo-router'
import { useDb } from '@/db/DbProvider'
import type { Db } from '@/db/types'
import { useDataVersion } from './stores'

/** A focused screen reloads on focus anyway after this long, so day-based views (Today) stay current. */
const MAX_AGE_MS = 5 * 60_000

export interface QueryOptions {
  /**
   * Reload while the screen is focused whenever a write bumps the data version (default true).
   * Screens that update themselves optimistically (the reader) turn it off and pick up changes on
   * their next focus instead.
   */
  live?: boolean
}

/**
 * Loads data from the local database. Offline-first: the database is the only source a screen
 * reads.
 *
 * Reloads are lazy so a single write doesn't make every mounted screen hit the database at once:
 * - the focused screen reloads when `key` changes or any write bumps the data version;
 * - screens in the background (other tabs, screens under the stack) only remember they are stale
 *   and reload once when they regain focus.
 *
 * @param key whatever the loader depends on, as a string (e.g. `plan:${id}`)
 */
export function useQuery<T>(load: (db: Db) => Promise<T>, key: string, options: QueryOptions = {}): {
  data: T | undefined
  error: string | null
  reload: () => Promise<void>
} {
  const live = options.live ?? true
  const db = useDb()
  const version = useDataVersion((s) => s.version)
  const [data, setData] = useState<T>()
  const [error, setError] = useState<string | null>(null)
  const loadRef = useRef(load)
  const seq = useRef(0)
  const active = useRef(true)
  const focused = useRef(false)
  /** the data version and key the current data was loaded for, and when */
  const loaded = useRef<{ version: number; key: string; at: number } | null>(null)
  const versionRef = useRef(version)
  const keyRef = useRef(key)

  useLayoutEffect(() => {
    loadRef.current = load
    versionRef.current = version
    keyRef.current = key
  })

  const reload = useCallback(async () => {
    const mine = ++seq.current
    const stamp = { version: versionRef.current, key: keyRef.current, at: Date.now() }
    try {
      const value = await loadRef.current(db)
      if (mine === seq.current && active.current) {
        loaded.current = stamp
        setData(value)
        setError(null)
      }
    } catch (e) {
      if (mine === seq.current && active.current) setError(e instanceof Error ? e.message : String(e))
    }
  }, [db])

  useEffect(() => {
    active.current = true
    return () => {
      active.current = false
    }
  }, [])

  // first load and key changes: always; data changes: only while focused (and live)
  const requestedKey = useRef<string | null>(null)
  useEffect(() => {
    if (requestedKey.current !== key) {
      requestedKey.current = key
      void reload()
      return
    }
    const last = loaded.current
    if (last && last.version !== version && focused.current && live) void reload()
  }, [reload, version, key, live])

  useFocusEffect(
    useCallback(() => {
      focused.current = true
      const last = loaded.current
      if (last && (last.version !== versionRef.current || last.key !== keyRef.current || Date.now() - last.at > MAX_AGE_MS)) {
        void reload()
      }
      return () => {
        focused.current = false
      }
    }, [reload]),
  )

  return { data, error, reload }
}
