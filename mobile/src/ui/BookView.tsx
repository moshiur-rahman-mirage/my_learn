import { useCallback, useEffect, useImperativeHandle, useLayoutEffect, useMemo, useRef, useState, type ComponentType, type Ref } from 'react'
import { ActivityIndicator, Linking, View } from 'react-native'
import { Asset } from 'expo-asset'
import { File } from 'expo-file-system'
import { WebView as RNWebView } from 'react-native-webview'
import type { AndroidWebViewProps, WebViewMessageEvent } from 'react-native-webview/lib/WebViewTypes'
import { bookFile, type Book } from '@/data/books'
import { bytesToBase64 } from '@/domain/base64'
import { clampChunk, coverBase64 } from '@/domain/bookSafety'

/**
 * The e-book engine (foliate-js, bundled into assets/renderer/book-viewer.html) in a WebView.
 * The app streams the book file to it in chunks; the viewer reports title, contents, position and taps.
 */
export interface BookSettings {
  bg: string
  fg: string
  link: string
  dark: boolean
  px: number
  lineHeight: number
  font: 'serif' | 'sans' | 'mono' | 'book'
  justify: boolean
  /** PDF: crop white margins ('on' | 'off') */
  crop?: 'on' | 'off'
  margin: 'narrow' | 'normal' | 'wide'
  flow: 'paginated' | 'scrolled'
}
export interface TocEntry { label: string; href: string; level: number }
export interface BookLoaded { title: string; author: string; toc: TocEntry[]; cover: string | null; fixed: boolean; pdf: boolean }
export interface BookLocation { fraction: number; cfi: string | null; label: string | null; page: number | null; total: number | null }

export interface SearchHit { cfi: string; label: string; pre: string; match: string; post: string }

export interface BookViewHandle {
  /** Searches the whole book; hits arrive through onSearch. */
  search: (id: number, query: string) => void
  cancelSearch: () => void
  /** Removes the search highlights from the page. */
  clearSearch: () => void
  goToCfi: (cfi: string) => void
  next: () => void
  prev: () => void
  goToFraction: (fraction: number) => void
  goToHref: (href: string) => void
  /** Asks for the text of the section on screen (advance: the one after it). The answer arrives in onText. */
  requestText: (id: number, advance: boolean) => void
  /** Sends the saved highlights to the page (draws new ones, removes the others). */
  setHighlights: (list: { cfi: string; color: string }[]) => void
  clearSelection: () => void
}

interface WebViewRef {
  injectJavaScript: (script: string) => void
}

/** Same typing workaround as NoteView: the package's intersected platform props reduce to `never`. */
const WebView = RNWebView as unknown as ComponentType<AndroidWebViewProps & { ref?: Ref<WebViewRef> }>

const BASE_URL = 'https://book.local/'

let viewerHtml: Promise<string> | null = null

/** The viewer page's text (a real origin is needed for its blob iframes, so it is not loaded from file://). */
function loadViewer(): Promise<string> {
  viewerHtml ??= (async () => {
    const asset = Asset.fromModule(require('../../assets/renderer/book-viewer.html'))
    await asset.downloadAsync()
    if (!asset.localUri) throw new Error('Book viewer asset is missing')
    return new File(asset.localUri).text()
  })()
  viewerHtml.catch(() => {
    viewerHtml = null
  })
  return viewerHtml
}

type Handle = ReturnType<File['open']>

const s = (v: unknown, max = 500) => (typeof v === 'string' ? v.slice(0, max) : '')

/** Only well-formed contents entries from the WebView (labels/hrefs are plain strings). */
function cleanToc(v: unknown): TocEntry[] {
  if (!Array.isArray(v)) return []
  const out: TocEntry[] = []
  for (const t of v.slice(0, 5000)) {
    if (t && typeof t.href === 'string') out.push({ label: s(t.label, 300), href: t.href.slice(0, 1000), level: Math.max(0, Math.min(8, Number(t.level) || 0)) })
  }
  return out
}

function cleanHits(v: unknown): SearchHit[] {
  if (!Array.isArray(v)) return []
  const out: SearchHit[] = []
  for (const h of v.slice(0, 300)) {
    if (h && typeof h.cfi === 'string') out.push({ cfi: h.cfi.slice(0, 1000), label: s(h.label, 200), pre: s(h.pre, 200), match: s(h.match, 300), post: s(h.post, 300) })
  }
  return out
}

