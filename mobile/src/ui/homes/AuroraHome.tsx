import type { ReactNode } from 'react'
import { FlatList, Pressable, Text, View, type StyleProp, type ViewStyle } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, type Href } from 'expo-router'
import { Button } from '../components'
import { Gradient } from '../Gradient'
import { coverFor } from '../PlanCover'
import { space, type, useColors, useDesign } from '../theme'
import { ActivityMap, FLAME, GearButton, greeting, HomeScroll, lastLeft, lastPct, leftOf, Notices, openLast, openPlan, openReader, pctOf, todayLabel } from './shared'
import { ContinueBookCard } from '../ContinueBookCard'
import type { HomeViewProps } from './types'

/** Aurora: dark glass cards over soft glows and a gradient hero. */
function Glass({ children, style, accent }: { children: ReactNode; style?: StyleProp<ViewStyle>; accent?: string }) {
  const c = useColors()
  const d = useDesign()
  return <View style={[{ backgroundColor: c.card, borderWidth: 1, borderColor: accent ?? c.border, borderRadius: d.radius.card }, style]}>{children}</View>
}

function Title({ children, action }: { children: string; action?: { label: string; onPress: () => void } }) {
  const c = useColors()
  const d = useDesign()
  return (
    <View style={{ flexDirection: 'row', alignItems: 'baseline', justifyContent: 'space-between', paddingHorizontal: space.lg }}>
      <Text style={{ fontFamily: d.headFont, fontSize: 18, color: c.text }}>{children}</Text>
      {action ? (
        <Pressable onPress={action.onPress} hitSlop={8} accessibilityRole="button" accessibilityLabel={action.label}>
          <Text style={{ color: c.primary, fontWeight: '800', fontSize: 13 }}>{action.label}</Text>
        </Pressable>
      ) : null}
    </View>
  )
}

