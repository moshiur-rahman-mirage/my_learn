import { useEffect, useState } from 'react'
import { Alert, FlatList, RefreshControl, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router } from 'expo-router'
import { useDb } from '@/db/DbProvider'
import { listPlans, overallProgress } from '@/data/plans'
import { search as searchNotes, type SearchResult } from '@/data/search'
import { percentLabel, percentShort, remaining } from '@/domain/progress'
import type { Plan, PlanStatus } from '@/domain/types'
import { readConfig } from '@/sync/client'
import { useSync } from '@/sync/useSync'
import { useQuery } from '@/state/useQuery'
import { Button, Card, Chip, EmptyState, ErrorText, HeaderAction, Loading, SearchField } from '@/ui/components'
import { looksLikeSlug } from '@/domain/planName'
import { tidyPlanNames } from '@/data/structure'
import { useDataVersion } from '@/state/stores'
import { PaceBadge } from '@/ui/PaceBadge'
import { PlanCover } from '@/ui/PlanCover'
import { SearchHitRow } from '@/ui/SearchHitRow'
import { SyncBanner } from '@/ui/SyncBanner'
import { FadeIn, PressScale, ProgressRing } from '@/ui/Fancy'
import { space, type, useColors } from '@/ui/theme'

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
  const bump = useDataVersion((s) => s.bump)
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
  const slugCount = data.plans.filter((p) => looksLikeSlug(p.name)).length
  const tidyNames = async () => {
    try {
      const n = await tidyPlanNames(db)
      bump()
      Alert.alert('Plan names tidied', n ? `${n} plan${n === 1 ? '' : 's'} renamed. The new names go to your computer with the next sync.` : 'Nothing could be renamed (those names are taken).')
    } catch (e) {
      Alert.alert('Couldn’t rename', e instanceof Error ? e.message : String(e))
    }
  }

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
          <FadeIn><Card style={{ flexDirection: 'row', alignItems: 'center', gap: space.lg }}>
            <ProgressRing size={64} stroke={6} fraction={(data.overall.percent ?? 0) / 100} color={c.primary} track={c.track}>
              <Text style={{ color: c.primary, fontWeight: '900', fontSize: 15 }}>{percentShort(data.overall)}</Text>
            </ProgressRing>
            <View style={{ flex: 1, gap: 2 }}>
              <Text style={{ ...type.title, color: c.text }}>{data.overall.completed} <Text style={{ ...type.body, color: c.muted }}>of {data.overall.total} topics read</Text></Text>
              <Text style={{ ...type.caption, color: c.muted }}>in your active plans</Text>
            </View>
          </Card></FadeIn>
          {slugCount > 0 && !search ? (
            <Card style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, paddingVertical: space.md }}>
              <Ionicons name="color-wand-outline" size={22} color={c.primary} />
              <Text style={{ ...type.caption, color: c.text, flex: 1 }}>
                {slugCount} plan{slugCount === 1 ? ' has a' : 's have'} file-style name{slugCount === 1 ? '' : 's'} (like “{data.plans.find((p) => looksLikeSlug(p.name))?.name}”).
              </Text>
              <HeaderAction icon="sparkles-outline" label="Tidy" accessibilityLabel="Tidy plan names" primary onPress={() => void tidyNames()} />
            </Card>
          ) : null}
          {/* search + filters */}
          <View style={{ flexDirection: 'row' }}><SearchField value={search} onChangeText={setSearch} placeholder="Search plans, topics and notes" /></View>
          <View style={{ flexDirection: 'row', gap: space.sm }} accessibilityRole="radiogroup">
            {FILTERS.map((f) => (
              <Chip key={f.label} label={f.label} on={status === f.value} onPress={() => setStatus(f.value)} />
            ))}
          </View>
        </View>
      }
      ListEmptyComponent={
        syncing ? (
          <EmptyState icon="cloud-download-outline" title="Downloading your plans…" message="They appear here as they arrive. The first sync can take a minute." />
        ) : search ? (
          hits?.hits.length ? (
            <Text style={{ ...type.caption, color: c.muted }}>No plan is named like “{query}”.</Text>
          ) : (
            <EmptyState icon="search-outline" title="Nothing found" message={`No plan, topic or note matches “${query}”. Words match as prefixes: “sprin boo” finds “Spring Boot”.`} />
          )
        ) : data.paired ? (
          <EmptyState icon="library-outline" title="No plans here" message="Pull down to sync with your computer, or tap + to start one." />
        ) : (
          <EmptyState icon="phone-portrait-outline"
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
              <Text style={{ ...type.caption, color: c.muted }}>Searching topics and notes…</Text>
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
    <FadeIn>
    <PressScale
      scale={0.98}
      accessibilityRole="button"
      accessibilityLabel={`${plan.name}, ${percentLabel(plan.progress)} done, ${left} topics left`}
      onPress={() => router.push({ pathname: '/plan/[id]', params: { id: String(plan.id) } })}
    >
      <Card style={{ flexDirection: 'row', gap: space.lg, alignItems: 'center', padding: space.md }}>
      <PlanCover name={plan.name} width={60} height={82} />
      <View style={{ flex: 1, gap: 6 }}>
        <Text style={{ ...type.bookTitle, color: c.text }} numberOfLines={2} textBreakStrategy="balanced">{plan.name}</Text>
        {plan.description ? <Text style={{ ...type.caption, color: c.muted }} numberOfLines={1}>{plan.description}</Text> : null}
        <View style={{ height: 6, borderRadius: 3, backgroundColor: c.track, overflow: 'hidden' }}>
          <View style={{ width: `${pct}%`, height: '100%', borderRadius: 3, backgroundColor: c.primary }} />
        </View>
        <View style={{ flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between', columnGap: space.sm, rowGap: 4 }}>
          <Text style={{ ...type.caption, color: c.muted }}>
            <Text style={{ color: c.primary, fontWeight: '800' }}>{percentShort(plan.progress)}</Text>
            {plan.progress.total > 0 ? ` · ${left === 0 ? 'finished' : `${left} topic${left === 1 ? '' : 's'} left`}` : ' · no topics yet'}
            {plan.status === 'ARCHIVED' ? ' · archived' : ''}
          </Text>
          <PaceBadge pace={plan.pace} />
        </View>
      </View>
      <Ionicons name="chevron-forward" size={18} color={c.faint} />
      </Card>
    </PressScale>
    </FadeIn>
  )
}
