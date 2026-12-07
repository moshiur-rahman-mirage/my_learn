import { useState } from 'react'
import { FlatList, Pressable, RefreshControl, ScrollView, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, type Href } from 'expo-router'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { listPlans } from '@/data/plans'
import { lastReadSummary, type LastRead } from '@/data/reading'
import { loadStats, loadYearActivity } from '@/data/stats'
import { loadHomeCounts } from '@/data/today'
import { useDb } from '@/db/DbProvider'
import { encouragement } from '@/domain/gamification'
import type { ShortReadCandidate } from '@/domain/shortRead'
import type { Plan } from '@/domain/types'
import { usePrefs } from '@/state/prefs'
import { useShortReadPicks } from '@/state/shortReadPicks'
import { useQuery } from '@/state/useQuery'
import { readConfig } from '@/sync/client'
import { useSync } from '@/sync/useSync'
import { Button, Card, ErrorText, Loading, SectionHeader } from '@/ui/components'
import { GoalRing, YearHeatmap, StatusBarShade } from '@/ui/dashboard'
import { ArticleCover, PlanCover } from '@/ui/PlanCover'
import { ContinueBookCard } from '@/ui/ContinueBookCard'
import { HomeNudges } from '@/ui/HomeNudges'
import { SyncBanner } from '@/ui/SyncBanner'
import { radius, space, type, useColors } from '@/ui/theme'
import { AuroraHome } from '@/ui/homes/AuroraHome'
import { EditorialHome } from '@/ui/homes/EditorialHome'
import { PlayfulHome } from '@/ui/homes/PlayfulHome'
import { SageHome } from '@/ui/homes/SageHome'
import { greeting, openItem, openPlan, openReader } from '@/ui/homes/shared'
import type { HomeViewProps } from '@/ui/homes/types'

/** Loads Home data once, then draws it in the chosen design. */
export default function HomeScreen() {
  const db = useDb()
  const goal = usePrefs((s) => s.dailyGoal)
  const design = usePrefs((s) => s.design)
  const [activityYear, setActivityYear] = useState(() => new Date().getFullYear())
  const syncing = useSync((s) => s.running)
  const runSync = useSync((s) => s.run)
  const { data: activity, error: activityError } = useQuery(
    async (d) => ({ year: activityYear, days: await loadYearActivity(d, activityYear) }),
    `activity:${activityYear}`,
  )
  const { data, error, reload } = useQuery(async (d) => {
    const [counts, stats, last, plans, featured, config] = await Promise.all([
      loadHomeCounts(d),
      loadStats(d, goal),
      lastReadSummary(d),
      listPlans(d, { status: 'ACTIVE', order: 'studied' }),
      useShortReadPicks.getState().ensureFeatured(d),
      readConfig(d),
    ])
    return { counts, stats, last, plans, featured, paired: !!config.token }
  }, `home:${goal}`)

  if (!data) return error ? <ErrorText message={error} /> : <Loading />
  const props: HomeViewProps = {
    counts: data.counts,
    stats: data.stats,
    plans: data.plans,
    featured: data.featured,
    last: data.last,
    paired: data.paired,
    cheer: encouragement(data.stats.actionsToday, data.stats.goal, data.stats.totals.currentStreak).message,
    activity,
    activityYear,
    setActivityYear,
    activityError,
    syncing,
    onRefresh: () => void (data.paired ? runSync(db) : reload()),
    error,
  }
  const view = (() => {
    switch (design) {
      case 'aurora': return <AuroraHome {...props} />
      case 'sage': return <SageHome {...props} />
      case 'playful': return <PlayfulHome {...props} />
      case 'editorial': return <EditorialHome {...props} />
      default: return <ClassicHome {...props} />
    }
  })()
  return (
    <View style={{ flex: 1 }}>
      <View style={{ flex: 1 }}>{view}</View>
      <HomeNudges />
    </View>
  )
}

