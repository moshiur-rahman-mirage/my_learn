import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { Alert, AppState, Modal, Pressable, Share, StatusBar, Text, ToastAndroid, View, useColorScheme } from 'react-native'
import * as Clipboard from 'expo-clipboard'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, useLocalSearchParams } from 'expo-router'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { useDb } from '@/db/DbProvider'
import { SAVED_PLAN_NAME } from '@/data/savedArticles'
import { getItemDetail } from '@/data/itemDetail'
import { RuleError, setCompletion } from '@/data/items'
import { addHighlight, deleteHighlight, listHighlights, updateHighlight } from '@/data/highlights'
import { addQuickCard } from '@/data/quickCards'
import { resolveLink } from '@/data/notes'
import { peekItem, readingNav, rememberReading, saveReadingProgress, type Peek } from '@/data/reading'
import { readingWpm, recordReading } from '@/data/readingSpeed'
import { isShortReadRead, markShortRead } from '@/data/shortRead'
import { highlightsMarkdown, toMarks, type HlColor, type NoteHighlight } from '@/domain/highlights'
import { estimateReadingTime } from '@/domain/shortRead'
import { speechText } from '@/domain/speechText'
import { haptic } from '@/platform/haptics'
import { handingOver, pauseSpeaking, resumeSpeaking, seekSpeaking, setHandingOver, speak, stopSpeaking, useListening } from '@/platform/speech'
import { NoteView, type NoteViewHandle, type PageSelection } from '@/note/NoteView'
import { usePrefs } from '@/state/prefs'
import { useDataVersion } from '@/state/stores'
import { useQuery } from '@/state/useQuery'
import { EmptyState, ErrorText, Loading } from '@/ui/components'
import { radius, space, SERIF, SERIF_TEXT } from '@/ui/theme'
import { IconButton, ReadingPanel, chromeFor, type Chrome, type Theme } from '@/ui/readingChrome'
import { FlashcardDialog, HighlightEditor, HighlightsList, SelectionBar } from '@/ui/highlightsUi'

