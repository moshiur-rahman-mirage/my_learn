import { Pressable, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { usePathname } from 'expo-router'
import { currentItem } from '@/domain/readQueue'
import { nextInQueue, previousInQueue, stopQueue, useReadQueue } from '@/platform/readQueue'
import { useListening } from '@/platform/speech'
import { radius, space, type, useColors } from './theme'

/** Screens that give the display to a book or the audiobook player. */
const hiddenOn = (pathname: string) => pathname === '/wake-alarm' || pathname.startsWith('/book/') || pathname.startsWith('/audio/')

/**
 * Slim bar for the read-aloud queue ("Play all" in Saved): which article is speaking, previous / next /
 * stop. It sits in the root layout's column like the audiobook mini player.
 */
export function ReadQueueBar() {
  const pathname = usePathname()
  const c = useColors()
  const q = useReadQueue()
  const starting = useListening((s) => s.starting)
  const item = currentItem(q)
  if (!item || hiddenOn(pathname)) return null
  const button = (name: keyof typeof Ionicons.glyphMap, label: string, onPress: () => void, disabled = false) => (
    <Pressable onPress={onPress} disabled={disabled} accessibilityState={{ disabled: !!disabled }} hitSlop={8} accessibilityRole="button" accessibilityLabel={label} style={{ opacity: disabled ? 0.3 : 1 }}>
      <Ionicons name={name} size={28} color={c.primary} />
    </Pressable>
  )
  return (
    <View style={{ backgroundColor: c.card, borderTopWidth: 1, borderTopColor: c.border }}>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, paddingHorizontal: space.lg, paddingVertical: space.sm }}>
        <View style={{ width: 36, height: 36, borderRadius: radius.sm ?? 6, backgroundColor: c.primary, alignItems: 'center', justifyContent: 'center' }}>
          <Ionicons name="volume-high" size={20} color={c.primaryText} />
        </View>
        <View style={{ flex: 1 }} accessibilityLiveRegion="polite">
          <Text numberOfLines={1} style={{ ...type.body, color: c.text, fontWeight: '700' }}>{item.title}</Text>
          <Text numberOfLines={1} style={{ ...type.caption, color: c.muted }}>{starting ? 'Preparing voice…' : 'Reading aloud'} · {q.index + 1} of {q.items.length}</Text>
        </View>
        {button('play-skip-back', 'Previous article', previousInQueue, q.index === 0)}
        {button('play-skip-forward', 'Next article', nextInQueue)}
        <Pressable onPress={stopQueue} hitSlop={4} accessibilityRole="button" accessibilityLabel="Stop reading aloud"
          style={{ width: 44, height: 44, alignItems: 'center', justifyContent: 'center' }}>
          <Ionicons name="close" size={24} color={c.faint} />
        </Pressable>
      </View>
    </View>
  )
}
