import { useEffect, useRef, useState } from 'react'
import { Alert, Animated, PanResponder, Pressable, Text, View, useWindowDimensions } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router } from 'expo-router'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { useDb } from '@/db/DbProvider'
import { FLASHCARD_BATCH_SIZE, flashcardPlans, retireCard, reviewCard, studyBatch, type DueCard, type FlashcardPlan } from '@/data/flashcards'
import { NoteView } from '@/note/NoteView'
import { haptic } from '@/platform/haptics'
import { useDataVersion } from '@/state/stores'
import { useQuery } from '@/state/useQuery'
import { Button, ErrorText, Loading } from '@/ui/components'
import { StatusBarShade } from '@/ui/dashboard'
import { ActionSheet } from '@/ui/ActionSheet'
import { radius, SERIF, space, type, useColors } from '@/ui/theme'

/** "Java · 5 due · 20 new": what a plan has waiting. */
function chipLabel(plan: FlashcardPlan): string {
  const parts = [plan.name]
  if (plan.due) parts.push(`${plan.due} due`)
  if (plan.fresh) parts.push(`${plan.fresh} new`)
  return parts.join(' · ')
}

/** What's still waiting in the plan after a finished batch. */
function batchLeftText(plan: FlashcardPlan | undefined): string {
  if (!plan || plan.due + plan.fresh === 0) return 'Nothing left in this plan for today.'
  return [plan.due ? `${plan.due} due` : '', plan.fresh ? `${plan.fresh} new` : ''].filter(Boolean).join(' and ') + ' still waiting.'
}

/** How far a card must be dragged to count as an answer. */
const SWIPE = 110

/**
 * Flashcard study: a batch from one active plan, one card at a time: cards due again first, then new
 * ones. Tap to flip; once the answer
 * shows, swipe right for "Got it" or left for "Again" (or use the buttons). Remembered spaces a
 * card out (1, 3, 7, 14, 30, 60, 120 days), Again brings it back later today.
 *
 * The batch loads once into a local queue, so answering is instant: the write happens in the
 * background instead of reloading thousands of cards after every answer.
 */
