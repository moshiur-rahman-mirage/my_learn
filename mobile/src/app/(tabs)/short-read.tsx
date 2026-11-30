import { useEffect, useRef, useState } from 'react'
import { Pressable, ScrollView, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router } from 'expo-router'
import { loadUnreadShortReads } from '@/data/shortRead'
import { recommendRandomShortReads, type ShortReadCandidate } from '@/domain/shortRead'
import { useQuery } from '@/state/useQuery'
import { Card, EmptyState, ErrorText, Loading } from '@/ui/components'
import { radius, space, useColors } from '@/ui/theme'

const openReader = (id: number) => router.push({ pathname: '/read/[id]', params: { id: String(id) } })

export default function ShortReadScreen() {
  const c = useColors()
  const [minutes, setMinutes] = useState(15)
  const [refreshVersion, setRefreshVersion] = useState(0)
  const [recommendations, setRecommendations] = useState<ShortReadCandidate[]>([])
  const firstItemId = useRef<number | null>(null)
  const { data, error } = useQuery(loadUnreadShortReads, 'short-read')

  useEffect(() => {
    if (!data) return
    const next = recommendRandomShortReads(data, minutes, firstItemId.current)
    firstItemId.current = next[0]?.itemId ?? null
    setRecommendations(next)
  }, [data, minutes, refreshVersion])

  if (!data) return error ? <ErrorText message={error} /> : <Loading />
  const totalMinutes = recommendations.reduce((total, item) => total + item.minutes, 0)

  return (
    <ScrollView
      style={{ flex: 1, backgroundColor: c.bg }}
      contentContainerStyle={{ padding: space.lg, gap: space.lg, paddingBottom: space.xl * 2 }}
    >
      {data.length === 0 ? (
        <Card style={{ padding: space.lg }}>
          <EmptyState
            title="All caught up"
            message="New or updated notes will appear here."
            action={<Ionicons name="checkmark-done" size={28} color={c.primary} />}
          />
        </Card>
      ) : (
        <>
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.lg, borderRadius: radius.card, backgroundColor: c.chipOn }}>
            <View style={{ width: 48, height: 48, borderRadius: 16, backgroundColor: c.card, alignItems: 'center', justifyContent: 'center' }}>
              <Ionicons name="library-outline" size={23} color={c.primary} />
            </View>
            <View style={{ flex: 1, gap: 3 }}>
              <Text style={{ color: c.text, fontWeight: '800' }}>Read with the time you have</Text>
              <Text style={{ color: c.muted, fontSize: 12 }}>A steady set of unread notes sized to your time.</Text>
            </View>
          </View>

          <Card style={{ gap: space.xs, paddingHorizontal: space.lg, paddingVertical: space.md }}>
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm }}>
              <Ionicons name="time-outline" size={20} color={c.text} />
              <Text style={{ color: c.text, fontWeight: '800', flex: 1 }}>Time available</Text>
              <Text style={{ color: c.primary, fontWeight: '800' }}>{minutes} min</Text>
            </View>
            <BudgetSlider value={minutes} onChange={setMinutes} />
            <Pressable
              onPress={() => setRefreshVersion((version) => version + 1)}
              disabled={data.length === 0}
              accessibilityRole="button"
              accessibilityLabel="Refresh picks"
              style={({ pressed }) => ({ flexDirection: 'row', alignItems: 'center', alignSelf: 'flex-end', gap: space.xs, padding: space.sm, opacity: pressed ? 0.65 : 1 })}
            >
              <Ionicons name="shuffle" size={18} color={c.primary} />
              <Text style={{ color: c.primary, fontWeight: '700' }}>Refresh picks</Text>
            </Pressable>
          </Card>

          {recommendations.length === 0 ? (
            <Card style={{ padding: space.lg }}>
              <EmptyState
                title="No short notes available"
                message={`No unread note fits within ${minutes} minutes.`}
                action={<Ionicons name="timer-outline" size={26} color={c.muted} />}
              />
            </Card>
          ) : (
            <View style={{ gap: space.sm }}>
              <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }}>
                <Text style={{ color: c.text, fontSize: 18, fontWeight: '800' }}>Picked for you</Text>
                <View style={{ paddingHorizontal: 10, paddingVertical: 5, borderRadius: radius.pill, backgroundColor: c.chipOn }}>
                  <Text style={{ color: c.primary, fontWeight: '800' }}>{recommendations.length}</Text>
                </View>
              </View>
              <Text style={{ color: c.muted, fontSize: 13 }}>{totalMinutes} of {minutes} minutes planned</Text>
              {recommendations.map((item) => (
                <Pressable
                  key={item.itemId}
                  onPress={() => openReader(item.itemId)}
                  accessibilityRole="button"
                  accessibilityLabel={`Read ${item.name}, ${item.minutes} minutes, ${item.wordCount} words`}
                  style={({ pressed }) => ({ flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.md, borderRadius: radius.card, borderWidth: 1, borderColor: c.border, backgroundColor: c.card, opacity: pressed ? 0.8 : 1 })}
                >
                  <View style={{ width: 44, height: 44, borderRadius: 15, backgroundColor: c.chipOn, alignItems: 'center', justifyContent: 'center' }}>
                    <Ionicons name="book-outline" size={21} color={c.primary} />
                  </View>
                  <View style={{ flex: 1, gap: 4 }}>
                    <Text style={{ color: c.text, fontSize: 15, fontWeight: '800' }} numberOfLines={2}>{item.name}</Text>
                    <Text style={{ color: c.muted, fontSize: 12 }} numberOfLines={1}>
                      {item.planName}{item.parentName ? ` · ${item.parentName}` : ''}
                    </Text>
                    <Text style={{ color: c.primary, fontSize: 12, fontWeight: '700' }}>{item.minutes} min · {item.wordCount.toLocaleString()} words</Text>
                  </View>
                  <Ionicons name="arrow-forward" size={19} color={c.faint} />
                </Pressable>
              ))}
            </View>
          )}
        </>
      )}
      <ErrorText message={error} />
    </ScrollView>
  )
}

