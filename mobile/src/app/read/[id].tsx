import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { Alert, AppState, Modal, Pressable, StatusBar, Text, View, useColorScheme } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, useLocalSearchParams } from 'expo-router'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { useDb } from '@/db/DbProvider'
import { getItemDetail } from '@/data/itemDetail'
import { RuleError, setCompletion } from '@/data/items'
import { resolveLink } from '@/data/notes'
import { peekItem, readingNav, rememberReading, saveReadingProgress, type Peek } from '@/data/reading'
import { readingWpm, recordReading } from '@/data/readingSpeed'
import { isShortReadRead, markShortRead } from '@/data/shortRead'
import { estimateReadingTime } from '@/domain/shortRead'
import { speechText } from '@/domain/speechText'
import { haptic } from '@/platform/haptics'
import { handingOver, setHandingOver, speak, stopSpeaking, useListening } from '@/platform/speech'
import { NoteView } from '@/note/NoteView'
import { LINE_HEIGHTS, SPEECH_RATES, TEXT_SCALES, usePrefs, type Accent, type ReadingFont, type ReadingTheme } from '@/state/prefs'
import { useDataVersion } from '@/state/stores'
import { useQuery } from '@/state/useQuery'
import { EmptyState, ErrorText, Loading } from '@/ui/components'
import { colorsFor, radius, space, SERIF, SERIF_TEXT } from '@/ui/theme'

type Theme = Exclude<ReadingTheme, 'auto'>
interface Chrome { bg: string; fg: string; muted: string; bar: string; line: string; panel: string }

/** Colours of the reader's controls on each reading background; the progress bar follows the accent. */
function chromeFor(accent: Accent): Record<Theme, Chrome> {
  return {
    paper: { bg: '#ffffff', fg: '#1c1a17', muted: '#6b645a', bar: colorsFor(false, accent).primary, line: '#0000000f', panel: '#f7f5f0' },
    sepia: { bg: '#f6ecd9', fg: '#433422', muted: '#7a6650', bar: '#9c6a22', line: '#4334221a', panel: '#efe2c9' },
    night: { bg: '#15181b', fg: '#e6e9eb', muted: '#9ba4aa', bar: colorsFor(true, accent).primary, line: '#ffffff14', panel: '#1f2327' },
  }
}

/** The point where a note counts as read to the end. */
const END = 0.97
/** Once finished, scrolling back above this brings the normal bar back. */
const LEAVE_END = 0.9

function IconButton({ name, label, onPress, disabled, color }: {
  name: keyof typeof Ionicons.glyphMap
  label: string
  onPress: () => void
  disabled?: boolean
  color: string
}) {
  return (
    <Pressable onPress={onPress} disabled={disabled} hitSlop={8} accessibilityRole="button" accessibilityLabel={label}
      style={{ width: 44, height: 44, borderRadius: 22, alignItems: 'center', justifyContent: 'center', opacity: disabled ? 0.3 : 1 }}>
      <Ionicons name={name} size={22} color={color} />
    </Pressable>
  )
}

/**
 * Reading mode: a topic's note on a full, distraction-free page. Tap the page to show or hide the
 * controls; "Aa" sets type and background; reaching the end marks the note read and offers the next.
 */