export default function CardsScreen() {
  const db = useDb()
  const c = useColors()
  const insets = useSafeAreaInsets()
  const { width } = useWindowDimensions()
  const bump = useDataVersion((s) => s.bump)
  const { data: plans, error: plansError } = useQuery((d) => flashcardPlans(d), 'flashcard-plans')
  const [selectedPlanChoice, setSelectedPlanId] = useState<number | null>(null)
  // the first plan (most due cards) is picked once and then kept: counts change as you answer, and
  // the plan you're studying mustn't switch under you or vanish once its last card is done
  if (selectedPlanChoice === null && plans?.length) setSelectedPlanId(plans[0].id)
  const [queuePlanId, setQueuePlanId] = useState<number | null>(null)
  const selectedPlanId = selectedPlanChoice !== null && (selectedPlanChoice === queuePlanId || plans?.some((plan) => plan.id === selectedPlanChoice))
    ? selectedPlanChoice
    : plans?.[0]?.id ?? null
  const { data: batch, error: cardsError, reload: reloadBatch } = useQuery(
    async (d) => ({
      planId: selectedPlanId,
      cards: selectedPlanId === null ? [] : await studyBatch(d, selectedPlanId),
    }),
    `flashcards:${selectedPlanId}`,
    { live: false },
  )
  const [queue, setQueue] = useState<DueCard[] | null>(null)
  const [source, setSource] = useState<typeof batch>()
  const [shown, setShown] = useState(false)
  const [deckOpen, setDeckOpen] = useState(false)
  const [doneCount, setDoneCount] = useState(0)
  const [rememberedCount, setRememberedCount] = useState(0)

  if (batch && batch !== source && batch.planId === selectedPlanId) {
    setSource(batch)
    setQueue(batch.cards)
    setQueuePlanId(batch.planId)
    setShown(false)
    setDoneCount(0)
    setRememberedCount(0)
  }

  const [flip] = useState(() => new Animated.Value(0))
  const [drag] = useState(() => new Animated.ValueXY())
  const card: DueCard | undefined = queue?.[0]
  const selectedPlan = plans?.find((plan) => plan.id === selectedPlanId)

  const choosePlan = (planId: number) => {
    if (planId === selectedPlanId) {
      setQueue(null)
      setQueuePlanId(null)
      setShown(false)
      setDoneCount(0)
      setRememberedCount(0)
      void reloadBatch()
      return
    }
    setSelectedPlanId(planId)
    setQueue(null)
    setQueuePlanId(null)
    setShown(false)
    setDoneCount(0)
    setRememberedCount(0)
  }
  const selected = plans?.find((p) => p.id === selectedPlanId)
  // a dropdown, not a row of chips: with long plan names only one chip fit and the others hid off-screen
  const planSelector = plans?.length ? (
    <>
      <Pressable
        onPress={() => setDeckOpen(true)}
        accessibilityRole="button"
        accessibilityLabel={`Deck: ${selected ? chipLabel(selected) : 'none chosen'}. Change deck`}
        style={({ pressed }) => ({
          flexDirection: 'row', alignItems: 'center', gap: space.sm, minHeight: 48, paddingHorizontal: space.lg, borderRadius: radius.pill,
          borderWidth: 1, borderColor: c.border, backgroundColor: pressed ? c.chipOn : c.card,
        })}
      >
        <Ionicons name="albums-outline" size={18} color={c.primary} />
        <Text style={{ color: c.muted, fontSize: 13, fontWeight: '700' }}>Deck</Text>
        <Text style={{ flex: 1, color: c.text, fontSize: 14, fontWeight: '600' }} numberOfLines={1}>{selected ? chipLabel(selected) : 'Choose a plan'}</Text>
        {plans.length > 1 ? <Text style={{ color: c.muted, fontSize: 12 }}>{plans.length} decks</Text> : null}
        <Ionicons name="chevron-down" size={18} color={c.muted} />
      </Pressable>
      <ActionSheet
        visible={deckOpen}
        onClose={() => setDeckOpen(false)}
        title="Study which plan?"
        actions={plans.map((plan) => ({ label: chipLabel(plan), icon: plan.id === selectedPlanId ? 'checkmark-circle' : 'albums-outline', onPress: () => choosePlan(plan.id) }))}
      />
    </>
  ) : null

  const reveal = () => {
    if (shown || !card) return
    haptic.tap()
    Animated.timing(flip, { toValue: 1, duration: 140, useNativeDriver: true }).start(() => {
      setShown(true)
      flip.setValue(-1)
      Animated.timing(flip, { toValue: 0, duration: 160, useNativeDriver: true }).start()
    })
  }

  const commit = (remembered: boolean) => {
    answering.current = false
    if (!card) return
    if (remembered) haptic.success()
    else haptic.soft()
    // a forgotten card comes back at the end of today's queue
    setQueue((q) => (q ? (remembered ? q.slice(1) : [...q.slice(1), q[0]]) : q))
    setShown(false)
    setDoneCount((n) => n + 1)
    if (remembered) setRememberedCount((n) => n + 1)
    drag.setValue({ x: 0, y: 0 })
    reviewCard(db, card.id, remembered)
      .then(() => bump())
      .catch((e: unknown) => Alert.alert('Couldn’t save the review', e instanceof Error ? e.message : String(e)))
  }

  // one answer per card: a second tap during the 200 ms fly-out would review the same card twice
  // and skip the next one
  const answering = useRef(false)
  const answer = (remembered: boolean) => {
    if (!card || !shown || answering.current) return
    answering.current = true
    Animated.timing(drag, { toValue: { x: (remembered ? 1 : -1) * width * 1.2, y: 0 }, duration: 200, useNativeDriver: true })
      .start(() => commit(remembered))
  }

  // the gesture reads the latest state through a ref (it's created once)
  const latest = useRef({ shown, answer })
  useEffect(() => {
    latest.current = { shown, answer }
  })
  // the callbacks read `latest` only when a gesture happens, never while rendering
  // eslint-disable-next-line react-hooks/refs
  const [pan] = useState(() => PanResponder.create({
    onMoveShouldSetPanResponder: (_e, g) => latest.current.shown && Math.abs(g.dx) > 8 && Math.abs(g.dx) > Math.abs(g.dy),
    onMoveShouldSetPanResponderCapture: (_e, g) => latest.current.shown && Math.abs(g.dx) > 8 && Math.abs(g.dx) > Math.abs(g.dy),
    onPanResponderMove: (_e, g) => drag.setValue({ x: g.dx, y: g.dy * 0.15 }),
    onPanResponderRelease: (_e, g) => {
      if (Math.abs(g.dx) > SWIPE) latest.current.answer(g.dx > 0)
      else Animated.spring(drag, { toValue: { x: 0, y: 0 }, useNativeDriver: true, friction: 6 }).start()
    },
    onPanResponderTerminate: () => Animated.spring(drag, { toValue: { x: 0, y: 0 }, useNativeDriver: true }).start(),
  }))

  const retire = () => {
    if (!card) return
    Alert.alert('Stop reviewing this card?', 'It will no longer appear in your flashcard queue on this phone.', [
      { text: 'Cancel', style: 'cancel' },
      {
        text: "Don't show again",
        style: 'destructive',
        onPress: () => {
          setQueue((q) => (q ? q.slice(1) : q))
          setShown(false)
          retireCard(db, card.id)
            .then(() => bump())
            .catch((e: unknown) => Alert.alert('Couldn’t hide this card', e instanceof Error ? e.message : String(e)))
        },
      },
    ])
  }

  if (!plans) return plansError ? <ErrorText message={plansError} /> : <Loading />

  if (plans.length === 0) {
    return (
      <View style={{ flex: 1, backgroundColor: c.bg, alignItems: 'center', justifyContent: 'center', padding: space.xl, gap: space.lg }}>
        <Text style={{ ...type.title, color: c.text, textAlign: 'center' }}>All caught up</Text>
        <Text style={{ ...type.body, color: c.muted, textAlign: 'center' }}>No cards are due and every card has been seen. Write Q: / A: lines in a note to add more.</Text>
        <Button title="Browse plans" onPress={() => router.push('/plans')} />
      </View>
    )
  }

  if (selectedPlanId === null) {
    return (
      <View style={{ flex: 1, backgroundColor: c.bg, paddingTop: insets.top + space.md, paddingHorizontal: space.lg, gap: space.lg }}>
        {planSelector}
        <Text style={{ ...type.body, color: c.muted, textAlign: 'center' }}>Choose a plan to study.</Text>
      </View>
    )
  }

  if (!batch || batch.planId !== selectedPlanId || queuePlanId !== selectedPlanId || !queue) {
    return (
      <View style={{ flex: 1, backgroundColor: c.bg, paddingTop: insets.top + space.md, paddingHorizontal: space.lg, gap: space.lg }}>
        {planSelector}
        {cardsError ? <ErrorText message={cardsError} /> : <Loading />}
      </View>
    )
  }

  if (!card) {
    return (
      <View style={{ flex: 1, backgroundColor: c.bg, paddingTop: insets.top + space.md, paddingHorizontal: space.lg, paddingBottom: space.lg, gap: space.lg }}>
        {planSelector}
        <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center', padding: space.xl, gap: space.lg }}>
          <View style={{ width: 96, height: 96, borderRadius: 48, backgroundColor: c.chipOn, alignItems: 'center', justifyContent: 'center' }}>
            <Ionicons name={doneCount ? 'trophy' : 'albums-outline'} size={44} color={c.primary} />
          </View>
          <Text style={{ ...type.title, color: c.text, textAlign: 'center' }}>
            {doneCount ? `${doneCount} card${doneCount === 1 ? '' : 's'} reviewed` : 'Nothing to study here'}
          </Text>
          <Text style={{ ...type.body, color: c.muted, textAlign: 'center' }}>
            {doneCount
              ? `${rememberedCount} remembered · ${doneCount - rememberedCount} to see again. ${batchLeftText(selectedPlan)}`
              : `${selectedPlan?.name ?? 'This plan'} has no cards due and none new.`}
          </Text>
          {doneCount && selectedPlan && selectedPlan.due + selectedPlan.fresh > 0 ? (
            <Button
              title={`Load another ${Math.min(FLASHCARD_BATCH_SIZE, selectedPlan.due + selectedPlan.fresh)}`}
              onPress={() => {
                setQueue(null)
                setQueuePlanId(null)
                setShown(false)
                setDoneCount(0)
                setRememberedCount(0)
                void reloadBatch()
              }}
            />
          ) : null}
          {!doneCount ? <Button title="Browse plans" onPress={() => router.push('/plans')} /> : null}
        </View>
      </View>
    )
  }

  const total = queue.length + doneCount
  const rotateY = flip.interpolate({ inputRange: [-1, 0, 1], outputRange: ['-90deg', '0deg', '90deg'] })
  const tilt = drag.x.interpolate({ inputRange: [-width, 0, width], outputRange: ['-12deg', '0deg', '12deg'] })
  const gotIt = drag.x.interpolate({ inputRange: [0, SWIPE], outputRange: [0, 1], extrapolate: 'clamp' })
  const again = drag.x.interpolate({ inputRange: [-SWIPE, 0], outputRange: [1, 0], extrapolate: 'clamp' })

  return (
    <View style={{ flex: 1, backgroundColor: c.bg, paddingTop: insets.top + space.md, paddingHorizontal: space.lg, paddingBottom: space.lg, gap: space.lg }}>
      <View style={{ gap: space.sm }}>
        <View style={{ flexDirection: 'row', alignItems: 'baseline', justifyContent: 'space-between' }}>
          <Text style={{ ...type.display, color: c.text }} accessibilityRole="header">Flashcards</Text>
          <Text style={{ ...type.caption, color: c.muted }}>
            <Text style={{ color: c.primary, fontWeight: '800' }}>{doneCount}</Text> done · {queue.length.toLocaleString()} left in this deck
          </Text>
        </View>
        <View style={{ height: 4, borderRadius: 2, backgroundColor: c.track, overflow: 'hidden' }}>
          <View style={{ width: `${Math.round((doneCount / Math.max(1, total)) * 100)}%`, height: '100%', backgroundColor: c.primary }} />
        </View>
      </View>

      {planSelector}

      <View style={{ flex: 1 }}>
        {/* the next card peeks out underneath, like a stack */}
        {queue.length > 1 ? (
          <View style={{ position: 'absolute', left: 14, right: 14, top: 14, bottom: -10, borderRadius: radius.lg, backgroundColor: c.card, borderWidth: 1, borderColor: c.border, opacity: 0.7 }} />
        ) : null}
        <Animated.View
          {...pan.panHandlers}
          style={{
            flex: 1,
            transform: [{ translateX: drag.x }, { translateY: drag.y }, { rotate: tilt }, { perspective: 1000 }, { rotateY }],
          }}
        >
          <Pressable
            onPress={reveal}
            disabled={shown}
            accessibilityRole="button"
            accessibilityLabel={shown ? 'Answer shown' : `Question: ${card.question}. Tap to show the answer`}
            style={{ flex: 1, borderRadius: radius.lg, backgroundColor: c.card, borderWidth: 1, borderColor: c.border, padding: space.xl, gap: space.lg, overflow: 'hidden', elevation: 4, shadowColor: '#000', shadowOpacity: 0.08, shadowRadius: 14, shadowOffset: { width: 0, height: 6 } }}
          >
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm }}>
              <Pressable onPress={() => router.push({ pathname: '/item/[id]', params: { id: String(card.itemId) } })} accessibilityRole="link" hitSlop={8} style={{ flex: 1 }}>
                <Text style={{ color: c.primary, fontSize: 13, fontWeight: '700' }} numberOfLines={2}>{card.itemName}</Text>
              </Pressable>
              <Text style={{ ...type.overline, color: card.isNew ? c.muted : c.warn }}>{card.isNew ? 'NEW' : 'REVIEW'}</Text>
              <Pressable onPress={retire} hitSlop={10} accessibilityRole="button" accessibilityLabel="Card options: stop reviewing this card"
                style={{ width: 32, height: 32, alignItems: 'center', justifyContent: 'center', marginRight: -8 }}>
                <Ionicons name="ellipsis-vertical" size={18} color={c.muted} />
              </Pressable>
            </View>

            {shown ? (
              <>
                <Text selectable style={{ fontFamily: SERIF, fontSize: 17, lineHeight: 23, color: c.text }}>{card.question}</Text>
                <Text style={{ ...type.overline, color: c.muted, marginBottom: -space.sm }}>ANSWER</Text>
                <View style={{ height: 1, backgroundColor: c.border }} />
                <View style={{ flex: 1 }}>
                  {/* answers are Markdown in Markdown notes; HTML notes' answers are plain lines */}
                  <NoteView content={card.answer} format="MARKDOWN" names={[]} />
                </View>
              </>
            ) : (
              <>
                <View style={{ flex: 1, justifyContent: 'center' }}>
                  <Text selectable style={{ fontFamily: SERIF, fontSize: 26, lineHeight: 34, color: c.text, textAlign: 'center' }}>{card.question}</Text>
                </View>
                <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 6 }}>
                  <Ionicons name="sync-outline" size={14} color={c.faint} />
                  <Text style={{ ...type.caption, color: c.muted }}>Tap to flip</Text>
                </View>
              </>
            )}

            {/* swipe labels */}
            <Animated.View pointerEvents="none" style={{ position: 'absolute', top: space.xl, right: space.xl, opacity: gotIt, transform: [{ rotate: '12deg' }], borderWidth: 2, borderColor: c.primary, borderRadius: radius.sm, paddingHorizontal: 10, paddingVertical: 4 }}>
              <Text style={{ color: c.primary, fontWeight: '900', letterSpacing: 1 }}>GOT IT</Text>
            </Animated.View>
            <Animated.View pointerEvents="none" style={{ position: 'absolute', top: space.xl, left: space.xl, opacity: again, transform: [{ rotate: '-12deg' }], borderWidth: 2, borderColor: c.warn, borderRadius: radius.sm, paddingHorizontal: 10, paddingVertical: 4 }}>
              <Text style={{ color: c.warn, fontWeight: '900', letterSpacing: 1 }}>AGAIN</Text>
            </Animated.View>
          </Pressable>
        </Animated.View>
      </View>

      {shown ? (
        <View style={{ flexDirection: 'row', gap: space.md }}>
          <Pressable onPress={() => answer(false)} accessibilityRole="button" accessibilityLabel="Again: show this card later today"
            style={({ pressed }) => ({ flex: 1, minHeight: 56, borderRadius: radius.pill, borderWidth: 1.5, borderColor: c.warn, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 8, opacity: pressed ? 0.75 : 1 })}>
            <Ionicons name="refresh" size={18} color={c.warn} />
            <Text style={{ color: c.warn, fontWeight: '800', fontSize: 16 }}>Again</Text>
          </Pressable>
          <Pressable onPress={() => answer(true)} accessibilityRole="button" accessibilityLabel="Got it"
            style={({ pressed }) => ({ flex: 1, minHeight: 56, borderRadius: radius.pill, backgroundColor: c.primary, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 8, opacity: pressed ? 0.85 : 1 })}>
            <Ionicons name="checkmark" size={20} color={c.primaryText} />
            <Text style={{ color: c.primaryText, fontWeight: '800', fontSize: 16 }}>Got it</Text>
          </Pressable>
        </View>
      ) : (
        <Pressable onPress={reveal} accessibilityRole="button"
          style={({ pressed }) => ({ minHeight: 56, borderRadius: radius.pill, backgroundColor: c.primary, alignItems: 'center', justifyContent: 'center', opacity: pressed ? 0.85 : 1 })}>
          <Text style={{ color: c.primaryText, fontWeight: '800', fontSize: 16 }}>Show answer</Text>
        </Pressable>
      )}
      <StatusBarShade />
    </View>
  )
}
