import { useCallback, useEffect, useRef, useState } from 'react'
import { ActivityIndicator, AppState, BackHandler, Modal, Pressable, StatusBar, Text, TextInput, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router } from 'expo-router'
import { activateKeepAwakeAsync, deactivateKeepAwake } from 'expo-keep-awake'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { useDb } from '@/db/DbProvider'
import { getItemDetail, type ItemDetail } from '@/data/itemDetail'
import { markShortRead, pickWakeRead } from '@/data/shortRead'
import { readWakeAlarm, recordWakeOutcome } from '@/data/wakeAlarm'
import {
  AWAKE, EMERGENCY_HOLD_MS, answerCheckIn, pauseAwake, emergencyPhrase, formatClock, interact, phraseMatches, scrollCounts, startAwake, tick,
  type AwakeState, type WakeAlarmSettings,
} from '@/domain/wakeAlarm'
import { haptic } from '@/platform/haptics'
import { alarmState, nativeAlarm, type NativeAlarmState } from '@/platform/wakeAlarm'
import { NoteView } from '@/note/NoteView'
import { useDataVersion } from '@/state/stores'
import { radius, space, type, useColors } from '@/ui/theme'

const KEEP_AWAKE_TAG = 'tomo-wake-alarm'
/** How often the next "ring again" is pushed forward while the reader is awake. */
const HEARTBEAT_MS = 20_000
const END = 0.97

const clockText = (d: Date) => d.toLocaleTimeString(undefined, { hour: 'numeric', minute: '2-digit' })

/**
 * The wake-up alarm's screen. While it rings: one button, "Start reading". Then a light note from
 * the chosen plans, with a timer that counts only active reading. Doze off (no scrolling, a missed
 * "Still awake?" check, leaving the app) and the alarm rings again after the recheck delay. When the
 * timer reaches the target, the morning is done. No Stop, no Snooze; only an awkward emergency exit.
 */
export default function WakeAlarmScreen() {
  const db = useDb()
  const c = useColors()
  const insets = useSafeAreaInsets()
  const bump = useDataVersion((s) => s.bump)
  const [nat, setNat] = useState<NativeAlarmState | null>(() => alarmState())
  const [settings, setSettings] = useState<WakeAlarmSettings | null>(null)
  const [finished, setFinished] = useState<'done' | 'skipped' | null>(null)
  const [emergency, setEmergency] = useState(false)

  const refresh = useCallback(() => setNat(alarmState()), [])
  useEffect(() => {
    void readWakeAlarm(db).then(setSettings).catch(() => undefined)
  }, [db])
  useEffect(() => {
    if (!nativeAlarm) return
    const sub = nativeAlarm.addListener('onChange', refresh)
    const app = AppState.addEventListener('change', (s) => { if (s === 'active') refresh() })
    return () => { sub.remove(); app.remove() }
  }, [refresh])

  const inSession = !!nat?.sessionActive && !finished
  // no way back to the app while the morning is on
  useEffect(() => {
    if (!inSession) return
    const sub = BackHandler.addEventListener('hardwareBackPress', () => true)
    return () => sub.remove()
  }, [inSession])

  const leave = () => {
    // only now: cleared when the morning ended, the result would vanish behind the lock screen
    nativeAlarm?.setShowOverLockScreen(false)
    if (router.canGoBack()) router.back()
    else router.replace('/')
  }

  const finish = useCallback(async (outcome: 'done' | 'skipped') => {
    const state = alarmState()
    nativeAlarm?.finishSession(outcome)
    void Promise.resolve(deactivateKeepAwake(KEEP_AWAKE_TAG)).catch(() => undefined)
    if (state?.day && !state.test) await recordWakeOutcome(db, state.day, outcome).catch(() => undefined)
    setFinished(outcome)
    refresh()
    if (outcome === 'done') haptic.success()
  }, [db, refresh])

  if (finished) return <Finished outcome={finished} onClose={leave} />
  if (!nat?.sessionActive || !settings) {
    return (
      <View style={{ flex: 1, backgroundColor: c.bg, alignItems: 'center', justifyContent: 'center', padding: space.xl, gap: space.lg }}>
        {nat?.sessionActive ? <ActivityIndicator color={c.primary} /> : (
          <>
            <Ionicons name="alarm-outline" size={48} color={c.muted} />
            <Text style={{ ...type.title, color: c.text, textAlign: 'center' }}>No alarm is ringing</Text>
            <Pressable onPress={leave} accessibilityRole="button" style={{ minHeight: 48, justifyContent: 'center', paddingHorizontal: space.xl, borderRadius: radius.pill, backgroundColor: c.primary }}>
              <Text style={{ color: c.primaryText, fontWeight: '800' }}>Back to Tomo</Text>
            </Pressable>
          </>
        )}
      </View>
    )
  }

  const targetMs = settings.readMinutes * 60_000
  return (
    <View style={{ flex: 1, backgroundColor: '#0b0d0c' }}>
      <StatusBar barStyle="light-content" />
      {!nat.reading ? (
        <Ringing
          state={nat}
          targetMs={targetMs}
          onStart={() => {
            nativeAlarm?.startReading()
            haptic.tap()
            refresh()
          }}
        />
      ) : (
        <Reading
          state={nat}
          settings={settings}
          targetMs={targetMs}
          paused={emergency}
          onFinish={() => void finish('done')}
          onRead={bump}
        />
      )}
      <Pressable onPress={() => setEmergency(true)} accessibilityRole="button" accessibilityLabel="Emergency exit"
        style={{ position: 'absolute', right: space.lg, bottom: insets.bottom + space.sm, padding: space.sm }}>
        {/* faint on purpose, but readable on both the dark ringing screen and the light page */}
        <Text style={{ color: nat.reading ? c.faint : '#ffffff77', fontSize: 12 }}>Emergency exit</Text>
      </Pressable>
      {emergency ? <EmergencyExit onCancel={() => setEmergency(false)} onConfirm={() => { setEmergency(false); void finish('skipped') }} /> : null}
    </View>
  )
}