export default function ReaderScreen() {
  const { id } = useLocalSearchParams<{ id: string }>()
  const itemId = Number(id)
  const db = useDb()
  const scheme = useColorScheme()
  const insets = useSafeAreaInsets()
  const bump = useDataVersion((s) => s.bump)
  const prefs = usePrefs()
  const [read, setRead] = useState({ itemId, fraction: 0, finished: false })
  const progress = read.itemId === itemId ? read.fraction : 0
  const [chrome, setChrome] = useState(true)
  const [panel, setPanel] = useState(false)
  // taps update these at once; the database write follows (no reload of the page or the note)
  const [overrides, setOverrides] = useState<{ itemId: number; completed?: boolean; read?: boolean }>({ itemId })
  const local = overrides.itemId === itemId ? overrides : { itemId }
  const patch = (change: { completed?: boolean; read?: boolean }) =>
    setOverrides((o) => ({ ...(o.itemId === itemId ? o : { itemId }), ...change }))
  // not live: this screen's own taps are applied optimistically, so a write needn't reload it
  const { data, error } = useQuery(async (d) => ({
    detail: await getItemDetail(d, itemId),
    shortReadRead: await isShortReadRead(d, itemId),
    wpm: await readingWpm(d),
  }), `read:${itemId}`, { live: false })
  // the neighbours need the whole plan tree, so they load after the note is on screen
  const { data: nav } = useQuery((d) => readingNav(d, itemId), `read-nav:${itemId}`, { live: false })

  const content = data?.detail?.note.content ?? null
  const format = data?.detail?.note.format ?? null
  const wpm = data?.wpm
  const estimate = useMemo(() => (content && format ? estimateReadingTime(content, format, wpm) : { minutes: 0, wordCount: 0 }), [content, format, wpm])
  const minutes = estimate.minutes
  const [peek, setPeek] = useState<Peek | null>(null)

  // time actually spent on this note (paused while the app is in the background), to learn your speed
  const marking = useRef(false)
  const session = useRef({ itemId, activeMs: 0, since: null as number | null, recorded: false })
  useEffect(() => {
    session.current = { itemId, activeMs: 0, since: Date.now(), recorded: false }
    marking.current = false
    const sub = AppState.addEventListener('change', (state) => {
      const s = session.current
      if (state === 'active') s.since ??= Date.now()
      else if (s.since !== null) {
        s.activeMs += Date.now() - s.since
        s.since = null
      }
    })
    return () => sub.remove()
  }, [itemId])
  const recordSpeed = () => {
    const s = session.current
    if (s.recorded || s.itemId !== itemId || estimate.wordCount === 0) return
    s.recorded = true
    const ms = s.activeMs + (s.since !== null ? Date.now() - s.since : 0)
    void recordReading(db, estimate.wordCount, ms / 1000)
  }

  useEffect(() => {
    // "Continue reading" on Home follows the last opened note
    void rememberReading(db, itemId).then(() => useDataVersion.getState().bump())
  }, [db, itemId])

  const isRead = local.read ?? data?.shortReadRead ?? false
  // latched: pulling the page past its end makes the scroll position jitter around END, which must not flip the bar back and forth
  const atEnd = !!content && read.itemId === itemId && read.finished

  const markAsRead = async () => {
    if (marking.current) return
    marking.current = true
    patch({ read: true })
    haptic.success()
    try {
      await markShortRead(db, itemId)
      bump()
    } catch (e) {
      marking.current = false
      patch({ read: false })
      Alert.alert('Can’t mark as read', e instanceof Error ? e.message : String(e))
    }
  }


  // remember how far you got, a moment after you stop scrolling
  const saveTimer = useRef<ReturnType<typeof setTimeout> | null>(null)
  useEffect(() => () => {
    if (saveTimer.current) clearTimeout(saveTimer.current)
  }, [])
  const onProgress = (fraction: number) => {
    setRead((r) => {
      const was = r.itemId === itemId && r.finished
      const finished = was ? fraction >= LEAVE_END : fraction >= END
      return r.itemId === itemId && r.fraction === fraction && r.finished === finished ? r : { itemId, fraction, finished }
    })
    // reaching the end of a note marks it read
    if (fraction >= END && content) {
      if (!isRead) void markAsRead()
      recordSpeed()
    }
    if (saveTimer.current) clearTimeout(saveTimer.current)
    saveTimer.current = setTimeout(() => void saveReadingProgress(db, itemId, fraction), 1200)
  }

  // read aloud: from the top of this note to its end, then on into the next note (see platform/speech)
  const listening = useListening((s) => s.listening)
  const rateRef = useRef(prefs.speechRate)
  rateRef.current = prefs.speechRate
  const navRef = useRef(nav)
  navRef.current = nav
  const markRef = useRef(markAsRead)
  markRef.current = markAsRead
  const title = data?.detail?.item.name ?? ''
  useEffect(() => {
    if (!listening || !content || !format) return
    setHandingOver(false)
    const text = speechText(content, format)
    speak(`${title}.
${text}`, () => rateRef.current, () => {
      void markRef.current()
      const next = navRef.current?.nextId ?? null
      if (next === null) { stopSpeaking(); return }
      setHandingOver(true)
      router.replace({ pathname: '/read/[id]', params: { id: String(next) } })
    })
  }, [listening, content, format, title, itemId])
  useEffect(() => () => {
    if (handingOver) { stopSpeaking(true); setHandingOver(false) } else stopSpeaking()
  }, [])
  const toggleListen = () => {
    if (listening) stopSpeaking()
    else useListening.getState().set(true)
  }

  const toggleChrome = useCallback(() => setChrome((v) => !v), [])

  if (!data) return error ? <ErrorText message={error} /> : <Loading />
  const { detail } = data
  if (!detail) return <EmptyState title="This topic is gone" />

  const theme: Theme = prefs.readingTheme === 'auto' ? (scheme === 'dark' ? 'night' : 'paper') : prefs.readingTheme
  const ui = chromeFor(prefs.accent)[theme]
  const item = { ...detail.item, completed: local.completed ?? detail.item.completed }
  const minutesLeft = Math.max(1, Math.round(minutes * (1 - progress)))

  const go = (target: number | null) => {
    if (target !== null) {
      if (listening) setHandingOver(true)
      router.replace({ pathname: '/read/[id]', params: { id: String(target) } })
    }
  }
  const openWiki = async (target: string) => {
    const found = await resolveLink(db, item.planId, target)
    const preview = found ? await peekItem(db, found) : null
    if (preview) {
      haptic.tap()
      setPeek(preview)
    } else Alert.alert('No such topic', `There’s no item named “${target}” in this plan.`)
  }
  const markDone = async () => {
    const was = item.completed
    patch({ completed: !was })
    if (!was) haptic.success()
    try {
      await setCompletion(db, item.id, !was)
      bump()
    } catch (e) {
      patch({ completed: was })
      Alert.alert('Can’t tick this', e instanceof RuleError ? e.message : String(e))
    }
  }

  return (
    <View style={{ flex: 1, backgroundColor: ui.bg }}>
      <StatusBar barStyle={theme === 'night' ? 'light-content' : 'dark-content'} hidden={!chrome} />

      {/* The page fills the screen and never changes size: the bars below float over it. Resizing the
          WebView when a bar appeared or changed made the scroll fraction jump, which flipped the bars
          again (the flicker). The page keeps padding top and bottom so no text hides behind a bar. */}
      <View style={{ flex: 1 }}>
        {content && format ? (
          <NoteView content={content} format={format} names={detail.planNames} mode="page"
            onWikiLink={openWiki} onProgress={onProgress} onTap={toggleChrome} />
        ) : (
          <EmptyState title="No notes for this topic yet" message="Write one from the topic screen; it appears here as a full page." />
        )}
      </View>

      {/* top: progress line, and the title bar while the controls are shown */}
      <View pointerEvents="box-none" style={{ position: 'absolute', top: 0, left: 0, right: 0, backgroundColor: chrome ? ui.bg : 'transparent' }}>
        <View style={{ height: 3, marginTop: chrome ? insets.top : 0 }}>
          <View style={{ height: 3, width: `${Math.round(progress * 100)}%`, backgroundColor: ui.bar, borderRadius: 2 }} />
        </View>
        {chrome ? (
          <View style={{ flexDirection: 'row', alignItems: 'center', paddingHorizontal: space.xs, gap: space.xs }}>
            <IconButton color={ui.fg} name="chevron-back" label="Back" onPress={() => router.back()} />
            <View style={{ flex: 1 }}>
              <Text style={{ color: ui.muted, fontSize: 11 }} numberOfLines={1}>
                {[detail.planName, ...detail.path].join(' › ')}
              </Text>
              <Text style={{ color: ui.fg, fontSize: 15, fontFamily: SERIF }} numberOfLines={1}>{item.name}</Text>
            </View>
            {content ? (
              <IconButton color={listening ? ui.bar : ui.fg} name={listening ? 'volume-high' : 'headset-outline'}
                label={listening ? 'Stop reading aloud' : 'Read aloud'} onPress={toggleListen} />
            ) : null}
            <Pressable onPress={() => setPanel(true)} hitSlop={8} accessibilityRole="button" accessibilityLabel="Text and page settings"
              style={{ height: 36, paddingHorizontal: 12, borderRadius: 18, borderWidth: 1, borderColor: ui.line, alignItems: 'center', justifyContent: 'center', marginRight: space.sm }}>
              <Text style={{ color: ui.fg, fontFamily: SERIF, fontSize: 16 }}>Aa</Text>
            </Pressable>
          </View>
        ) : null}
      </View>

      {/* bottom: the finish card at the end of the note, otherwise the controls */}
      <View pointerEvents="box-none" style={{ position: 'absolute', bottom: 0, left: 0, right: 0 }}>
        {atEnd ? (
          <FinishedCard
            ui={ui}
            bottom={insets.bottom}
            minutes={minutes}
            checkable={detail.checkable}
            completed={item.completed}
            onDone={() => void markDone()}
            nextId={nav?.nextId ?? null}
            onNext={() => go(nav?.nextId ?? null)}
          />
        ) : chrome ? (
          <View style={{
            flexDirection: 'row', alignItems: 'center', gap: space.sm, paddingHorizontal: space.sm, paddingTop: space.xs,
            paddingBottom: insets.bottom + space.xs, borderTopWidth: 1, borderTopColor: ui.line, backgroundColor: ui.bg,
          }}>
            <IconButton color={ui.fg} name="chevron-back-circle-outline" label="Previous note" onPress={() => go(nav?.prevId ?? null)} disabled={!nav?.prevId} />
            <View style={{ flex: 1, alignItems: 'center' }}>
              {content ? (
                <Text style={{ color: ui.fg, fontSize: 13, fontWeight: '700' }}>
                  {progress > 0.01 ? `${minutesLeft} min left` : `${minutes} min read`}
                </Text>
              ) : null}
              <Text style={{ color: ui.muted, fontSize: 11 }}>
                {nav && nav.index > 0 ? `Note ${nav.index} of ${nav.count}` : ' '}
                {isRead ? ' · read' : ''}
              </Text>
            </View>
            {content ? (
              <IconButton color={isRead ? ui.bar : ui.fg} name={isRead ? 'bookmark' : 'bookmark-outline'}
                label={isRead ? 'Note marked as read' : 'Mark note as read'} onPress={() => void markAsRead()} disabled={isRead} />
            ) : null}
            {detail.checkable ? (
              <IconButton color={item.completed ? ui.bar : ui.fg} name={item.completed ? 'checkmark-circle' : 'checkmark-circle-outline'}
                label={item.completed ? 'Done, tap to undo' : 'Mark as done'} onPress={() => void markDone()} />
            ) : null}
            <IconButton color={ui.fg} name="chevron-forward-circle-outline" label="Next note" onPress={() => go(nav?.nextId ?? null)} disabled={!nav?.nextId} />
          </View>
        ) : null}
      </View>

      <PeekSheet peek={peek} ui={ui} bottom={insets.bottom} onClose={() => setPeek(null)} />
      <ReadingPanel visible={panel} onClose={() => setPanel(false)} ui={ui} theme={theme} bottom={insets.bottom} />
    </View>
  )
}

