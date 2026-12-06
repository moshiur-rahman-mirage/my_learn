import { useEffect, useRef, useState } from 'react'
import { Alert, KeyboardAvoidingView, PanResponder, Platform, Pressable, ScrollView, Text, TextInput, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { Stack, useLocalSearchParams } from 'expo-router'
import {
  addAudioBookmark, deleteAudioBookmark, finishAudio, loadAudio, seekToMs, setAudioSpeed, setSleepTimer, skipBack, skipForward, togglePlay, useAudio,
} from '@/data/audioPlayer'
import { useLibrary } from '@/data/books'
import { chapterIndexAt } from '@/domain/audioChapters'
import {
  formatClock, formatLeft, formatSpeed, fractionFromX, fractionOf, sleepLabel, sleepRemainingMs, spokenDuration, SPEEDS, type SleepOption,
} from '@/domain/audio'
import { Button, Chip, EmptyState, Loading } from '@/ui/components'
import { radius, space, type, useColors } from '@/ui/theme'

const SLEEP: [SleepOption, string][] = [[null, 'Off'], [15, '15 min'], [30, '30 min'], [60, '60 min'], ['eof', 'End of file']]

/** The audiobook player: a view on the global player in data/audioPlayer, so playback continues when you leave. */
export default function AudioScreen() {
  const { id } = useLocalSearchParams<{ id: string }>()
  const c = useColors()
  const book = useLibrary((s) => s.books.find((b) => b.id === id))
  const loaded = useLibrary((s) => s.loaded)
  const current = useAudio((s) => s.bookId)
  const error = useAudio((s) => s.error)
  useEffect(() => {
    if (id) void loadAudio(id, false)
  }, [id])
  if (!loaded) return <Loading />
  if (!book || book.format !== 'audio') return <EmptyState title="Audiobook not found" message="It may have been removed from the library." />
  const mine = current === book.id
  return (
    <>
      <Stack.Screen options={{ title: '', headerBackTitle: 'Books' }} />
      <KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
        <ScrollView contentContainerStyle={{ padding: space.lg, gap: space.lg, paddingBottom: space.xl * 2 }} keyboardShouldPersistTaps="handled">
          <View style={{ alignItems: 'center', gap: space.sm }}>
            <View style={{ width: 168, height: 168, borderRadius: radius.lg, backgroundColor: c.primary, alignItems: 'center', justifyContent: 'center' }}>
              <Ionicons name="headset" size={84} color={c.primaryText} accessibilityElementsHidden importantForAccessibility="no" />
            </View>
            <Text accessibilityRole="header" numberOfLines={3} style={{ ...type.title, color: c.text, textAlign: 'center' }}>{book.title || book.fileName}</Text>
            <Text numberOfLines={1} style={{ ...type.body, color: c.muted }}>{book.author || 'Audiobook'}</Text>
          </View>
          {error ? <Text accessibilityRole="alert" style={{ color: c.danger, textAlign: 'center' }}>This file could not be played: {error}</Text> : null}
          {mine ? <Controls bookId={book.id} /> : <Loading />}
        </ScrollView>
      </KeyboardAvoidingView>
    </>
  )
}

function Controls({ bookId }: { bookId: string }) {
  const c = useColors()
  const playing = useAudio((s) => s.playing)
  const ready = useAudio((s) => s.ready)
  const speed = useAudio((s) => s.speed)
  return (
    <View style={{ gap: space.lg }}>
      <SeekBar />
      <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: space.xl }}>
        <Pressable onPress={skipBack} hitSlop={10} accessibilityRole="button" accessibilityLabel="Back 15 seconds" style={{ alignItems: 'center' }}>
          <Ionicons name="play-back" size={30} color={c.text} />
          <Text style={{ ...type.caption, color: c.muted }}>15 s</Text>
        </Pressable>
        <Pressable onPress={togglePlay} accessibilityRole="button" accessibilityLabel={playing ? 'Pause' : 'Play'} accessibilityState={{ busy: !ready }}
          style={({ pressed }) => ({ width: 84, height: 84, borderRadius: 42, backgroundColor: c.primary, alignItems: 'center', justifyContent: 'center', opacity: pressed ? 0.85 : 1 })}>
          <Ionicons name={playing ? 'pause' : 'play'} size={42} color={c.primaryText} style={{ marginLeft: playing ? 0 : 4 }} />
        </Pressable>
        <Pressable onPress={skipForward} hitSlop={10} accessibilityRole="button" accessibilityLabel="Forward 30 seconds" style={{ alignItems: 'center' }}>
          <Ionicons name="play-forward" size={30} color={c.text} />
          <Text style={{ ...type.caption, color: c.muted }}>30 s</Text>
        </Pressable>
      </View>

      <Section title="Speed">
        <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: space.sm }} accessibilityRole="radiogroup">
          {SPEEDS.map((s) => <Chip key={s} label={formatSpeed(s)} on={Math.abs(speed - s) < 0.01} onPress={() => setAudioSpeed(s)} />)}
        </View>
      </Section>

      <Chapters />
      <SleepSection />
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
        <View pointerEvents="none" style={{ height: 6, borderRadius: 3, backgroundColor: c.track }}>
          <View style={{ height: 6, borderRadius: 3, width: `${frac * 100}%`, backgroundColor: c.primary }} />
        </View>
        <View pointerEvents="none" style={{ position: 'absolute', left: `${frac * 100}%`, marginLeft: -9, width: 18, height: 18, borderRadius: 9, backgroundColor: c.primary, borderWidth: 2, borderColor: c.bg }} />
      </View>
      <View style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
        <Text style={{ ...type.caption, color: c.muted, fontVariant: ['tabular-nums'] }} accessibilityLabel={`Elapsed ${spokenDuration(shown)}`}>{formatClock(shown)}</Text>
        <Text style={{ ...type.caption, color: c.faint }} accessibilityLabel={durationMs > 0 ? `About ${formatLeft(left / speed)}` : undefined}>{durationMs > 0 ? formatLeft(left / speed) : ''}</Text>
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

