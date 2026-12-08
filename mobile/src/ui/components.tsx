import { reduceMotion } from '@/platform/motion'
import { useEffect, useRef, useState, type ReactNode } from 'react'
import Ionicons from '@expo/vector-icons/Ionicons'
import { haptic } from '@/platform/haptics'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { ActivityIndicator, Animated, Pressable, StyleSheet, Text, TextInput, View, type DimensionValue, type StyleProp, type ViewStyle } from 'react-native'
import { percentLabel } from '@/domain/progress'
import type { Priority, Progress } from '@/domain/types'
import { radius, space, type, useColors, useDesign } from './theme'

/** Thin progress bar; an N/A subtree shows a dashed-looking empty track, like the desktop. */
export function ProgressBar({ progress, height = 6 }: { progress: Progress; height?: number }) {
  const c = useColors()
  const d = useDesign()
  const pct = progress.percent ?? 0
  const [anim] = useState(() => new Animated.Value(pct))
  useEffect(() => {
    Animated.timing(anim, { toValue: pct, duration: reduceMotion() ? 0 : 450, useNativeDriver: false }).start()
  }, [anim, pct])
  const fill = anim.interpolate({ inputRange: [0, 100], outputRange: ['0%', '100%'], extrapolate: 'clamp' })
  return (
    <View
      accessibilityRole="progressbar"
      accessibilityValue={{ min: 0, max: 100, now: progress.percent ?? undefined, text: percentLabel(progress) }}
      style={{ height, borderRadius: Math.min(height / 2, d.radius.pill), backgroundColor: c.track, overflow: 'hidden', opacity: progress.percent === null ? 0.5 : 1 }}
    >
      <Animated.View style={{ width: fill, minWidth: pct > 0 ? height : 0, height: '100%', borderRadius: height / 2, backgroundColor: pct >= 100 ? c.done : c.primary }} />
    </View>
  )
}

export function PriorityBadge({ priority }: { priority: Priority | null }) {
  const c = useColors()
  const d = useDesign()
  if (!priority) return null
  const color = priority === 'MUST' ? c.must : priority === 'SHOULD' ? c.should : c.nice
  return (
    <View style={{ flexDirection: 'row', alignItems: 'center', gap: 4, backgroundColor: c.chipOn, borderRadius: d.radius.pill, paddingHorizontal: 8, paddingVertical: 3 }}>
      <View style={{ width: 6, height: 6, borderRadius: 3, backgroundColor: color }} />
      <Text style={{ fontSize: 10, fontWeight: '700', color }}>{priority === 'MUST' ? 'Must' : priority === 'SHOULD' ? 'Should' : 'Nice'}</Text>
    </View>
  )
}

export function Button({
  title, onPress, kind = 'primary', disabled, busy, icon, style,
}: {
  title: string
  onPress: () => unknown
  kind?: 'primary' | 'secondary' | 'danger'
  disabled?: boolean
  busy?: boolean
  icon?: ReactNode
  style?: StyleProp<ViewStyle>
}) {
  const c = useColors()
  const d = useDesign()
  // a second tap before the screen re-renders with busy=true would run an async save twice: ignore taps
  // while the promise of the last one is still running
  const running = useRef(false)
  const bw = d.borderWidth
  const bg = kind === 'primary' ? c.primary : 'transparent'
  const fg = kind === 'primary' ? c.primaryText : kind === 'danger' ? c.danger : c.text
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityState={{ disabled: disabled || busy, busy }}
      disabled={disabled || busy}
      onPress={() => {
        if (running.current) return
        haptic.tap()
        const r = onPress()
        if (r && typeof (r as Promise<unknown>).finally === 'function') {
          running.current = true
          void (r as Promise<unknown>).catch(() => undefined).finally(() => { running.current = false })
        }
      }}
      style={({ pressed }) => [
        {
          transform: [{ scale: pressed ? 0.97 : 1 }],
          flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: space.sm,
          paddingVertical: space.md, paddingHorizontal: space.lg, borderRadius: d.radius.md, minHeight: 52,
          backgroundColor: bg, borderWidth: kind === 'primary' ? (d.shadow === 'hard' ? bw : 0) : bw, borderColor: kind === 'danger' ? c.danger : c.border,
          opacity: disabled ? 0.5 : pressed ? 0.85 : 1,
        },
        style,
      ]}
    >
      {busy ? <ActivityIndicator color={fg} /> : icon}
      <Text style={{ color: fg, fontWeight: '600', fontSize: 16 }}>{title}</Text>
    </Pressable>
  )
}

