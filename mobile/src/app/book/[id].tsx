import { useCallback, useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react'
import { FlatList, Keyboard, type ScrollViewInstance, Linking, Modal, PanResponder, PixelRatio, Pressable, ScrollView, Share, StatusBar, Text, TextInput, View, useColorScheme, useWindowDimensions } from 'react-native'
import * as Battery from 'expo-battery'
import * as Clipboard from 'expo-clipboard'
import * as ScreenOrientation from 'expo-screen-orientation'
import { applyDefaultOrientation } from '@/platform/orientation'
import * as Brightness from 'expo-brightness'
import { useKeepAwake } from 'expo-keep-awake'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, useLocalSearchParams } from 'expo-router'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { useDb } from '@/db/DbProvider'
import { saveCover, updateBook, useLibrary } from '@/data/books'
import { addBookCard } from '@/data/quickCards'
import { useReadingTimer } from '@/data/readingTime'
import { speak, stopSpeaking, useListening } from '@/platform/speech'
import { formatClock, formatExport, formatLeft, defineUrl, matchChapter, newPace, recordPace, swipeBrightness, timeLeftMs, translateUrl, type Pace } from '@/domain/readingInfo'
import { HIGHLIGHT_COLORS, addHighlight, findBookmark, removeBookmark, removeHighlight, toggleBookmark } from '@/domain/bookMarks'
import { usePrefs } from '@/state/prefs'
import { BookView, type BookLoaded, type BookLocation, type BookSettings, type BookViewHandle, type SearchHit } from '@/ui/BookView'
import { EmptyState } from '@/ui/components'
import { FlashcardDialog } from '@/ui/highlightsUi'
import { ActionButton, IconButton, Label, ReadingPanel, Segment, chromeFor, type Chrome, type Theme } from '@/ui/readingChrome'
import { space, SERIF } from '@/ui/theme'

/** Current time in ms; a handler-side helper so event handlers don't read the clock directly. */
const clockMs = () => Date.now()

/**
 * Book reader: the e-book engine full screen. Tap the middle to show or hide the controls, the left
 * and right edges turn the page; "Aa" sets type, layout and page colour; the headphones read aloud.
 */
export default function BookReaderScreen() {
  const { id } = useLocalSearchParams<{ id: string }>()
  const book = useLibrary((s) => s.books.find((b) => b.id === id))
  const loadedLib = useLibrary((s) => s.loaded)
  if (!book) return loadedLib ? <EmptyState icon="trash-outline" title="This book is gone" /> : <View style={{ flex: 1 }} />
  return <Reader key={book.id} bookId={book.id} />
}

