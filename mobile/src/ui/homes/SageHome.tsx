import { FlatList, Pressable, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, type Href } from 'expo-router'
import { Button } from '../components'
import { GoalRing } from '../dashboard'
import { coverFor } from '../PlanCover'
import { space, type, useColors, useDesign } from '../theme'
import { ActivityMap, FLAME, GearButton, greeting, HomeScroll, lastLeft, lastPct, leftOf, Notices, openLast, openPlan, openReader, pctOf, pick } from './shared'
import { ContinueBookCard } from '../ContinueBookCard'
import type { HomeViewProps } from './types'

/** Sage: soft pastel tiles, big rounded corners, calm. */
export function SageHome(p: HomeViewProps) {
  const c = useColors()
  const d = useDesign()
  const { stats: s, counts, plans, featured, last } = p
  const streak = s.totals.currentStreak
  const left = s.goal - s.actionsToday
  const shadow = d.shadow === 'none' ? {} : { shadowColor: c.shadowColor, shadowOpacity: 0.12, shadowRadius: 14, shadowOffset: { width: 0, height: 6 }, elevation: 3 }
  const card = { backgroundColor: c.card, borderRadius: d.radius.lg + 6, ...shadow }
  const [t0, t1, t2] = c.tiles

  const heading = (title: string, action?: { label: string; onPress: () => void }) => (
    <View style={{ flexDirection: 'row', alignItems: 'baseline', justifyContent: 'space-between', paddingHorizontal: space.xl - 2 }}>
      <Text style={{ fontFamily: d.headFont, fontSize: 18, color: c.text }}>{title}</Text>
      {action ? (
        <Pressable onPress={action.onPress} hitSlop={8} accessibilityRole="button" accessibilityLabel={action.label}>
          <Text style={{ color: c.primary, fontWeight: '800', fontSize: 13 }}>{action.label}</Text>
        </Pressable>
      ) : null}
    </View>
  )

  return (
    <HomeScroll p={p}>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, paddingHorizontal: space.lg + 4 }}>
        <View style={{ width: 46, height: 46, borderRadius: 23, backgroundColor: t0.bg, alignItems: 'center', justifyContent: 'center' }}>
          <Ionicons name="leaf" size={22} color={t0.fg} />
        </View>
        <View style={{ flex: 1 }}>
          <Text style={{ ...type.caption, fontSize: 13, color: c.muted }}>{greeting()}</Text>
          <Text style={{ fontFamily: d.headFont, fontSize: 22, lineHeight: 28, color: c.text }}>Ready to learn?</Text>
        </View>
        <GearButton />
      </View>

      <View style={{ paddingHorizontal: space.lg, gap: space.md }}>
        <Notices error={p.error} />
        <View style={{ ...card, backgroundColor: c.primary, padding: 20, flexDirection: 'row', alignItems: 'center', gap: 16 }}>
          <GoalRing value={s.actionsToday} goal={s.goal} size={84}>
            <Text style={{ color: c.primaryText, fontSize: 18, fontWeight: '800' }}>{s.actionsToday}/{s.goal}</Text>
          </GoalRing>
          <View style={{ flex: 1, gap: 4 }}>
            <Text style={{ fontFamily: d.headFont, fontSize: 18, lineHeight: 23, color: c.primaryText }}>
              {left > 0 ? `${left} more to reach today's goal` : "Today's goal is done"}
            </Text>
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: 5 }}>
              <Ionicons name="flame" size={14} color={streak > 0 ? FLAME : c.primaryText} />
              <Text style={{ fontSize: 13, color: c.primaryText, opacity: 0.9 }}>{streak}-day streak · {counts.minutesToday} min</Text>
            </View>
            <Text style={{ fontSize: 12, color: c.primaryText, opacity: 0.8 }} numberOfLines={2}>{p.cheer}</Text>
          </View>
        </View>

        <View style={{ flexDirection: 'row', gap: space.sm }}>
          <Pressable style={{ flex: 1 }} onPress={() => router.push('/cards')} accessibilityRole="button" accessibilityLabel={`${counts.dueCards} flashcards due, review`}>
            <View style={{ backgroundColor: t1.bg, borderRadius: d.radius.lg + 2, padding: 16 }}>
              <Ionicons name="albums" size={22} color={t1.fg} />
              <Text style={{ fontWeight: '800', color: c.text, marginTop: 6 }}>{counts.dueCards} card{counts.dueCards === 1 ? '' : 's'}</Text>
              <Text style={{ fontSize: 12, color: t1.fg }}>due today</Text>
            </View>
          </Pressable>
          <Pressable style={{ flex: 1 }} disabled={!featured} onPress={() => featured && openReader(featured.itemId)} accessibilityRole="button"
            accessibilityLabel={featured ? `Read ${featured.name}, ${featured.minutes} minutes` : 'All caught up'}>
            <View style={{ backgroundColor: t2.bg, borderRadius: d.radius.lg + 2, padding: 16 }}>
              <Ionicons name="book" size={22} color={t2.fg} />
              <Text style={{ fontWeight: '800', color: c.text, marginTop: 6 }} numberOfLines={1}>{featured ? `${featured.minutes} min read` : 'All caught up'}</Text>
              <Text style={{ fontSize: 12, color: t2.fg }} numberOfLines={1}>{featured ? featured.name : 'nothing unread'}</Text>
            </View>
          </Pressable>
        </View>
      </View>

      {last ? (
        <View style={{ gap: space.md }}>
          {heading('Pick up where you left off')}
          <View style={{ paddingHorizontal: space.lg }}>
            <Pressable onPress={() => openLast(last)} accessibilityRole="button" accessibilityLabel={`Continue reading ${last.name}, ${lastPct(last)}% read`}
              style={({ pressed }) => ({ ...card, flexDirection: 'row', alignItems: 'center', gap: 14, padding: 14, transform: [{ scale: pressed ? 0.985 : 1 }] })}>
              <View style={{ width: 64, height: 84, borderRadius: 14, backgroundColor: c.primary, justifyContent: 'flex-end', padding: 8 }}>
                <Text style={{ color: c.primaryText, fontWeight: '800', fontSize: 11, lineHeight: 12 }} numberOfLines={3}>{last.planName}</Text>
              </View>
              <View style={{ flex: 1 }}>
                <Text style={{ fontFamily: d.headFont, fontSize: 16, lineHeight: 21, color: c.text }} numberOfLines={2}>{last.name}</Text>
                <Text style={{ ...type.caption, color: c.muted, marginTop: 3, marginBottom: last.hasNote ? 10 : 0 }} numberOfLines={1}>
                  {last.planName}{last.hasNote ? ` · ${lastLeft(last)} min left` : ''}
                </Text>
                {last.hasNote ? (
                  <View style={{ height: 8, borderRadius: 4, backgroundColor: c.track, overflow: 'hidden' }}>
                    <View style={{ width: `${Math.max(3, lastPct(last))}%`, height: '100%', backgroundColor: c.primary, borderRadius: 4 }} />
                  </View>
                ) : null}
              </View>
            </Pressable>
          </View>
        </View>
      ) : null}

      <ContinueBookCard />

      <View style={{ gap: space.md }}>
        {heading('My plans', plans.length ? { label: 'See all', onPress: () => router.push('/plans') } : undefined)}
        {plans.length === 0 ? (
          <View style={{ paddingHorizontal: space.lg }}>
            <View style={{ ...card, padding: 18, gap: space.md, alignItems: 'flex-start' }}>
              <Text style={{ fontFamily: d.headFont, fontSize: 17, color: c.text }}>Your shelf is empty</Text>
              <Text style={{ ...type.body, color: c.muted }}>Pair with your computer to bring your plans and notes here, or start a new plan.</Text>
              <View style={{ flexDirection: 'row', gap: space.sm }}>
                {!p.paired ? <Button title="Pair" onPress={() => router.push('/pair')} /> : null}
                <Button title="Browse plans" kind="secondary" onPress={() => router.push('/plans')} />
              </View>
            </View>
          </View>
        ) : (
          <FlatList horizontal data={plans} keyExtractor={(x) => String(x.id)} showsHorizontalScrollIndicator={false}
            contentContainerStyle={{ paddingHorizontal: space.lg, gap: space.md }}
            renderItem={({ item, index }) => {
              const t = pick(c.tiles, index)
              return (
                <Pressable onPress={() => openPlan(item)} accessibilityRole="button" accessibilityLabel={`${item.name}, ${pctOf(item)}% done`}
                  style={({ pressed }) => ({ width: 130, height: 150, backgroundColor: t.bg, borderRadius: d.radius.lg + 4, padding: 16, justifyContent: 'space-between', transform: [{ scale: pressed ? 0.97 : 1 }] })}>
                  <Ionicons name={coverFor(item.name).icon} size={26} color={t.fg} />
                  <View>
                    <Text style={{ fontFamily: d.headFont, fontSize: 15, lineHeight: 19, color: c.text }} numberOfLines={2}>{item.name}</Text>
                    <Text style={{ fontSize: 12, color: t.fg }}>{pctOf(item)}% · {leftOf(item)} left</Text>
                  </View>
                </Pressable>
              )
            }} />
        )}
      </View>

      <View style={{ paddingHorizontal: space.lg, gap: space.md }}>
        <View style={{ flexDirection: 'row', justifyContent: 'flex-end' }}>
          <Pressable onPress={() => router.push('/short-read' as Href)} hitSlop={8} accessibilityRole="button" accessibilityLabel="More picks">
            <Text style={{ color: c.primary, fontWeight: '800', fontSize: 13 }}>More picks</Text>
          </Pressable>
        </View>
        <View style={{ ...card, padding: 16, gap: space.sm }}>
          <View style={{ flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' }}>
            <Text style={{ fontFamily: d.headFont, fontSize: 16, color: c.text }}>Activity</Text>
            <Pressable onPress={() => router.push('/profile')} hitSlop={8} accessibilityRole="button" accessibilityLabel="Profile">
              <Text style={{ ...type.caption, color: c.muted }}>Profile</Text>
            </Pressable>
          </View>
          <ActivityMap p={p} />
        </View>
      </View>
    </HomeScroll>
  )
}
