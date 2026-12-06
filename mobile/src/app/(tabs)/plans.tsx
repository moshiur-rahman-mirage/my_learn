import { useEffect, useState } from 'react'
import { FlatList, Pressable, RefreshControl, Text, TextInput, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router } from 'expo-router'
import { useDb } from '@/db/DbProvider'
import { listPlans, overallProgress } from '@/data/plans'
import { search as searchNotes, type SearchResult } from '@/data/search'
import { percentLabel, remaining } from '@/domain/progress'
import type { Plan, PlanStatus } from '@/domain/types'
import { readConfig } from '@/sync/client'
import { useSync } from '@/sync/useSync'
import { useQuery } from '@/state/useQuery'
import { Button, Chip, EmptyState, ErrorText, Loading } from '@/ui/components'
import { PaceBadge } from '@/ui/PaceBadge'
import { PlanCover } from '@/ui/PlanCover'
import { SearchHitRow } from '@/ui/SearchHitRow'
import { SyncBanner } from '@/ui/SyncBanner'
import { radius, space, type, useColors } from '@/ui/theme'

const FILTERS: { label: string; value: PlanStatus | null }[] = [
  { label: 'Active', value: 'ACTIVE' },
  { label: 'Archived', value: 'ARCHIVED' },
  { label: 'All', value: null },
]

/**
 * The library: every plan as a "book" with its cover, progress and pace. Its search bar finds
 * plans and, below them, topics and words inside notes (prefix matching: "sprin boo").
 */
export default function PlansScreen() {
  const db = useDb()
  const c = useColors()
  const [status, setStatus] = useState<PlanStatus | null>('ACTIVE')
  const [search, setSearch] = useState('')
  const { data, error, reload } = useQuery(
    async (d) => ({ plans: await listPlans(d, { status, search, order: 'studied' }), overall: await overallProgress(d), paired: !!(await readConfig(d)).token }),
    `status:${status}:${search}`,
  )
  const syncing = useSync((s) => s.running)
  const runSync = useSync((s) => s.run)
  const query = search.trim()
  const [found, setFound] = useState<{ query: string; value: SearchResult } | null>(null)
  const [searchError, setSearchError] = useState<{ query: string; message: string } | null>(null)
  useEffect(() => {
    if (!query) return
    let alive = true
    const timer = setTimeout(() => {
      searchNotes(db, query)
        .then((value) => {
          if (!alive) return
          setFound({ query, value })
          setSearchError(null)
        })
        .catch((e: unknown) => alive && setSearchError({ query, message: e instanceof Error ? e.message : String(e) }))
    }, 200)
    return () => {
      alive = false
      clearTimeout(timer)
    }
  }, [db, query])
  const hits = query && found?.query === query ? found.value : null
  const hitsError = query && searchError?.query === query ? searchError.message : null

  if (!data) return error ? <ErrorText message={error} /> : <Loading />

  return (
    <FlatList
      data={data.plans}
      keyExtractor={(p) => String(p.id)}
      contentContainerStyle={{ padding: space.lg, paddingTop: space.sm, gap: space.md, flexGrow: 1, paddingBottom: space.xl * 2 }}
      keyboardShouldPersistTaps="handled"
      refreshControl={<RefreshControl refreshing={syncing} onRefresh={() => void (data.paired ? runSync(db) : reload())} colors={[c.primary]} />}
      ListHeaderComponent={
        <View style={{ gap: space.md, marginBottom: space.xs }}>
          <SyncBanner />
          {/* overall */}
          <View style={{ gap: space.sm }}>
            <View style={{ flexDirection: 'row', alignItems: 'baseline', justifyContent: 'space-between' }}>
              <Text style={{ ...type.title, color: c.text }}>{data.overall.completed} <Text style={{ ...type.body, color: c.muted }}>of {data.overall.total} topics read</Text></Text>
              <Text style={{ color: c.primary, fontWeight: '900', fontSize: 18 }}>{percentLabel(data.overall)}</Text>
            </View>
            <View style={{ height: 4, borderRadius: 2, backgroundColor: c.track, overflow: 'hidden' }}>
              <View style={{ height: 4, width: `${data.overall.percent ?? 0}%`, backgroundColor: c.primary }} />
            </View>
          </View>
          {/* search + filters */}
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm, backgroundColor: c.card, borderRadius: radius.pill, borderWidth: 1, borderColor: c.border, paddingHorizontal: space.lg }}>
            <Ionicons name="search" size={18} color={c.faint} />
            <TextInput value={search} onChangeText={setSearch} placeholder="Search plans, topics and notes" placeholderTextColor={c.faint}
              style={{ flex: 1, color: c.text, paddingVertical: 12, fontSize: 15 }} accessibilityLabel="Search plans, topics and notes" autoCorrect={false} />
            {search ? (
              <Pressable onPress={() => setSearch('')} hitSlop={10} accessibilityRole="button" accessibilityLabel="Clear">
                <Ionicons name="close-circle" size={18} color={c.faint} />
              </Pressable>
            ) : null}
          </View>
          <View style={{ flexDirection: 'row', gap: space.sm }} accessibilityRole="radiogroup">
            {FILTERS.map((f) => (
              <Chip key={f.label} label={f.label} on={status === f.value} onPress={() => setStatus(f.value)} />
            ))}
          </View>
        </View>
      }
      ListEmptyComponent={
        syncing ? (
          <EmptyState title="Downloading your plans…" message="They appear here as they arrive. The first sync can take a minute." />
        ) : search ? (
          hits?.hits.length ? (
            <Text style={{ ...type.caption, color: c.muted }}>No plan is named like “{query}”.</Text>
          ) : (
            <EmptyState title="Nothing found" message={`No plan, topic or note matches “${query}”. Words match as prefixes: “sprin boo” finds “Spring Boot”.`} />
          )
        ) : data.paired ? (
          <EmptyState title="No plans here" message="Pull down to sync with your computer, or tap + to start one." />
        ) : (
          <EmptyState
            title="No plans on this phone yet"
            message="Pair with the Learning Tracker on your computer to bring your plans and notes here, then read them offline."
            action={<Button title="Pair with computer" onPress={() => router.push('/pair')} />}
          />
        )
      }
      ListFooterComponent={
        query ? (
          <View style={{ gap: space.sm, marginTop: data.plans.length ? space.sm : 0 }}>
            <ErrorText message={hitsError} />
            {hits?.hits.length ? (
              <>
                <Text style={{ ...type.overline, color: c.muted }}>TOPICS AND NOTES · {hits.hits.length}{hits.more ? '+' : ''}</Text>
                {hits.hits.map((h) => <SearchHitRow key={h.itemId} hit={h} />)}
                {hits.more ? (
                  <Text style={{ ...type.caption, color: c.muted, textAlign: 'center', padding: space.sm }}>More matches: type more words to narrow it down.</Text>
                ) : null}
              </>
            ) : !hits && !hitsError ? (
              <Text style={{ ...type.caption, color: c.faint }}>Searching topics and notes…</Text>
            ) : null}
          </View>
        ) : undefined
      }
      renderItem={({ item }) => <PlanRow plan={item} />}
    />
  )
}

