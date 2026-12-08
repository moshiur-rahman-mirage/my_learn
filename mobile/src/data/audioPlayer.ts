import { AppState } from 'react-native'
import { File, FileMode, Paths, Directory } from 'expo-file-system'
import { createAudioPlayer, setAudioModeAsync, type AudioPlayer, type AudioStatus } from 'expo-audio'
import { create } from 'zustand'
import { bookById, bookFile, loadLibrary, setFinished, updateBook, useLibrary } from '@/data/books'
import { creditMs, loadReadingTime } from '@/data/readingTime'
import {
  addAudioMark, fractionOf, normalizeSpeed, removeAudioMark, resumePositionMs, SKIP_BACK_MS, SKIP_FORWARD_MS, shouldSavePosition,
  skipPosition, sleepExpired, speedFor, startSleep, type SleepOption, type SleepTimer,
} from '@/domain/audio'
import { touch, type Session } from '@/domain/readingTime'
import { readMp4Chapters, type AudioChapter } from '@/domain/audioChapters'
import { onAudioTaken, takeAudio } from '@/platform/audioFocus'

/**
 * The one audiobook player of the app. The Player screen and the mini-player are only views on this
 * store, so playback survives navigation. The audio is streamed from the file by the native player
 * (nothing is read into JS memory); status events arrive at 4 Hz.
 */
interface AudioState {
  bookId: string | null
  title: string
  author: string
  /** the file is loaded and ready */
  ready: boolean
  playing: boolean
  positionMs: number
  durationMs: number
  speed: number
  sleep: SleepTimer
  /** which sleep chip was picked (null = off) */
  sleepOpt: SleepOption
  /** chapter list read from the file (empty when it has none) */
  chapters: AudioChapter[]
  error: string | null
}
const IDLE: AudioState = { bookId: null, title: '', author: '', ready: false, playing: false, positionMs: 0, durationMs: 0, speed: 1, sleep: null, sleepOpt: null, chapters: [], error: null }
export const useAudio = create<AudioState>(() => IDLE)

// ----- module state (one player at a time) -----
let player: AudioPlayer | null = null
let subscription: { remove(): void } | null = null
let appSub: { remove(): void } | null = null
let sleepTimerId: ReturnType<typeof setInterval> | null = null
let lastSaveAt = 0
let wasPlaying = false
let initialSeekDone = false
let wantPlay = false
let played = false // played since loading: a finished book is then listened to again
let moved = false // played or sought since loading: only then is the saved position ours to change
let startMs = 0
let session: Session = { last: null }
let modeSet = false
let globalSpeed = 1
/** Bumped by every loadAudio, so a slower, older load gives up instead of leaving a second player behind. */
let loadToken = 0

const prefsFile = () => new File(Paths.document, 'books', 'audio-prefs.json')
async function loadPrefs(): Promise<void> {
  try {
    const f = prefsFile()
    if (f.exists) globalSpeed = normalizeSpeed((JSON.parse(await f.text()) as { speed?: unknown }).speed, 1)
  } catch { /* keep 1x */ }
}
function savePrefs(): void {
  try {
    new Directory(Paths.document, 'books').create({ intermediates: true, idempotent: true })
    const f = prefsFile()
    if (!f.exists) f.create({ intermediates: true })
    void f.write(JSON.stringify({ speed: globalSpeed })).catch(() => undefined)
  } catch { /* a preference is not worth an error */ }
}
/** The last speed chosen for any audiobook (new books start at it). */
export const getGlobalSpeed = () => globalSpeed

/** Saves where we are. Immediately on pause/seek/background/finish, every ~5 s while playing. */
function save(extra: { finished?: boolean } = {}): void {
  const s = useAudio.getState()
  if (!s.bookId || !s.ready) return
  lastSaveAt = Date.now()
  if (extra.finished) {
    void updateBook(s.bookId, { positionMs: s.durationMs, fraction: 1, finishedAt: lastSaveAt, openedAt: lastSaveAt, lastListenedAt: lastSaveAt })
    return
  }
  // just opening a book (position = resume point minus the 5 s rewind) must not overwrite the saved spot
  if (!moved) return
  const live = player && s.playing ? Math.round(player.currentTime * 1000) : s.positionMs
  void updateBook(s.bookId, {
    positionMs: Math.round(live), fraction: fractionOf(live, s.durationMs), openedAt: lastSaveAt, lastListenedAt: lastSaveAt, ...(played ? { finishedAt: undefined } : {}),
  })
}
export const savePosition = () => save()

function lockScreen(): void {
  const s = useAudio.getState()
  if (!player || !s.bookId) return
  try {
    player.setActiveForLockScreen(true, { title: s.title, artist: s.author || 'Audiobook', albumTitle: s.author ? undefined : 'Audiobooks' }, {
      showSeekForward: true, showSeekBackward: true, seekForwardIntervalSeconds: SKIP_FORWARD_MS / 1000, seekBackwardIntervalSeconds: SKIP_BACK_MS / 1000,
    })
  } catch { /* controls are a bonus; playback still works */ }
}