/** The point where a note counts as read to the end. */
const END = 0.97
/** Once finished, scrolling back above this brings the normal bar back. */
const LEAVE_END = 0.9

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
      if (!isRead) await markShortRead(db, itemId)
      // read means done: finishing a note ticks its topic (the read log stays for streak and XP)
      const row = await db.first<{ is_completed: number }>('SELECT is_completed FROM learning_item WHERE id = ?', [itemId])
      if (row && !row.is_completed) {
        try {
          await setCompletion(db, itemId, true)
          patch({ completed: true })
        } catch (e) {
          if (!(e instanceof RuleError)) throw e // a parent topic can't be ticked: only its reading is logged
        }
      }
      bump()
    } catch (e) {
      marking.current = false
      patch({ read: false })
      Alert.alert('Can’t mark as read', e instanceof Error ? e.message : String(e))
    }
  }


  // remember how far you got, a moment after you stop scrolling
  const saveTimer = useRef<ReturnType<typeof setTimeout> | null>(null)
  const pendingSave = useRef<(() => void) | null>(null)
  // leaving within the 1.2 s pause still saves where you were (it used to be dropped)
  useEffect(() => () => {
    if (saveTimer.current) clearTimeout(saveTimer.current)
    pendingSave.current?.()
  }, [])
  const onProgress = (fraction: number) => {
    setRead((r) => {
      const was = r.itemId === itemId && r.finished
      const finished = was ? fraction >= LEAVE_END : fraction >= END
      return r.itemId === itemId && r.fraction === fraction && r.finished === finished ? r : { itemId, fraction, finished }
    })
    // reaching the end only records reading speed; the reader taps Done themselves
    if (fraction >= END && content) recordSpeed()
    if (saveTimer.current) clearTimeout(saveTimer.current)
    const save = () => {
      pendingSave.current = null
      void saveReadingProgress(db, itemId, fraction)
    }
    pendingSave.current = save
    saveTimer.current = setTimeout(save, 1200)
  }

  // read aloud: from the top of this note to its end, then on into the next note (see platform/speech)
  const listening = useListening((s) => s.listening)
  const rateRef = useRef(prefs.speechRate)
  const progressRef = useRef(0)
  // already listening when this page opened = carried over from the previous note: start at its top
  const carried = useRef(useListening.getState().listening)
  const navRef = useRef(nav)
  const markRef = useRef(markAsRead)
  useEffect(() => {
    rateRef.current = prefs.speechRate
    progressRef.current = progress
    navRef.current = nav
    markRef.current = markAsRead
  })
  const title = data?.detail?.item.name ?? ''
  useEffect(() => {
    if (!listening || !content || !format) return
    setHandingOver(false)
    const text = speechText(content, format)
    // start where the reader is in the page (not at the top), unless carried over from the last note
    const from = carried.current ? 0 : progressRef.current > 0.02 ? progressRef.current : 0
    carried.current = false
    speak(`${title}.
${text}`, () => rateRef.current, () => {
      void markRef.current()
      const next = navRef.current?.nextId ?? null
      if (next === null) { stopSpeaking(); return }
      setHandingOver(true)
      router.replace({ pathname: '/read/[id]', params: { id: String(next) } })
    }, () => ToastAndroid.show('Couldn’t read aloud. Check the text-to-speech engine in Android Settings › Accessibility › Text-to-speech.', ToastAndroid.LONG), from)
  }, [listening, content, format, title, itemId])
  useEffect(() => () => {
    if (handingOver) { stopSpeaking(true); setHandingOver(false) } else if (useListening.getState().listening) stopSpeaking() // leaving must not cut off the Saved queue's voice
  }, [])
  const toggleListen = () => {
    if (listening) stopSpeaking()
    else useListening.getState().set(true)
  }

  const toggleChrome = useCallback(() => setChrome((v) => !v), [])

  // highlights and notes on the text (kept on this phone) and flashcards made from selected text
  const noteView = useRef<NoteViewHandle>(null)
  const [hl, setHl] = useState<{ itemId: number; list: NoteHighlight[] }>({ itemId, list: [] })
  const highlights = useMemo(() => (hl.itemId === itemId ? hl.list : []), [hl, itemId])
  const marks = useMemo(() => toMarks(highlights), [highlights])
  const [selection, setSelection] = useState<PageSelection | null>(null)
  const [editing, setEditing] = useState<string | null>(null)
  const [listOpen, setListOpen] = useState(false)
  const [cardText, setCardText] = useState<string | null>(null)
  const refreshHighlights = useCallback(async () => setHl({ itemId, list: await listHighlights(db, itemId) }), [db, itemId])
  const [seenDoc, setSeenDoc] = useState({ db, itemId })
  if (seenDoc.db !== db || seenDoc.itemId !== itemId) { setSeenDoc({ db, itemId }); setSelection(null) }
  useEffect(() => {
    void listHighlights(db, itemId).then((list) => setHl({ itemId, list })).catch(() => {})
  }, [db, itemId])
  const toast = (m: string) => ToastAndroid.show(m, ToastAndroid.SHORT)
  const failure = (e: unknown) => Alert.alert('Can’t do that', e instanceof Error ? e.message : String(e))
  const endSelection = () => { setSelection(null); noteView.current?.clearSelection() }
  const highlightSelection = async (color: HlColor, thenEdit = false) => {
    if (!selection) return
    try {
      const h = await addHighlight(db, itemId, { ...selection, color })
      await refreshHighlights()
      endSelection()
      if (thenEdit) setEditing(h.id)
    } catch (e) { failure(e) }
  }
  const saveCard = async (question: string, answer: string) => {
    try {
      await addQuickCard(db, itemId, question, answer)
      setCardText(null)
      endSelection()
      toast('Flashcard added to this note')
      bump()
    } catch (e) { failure(e) }
  }
  const editingHighlight = highlights.find((h) => h.id === editing) ?? null

  if (!data) return error ? <ErrorText message={error} /> : <Loading />
  const { detail } = data
  if (!detail) return <EmptyState icon="trash-outline" title="This topic is gone" />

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
  // one "done" for both ideas: ticking it logs the reading and ticks the topic; tapping again undoes the tick
  const finish = async () => {
    if (!detail.checkable) {
      if (!isRead) await markAsRead()
      return
    }
    if (item.completed) return markDone()
    patch({ completed: true, read: true })
    haptic.success()
    try {
      if (!isRead) await markShortRead(db, itemId)
      await setCompletion(db, itemId, true)
      bump()
    } catch (e) {
      patch({ completed: false, read: isRead })
      Alert.alert('Can’t mark as done', e instanceof Error ? e.message : String(e))
    }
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
            onWikiLink={openWiki} onProgress={onProgress} onTap={toggleChrome} ref={noteView}
            highlights={marks} onSelection={setSelection} onHighlightTap={setEditing} />
        ) : (
          <EmptyState icon="document-text-outline" title="No notes for this topic yet" message="Write one from the topic screen; it appears here as a full page." />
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
                {detail.path.length ? detail.path[detail.path.length - 1] : detail.planName}
              </Text>
              <Text style={{ color: ui.fg, fontSize: 15, fontFamily: SERIF }} numberOfLines={1}>{item.name}</Text>
            </View>
            {content ? (
              <IconButton color={highlights.length ? ui.bar : ui.fg} name={highlights.length ? 'bookmarks' : 'bookmarks-outline'}
                label={`Highlights and notes${highlights.length ? `, ${highlights.length}` : ''}`} onPress={() => setListOpen(true)} />
            ) : null}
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
        {listening ? <ReadAloudBar ui={ui} bottom={insets.bottom} /> : null}
        {atEnd && !listening ? (
          <FinishedCard
            ui={ui}
            bottom={insets.bottom}
            minutes={minutes}
            checkable
            completed={detail.checkable ? item.completed : isRead}
            onDone={() => void finish()}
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
                {nav && nav.index > 0 ? (detail.planName === SAVED_PLAN_NAME ? `Article ${nav.index} of ${nav.count}` : `Note ${nav.index} of ${nav.count} in this plan`) : ' '}
              </Text>
            </View>
            {detail.checkable ? (
              <Pressable onPress={() => void finish()} accessibilityRole="button" accessibilityLabel={item.completed ? 'Read. Tap to mark as not read' : 'Mark as read'}
                style={({ pressed }) => ({
                  flexDirection: 'row', alignItems: 'center', gap: 4, height: 36, paddingHorizontal: 12, borderRadius: 18,
                  backgroundColor: item.completed ? 'transparent' : ui.bar, borderWidth: item.completed ? 1 : 0, borderColor: ui.line, opacity: pressed ? 0.8 : 1,
                })}>
                <Ionicons name={item.completed ? 'checkmark-circle' : 'checkmark'} size={16} color={item.completed ? ui.bar : ui.bg} />
                <Text style={{ color: item.completed ? ui.fg : ui.bg, fontWeight: '700', fontSize: 13 }}>{item.completed ? 'Read' : 'Mark read'}</Text>
              </Pressable>
            ) : null}
            <IconButton color={ui.fg} name="chevron-forward-circle-outline" label="Next note" onPress={() => go(nav?.nextId ?? null)} disabled={!nav?.nextId} />
          </View>
        ) : null}
      </View>

      {selection && !panel && !listOpen && !editing && cardText === null ? (
        <SelectionBar ui={ui} bottom={insets.bottom + (chrome ? 72 : space.lg)}
          onColor={(c) => void highlightSelection(c)} onNote={() => void highlightSelection('yellow', true)}
          onFlashcard={() => setCardText(selection.text)}
          onCopy={() => { void Clipboard.setStringAsync(selection.text.replace(/\s+/g, ' ').trim()).then(() => toast('Copied'), () => {}); endSelection() }} />
      ) : null}
      <HighlightsList visible={listOpen} ui={ui} bottom={insets.bottom} list={highlights} onClose={() => setListOpen(false)}
        onOpen={(h) => { setListOpen(false); setEditing(h.id) }}
        onExport={() => void Share.share({ message: highlightsMarkdown(item.name, highlights) }).catch(() => {})} />
      <HighlightEditor ui={ui} highlight={editingHighlight} onClose={() => setEditing(null)}
        onSave={(id, patch) => void updateHighlight(db, itemId, id, patch).then(() => refreshHighlights(), failure)}
        onDelete={(id) => void deleteHighlight(db, itemId, id).then(() => refreshHighlights(), failure)}
        onFlashcard={(text) => setCardText(text)} />
      <FlashcardDialog ui={ui} answer={cardText} onClose={() => setCardText(null)} onSave={(q, a) => void saveCard(q, a)} />
      <PeekSheet peek={peek} ui={ui} bottom={insets.bottom} onClose={() => setPeek(null)} />
      <ReadingPanel visible={panel} onClose={() => setPanel(false)} ui={ui} theme={theme} bottom={insets.bottom} />
    </View>
  )
}

