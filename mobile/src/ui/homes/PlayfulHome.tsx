import type { ReactNode } from 'react'
import { Pressable, Text, View, type StyleProp, type ViewStyle } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, type Href } from 'expo-router'
import { regionStats } from '@/domain/regions'
import { Button } from '../components'
import { coverFor } from '../PlanCover'
import { space, type, useColors, useDesign } from '../theme'
import { ActivityMap, FLAME, GearButton, greeting, HardBlock, HomeScroll, lastLeft, lastPct, leftOf, Notices, openLast, openPlan, openReader, pctOf, ShelfToggle, useCollapsedShelf, pick } from './shared'
import { ContinueBookCard } from '../ContinueBookCard'
import type { HomeViewProps } from './types'

function Block({ children, bg, style, radius }: { children: ReactNode; bg?: string; style?: StyleProp<ViewStyle>; radius?: number }) {
  const c = useColors()
  const d = useDesign()
  return (
    <HardBlock color={c.border} radius={radius ?? d.radius.card} border={Math.max(2, d.borderWidth)} bg={bg ?? c.card} style={style}>{children}</HardBlock>
  )
}

function Heading({ children, action }: { children: string; action?: { label: string; onPress: () => void } }) {
  const c = useColors()
  const d = useDesign()
  return (
    <View style={{ flexDirection: 'row', alignItems: 'baseline', justifyContent: 'space-between', paddingHorizontal: space.lg + 2 }}>
      <Text style={{ fontFamily: d.headFont, fontSize: 20, color: c.text }}>{children}</Text>
      {action ? (
        <Pressable onPress={action.onPress} hitSlop={8} accessibilityRole="button" accessibilityLabel={action.label}>
          <Text style={{ color: c.text, fontWeight: '800', fontSize: 13, textDecorationLine: 'underline' }}>{action.label}</Text>
        </Pressable>
      ) : null}
    </View>
  )
}