function onStatus(st: AudioStatus): void {
  const s = useAudio.getState()
  if (!player || !s.bookId) return
  const now = Date.now()
  if (st.isLoaded && !initialSeekDone) {
    initialSeekDone = true
    const durationMs = Math.round(st.duration * 1000)
    useAudio.setState({ ready: true, durationMs, positionMs: startMs, error: null })
    const known = bookById(s.bookId)?.durationMs ?? 0
    if (durationMs > 0 && Math.abs(known - durationMs) > 1000) void updateBook(s.bookId, { durationMs })
    const go = () => { if (wantPlay && player) { takeAudio('audiobook'); player.play(); lockScreen() } }
    if (startMs > 0) void player.seekTo(startMs / 1000).then(go, go)
    else go()
    return
  }
  if (!initialSeekDone) {
    if (st.error) useAudio.setState({ error: st.error })
    return
  }
  const positionMs = Math.round(st.currentTime * 1000)
  const durationMs = st.duration > 0 ? Math.round(st.duration * 1000) : s.durationMs
  if (st.playing) {
    played = true
    moved = true
    const prev = session.last
    const ms = touch(session, now)
    if (ms > 0 && prev != null) creditMs(s.bookId, prev, ms) // “Read today” counts listening
  } else session.last = null
  useAudio.setState({ playing: st.playing, positionMs, durationMs, error: st.error ?? null })
  if (st.didJustFinish) {
    const sleep = useAudio.getState().sleep
    if (sleep) clearSleep()
    useAudio.setState({ playing: false, positionMs: durationMs })
    save({ finished: true })
  } else if (wasPlaying && !st.playing) save() // paused by us, the lock screen, a call or unplugged headphones
  else if (st.playing && shouldSavePosition(lastSaveAt, now)) save()
  wasPlaying = st.playing && !st.didJustFinish
  if (st.playing && sleepExpired(useAudio.getState().sleep, now)) pauseForSleep()
}

function pauseForSleep(): void {
  clearSleep()
  player?.pause()
}

function clearSleep(): void {
  if (sleepTimerId) clearInterval(sleepTimerId)
  sleepTimerId = null
  useAudio.setState({ sleep: null, sleepOpt: null })
}

function teardown(): void {
  if (sleepTimerId) clearInterval(sleepTimerId)
  sleepTimerId = null
  subscription?.remove()
  subscription = null
  if (player) {
    try { player.clearLockScreenControls() } catch { /* ignore */ }
    try { player.pause() } catch { /* ignore */ }
    try { player.remove() } catch { /* ignore */ }
  }
  player = null
  wasPlaying = false
  initialSeekDone = false
  moved = false
  session = { last: null }
}

/** Loads an audiobook into the player (resuming 5 s before where it stopped) and optionally starts it. */
export async function loadAudio(bookId: string, play = false): Promise<void> {
  const cur = useAudio.getState()
  if (cur.bookId === bookId && player) {
    if (play && !cur.playing) togglePlay()
    return
  }
  const mine = ++loadToken
  if (!useLibrary.getState().loaded) await loadLibrary()
  void loadReadingTime()
  await loadPrefs()
  if (mine !== loadToken) return // another book was opened meanwhile
  const book = bookById(bookId)
  if (!book || book.format !== 'audio') return
  if (useAudio.getState().bookId || player) unloadAudio()
  if (!modeSet) {
    modeSet = true
    try {
      // 'doNotMix' gives us audio focus, so a call or another player pauses us; required for the lock screen controls
      await setAudioModeAsync({ playsInSilentMode: true, shouldPlayInBackground: true, interruptionMode: 'doNotMix', allowsRecording: false, shouldRouteThroughEarpiece: false })
    } catch { modeSet = false }
  }
  if (!appSub) appSub = AppState.addEventListener('change', (st) => { if (st !== 'active') save() })
  startMs = resumePositionMs(book.positionMs ?? 0, book.durationMs ?? 0, !!book.finishedAt)
  wantPlay = play
  played = false
  moved = false
  const speed = speedFor(book.speed, globalSpeed)
  useAudio.setState({
    ...IDLE, bookId, title: book.title || book.fileName, author: book.author, positionMs: startMs, durationMs: book.durationMs ?? 0, speed,
  })
  try {
    player = createAudioPlayer({ uri: bookFile(book).uri }, { updateInterval: 250, keepAudioSessionActive: true })
    player.shouldCorrectPitch = true
    player.setPlaybackRate(speed)
    subscription = player.addListener('playbackStatusUpdate', onStatus)
    lastSaveAt = Date.now()
    lockScreen()
    void loadChapters(bookId, book)
  } catch (e) {
    useAudio.setState({ error: e instanceof Error ? e.message : 'The audio file could not be opened.' })
  }
}

