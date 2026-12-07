import { useEffect, useRef, useState } from 'react'
import { Alert, Keyboard, KeyboardAvoidingView, type ScrollViewInstance, PanResponder, Platform, Pressable, ScrollView, Text, TextInput, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { Stack, useLocalSearchParams } from 'expo-router'
import {
  addAudioBookmark, deleteAudioBookmark, finishAudio, setAudioBookmarkNote, loadAudio, seekToMs, setAudioSpeed, setSleepTimer, skipBack, skipForward, togglePlay, useAudio,
} from '@/data/audioPlayer'
import { useLibrary } from '@/data/books'
import { chapterIndexAt } from '@/domain/audioChapters'
import {
  formatClock, formatLeft, formatSpeed, fractionFromX, fractionOf, sleepLabel, sleepRemainingMs, spokenDuration, SPEEDS, type SleepOption,
} from '@/domain/audio'
import { haptic } from '@/platform/haptics'
import { SwipeRow } from '@/ui/SwipeRow'
import { ActionSheet } from '@/ui/ActionSheet'
import { FadeIn, GradientTile, PressScale, ProgressRing, useShadow } from '@/ui/Fancy'
import { Button, EmptyState, Loading } from '@/ui/components'
import { radius, space, type, useColors } from '@/ui/theme'

const SLEEP: [SleepOption, string][] = [[null, 'Off'], [15, '15 min'], [30, '30 min'], [60, '60 min'], ['eof', 'End of file']]

/** The audiobook player: a view on the global player in data/audioPlayer, so playback continues when you leave. */
export default function AudioScreen() {
  const { id } = useLocalSearchParams<{ id: string }>()
  const c = useColors()
  const shLg = useShadow('lg')
  const scroller = useRef<ScrollViewInstance>(null)
  const [kb, setKb] = useState(0)
  // the keyboard would cover the bookmark being edited: leave room under the list and scroll it into view
  useEffect(() => {
    const show = Keyboard.addListener('keyboardDidShow', (e) => { setKb(e.endCoordinates.height); setTimeout(() => scroller.current?.scrollToEnd({ animated: true }), 80) })
    const hide = Keyboard.addListener('keyboardDidHide', () => setKb(0))
    return () => { show.remove(); hide.remove() }
  }, [])
  const book = useLibrary((s) => s.books.find((b) => b.id === id))
  const loaded = useLibrary((s) => s.loaded)
  const current = useAudio((s) => s.bookId)
  const error = useAudio((s) => s.error)
  useEffect(() => {
    if (id) void loadAudio(id, false)
  }, [id])
  if (!loaded) return <Loading />
  if (!book || book.format !== 'audio') return <EmptyState icon="headset-outline" title="Audiobook not found" message="It may have been removed from the library." />
  const mine = current === book.id
  return (
    <>
      <Stack.Screen options={{ title: '', headerBackTitle: 'Books' }} />
      <KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
        <ScrollView ref={scroller} contentContainerStyle={{ padding: space.lg, gap: space.lg, paddingBottom: space.xl * 2 + kb }} keyboardShouldPersistTaps="handled">
          <FadeIn>
          <View style={{ alignItems: 'center', gap: space.sm }}>
            <View style={{ ...shLg, borderRadius: radius.lg, marginTop: space.md, marginBottom: space.sm }}>
              <GradientTile color={c.primary} style={{ width: 232, height: 232, borderRadius: radius.lg }}>
                <Ionicons name="headset" size={112} color={c.primaryText} accessibilityElementsHidden importantForAccessibility="no" />
              </GradientTile>
            </View>
            <Text accessibilityRole="header" numberOfLines={2} style={{ ...type.title, color: c.text, textAlign: 'center', fontSize: 22, lineHeight: 28 }}>{book.title || book.fileName}</Text>
            <Text numberOfLines={1} style={{ ...type.body, color: c.muted }}>{book.author || 'Audiobook'}</Text>
          </View>
          {error ? <Text accessibilityRole="alert" style={{ color: c.danger, textAlign: 'center' }}>This file could not be played: {error}</Text> : null}
          {mine ? <Controls bookId={book.id} /> : <Loading />}
          </FadeIn>
        </ScrollView>
      </KeyboardAvoidingView>
    </>
  )
}

function Controls({ bookId }: { bookId: string }) {
  const c = useColors()
  const shLg = useShadow('lg')
  const playing = useAudio((s) => s.playing)
  const ready = useAudio((s) => s.ready)
  const fraction = useAudio((s) => fractionOf(s.positionMs, s.durationMs))
  return (
    <View style={{ gap: space.lg }}>
      <SeekBar />
      <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: space.xl }}>
        <Pressable onPress={skipBack} hitSlop={10} accessibilityRole="button" accessibilityLabel="Back 15 seconds" style={{ alignItems: 'center' }}>
          <Ionicons name="play-back" size={30} color={c.text} />
          <Text style={{ ...type.caption, color: c.muted }}>15 s</Text>
        </Pressable>
        <ProgressRing size={108} stroke={4} fraction={fraction} color={c.primary} track={c.track}>
          <PressScale onPress={togglePlay} scale={0.94} accessibilityRole="button" accessibilityLabel={playing ? 'Pause' : 'Play'} accessibilityState={{ busy: !ready }}
            style={{ ...shLg, width: 84, height: 84, borderRadius: 42, backgroundColor: c.primary, alignItems: 'center', justifyContent: 'center' }}>
            <Ionicons name={playing ? 'pause' : 'play'} size={42} color={c.primaryText} style={{ marginLeft: playing ? 0 : 4 }} />
          </PressScale>
        </ProgressRing>
        <Pressable onPress={skipForward} hitSlop={10} accessibilityRole="button" accessibilityLabel="Forward 30 seconds" style={{ alignItems: 'center' }}>
          <Ionicons name="play-forward" size={30} color={c.text} />
          <Text style={{ ...type.caption, color: c.muted }}>30 s</Text>
        </Pressable>
      </View>

      <QuickRow />

      <Chapters />
      <Bookmarks bookId={bookId} />

      <Button title="Mark as finished" kind="secondary" icon="checkmark-done-outline" onPress={() => {
        Alert.alert('Mark as finished?', 'Playback stops and the book moves to “Finished”.', [
          { text: 'Cancel', style: 'cancel' },
          { text: 'Mark finished', onPress: () => void finishAudio() },
        ])
      }} />
    </View>
  )
}