/** A plan in the list: its cover, title in serif, progress and pace. */
function PlanRow({ plan }: { plan: Plan }) {
  const c = useColors()
  const left = remaining(plan.progress)
  const pct = plan.progress.percent ?? 0
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={`${plan.name}, ${percentLabel(plan.progress)} done, ${left} topics left`}
      onPress={() => router.push({ pathname: '/plan/[id]', params: { id: String(plan.id) } })}
      style={({ pressed }) => ({
        flexDirection: 'row', gap: space.lg, alignItems: 'center', backgroundColor: c.card, borderColor: c.border, borderWidth: 1,
        borderRadius: radius.card, padding: space.md, transform: [{ scale: pressed ? 0.985 : 1 }],
      })}
    >
      <PlanCover name={plan.name} width={60} height={82} />
      <View style={{ flex: 1, gap: 6 }}>
        <Text style={{ ...type.bookTitle, color: c.text }} numberOfLines={2}>{plan.name}</Text>
        {plan.description ? <Text style={{ ...type.caption, color: c.muted }} numberOfLines={1}>{plan.description}</Text> : null}
        <View style={{ height: 4, borderRadius: 2, backgroundColor: c.track, overflow: 'hidden' }}>
          <View style={{ width: `${pct}%`, height: '100%', backgroundColor: c.primary }} />
        </View>
        <View style={{ flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between', columnGap: space.sm, rowGap: 4 }}>
          <Text style={{ ...type.caption, color: c.muted }}>
            <Text style={{ color: c.primary, fontWeight: '800' }}>{percentLabel(plan.progress)}</Text>
            {plan.progress.total > 0 ? ` · ${left === 0 ? 'finished' : `${left} topic${left === 1 ? '' : 's'} left`}` : ' · no topics yet'}
            {plan.status === 'ARCHIVED' ? ' · archived' : ''}
          </Text>
          <PaceBadge pace={plan.pace} />
        </View>
      </View>
      <Ionicons name="chevron-forward" size={18} color={c.faint} />
    </Pressable>
  )
}