export function Chip({ label, on, onPress }: { label: string; on: boolean; onPress: () => void }) {
  const c = useColors()
  const d = useDesign()
  return (
    <Pressable
      accessibilityRole="radio"
      accessibilityState={{ checked: on }}
      onPress={() => {
        haptic.tap()
        onPress()
      }}
      hitSlop={6}
      style={({ pressed }) => ({
        paddingVertical: 8, paddingHorizontal: 14, borderRadius: d.radius.pill, borderWidth: d.borderWidth,
        borderColor: on ? c.primary : c.border, backgroundColor: on ? c.chipOn : 'transparent',
        transform: [{ scale: pressed ? 0.95 : 1 }],
      })}
    >
      <Text style={{ color: c.text, fontSize: 13, fontWeight: on ? '600' : '400' }}>{label}</Text>
    </Pressable>
  )
}

const OUTER_KEYS = ['margin', 'marginTop', 'marginBottom', 'marginLeft', 'marginRight', 'marginHorizontal', 'marginVertical', 'marginStart', 'marginEnd',
  'flex', 'flexGrow', 'flexShrink', 'flexBasis', 'width', 'height', 'minWidth', 'maxWidth', 'minHeight', 'maxHeight', 'alignSelf', 'position', 'top', 'left', 'right', 'bottom', 'zIndex'] as const

export function Card({ children, style }: { children: ReactNode; style?: StyleProp<ViewStyle> }) {
  const c = useColors()
  const d = useDesign()
  const base: ViewStyle = {
    backgroundColor: d.id === 'editorial' ? 'transparent' : c.card,
    borderColor: c.border,
    borderWidth: d.borderWidth,
    borderRadius: d.radius.card,
    padding: space.lg,
  }
  if (d.shadow === 'soft') {
    return <View style={[base, { elevation: 3, shadowColor: c.shadowColor, shadowOpacity: 0.12, shadowRadius: 10, shadowOffset: { width: 0, height: 4 } }, style]}>{children}</View>
  }
  if (d.shadow === 'hard') {
    // a 4px offset solid block behind the card; it overflows the wrapper, so the layout size is unchanged
    const flat = (StyleSheet.flatten(style) ?? {}) as Record<string, unknown>
    const outer: Record<string, unknown> = {}
    const inner: Record<string, unknown> = {}
    for (const k of Object.keys(flat)) {
      if ((OUTER_KEYS as readonly string[]).includes(k)) outer[k] = flat[k]
      else inner[k] = flat[k]
    }
    return (
      <View style={outer as ViewStyle}>
        <View pointerEvents="none" style={{ position: 'absolute', top: 4, left: 4, right: -4, bottom: -4, borderRadius: d.radius.card, backgroundColor: c.border }} />
        <View style={[base, inner as ViewStyle, outer.height !== undefined || outer.flex !== undefined ? { flex: 1 } : null]}>{children}</View>
      </View>
    )
  }
  return <View style={[base, style]}>{children}</View>
}

/** A section heading: small caps label, optional action on the right. */
export function SectionHeader({ title, action }: { title: string; action?: { label: string; onPress: () => void } }) {
  const c = useColors()
  return (
    <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }}>
      <Text accessibilityRole="header" style={{ ...type.overline, color: c.muted }}>{title.toUpperCase()}</Text>
      {action ? (
        <Pressable onPress={action.onPress} hitSlop={10} accessibilityRole="button">
          <Text style={{ color: c.primary, fontWeight: '700', fontSize: 13 }}>{action.label}</Text>
        </Pressable>
      ) : null}
    </View>
  )
}

