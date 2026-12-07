import { useState } from 'react'
import { Pressable, ScrollView, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, type Href } from 'expo-router'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { loadStats } from '@/data/stats'
import { TIER_COLOR, TIER_LABEL, type Badge, type BadgeTier } from '@/domain/gamification'
import { readConfig } from '@/sync/client'
import { useSync } from '@/sync/useSync'
import { usePrefs } from '@/state/prefs'
import { useQuery } from '@/state/useQuery'
import { Card, ErrorText, Loading } from '@/ui/components'
import { LevelBar, StatusBarShade } from '@/ui/dashboard'
import { radius, space, type, useColors } from '@/ui/theme'

function BadgeTile({ badge }: { badge: Badge }) {
  const c = useColors()
  const tint = TIER_COLOR[badge.tier]
  return (
    <View style={{ width: '31%', alignItems: 'center', gap: 6, paddingVertical: space.md, paddingHorizontal: 4, borderRadius: radius.md, backgroundColor: badge.earned ? c.chipOn : c.bg, opacity: badge.earned ? 1 : 0.8 }}
      accessible accessibilityLabel={`${TIER_LABEL[badge.tier]} badge, ${badge.title}: ${badge.description}. ${badge.earned ? 'Earned' : `${badge.value.toLocaleString('en-US')} of ${badge.target.toLocaleString('en-US')}`}`}>
      <View style={{ width: 56, height: 56, borderRadius: 28, alignItems: 'center', justifyContent: 'center', borderWidth: 3, borderColor: badge.earned ? tint : c.track, backgroundColor: badge.earned ? tint : c.track }}>
        <Ionicons name={(badge.earned ? badge.icon : 'lock-closed-outline') as keyof typeof Ionicons.glyphMap} size={26} color={badge.earned ? '#fff' : c.faint} />
      </View>
      <Text style={{ color: c.text, fontWeight: '700', fontSize: 12, lineHeight: 16, minHeight: 32, textAlign: 'center' }} numberOfLines={2}>{badge.title}</Text>
      {badge.earned ? (
        <Text style={{ color: tint, fontSize: 10, fontWeight: '800', letterSpacing: 0.8 }}>{TIER_LABEL[badge.tier].toUpperCase()}</Text>
      ) : (
        <>
          <View style={{ width: '70%', height: 4, borderRadius: 2, backgroundColor: c.track, overflow: 'hidden' }}>
            <View style={{ width: `${Math.round(badge.progress * 100)}%`, height: 4, backgroundColor: tint }} />
          </View>
          <Text style={{ color: c.muted, fontSize: 10 }}>{badge.value.toLocaleString('en-US')} / {badge.target.toLocaleString('en-US')}</Text>
        </>
      )}
    </View>
  )
}

const TIERS: BadgeTier[] = ['bronze', 'silver', 'gold', 'platinum']

/**
 * Badges: what you have earned first, then the three closest to unlocking, then (on request) every
 * badge grouped by tier. Leading with a wall of padlocks was discouraging.
 */