/** The end of a note: a quiet moment of done, then where to go next. */
function FinishedCard({ ui, bottom, minutes, checkable, completed, onDone, nextId, onNext }: {
  ui: Chrome
  bottom: number
  minutes: number
  checkable: boolean
  completed: boolean
  onDone: () => void
  nextId: number | null
  onNext: () => void
}) {
  return (
    <View style={{ paddingHorizontal: space.lg, paddingTop: space.lg, paddingBottom: bottom + space.md, gap: space.md, backgroundColor: ui.panel, borderTopLeftRadius: 24, borderTopRightRadius: 24 }}>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
        <View style={{ width: 44, height: 44, borderRadius: 22, backgroundColor: ui.bar, alignItems: 'center', justifyContent: 'center' }}>
          <Ionicons name="checkmark" size={24} color={ui.bg} />
        </View>
        <View style={{ flex: 1 }}>
          <Text style={{ color: ui.fg, fontFamily: SERIF, fontSize: 20 }}>You finished this note</Text>
          <Text style={{ color: ui.muted, fontSize: 12 }}>About {minutes} min · marked as read</Text>
        </View>
      </View>
      <View style={{ flexDirection: 'row', gap: space.sm }}>
        {checkable ? (
          <Pressable onPress={onDone} accessibilityRole="checkbox" accessibilityState={{ checked: completed }}
            style={{
              flex: 1, minHeight: 48, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 6,
              borderRadius: radius.pill, borderWidth: 1.5, borderColor: ui.bar, backgroundColor: 'transparent',
            }}>
            <Ionicons name={completed ? 'checkmark-circle' : 'checkmark-done-outline'} size={18} color={ui.bar} />
            <Text style={{ color: ui.bar, fontWeight: '800' }}>{completed ? 'Topic done' : 'Mark topic done'}</Text>
          </Pressable>
        ) : null}
        <Pressable onPress={nextId ? onNext : () => router.back()} accessibilityRole="button"
          style={{
            flex: 1, minHeight: 48, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 6,
            borderRadius: radius.pill, backgroundColor: ui.bar,
          }}>
          <Text style={{ color: ui.bg, fontWeight: '800' }}>{nextId ? 'Next note' : 'Back'}</Text>
          <Ionicons name={nextId ? 'arrow-forward' : 'arrow-undo'} size={18} color={ui.bg} />
        </Pressable>
      </View>
    </View>
  )
}

