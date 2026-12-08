import { Pressable, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, type Href } from 'expo-router'
import { Button } from '../components'
import { space, type, useColors, useDesign } from '../theme'
import { ActivityMap, FLAME, GearButton, greeting, HomeScroll, lastLeft, lastPct, leftOf, Notices, openLast, openPlan, openReader, pctOf, ShelfToggle, useCollapsedShelf, todayLabel } from './shared'
import { ContinueBookCard } from '../ContinueBookCard'
import type { HomeViewProps } from './types'

const PAD = 22

/** Editorial: a huge headline, hairlines, one accent colour and no cards. */
export function EditorialHome(p: HomeViewProps) {
  const c = useColors()
  const d = useDesign()
  const { stats: s, counts, plans, featured, last } = p
  const shelf = useCollapsedShelf(plans)
  const streak = s.totals.currentStreak
  const hair = { borderTopWidth: 1, borderTopColor: c.border }
  const label = { fontSize: 11, letterSpacing: 1, fontWeight: '600' as const, color: c.muted }
  const stat = (value: number | string, name: string, accent?: boolean, first?: boolean) => (
    <View style={{ flex: 1, paddingLeft: first ? 0 : 16, borderLeftWidth: first ? 0 : 1, borderLeftColor: c.border }}>
      <Text style={{ fontFamily: d.headFont, fontSize: 34, lineHeight: 38, color: accent ? c.primary : c.text }}>{value}</Text>
      <Text style={{ ...label, marginTop: 2 }}>{name}</Text>
    </View>
  )
  const heading = (title: string, action?: { label: string; onPress: () => void }) => (
    <View style={{ flexDirection: 'row', alignItems: 'baseline', justifyContent: 'space-between', paddingHorizontal: PAD }}>
      <Text style={{ fontFamily: d.headFont, fontSize: 22, color: c.text }}>{title}</Text>
      {action ? (
        <Pressable onPress={action.onPress} hitSlop={8} accessibilityRole="button" accessibilityLabel={action.label}>
          <Text style={{ fontSize: 12, fontWeight: '700', color: c.primary }}>{action.label}</Text>
        </Pressable>
      ) : null}
    </View>
  )

  return (
    <HomeScroll p={p} gap={space.xl + 6}>
      <View style={{ paddingHorizontal: PAD, gap: 14 }}>
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
          <Text style={{ ...label, flex: 1, letterSpacing: 1.2 }}>{todayLabel({ weekday: 'short', day: 'numeric', month: 'short' }).toUpperCase()}</Text>
          <Ionicons name="flame" size={13} color={streak > 0 ? FLAME : c.faint} />
          <Text accessibilityLabel={`${streak} day streak, ${s.actionsToday} of ${s.goal} today`} style={{ fontSize: 12, fontWeight: '700', color: c.text }}>
            {streak}  ·  {s.actionsToday}/{s.goal} today
          </Text>
          <GearButton style={{ width: 36, height: 36, borderRadius: 18 }} />
        </View>
        <Notices error={p.error} />
        <Text style={{ fontFamily: d.headFont, fontSize: 44, lineHeight: 48, letterSpacing: -1, color: c.text }}>
          {last ? 'Pick up where you left off' : greeting()}
          <Text style={{ color: c.primary }}>.</Text>
        </Text>
        <Text style={{ ...type.body, color: c.muted }} numberOfLines={2}>{p.cheer}</Text>
      </View>

      {last ? (
        <View style={{ paddingHorizontal: PAD, gap: 18 }}>
          <View style={{ flexDirection: 'row', alignItems: 'flex-end', gap: 16 }}>
            <View style={{ width: 88, height: 120, backgroundColor: c.hero, padding: 10, justifyContent: 'flex-end' }}>
              <Text style={{ fontFamily: d.headFont, fontSize: 13, lineHeight: 15, color: c.heroText }} numberOfLines={4}
                adjustsFontSizeToFit minimumFontScale={0.6} android_hyphenationFrequency="normal" maxFontSizeMultiplier={1.2}>{last.planName}</Text>
            </View>
            <View style={{ flex: 1 }}>
              <Text style={{ ...label, fontWeight: '700', letterSpacing: 1.2 }} numberOfLines={1}>{last.planName.toUpperCase()}</Text>
              <Text style={{ fontFamily: d.headFont, fontSize: 21, lineHeight: 26, color: c.text, marginTop: 4, marginBottom: last.hasNote ? 10 : 0 }} numberOfLines={3}>{last.name}</Text>
              {last.hasNote ? (
                <>
                  <View style={{ height: 2, backgroundColor: c.track }}>
                    <View style={{ width: `${Math.max(3, lastPct(last))}%`, height: '100%', backgroundColor: c.primary }} />
                  </View>
                  <Text style={{ fontSize: 12, color: c.muted, marginTop: 6 }}>{lastPct(last)}% · {lastLeft(last)} min left</Text>
                </>
              ) : null}
            </View>
          </View>
          <Pressable onPress={() => openLast(last)} accessibilityRole="button" accessibilityLabel={`Continue reading ${last.name}, ${lastPct(last)}% read`}
            style={({ pressed }) => ({ backgroundColor: c.primary, padding: 15, alignItems: 'center', opacity: pressed ? 0.85 : 1 })}>
            <Text style={{ color: c.primaryText, fontWeight: '800', fontSize: 15, letterSpacing: 0.3 }}>Continue reading →</Text>
          </Pressable>
        </View>
      ) : null}

      <ContinueBookCard padX={PAD} />

      <View style={{ flexDirection: 'row', paddingHorizontal: PAD }}>
        {stat(streak, 'DAY STREAK', false, true)}
        {stat(counts.minutesToday, 'MIN TODAY')}
        <Pressable style={{ flex: 1 }} onPress={() => router.push('/cards')} accessibilityRole="button" accessibilityLabel={`${counts.dueCards} flashcards due, review`}>
          <View style={{ flex: 1, paddingLeft: 16, borderLeftWidth: 1, borderLeftColor: c.border }}>
            <Text style={{ fontFamily: d.headFont, fontSize: 34, lineHeight: 38, color: c.primary }}>{counts.dueCards}</Text>
            <Text style={{ ...label, marginTop: 2 }}>CARDS DUE</Text>
          </View>
        </Pressable>
      </View>

      <View style={{ gap: 6 }}>
        {heading('On your shelf', plans.length ? { label: 'See all', onPress: () => router.push('/plans') } : undefined)}
        <View style={{ paddingHorizontal: PAD }}>
          {plans.length === 0 ? (
            <View style={{ ...hair, paddingVertical: 16, gap: space.md, alignItems: 'flex-start' }}>
              <Text style={{ fontFamily: d.headFont, fontSize: 17, color: c.text }}>Your shelf is empty</Text>
              <Text style={{ ...type.body, color: c.muted }}>Pair with your computer to bring your plans and notes here, or start a new plan.</Text>
              <View style={{ flexDirection: 'row', gap: space.sm }}>
                {!p.paired ? <Button title="Pair" onPress={() => router.push('/pair')} /> : null}
                <Button title="Browse plans" kind="secondary" onPress={() => router.push('/plans')} />
              </View>
            </View>
          ) : (
            shelf.shown.map((plan, i) => (
              <Pressable key={plan.id} onPress={() => openPlan(plan)} accessibilityRole="button" accessibilityLabel={`${plan.name}, ${pctOf(plan)}% done`}
                style={{ ...hair, flexDirection: 'row', alignItems: 'center', gap: 14, paddingVertical: 14 }}>
                <Text style={{ fontFamily: d.headFont, fontSize: 20, width: 28, color: c.muted }}>{String(i + 1).padStart(2, '0')}</Text>
                <View style={{ flex: 1 }}>
                  <Text style={{ fontWeight: '700', color: c.text }} numberOfLines={1}>{plan.name}</Text>
                  <Text style={{ fontSize: 12, color: c.muted }}>{leftOf(plan)} topics left</Text>
                </View>
                <Text style={{ fontSize: 14, fontWeight: '800', color: c.text }}>{pctOf(plan)}%</Text>
              </Pressable>
            ))
          )}
          {plans.length ? <View style={hair} /> : null}
          <ShelfToggle shelf={shelf} color={c.primary} />
        </View>
      </View>

      <View style={{ gap: 8 }}>
        {heading('Suggested', { label: 'More picks', onPress: () => router.push('/short-read' as Href) })}
        <View style={{ paddingHorizontal: PAD }}>
          {featured ? (
            <Pressable onPress={() => openReader(featured.itemId)} accessibilityRole="button" accessibilityLabel={`Read ${featured.name}, ${featured.minutes} minutes`}
              style={{ ...hair, paddingTop: 14, gap: 4 }}>
              <Text style={{ ...label, fontWeight: '700', letterSpacing: 1.2 }} numberOfLines={1}>{featured.planName.toUpperCase()} · {featured.minutes} MIN</Text>
              <Text style={{ fontFamily: d.headFont, fontSize: 20, lineHeight: 26, color: c.text }} numberOfLines={3}>{featured.name}</Text>
              {featured.excerpt ? <Text style={{ ...type.body, color: c.muted }} numberOfLines={3}>{featured.excerpt}</Text> : null}
              <Text style={{ color: c.primary, fontWeight: '800', marginTop: 4 }}>Start reading →</Text>
            </Pressable>
          ) : (
            <View style={{ ...hair, paddingTop: 14 }}>
              <Text style={{ fontFamily: d.headFont, fontSize: 18, color: c.text }}>All caught up</Text>
              <Text style={{ ...type.caption, color: c.muted }}>Every note on your active plans has been read.</Text>
            </View>
          )}
        </View>
      </View>

      <View style={{ paddingHorizontal: PAD, gap: 8 }}>
        <View style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
          <Text style={{ ...label, fontWeight: '700', letterSpacing: 1.2 }}>THIS YEAR</Text>
          <Pressable onPress={() => router.push('/profile')} hitSlop={8} accessibilityRole="button" accessibilityLabel="Profile">
            <Text style={{ fontSize: 12, fontWeight: '700', color: c.primary }}>Profile</Text>
          </Pressable>
        </View>
        <ActivityMap p={p} />
      </View>
    </HomeScroll>
  )
}