function Ringing({ state, targetMs, onStart }: { state: NativeAlarmState; targetMs: number; onStart: () => void }) {
  const c = useColors()
  const [now, setNow] = useState(() => new Date())
  useEffect(() => {
    const t = setInterval(() => setNow(new Date()), 1000)
    return () => clearInterval(t)
  }, [])
  const resumed = state.activeMs > 0
  return (
    <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center', padding: space.xl, gap: space.lg }}>
      <Text style={{ ...type.overline, color: c.heroAccent }}>{state.test ? 'TEST ALARM' : state.ringCount > 1 ? `RING ${state.ringCount} OF ${state.maxRings}` : 'GOOD MORNING'}</Text>
      <Text style={{ color: '#fff', fontSize: 72, fontWeight: '200', fontVariant: ['tabular-nums'] }}>{clockText(now)}</Text>
      <Text style={{ color: '#ffffffcc', fontSize: 17, textAlign: 'center', lineHeight: 24 }}>
        {resumed
          ? `You dozed off. ${formatClock(state.activeMs)} of ${formatClock(targetMs)} already read: finish the rest to stop the alarm.`
          : `Read for ${Math.round(targetMs / 60_000)} minutes to stop the alarm.`}
      </Text>
      <Pressable onPress={onStart} accessibilityRole="button" accessibilityLabel={resumed ? 'Continue reading' : 'Start reading'}
        style={({ pressed }) => ({
          marginTop: space.xl, minHeight: 72, minWidth: 260, borderRadius: radius.pill, alignItems: 'center', justifyContent: 'center',
          flexDirection: 'row', gap: space.md, backgroundColor: c.heroAccent, opacity: pressed ? 0.8 : 1,
        })}>
        <Ionicons name="book-outline" size={26} color="#0b0d0c" />
        <Text style={{ color: '#0b0d0c', fontSize: 20, fontWeight: '800' }}>{resumed ? 'Continue reading' : 'Start reading'}</Text>
      </Pressable>
      <Text style={{ color: '#ffffff77', fontSize: 13, textAlign: 'center' }}>
        {state.ringing
          ? `The sound stops when you start. Doze off and it rings again after ${Math.round(state.recheckMs / 60_000)} minutes.`
          : state.reringAt > 0
            ? `Missed it? It rings again at ${clockText(new Date(state.reringAt))} unless you start now.`
            : 'Start now to finish your morning reading.'}
      </Text>
    </View>
  )
}

