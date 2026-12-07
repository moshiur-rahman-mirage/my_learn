import { useState, type ReactNode } from 'react'
import { Pressable, RefreshControl, ScrollView, Text, View, type StyleProp, type ViewStyle } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router } from 'expo-router'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import type { LastRead } from '@/data/reading'
import type { Plan } from '@/domain/types'
import { ErrorText } from '../components'
import { StatusBarShade, YearHeatmap } from '../dashboard'
import { SyncBanner } from '../SyncBanner'
import { FadeIn } from '../Fancy'
import { space, type, useColors } from '../theme'
import type { HomeViewProps } from './types'

export const openItem = (id: number) => router.push({ pathname: '/item/[id]', params: { id: String(id) } })
export const openReader = (id: number) => router.push({ pathname: '/read/[id]', params: { id: String(id) } })
export const openPlan = (plan: Plan) => router.push({ pathname: '/plan/[id]', params: { id: String(plan.id) } })
export const openLast = (last: LastRead) => (last.hasNote ? openReader(last.id) : openItem(last.id))

export function greeting(now = new Date()): string {
  const h = now.getHours()
  return h < 5 ? 'Good night' : h < 12 ? 'Good morning' : h < 17 ? 'Good afternoon' : 'Good evening'
}

export const FLAME = '#e8833a'

export const todayLabel = (opts: Intl.DateTimeFormatOptions = { weekday: 'long', day: 'numeric', month: 'long' }) =>
  new Date().toLocaleDateString(undefined, opts)

export const pctOf = (plan: Plan) => Math.round(plan.progress.percent ?? 0)
export const leftOf = (plan: Plan) => plan.progress.total - plan.progress.completed
export const lastPct = (last: LastRead) => Math.round(last.progress * 100)
export const lastLeft = (last: LastRead) => Math.max(1, Math.round(last.minutes * (1 - last.progress)))

/** Pull-to-refresh scroll shell with safe-area padding and the status bar shade. */
export function HomeScroll({ p, children, overlay, gap = space.xl }: { p: HomeViewProps; children: ReactNode; overlay?: ReactNode; gap?: number }) {
  const c = useColors()
  const insets = useSafeAreaInsets()
  return (
    <View style={{ flex: 1, backgroundColor: c.bg }}>
      {overlay}
      <ScrollView
        contentContainerStyle={{ paddingTop: insets.top + space.md, gap, paddingBottom: space.xl * 2 }}
        refreshControl={<RefreshControl refreshing={p.syncing} onRefresh={p.onRefresh} colors={[c.primary]} />}
      >
        <FadeIn style={{ gap }}>{children}</FadeIn>
      </ScrollView>
      <StatusBarShade />
    </View>
  )
}

export function GearButton({ style }: { style?: StyleProp<ViewStyle> }) {
  const c = useColors()
  return (
    <Pressable onPress={() => router.push('/settings')} hitSlop={8} accessibilityRole="button" accessibilityLabel="Settings"
      style={[{ width: 44, height: 44, borderRadius: 22, backgroundColor: c.card, borderWidth: 1, borderColor: c.border, alignItems: 'center', justifyContent: 'center' }, style]}>
      <Ionicons name="settings-outline" size={20} color={c.text} />
    </Pressable>
  )
}

/** Sync banner and any load error. */
export function Notices({ error }: { error: string | null }) {
  return (
    <View style={{ gap: space.sm }}>
      <SyncBanner />
      <ErrorText message={error} />
    </View>
  )
}

/** The year heatmap with its loading / error placeholder. */
export function ActivityMap({ p }: { p: HomeViewProps }) {
  const c = useColors()
  if (p.activity?.year === p.activityYear) return <YearHeatmap days={p.activity.days} year={p.activityYear} onChangeYear={p.setActivityYear} />
  return (
    <View style={{ height: 104, justifyContent: 'center', alignItems: 'center' }}>
      {p.activityError ? <ErrorText message={p.activityError} /> : <Text style={{ ...type.caption, color: c.muted }}>Loading activity…</Text>}
    </View>
  )
}

/** A block with a hard offset shadow (React Native has no hard box-shadow). */
export function HardBlock({ children, color, radius, border, offset = 4, bg, style }: {
  children: ReactNode; color: string; radius: number; border: number; offset?: number; bg: string; style?: StyleProp<ViewStyle>
}) {
  return (
    <View style={[{ marginRight: offset, marginBottom: offset }, style]}>
      <View pointerEvents="none" style={{ position: 'absolute', left: offset, top: offset, right: -offset, bottom: -offset, borderRadius: radius, backgroundColor: color }} />
      <View style={{ borderRadius: radius, borderWidth: border, borderColor: color, backgroundColor: bg, overflow: 'hidden' }}>{children}</View>
    </View>
  )
}

/** Plans sorted-free helper: pick a tint for index i. */
export const pick = <T,>(list: T[], i: number): T => list[i % list.length]

/** How many plans a vertical shelf shows before it collapses behind "Show all". */
export const SHELF_LIMIT = 4

/**
 * A long vertical shelf stays short: the first few plans, then a toggle for the rest. `toggle` is
 * null when everything already fits.
 */
export function useCollapsedShelf(plans: Plan[], limit = SHELF_LIMIT): { shown: Plan[]; hidden: number; open: boolean; toggle: () => void } {
  const [open, setOpen] = useState(false)
  const hidden = Math.max(0, plans.length - limit)
  return { shown: open || hidden === 0 ? plans : plans.slice(0, limit), hidden, open, toggle: () => setOpen((v) => !v) }
}

/** The "Show all 19 plans" / "Show less" row under a collapsed shelf. */
export function ShelfToggle({ shelf, color, style }: { shelf: { hidden: number; open: boolean; toggle: () => void }; color: string; style?: StyleProp<ViewStyle> }) {
  if (shelf.hidden === 0) return null
  return (
    <Pressable onPress={shelf.toggle} accessibilityRole="button" accessibilityState={{ expanded: shelf.open }}
      accessibilityLabel={shelf.open ? 'Show fewer plans' : `Show ${shelf.hidden} more plans`}
      style={[{ flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 6, paddingVertical: space.md }, style]}>
      <Text style={{ color, fontWeight: '800' }}>{shelf.open ? 'Show less' : `Show all (${shelf.hidden} more)`}</Text>
      <Ionicons name={shelf.open ? 'chevron-up' : 'chevron-down'} size={16} color={color} />
    </Pressable>
  )
}
