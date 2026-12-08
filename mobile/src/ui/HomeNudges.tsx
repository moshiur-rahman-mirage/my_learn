import { useState } from 'react'
import { Pressable, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, type Href } from 'expo-router'
import { readBackupStatus } from '@/data/backupReminder'
import { ageLabel } from '@/domain/backupReminder'
import { useQuery } from '@/state/useQuery'
import { radius, space, useColors } from '@/ui/theme'
import { AlarmLink } from '@/ui/AlarmLink'

/** Under Home: a gentle backup nudge when the last snapshot is older than the chosen interval, and a link to the weekly review. */
export function HomeNudges() {
  const c = useColors()
  const { data } = useQuery(async (db) => readBackupStatus(db), 'backup-nudge')
  const [hidden, setHidden] = useState(false)
  const showNudge = !!data && data.due && !hidden
  return (
    <View style={{ paddingHorizontal: space.lg, paddingTop: space.xs, gap: space.xs }}>
      {showNudge ? (
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm, padding: space.sm, paddingLeft: space.md, borderRadius: radius.card, backgroundColor: c.chipOn, borderWidth: 1, borderColor: c.border }}>
          <Ionicons name="cube-outline" size={18} color={c.primary} />
          <Pressable onPress={() => router.push('/settings')} accessibilityRole="button" style={{ flex: 1, minHeight: 44, justifyContent: 'center' }}>
            <Text style={{ color: c.text, fontWeight: '700', fontSize: 13 }}>Time for a snapshot</Text>
            <Text style={{ color: c.muted, fontSize: 12 }}>{data.last ? `Last one was ${ageLabel(data.last, new Date())}. ` : 'You have not saved one yet. '}Tap to back up.</Text>
          </Pressable>
          <Pressable onPress={() => setHidden(true)} hitSlop={8} accessibilityRole="button" accessibilityLabel="Remind me later" style={{ width: 44, height: 44, alignItems: 'center', justifyContent: 'center' }}>
            <Ionicons name="close" size={18} color={c.faint} />
          </Pressable>
        </View>
      ) : null}
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.lg }}>
      <Pressable onPress={() => router.push('/weekly-review' as Href)} accessibilityRole="button" accessibilityLabel="Open the weekly review"
        style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm, minHeight: 36, alignSelf: 'flex-start' }}>
        <Ionicons name="stats-chart-outline" size={15} color={c.primary} />
        <Text style={{ color: c.primary, fontWeight: '700', fontSize: 13 }}>Weekly review</Text>
        <Ionicons name="chevron-forward" size={14} color={c.faint} />
      </Pressable>
      <AlarmLink />
      </View>
    </View>
  )
}