/** Playful: thick outlines, hard offset shadows, XP bar and a daily mission. */
export function PlayfulHome(p: HomeViewProps) {
  const c = useColors()
  const d = useDesign()
  const { stats: s, counts, plans, featured, last } = p
  const shelf = useCollapsedShelf(plans)
  const streak = s.totals.currentStreak
  const bw = Math.max(2, d.borderWidth)
  const lvl = s.level
  const xpPct = lvl.span > 0 ? Math.min(100, Math.round((lvl.into / lvl.span) * 100)) : 100
  const [t0, t1, t2] = c.tiles

  const mapStats = regionStats(plans)
  const mapTotal = mapStats.reduce((a, r) => a + r.topics, 0)
  const mapDone = mapStats.reduce((a, r) => a + r.done, 0)
  const mapSub = `${mapTotal > 0 ? Math.round((mapDone / mapTotal) * 100) : 0}% of your active plans · see how they connect`

  const segs = Math.min(10, Math.max(1, s.goal))
  const filled = Math.min(segs, s.actionsToday)

  return (
    <HomeScroll p={p} gap={space.lg + 2}>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: 10, paddingHorizontal: space.lg + 2 }}>
        <Block radius={23} bg={c.chipOn} style={{ width: 50, height: 50 }}>
          <View style={{ width: 46 - bw, height: 46 - bw, alignItems: 'center', justifyContent: 'center' }}>
            <Text style={{ fontFamily: d.headFont, fontSize: 18, color: c.text }}>{lvl.level}</Text>
          </View>
        </Block>
        <View style={{ flex: 1 }}>
          <Text style={{ fontFamily: d.headFont, fontSize: 20, color: c.text }}>{greeting()}!</Text>
          <Text style={{ ...type.caption, color: c.muted }}>Level {lvl.level} · {lvl.title} · {lvl.into} / {lvl.span} XP</Text>
        </View>
        <Block radius={d.radius.pill} bg={c.chipOn} style={{ marginRight: 4 }}>
          <View accessibilityLabel={`${streak} day streak`} style={{ flexDirection: 'row', alignItems: 'center', gap: 4, paddingHorizontal: 12, paddingVertical: 6 }}>
            <Ionicons name="flame" size={16} color={streak > 0 ? FLAME : c.faint} />
            <Text style={{ fontFamily: d.headFont, color: c.text }}>{streak}</Text>
          </View>
        </Block>
        <GearButton style={{ borderWidth: bw, borderColor: c.border }} />
      </View>

      <View style={{ paddingHorizontal: space.lg + 2, gap: space.md }}>
        <View accessibilityRole="progressbar" accessibilityLabel={`${xpPct}% to next level`} style={{ height: 12, borderRadius: 6, borderWidth: 2, borderColor: c.border, backgroundColor: c.card, overflow: 'hidden' }}>
          <View style={{ width: `${xpPct}%`, height: '100%', backgroundColor: c.done }} />
        </View>
        <Notices error={p.error} />
      </View>

      <View style={{ paddingHorizontal: space.lg + 2 }}>
        <Block bg={t0.bg}>
          <View style={{ padding: 18 }}>
            <Text style={{ ...type.overline, color: t0.fg }}>{"TODAY'S MISSION"}</Text>
            <Text style={{ fontFamily: d.headFont, fontSize: 26, lineHeight: 31, color: c.text, marginTop: 4, marginBottom: 12 }}>
              {s.actionsToday >= s.goal ? 'Mission complete!' : `Finish ${s.goal} actions`}
            </Text>
            <View style={{ flexDirection: 'row', gap: 6, marginBottom: 12 }}>
              {Array.from({ length: segs }, (_, i) => (
                <View key={i} style={{ flex: 1, height: 14, borderRadius: 7, borderWidth: i < filled ? 0 : 2.5, borderColor: c.border, backgroundColor: i < filled ? c.border : c.card }} />
              ))}
            </View>
            <Text style={{ ...type.caption, color: c.text, marginBottom: last ? 12 : 0 }} numberOfLines={2}>{p.cheer}</Text>
            {last ? (
              <Pressable onPress={() => openLast(last)} accessibilityRole="button" accessibilityLabel={`Continue reading ${last.name}, ${lastPct(last)}% read`}
                style={({ pressed }) => ({ backgroundColor: c.border, borderRadius: d.radius.md, padding: 12, alignItems: 'center', opacity: pressed ? 0.85 : 1 })}>
                <Text style={{ fontFamily: d.headFont, fontSize: 16, color: t0.bg }}>CONTINUE →</Text>
              </Pressable>
            ) : null}
          </View>
        </Block>
      </View>

      {last ? (
        <View style={{ paddingHorizontal: space.lg + 2 }}>
          <Text style={{ ...type.caption, color: c.muted }} numberOfLines={2}>
            {last.name} · {last.planName}{last.hasNote ? ` · ${lastPct(last)}% · ${lastLeft(last)} min left` : ''}
          </Text>
        </View>
      ) : null}

      <ContinueBookCard padX={space.lg + 2} />

      <View style={{ flexDirection: 'row', gap: space.md, paddingHorizontal: space.lg + 2 }}>
        <Pressable style={{ flex: 1 }} onPress={() => router.push('/cards')} accessibilityRole="button" accessibilityLabel={`${counts.dueCards} flashcards due, review`}>
          <Block bg={t1.bg}>
            <View style={{ padding: 14 }}>
              <Text style={{ fontFamily: d.headFont, fontSize: 30, lineHeight: 34, color: c.text }}>{counts.dueCards}</Text>
              <Text style={{ fontSize: 13, fontWeight: '700', color: c.text }}>cards due</Text>
            </View>
          </Block>
        </Pressable>
        <View style={{ flex: 1 }}>
          <Block bg={t2.bg}>
            <View style={{ padding: 14 }}>
              <Text style={{ fontFamily: d.headFont, fontSize: 30, lineHeight: 34, color: c.text }}>{counts.minutesToday}</Text>
              <Text style={{ fontSize: 13, fontWeight: '700', color: c.text }}>minutes today</Text>
            </View>
          </Block>
        </View>
      </View>

      <View style={{ gap: space.md }}>
        <Heading action={plans.length ? { label: 'See all', onPress: () => router.push('/plans') } : undefined}>Your courses</Heading>
        <View style={{ paddingHorizontal: space.lg + 2, gap: space.md }}>
          {plans.length === 0 ? (
            <Block>
              <View style={{ padding: 16, gap: space.md, alignItems: 'flex-start' }}>
                <Text style={{ fontFamily: d.headFont, fontSize: 17, color: c.text }}>Your shelf is empty</Text>
                <Text style={{ ...type.body, color: c.muted }}>Pair with your computer to bring your plans and notes here, or start a new plan.</Text>
                <View style={{ flexDirection: 'row', gap: space.sm }}>
                  {!p.paired ? <Button title="Pair" onPress={() => router.push('/pair')} /> : null}
                  <Button title="Browse plans" kind="secondary" onPress={() => router.push('/plans')} />
                </View>
              </View>
            </Block>
          ) : (
            shelf.shown.map((plan, i) => {
              const t = pick(c.tiles, i)
              return (
                <Pressable key={plan.id} onPress={() => openPlan(plan)} accessibilityRole="button" accessibilityLabel={`${plan.name}, ${pctOf(plan)}% done`}>
                  <Block>
                    <View style={{ flexDirection: 'row', alignItems: 'center', gap: 12, padding: 12 }}>
                      <View style={{ width: 48, height: 48, borderRadius: 14, borderWidth: bw, borderColor: c.border, backgroundColor: t.bg, alignItems: 'center', justifyContent: 'center' }}>
                        <Ionicons name={coverFor(plan.name).icon} size={22} color={t.fg} />
                      </View>
                      <View style={{ flex: 1 }}>
                        <Text style={{ fontFamily: d.headFont, fontSize: 15, color: c.text }} numberOfLines={1}>{plan.name}</Text>
                        <View style={{ height: 8, borderRadius: 4, borderWidth: 2, borderColor: c.border, marginTop: 6, overflow: 'hidden' }}>
                          <View style={{ width: `${pctOf(plan)}%`, height: '100%', backgroundColor: t.fg }} />
                        </View>
                        <Text style={{ ...type.caption, color: c.muted, marginTop: 3 }}>{leftOf(plan)} left</Text>
                      </View>
                      <Text style={{ fontFamily: d.headFont, color: c.text }}>{pctOf(plan)}%</Text>
                    </View>
                  </Block>
                </Pressable>
              )
            })
          )}
          <ShelfToggle shelf={shelf} color={c.primary} />
          {plans.length > 0 ? (
            <Pressable onPress={() => router.push('/knowledge-map' as Href)} accessibilityRole="button" accessibilityLabel={`Knowledge map, ${mapSub}`}>
              <Block bg={t1.bg}>
                <View style={{ flexDirection: 'row', alignItems: 'center', gap: 12, padding: 12, minHeight: 44 }}>
                  <Ionicons name="git-network-outline" size={24} color={t1.fg} />
                  <View style={{ flex: 1 }}>
                    <Text style={{ fontFamily: d.headFont, fontSize: 15, color: c.text }}>Knowledge map</Text>
                    <Text style={{ ...type.caption, color: c.text }}>{mapSub}</Text>
                  </View>
                  <Ionicons name="chevron-forward" size={18} color={c.text} />
                </View>
              </Block>
            </Pressable>
          ) : null}
        </View>
      </View>

      <View style={{ gap: space.md }}>
        <Heading action={{ label: 'More picks', onPress: () => router.push('/short-read' as Href) }}>Suggested read</Heading>
        <View style={{ paddingHorizontal: space.lg + 2 }}>
          {featured ? (
            <Pressable onPress={() => openReader(featured.itemId)} accessibilityRole="button" accessibilityLabel={`Read ${featured.name}, ${featured.minutes} minutes`}>
              <Block bg={t0.bg}>
                <View style={{ padding: 14, gap: 4 }}>
                  <Text style={{ ...type.overline, color: t0.fg }} numberOfLines={1}>{featured.planName.toUpperCase()} · {featured.minutes} MIN</Text>
                  <Text style={{ fontFamily: d.headFont, fontSize: 18, lineHeight: 23, color: c.text }} numberOfLines={3}>{featured.name}</Text>
                  {featured.excerpt ? <Text style={{ ...type.body, color: c.text }} numberOfLines={2}>{featured.excerpt}</Text> : null}
                </View>
              </Block>
            </Pressable>
          ) : (
            <Block>
              <View style={{ flexDirection: 'row', alignItems: 'center', gap: 12, padding: 14 }}>
                <Ionicons name="checkmark-done-circle-outline" size={28} color={c.primary} />
                <View style={{ flex: 1 }}>
                  <Text style={{ fontFamily: d.headFont, fontSize: 16, color: c.text }}>All caught up</Text>
                  <Text style={{ ...type.caption, color: c.muted }}>Every note on your active plans has been read.</Text>
                </View>
              </View>
            </Block>
          )}
        </View>
      </View>

      <View style={{ gap: space.md }}>
        <Heading action={{ label: 'Profile', onPress: () => router.push('/profile') }}>Activity</Heading>
        <View style={{ paddingHorizontal: space.lg + 2 }}>
          <Block><View style={{ padding: space.md }}><ActivityMap p={p} /></View></Block>
        </View>
      </View>
    </HomeScroll>
  )
}