function BadgeShelf({ badges }: { badges: Badge[] }) {
  const c = useColors()
  const [all, setAll] = useState(false)
  const earned = badges.filter((b) => b.earned)
  const next = badges.filter((b) => !b.earned).sort((a, b) => b.progress - a.progress).slice(0, 3)
  const grid = (list: Badge[]) => (
    <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: space.sm, justifyContent: 'flex-start' }}>
      {list.map((b) => <BadgeTile key={b.id} badge={b} />)}
    </View>
  )
  const heading = (text: string, detail?: string) => (
    <View style={{ flexDirection: 'row', alignItems: 'baseline', gap: space.sm }}>
      <Text style={{ color: c.text, fontWeight: '800', fontSize: 14 }}>{text}</Text>
      {detail ? <Text style={{ color: c.muted, fontSize: 13 }}>{detail}</Text> : null}
    </View>
  )
  return (
    <View style={{ gap: space.lg }}>
      {earned.length ? <View style={{ gap: space.sm }}>{heading('Earned', `${earned.length} of ${badges.length}`)}{grid(earned)}</View> : null}
      {next.length ? <View style={{ gap: space.sm }}>{heading('Next up', 'closest to unlocking')}{grid(next)}</View> : null}
      <Pressable onPress={() => setAll((v) => !v)} accessibilityRole="button" accessibilityState={{ expanded: all }}
        style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 6, minHeight: 44, borderRadius: radius.pill, borderWidth: 1, borderColor: c.border }}>
        <Text style={{ color: c.text, fontWeight: '700' }}>{all ? 'Hide all badges' : `See all ${badges.length} badges`}</Text>
        <Ionicons name={all ? 'chevron-up' : 'chevron-down'} size={16} color={c.muted} />
      </Pressable>
      {all ? <AllBadges badges={badges} /> : null}
    </View>
  )
}

/** Every badge grouped by tier. */
function AllBadges({ badges }: { badges: Badge[] }) {
  const c = useColors()
  return (
    <View style={{ gap: space.lg }}>
      {TIERS.map((tier) => {
        const group = badges.filter((b) => b.tier === tier)
        const have = group.filter((b) => b.earned).length
        return (
          <View key={tier} style={{ gap: space.sm }}>
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm }}>
              <View style={{ width: 10, height: 10, borderRadius: 5, backgroundColor: TIER_COLOR[tier] }} />
              <Text style={{ color: c.text, fontWeight: '800', fontSize: 14 }}>{TIER_LABEL[tier]}</Text>
              <Text style={{ color: c.muted, fontSize: 13 }}>{have} of {group.length}</Text>
            </View>
            <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: space.sm, justifyContent: 'flex-start' }}>
              {group.map((b) => <BadgeTile key={b.id} badge={b} />)}
            </View>
          </View>
        )
      })}
    </View>
  )
}

function Row({ icon, label, detail, onPress }: { icon: keyof typeof Ionicons.glyphMap; label: string; detail?: string; onPress: () => void }) {
  const c = useColors()
  return (
    <Pressable onPress={onPress} accessibilityRole="button" style={({ pressed }) => ({ flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 52, opacity: pressed ? 0.6 : 1 })}>
      <View style={{ width: 36, height: 36, borderRadius: 12, backgroundColor: c.chipOn, alignItems: 'center', justifyContent: 'center' }}>
        <Ionicons name={icon} size={18} color={c.primary} />
      </View>
      <Text style={{ color: c.text, flex: 1, fontWeight: '600', fontSize: 15 }}>{label}</Text>
      {detail ? <Text style={{ color: c.muted, fontSize: 13 }}>{detail}</Text> : null}
      <Ionicons name="chevron-forward" size={18} color={c.faint} />
    </Pressable>
  )
}

