import { useEffect, useState } from 'react'
import { ActivityIndicator, Pressable, ScrollView, Text, View, useWindowDimensions } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router } from 'expo-router'
import { useDb } from '@/db/DbProvider'
import { readAmong, type ShortReadKind } from '@/data/shortRead'
import type { ShortReadCandidate } from '@/domain/shortRead'
import { useShortReadPicks } from '@/state/shortReadPicks'
import { useQuery } from '@/state/useQuery'
import { Card, EmptyState, ErrorText, Loading } from '@/ui/components'
import { ArticleCover } from '@/ui/PlanCover'
import { radius, SERIF_TEXT, space, type, useColors } from '@/ui/theme'

const openReader = (id: number) => router.push({ pathname: '/read/[id]', params: { id: String(id) } })

/**
 * Daily Three: three random unread notes as cards you swipe through. They stay the same while
 * you come and go; the shuffle button swaps them for three others.
 */
export default function ShortReadScreen() {
  const db = useDb()
  const c = useColors()
  const { width } = useWindowDimensions()
  const [kind, setKind] = useState<ShortReadKind>('unread')
  const picks = useShortReadPicks((s) => (kind === 'read' ? s.rereads : s.picks))
  const ensurePicks = useShortReadPicks((s) => s.ensurePicks)
  const refreshPicks = useShortReadPicks((s) => s.refreshPicks)
  const [refreshing, setRefreshing] = useState(false)
  const [error, setError] = useState<string | null>(null)
  // the page dot belongs to one kind of list; switching kind starts again at 0 (no effect needed)
  const [pageAt, setPageAt] = useState({ kind, page: 0 })
  const page = pageAt.kind === kind ? pageAt.page : 0
  const setPage = (n: number) => setPageAt({ kind, page: n })

  useEffect(() => {
    ensurePicks(db, kind).catch((e: unknown) => setError(e instanceof Error ? e.message : String(e)))
  }, [db, ensurePicks, kind])

  // which picks are still unread (three ids: cheap), so finished ones show a tick
  const ids = (picks ?? []).map((p) => p.itemId)
  const { data: readIds } = useQuery((d) => readAmong(d, ids), `short-read-read:${ids.join(',')}`)

  const refresh = async () => {
    setRefreshing(true)
    setError(null)
    try {
      await refreshPicks(db, kind)
      setPage(0)
    } catch (e) {
      setError(e instanceof Error ? e.message : String(e))
    } finally {
      setRefreshing(false)
    }
  }

  if (!picks) return error ? <ErrorText message={error} /> : <Loading />
  const reviewing = kind === 'read'
  const readCount = readIds ? picks.filter((p) => readIds.has(p.itemId)).length : 0
  const totalMinutes = picks.reduce((sum, p) => sum + p.minutes, 0)
  // the next card peeks in at the right edge, so it's clear there is more to swipe to
  const cardWidth = width - space.lg * 2 - 28
  const gap = space.md

  return (
    <View style={{ flex: 1, backgroundColor: c.bg }}>
      <View style={{ flexDirection: 'row', alignItems: 'flex-end', gap: space.md, paddingHorizontal: space.lg, paddingTop: space.sm, paddingBottom: space.lg }}>
        <View style={{ flex: 1, gap: 4 }}>
          <Text style={{ ...type.overline, color: c.primary }}>{reviewing ? 'READ AGAIN' : 'DAILY THREE'}</Text>
          <Text style={{ ...type.title, color: c.text }}>
            {picks.length === 0 ? (reviewing ? 'Nothing read yet' : 'You’re all caught up') : `${picks.length} pick${picks.length === 1 ? '' : 's'} · about ${totalMinutes} min`}
          </Text>
          {picks.length > 0 ? (
            <Text style={{ ...type.caption, color: c.muted }}>{readCount} of {picks.length} read · swipe to browse</Text>
          ) : null}
        </View>
        <Pressable onPress={() => void refresh()} disabled={refreshing} accessibilityRole="button" accessibilityLabel="Refresh picks"
          style={({ pressed }) => ({
            flexDirection: 'row', alignItems: 'center', gap: 6, height: 40, paddingHorizontal: 14, borderRadius: radius.pill,
            backgroundColor: c.chipOn, opacity: pressed ? 0.7 : 1,
          })}>
          {refreshing ? <ActivityIndicator size="small" color={c.primary} /> : <Ionicons name="shuffle" size={18} color={c.primary} />}
          <Text style={{ color: c.primary, fontWeight: '800' }}>Refresh picks</Text>
        </Pressable>
      </View>

      <View style={{ flexDirection: 'row', gap: space.xs, marginHorizontal: space.lg, marginBottom: space.lg, padding: 4, borderRadius: radius.pill, backgroundColor: c.track }} accessibilityRole="radiogroup">
        {([['unread', 'Unread'], ['read', 'Read']] as const).map(([value, label]) => {
          const on = kind === value
          return (
            <Pressable key={value} onPress={() => setKind(value)} accessibilityRole="radio" accessibilityState={{ checked: on }}
              style={{ flex: 1, height: 36, alignItems: 'center', justifyContent: 'center', borderRadius: radius.pill, backgroundColor: on ? c.card : 'transparent' }}>
              <Text style={{ color: on ? c.primary : c.muted, fontWeight: '800' }}>{label}</Text>
            </Pressable>
          )
        })}
      </View>

      {picks.length === 0 ? (
        <View style={{ paddingHorizontal: space.lg }}>
          <Card style={{ padding: space.lg }}>
            <EmptyState icon="book-outline"
              title={reviewing ? 'No read notes yet' : 'Nothing unread'}
              message={reviewing ? 'Notes you finish reading will show up here.' : 'New or updated notes will appear here.'}
              action={<Ionicons name="checkmark-done" size={28} color={c.primary} />}
            />
          </Card>
        </View>
      ) : (
        <>
          <ScrollView
            horizontal
            showsHorizontalScrollIndicator={false}
            snapToInterval={cardWidth + gap}
            decelerationRate="fast"
            disableIntervalMomentum
            contentContainerStyle={{ paddingHorizontal: space.lg, gap }}
            onMomentumScrollEnd={(e) => setPage(Math.round(e.nativeEvent.contentOffset.x / (cardWidth + gap)))}
            style={{ flexGrow: 0 }}
          >
            {picks.map((item, index) => (
              <PickCard key={item.itemId} item={item} index={index} count={picks.length} width={cardWidth}
                read={readIds ? readIds.has(item.itemId) : false} />
            ))}
          </ScrollView>
          <View style={{ flexDirection: 'row', justifyContent: 'center', gap: 6, paddingTop: space.lg }} accessibilityLabel={`Card ${page + 1} of ${picks.length}`}>
            {picks.map((p, i) => (
              <View key={p.itemId} style={{ width: i === page ? 20 : 6, height: 6, borderRadius: 3, backgroundColor: i === page ? c.primary : c.track }} />
            ))}
          </View>
        </>
      )}
      <View style={{ paddingHorizontal: space.lg }}>
        <ErrorText message={error} />
      </View>
    </View>
  )
}