export function AuroraHome(p: HomeViewProps) {
  const c = useColors()
  const d = useDesign()
  const { stats: s, counts, plans, featured, last } = p
  const streak = s.totals.currentStreak
  const goalPct = Math.min(100, Math.round((s.actionsToday / Math.max(1, s.goal)) * 100))
  const glows = (
    <>
      <View pointerEvents="none" style={{ position: 'absolute', top: -80, left: -80, width: 300, height: 300, borderRadius: 150, backgroundColor: c.gradient[0], opacity: 0.22 }} />
      <View pointerEvents="none" style={{ position: 'absolute', top: 260, right: -110, width: 260, height: 260, borderRadius: 130, backgroundColor: c.gradient[1], opacity: 0.16 }} />
    </>
  )
  return (
    <HomeScroll p={p} overlay={glows}>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, paddingHorizontal: space.lg }}>
        <View style={{ flex: 1 }}>
          <Text style={{ ...type.caption, color: c.muted }}>{todayLabel()}</Text>
          <Text style={{ fontFamily: d.headFont, fontSize: 28, lineHeight: 34, color: c.text }}>{greeting()}</Text>
        </View>
        <Glass style={{ flexDirection: 'row', alignItems: 'center', gap: 5, paddingHorizontal: 12, height: 40, borderRadius: d.radius.pill }}>
          <Ionicons name="flame" size={16} color={streak > 0 ? FLAME : c.faint} />
          <Text accessibilityLabel={`${streak} day streak`} style={{ color: c.text, fontWeight: '800', fontSize: 13 }}>{streak}</Text>
        </Glass>
        <GearButton />
      </View>

      <View style={{ paddingHorizontal: space.lg, gap: space.md }}>
        <Notices error={p.error} />
        {last ? (
          <Gradient colors={c.gradient} style={{ borderRadius: d.radius.lg + 6, padding: 20, overflow: 'hidden' }}>
            <View pointerEvents="none" style={{ position: 'absolute', right: -30, top: -30, width: 140, height: 140, borderRadius: 70, backgroundColor: '#ffffff22' }} />
            <Text style={{ ...type.overline, color: '#ffffffd9' }}>CONTINUE</Text>
            <Text style={{ fontFamily: d.headFont, fontSize: 22, lineHeight: 27, color: '#ffffff', marginTop: 6, maxWidth: 260 }} numberOfLines={2}>{last.name}</Text>
            <Text style={{ fontSize: 13, color: '#ffffffd9', marginTop: 4 }} numberOfLines={1}>
              {last.planName}{last.hasNote ? ` · ${lastLeft(last)} min left` : ''}
            </Text>
            {last.hasNote ? (
              <View style={{ height: 6, borderRadius: 3, backgroundColor: '#ffffff40', marginTop: 16, overflow: 'hidden' }}>
                <View style={{ width: `${Math.max(3, lastPct(last))}%`, height: '100%', backgroundColor: '#ffffff' }} />
              </View>
            ) : null}
            <Pressable onPress={() => openLast(last)} accessibilityRole="button" accessibilityLabel={`Continue reading ${last.name}, ${lastPct(last)}% read`}
              style={({ pressed }) => ({ alignSelf: 'flex-start', flexDirection: 'row', alignItems: 'center', gap: 6, backgroundColor: '#ffffff', paddingHorizontal: 18, paddingVertical: 10, borderRadius: 999, marginTop: 16, opacity: pressed ? 0.85 : 1 })}>
              <Text style={{ color: c.gradient[0], fontWeight: '800', fontSize: 14 }}>Resume</Text>
              <Ionicons name="play" size={13} color={c.gradient[0]} />
            </Pressable>
          </Gradient>
        ) : null}

        <ContinueBookCard padX={0} />

        <View style={{ flexDirection: 'row', gap: space.sm }}>
          <Glass style={{ flex: 1, padding: 14 }}>
            <Text style={{ color: c.text, fontSize: 26, fontWeight: '800' }}>{s.actionsToday}<Text style={{ color: c.muted, fontSize: 15 }}>/{s.goal}</Text></Text>
            <Text style={{ ...type.caption, color: c.muted }}>daily goal</Text>
            <View style={{ height: 5, borderRadius: 3, backgroundColor: c.track, marginTop: 8, overflow: 'hidden' }}>
              <View style={{ width: `${goalPct}%`, height: '100%', backgroundColor: c.gradient[1] }} />
            </View>
          </Glass>
          <Glass style={{ flex: 1, padding: 14 }}>
            <Text style={{ color: c.text, fontSize: 26, fontWeight: '800' }}>{counts.minutesToday}<Text style={{ color: c.muted, fontSize: 15 }}>m</Text></Text>
            <Text style={{ ...type.caption, color: c.muted }}>focused</Text>
          </Glass>
          <Pressable style={{ flex: 1 }} onPress={() => router.push('/cards')} accessibilityRole="button" accessibilityLabel={`${counts.dueCards} flashcards due, review`}>
            <Glass accent={counts.dueCards > 0 ? c.gradient[1] : undefined} style={{ padding: 14, flex: 1 }}>
              <Text style={{ color: counts.dueCards > 0 ? c.gradient[1] : c.text, fontSize: 26, fontWeight: '800' }}>{counts.dueCards}</Text>
              <Text style={{ ...type.caption, color: c.muted }}>cards due</Text>
            </Glass>
          </Pressable>
        </View>
        <Text style={{ ...type.caption, color: c.muted }} numberOfLines={2}>{p.cheer}</Text>
      </View>

      <View style={{ gap: space.md }}>
        <Title action={{ label: 'Profile', onPress: () => router.push('/profile') }}>Activity</Title>
        <View style={{ paddingHorizontal: space.lg }}>
          <Glass style={{ padding: space.md }}><ActivityMap p={p} /></Glass>
        </View>
      </View>

      <View style={{ gap: space.md }}>
        <Title action={plans.length ? { label: 'See all', onPress: () => router.push('/plans') } : undefined}>Your shelf</Title>
        {plans.length === 0 ? (
          <View style={{ paddingHorizontal: space.lg }}>
            <Glass style={{ padding: space.lg, gap: space.md, alignItems: 'flex-start' }}>
              <Text style={{ fontFamily: d.headFont, fontSize: 17, color: c.text }}>Your shelf is empty</Text>
              <Text style={{ ...type.body, color: c.muted }}>Pair with your computer to bring your plans and notes here, or start a new plan.</Text>
              <View style={{ flexDirection: 'row', gap: space.sm }}>
                {!p.paired ? <Button title="Pair" onPress={() => router.push('/pair')} /> : null}
                <Button title="Browse plans" kind="secondary" onPress={() => router.push('/plans')} />
              </View>
            </Glass>
          </View>
        ) : (
          <FlatList horizontal data={plans} keyExtractor={(x) => String(x.id)} showsHorizontalScrollIndicator={false}
            contentContainerStyle={{ paddingHorizontal: space.lg, gap: space.md }}
            renderItem={({ item }) => {
              const cv = coverFor(item.name)
              return (
                <Pressable onPress={() => openPlan(item)} accessibilityRole="button" accessibilityLabel={`${item.name}, ${pctOf(item)}% done`}
                  style={({ pressed }) => ({ width: 150, transform: [{ scale: pressed ? 0.97 : 1 }] })}>
                  <Glass style={{ padding: 14 }}>
                    <Gradient colors={[cv.from, cv.to]} style={{ width: 36, height: 36, borderRadius: 12, alignItems: 'center', justifyContent: 'center' }}>
                      <Ionicons name={cv.icon} size={18} color="#ffffff" />
                    </Gradient>
                    <Text style={{ fontFamily: d.headFont, fontSize: 15, lineHeight: 20, color: c.text, marginTop: 12 }} numberOfLines={2}>{item.name}</Text>
                    <Text style={{ ...type.caption, color: c.muted, marginTop: 2, marginBottom: 10 }}>{leftOf(item)} left</Text>
                    <View style={{ height: 4, borderRadius: 2, backgroundColor: c.track, overflow: 'hidden' }}>
                      <View style={{ width: `${pctOf(item)}%`, height: '100%', backgroundColor: cv.to }} />
                    </View>
                  </Glass>
                </Pressable>
              )
            }} />
        )}
      </View>

      <View style={{ gap: space.md }}>
        <Title action={{ label: 'More picks', onPress: () => router.push('/short-read' as Href) }}>Suggested</Title>
        <View style={{ paddingHorizontal: space.lg }}>
          {featured ? (
            <Pressable onPress={() => openReader(featured.itemId)} accessibilityRole="button" accessibilityLabel={`Read ${featured.name}, ${featured.minutes} minutes`}>
              <Glass style={{ flexDirection: 'row', alignItems: 'center', gap: 12, padding: 14 }}>
                <Gradient colors={[c.gradient[1], c.gradient[0]]} style={{ width: 52, height: 52, borderRadius: 16, alignItems: 'center', justifyContent: 'center' }}>
                  <Ionicons name="book" size={22} color="#ffffff" />
                </Gradient>
                <View style={{ flex: 1 }}>
                  <Text style={{ ...type.overline, color: c.muted }} numberOfLines={1}>SUGGESTED · {featured.minutes} MIN</Text>
                  <Text style={{ fontFamily: d.headFont, fontSize: 15, lineHeight: 20, color: c.text }} numberOfLines={2}>{featured.name}</Text>
                </View>
                <Ionicons name="chevron-forward" size={18} color={c.muted} />
              </Glass>
            </Pressable>
          ) : (
            <Glass style={{ flexDirection: 'row', alignItems: 'center', gap: 12, padding: 14 }}>
              <Ionicons name="checkmark-done-circle-outline" size={28} color={c.primary} />
              <View style={{ flex: 1 }}>
                <Text style={{ ...type.heading, color: c.text }}>All caught up</Text>
                <Text style={{ ...type.caption, color: c.muted }}>Every note on your active plans has been read.</Text>
              </View>
            </Glass>
          )}
        </View>
      </View>
    </HomeScroll>
  )
}
