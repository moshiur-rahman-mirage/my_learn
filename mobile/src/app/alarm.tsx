import { ScrollView, View } from 'react-native'
import { WakeAlarmSettings } from '@/ui/WakeAlarmSettings'
import { radius, space, useColors } from '@/ui/theme'

/** Morning alarm: its own page (from Home and Settings), not a long section inside Settings. */
export default function AlarmScreen() {
  const c = useColors()
  return (
    <ScrollView contentContainerStyle={{ padding: space.lg, paddingBottom: space.xl * 2 }}>
      <View style={{ backgroundColor: c.card, borderRadius: radius.card, borderWidth: 1, borderColor: c.border, padding: space.lg, gap: space.lg }}>
        <WakeAlarmSettings />
      </View>
    </ScrollView>
  )
}