function BudgetSlider({ value, onChange }: { value: number; onChange: (value: number) => void }) {
  const c = useColors()
  const [width, setWidth] = useState(0)
  const fraction = (value - 5) / 25
  const update = (x: number) => {
    if (width <= 0) return
    const step = Math.round(Math.max(0, Math.min(1, x / width)) * 5)
    onChange(5 + step * 5)
  }

  return (
    <View onLayout={(event) => setWidth(event.nativeEvent.layout.width)} style={{ height: 40, justifyContent: 'center' }}>
      <View
        onStartShouldSetResponder={() => true}
        onMoveShouldSetResponder={() => true}
        onResponderGrant={(event) => update(event.nativeEvent.locationX)}
        onResponderMove={(event) => update(event.nativeEvent.locationX)}
        accessibilityRole="adjustable"
        accessibilityLabel="Reading time available"
        accessibilityValue={{ min: 5, max: 30, now: value, text: `${value} minutes` }}
        accessibilityActions={[{ name: 'increment' }, { name: 'decrement' }]}
        onAccessibilityAction={(event) => {
          if (event.nativeEvent.actionName === 'increment') onChange(Math.min(30, value + 5))
          if (event.nativeEvent.actionName === 'decrement') onChange(Math.max(5, value - 5))
        }}
        style={{ height: 32, justifyContent: 'center' }}
      >
        <View pointerEvents="none" style={{ height: 4, borderRadius: 2, backgroundColor: c.track }}>
          <View style={{ width: `${fraction * 100}%`, height: 4, borderRadius: 2, backgroundColor: c.primary }} />
        </View>
        <View pointerEvents="none" style={{ position: 'absolute', left: `${fraction * 100}%`, width: 22, height: 22, marginLeft: -11, borderRadius: 11, backgroundColor: c.primary, elevation: 2 }} />
      </View>
    </View>
  )
}
