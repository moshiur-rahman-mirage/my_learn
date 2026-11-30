import { useState } from 'react'
import { Alert, Pressable, RefreshControl, ScrollView, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, type Href } from 'expo-router'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { getItemDetail } from '@/data/itemDetail'
import { listPlans } from '@/data/plans'
import { lastReadItem } from '@/data/reading'
import { reviewTopic } from '@/data/reviews'
import { loadUnreadShortReads } from '@/data/shortRead'
import { loadStats } from '@/data/stats'
import { loadToday } from '@/data/today'
import { readDailyReminderSettings } from '@/data/dailyReminder'
import { useDb } from '@/db/DbProvider'
import { encouragement } from '@/domain/gamification'
import type { Plan } from '@/domain/types'
import { usePrefs } from '@/state/prefs'
import { useDataVersion } from '@/state/stores'
import { useQuery } from '@/state/useQuery'
import { readConfig } from '@/sync/client'
import { useSync } from '@/sync/useSync'
import { Button, Card, ErrorText, Loading } from '@/ui/components'
import { GoalRing, WeekRow, StatusBarShade } from '@/ui/dashboard'
import { PlanCover } from '@/ui/PlanCover'
import { SyncBanner } from '@/ui/SyncBanner'
import { radius, space, useColors } from '@/ui/theme'

const openItem = (id: number) => router.push({ pathname: '/item/[id]', params: { id: String(id) } })
const openReader = (id: number) => router.push({ pathname: '/read/[id]', params: { id: String(id) } })

function SectionTitle({ title, action }: { title: string; action?: { label: string; onPress: () => void } }) {
  const c = useColors()
  return (
    <View style={{ flexDirection: 'row', alignItems: 'baseline', justifyContent: 'space-between' }}>
      <Text style={{ color: c.text, fontSize: 18, fontWeight: '800' }}>{title}</Text>
      {action ? (
        <Pressable onPress={action.onPress} hitSlop={8} accessibilityRole="button">
          <Text style={{ color: c.primary, fontWeight: '700' }}>{action.label}</Text>
        </Pressable>
      ) : null}
    </View>
  )
}