/**
 * A [[link]] previewed in place: where it lives, how long it is and how it starts, so you can
 * glance at a concept without losing your page.
 */
function PeekSheet({ peek, ui, bottom, onClose }: { peek: Peek | null; ui: Chrome; bottom: number; onClose: () => void }) {
  const open = () => {
    if (!peek) return
    onClose()
    if (peek.excerpt !== null) router.push({ pathname: '/read/[id]', params: { id: String(peek.id) } })
    else router.push({ pathname: '/item/[id]', params: { id: String(peek.id) } })
  }
  return (
    <Modal visible={peek !== null} transparent animationType="slide" onRequestClose={onClose} statusBarTranslucent>
      <Pressable style={{ flex: 1, backgroundColor: '#00000040' }} onPress={onClose} accessibilityLabel="Close preview" />
      {peek ? (
        <View style={{ backgroundColor: ui.panel, borderTopLeftRadius: 24, borderTopRightRadius: 24, padding: space.lg, paddingBottom: bottom + space.lg, gap: space.md }}>
          <View style={{ alignSelf: 'center', width: 40, height: 4, borderRadius: 2, backgroundColor: ui.line }} />
          <Text style={{ color: ui.muted, fontSize: 11, fontWeight: '800', letterSpacing: 1.1 }} numberOfLines={1}>
            {[peek.planName, ...peek.path].join(' › ').toUpperCase()}
          </Text>
          <Text style={{ color: ui.fg, fontFamily: SERIF, fontSize: 24, lineHeight: 30 }}>{peek.name}</Text>
          <View style={{ flexDirection: 'row', gap: space.md }}>
            {peek.excerpt !== null ? (
              <View style={{ flexDirection: 'row', alignItems: 'center', gap: 4 }}>
                <Ionicons name="time-outline" size={14} color={ui.muted} />
                <Text style={{ color: ui.muted, fontSize: 12 }}>{peek.minutes} min read</Text>
              </View>
            ) : null}
            {peek.completed ? (
              <View style={{ flexDirection: 'row', alignItems: 'center', gap: 4 }}>
                <Ionicons name="checkmark-circle" size={14} color={ui.bar} />
                <Text style={{ color: ui.bar, fontSize: 12, fontWeight: '700' }}>Done</Text>
              </View>
            ) : null}
          </View>
          <Text style={{ color: ui.fg, fontFamily: SERIF_TEXT, fontSize: 16, lineHeight: 25 }} numberOfLines={8}>
            {peek.excerpt ?? 'This topic has no note yet.'}
          </Text>
          <View style={{ flexDirection: 'row', gap: space.sm, marginTop: space.xs }}>
            <Pressable onPress={onClose} accessibilityRole="button"
              style={{ flex: 1, minHeight: 48, alignItems: 'center', justifyContent: 'center', borderRadius: radius.pill, borderWidth: 1.5, borderColor: ui.line }}>
              <Text style={{ color: ui.fg, fontWeight: '700' }}>Keep reading</Text>
            </Pressable>
            <Pressable onPress={open} accessibilityRole="button"
              style={{ flex: 1, minHeight: 48, flexDirection: 'row', gap: 6, alignItems: 'center', justifyContent: 'center', borderRadius: radius.pill, backgroundColor: ui.bar }}>
              <Text style={{ color: ui.bg, fontWeight: '800' }}>{peek.excerpt !== null ? 'Open note' : 'Open topic'}</Text>
              <Ionicons name="arrow-forward" size={16} color={ui.bg} />
            </Pressable>
          </View>
        </View>
      ) : null}
    </Modal>
  )
}