function Reading({ state, settings, targetMs, paused, onFinish, onRead }: {
  state: NativeAlarmState
  settings: WakeAlarmSettings
  targetMs: number
  /** the emergency exit dialog is open */
  paused: boolean
  onFinish: () => void
  onRead: () => void
}) {
  const db = useDb()
  const c = useColors()
  const insets = useSafeAreaInsets()
  const [detail, setDetail] = useState<ItemDetail | null>(null)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [atEnd, setAtEnd] = useState(false)
  const [awake, setAwake] = useState<AwakeState>(() => startAwake(Date.now(), state.activeMs))
  const awakeRef = useRef(awake)
  useEffect(() => { awakeRef.current = awake }, [awake])
  const [reringAt, setReringAt] = useState<Date | null>(null)
  const seen = useRef<number[]>([])
  const lastScroll = useRef({ at: 0, fraction: 0 })
  const marked = useRef(false)
  const finishedRef = useRef(false)
  const recheckMs = state.recheckMs
  const pausedRef = useRef(paused)
  useEffect(() => { pausedRef.current = paused }, [paused])
  const detailId = useRef(-1)
  useEffect(() => { detailId.current = detail?.item.id ?? -1 }, [detail])

  // the note: the one being read before a re-ring, else a fresh light pick
  const [resumeId] = useState(() => (state.itemId > 0 ? state.itemId : null))
  const fetchNote = useCallback(async (fresh: boolean): Promise<ItemDetail | string> => {
    try {
      let found = !fresh && resumeId ? await getItemDetail(db, resumeId) : null
      if (!found) {
        const pick = await pickWakeRead(db, settings.planIds, seen.current, Math.max(10, settings.readMinutes * 2))
        found = pick ? await getItemDetail(db, pick.itemId) : null
      }
      if (!found || !found.note.content?.trim() || !found.note.format) return 'There is no note to read. Add notes to the chosen plans, or use the emergency exit.'
      return found
    } catch (e) {
      return e instanceof Error ? e.message : String(e)
    }
  }, [db, resumeId, settings.planIds, settings.readMinutes])
  const show = useCallback((result: ItemDetail | string) => {
    if (typeof result === 'string') {
      setLoadError(result)
      return
    }
    setLoadError(null)
    seen.current = [...seen.current, result.item.id]
    marked.current = false
    lastScroll.current = { at: Date.now(), fraction: 0 }
    setAtEnd(false)
    setDetail(result)
    nativeAlarm?.saveProgress(awakeRef.current.activeMs, result.item.id)
  }, [])
  const load = (fresh: boolean) => fetchNote(fresh).then(show)
  useEffect(() => {
    let off = false
    void fetchNote(false).then((r) => { if (!off) show(r) })
    return () => { off = true }
  }, [fetchNote, show])

  // the clock: credit active time, open checks, notice dozing off
  useEffect(() => {
    const t = setInterval(() => {
      const prev = awakeRef.current
      if (pausedRef.current && !prev.asleep) {
        setAwake(pauseAwake(prev, Date.now()))
        return
      }
      const next = tick(prev, Date.now(), AppState.currentState === 'active')
      if (next.checkInShownAt !== null && prev.checkInShownAt === null) haptic.soft()
      if (next.asleep && !prev.asleep) {
        // dozed off: the next ring is set for the recheck delay from now, and the screen may sleep
        nativeAlarm?.keepAlive(recheckMs)
        nativeAlarm?.saveProgress(next.activeMs, detailId.current)
        setReringAt(new Date(Date.now() + recheckMs))
        void Promise.resolve(deactivateKeepAwake(KEEP_AWAKE_TAG)).catch(() => undefined)
      }
      setAwake(next)
    }, 1000)
    return () => clearInterval(t)
  }, [recheckMs])

  // while awake: keep the screen on, keep pushing the next ring back, save progress
  const isAwake = !awake.asleep
  useEffect(() => {
    if (!isAwake) return
    void activateKeepAwakeAsync(KEEP_AWAKE_TAG).catch(() => undefined)
    nativeAlarm?.keepAlive(recheckMs)
    const beat = setInterval(() => {
      nativeAlarm?.keepAlive(recheckMs)
      nativeAlarm?.saveProgress(awakeRef.current.activeMs, detailId.current)
    }, HEARTBEAT_MS)
    return () => clearInterval(beat)
  }, [isAwake, recheckMs])
  useEffect(() => () => { void Promise.resolve(deactivateKeepAwake(KEEP_AWAKE_TAG)).catch(() => undefined) }, [])

  // the target reached: done
  useEffect(() => {
    if (awake.activeMs < targetMs || finishedRef.current) return
    finishedRef.current = true
    onFinish()
  }, [awake.activeMs, targetMs, onFinish])

  const poke = () => setAwake((s) => interact(s, Date.now()))
  const onProgress = (fraction: number) => {
    const now = Date.now()
    if (scrollCounts(lastScroll.current.fraction, fraction, now - lastScroll.current.at)) poke()
    lastScroll.current = { at: now, fraction }
    if (fraction >= END && detail && !marked.current) {
      marked.current = true
      setAtEnd(true)
      void markShortRead(db, detail.item.id).then(onRead).catch(() => undefined)
    }
  }

  const progress = Math.min(1, awake.activeMs / targetMs)
  return (
    <View style={{ flex: 1, backgroundColor: c.bg }}>
      <View style={{ paddingTop: insets.top + space.sm, paddingHorizontal: space.lg, paddingBottom: space.md, gap: space.sm, backgroundColor: c.card, borderBottomWidth: 1, borderColor: c.border }}>
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
          <Ionicons name="alarm-outline" size={20} color={c.primary} />
          <View style={{ flex: 1 }}>
            <Text style={{ color: c.text, fontWeight: '800' }} numberOfLines={1}>{detail?.item.name ?? 'Finding something light…'}</Text>
            {detail ? <Text style={{ color: c.muted, fontSize: 12 }} numberOfLines={1}>{detail.planName}</Text> : null}
          </View>
          <Text style={{ color: c.text, fontWeight: '800', fontVariant: ['tabular-nums'] }} accessibilityLabel={`${formatClock(awake.activeMs)} of ${formatClock(targetMs)} read`}>
            {formatClock(awake.activeMs)} / {formatClock(targetMs)}
          </Text>
        </View>
        <View style={{ height: 6, borderRadius: 3, backgroundColor: c.track, overflow: 'hidden' }}>
          <View style={{ width: `${progress * 100}%`, height: 6, backgroundColor: c.primary }} />
        </View>
        <Text style={{ color: c.muted, fontSize: 12 }}>
          Only active reading counts: scroll as you read and answer the “Still awake?” checks.
        </Text>
      </View>

      {loadError ? (
        <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center', padding: space.xl, gap: space.md }}>
          <Ionicons name="document-outline" size={40} color={c.muted} />
          <Text style={{ color: c.text, textAlign: 'center' }}>{loadError}</Text>
          <Pressable onPress={() => { setLoadError(null); void load(true) }} accessibilityRole="button" style={{ minHeight: 44, justifyContent: 'center' }}>
            <Text style={{ color: c.primary, fontWeight: '800' }}>Try again</Text>
          </Pressable>
        </View>
      ) : detail ? (
        <View style={{ flex: 1 }}>
          <NoteView key={detail.item.id} content={detail.note.content ?? ''} format={detail.note.format ?? 'MARKDOWN'} names={detail.planNames} mode="page"
            onProgress={onProgress} onTap={poke} />
        </View>
      ) : (
        <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center' }}><ActivityIndicator color={c.primary} /></View>
      )}

      <View style={{ flexDirection: 'row', gap: space.sm, paddingHorizontal: space.lg, paddingTop: space.sm, paddingBottom: insets.bottom + space.xl + space.md, backgroundColor: c.card, borderTopWidth: 1, borderColor: c.border }}>
        <Pressable onPress={() => { poke(); void load(true) }} accessibilityRole="button"
          style={{ flex: 1, minHeight: 44, borderRadius: radius.pill, alignItems: 'center', justifyContent: 'center', flexDirection: 'row', gap: 6, backgroundColor: atEnd ? c.primary : c.chipOn }}>
          <Ionicons name={atEnd ? 'arrow-forward' : 'shuffle'} size={18} color={atEnd ? c.primaryText : c.text} />
          <Text style={{ color: atEnd ? c.primaryText : c.text, fontWeight: '700' }}>{atEnd ? 'Next note' : 'Something else'}</Text>
        </Pressable>
      </View>

      {/* "Still awake?" */}
      {awake.checkInShownAt !== null && !awake.asleep ? (
        <Modal transparent animationType="fade" visible onRequestClose={() => undefined}>
          <View style={{ flex: 1, backgroundColor: '#000000aa', alignItems: 'center', justifyContent: 'center', padding: space.xl }}>
            <View style={{ backgroundColor: c.card, borderRadius: radius.card, padding: space.xl, gap: space.lg, alignItems: 'center', width: '100%' }}>
              <Text style={{ ...type.title, color: c.text }}>Still awake?</Text>
              <CheckInCountdown shownAt={awake.checkInShownAt} />
              <Pressable onPress={() => { haptic.tap(); setAwake((s) => answerCheckIn(s, Date.now())) }} accessibilityRole="button" accessibilityLabel="Yes, I am awake"
                style={{ minHeight: 64, alignSelf: 'stretch', borderRadius: radius.pill, backgroundColor: c.primary, alignItems: 'center', justifyContent: 'center', flexDirection: 'row', gap: space.sm }}>
                <Ionicons name="checkmark" size={26} color={c.primaryText} />
                <Text style={{ color: c.primaryText, fontSize: 18, fontWeight: '800' }}>I’m awake</Text>
              </Pressable>
            </View>
          </View>
        </Modal>
      ) : null}

      {/* dozed off: dim, and say when it rings again */}
      {awake.asleep ? (
        <Modal transparent animationType="fade" visible onRequestClose={() => undefined}>
          <Pressable onPress={() => { haptic.tap(); setAwake((s) => answerCheckIn(interact(s, Date.now()), Date.now())) }} accessibilityRole="button"
            accessibilityLabel="I am awake, keep reading"
            style={{ flex: 1, backgroundColor: '#000000ee', alignItems: 'center', justifyContent: 'center', padding: space.xl, gap: space.lg }}>
            <Ionicons name="moon-outline" size={44} color="#ffffffaa" />
            <Text style={{ color: '#fff', fontSize: 20, fontWeight: '700', textAlign: 'center' }}>
              {awake.asleep === 'left-app' ? 'You left the reading' : 'Looks like you dozed off'}
            </Text>
            <Text style={{ color: '#ffffffaa', textAlign: 'center', lineHeight: 21 }}>
              The timer is paused at {formatClock(awake.activeMs)}. {reringAt ? `The alarm rings again at about ${clockText(reringAt)}.` : ''}{'\n'}Tap anywhere to keep reading.
            </Text>
          </Pressable>
        </Modal>
      ) : null}
    </View>
  )
}

