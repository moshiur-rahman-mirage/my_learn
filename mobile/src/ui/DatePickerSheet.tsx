import { useState } from 'react'
import { Modal, Pressable, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { formatDay, today } from '@/domain/dates'
import { haptic } from '@/platform/haptics'
import { space, useColors, useDesign } from './theme'

// Monday..Sunday in the phone's language (2024-01-01 was a Monday)
const WEEKDAYS = Array.from({ length: 7 }, (_, i) => new Date(2024, 0, 1 + i).toLocaleDateString(undefined, { weekday: 'narrow' }))

/** "7 Jan 2027" for a yyyy-MM-dd day, in the phone's language. */
export function dayLabel(day: string): string {
  const [y, m, d] = day.split('-').map(Number)
  return new Date(y, m - 1, d).toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' })
}

/**
 * A month calendar in a bottom sheet: pick a day instead of typing yyyy-MM-dd.
 * Days before `min` are shown but can't be picked.
 */
export function DatePickerSheet({ visible, value, min, onPick, onClose }: {
  visible: boolean
  /** yyyy-MM-dd or empty */
  value: string
  min?: string
  onPick: (day: string) => void
  onClose: () => void
}) {
  const c = useColors()
  const d = useDesign()
  const insets = useSafeAreaInsets()
  const start = value || today()
  const [month, setMonth] = useState(() => ({ y: Number(start.slice(0, 4)), m: Number(start.slice(5, 7)) - 1 }))
  const first = new Date(month.y, month.m, 1)
  const lead = (first.getDay() + 6) % 7 // Monday first
  const days = new Date(month.y, month.m + 1, 0).getDate()
  const cells: (string | null)[] = [...Array<null>(lead).fill(null), ...Array.from({ length: days }, (_, i) => formatDay(new Date(month.y, month.m, i + 1)))]
  while (cells.length % 7) cells.push(null)
  const shift = (n: number) => {
    haptic.tap()
    const t = new Date(month.y, month.m + n, 1)
    setMonth({ y: t.getFullYear(), m: t.getMonth() })
  }
  const now = today()
  return (
    <Modal visible={visible} transparent animationType="slide" onRequestClose={onClose} statusBarTranslucent>
      <Pressable style={{ flex: 1, backgroundColor: 'rgba(0,0,0,0.4)' }} onPress={onClose} accessibilityLabel="Close calendar" />
      <View style={{ backgroundColor: c.card, borderTopLeftRadius: 24, borderTopRightRadius: 24, padding: space.lg, paddingBottom: insets.bottom + space.lg, gap: space.md }}>
        <View style={{ flexDirection: 'row', alignItems: 'center' }}>
          <Pressable onPress={() => shift(-1)} hitSlop={10} accessibilityRole="button" accessibilityLabel="Previous month" style={{ width: 44, height: 44, alignItems: 'center', justifyContent: 'center' }}>
            <Ionicons name="chevron-back" size={22} color={c.text} />
          </Pressable>
          <Text accessibilityRole="header" style={{ flex: 1, textAlign: 'center', color: c.text, fontSize: 17, fontWeight: '700' }}>
            {first.toLocaleDateString(undefined, { month: 'long', year: 'numeric' })}
          </Text>
          <Pressable onPress={() => shift(1)} hitSlop={10} accessibilityRole="button" accessibilityLabel="Next month" style={{ width: 44, height: 44, alignItems: 'center', justifyContent: 'center' }}>
            <Ionicons name="chevron-forward" size={22} color={c.text} />
          </Pressable>
        </View>
        <View style={{ flexDirection: 'row' }}>
          {WEEKDAYS.map((w, i) => <Text key={i} style={{ flex: 1, textAlign: 'center', color: c.muted, fontSize: 12, fontWeight: '700' }}>{w}</Text>)}
        </View>
        <View style={{ flexDirection: 'row', flexWrap: 'wrap' }}>
          {cells.map((day, i) => {
            if (!day) return <View key={`e${i}`} style={{ width: `${100 / 7}%`, height: 44 }} />
            const on = day === value
            const disabled = !!min && day < min
            return (
              <Pressable
                key={day}
                disabled={disabled}
                onPress={() => { haptic.tap(); onPick(day); onClose() }}
                accessibilityRole="button"
                accessibilityState={{ selected: on, disabled }}
                accessibilityLabel={dayLabel(day)}
                style={{ width: `${100 / 7}%`, height: 44, alignItems: 'center', justifyContent: 'center' }}
              >
                <View style={{
                  width: 38, height: 38, borderRadius: d.radius.pill === 999 ? 19 : d.radius.sm, alignItems: 'center', justifyContent: 'center',
                  backgroundColor: on ? c.primary : 'transparent', borderWidth: day === now && !on ? 1 : 0, borderColor: c.primary,
                }}>
                  <Text style={{ color: on ? c.primaryText : disabled ? c.faint : c.text, fontWeight: on || day === now ? '800' : '500' }}>{Number(day.slice(8))}</Text>
                </View>
              </Pressable>
            )
          })}
        </View>
      </View>
    </Modal>
  )
}
