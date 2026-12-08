import { Pressable, Text } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, type Href } from 'expo-router'
import { readWakeAlarm } from '@/data/wakeAlarm'
import { nextWakeAlarm } from '@/domain/wakeAlarm'
import { wakeAlarmSupported } from '@/platform/wakeAlarm'
import { useQuery } from '@/state/useQuery'
import { space, useColors } from '@/ui/theme'

/** "⏰ Alarm 5:00 am" (or "Morning alarm" when off): opens the alarm page. For Home and Settings. */
export function AlarmLink({ variant = 'link' }: { variant?: 'link' | 'row' }) {
  const c = useColors()
  const { data } = useQuery((db) => readWakeAlarm(db), 'wake-alarm-link')
  if (!wakeAlarmSupported) return null
  const next = data ? nextWakeAlarm(new Date(), data) : null
  const time = next?.toLocaleTimeString(undefined, { hour: 'numeric', minute: '2-digit' })
  const status = next ? `On · ${time}` : 'Off'
  const open = () => router.push('/alarm' as Href)
  if (variant === 'row') {
    return (
      <Pressable onPress={open} accessibilityRole="button" accessibilityLabel={`Morning alarm, ${status}`}
        style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 48 }}>
        <Ionicons name="alarm-outline" size={20} color={c.primary} />
        <Text style={{ color: c.text, flex: 1, fontWeight: '600' }}>Morning alarm</Text>
        <Text style={{ color: next ? c.primary : c.muted, fontWeight: '700' }}>{status}</Text>
        <Ionicons name="chevron-forward" size={18} color={c.faint} />
      </Pressable>
    )
  }
  return (
    <Pressable onPress={open} accessibilityRole="button" accessibilityLabel={next ? `Morning alarm at ${time}` : 'Set a morning alarm'}
      style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm, minHeight: 36 }}>
      <Ionicons name={next ? 'alarm' : 'alarm-outline'} size={15} color={c.primary} />
      <Text style={{ color: c.primary, fontWeight: '700', fontSize: 13 }}>{next ? `Alarm ${time}` : 'Morning alarm'}</Text>
      <Ionicons name="chevron-forward" size={14} color={c.faint} />
    </Pressable>
  )
}