function CheckInCountdown({ shownAt }: { shownAt: number }) {
  const c = useColors()
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    const t = setInterval(() => setNow(Date.now()), 250)
    return () => clearInterval(t)
  }, [])
  const left = Math.max(0, AWAKE.checkInWindowMs - (now - shownAt))
  return <Text style={{ color: c.muted }}>Answer within {Math.ceil(left / 1000)} s or the timer pauses.</Text>
}

function Finished({ outcome, onClose }: { outcome: 'done' | 'skipped'; onClose: () => void }) {
  const c = useColors()
  return (
    <View style={{ flex: 1, backgroundColor: c.bg, alignItems: 'center', justifyContent: 'center', padding: space.xl, gap: space.lg }}>
      <Ionicons name={outcome === 'done' ? 'sunny' : 'close-circle-outline'} size={64} color={outcome === 'done' ? c.primary : c.muted} />
      <Text style={{ ...type.display, color: c.text, textAlign: 'center' }}>{outcome === 'done' ? 'You’re up ✓' : 'Alarm skipped'}</Text>
      <Text style={{ color: c.muted, textAlign: 'center', lineHeight: 21 }}>
        {outcome === 'done' ? 'Morning reading done. The alarm is off until next time.' : 'The alarm is off for today. This morning is recorded as skipped.'}
      </Text>
      <Pressable onPress={onClose} accessibilityRole="button"
        style={{ minHeight: 52, paddingHorizontal: space.xl, borderRadius: radius.pill, backgroundColor: c.primary, alignItems: 'center', justifyContent: 'center' }}>
        <Text style={{ color: c.primaryText, fontWeight: '800', fontSize: 16 }}>Continue to Tomo</Text>
      </Pressable>
    </View>
  )
}