function Section({ title, children }: { title: string; children: React.ReactNode }) {
  const c = useColors()
  return (
    <View style={{ gap: space.sm }}>
      <Text accessibilityRole="header" style={{ ...type.overline, color: c.muted }}>{title.toUpperCase()}</Text>
      {children}
    </View>
  )
}

/** Drag or tap to seek. The thumb follows the finger while dragging; the seek happens on release. */
function SeekBar() {
  const c = useColors()
  const markBook = useAudio((s) => s.bookId)
  const marks = useLibrary((s) => s.books.find((b) => b.id === markBook)?.audioMarks)
  const shSm = useShadow('sm')
  const positionMs = useAudio((s) => s.positionMs)
  const durationMs = useAudio((s) => s.durationMs)
  const speed = useAudio((s) => s.speed)
  const [drag, setDrag] = useState<number | null>(null)
  const width = useRef(1)
  const start = useRef(0)
  const dur = useRef(durationMs)
  useEffect(() => { dur.current = durationMs }, [durationMs])
  // eslint-disable-next-line react-hooks/refs -- handlers only touch refs from gesture callbacks, never during render
  const [pan] = useState(() => PanResponder.create({
    onStartShouldSetPanResponder: () => true,
    onMoveShouldSetPanResponder: () => true,
    onPanResponderTerminationRequest: () => false,
    onPanResponderGrant: (e) => {
      start.current = e.nativeEvent.locationX
      setDrag(fractionFromX(start.current, width.current))
    },
    onPanResponderMove: (_e, g) => setDrag(fractionFromX(start.current + g.dx, width.current)),
    onPanResponderRelease: (_e, g) => {
      const f = fractionFromX(start.current + g.dx, width.current)
      setDrag(null)
      seekToMs(f * dur.current)
    },
    onPanResponderTerminate: () => setDrag(null),
  }))
  const frac = drag ?? fractionOf(positionMs, durationMs)
  const shown = drag !== null ? drag * durationMs : positionMs
  const left = Math.max(0, durationMs - shown)
  return (
    <View style={{ gap: space.xs }}>
      <View
        {...pan.panHandlers}
        onLayout={(e) => { width.current = Math.max(1, e.nativeEvent.layout.width) }}
        accessible accessibilityRole="adjustable" accessibilityLabel="Seek"
        accessibilityValue={{ text: `${spokenDuration(shown)} of ${spokenDuration(durationMs)}` }}
        accessibilityActions={[{ name: 'increment', label: 'Forward 30 seconds' }, { name: 'decrement', label: 'Back 15 seconds' }]}
        onAccessibilityAction={(e) => (e.nativeEvent.actionName === 'increment' ? skipForward() : skipBack())}
        style={{ height: 36, justifyContent: 'center' }}
      >
        {durationMs > 0 ? (marks ?? []).map((m) => (
          <View key={m.id} pointerEvents="none" style={{ position: 'absolute', left: `${fractionOf(m.positionMs, durationMs) * 100}%`, marginLeft: -1.5, width: 3, height: 18, borderRadius: 2, backgroundColor: c.text, opacity: 0.45 }} />
        )) : null}
        <View pointerEvents="none" style={{ height: 8, borderRadius: 4, backgroundColor: c.track }}>
          <View style={{ height: 8, borderRadius: 4, width: `${frac * 100}%`, backgroundColor: c.primary }} />
        </View>
        <View pointerEvents="none" style={{ position: 'absolute', left: `${frac * 100}%`, marginLeft: -(drag !== null ? 15 : 10), width: drag !== null ? 30 : 20, height: drag !== null ? 30 : 20, borderRadius: 15, backgroundColor: c.primary, borderWidth: 3, borderColor: c.bg, ...shSm }} />
      </View>
      <View style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
        <Text style={{ ...type.caption, color: c.muted, fontVariant: ['tabular-nums'] }} accessibilityLabel={`Elapsed ${spokenDuration(shown)}`}>{formatClock(shown)}</Text>
        <Text style={{ ...type.caption, color: c.muted }} accessibilityLabel={durationMs > 0 ? `About ${formatLeft(left / speed)}` : undefined}>{durationMs > 0 ? formatLeft(left / speed) : ''}</Text>
        <Text style={{ ...type.caption, color: c.muted, fontVariant: ['tabular-nums'] }} accessibilityLabel={`Remaining ${spokenDuration(left)}`}>-{formatClock(left)}</Text>
      </View>
    </View>
  )
}

