import { useEffect, useImperativeHandle, useMemo, useRef, useState, type ComponentType, type Ref } from 'react'
import { ActivityIndicator, Linking, PixelRatio, View, useColorScheme } from 'react-native'
import { Asset } from 'expo-asset'
import { File } from 'expo-file-system'
import { WebView as RNWebView } from 'react-native-webview'
import type { AndroidWebViewProps, WebViewMessageEvent } from 'react-native-webview/lib/WebViewTypes'
import type { NoteFormat } from '@/domain/types'
import type { HlMark } from '@/domain/highlights'
import { usePrefs } from '@/state/prefs'

/**
 * Shows a note exactly as the desktop does: the desktop's own Markdown renderer (marked,
 * highlight.js, KaTeX, Mermaid) bundled into assets/renderer/note-viewer.html and run in a
 * WebView, fully offline. Sizes itself to the note, so it sits inside a ScrollView.
 */
export interface NoteViewHandle {
  /** Converts rich-text HTML to Markdown with the desktop's converter. */
  toMarkdown: (html: string) => Promise<string>
  /** Drops the text selection in the page. */
  clearSelection: () => void
}

/** Text the reader selected in the page, with a little text around it so it can be found again. */
export interface PageSelection {
  text: string
  before: string
  after: string
}

/** What we call on the WebView instance. */
interface WebViewRef {
  injectJavaScript: (script: string) => void
}

/**
 * The package types WebView with iOS & Android & Windows props intersected, which TypeScript 6
 * reduces to `never`. This app is Android-only, so type it with the Android props (same runtime
 * component: Metro resolves WebView.android.js).
 */
const WebView = RNWebView as unknown as ComponentType<AndroidWebViewProps & { ref?: Ref<WebViewRef> }>

let viewerUri: Promise<string> | null = null

/** The viewer's local file:// address (the asset is copied out of the app bundle once). */
function loadViewer(): Promise<string> {
  viewerUri ??= (async () => {
    const asset = Asset.fromModule(require('../../assets/renderer/note-viewer.html'))
    await asset.downloadAsync()
    if (!asset.localUri) throw new Error('Note viewer asset is missing')
    return asset.localUri
  })()
  viewerUri.catch(() => {
    viewerUri = null
  })
  return viewerUri
}

let mermaidSource: Promise<string> | null = null

/** Mermaid's script (a separate asset), read only when a note first shows a diagram. */
function loadMermaid(): Promise<string> {
  mermaidSource ??= (async () => {
    const asset = Asset.fromModule(require('../../assets/renderer/mermaid.html'))
    await asset.downloadAsync()
    if (!asset.localUri) throw new Error('Diagram engine asset is missing')
    return new File(asset.localUri).text()
  })()
  mermaidSource.catch(() => {
    mermaidSource = null
  })
  return mermaidSource
}

