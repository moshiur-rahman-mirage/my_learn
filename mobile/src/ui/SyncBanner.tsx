import { ActivityIndicator, Text, View } from 'react-native'
import { ProgressRing } from './ProgressRing'
import { useSync } from '@/sync/useSync'
import { radius, space, useColors } from './theme'

/** "Syncing… 2,000 received" while a sync runs, so growing totals make sense. */
export function SyncBanner() {
  const c = useColors()
  const running = useSync((s) => s.running)
  const progress = useSync((s) => s.progress)
  if (!running) return null
  const received = progress?.received ?? 0
  const toSend = progress?.toSend ?? 0
  const sent = progress?.sent ?? 0
  const pushing = toSend > 0 && (progress?.pages ?? 0) === 0
  const detail = pushing
    ? `Sending ${sent.toLocaleString()} of ${toSend.toLocaleString()} changes`
    : progress
      ? `${received.toLocaleString()} changes received · page ${progress.pages}${progress.more ? ' · more pages coming' : ''}`
      : 'Contacting your computer…'
  return (
    <View
      accessibilityLiveRegion="polite"
      style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm, padding: space.md, borderRadius: radius.md, backgroundColor: c.chipOn }}
    >
      {pushing
        ? <ProgressRing fraction={sent / toSend} label="Sending changes to your computer" />
        : <ActivityIndicator color={c.primary} />}
      <Text style={{ color: c.text, flex: 1 }}>{detail}</Text>
    </View>
  )
}