/** Chapters read from the file (m4b/m4a with a chapter list); hidden when it has none. Tap to jump. */
function Chapters() {
  const c = useColors()
  const chapters = useAudio((s) => s.chapters)
  const index = useAudio((s) => chapterIndexAt(s.chapters, s.positionMs))
  if (chapters.length === 0) return null
  return (
    <Section title={`Chapters (${chapters.length})`}>
      <ScrollView nestedScrollEnabled style={{ maxHeight: 280 }}>
        {chapters.map((ch, i) => (
          <Pressable key={`${ch.startMs}-${i}`} onPress={() => seekToMs(ch.startMs)} accessibilityRole="button" accessibilityState={{ selected: i === index }}
            accessibilityLabel={`${ch.title}, starts at ${spokenDuration(ch.startMs)}`}
            style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 44, borderBottomWidth: 1, borderBottomColor: c.border }}>
            <Text style={{ ...type.caption, color: c.muted, width: 56, fontVariant: ['tabular-nums'] }}>{formatClock(ch.startMs)}</Text>
            <Text numberOfLines={2} style={{ ...type.body, flex: 1, color: i === index ? c.primary : c.text, fontWeight: i === index ? '700' : '400' }}>{ch.title}</Text>
            {i === index ? <Ionicons name="volume-medium" size={16} color={c.primary} /> : null}
          </Pressable>
        ))}
      </ScrollView>
    </Section>
  )
}

/** Speed, sleep timer and a one-tap bookmark as compact pills; speed and sleep open a sheet to choose. */
function QuickRow() {
  const c = useColors()
  const speed = useAudio((s) => s.speed)
  const sleep = useAudio((s) => s.sleep)
  const sleepOpt = useAudio((s) => s.sleepOpt)
  const [sheet, setSheet] = useState<'speed' | 'sleep' | null>(null)
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    if (!sleep) return
    const t = setInterval(() => setNow(Date.now()), 1000)
    return () => clearInterval(t)
  }, [sleep])
  const { positionMs, durationMs } = useAudio.getState()
  const remaining = sleepRemainingMs(sleep, now, positionMs, durationMs, speed)
  const pill = (icon: keyof typeof Ionicons.glyphMap, label: string, onPress: () => void, a11y: string, on = false) => (
    <Pressable onPress={onPress} accessibilityRole="button" accessibilityLabel={a11y}
      style={{ flex: 1, minHeight: 48, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 6, paddingHorizontal: space.sm, borderRadius: radius.pill, borderWidth: 1, borderColor: on ? c.primary : c.border, backgroundColor: on ? c.chipOn : c.card }}>
      <Ionicons name={icon} size={18} color={on ? c.primary : c.text} />
      <Text numberOfLines={1} style={{ color: on ? c.primary : c.text, fontWeight: '700' }}>{label}</Text>
    </Pressable>
  )
  return (
    <>
      <View style={{ flexDirection: 'row', gap: space.sm }}>
        {pill('speedometer-outline', formatSpeed(speed), () => setSheet('speed'), `Playback speed ${formatSpeed(speed)}`, Math.abs(speed - 1) > 0.01)}
        {pill('moon-outline', sleep ? (sleep.kind === 'eof' ? 'End of file' : formatClock(remaining ?? 0)) : 'Sleep', () => setSheet('sleep'), sleepLabel(sleep, remaining), !!sleep)}
      </View>
      <ActionSheet visible={sheet === 'speed'} title="Playback speed" onClose={() => setSheet(null)}
        actions={SPEEDS.map((s) => ({ label: formatSpeed(s), icon: Math.abs(speed - s) < 0.01 ? 'radio-button-on' : 'radio-button-off', onPress: () => setAudioSpeed(s) }))} />
      <ActionSheet visible={sheet === 'sleep'} title="Sleep timer" onClose={() => setSheet(null)}
        actions={SLEEP.map(([k, l]) => ({ label: l, icon: sleepOpt === k ? 'radio-button-on' : 'radio-button-off', onPress: () => setSleepTimer(k) }))} />
    </>
  )
}