export function NoteView({
  content, format, names, onWikiLink, ref, minHeight = 40, mode = 'embedded', onProgress, onTap, highlights, onSelection, onHighlightTap,
}: {
  content: string
  format: NoteFormat
  /** wikiKey()s of the plan's item names, so [[links]] to missing items look different */
  names: string[]
  onWikiLink?: (target: string) => void
  ref?: Ref<NoteViewHandle>
  minHeight?: number
  /** 'page': fills its parent and scrolls itself (the reader); 'preview': a page in a small box
   * (Settings), without the room the reader keeps for its bars; 'embedded': sized to the note */
  mode?: 'embedded' | 'page' | 'preview'
  /** page mode: how far through the note (0..1) */
  onProgress?: (fraction: number) => void
  /** a tap on the text (not on a link) */
  onTap?: () => void
  /** highlights to draw over the text (page mode) */
  highlights?: HlMark[]
  /** text selected in the page (null: nothing selected any more) */
  onSelection?: (selection: PageSelection | null) => void
  /** a tap on a highlight */
  onHighlightTap?: (id: string) => void
}) {
  const dark = useColorScheme() === 'dark'
  const font = usePrefs((s) => s.readingFont)
  const textScale = usePrefs((s) => s.textScale)
  const lineHeight = usePrefs((s) => s.lineHeight)
  const readingTheme = usePrefs((s) => s.readingTheme)
  const web = useRef<WebViewRef>(null)
  const [uri, setUri] = useState<string | null>(null)
  const [ready, setReady] = useState(false)
  const [height, setHeight] = useState(minHeight)
  const pending = useRef<{ resolve: (md: string) => void; reject: (error: Error) => void } | null>(null)

  useEffect(() => {
    let alive = true
    loadViewer().then((u) => alive && setUri(u)).catch(() => undefined)
    return () => {
      alive = false
    }
  }, [])

  useEffect(() => () => {
    pending.current?.reject(new Error('The note viewer closed before conversion finished.'))
    pending.current = null
  }, [])

  // compared by value: a reload hands over an equal but new array, which mustn't re-render the note
  const namesKey = names.join('\u0000')
  // (re)render whenever the note or theme changes
  useEffect(() => {
    if (!ready) return
    const names = namesKey ? namesKey.split('\u0000') : []
    const payload = JSON.stringify({
      content, format, dark, names, mode, font, lineHeight,
      fontScale: PixelRatio.getFontScale() * (mode !== 'embedded' ? textScale : Math.min(textScale, 1.15)),
      // embedded notes sit on the app's cards, so only the reader (and its preview) paints a reading background
      readingTheme: mode !== 'embedded' ? readingTheme : 'auto',
    })
    web.current?.injectJavaScript(`window.renderNote(${payload}); true;`)
  }, [ready, content, format, dark, namesKey, mode, font, textScale, lineHeight, readingTheme])

  // highlights are painted after every (re)render of the note, so send them whenever either changes
  const marksKey = JSON.stringify(highlights ?? [])
  useEffect(() => {
    if (ready) web.current?.injectJavaScript(`window.setHighlights(${marksKey}); true;`)
  }, [ready, marksKey, content, format, dark, font, textScale, lineHeight, readingTheme])

  useImperativeHandle(ref, () => ({
    clearSelection: () => web.current?.injectJavaScript('window.clearSelection(); true;'),
    toMarkdown: (html: string) =>
      new Promise<string>((resolve, reject) => {
        if (!web.current) {
          reject(new Error('The note viewer is not ready to convert this note.'))
          return
        }
        pending.current?.reject(new Error('A newer note conversion replaced this request.'))
        pending.current = { resolve, reject }
        web.current.injectJavaScript(`window.convertToMarkdown(${JSON.stringify(html)}); true;`)
      }),
  }), [])

  const onMessage = (e: WebViewMessageEvent) => {
    let msg: { type: string; value?: unknown; target?: string; href?: string; text?: unknown; before?: unknown; after?: unknown; id?: unknown }
    try {
      msg = JSON.parse(e.nativeEvent.data)
    } catch {
      return
    }
    if (msg.type === 'ready') setReady(true)
    else if (msg.type === 'needMermaid') {
      loadMermaid().then((src) => web.current?.injectJavaScript(`${src}
;true;`)).catch(() => {})
    }
    else if (msg.type === 'height' && typeof msg.value === 'number') setHeight(Math.max(minHeight, msg.value))
    else if (msg.type === 'progress' && typeof msg.value === 'number') onProgress?.(msg.value)
    else if (msg.type === 'tap') onTap?.()
    else if (msg.type === 'selection') {
      const text = typeof msg.text === 'string' ? msg.text.slice(0, 2000) : ''
      onSelection?.(text.trim() ? { text, before: typeof msg.before === 'string' ? msg.before.slice(-40) : '', after: typeof msg.after === 'string' ? msg.after.slice(0, 40) : '' } : null)
    }
    else if (msg.type === 'highlight' && typeof msg.id === 'string') onHighlightTap?.(msg.id.slice(0, 40))
    else if (msg.type === 'wiki' && msg.target) onWikiLink?.(msg.target)
    else if (msg.type === 'link' && msg.href && /^https?:|^mailto:/i.test(msg.href)) void Linking.openURL(msg.href)
    else if (msg.type === 'markdown' && typeof msg.value === 'string') {
      pending.current?.resolve(msg.value)
      pending.current = null
    }
  }

  const source = useMemo(() => (uri ? { uri } : null), [uri])

  if (!uri || !source) return <ActivityIndicator style={{ height: minHeight }} />
  return (
    <View style={mode !== 'embedded' ? { flex: 1 } : { height }}>
      <WebView
        ref={web}
        source={source}
        originWhitelist={['*']}
        allowFileAccess
        javaScriptEnabled
        nestedScrollEnabled
        onMessage={onMessage}
        // only the viewer itself may load; links go through onMessage
        onShouldStartLoadWithRequest={(req) => req.url === uri}
        style={{ backgroundColor: 'transparent' }}
        containerStyle={{ backgroundColor: 'transparent' }}
        setSupportMultipleWindows={false}
        textZoom={100}
      />
    </View>
  )
}