export function EmptyState({ title, message, action, icon }: { title: string; message?: string; action?: ReactNode; icon?: keyof typeof Ionicons.glyphMap }) {
  const c = useColors()
  return (
    <View style={{ alignItems: 'center', justifyContent: 'center', padding: space.xl, gap: space.sm }}>
      {icon ? (
        <View style={{ width: 64, height: 64, borderRadius: 32, backgroundColor: c.chipOn, alignItems: 'center', justifyContent: 'center', marginBottom: space.xs }}>
          <Ionicons name={icon} size={28} color={c.primary} />
        </View>
      ) : null}
      <Text style={{ color: c.text, fontSize: 17, fontWeight: '600', textAlign: 'center' }}>{title}</Text>
      {message ? <Text style={{ color: c.muted, textAlign: 'center' }}>{message}</Text> : null}
      {action}
    </View>
  )
}

/** A softly pulsing placeholder block. */
export function SkeletonBlock({ width, height, radius: r = 10, style }: { width: DimensionValue; height: number; radius?: number; style?: StyleProp<ViewStyle> }) {
  const c = useColors()
  const [pulse] = useState(() => new Animated.Value(0.5))
  useEffect(() => {
    if (reduceMotion()) return // a still placeholder instead of a pulsing one
    const loop = Animated.loop(Animated.sequence([
      Animated.timing(pulse, { toValue: 1, duration: 650, useNativeDriver: true }),
      Animated.timing(pulse, { toValue: 0.5, duration: 650, useNativeDriver: true }),
    ]))
    loop.start()
    return () => loop.stop()
  }, [pulse])
  return <Animated.View style={[{ width, height, borderRadius: r, backgroundColor: c.track, opacity: pulse }, style]} />
}

/** Loading state: the rough shape of a page instead of a spinner, so screens feel instant. */
export function Loading() {
  const c = useColors()
  return (
    <View style={{ flex: 1, backgroundColor: c.bg, padding: space.lg, gap: space.lg }} accessibilityLabel="Loading" accessibilityRole="progressbar">
      <SkeletonBlock width="55%" height={26} />
      <SkeletonBlock width="100%" height={150} radius={radius.lg} />
      <View style={{ flexDirection: 'row', gap: space.md }}>
        <SkeletonBlock width={110} height={150} radius={radius.card} />
        <SkeletonBlock width={110} height={150} radius={radius.card} />
        <SkeletonBlock width={110} height={150} radius={radius.card} />
      </View>
      <SkeletonBlock width="80%" height={16} />
      <SkeletonBlock width="65%" height={16} />
    </View>
  )
}

export function ErrorText({ message }: { message: string | null }) {
  const c = useColors()
  if (!message) return null
  return (
    <View accessibilityRole="alert" style={{ flexDirection: 'row', alignItems: 'flex-start', gap: space.sm, padding: space.md, borderRadius: radius.md, borderLeftWidth: 3, borderLeftColor: c.danger, backgroundColor: c.chipOn }}>
      <Ionicons name="alert-circle" size={18} color={c.danger} style={{ marginTop: 1 }} />
      <Text selectable style={{ color: c.danger, flex: 1 }}>{message}</Text>
    </View>
  )
}

/** The one search field of the app (Plans, Books, Saved): a pill with a clear button. */
export function SearchField({ value, onChangeText, placeholder, label, autoFocus }: {
  value: string
  onChangeText: (text: string) => void
  placeholder: string
  /** spoken name; defaults to the placeholder */
  label?: string
  autoFocus?: boolean
}) {
  const c = useColors()
  const d = useDesign()
  return (
    <View style={{ flex: 1, flexDirection: 'row', alignItems: 'center', gap: space.sm, minHeight: 46, backgroundColor: c.card, borderRadius: d.radius.pill, borderWidth: 1, borderColor: c.border, paddingHorizontal: space.lg }}>
      <Ionicons name="search" size={18} color={c.muted} />
      <TextInput value={value} onChangeText={onChangeText} placeholder={placeholder} placeholderTextColor={c.faint} autoFocus={autoFocus}
        style={{ flex: 1, color: c.text, paddingVertical: 10, fontSize: 15 }} accessibilityLabel={label ?? placeholder} autoCorrect={false} returnKeyType="search" />
      {value ? (
        <Pressable onPress={() => onChangeText('')} hitSlop={10} accessibilityRole="button" accessibilityLabel="Clear search">
          <Ionicons name="close-circle" size={18} color={c.faint} />
        </Pressable>
      ) : null}
    </View>
  )
}