function Bookmarks({ bookId }: { bookId: string }) {
  const c = useColors()
  const marks = useLibrary((s) => s.books.find((b) => b.id === bookId)?.audioMarks)
  const chapters = useAudio((s) => s.chapters)
  const positionMs = useAudio((s) => s.positionMs)
  const [editing, setEditing] = useState<string | null>(null)
  const [draft, setDraft] = useState('')
  const list = marks ?? []
  const add = () => {
    const id = addAudioBookmark('')
    haptic.success()
    if (id) { setDraft(''); setEditing(id) }
  }
  const finish = (id: string) => {
    setAudioBookmarkNote(bookId, id, draft)
    setEditing(null)
  }
  return (
    <Section title={`Bookmarks (${list.length})`}>
      <PressScale onPress={add} scale={0.98} accessibilityRole="button" accessibilityLabel={`Add a bookmark at ${spokenDuration(positionMs)}`}
        style={{ minHeight: 52, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: space.sm, borderRadius: radius.pill, borderWidth: 1.5, borderStyle: 'dashed', borderColor: c.primary, backgroundColor: c.chipOn }}>
        <Ionicons name="bookmark" size={18} color={c.primary} />
        <Text style={{ color: c.primary, fontWeight: '800' }}>Bookmark this spot · {formatClock(positionMs)}</Text>
      </PressScale>
      {list.length === 0 ? <Text style={{ ...type.caption, color: c.muted, textAlign: 'center' }}>Mark a moment, add a note if you like, and jump back to it any time.</Text> : null}
      {list.map((m) => {
        const chapter = chapters[chapterIndexAt(chapters, m.positionMs)]?.title
        const isEditing = editing === m.id
        return (
          <SwipeRow key={m.id} left={{ icon: 'trash', color: c.danger, onTrigger: () => deleteAudioBookmark(bookId, m.id) }}>
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, backgroundColor: c.card, borderRadius: radius.md, borderWidth: 1, borderColor: c.border, padding: space.md }}>
              <Pressable onPress={() => seekToMs(m.positionMs)} accessibilityRole="button" accessibilityLabel={`Jump to ${spokenDuration(m.positionMs)}${m.note ? `, ${m.note}` : ''}`}
                style={{ alignItems: 'center', gap: 2, minWidth: 64 }}>
                <View style={{ flexDirection: 'row', alignItems: 'center', gap: 4, backgroundColor: c.chipOn, borderRadius: radius.pill, paddingVertical: 6, paddingHorizontal: space.md }}>
                  <Ionicons name="play" size={12} color={c.primary} />
                  <Text style={{ color: c.primary, fontWeight: '800', fontVariant: ['tabular-nums'] }}>{formatClock(m.positionMs)}</Text>
                </View>
              </Pressable>
              <View style={{ flex: 1, gap: 2 }}>
                {isEditing ? (
                  <TextInput autoFocus value={draft} onChangeText={setDraft} onBlur={() => finish(m.id)} onSubmitEditing={() => finish(m.id)} maxLength={200} returnKeyType="done"
                    placeholder="Add a note…" placeholderTextColor={c.faint} accessibilityLabel="Bookmark note"
                    style={{ color: c.text, paddingVertical: 2, fontSize: 15, borderBottomWidth: 1, borderBottomColor: c.primary }} />
                ) : (
                  <Pressable onPress={() => { setDraft(m.note); setEditing(m.id) }} accessibilityRole="button" accessibilityLabel={m.note ? `Note: ${m.note}. Tap to edit` : 'Add a note'}>
                    <Text numberOfLines={3} style={{ ...type.body, color: m.note ? c.text : c.faint }}>{m.note || 'Add a note…'}</Text>
                  </Pressable>
                )}
                {chapter ? <Text numberOfLines={1} style={{ ...type.caption, color: c.muted }}>{chapter}</Text> : null}
              </View>
              <Pressable onPress={() => deleteAudioBookmark(bookId, m.id)} hitSlop={10} accessibilityRole="button" accessibilityLabel={`Delete bookmark at ${spokenDuration(m.positionMs)}`}>
                <Ionicons name="trash-outline" size={20} color={c.faint} />
              </Pressable>
            </View>
          </SwipeRow>
        )
      })}
    </Section>
  )
}