export function BookView({
  book, settings, ref, onLoaded, onRelocate, onTap, onText, onSearch, onError, onLoading, onSelect,
}: {
  book: Book
  settings: BookSettings
  ref?: Ref<BookViewHandle>
  onLoaded?: (info: BookLoaded) => void
  onRelocate?: (loc: BookLocation) => void
  /** x: where on the screen, 0 (left) .. 1 (right) */
  onTap?: (x: number) => void
  onText?: (id: number, text: string | null) => void
  onSearch?: (id: number, hits: SearchHit[], progress: number, done: boolean) => void
  onError?: (message: string) => void
  /** text selected in the page (cfi null: selection cleared) */
  onSelect?: (cfi: string | null, text: string) => void
  /** 0..1 while the file streams into the viewer */
  onLoading?: (value: number) => void
}) {
  const web = useRef<WebViewRef>(null)
  const [html, setHtml] = useState<string | null>(null)
  const [ready, setReady] = useState(false)
  const handle = useRef<Handle | null>(null)
  const settingsRef = useRef(settings)
  useLayoutEffect(() => { settingsRef.current = settings })
  // where to reopen: read once, so saving progress while reading doesn't reopen the book
  const startCfi = useRef(book.cfi)
  const startFraction = useRef(book.fraction)
  const cb = useRef({ onLoaded, onRelocate, onTap, onText, onSearch, onError, onLoading, onSelect })
  useLayoutEffect(() => { cb.current = { onLoaded, onRelocate, onTap, onText, onSearch, onError, onLoading, onSelect } })

  useEffect(() => {
    let alive = true
    loadViewer().then(
      (h) => alive && setHtml(h),
      (e) => alive && cb.current.onError?.(e instanceof Error ? e.message : String(e)),
    )
    return () => {
      alive = false
    }
  }, [])

  const mounted = useRef(true)
  useEffect(() => {
    mounted.current = true
    return () => {
      mounted.current = false
    }
  }, [])

  useEffect(() => () => {
    try {
      handle.current?.close()
    } catch {
      // already closed
    }
    handle.current = null
  }, [])

  const run = (js: string) => web.current?.injectJavaScript(`${js}; true;`)

  // re-send the look whenever it changes (a changed value, not a new object)
  const settingsKey = JSON.stringify(settings)
  useEffect(() => {
    if (ready) run(`window.applySettings(${settingsKey})`)
  }, [ready, settingsKey])

  useImperativeHandle(ref, () => ({
    search: (id: number, query: string) => run(`window.searchBook(${id}, ${JSON.stringify(query)})`),
    cancelSearch: () => run(`window.searchCancel()`),
    clearSearch: () => run(`window.searchClear()`),
    goToCfi: (cfi: string) => run(`window.nav('cfi', ${JSON.stringify(cfi)})`),
    next: () => run(`window.nav('next')`),
    prev: () => run(`window.nav('prev')`),
    goToFraction: (f: number) => run(`window.nav('fraction', ${JSON.stringify(f)})`),
    goToHref: (href: string) => run(`window.nav('href', ${JSON.stringify(href)})`),
    requestText: (id: number, advance: boolean) => run(`window.sectionText(${id}, ${advance})`),
    setHighlights: (list) => run(`window.hlSet(${JSON.stringify(list)})`),
    clearSelection: () => run(`window.selectionClear()`),
  }), [])

  const serveChunk = async (rawOffset: unknown, rawLength: unknown) => {
    try {
      const file = bookFile(book)
      // never trust the WebView: offset/length must be integers inside the file
      const req = clampChunk(rawOffset, rawLength, file.size ?? book.size)
      if (!req) throw new Error('The book viewer asked for a bad part of the file')
      handle.current ??= file.open()
      const h = handle.current
      h.offset = req.offset
      const bytes = await h.readBytes(req.length)
      if (!mounted.current) return
      // the base64 string lives only inside this script; nothing here keeps it
      run(`window.__chunk(${req.offset}, ${JSON.stringify(bytesToBase64(bytes))})`)
    } catch (e) {
      cb.current.onError?.(e instanceof Error ? e.message : String(e))
    }
  }

  const onMessage = (e: WebViewMessageEvent) => {
    let msg: Record<string, any>
    try {
      const raw = e.nativeEvent.data
      if (typeof raw !== 'string' || raw.length > 4_000_000) return
      const parsed = JSON.parse(raw)
      if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed) || typeof parsed.type !== 'string') return
      msg = parsed
    } catch {
      return
    }
    switch (msg.type) {
      case 'ready':
        try {
          handle.current?.close() // a reloaded viewer starts reading from the top again
        } catch {
          // already closed
        }
        handle.current = null
        setReady(true)
        run(`window.openBook(${JSON.stringify({ name: book.fileName, size: book.size, cfi: startCfi.current, fraction: startFraction.current, settings: settingsRef.current })})`)
        break
      case 'chunk':
        void serveChunk(msg.offset, msg.length)
        break
      case 'loading':
        cb.current.onLoading?.(Number(msg.value) || 0)
        break
      case 'loaded':
        cb.current.onLoaded?.({
          title: String(msg.title ?? ''), author: String(msg.author ?? ''), toc: cleanToc(msg.toc),
          cover: typeof msg.cover === 'string' && coverBase64(msg.cover) ? msg.cover : null, fixed: !!msg.fixed, pdf: !!msg.pdf,
        })
        break
      case 'relocate':
        cb.current.onRelocate?.({
          fraction: Math.min(1, Math.max(0, Number(msg.fraction) || 0)), cfi: typeof msg.cfi === 'string' ? msg.cfi : null,
          label: typeof msg.label === 'string' ? msg.label : null,
          page: typeof msg.page === 'number' ? msg.page : null, total: typeof msg.total === 'number' ? msg.total : null,
        })
        break
      case 'tap':
        cb.current.onTap?.(Number(msg.x))
        break
      case 'link':
        if (typeof msg.href === 'string' && /^https?:/i.test(msg.href)) void Linking.openURL(msg.href)
        break
      case 'text':
        cb.current.onText?.(Number(msg.id), typeof msg.text === 'string' ? msg.text : null)
        break
      case 'search':
        cb.current.onSearch?.(Number(msg.id), cleanHits(msg.hits), Number(msg.progress) || 0, !!msg.done)
        break
      case 'select':
        cb.current.onSelect?.(typeof msg.cfi === 'string' ? msg.cfi : null, String(msg.text ?? ''))
        break
      case 'error':
        cb.current.onError?.(String(msg.message ?? 'Could not open this book'))
        break
    }
  }

  // the page only changes with the look's background: position updates re-render this component but not the WebView
  const onMessageRef = useRef(onMessage)
  useLayoutEffect(() => { onMessageRef.current = onMessage })
  const stableMessage = useCallback((e: WebViewMessageEvent) => onMessageRef.current(e), [])
  const source = useMemo(() => ({ html: html ?? '', baseUrl: BASE_URL }), [html])
  const bg = settings.bg
  const webview = useMemo(
    () => (
    <WebView
      ref={web}
      source={source}
      // the viewer page (https://book.local) and its blob/data frames only; anything else never loads
      originWhitelist={['https://book.local*', 'about:blank', 'blob:*', 'data:*']}
      javaScriptEnabled
      domStorageEnabled
      allowFileAccess={false}
      allowFileAccessFromFileURLs={false}
      allowUniversalAccessFromFileURLs={false}
      mixedContentMode="never"
      geolocationEnabled={false}
      cacheEnabled={false}
      thirdPartyCookiesEnabled={false}
      saveFormDataDisabled
      javaScriptCanOpenWindowsAutomatically={false}
      onMessage={stableMessage}
      // only the viewer itself (and its blob/data frames) may load; links go through onMessage
      onShouldStartLoadWithRequest={(req) =>
        req.url === 'about:blank' || req.url.startsWith('blob:') || req.url.startsWith('data:') || req.url.startsWith(BASE_URL)}
      style={{ backgroundColor: bg }}
      containerStyle={{ backgroundColor: bg }}
      setSupportMultipleWindows={false}
      textZoom={100}
    />
    ),
    [source, stableMessage, bg],
  )

  if (!html) return <ActivityIndicator style={{ flex: 1 }} />
  return <View style={{ flex: 1 }}>{webview}</View>
}