/** The original Home as a library: where you left off, something new to read, your shelf, your activity. */
function ClassicHome({ counts, stats: s, plans, featured, last, paired, cheer, activity, activityYear, setActivityYear, activityError, syncing, onRefresh, error }: HomeViewProps) {
  const c = useColors()
  const insets = useSafeAreaInsets()
  return (
    <View style={{ flex: 1, backgroundColor: c.bg }}>
      <ScrollView
        contentContainerStyle={{ paddingTop: insets.top + space.md, gap: space.xl, paddingBottom: space.xl * 2 }}
        refreshControl={<RefreshControl refreshing={syncing} onRefresh={onRefresh} colors={[c.primary]} />}
      >
        {/* greeting */}
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, paddingHorizontal: space.lg }}>
          <View style={{ flex: 1, gap: 2 }}>
            <Text style={{ ...type.caption, color: c.muted }}>
              {new Date().toLocaleDateString(undefined, { weekday: 'long', day: 'numeric', month: 'long' })}
            </Text>
            <Text style={{ ...type.display, color: c.text }}>{greeting()}</Text>
          </View>
          <Pressable onPress={() => router.push('/settings')} hitSlop={8} accessibilityRole="button" accessibilityLabel="Settings"
            style={{ width: 44, height: 44, borderRadius: 22, backgroundColor: c.card, borderWidth: 1, borderColor: c.border, alignItems: 'center', justifyContent: 'center' }}>
            <Ionicons name="settings-outline" size={20} color={c.text} />
          </Pressable>
        </View>

        <View style={{ paddingHorizontal: space.lg, gap: space.md }}>
          <SyncBanner />
          <ErrorText message={error} />
          <TodayStrip streak={s.totals.currentStreak} actions={s.actionsToday} goal={s.goal} minutes={counts.minutesToday} message={cheer} />
        </View>

        {last ? <ContinueReading last={last} /> : null}

        <ContinueBookCard />

        {counts.dueCards > 0 ? (
          <View style={{ paddingHorizontal: space.lg }}>
            <Pressable onPress={() => router.push('/cards')} accessibilityRole="button"
              style={({ pressed }) => ({
                flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.md, borderRadius: radius.card,
                backgroundColor: c.chipOn, opacity: pressed ? 0.85 : 1,
              })}>
              <View style={{ width: 40, height: 40, borderRadius: 12, backgroundColor: c.card, alignItems: 'center', justifyContent: 'center' }}>
                <Ionicons name="albums" size={20} color={c.primary} />
              </View>
              <View style={{ flex: 1 }}>
                <Text style={{ ...type.heading, fontSize: 15, color: c.text }}>{counts.dueCards} flashcard{counts.dueCards === 1 ? '' : 's'} due</Text>
                <Text style={{ ...type.caption, color: c.muted }}>A few minutes keeps them fresh</Text>
              </View>
              <Text style={{ color: c.primary, fontWeight: '800' }}>Review</Text>
            </Pressable>
          </View>
        ) : null}

        <View style={{ paddingHorizontal: space.lg, gap: space.md }}>
          <SectionHeader title="Suggested for you" action={{ label: 'More picks', onPress: () => router.push('/short-read' as Href) }} />
          <SuggestedRead item={featured} />
        </View>

        <View style={{ gap: space.md }}>
          <View style={{ paddingHorizontal: space.lg }}>
            <SectionHeader title="Your shelf" action={plans.length ? { label: 'See all', onPress: () => router.push('/plans') } : undefined} />
          </View>
          {plans.length === 0 ? (
            <View style={{ paddingHorizontal: space.lg }}>
              <Card style={{ gap: space.md, alignItems: 'flex-start' }}>
                <Text style={{ ...type.bookTitle, color: c.text }}>Your shelf is empty</Text>
                <Text style={{ ...type.body, color: c.muted }}>Pair with your computer to bring your plans and notes here, or start a new plan.</Text>
                <View style={{ flexDirection: 'row', gap: space.sm }}>
                  {!paired ? <Button title="Pair" onPress={() => router.push('/pair')} /> : null}
                  <Button title="Browse plans" kind="secondary" onPress={() => router.push('/plans')} />
                </View>
              </Card>
            </View>
          ) : (
            <FlatList
              horizontal
              data={plans}
              keyExtractor={(p) => String(p.id)}
              showsHorizontalScrollIndicator={false}
              contentContainerStyle={{ paddingHorizontal: space.lg, gap: space.md }}
              renderItem={({ item }) => <ShelfBook plan={item} />}
            />
          )}
        </View>

        {/* looking back comes after looking forward: the next step is above the fold */}
        <View style={{ paddingHorizontal: space.lg, gap: space.md }}>
          <SectionHeader title="Activity" action={{ label: 'Profile', onPress: () => router.push('/profile') }} />
          <Card style={{ padding: space.md }}>
            {activity?.year === activityYear ? (
              <YearHeatmap days={activity.days} year={activityYear} onChangeYear={setActivityYear} />
            ) : (
              <View style={{ height: 104, justifyContent: 'center', alignItems: 'center' }}>
                {activityError ? <ErrorText message={activityError} /> : <Text style={{ ...type.caption, color: c.muted }}>Loading activity…</Text>}
              </View>
            )}
          </Card>
        </View>

      </ScrollView>
      <StatusBarShade />
    </View>
  )
}

