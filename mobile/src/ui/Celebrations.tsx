import { reduceMotion } from '@/platform/motion'
import { useEffect, useRef, useState } from 'react'
import { Animated, Pressable, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { loadStats } from '@/data/stats'
import { useDb } from '@/db/DbProvider'
import type { Db } from '@/db/types'
import { today } from '@/domain/dates'
import { TIER_COLOR } from '@/domain/gamification'
import { celebrationsBetween, snapshotOf, type Celebration, type CelebrationSnapshot } from '@/domain/celebrate'
import { haptic } from '@/platform/haptics'
import { usePrefs } from '@/state/prefs'
import { useDataVersion } from '@/state/stores'
import { radius, space, type, useColors } from './theme'

const KEY = 'celebrated'
/** Wait for a burst of writes (answering cards quickly, a sync) to settle before checking. */
const SETTLE_MS = 700
const SHOW_MS = 3200
/** The harder the badge, the longer it stays up. */
const TIER_MS = { bronze: 3600, silver: 4600, gold: 6000, platinum: 8000 } as const

async function readSnapshot(db: Db): Promise<CelebrationSnapshot | null> {
  const row = await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [KEY])
  if (!row) return null
  try {
    const v = JSON.parse(row.value) as CelebrationSnapshot
    return typeof v.level === 'number' && Array.isArray(v.badges) ? v : null
  } catch {
    return null
  }
}

/** Compares fresh stats with what was last celebrated, saves the new snapshot and returns what's new. */
async function checkMilestones(db: Db, goal: number): Promise<Celebration[]> {
  const stats = await loadStats(db, goal)
  const previous = await readSnapshot(db)
  const next = snapshotOf(stats.level, stats.badges, stats.actionsToday >= stats.goal, today(), previous)
  const found = celebrationsBetween(previous, next, stats.level, stats.badges, stats.totals.currentStreak)
  await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [KEY, JSON.stringify(next)])
  return found
}

/**
 * Announces level-ups, new badges and the daily goal as a short toast at the top of the screen,
 * a moment after the write that earned them. Mounted once, in the root layout.
 */
export function Celebrations() {
  const db = useDb()
  const c = useColors()
  const insets = useSafeAreaInsets()
  const goal = usePrefs((s) => s.dailyGoal)
  const version = useDataVersion((s) => s.version)
  const [queue, setQueue] = useState<Celebration[]>([])
  const [shift] = useState(() => new Animated.Value(0))
  const checking = useRef(false)
  const again = useRef(false)

  // check a moment after writes settle (also once at start, which records the first snapshot quietly)
  useEffect(() => {
    const run = () => {
      if (checking.current) {
        again.current = true // a write landed mid-check: look once more when this one is done
        return
      }
      checking.current = true
      checkMilestones(db, goal)
        .then((found) => {
          if (found.length) setQueue((q) => [...q, ...found])
        })
        .catch(() => undefined) // a celebration is never worth an error dialog
        .finally(() => {
          checking.current = false
          if (again.current) {
            again.current = false
            run()
          }
        })
    }
    const timer = setTimeout(run, SETTLE_MS)
    return () => clearTimeout(timer)
  }, [db, goal, version])

  const current = queue[0]
  useEffect(() => {
    if (!current) return
    haptic.success()
    shift.setValue(0)
    if (reduceMotion()) shift.setValue(1)
    else Animated.spring(shift, { toValue: 1, useNativeDriver: true, friction: 7 }).start()
    const timer = setTimeout(() => {
      Animated.timing(shift, { toValue: 0, duration: reduceMotion() ? 0 : 220, useNativeDriver: true }).start(() => setQueue((q) => q.slice(1)))
    }, current.tier ? TIER_MS[current.tier] : SHOW_MS)
    return () => clearTimeout(timer)
  }, [current, shift])

  if (!current) return null
  const translateY = shift.interpolate({ inputRange: [0, 1], outputRange: [-140, 0] })
  return (
    <View pointerEvents="box-none" style={{ position: 'absolute', left: 0, right: 0, top: insets.top + space.sm, alignItems: 'center', paddingHorizontal: space.lg }}>
      <Animated.View style={{ width: '100%', maxWidth: 480, opacity: shift, transform: [{ translateY }] }}>
        <Pressable
          onPress={() => setQueue((q) => q.slice(1))}
          accessibilityRole="alert"
          accessibilityLabel={`${current.title}. ${current.message}`}
          style={{
            flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.md, borderRadius: radius.card,
            backgroundColor: c.hero, elevation: 8, shadowColor: '#000', shadowOpacity: 0.18, shadowRadius: 16, shadowOffset: { width: 0, height: 6 },
          }}
        >
          <View style={{ width: 44, height: 44, borderRadius: 22, backgroundColor: current.tier ? TIER_COLOR[current.tier] : c.heroAccent, alignItems: 'center', justifyContent: 'center' }}>
            <Ionicons name={current.icon as keyof typeof Ionicons.glyphMap} size={24} color={c.hero} />
          </View>
          <View style={{ flex: 1, gap: 2 }}>
            <Text style={{ ...type.heading, fontWeight: '800', color: c.heroText }} numberOfLines={1}>{current.title}</Text>
            <Text style={{ ...type.caption, color: c.heroMuted }} numberOfLines={current.tier ? 3 : 2}>{current.message}</Text>
          </View>
        </Pressable>
      </Animated.View>
    </View>
  )
}