/** Media-style controls while reading aloud: play/pause, a seekable progress bar, and stop. */
function ReadAloudBar({ ui, bottom }: { ui: Chrome; bottom: number }) {
  const { paused, index, total, starting } = useListening()
  const width = useRef(1)
  const [drag, setDrag] = useState<number | null>(null)
  const shown = drag ?? (total > 1 ? index / (total - 1) : 0)
  const at = (x: number) => Math.min(1, Math.max(0, x / width.current))
  return (
    <View style={{
      flexDirection: 'row', alignItems: 'center', gap: space.sm, paddingHorizontal: space.sm, paddingTop: space.xs,
      paddingBottom: bottom + space.xs, borderTopWidth: 1, borderTopColor: ui.line, backgroundColor: ui.panel,
    }}>
      <IconButton color={ui.bar} name={paused ? 'play-circle' : 'pause-circle'} label={paused ? 'Resume reading aloud' : 'Pause reading aloud'}
        onPress={() => (paused ? resumeSpeaking() : pauseSpeaking())} />
      <View style={{ flex: 1, height: 36, justifyContent: 'center' }}
        onLayout={(e) => { width.current = Math.max(1, e.nativeEvent.layout.width) }}
        onStartShouldSetResponder={() => true} onMoveShouldSetResponder={() => true}
        onResponderGrant={(e) => setDrag(at(e.nativeEvent.locationX))}
        onResponderMove={(e) => setDrag(at(e.nativeEvent.locationX))}
        onResponderRelease={(e) => { seekSpeaking(at(e.nativeEvent.locationX)); setDrag(null) }}
        onResponderTerminate={() => setDrag(null)}
        accessibilityRole="adjustable" accessibilityLabel="Reading aloud position"
        accessibilityValue={{ min: 0, max: 100, now: Math.round(shown * 100), text: `Part ${index + 1} of ${Math.max(1, total)}` }}
        accessibilityActions={[{ name: 'increment' }, { name: 'decrement' }]}
        onAccessibilityAction={(e) => {
          // a screen reader's swipe up / down moves one piece forward / back
          if (total < 2) return
          const step = e.nativeEvent.actionName === 'increment' ? 1 : e.nativeEvent.actionName === 'decrement' ? -1 : 0
          if (step) seekSpeaking(Math.min(total - 1, Math.max(0, index + step)) / total)
        }}>
        {starting && !paused ? (
          <Text accessibilityLiveRegion="polite" style={{ position: 'absolute', top: -2, left: 0, fontSize: 11, color: ui.fg, opacity: 0.7 }}>Preparing voice…</Text>
        ) : null}
        <View style={{ height: 4, borderRadius: 2, backgroundColor: ui.line }}>
          <View style={{ height: 4, borderRadius: 2, width: `${Math.round(shown * 100)}%`, backgroundColor: ui.bar }} />
        </View>
        <View pointerEvents="none" style={{ position: 'absolute', left: `${shown * 100}%`, marginLeft: -7, width: 14, height: 14, borderRadius: 7, backgroundColor: ui.bar }} />
      </View>
      <IconButton color={ui.fg} name="stop-circle-outline" label="Stop reading aloud" onPress={() => stopSpeaking()} />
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
          <Text style={{ color: ui.muted, fontSize: 12 }}>About {minutes} min</Text>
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
            <Text style={{ color: ui.bar, fontWeight: '800' }}>{completed ? 'Done' : 'Mark as done'}</Text>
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