/** A labelled header button: a clear target instead of a bare glyph. `primary` is the screen's main action. */
export function HeaderAction({ icon, label, onPress, primary, accessibilityLabel }: {
  icon: keyof typeof Ionicons.glyphMap
  label: string
  onPress: () => void
  primary?: boolean
  accessibilityLabel?: string
}) {
  const c = useColors()
  const d = useDesign()
  return (
    <Pressable
      onPress={() => {
        haptic.tap()
        onPress()
      }}
      hitSlop={6}
      accessibilityRole="button"
      accessibilityLabel={accessibilityLabel ?? label}
      style={({ pressed }) => ({
        flexDirection: 'row', alignItems: 'center', gap: 4, minHeight: 36, paddingHorizontal: 12, borderRadius: d.radius.pill,
        backgroundColor: primary ? c.primary : 'transparent', borderWidth: primary ? 0 : 1, borderColor: c.border,
        transform: [{ scale: pressed ? 0.96 : 1 }],
      })}
    >
      <Ionicons name={icon} size={18} color={primary ? c.primaryText : c.text} />
      <Text style={{ color: primary ? c.primaryText : c.text, fontWeight: '700', fontSize: 13 }}>{label}</Text>
    </Pressable>
  )
}

/**
 * The top of both Library screens (Books and Articles): one layout, so switching between them does
 * not make the title or the Add button jump. Extra icon buttons sit left of Add, which stays last.
 */
export function LibraryHeader({ title, active, onSwitch, onAdd, addLabel, extras }: {
  title: string
  active: 'books' | 'saved'
  onSwitch: (to: 'books' | 'saved') => void
  onAdd: () => void
  addLabel: string
  extras?: ReactNode
}) {
  const c = useColors()
  const insets = useSafeAreaInsets()
  return (
    <View style={{ paddingTop: insets.top + space.md, paddingHorizontal: space.lg, paddingBottom: space.sm, gap: space.sm }}>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm, minHeight: 44 }}>
        <Text style={{ ...type.display, color: c.text, flex: 1 }} numberOfLines={1} accessibilityRole="header">{title}</Text>
        {extras}
        <HeaderAction icon="add" label="Add" accessibilityLabel={addLabel} primary onPress={onAdd} />
      </View>
      <LibrarySwitch active={active} onSwitch={onSwitch} />
    </View>
  )
}

/** Library = books and saved articles: a two-way switch shown at the top of both screens. */
export function LibrarySwitch({ active, onSwitch }: { active: 'books' | 'saved'; onSwitch: (to: 'books' | 'saved') => void }) {
  const c = useColors()
  const d = useDesign()
  const seg = (key: 'books' | 'saved', label: string, iconName: keyof typeof Ionicons.glyphMap) => {
    const on = active === key
    return (
      <Pressable
        key={key}
        onPress={() => { if (!on) { haptic.tap(); onSwitch(key) } }}
        accessibilityRole="tab"
        accessibilityState={{ selected: on }}
        style={{ flex: 1, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 6, minHeight: 40, borderRadius: d.radius.pill, backgroundColor: on ? c.card : 'transparent', elevation: on ? 1 : 0 }}
      >
        <Ionicons name={iconName} size={16} color={on ? c.primary : c.muted} />
        <Text style={{ color: on ? c.text : c.muted, fontWeight: on ? '800' : '600', fontSize: 14 }}>{label}</Text>
      </Pressable>
    )
  }
  return (
    <View accessibilityRole="tablist" style={{ flexDirection: 'row', padding: 3, borderRadius: d.radius.pill, backgroundColor: c.track }}>
      {seg('books', 'Books', 'bookmarks-outline')}
      {seg('saved', 'Articles', 'newspaper-outline')}
    </View>
  )
}