const FONTS: { value: ReadingFont; label: string; family: string | undefined }[] = [
  { value: 'serif', label: 'Serif', family: SERIF_TEXT },
  { value: 'sans', label: 'Sans', family: undefined },
  { value: 'mono', label: 'Mono', family: 'monospace' },
]
const THEMES: { value: Theme; label: string }[] = [
  { value: 'paper', label: 'Paper' },
  { value: 'sepia', label: 'Sepia' },
  { value: 'night', label: 'Night' },
]
const SPACING = ['Compact', 'Normal', 'Airy']

function Segment({ ui, on, label, onPress, family }: { ui: Chrome; on: boolean; label: string; onPress: () => void; family?: string }) {
  return (
    <Pressable onPress={onPress} accessibilityRole="radio" accessibilityState={{ checked: on }}
      style={{ flex: 1, minHeight: 44, alignItems: 'center', justifyContent: 'center', borderRadius: radius.md, backgroundColor: on ? ui.bg : 'transparent', borderWidth: on ? 1.5 : 0, borderColor: ui.bar }}>
      <Text style={{ color: ui.fg, fontWeight: on ? '800' : '500', fontFamily: family }}>{label}</Text>
    </Pressable>
  )
}

function Label({ ui, text }: { ui: Chrome; text: string }) {
  return <Text style={{ color: ui.muted, fontSize: 11, fontWeight: '800', letterSpacing: 1.1 }}>{text}</Text>
}