/** Daily overview shaped after the Flutter home: progress, reviews, reading and active plans. */
export default function HomeScreen() {
  const db = useDb()
  const c = useColors()
  const insets = useSafeAreaInsets()
  const goal = usePrefs((s) => s.dailyGoal)
  const bump = useDataVersion((s) => s.bump)
  const syncing = useSync((s) => s.running)
  const runSync = useSync((s) => s.run)
  const [busyReview, setBusyReview] = useState<number | null>(null)
  const { data, error, reload } = useQuery(async (d) => {
    const [today, stats, lastId, plans, unread, reminder, config] = await Promise.all([
      loadToday(d),
      loadStats(d, goal),
      lastReadItem(d),
      listPlans(d, { status: 'ACTIVE' }),
      loadUnreadShortReads(d),
      readDailyReminderSettings(d),
      readConfig(d),
    ])
    return {
      today,
      stats,
      plans,
      unread,
      reminder,
      last: lastId ? await getItemDetail(d, lastId) : null,
      paired: !!config.token,
    }
  }, `home:${goal}`)

  if (!data) return error ? <ErrorText message={error} /> : <Loading />
  const { today: t, stats: s, plans, unread, reminder, last } = data
  const cheer = encouragement(s.actionsToday, s.goal, s.totals.currentStreak)
  const pct = Math.min(100, Math.round((s.actionsToday / Math.max(1, s.goal)) * 100))
  const topicCount = plans.reduce((total, plan) => total + plan.progress.total, 0)
  const completed = plans.reduce((total, plan) => total + plan.progress.completed, 0)
  const eligibleReminders = unread.filter((item) => item.minutes > 0 && item.minutes <= 15).length
  const startStudying = () => {
    if (t.dueCards > 0) router.push('/cards')
    else if (last?.note.content) openReader(last.item.id)
    else if (last) openItem(last.item.id)
    else if (t.nextUp[0]?.topics[0]) openItem(t.nextUp[0].topics[0].itemId)
    else router.push('/plans')
  }
  const review = async (itemId: number, remembered: boolean) => {
    setBusyReview(itemId)
    try {
      await reviewTopic(db, itemId, remembered)
      bump()
    } catch (e) {
      Alert.alert('Could not update review', e instanceof Error ? e.message : String(e))
    } finally {
      setBusyReview(null)
    }
  }
  const openPlan = (plan: Plan) => router.push({ pathname: '/plan/[id]', params: { id: String(plan.id) } })

  return (
    <View style={{ flex: 1 }}>
      <ScrollView
        style={{ backgroundColor: c.bg }}
        contentContainerStyle={{ padding: space.lg, paddingTop: insets.top + space.md, gap: space.lg, paddingBottom: space.xl * 2 }}
        refreshControl={<RefreshControl refreshing={syncing} onRefresh={() => void (data.paired ? runSync(db) : reload())} colors={[c.primary]} />}
      >
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
          <View style={{ flex: 1 }}>
            <Text style={{ color: c.muted, fontSize: 14 }}>{new Date().toLocaleDateString(undefined, { weekday: 'long', day: 'numeric', month: 'long' })}</Text>
            <Text style={{ color: c.text, fontSize: 28, fontWeight: '800' }}>Today</Text>
          </View>
          <Pressable onPress={() => router.push('/profile')} hitSlop={8} accessibilityRole="button" accessibilityLabel={`Level ${s.level.level}, open your profile`}
            style={{ width: 46, height: 46, borderRadius: 23, backgroundColor: c.primary, alignItems: 'center', justifyContent: 'center' }}>
            <Text style={{ color: c.primaryText, fontWeight: '900', fontSize: 16 }}>{s.level.level}</Text>
          </Pressable>
          <Pressable onPress={() => router.push('/settings')} hitSlop={8} accessibilityRole="button" accessibilityLabel="Settings"
            style={{ width: 46, height: 46, borderRadius: 23, backgroundColor: c.card, borderWidth: 1, borderColor: c.border, alignItems: 'center', justifyContent: 'center' }}>
            <Ionicons name="settings-outline" size={20} color={c.text} />
          </Pressable>
        </View>

        <SyncBanner />
        <ErrorText message={error} />

        <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.lg, borderRadius: radius.card, backgroundColor: c.hero }}>
          <View style={{ flex: 1, gap: space.xs }}>
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: 6 }}>
              <Ionicons name="sparkles" size={15} color={c.heroAccent} />
              <Text style={{ color: c.heroAccent, fontSize: 10, fontWeight: '800', letterSpacing: 1 }}>YOUR LEARNING JOURNEY</Text>
            </View>
            <Text style={{ color: c.heroText, fontSize: 22, lineHeight: 27, fontWeight: '800' }}>A little progress{'\n'}every day.</Text>
            <Text style={{ color: c.heroMuted, fontSize: 12 }}>{completed} of {topicCount} topics completed</Text>
            {s.totals.currentStreak > 0 ? (
              <View style={{ flexDirection: 'row', alignItems: 'center', gap: 4, marginTop: 4 }}>
                <Ionicons name="flame" size={17} color="#ffca75" />
                <Text style={{ color: c.heroText, fontWeight: '700' }}>{s.totals.currentStreak}-day streak</Text>
              </View>
            ) : null}
          </View>
          <GoalRing value={s.actionsToday} goal={s.goal} size={86}>
            <Text style={{ color: c.heroText, fontSize: 20, fontWeight: '800' }}>{s.actionsToday}</Text>
            <Text style={{ color: c.heroMuted, fontSize: 11 }}>of {s.goal}</Text>
          </GoalRing>
        </View>

        <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: space.sm }}>
          <MetricTile icon="checkmark-circle-outline" label="Topics done" value={`${completed} / ${topicCount}`} />
          <MetricTile icon="timer-outline" label="Study time" value={`${t.minutesToday} min`} />
          <MetricTile icon="refresh-circle-outline" label="Reviews due" value={`${t.dueReviews.length}`} />
          <MetricTile icon="albums-outline" label="Cards due" value={`${t.dueCards}`} onPress={() => router.push('/cards')} />
        </View>

        <Card style={{ gap: space.md }}>
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
            <View style={{ width: 38, height: 38, borderRadius: 13, backgroundColor: c.chipOn, alignItems: 'center', justifyContent: 'center' }}>
              <Ionicons name="flag-outline" size={20} color={c.primary} />
            </View>
            <View style={{ flex: 1 }}>
              <Text style={{ color: c.text, fontWeight: '800' }}>Daily goal</Text>
              <Text style={{ color: c.muted, fontSize: 12 }}>{s.actionsToday} of {s.goal} learning actions</Text>
            </View>
            <Text style={{ color: c.primary, fontWeight: '800' }}>{pct}%</Text>
          </View>
          <View style={{ height: 8, borderRadius: 8, backgroundColor: c.track, overflow: 'hidden' }}>
            <View style={{ width: `${pct}%`, height: '100%', backgroundColor: c.primary }} />
          </View>
          <Text style={{ color: c.muted, fontSize: 13 }}>{cheer.message}</Text>
          <Button title={last ? 'Continue learning' : 'Start studying'} onPress={startStudying}
            icon={<Ionicons name="play" size={18} color={c.primaryText} />} />
        </Card>

        <Pressable onPress={() => router.push('/settings')} accessibilityRole="button"
          style={({ pressed }) => ({ flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.lg, borderRadius: radius.card, borderWidth: 1, borderColor: reminder.enabled ? c.primary + '66' : c.border, backgroundColor: reminder.enabled ? c.chipOn : c.card, opacity: pressed ? 0.8 : 1 })}>
          <View style={{ width: 40, height: 40, borderRadius: 13, backgroundColor: reminder.enabled ? c.primary : c.bg, alignItems: 'center', justifyContent: 'center' }}>
            <Ionicons name="alarm-outline" size={21} color={reminder.enabled ? c.primaryText : c.primary} />
          </View>
          <View style={{ flex: 1, gap: 2 }}>
            <Text style={{ color: c.text, fontWeight: '800' }}>Daily Short Read reminder</Text>
            <Text style={{ color: c.muted, fontSize: 12 }}>
              {reminder.enabled
                ? eligibleReminders > 0
                  ? `Random unread topic at ${formatTime(reminder.hour, reminder.minute)}`
                  : 'On · waiting for an unread note of 15 minutes or less'
                : 'Choose a time for a daily unread-topic suggestion'}
            </Text>
          </View>
          <Ionicons name="chevron-forward" size={18} color={c.faint} />
        </Pressable>

        <Card style={{ gap: space.md }}>
          <SectionTitle title="This week" />
          <WeekRow week={s.week} goal={s.goal} />
        </Card>

        {t.dueReviews.length > 0 ? (
          <View style={{ gap: space.sm }}>
            <SectionTitle title="Due for review" />
            {t.dueReviews.slice(0, 4).map((r) => (
              <Card key={r.itemId} style={{ gap: space.sm, padding: space.md }}>
                <Pressable onPress={() => openItem(r.itemId)} accessibilityRole="button">
                  <Text style={{ color: c.text, fontWeight: '700', fontSize: 15 }}>{r.name}</Text>
                  <Text style={{ color: c.muted, fontSize: 12 }}>{r.planName}{r.parentName ? ` › ${r.parentName}` : ''} · review {r.review} of {r.of}</Text>
                </Pressable>
                <View style={{ flexDirection: 'row', gap: space.sm }}>
                  <Button style={{ flex: 1, minHeight: 44 }} kind="secondary" title="Review again" busy={busyReview === r.itemId} onPress={() => void review(r.itemId, false)} />
                  <Button style={{ flex: 1, minHeight: 44 }} title="Remembered" busy={busyReview === r.itemId} onPress={() => void review(r.itemId, true)} />
                </View>
              </Card>
            ))}
            {t.dueReviews.length > 4 ? <Text style={{ color: c.muted, textAlign: 'center' }}>{t.dueReviews.length - 4} more reviews are due.</Text> : null}
          </View>
        ) : null}

        <Pressable onPress={() => router.push('/(tabs)/short-read' as Href)} accessibilityRole="button"
          style={({ pressed }) => ({ flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.lg, borderRadius: radius.card, backgroundColor: c.hero, opacity: pressed ? 0.85 : 1 })}>
          <View style={{ width: 52, height: 52, borderRadius: 17, backgroundColor: '#ffffff22', alignItems: 'center', justifyContent: 'center' }}>
            <Ionicons name="book-outline" size={28} color={c.heroAccent} />
          </View>
          <View style={{ flex: 1 }}>
            <Text style={{ color: c.heroText, fontSize: 17, fontWeight: '800' }}>Continue reading</Text>
            <Text style={{ color: c.heroMuted, fontSize: 13 }}>{unread.length === 0 ? 'You’re all caught up' : `${unread.length} unread notes ready`}</Text>
          </View>
          <Ionicons name="arrow-forward" size={20} color={c.heroText} />
        </Pressable>

        <View style={{ gap: space.sm }}>
          <SectionTitle title="Your plans" action={plans.length ? { label: 'View all', onPress: () => router.push('/plans') } : undefined} />
          {plans.length === 0 ? (
            <Card style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
              <Ionicons name="library-outline" size={28} color={c.primary} />
              <View style={{ flex: 1 }}>
                <Text style={{ color: c.text, fontWeight: '700' }}>Start a learning plan</Text>
                <Text style={{ color: c.muted, fontSize: 13 }}>Create one or import your plan JSON.</Text>
              </View>
              <View style={{ gap: space.xs }}>
                <Pressable onPress={() => router.push('/plans')} accessibilityRole="button" accessibilityLabel="Browse plans">
                  <Ionicons name="arrow-forward" size={20} color={c.primary} />
                </Pressable>
                {!data.paired ? <Button title="Pair" kind="secondary" onPress={() => router.push('/pair')} /> : null}
              </View>
            </Card>
          ) : plans.slice(0, 5).map((plan) => (
            <Pressable key={plan.id} onPress={() => openPlan(plan)} accessibilityRole="button"
              style={({ pressed }) => ({ flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.md, borderRadius: radius.card, borderWidth: 1, borderColor: c.border, backgroundColor: c.card, opacity: pressed ? 0.8 : 1 })}>
              <PlanCover name={plan.name} width={48} height={62} />
              <View style={{ flex: 1, gap: 4 }}>
                <Text style={{ color: c.text, fontWeight: '700', fontSize: 15 }} numberOfLines={1}>{plan.name}</Text>
                <Text style={{ color: c.muted, fontSize: 12 }}>{plan.progress.completed} of {plan.progress.total} topics · {plan.progress.percent ?? 0}%</Text>
              </View>
              <Ionicons name="chevron-forward" size={18} color={c.faint} />
            </Pressable>
          ))}
        </View>

      </ScrollView>
      <StatusBarShade />
    </View>
  )
}

function MetricTile({ icon, label, value, onPress }: {
  icon: keyof typeof Ionicons.glyphMap
  label: string
  value: string
  onPress?: () => void
}) {
  const c = useColors()
  const content = (
    <Card style={{ flex: 1, gap: space.xs, padding: space.md }}>
      <Ionicons name={icon} size={21} color={c.primary} />
      <Text style={{ color: c.text, fontSize: 20, fontWeight: '900' }}>{value}</Text>
      <Text style={{ color: c.muted, fontSize: 12 }}>{label}</Text>
    </Card>
  )
  return onPress
    ? <Pressable style={{ width: '47%' }} onPress={onPress} accessibilityRole="button">{content}</Pressable>
    : <View style={{ width: '47%' }}>{content}</View>
}

function formatTime(hour: number, minute: number): string {
  const date = new Date()
  date.setHours(hour, minute, 0, 0)
  return date.toLocaleTimeString(undefined, { hour: 'numeric', minute: '2-digit' })
}