function Reader({ bookId }: { bookId: string }) {
  useReadingTimer(bookId)
  const db = useDb()
  const scheme = useColorScheme()
  const insets = useSafeAreaInsets()
  const prefs = usePrefs()
  const book = useLibrary((s) => s.books.find((b) => b.id === bookId))!
  const view = useRef<BookViewHandle>(null)
  const [chrome, setChrome] = useState(false)
  const [menu, setMenu] = useState(false)
  const [listOpen, setListOpen] = useState(false)
  const [hitIdx, setHitIdx] = useState(-1)
  const [back, setBack] = useState<{ cfi: string; label: string } | null>(null)
  const [toast, setToast] = useState<string | null>(null)
  const [noteFor, setNoteFor] = useState<{ cfi: string; text: string } | null>(null)
  const [noteText, setNoteText] = useState('')
  const [rotLocked, setRotLocked] = useState(true)
  const [now, setNow] = useState(() => new Date())
  const { height: winH } = useWindowDimensions()
  const battery = Battery.useBatteryLevel()
  const [panel, setPanel] = useState(false)
  const [tocOpen, setTocOpen] = useState(false)
  const [tab, setTab] = useState<'contents' | 'bookmarks' | 'highlights'>('contents')
  const [sel, setSel] = useState<{ cfi: string; text: string } | null>(null)
  const [cardText, setCardText] = useState<string | null>(null)
  const [bright, setBright] = useState<number | null>(null)
  const [brightTrack, setBrightTrack] = useState(1)
  const origBright = useRef<number | null>(null)
  const [info, setInfo] = useState<BookLoaded | null>(null)
  const [loc, setLoc] = useState<BookLocation | null>(null)
  const [loading, setLoading] = useState(0)
  const [error, setError] = useState<string | null>(null)
  const [trackWidth, setTrackWidth] = useState(1)
  const [searchOpen, setSearchOpen] = useState(false)
  const [query, setQuery] = useState('')
  const [hits, setHits] = useState<SearchHit[]>([])
  const [searching, setSearching] = useState(false)
  const [searched, setSearched] = useState(false)
  const searchId = useRef(0)
  const firstHit = useRef(true)
  const searchOrigin = useRef<{ cfi: string; label: string } | null>(null)
  const [pace, setPace] = useState<Pace>(newPace)
  const toastTimer = useRef<ReturnType<typeof setTimeout> | null>(null)

  const theme: Theme = prefs.readingTheme === 'auto' ? (scheme === 'dark' ? 'night' : 'paper') : prefs.readingTheme
  const ui = chromeFor(prefs.accent)[theme]
  const fontScale = PixelRatio.getFontScale()
  const settings: BookSettings = useMemo(() => ({
    bg: ui.bg, fg: ui.fg, link: ui.bar, dark: theme === 'night',
    px: 17 * prefs.textScale * fontScale, lineHeight: prefs.lineHeight, font: prefs.readingFont,
    justify: prefs.bookJustify === 'on', margin: prefs.bookMargin, crop: prefs.bookCrop, flow: prefs.bookFlow,
  }), [ui.bg, ui.fg, ui.bar, theme, prefs.textScale, fontScale, prefs.lineHeight, prefs.readingFont, prefs.bookFlow, prefs.bookJustify, prefs.bookMargin, prefs.bookCrop])

  // keep the latest book record for the debounced save and the cover check
  const bookRef = useRef(book)
  useLayoutEffect(() => { bookRef.current = book })

  const saveTimer = useRef<ReturnType<typeof setTimeout> | null>(null)
  const pendingLoc = useRef<BookLocation | null>(null)
  const flush = useCallback(() => {
    if (saveTimer.current) clearTimeout(saveTimer.current)
    saveTimer.current = null
    const l = pendingLoc.current
    pendingLoc.current = null
    if (l) void updateBook(bookId, { fraction: l.fraction, cfi: l.cfi ?? bookRef.current.cfi, openedAt: Date.now() })
  }, [bookId])
  useEffect(() => flush, [flush])

  const onRelocate = (l: BookLocation) => {
    setLoc(l)
    const t = clockMs()
    setPace((p) => recordPace(p, t, l.fraction))
    pendingLoc.current = l
    if (saveTimer.current) clearTimeout(saveTimer.current)
    saveTimer.current = setTimeout(flush, 1000)
  }

  const onLoaded = (i: BookLoaded) => {
    setInfo(i)
    const patch: { title?: string; author?: string } = {}
    if (i.title.trim() && i.title.trim() !== bookRef.current.title) patch.title = i.title.trim()
    if (i.author.trim() && i.author.trim() !== bookRef.current.author) patch.author = i.author.trim()
    if (Object.keys(patch).length) void updateBook(bookId, patch)
    if (i.cover && !bookRef.current.hasCover) void saveCover(bookId, i.cover)
  }

  // read aloud: the section on screen, then on to the next one
  const listening = useListening((s) => s.listening)
  const rateRef = useRef(prefs.speechRate)
  useLayoutEffect(() => { rateRef.current = prefs.speechRate })
  const askId = useRef(0)
  const ask = useCallback((advance: boolean) => view.current?.requestText(++askId.current, advance), [])
  const onText = (tid: number, text: string | null) => {
    if (tid !== askId.current || !useListening.getState().listening) return
    if (!text) { stopSpeaking(); return }
    speak(text, () => rateRef.current, () => {
      if (useListening.getState().listening) ask(true)
    }, () => showToast('Couldn’t read aloud. Check the text-to-speech engine in Android settings.'))
  }
  useEffect(() => {
    if (listening && info) ask(false)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [listening, !!info])
  // leaving stops this book's voice, not the Saved queue's (which may be speaking while you browse a book)
  useEffect(() => () => { if (useListening.getState().listening) stopSpeaking() }, [])
  const toggleListen = () => {
    if (listening) stopSpeaking()
    else useListening.getState().set(true)
  }

  const showToast = (t: string) => {
    setToast(t)
    if (toastTimer.current) clearTimeout(toastTimer.current)
    toastTimer.current = setTimeout(() => setToast(null), 1400)
  }
  useEffect(() => () => { if (toastTimer.current) clearTimeout(toastTimer.current) }, [])

  /** Remembers where the reader was, to offer "Back to last position" after a jump. */
  const here = () => (loc?.cfi ? { cfi: loc.cfi, label: loc.page != null ? `page ${loc.page}` : (loc.label ?? 'last position') } : null)
  const rememberPos = () => { const h = here(); if (h) setBack(h) }
  const goBack = () => {
    if (!back) return
    view.current?.goToCfi(back.cfi)
    setBack(null)
  }

  const runSearch = () => {
    const q = query.trim()
    if (q.length < 2) return
    Keyboard.dismiss()
    searchId.current += 1
    firstHit.current = true
    if (!searchOrigin.current) { searchOrigin.current = here(); if (searchOrigin.current) setBack(searchOrigin.current) }
    setHits([])
    setHitIdx(-1)
    setSearching(true)
    setSearched(true)
    view.current?.search(searchId.current, q)
  }
  const onSearch = (sid: number, found: SearchHit[], _progress: number, done: boolean) => {
    if (sid !== searchId.current) return
    if (found.length) {
      setHits((h) => [...h, ...found])
      if (firstHit.current) {
        firstHit.current = false
        setHitIdx(0)
        view.current?.goToCfi(found[0].cfi)
      }
    }
    if (done) setSearching(false)
  }
  const goHit = (i: number) => {
    if (!hits.length) return
    const k = ((i % hits.length) + hits.length) % hits.length
    setHitIdx(k)
    view.current?.goToCfi(hits[k].cfi)
  }
  // closing the bar removes the highlights; the chip to go back stays
  const closeSearch = () => {
    searchId.current += 1
    view.current?.cancelSearch()
    view.current?.clearSearch()
    Keyboard.dismiss()
    searchOrigin.current = null
    setSearching(false)
    setSearchOpen(false)
    setListOpen(false)
    setHits([])
    setHitIdx(-1)
    setSearched(false)
    setQuery('')
  }
  const openSearch = () => { setChrome(false); setMenu(false); setSearchOpen(true) }
  const openHit = (_h: SearchHit, i: number) => {
    setListOpen(false)
    goHit(i)
  }

  useKeepAwake('book-reader')

  // brightness of this app's window only; the original value comes back when leaving the book
  useEffect(() => () => {
    if (origBright.current != null) void Brightness.setBrightnessAsync(origBright.current).catch(() => {})
  }, [])
  const brightRef = useRef<number | null>(null)
  const changeBrightness = (v: number) => {
    const b = Math.min(1, Math.max(0.02, v))
    brightRef.current = b
    setBright(b)
    if (origBright.current == null) {
      origBright.current = -1
      Brightness.getBrightnessAsync().then((o) => { origBright.current = o }, () => { origBright.current = null })
    }
    void Brightness.setBrightnessAsync(b).catch(() => {})
  }

  // left-edge strip: vertical drag = brightness, a plain tap = previous page (the strip covers the page's first 24 px)
  const edgeStart = useRef(0.5)
  const edgeMoved = useRef(false)
  const winHRef = useRef(winH)
  useLayoutEffect(() => { winHRef.current = winH })
  const changeBrightnessRef = useRef((_b: number) => {})
  useLayoutEffect(() => { changeBrightnessRef.current = (b: number) => { changeBrightness(b); showToast(`Brightness ${Math.round(b * 100)}%`) } })
  // eslint-disable-next-line react-hooks/refs -- created once in the initializer; the refs are only read inside the gesture callbacks, never during render
  const [edge] = useState(() => PanResponder.create({
    onStartShouldSetPanResponder: () => true,
    onPanResponderTerminationRequest: () => false,
    onPanResponderGrant: () => {
      edgeMoved.current = false
      if (brightRef.current != null) edgeStart.current = brightRef.current
      else Brightness.getBrightnessAsync().then((v) => { if (!edgeMoved.current) edgeStart.current = v }, () => {})
    },
    onPanResponderMove: (_e, g) => {
      if (!edgeMoved.current && Math.abs(g.dy) < 8) return
      edgeMoved.current = true
      changeBrightnessRef.current(swipeBrightness(edgeStart.current, g.dy, winHRef.current))
    },
    onPanResponderRelease: (_e, g) => {
      if (!edgeMoved.current && Math.abs(g.dx) < 10 && Math.abs(g.dy) < 10) view.current?.prev()
    },
  }))

  // rotation: portrait by default (like the rest of the app); "Unlock rotation" in the menu lets it
  // follow the phone, and leaving the book puts portrait back
  useEffect(() => {
    applyDefaultOrientation()
    return () => applyDefaultOrientation()
  }, [])
  const toggleRot = async () => {
    try {
      if (rotLocked) {
        await ScreenOrientation.unlockAsync()
        setRotLocked(false)
        return
      }
      const o = await ScreenOrientation.getOrientationAsync()
      const L = ScreenOrientation.OrientationLock
      await ScreenOrientation.lockAsync(o === ScreenOrientation.Orientation.LANDSCAPE_LEFT ? L.LANDSCAPE_LEFT
        : o === ScreenOrientation.Orientation.LANDSCAPE_RIGHT ? L.LANDSCAPE_RIGHT : L.PORTRAIT_UP)
      setRotLocked(true)
    } catch { /* not supported here */ }
  }

  useEffect(() => {
    if (prefs.bookInfoLine !== 'on') return
    const first = setTimeout(() => setNow(new Date()), 0)
    const t = setInterval(() => setNow(new Date()), 30_000)
    return () => { clearTimeout(first); clearInterval(t) }
  }, [prefs.bookInfoLine])

  const isPdf = !!info?.pdf
  const bookmarks = book.bookmarks ?? []
  const highlights = book.highlights ?? []
  const marked = !!findBookmark(bookmarks, loc?.cfi)
  const toggleMark = () => {
    if (!loc?.cfi) return
    void updateBook(bookId, { bookmarks: toggleBookmark(bookRef.current.bookmarks ?? [], loc.cfi, loc.label ?? (loc.page != null ? `Page ${loc.page}` : ''), loc.fraction, Date.now()) })
  }
  const openList = (t: 'contents' | 'bookmarks' | 'highlights') => { setTab(t); setTocOpen(true) }
  const jump = (cfi: string) => { rememberPos(); setTocOpen(false); setChrome(false); view.current?.goToCfi(cfi) }
  const chapterIdx = matchChapter(info?.toc ?? [], loc?.label)
  const tocScroll = useRef<ScrollViewInstance>(null)
  const exportAll = () => {
    setMenu(false)
    void Share.share({ message: formatExport(book.title, book.author, highlights, bookmarks) }).catch(() => {})
  }

  // highlights are drawn by the page; send them whenever the list changes (not for PDF)
  const hlKey = JSON.stringify(highlights.map((h) => [h.cfi, h.color]))
  useEffect(() => {
    if (info && !info.pdf) view.current?.setHighlights(highlights.map((h) => ({ cfi: h.cfi, color: h.color })))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [info, hlKey])
  const onSelect = (cfi: string | null, text: string) => setSel(cfi && text ? { cfi, text } : null)
  const applyHighlight = (color: string) => {
    if (!sel) return
    const old = (bookRef.current.highlights ?? []).find((h) => h.cfi === sel.cfi)
    void updateBook(bookId, { highlights: addHighlight(bookRef.current.highlights ?? [], { cfi: sel.cfi, text: sel.text, color, at: clockMs(), ...(old?.note ? { note: old.note } : {}) }) })
    setSel(null)
    view.current?.clearSelection()
  }
  const saveCard = async (question: string, answer: string) => {
    try {
      await addBookCard(db, book.title || info?.title || book.fileName, question, answer)
      setCardText(null)
      setSel(null)
      view.current?.clearSelection()
      showToast('Flashcard added (plan “Quick cards”)')
    } catch (e) {
      showToast(e instanceof Error ? e.message : 'Could not add the card')
    }
  }
  const copySel = () => {
    if (!sel) return
    void Clipboard.setStringAsync(sel.text).then(() => showToast('Copied'), () => {})
    setSel(null)
    view.current?.clearSelection()
  }
  const lookup = (url: string | null) => {
    if (url && /^https:\/\//.test(url)) void Linking.openURL(url).catch(() => {})
  }
  const startNote = () => {
    if (!sel) return
    const old = (bookRef.current.highlights ?? []).find((h) => h.cfi === sel.cfi)
    setNoteFor({ cfi: sel.cfi, text: sel.text })
    setNoteText(old?.note ?? '')
  }
  const saveNote = () => {
    if (!noteFor) return
    const old = (bookRef.current.highlights ?? []).find((h) => h.cfi === noteFor.cfi)
    const note = noteText.trim()
    void updateBook(bookId, { highlights: addHighlight(bookRef.current.highlights ?? [], {
      cfi: noteFor.cfi, text: noteFor.text, color: old?.color ?? HIGHLIGHT_COLORS[0], at: old?.at ?? Date.now(), ...(note ? { note } : {}),
    }) })
    setNoteFor(null)
    setSel(null)
    view.current?.clearSelection()
  }

  const onTap = (x: number) => {
    if (x < 0.28) view.current?.prev()
    else if (x > 0.72) view.current?.next()
    else { setChrome((v) => !v); setMenu(false) }
  }

  const progress = loc?.fraction ?? book.fraction
  const pct = Math.round(progress * 100)
  const title = info?.title.trim() || book.title
  const author = info?.author.trim() || book.author
  const streaming = !info && !error
  const leftMs = timeLeftMs(pace, progress)
  const infoOn = prefs.bookInfoLine === 'on'

  return (
    <View style={{ flex: 1, backgroundColor: ui.bg }}>
      <StatusBar barStyle={theme === 'night' ? 'light-content' : 'dark-content'} />

      <View style={{ flex: 1, paddingTop: insets.top, paddingBottom: infoOn ? insets.bottom + 20 : insets.bottom }}>
        <BookView ref={view} book={book} settings={settings} onLoaded={onLoaded} onRelocate={onRelocate}
          onTap={onTap} onText={onText} onSearch={onSearch} onSelect={onSelect} onError={setError} onLoading={setLoading} />
      </View>

      {/* left edge: swipe up/down for brightness, tap for the previous page */}
      <View {...edge.panHandlers} accessible={false} style={{ position: 'absolute', left: 0, top: insets.top, bottom: insets.bottom + (infoOn ? 20 : 0), width: 24 }} />

      {streaming ? (
        <View pointerEvents="none" style={{ ...absFill, alignItems: 'center', justifyContent: 'center', gap: space.sm, backgroundColor: ui.bg }}>
          <Text style={{ color: ui.fg, fontFamily: SERIF, fontSize: 18 }} numberOfLines={2}>{title}</Text>
          <Text style={{ color: ui.muted, fontSize: 13 }}>Opening… {Math.round(loading * 100)}%</Text>
        </View>
      ) : null}
      {error ? (
        <View style={{ ...absFill, backgroundColor: ui.bg }}>
          <EmptyState icon="alert-circle-outline" title="Can’t open this book" message={error}
            action={<Pressable onPress={() => router.back()} accessibilityRole="button" style={{ padding: space.md }}><Text style={{ color: ui.bar, fontWeight: '800' }}>Back</Text></Pressable>} />
        </View>
      ) : null}

      {/* reading info line (very faint, only while the controls are hidden) */}
      {infoOn && !chrome && !error ? (
        <View pointerEvents="none" accessible={false} style={{ position: 'absolute', left: 0, right: 0, bottom: insets.bottom, height: 20, paddingHorizontal: space.lg, flexDirection: 'row', alignItems: 'center', gap: space.md, opacity: 0.55 }}>
          <Text style={{ color: ui.muted, fontSize: 10 }}>{formatClock(now)}{battery >= 0 ? ` · ${Math.round(battery * 100)}%` : ''}</Text>
          <Text style={{ color: ui.muted, fontSize: 10, flex: 1, textAlign: 'center' }} numberOfLines={1}>{loc?.label ?? ''}</Text>
          <Text style={{ color: ui.muted, fontSize: 10 }}>{loc?.page != null && loc.total ? `${loc.page}/${loc.total} · ` : ''}{pct}%{leftMs != null ? ` · ${formatLeft(leftMs)}` : ''}</Text>
        </View>
      ) : null}

      {chrome && !searchOpen ? (
        <View style={{ position: 'absolute', top: 0, left: 0, right: 0, paddingTop: insets.top, backgroundColor: ui.bg, borderBottomWidth: 1, borderBottomColor: ui.line }}>
          <View style={{ flexDirection: 'row', alignItems: 'center', paddingHorizontal: space.xs, gap: space.xs }}>
            <IconButton color={ui.fg} name="chevron-back" label="Back" onPress={() => router.back()} />
            <View style={{ flex: 1 }}>
              <Text style={{ color: ui.fg, fontSize: 15, fontFamily: SERIF }} numberOfLines={1}>{title}</Text>
              {author ? <Text style={{ color: ui.muted, fontSize: 11 }} numberOfLines={1}>{author}</Text> : null}
            </View>
            <IconButton color={ui.fg} name="ellipsis-vertical" label="More options" onPress={() => setMenu((v) => !v)} />
          </View>
        </View>
      ) : null}
      {chrome && menu && !searchOpen ? (
        <>
          <Pressable style={absFill} onPress={() => setMenu(false)} accessibilityLabel="Close menu" />
          <View accessibilityRole="menu" style={{ position: 'absolute', top: insets.top + 48, right: space.sm, minWidth: 230, borderRadius: 14, backgroundColor: ui.panel, borderWidth: 1, borderColor: ui.line, paddingVertical: 6 }}>
            <MenuItem ui={ui} icon="create-outline" label="Highlights & notes" onPress={() => { setMenu(false); openList('highlights') }} disabled={!info || isPdf} />
            <MenuItem ui={ui} icon="share-outline" label="Export highlights & notes" onPress={exportAll} disabled={!info || (!highlights.length && !bookmarks.length)} />
            <MenuItem ui={ui} icon={rotLocked ? 'lock-closed-outline' : 'lock-open-outline'} label={rotLocked ? 'Unlock rotation' : 'Lock rotation'} onPress={() => { setMenu(false); void toggleRot() }} />
          </View>
        </>
      ) : null}

      {chrome ? (
        <View style={{
          position: 'absolute', bottom: 0, left: 0, right: 0, paddingTop: space.xs,
          paddingBottom: insets.bottom + space.sm, borderTopWidth: 1, borderTopColor: ui.line, backgroundColor: ui.bg, gap: 2,
        }}>
          <View style={{ flexDirection: 'row', justifyContent: 'space-around', paddingHorizontal: space.xs }}>
            <ActionButton color={searched ? ui.bar : ui.fg} name="search" label="Search" onPress={openSearch} disabled={!info} />
            <ActionButton color={marked ? ui.bar : ui.fg} name={marked ? 'bookmark' : 'bookmark-outline'} label={marked ? 'Remove bookmark' : 'Bookmark'} caption={marked ? 'Marked' : 'Bookmark'} onPress={toggleMark} disabled={!info || !loc?.cfi} />
            <ActionButton color={ui.fg} name="list" label="Contents, bookmarks and highlights" caption="Contents" onPress={() => openList(info && info.toc.length === 0 ? (bookmarks.length || isPdf ? 'bookmarks' : 'highlights') : 'contents')} disabled={!info} />
            <ActionButton color={listening ? ui.bar : ui.fg} name={listening ? 'volume-high' : 'headset-outline'} label={listening ? 'Stop reading aloud' : 'Read aloud'} caption={listening ? 'Stop' : 'Listen'} onPress={toggleListen} disabled={!info || (!!info.fixed && !info.pdf)} />
            <ActionButton color={ui.fg} text="Aa" label="Text and page settings" caption="Text" onPress={() => setPanel(true)} />
          </View>
          <View style={{ paddingHorizontal: space.md, gap: 4 }}>
            <Pressable accessibilityRole="adjustable" accessibilityLabel="Position in the book" accessibilityValue={{ min: 0, max: 100, now: pct }}
              onLayout={(e) => setTrackWidth(Math.max(1, e.nativeEvent.layout.width))}
              onPress={(e) => { rememberPos(); view.current?.goToFraction(Math.min(1, Math.max(0, e.nativeEvent.locationX / trackWidth))) }}
              style={{ height: 28, justifyContent: 'center' }}>
              <View style={{ height: 4, borderRadius: 2, backgroundColor: ui.line }}>
                <View style={{ height: 4, width: `${pct}%`, borderRadius: 2, backgroundColor: ui.bar }} />
              </View>
            </Pressable>
            <View style={{ flexDirection: 'row', justifyContent: 'space-between', gap: space.md }}>
              <Text style={{ color: ui.muted, fontSize: 12, flex: 1 }} numberOfLines={1}>{loc?.label ?? ' '}</Text>
              <Text style={{ color: ui.fg, fontSize: 12, fontWeight: '700' }}>
                {loc?.page != null && loc.total ? `Page ${loc.page} of ${loc.total} · ` : ''}{pct}%{leftMs != null ? ` · ${formatLeft(leftMs)}` : ''}
              </Text>
            </View>
          </View>
        </View>
      ) : null}

      {searchOpen ? (
        <View style={{ position: 'absolute', top: insets.top + 4, left: space.sm, right: space.sm, borderRadius: 14, backgroundColor: ui.panel, borderWidth: 1, borderColor: ui.line, paddingLeft: space.sm, paddingRight: 2, paddingVertical: 2 }}>
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: 2 }}>
            <TextInput value={query} onChangeText={setQuery} onSubmitEditing={runSearch} returnKeyType="search" autoFocus={!searched}
              placeholder="Search in book" placeholderTextColor={ui.muted} autoCorrect={false} autoCapitalize="none" accessibilityLabel="Search in book"
              style={{ flex: 1, minWidth: 60, color: ui.fg, fontSize: 15, paddingVertical: 6 }} />
            <Text style={{ color: ui.muted, fontSize: 12 }} accessibilityLiveRegion="polite">
              {!searched ? '' : hits.length ? `${hitIdx + 1} of ${hits.length}${searching ? '…' : hits.length >= 300 ? '+' : ''}` : searching ? '…' : 'No results'}
            </Text>
            <SmallButton color={ui.fg} name="chevron-up" label="Previous result" onPress={() => goHit(hitIdx - 1)} disabled={!hits.length} />
            <SmallButton color={ui.fg} name="chevron-down" label="Next result" onPress={() => goHit(hitIdx + 1)} disabled={!hits.length} />
            <SmallButton color={ui.fg} name="list" label="List of results" onPress={() => { Keyboard.dismiss(); setListOpen(true) }} disabled={!hits.length} />
            <SmallButton color={ui.fg} name="close" label="Close search" onPress={closeSearch} />
          </View>
        </View>
      ) : null}

      {back && !tocOpen && !panel ? (
        <View style={{ position: 'absolute', alignSelf: 'center', bottom: insets.bottom + (chrome ? 150 : 40), flexDirection: 'row', alignItems: 'center', borderRadius: 20, backgroundColor: ui.bar, overflow: 'hidden' }}>
          <Pressable onPress={goBack} accessibilityRole="button" accessibilityLabel={`Back to ${back.label}`} style={{ paddingLeft: 14, paddingRight: 8, paddingVertical: 9, flexDirection: 'row', alignItems: 'center', gap: 6 }}>
            <Ionicons name="arrow-undo" size={16} color={ui.bg} />
            <Text style={{ color: ui.bg, fontWeight: '800', fontSize: 13 }}>Back to {back.label}</Text>
          </Pressable>
          <Pressable onPress={() => setBack(null)} accessibilityRole="button" accessibilityLabel="Dismiss" hitSlop={6} style={{ paddingHorizontal: 10, paddingVertical: 9 }}>
            <Ionicons name="close" size={16} color={ui.bg} />
          </Pressable>
        </View>
      ) : null}

      {toast ? (
        <View pointerEvents="none" style={{ position: 'absolute', alignSelf: 'center', top: insets.top + 80, paddingHorizontal: 14, paddingVertical: 8, borderRadius: 16, backgroundColor: ui.panel, borderWidth: 1, borderColor: ui.line }}>
          <Text style={{ color: ui.fg, fontSize: 13, fontWeight: '700' }}>{toast}</Text>
        </View>
      ) : null}

      <Modal visible={listOpen} transparent animationType="slide" onRequestClose={() => setListOpen(false)} statusBarTranslucent>
        <Pressable style={{ flex: 1, backgroundColor: '#00000040' }} onPress={() => setListOpen(false)} accessibilityLabel="Close results" />
        <View style={{ height: '60%', backgroundColor: ui.panel, borderTopLeftRadius: 24, borderTopRightRadius: 24, paddingTop: space.lg, paddingBottom: insets.bottom + space.md }}>
          <Text style={{ color: ui.muted, fontSize: 12, paddingHorizontal: space.lg, paddingBottom: space.sm }}>
            {searching ? `Searching… ${hits.length} found` : `${hits.length}${hits.length >= 300 ? '+' : ''} ${hits.length === 1 ? 'result' : 'results'}`}
          </Text>
          <FlatList data={hits} keyExtractor={(_, i) => String(i)}
            renderItem={({ item, index }) => (
              <Pressable onPress={() => openHit(item, index)} accessibilityRole="button" style={{ paddingVertical: 10, paddingHorizontal: space.lg, gap: 2, backgroundColor: index === hitIdx ? ui.line : 'transparent' }}>
                {item.label ? <Text style={{ color: ui.muted, fontSize: 11 }} numberOfLines={1}>{item.label}</Text> : null}
                <Text style={{ color: ui.fg, fontSize: 14 }} numberOfLines={3}>
                  {item.pre}<Text style={{ fontWeight: '800', color: ui.bar }}>{item.match}</Text>{item.post}
                </Text>
              </Pressable>
            )} />
        </View>
      </Modal>

      <Modal visible={!!noteFor} transparent animationType="fade" onRequestClose={() => setNoteFor(null)} statusBarTranslucent>
        <Pressable style={{ flex: 1, backgroundColor: '#00000060' }} onPress={() => setNoteFor(null)} accessibilityLabel="Cancel note" />
        <View style={{ position: 'absolute', left: space.md, right: space.md, top: '20%', backgroundColor: ui.panel, borderRadius: 20, padding: space.lg, gap: space.sm }}>
          <Label ui={ui} text="NOTE" />
          <Text style={{ color: ui.muted, fontSize: 13, fontStyle: 'italic' }} numberOfLines={3}>“{noteFor?.text}”</Text>
          <TextInput value={noteText} onChangeText={setNoteText} multiline autoFocus placeholder="Your note" placeholderTextColor={ui.muted} accessibilityLabel="Note text"
            style={{ minHeight: 80, maxHeight: 180, color: ui.fg, borderWidth: 1, borderColor: ui.line, borderRadius: 12, padding: 10, fontSize: 15, textAlignVertical: 'top' }} />
          <View style={{ flexDirection: 'row', justifyContent: 'flex-end', gap: space.md }}>
            <Pressable onPress={() => setNoteFor(null)} accessibilityRole="button" style={{ padding: space.sm }}><Text style={{ color: ui.muted, fontWeight: '700' }}>Cancel</Text></Pressable>
            <Pressable onPress={saveNote} accessibilityRole="button" style={{ paddingHorizontal: 16, paddingVertical: 8, borderRadius: 12, backgroundColor: ui.bar }}><Text style={{ color: ui.bg, fontWeight: '800' }}>Save</Text></Pressable>
          </View>
        </View>
      </Modal>

      {sel && !tocOpen && !panel && !noteFor && cardText === null ? (
        <View style={{ position: 'absolute', left: space.md, right: space.md, bottom: insets.bottom + (chrome ? 130 : space.lg + (infoOn ? 20 : 0)), gap: 8, paddingHorizontal: space.md, paddingVertical: 10, borderRadius: 16, backgroundColor: ui.panel, borderWidth: 1, borderColor: ui.line }}>
          {!isPdf ? <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
            <Ionicons name="color-fill-outline" size={18} color={ui.muted} />
            <Text style={{ color: ui.fg, fontWeight: '700' }}>Highlight</Text>
            <View style={{ flex: 1, flexDirection: 'row', justifyContent: 'flex-end', gap: space.md }}>
              {HIGHLIGHT_COLORS.map((c) => (
                <Pressable key={c} onPress={() => applyHighlight(c)} hitSlop={6} accessibilityRole="button" accessibilityLabel="Highlight this text"
                  style={{ width: 32, height: 32, borderRadius: 16, backgroundColor: c, borderWidth: 1, borderColor: ui.line }} />
              ))}
            </View>
          </View> : null}
          <View style={{ flexDirection: 'row', justifyContent: 'space-around' }}>
            <SelAction ui={ui} icon="copy-outline" label="Copy" onPress={copySel} />
            <SelAction ui={ui} icon="book-outline" label="Define" onPress={() => lookup(defineUrl(sel.text))} />
            <SelAction ui={ui} icon="language-outline" label="Translate" onPress={() => lookup(translateUrl(sel.text))} />
            {!isPdf ? <SelAction ui={ui} icon="create-outline" label="Add note" onPress={startNote} /> : null}
            <SelAction ui={ui} icon="albums-outline" label="Flashcard" onPress={() => setCardText(sel.text)} />
          </View>
        </View>
      ) : null}

      <FlashcardDialog ui={ui} answer={cardText} onClose={() => setCardText(null)} onSave={(q, a) => void saveCard(q, a)} />

      <Modal visible={tocOpen} transparent animationType="slide" onRequestClose={() => setTocOpen(false)} statusBarTranslucent>
        <Pressable style={{ flex: 1, backgroundColor: '#00000040' }} onPress={() => setTocOpen(false)} accessibilityLabel="Close contents" />
        <View style={{ maxHeight: '75%', backgroundColor: ui.panel, borderTopLeftRadius: 24, borderTopRightRadius: 24, paddingTop: space.lg, paddingBottom: insets.bottom + space.md }}>
          <View style={{ flexDirection: 'row', gap: space.xs, paddingHorizontal: space.lg, paddingBottom: space.sm }} accessibilityRole="tablist">
            <Segment ui={ui} on={tab === 'contents'} label="Contents" onPress={() => setTab('contents')} />
            <Segment ui={ui} on={tab === 'bookmarks'} label={`Bookmarks${bookmarks.length ? ` (${bookmarks.length})` : ''}`} onPress={() => setTab('bookmarks')} />
            {!isPdf ? <Segment ui={ui} on={tab === 'highlights'} label={`Highlights${highlights.length ? ` (${highlights.length})` : ''}`} onPress={() => setTab('highlights')} /> : null}
          </View>
          <ScrollView ref={tocScroll}>
            {tab === 'contents' ? (
              (info?.toc ?? []).length ? (info?.toc ?? []).map((t, i) => (
                <Pressable key={`${i}-${t.href}`} accessibilityRole="button"
                  onPress={() => { rememberPos(); setTocOpen(false); view.current?.goToHref(t.href) }}
                  accessibilityState={{ selected: i === chapterIdx }}
                  onLayout={i === chapterIdx ? (e) => tocScroll.current?.scrollTo({ y: Math.max(0, e.nativeEvent.layout.y - 90), animated: false }) : undefined}
                  style={{ paddingVertical: 12, paddingRight: space.lg, paddingLeft: space.lg + t.level * 16, backgroundColor: i === chapterIdx ? ui.line : 'transparent', borderLeftWidth: 3, borderLeftColor: i === chapterIdx ? ui.bar : 'transparent' }}>
                  <Text style={{ color: i === chapterIdx ? ui.bar : ui.fg, fontSize: 15, fontWeight: i === chapterIdx ? '800' : '400' }} numberOfLines={2}>{t.label}</Text>
                </Pressable>
              )) : <Text style={{ color: ui.muted, padding: space.lg }}>This book has no table of contents.</Text>
            ) : null}
            {tab === 'bookmarks' ? (
              bookmarks.length ? bookmarks.map((b) => (
                <View key={b.id} style={{ flexDirection: 'row', alignItems: 'center' }}>
                  <Pressable onPress={() => jump(b.cfi)} onLongPress={() => void updateBook(bookId, { bookmarks: removeBookmark(bookmarks, b.id) })} accessibilityRole="button"
                    style={{ flex: 1, paddingVertical: 12, paddingLeft: space.lg, gap: 2 }}>
                    <Text style={{ color: ui.fg, fontSize: 15 }} numberOfLines={2}>{b.label}</Text>
                    <Text style={{ color: ui.muted, fontSize: 11 }}>{Math.round(b.fraction * 100)}% · {new Date(b.at).toLocaleDateString()}</Text>
                  </Pressable>
                  <IconButton color={ui.muted} name="trash-outline" label="Delete bookmark" onPress={() => void updateBook(bookId, { bookmarks: removeBookmark(bookmarks, b.id) })} />
                </View>
              )) : <Text style={{ color: ui.muted, padding: space.lg }}>No bookmarks yet. Tap Bookmark in the bar at the bottom while reading.</Text>
            ) : null}
            {tab === 'highlights' && (highlights.length || bookmarks.length) ? (
              <Pressable onPress={exportAll} accessibilityRole="button" accessibilityLabel="Export highlights and notes" style={{ flexDirection: 'row', alignItems: 'center', gap: 6, paddingHorizontal: space.lg, paddingVertical: 10 }}>
                <Ionicons name="share-outline" size={18} color={ui.bar} />
                <Text style={{ color: ui.bar, fontWeight: '800' }}>Export highlights & notes</Text>
              </Pressable>
            ) : null}
            {tab === 'highlights' ? (
              highlights.length ? highlights.map((h) => (
                <View key={h.cfi} style={{ flexDirection: 'row', alignItems: 'center' }}>
                  <Pressable onPress={() => jump(h.cfi)} accessibilityRole="button"
                    style={{ flex: 1, paddingVertical: 12, paddingLeft: space.lg, flexDirection: 'row', gap: space.sm }}>
                    <View style={{ width: 4, borderRadius: 2, backgroundColor: h.color }} />
                    <View style={{ flex: 1, gap: 4 }}>
                      <Text style={{ color: ui.fg, fontSize: 14 }} numberOfLines={4}>{h.text}</Text>
                      {h.note ? <Text style={{ color: ui.muted, fontSize: 13, fontStyle: 'italic' }} numberOfLines={4}>Note: {h.note}</Text> : null}
                    </View>
                  </Pressable>
                  <IconButton color={ui.muted} name="trash-outline" label="Delete highlight"
                    onPress={() => void updateBook(bookId, { highlights: removeHighlight(highlights, h.cfi) })} />
                </View>
              )) : <Text style={{ color: ui.muted, padding: space.lg }}>No highlights yet. Select some text in the book and pick a colour.</Text>
            ) : null}
          </ScrollView>
        </View>
      </Modal>

      <ReadingPanel hideText={isPdf} visible={panel} onClose={() => setPanel(false)} ui={ui} theme={theme} bottom={insets.bottom}
        extra={
          <View style={{ gap: space.sm }}>
            <Label ui={ui} text="LAYOUT" />
            <View style={{ flexDirection: 'row', gap: space.xs }} accessibilityRole="radiogroup">
              <Segment ui={ui} on={prefs.bookFlow === 'paginated'} label="Paginated" onPress={() => void prefs.set(db, 'bookFlow', 'paginated')} />
              <Segment ui={ui} on={prefs.bookFlow === 'scrolled'} label="Scrolled" onPress={() => void prefs.set(db, 'bookFlow', 'scrolled')} />
            </View>
            {!isPdf ? (
              <>
                <Label ui={ui} text="TEXT ALIGNMENT" />
                <View style={{ flexDirection: 'row', gap: space.xs }} accessibilityRole="radiogroup">
                  <Segment ui={ui} on={prefs.bookJustify === 'off'} label="Left" onPress={() => void prefs.set(db, 'bookJustify', 'off')} />
                  <Segment ui={ui} on={prefs.bookJustify === 'on'} label="Justified" onPress={() => void prefs.set(db, 'bookJustify', 'on')} />
                </View>
                <Label ui={ui} text="MARGINS" />
                <View style={{ flexDirection: 'row', gap: space.xs }} accessibilityRole="radiogroup">
                  {(['narrow', 'normal', 'wide'] as const).map((m) => (
                    <Segment key={m} ui={ui} on={prefs.bookMargin === m} label={m[0].toUpperCase() + m.slice(1)} onPress={() => void prefs.set(db, 'bookMargin', m)} />
                  ))}
                </View>
              </>
            ) : (
              <>
                <Label ui={ui} text="PAGE MARGINS" />
                <View style={{ flexDirection: 'row', gap: space.xs }} accessibilityRole="radiogroup">
                  <Segment ui={ui} on={prefs.bookCrop === 'off'} label="Original" onPress={() => void prefs.set(db, 'bookCrop', 'off')} />
                  <Segment ui={ui} on={prefs.bookCrop === 'on'} label="Crop white margins" onPress={() => void prefs.set(db, 'bookCrop', 'on')} />
                </View>
              </>
            )}
            <Label ui={ui} text="READING INFO" />
            <View style={{ flexDirection: 'row', gap: space.xs }} accessibilityRole="radiogroup">
              <Segment ui={ui} on={prefs.bookInfoLine === 'on'} label="Clock, battery, time left" onPress={() => void prefs.set(db, 'bookInfoLine', 'on')} />
              <Segment ui={ui} on={prefs.bookInfoLine === 'off'} label="Hidden" onPress={() => void prefs.set(db, 'bookInfoLine', 'off')} />
            </View>
            <Label ui={ui} text="ROTATION" />
            <Pressable onPress={() => void toggleRot()} accessibilityRole="switch" accessibilityState={{ checked: rotLocked }}
              style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm, minHeight: 44 }}>
              <Ionicons name={rotLocked ? 'lock-closed' : 'lock-open-outline'} size={20} color={ui.bar} />
              <Text style={{ color: ui.fg }}>{rotLocked ? 'Portrait only. Tap to allow rotation' : 'Rotation allowed. Tap to lock'}</Text>
            </Pressable>
            <Label ui={ui} text="BRIGHTNESS" />
            <Pressable accessibilityRole="adjustable" accessibilityLabel="Screen brightness"
              onLayout={(e) => setBrightTrack(Math.max(1, e.nativeEvent.layout.width))}
              onPress={(e) => changeBrightness(e.nativeEvent.locationX / brightTrack)}
              style={{ height: 36, flexDirection: 'row', alignItems: 'center', gap: space.sm }}>
              <Ionicons name="sunny-outline" size={18} color={ui.muted} />
              <View style={{ flex: 1, height: 6, borderRadius: 3, backgroundColor: ui.line }}>
                <View style={{ height: 6, width: `${Math.round((bright ?? 0.5) * 100)}%`, borderRadius: 3, backgroundColor: ui.bar }} />
              </View>
            </Pressable>
            <Text style={{ color: ui.muted, fontSize: 12 }}>Tip: slide a finger up or down along the left edge of the page to change brightness.</Text>
            {info?.fixed ? <Text style={{ color: ui.muted, fontSize: 12 }}>{info.pdf ? 'PDF: pinch to zoom in Scrolled layout. Text size and font do not apply.' : 'Fixed layout: text size does not change.'}</Text> : null}
          </View>
        } />
    </View>
  )
}

