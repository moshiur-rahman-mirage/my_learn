import { Pressable, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router } from 'expo-router'
import type { SearchHit } from '@/data/search'
import { PlanCover } from './PlanCover'
import { radius, space, type, useColors } from './theme'

/** One search result: a topic or note, where it lives, and the matching words highlighted. */
export function SearchHitRow({ hit }: { hit: SearchHit }) {
  const c = useColors()
  return (
    <Pressable
      onPress={() => router.push({ pathname: '/item/[id]', params: { id: String(hit.itemId) } })}
      accessibilityRole="button"
      style={({ pressed }) => ({
        flexDirection: 'row', gap: space.md, backgroundColor: c.card, borderColor: c.border, borderWidth: 1,
        borderRadius: radius.card, padding: space.md, opacity: pressed ? 0.85 : 1,
      })}
    >
      <PlanCover name={hit.planName} width={34} height={46} />
      <View style={{ flex: 1, gap: 4 }}>
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.xs }}>
          {hit.checkable ? (
            <Ionicons name={hit.completed ? 'checkmark-circle' : 'ellipse-outline'} size={16} color={hit.completed ? c.done : c.faint} />
          ) : null}
          <Text style={{ ...type.bookTitle, fontSize: 15, lineHeight: 20, color: c.text, flexShrink: 1 }}>{hit.name}</Text>
        </View>
        <Text style={{ ...type.caption, color: c.muted }} numberOfLines={1}>
          {[hit.planName, ...hit.path].join(' › ')}{hit.planArchived ? ' · archived' : ''}
        </Text>
        {hit.snippet.length ? (
          <Text style={{ color: c.muted, fontSize: 13, lineHeight: 19 }} numberOfLines={3}>
            {hit.matchedIn === 'note' ? <Text style={{ fontStyle: 'italic' }}>note: </Text> : null}
            {hit.snippet.map((s, i) => (
              <Text key={i} style={s.hit ? { color: c.text, fontWeight: '700', backgroundColor: c.chipOn } : undefined}>{s.text}</Text>
            ))}
          </Text>
        ) : null}
      </View>
    </Pressable>
  )
}