/** One calm line about today: streak, goal ring, minutes. */
function TodayStrip({ streak, actions, goal, minutes, message }: { streak: number; actions: number; goal: number; minutes: number; message: string }) {
  const c = useColors()
  return (
    <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.md, borderRadius: radius.card, backgroundColor: c.card, borderWidth: 1, borderColor: c.border }}>
      <GoalRing value={actions} goal={goal} size={52}>
        {actions >= goal
          ? <Ionicons name="checkmark" size={22} color={c.primary} accessibilityLabel="Today's goal met" />
          : <Text style={{ color: c.text, fontSize: 13, fontWeight: '800' }}>{actions}</Text>}
      </GoalRing>
      <View style={{ flex: 1, gap: 2 }}>
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: 4 }}>
            <Ionicons name="flame" size={15} color={streak > 0 ? '#e8833a' : c.faint} />
            <Text style={{ color: c.text, fontWeight: '800', fontSize: 14 }}>{streak}-day streak</Text>
          </View>
          {minutes > 0 ? (
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: 4 }}>
              <Ionicons name="time-outline" size={15} color={c.muted} />
              <Text style={{ color: c.text, fontWeight: '800', fontSize: 14 }}>{minutes} min read</Text>
            </View>
          ) : null}
        </View>
        <Text style={{ color: c.muted, fontSize: 13 }}>
          {actions >= goal ? `Daily goal met: ${actions} of ${goal} learning actions` : `${actions} of ${goal} learning actions today`}
        </Text>
        <Text style={{ ...type.caption, color: c.muted }} numberOfLines={1}>{message}</Text>
      </View>
    </View>
  )
}

/** Where you left off, front and centre, like an open book on the table. */
function ContinueReading({ last }: { last: LastRead }) {
  const c = useColors()
  const pct = Math.round(last.progress * 100)
  const left = Math.max(1, Math.round(last.minutes * (1 - last.progress)))
  const open = () => (last.hasNote ? openReader(last.id) : openItem(last.id))
  return (
    <View style={{ paddingHorizontal: space.lg }}>
      <Pressable onPress={open} accessibilityRole="button" accessibilityLabel={`Continue reading ${last.name}, ${pct}% read`}
        style={({ pressed }) => ({
          flexDirection: 'row', gap: space.lg, padding: space.lg, borderRadius: radius.lg, backgroundColor: c.hero,
          overflow: 'hidden', transform: [{ scale: pressed ? 0.985 : 1 }],
        })}>
        <View pointerEvents="none" style={{ position: 'absolute', right: -50, top: -60, width: 180, height: 180, borderRadius: 90, backgroundColor: c.heroAccent, opacity: 0.1 }} />
        <PlanCover name={last.planName} width={76} height={104} />
        <View style={{ flex: 1, gap: 6, justifyContent: 'center' }}>
          <Text style={{ ...type.overline, color: c.heroAccent }}>CONTINUE READING</Text>
          <Text style={{ ...type.bookTitle, fontSize: 19, lineHeight: 24, color: c.heroText }} numberOfLines={2}>{last.name}</Text>
          <Text style={{ ...type.caption, color: c.heroMuted }} numberOfLines={1}>{last.planName}</Text>
          {last.hasNote ? (
            <View style={{ gap: 6, marginTop: 4 }}>
              <View style={{ height: 4, borderRadius: 2, backgroundColor: '#ffffff22', overflow: 'hidden' }}>
                <View style={{ width: `${Math.max(3, pct)}%`, height: '100%', backgroundColor: c.heroAccent }} />
              </View>
              <Text style={{ ...type.caption, color: c.heroMuted }}>
                {pct >= 97 ? 'Finished' : `${pct}% · ${left} min left`}
              </Text>
            </View>
          ) : null}
        </View>
      </Pressable>
    </View>
  )
}