function MenuItem({ ui, icon, label, onPress, disabled }: { ui: Chrome; icon: keyof typeof Ionicons.glyphMap; label: string; onPress: () => void; disabled?: boolean }) {
  return (
    <Pressable onPress={onPress} disabled={disabled} accessibilityState={{ disabled: !!disabled }} accessibilityRole="menuitem" accessibilityLabel={label}
      style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm, paddingHorizontal: space.md, minHeight: 44, opacity: disabled ? 0.35 : 1 }}>
      <Ionicons name={icon} size={20} color={ui.fg} />
      <Text style={{ color: ui.fg, fontSize: 15 }}>{label}</Text>
    </Pressable>
  )
}

function SmallButton({ name, label, onPress, disabled, color }: { name: keyof typeof Ionicons.glyphMap; label: string; onPress: () => void; disabled?: boolean; color: string }) {
  return (
    <Pressable onPress={onPress} disabled={disabled} accessibilityState={{ disabled: !!disabled }} hitSlop={4} accessibilityRole="button" accessibilityLabel={label}
      style={{ width: 36, height: 40, alignItems: 'center', justifyContent: 'center', opacity: disabled ? 0.3 : 1 }}>
      <Ionicons name={name} size={22} color={color} />
    </Pressable>
  )
}

function SelAction({ ui, icon, label, onPress }: { ui: Chrome; icon: keyof typeof Ionicons.glyphMap; label: string; onPress: () => void }) {
  return (
    <Pressable onPress={onPress} accessibilityRole="button" accessibilityLabel={label} style={{ alignItems: 'center', gap: 2, minWidth: 64, minHeight: 44, justifyContent: 'center' }}>
      <Ionicons name={icon} size={20} color={ui.fg} />
      <Text style={{ color: ui.fg, fontSize: 11 }}>{label}</Text>
    </Pressable>
  )
}

const absFill = { position: 'absolute', top: 0, left: 0, right: 0, bottom: 0 } as const