/** Leaving without reading: hold a button for 10 seconds, then type a sentence. */
function EmergencyExit({ onCancel, onConfirm }: { onCancel: () => void; onConfirm: () => void }) {
  const c = useColors()
  const [phrase] = useState(() => emergencyPhrase())
  const [heldMs, setHeldMs] = useState(0)
  const [unlocked, setUnlocked] = useState(false)
  const [typed, setTyped] = useState('')
  const hold = useRef<ReturnType<typeof setInterval> | null>(null)
  const stopHold = () => {
    if (hold.current) clearInterval(hold.current)
    hold.current = null
    setHeldMs((ms) => (ms >= EMERGENCY_HOLD_MS ? ms : 0))
  }
  useEffect(() => () => { if (hold.current) clearInterval(hold.current) }, [])
  const startHold = () => {
    const started = Date.now()
    hold.current = setInterval(() => {
      const ms = Date.now() - started
      setHeldMs(ms)
      if (ms >= EMERGENCY_HOLD_MS) {
        if (hold.current) clearInterval(hold.current)
        hold.current = null
        haptic.success()
        setUnlocked(true)
      }
    }, 100)
  }
  return (
    <Modal transparent animationType="fade" visible onRequestClose={onCancel}>
      <View style={{ flex: 1, backgroundColor: '#000000cc', justifyContent: 'center', padding: space.xl }}>
        <View style={{ backgroundColor: c.card, borderRadius: radius.card, padding: space.lg, gap: space.md }}>
          <Text style={{ color: c.text, fontSize: 18, fontWeight: '800' }}>Emergency exit</Text>
          <Text style={{ color: c.muted, lineHeight: 20 }}>
            For when you really can’t read now. The alarm stops for today and this morning is recorded as skipped.
          </Text>
          {!unlocked ? (
            <Pressable onPressIn={startHold} onPressOut={stopHold} accessibilityRole="button" accessibilityLabel="Hold for 10 seconds"
              style={{ minHeight: 56, borderRadius: radius.md, backgroundColor: c.track, overflow: 'hidden', justifyContent: 'center' }}>
              <View style={{ position: 'absolute', left: 0, top: 0, bottom: 0, width: `${Math.min(1, heldMs / EMERGENCY_HOLD_MS) * 100}%`, backgroundColor: c.danger }} />
              <Text style={{ color: c.text, fontWeight: '700', textAlign: 'center' }}>
                {heldMs > 0 ? `Keep holding… ${Math.ceil((EMERGENCY_HOLD_MS - heldMs) / 1000)} s` : 'Hold for 10 seconds'}
              </Text>
            </Pressable>
          ) : (
            <>
              <Text style={{ color: c.text }}>Type: <Text style={{ fontWeight: '800' }}>{phrase}</Text></Text>
              <TextInput value={typed} onChangeText={setTyped} autoCorrect={false} autoCapitalize="none" contextMenuHidden
                accessibilityLabel="Type the sentence shown"
                style={{ color: c.text, backgroundColor: c.bg, borderWidth: 1, borderColor: c.border, borderRadius: radius.md, padding: space.md }} />
              <Pressable onPress={onConfirm} disabled={!phraseMatches(typed, phrase)} accessibilityRole="button"
                style={{ minHeight: 48, borderRadius: radius.pill, alignItems: 'center', justifyContent: 'center', backgroundColor: c.danger, opacity: phraseMatches(typed, phrase) ? 1 : 0.4 }}>
                <Text style={{ color: '#fff', fontWeight: '800' }}>Stop the alarm for today</Text>
              </Pressable>
            </>
          )}
          <Pressable onPress={onCancel} accessibilityRole="button" style={{ minHeight: 44, justifyContent: 'center', alignItems: 'center' }}>
            <Text style={{ color: c.primary, fontWeight: '800' }}>Back to reading</Text>
          </Pressable>
        </View>
      </View>
    </Modal>
  )
}