/** A random unread note from Short Read; tapping it opens reading mode straight away. */
function SuggestedRead({ item }: { item: ShortReadCandidate | null }) {
  const c = useColors()
  if (!item) {
    return (
      <Card style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
        <Ionicons name="checkmark-done-circle-outline" size={28} color={c.primary} />
        <View style={{ flex: 1 }}>
          <Text style={{ ...type.heading, color: c.text }}>All caught up</Text>
          <Text style={{ ...type.caption, color: c.muted }}>Every note on your active plans has been read.</Text>
        </View>
      </Card>
    )
  }
  return (
    <Pressable
      onPress={() => openReader(item.itemId)}
      accessibilityRole="button"
      accessibilityLabel={`Read ${item.name}, ${item.minutes} minutes`}
      style={({ pressed }) => ({
        borderRadius: radius.lg, backgroundColor: c.card, borderWidth: 1, borderColor: c.border, overflow: 'hidden',
        transform: [{ scale: pressed ? 0.985 : 1 }],
      })}
    >
      <ArticleCover seed={item.planName} height={110} radiusTop={radius.lg}>
        <View style={{ position: 'absolute', left: space.lg, top: space.lg, flexDirection: 'row', alignItems: 'center', gap: 5, paddingHorizontal: 10, paddingVertical: 4, borderRadius: radius.pill, backgroundColor: '#00000033' }}>
          <Ionicons name="time-outline" size={12} color="#ffffff" />
          <Text style={{ color: '#ffffff', fontSize: 11, fontWeight: '800' }}>{item.minutes} MIN READ</Text>
        </View>
      </ArticleCover>
      <View style={{ padding: space.lg, gap: space.sm }}>
        <Text style={{ ...type.overline, color: c.primary }} numberOfLines={1}>{item.planName.toUpperCase()}</Text>
        <Text style={{ ...type.title, color: c.text }} numberOfLines={3}>{item.name}</Text>
        {item.excerpt ? <Text style={{ ...type.body, color: c.muted }} numberOfLines={3}>{item.excerpt}</Text> : null}
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: 6, marginTop: space.xs }}>
          <Text style={{ color: c.primary, fontWeight: '800' }}>Start reading</Text>
          <Ionicons name="arrow-forward" size={16} color={c.primary} />
        </View>
      </View>
    </Pressable>
  )
}

/** A plan as a book on the shelf: cover, title, progress. */
function ShelfBook({ plan }: { plan: Plan }) {
  const c = useColors()
  const pct = Math.round(plan.progress.percent ?? 0)
  return (
    <Pressable onPress={() => openPlan(plan)} accessibilityRole="button" accessibilityLabel={`${plan.name}, ${pct}% done`}
      style={({ pressed }) => ({ width: 112, gap: space.sm, transform: [{ scale: pressed ? 0.97 : 1 }] })}>
      <PlanCover name={plan.name} width={112} height={152} />
      <View style={{ height: 3, borderRadius: 2, backgroundColor: c.track, overflow: 'hidden' }}>
        <View style={{ width: `${pct}%`, height: '100%', backgroundColor: c.primary }} />
      </View>
      <Text style={{ ...type.bookTitle, fontSize: 14, lineHeight: 18, color: c.text }} numberOfLines={2} textBreakStrategy="balanced">{plan.name}</Text>
      <Text style={{ ...type.caption, color: c.muted }}>{pct}% · {plan.progress.total - plan.progress.completed} left</Text>
    </Pressable>
  )
}