/** Reads the chapter list in the background; a book without chapters just has an empty list. */
async function loadChapters(bookId: string, book: NonNullable<ReturnType<typeof bookById>>): Promise<void> {
  try {
    if (!/\.(m4b|m4a|mp4|aac)$/i.test(book.fileName)) return
    const file = bookFile(book)
    const h = file.open(FileMode.ReadOnly)
    let list: AudioChapter[]
    try {
      list = await readMp4Chapters(async (offset, length) => { h.offset = offset; return h.readBytes(length) }, file.size)
    } finally { try { h.close() } catch { /* already closed */ } }
    if (useAudio.getState().bookId === bookId) useAudio.setState({ chapters: list })
  } catch { /* chapters are a bonus */ }
}

export function togglePlay(): void {
  const s = useAudio.getState()
  if (!player || !s.ready) { wantPlay = !wantPlay; return }
  if (s.playing) { player.pause(); return }
  const atEnd = s.durationMs > 0 && s.positionMs >= s.durationMs - 1000
  if (atEnd) void player.seekTo(0).then(() => player?.play())
  else player.play()
  takeAudio('audiobook')
  lockScreen()
}

export function pauseAudio(): void {
  if (player && useAudio.getState().playing) player.pause()
}

export function seekToMs(ms: number): void {
  const s = useAudio.getState()
  if (!player || !s.ready) return
  const target = skipPosition(ms, 0, s.durationMs)
  moved = true
  useAudio.setState({ positionMs: target })
  void player.seekTo(target / 1000).then(() => save())
}

export function skipAudio(deltaMs: number): void {
  const s = useAudio.getState()
  const now = player ? Math.round(player.currentTime * 1000) : s.positionMs
  seekToMs(skipPosition(now, deltaMs, s.durationMs))
}
export const skipBack = () => skipAudio(-SKIP_BACK_MS)
export const skipForward = () => skipAudio(SKIP_FORWARD_MS)

export function setAudioSpeed(speed: number): void {
  const sp = normalizeSpeed(speed, 1)
  globalSpeed = sp
  savePrefs()
  const id = useAudio.getState().bookId
  if (!id) return
  player?.setPlaybackRate(sp)
  useAudio.setState({ speed: sp })
  void updateBook(id, { speed: sp })
}

export function setSleepTimer(opt: SleepOption): void {
  if (sleepTimerId) clearInterval(sleepTimerId)
  sleepTimerId = null
  const sleep = startSleep(opt, Date.now())
  useAudio.setState({ sleep, sleepOpt: sleep ? opt : null })
  if (sleep?.kind === 'timer') {
    sleepTimerId = setInterval(() => { if (sleepExpired(useAudio.getState().sleep, Date.now())) pauseForSleep() }, 1000)
  }
}

/** Bookmarks the current spot; returns the new mark's id (or the one already within a second of it). */
export function addAudioBookmark(note: string): string | null {
  const s = useAudio.getState()
  const book = s.bookId ? bookById(s.bookId) : undefined
  if (!book) return null
  const pos = player ? Math.round(player.currentTime * 1000) : s.positionMs
  const now = Date.now()
  const list = addAudioMark(book.audioMarks ?? [], pos, note, now)
  void updateBook(book.id, { audioMarks: list })
  return (list.find((m) => m.at === now) ?? list.find((m) => Math.abs(m.positionMs - pos) < 1000))?.id ?? null
}
/** Changes the note of a bookmark (empty clears it). */
export function setAudioBookmarkNote(bookId: string, markId: string, note: string): void {
  const book = bookById(bookId)
  if (!book) return
  const clean = note.trim().slice(0, 500)
  void updateBook(bookId, { audioMarks: (book.audioMarks ?? []).map((m) => (m.id === markId ? { ...m, note: clean } : m)) })
}
export function deleteAudioBookmark(bookId: string, markId: string): void {
  const book = bookById(bookId)
  if (book) void updateBook(bookId, { audioMarks: removeAudioMark(book.audioMarks ?? [], markId) })
}

/** Stops and releases the player (saves the position first). */
export function unloadAudio(): void {
  save()
  teardown()
  useAudio.setState(IDLE)
}

/** Unloads the player if it holds this book (call before deleting the book). */
export function unloadIfCurrent(bookId: string): void {
  if (useAudio.getState().bookId === bookId) {
    teardown()
    useAudio.setState(IDLE)
  }
}

export async function finishAudio(): Promise<void> {
  const id = useAudio.getState().bookId
  if (!id) return
  teardown()
  useAudio.setState(IDLE)
  await setFinished(id, true)
}

// read-aloud starting pauses the audiobook (it keeps its place)
onAudioTaken('audiobook', pauseAudio)
