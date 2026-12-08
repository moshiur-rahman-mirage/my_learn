import { Pressable, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, usePathname, type Href } from 'expo-router'
import { togglePlay, unloadAudio, useAudio } from '@/data/audioPlayer'
import { haptic } from '@/platform/haptics'
import { formatLeft } from '@/domain/audio'
import { radius, space, type, useColors } from './theme'

/** Screens that give the display to reading or to the full player. */
const hiddenOn = (pathname: string) => pathname === '/wake-alarm' || pathname.startsWith('/read/') || pathname.startsWith('/book/') || pathname.startsWith('/audio/')

/**
 * The audiobook that is loaded, as a slim bar between the screen and the tab bar (it sits in the root
 * layout's column, so floating cards such as Home's “Continue” card end up above it instead of under it).
 */
export function MiniPlayer() {
  const pathname = usePathname()
  const c = useColors()
  const bookId = useAudio((s) => s.bookId)
  const title = useAudio((s) => s.title)
  const playing = useAudio((s) => s.playing)
  const pct = useAudio((s) => (s.durationMs > 0 ? Math.round((s.positionMs / s.durationMs) * 100) : 0))
  const left = useAudio((s) => Math.round((s.durationMs - s.positionMs) / 60_000) * 60_000)
  if (!bookId || hiddenOn(pathname)) return null
  return (
    <View style={{ backgroundColor: c.card, borderTopWidth: 1, borderTopColor: c.border }}>
      <View accessibilityRole="progressbar" accessibilityLabel="Audiobook progress" accessibilityValue={{ min: 0, max: 100, now: pct }} style={{ height: 2, backgroundColor: c.track }}>
        <View style={{ height: 2, width: `${pct}%`, backgroundColor: c.primary, borderTopRightRadius: 2, borderBottomRightRadius: 2 }} />
      </View>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, paddingHorizontal: space.lg, paddingVertical: space.sm }}>
        <Pressable onPress={() => router.push(`/audio/${bookId}` as Href)} accessibilityRole="button" accessibilityLabel={`Now playing ${title}. Open the player`}
          style={{ flex: 1, flexDirection: 'row', alignItems: 'center', gap: space.md }}>
          <View style={{ width: 36, height: 36, borderRadius: radius.sm ?? 6, backgroundColor: c.primary, alignItems: 'center', justifyContent: 'center' }}>
            <Ionicons name="headset" size={20} color={c.primaryText} />
          </View>
          <View style={{ flex: 1 }}>
            <Text numberOfLines={1} style={{ ...type.body, color: c.text, fontWeight: '700' }}>{title}</Text>
            <Text numberOfLines={1} style={{ ...type.caption, color: c.muted }}>{formatLeft(left)}</Text>
          </View>
        </Pressable>
        <Pressable onPress={() => { haptic.tap(); togglePlay() }} hitSlop={8} accessibilityRole="button" accessibilityLabel={playing ? 'Pause' : 'Play'}
          style={({ pressed }) => ({ transform: [{ scale: pressed ? 0.9 : 1 }] })}>
          <Ionicons name={playing ? 'pause-circle' : 'play-circle'} size={38} color={c.primary} />
        </Pressable>
        <Pressable onPress={unloadAudio} hitSlop={4} accessibilityRole="button" accessibilityLabel="Stop and close the player"
          style={{ width: 44, height: 44, alignItems: 'center', justifyContent: 'center' }}>
          <Ionicons name="close" size={22} color={c.faint} />
        </Pressable>
      </View>
    </View>
  )
}