function SleepSection() {
  const c = useColors()
  const sleep = useAudio((s) => s.sleep)
  const sleepOpt = useAudio((s) => s.sleepOpt)
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    if (!sleep) return
    const t = setInterval(() => setNow(Date.now()), 1000)
    return () => clearInterval(t)
  }, [sleep])
  const { positionMs, durationMs, speed } = useAudio.getState()
  const remaining = sleepRemainingMs(sleep, now, positionMs, durationMs, speed)
  return (
    <Section title="Sleep timer">
      <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: space.sm }} accessibilityRole="radiogroup">
        {SLEEP.map(([k, l]) => <Chip key={l} label={l} on={sleepOpt === k} onPress={() => setSleepTimer(k)} />)}
      </View>
      <Text accessibilityLiveRegion="polite" style={{ ...type.caption, color: sleep ? c.primary : c.faint }}>{sleepLabel(sleep, remaining)}</Text>
    </Section>
  )
}

function Bookmarks({ bookId }: { bookId: string }) {
  const c = useColors()
  const marks = useLibrary((s) => s.books.find((b) => b.id === bookId)?.audioMarks)
  const [note, setNote] = useState('')
  const list = marks ?? []
  return (
    <Section title={`Bookmarks (${list.length})`}>
      <View style={{ flexDirection: 'row', gap: space.sm, alignItems: 'center' }}>
        <TextInput value={note} onChangeText={setNote} placeholder="Note (optional)" placeholderTextColor={c.faint} maxLength={200} accessibilityLabel="Bookmark note, optional"
          style={{ flex: 1, color: c.text, borderWidth: 1, borderColor: c.border, backgroundColor: c.card, borderRadius: radius.pill, paddingHorizontal: space.lg, paddingVertical: 10 }} />
        <Pressable onPress={() => { addAudioBookmark(note); setNote('') }} accessibilityRole="button" accessibilityLabel="Add bookmark at the current time"
          style={{ height: 44, paddingHorizontal: space.lg, borderRadius: radius.pill, backgroundColor: c.primary, flexDirection: 'row', alignItems: 'center', gap: 6 }}>
          <Ionicons name="bookmark" size={18} color={c.primaryText} />
          <Text style={{ color: c.primaryText, fontWeight: '700' }}>Add</Text>
        </Pressable>
      </View>
      {list.length === 0 ? <Text style={{ ...type.caption, color: c.faint }}>Tap Add to save the current spot.</Text> : null}
      {list.map((m) => (
        <View key={m.id} style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm, borderBottomWidth: 1, borderBottomColor: c.border, paddingVertical: space.sm }}>
          <Pressable onPress={() => seekToMs(m.positionMs)} accessibilityRole="button" accessibilityLabel={`Jump to ${spokenDuration(m.positionMs)}${m.note ? `, ${m.note}` : ''}`} style={{ flex: 1, gap: 2 }}>
            <Text style={{ ...type.body, color: c.primary, fontWeight: '700', fontVariant: ['tabular-nums'] }}>{formatClock(m.positionMs)}</Text>
            {m.note ? <Text numberOfLines={2} style={{ ...type.caption, color: c.muted }}>{m.note}</Text> : null}
          </Pressable>
          <Pressable onPress={() => deleteAudioBookmark(bookId, m.id)} hitSlop={10} accessibilityRole="button" accessibilityLabel={`Delete bookmark at ${spokenDuration(m.positionMs)}`}>
            <Ionicons name="trash-outline" size={20} color={c.faint} />
          </Pressable>
        </View>
      ))}
    </Section>
  )
}