/** Your level, lifetime numbers and badges; the way to Settings and Sync. */
export default function ProfileScreen() {
  const c = useColors()
  const insets = useSafeAreaInsets()
  const goal = usePrefs((s) => s.dailyGoal)
  const syncError = useSync((s) => s.lastError)
  const { data, error } = useQuery(async (d) => ({ stats: await loadStats(d, goal), cfg: await readConfig(d) }), `profile:${goal}`)

  if (!data) return error ? <ErrorText message={error} /> : <Loading />
  const { stats: s, cfg } = data
  const earned = s.badges.filter((b) => b.earned).length
  const numbers: { icon: keyof typeof Ionicons.glyphMap; value: number; label: string }[] = [
    { icon: 'checkmark-done', value: s.totals.topicsDone, label: 'topics done' },
    { icon: 'create', value: s.totals.notes, label: 'notes' },
    { icon: 'book', value: s.totals.reads ?? 0, label: 'notes read' },
    { icon: 'flame', value: s.totals.bestStreak, label: 'best streak' },
    { icon: 'albums', value: s.totals.cardStages, label: 'card levels gained' },
    { icon: 'refresh-circle', value: s.totals.reviewStages, label: 'reviews passed' },
    { icon: 'ribbon', value: s.totals.plansFinished, label: 'plans finished' },
    { icon: 'trophy', value: earned, label: 'badges' },
  ]

  return (
    <View style={{ flex: 1 }}>
      <ScrollView contentContainerStyle={{ padding: space.lg, paddingTop: insets.top + space.md, gap: space.lg, paddingBottom: space.xl * 2 }}>
        <View style={{ flexDirection: 'row', alignItems: 'center' }}>
          <Text style={{ ...type.display, color: c.text, flex: 1 }} accessibilityRole="header">Profile</Text>
          <Pressable onPress={() => router.push('/settings')} hitSlop={8} accessibilityRole="button" accessibilityLabel="Settings"
            style={{ width: 44, height: 44, borderRadius: 22, backgroundColor: c.card, borderWidth: 1, borderColor: c.border, alignItems: 'center', justifyContent: 'center' }}>
            <Ionicons name="settings-outline" size={20} color={c.text} />
          </Pressable>
        </View>

        <Card style={{ gap: space.lg, alignItems: 'stretch' }}>
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.lg }}>
            <View style={{ width: 76, height: 76, borderRadius: 38, backgroundColor: c.primary, alignItems: 'center', justifyContent: 'center' }}>
              <Text style={{ color: c.primaryText, fontSize: 30, fontWeight: '900' }}>{s.level.level}</Text>
            </View>
            <View style={{ flex: 1, gap: 2 }}>
              <Text style={{ color: c.text, fontSize: 22, fontWeight: '800' }}>{s.level.title}</Text>
              <Text style={{ color: c.muted }}>{s.xp.toLocaleString('en-US')} XP · {earned}/{s.badges.length} badges</Text>
            </View>
          </View>
          <LevelBar level={s.level.level} title={`${s.level.nextAt - s.xp} XP to level ${s.level.level + 1}`} into={s.level.into} span={s.level.span} />
        </Card>

        <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: space.sm }}>
          {numbers.map((n) => (
            <View key={n.label} style={{ width: '48.5%', backgroundColor: c.card, borderRadius: radius.md, borderWidth: 1, borderColor: c.border, padding: space.md, gap: 4 }}
              accessible accessibilityLabel={`${n.value} ${n.label}`}>
              <Ionicons name={n.icon} size={18} color={c.primary} />
              <Text style={{ color: c.text, fontSize: 20, fontWeight: '900' }}>{n.value.toLocaleString('en-US')}</Text>
              <Text style={{ color: c.muted, fontSize: 11 }}>{n.label}</Text>
            </View>
          ))}
        </View>

        <Card style={{ paddingVertical: space.sm, gap: 0 }}>
          <Row icon="stats-chart-outline" label="Weekly review" detail="This week vs last" onPress={() => router.push('/weekly-review' as Href)} />
          <Row icon="settings-outline" label="Settings" detail="Theme, reading font" onPress={() => router.push('/settings')} />
          <Row icon={syncError ? 'alert-circle-outline' : 'sync'} label="Sync with computer" detail={cfg.token ? (syncError ? 'Last sync failed' : 'Paired') : 'Not paired'}
            onPress={() => router.push('/sync')} />
        </Card>

        <View style={{ gap: space.sm }}>
          <Text style={{ color: c.text, fontSize: 18, fontWeight: '800' }}>Badges</Text>
          <BadgeShelf badges={s.badges} />
        </View>

        <Text style={{ color: c.muted, fontSize: 12, textAlign: 'center' }}>
          XP: 20 per topic you complete, 15 per note, 10 per review passed, 5 per flashcard level gained, 5 per note read to the end.
        </Text>
      </ScrollView>
      <StatusBarShade />
    </View>
  )
}