/** "Aa": text size, typeface, line spacing and page colour, in one sheet. */
function ReadingPanel({ visible, onClose, ui, theme, bottom }: { visible: boolean; onClose: () => void; ui: Chrome; theme: Theme; bottom: number }) {
  const db = useDb()
  const prefs = usePrefs()
  const all = chromeFor(prefs.accent)
  const sizeIndex = Math.max(0, TEXT_SCALES.indexOf(prefs.textScale))
  const setSize = (i: number) => void prefs.set(db, 'textScale', TEXT_SCALES[Math.min(TEXT_SCALES.length - 1, Math.max(0, i))])

  return (
    <Modal visible={visible} transparent animationType="slide" onRequestClose={onClose} statusBarTranslucent>
      <Pressable style={{ flex: 1, backgroundColor: '#00000040' }} onPress={onClose} accessibilityLabel="Close settings" />
      <View style={{ backgroundColor: ui.panel, borderTopLeftRadius: 24, borderTopRightRadius: 24, padding: space.lg, paddingBottom: bottom + space.lg, gap: space.lg }}>
        <View style={{ alignSelf: 'center', width: 40, height: 4, borderRadius: 2, backgroundColor: ui.line }} />

        <View style={{ gap: space.sm }}>
          <Label ui={ui} text="TEXT SIZE" />
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
            <Pressable onPress={() => setSize(sizeIndex - 1)} accessibilityRole="button" accessibilityLabel="Smaller text"
              style={{ width: 48, height: 44, borderRadius: radius.md, alignItems: 'center', justifyContent: 'center', backgroundColor: ui.bg }}>
              <Text style={{ color: ui.fg, fontFamily: SERIF, fontSize: 14 }}>A</Text>
            </Pressable>
            <View style={{ flex: 1, flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' }}>
              {TEXT_SCALES.map((s, i) => (
                <Pressable key={s} onPress={() => setSize(i)} hitSlop={8} accessibilityRole="radio" accessibilityState={{ checked: i === sizeIndex }} accessibilityLabel={`Text size ${i + 1}`}>
                  <View style={{ width: i === sizeIndex ? 14 : 8, height: i === sizeIndex ? 14 : 8, borderRadius: 7, backgroundColor: i <= sizeIndex ? ui.bar : ui.line }} />
                </Pressable>
              ))}
            </View>
            <Pressable onPress={() => setSize(sizeIndex + 1)} accessibilityRole="button" accessibilityLabel="Larger text"
              style={{ width: 48, height: 44, borderRadius: radius.md, alignItems: 'center', justifyContent: 'center', backgroundColor: ui.bg }}>
              <Text style={{ color: ui.fg, fontFamily: SERIF, fontSize: 22 }}>A</Text>
            </Pressable>
          </View>
        </View>

        <View style={{ gap: space.sm }}>
          <Label ui={ui} text="TYPEFACE" />
          <View style={{ flexDirection: 'row', gap: space.xs }} accessibilityRole="radiogroup">
            {FONTS.map((f) => (
              <Segment ui={ui} key={f.value} on={prefs.readingFont === f.value} label={f.label} family={f.family} onPress={() => void prefs.set(db, 'readingFont', f.value)} />
            ))}
          </View>
        </View>

        <View style={{ gap: space.sm }}>
          <Label ui={ui} text="LINE SPACING" />
          <View style={{ flexDirection: 'row', gap: space.xs }} accessibilityRole="radiogroup">
            {LINE_HEIGHTS.map((h, i) => (
              <Segment ui={ui} key={h} on={prefs.lineHeight === h} label={SPACING[i] ?? String(h)} onPress={() => void prefs.set(db, 'lineHeight', h)} />
            ))}
          </View>
        </View>

        <View style={{ gap: space.sm }}>
          <Label ui={ui} text="READ ALOUD SPEED" />
          <View style={{ flexDirection: 'row', gap: space.xs }} accessibilityRole="radiogroup">
            {SPEECH_RATES.map((r) => (
              <Segment ui={ui} key={r} on={prefs.speechRate === r} label={`${r}×`} onPress={() => void prefs.set(db, 'speechRate', r)} />
            ))}
          </View>
        </View>

        <View style={{ gap: space.sm }}>
          <Label ui={ui} text="PAGE" />
          <View style={{ flexDirection: 'row', gap: space.md }} accessibilityRole="radiogroup">
            {THEMES.map((t) => {
              const on = theme === t.value
              return (
                <Pressable key={t.value} onPress={() => void prefs.set(db, 'readingTheme', t.value)} accessibilityRole="radio" accessibilityState={{ checked: on }}
                  style={{ flex: 1, alignItems: 'center', gap: 6 }}>
                  <View style={{ width: '100%', height: 52, borderRadius: radius.md, backgroundColor: all[t.value].bg, borderWidth: on ? 2 : 1, borderColor: on ? ui.bar : ui.line, alignItems: 'center', justifyContent: 'center' }}>
                    <Text style={{ color: all[t.value].fg, fontFamily: SERIF, fontSize: 18 }}>Aa</Text>
                  </View>
                  <Text style={{ color: ui.fg, fontSize: 12, fontWeight: on ? '800' : '500' }}>{t.label}</Text>
                </Pressable>
              )
            })}
          </View>
          <Pressable onPress={() => void prefs.set(db, 'readingTheme', 'auto')} accessibilityRole="checkbox" accessibilityState={{ checked: prefs.readingTheme === 'auto' }}
            style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm, paddingVertical: space.xs }}>
            <Ionicons name={prefs.readingTheme === 'auto' ? 'checkbox' : 'square-outline'} size={20} color={ui.bar} />
            <Text style={{ color: ui.fg }}>Match the phone (paper by day, night when dark)</Text>
          </Pressable>
        </View>
      </View>
    </Modal>
  )
}