function PickCard({ item, index, count, width, read }: { item: ShortReadCandidate; index: number; count: number; width: number; read: boolean }) {
  const c = useColors()
  return (
    <Pressable
      onPress={() => openReader(item.itemId)}
      accessibilityRole="button"
      accessibilityLabel={`Read ${item.name}, ${item.minutes} minutes${read ? ', already read' : ''}`}
      style={({ pressed }) => ({
        width, borderRadius: radius.lg, backgroundColor: c.card, borderWidth: 1, borderColor: c.border, overflow: 'hidden',
        transform: [{ scale: pressed ? 0.985 : 1 }],
      })}
    >
      <ArticleCover seed={item.planName} height={170} radiusTop={radius.lg}>
        <View style={{ position: 'absolute', left: space.lg, top: space.lg, right: space.lg, flexDirection: 'row', justifyContent: 'space-between' }}>
          <View style={{ paddingHorizontal: 10, paddingVertical: 4, borderRadius: radius.pill, backgroundColor: '#00000038' }}>
            <Text style={{ color: '#fff', fontSize: 11, fontWeight: '800' }}>{index + 1} / {count}</Text>
          </View>
          {read ? (
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: 4, paddingHorizontal: 10, paddingVertical: 4, borderRadius: radius.pill, backgroundColor: '#ffffffe6' }}>
              <Ionicons name="checkmark" size={12} color={c.primary} />
              <Text style={{ color: c.primary, fontSize: 11, fontWeight: '800' }}>READ</Text>
            </View>
          ) : null}
        </View>
        <Text style={{ position: 'absolute', left: space.lg, bottom: space.md, ...type.display, fontSize: 56, lineHeight: 60, color: '#ffffff40' }}>
          {String(index + 1).padStart(2, '0')}
        </Text>
      </ArticleCover>
      <View style={{ padding: space.lg, gap: space.sm, minHeight: 250 }}>
        <Text style={{ ...type.overline, color: c.primary }} numberOfLines={1}>
          {item.planName.toUpperCase()}{item.parentName ? `  ·  ${item.parentName.toUpperCase()}` : ''}
        </Text>
        <Text style={{ ...type.title, fontSize: 24, lineHeight: 30, color: read ? c.muted : c.text }} numberOfLines={3}>{item.name}</Text>
        {item.excerpt ? (
          <Text style={{ fontFamily: SERIF_TEXT, fontSize: 15, lineHeight: 23, color: c.muted }} numberOfLines={4}>{item.excerpt}</Text>
        ) : null}
        <View style={{ flex: 1 }} />
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, marginTop: space.sm }}>
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: 4 }}>
            <Ionicons name="time-outline" size={14} color={c.muted} />
            <Text style={{ ...type.caption, color: c.muted }}>{item.minutes} min · {item.wordCount.toLocaleString()} words</Text>
          </View>
          <View style={{ flex: 1 }} />
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: 6, paddingHorizontal: 14, height: 38, borderRadius: radius.pill, backgroundColor: c.primary }}>
            <Text style={{ color: c.primaryText, fontWeight: '800' }}>{read ? 'Read again' : 'Read'}</Text>
            <Ionicons name="arrow-forward" size={16} color={c.primaryText} />
          </View>
        </View>
      </View>
    </Pressable>
  )
}
