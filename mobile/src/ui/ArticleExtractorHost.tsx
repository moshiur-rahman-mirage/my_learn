import { useEffect, useRef, useState, type ComponentType, type Ref } from 'react'
import { View } from 'react-native'
import { Asset } from 'expo-asset'
import { WebView as RNWebView } from 'react-native-webview'
import type { AndroidWebViewProps, WebViewMessageEvent } from 'react-native-webview/lib/WebViewTypes'
import type { ExtractRequest } from '@/article/capture'
import { ArticleError } from '@/article/errors'
import type { ExtractedArticle } from '@/article/extract'
import { registerExtractor } from '@/article/extractorBridge'

/** Same typing workaround as NoteView: the package's intersected platform props reduce to never. */
interface WebViewRef {
  injectJavaScript: (script: string) => void
}
const WebView = RNWebView as unknown as ComponentType<AndroidWebViewProps & { ref?: Ref<WebViewRef> }>

const READ_TIMEOUT_MS = 45_000

interface Pending {
  resolve: (a: ExtractedArticle | null) => void
  reject: (e: Error) => void
  timer: ReturnType<typeof setTimeout>
}

let viewerUri: Promise<string> | null = null
function loadExtractor(): Promise<string> {
  viewerUri ??= (async () => {
    const asset = Asset.fromModule(require('../../assets/renderer/article-extractor.html'))
    await asset.downloadAsync()
    if (!asset.localUri) throw new Error('Article reader asset is missing')
    return asset.localUri
  })()
  viewerUri.catch(() => {
    viewerUri = null
  })
  return viewerUri
}

/**
 * An invisible WebView that reads web pages for the Save-article feature (Readability + Markdown
 * converter, bundled offline). The page is only ever parsed as inert data there: no page script runs and
 * no page resource loads. Mounted once near the app root; screens call runExtractor() through the bridge.
 */
export function ArticleExtractorHost() {
  const [uri, setUri] = useState<string | null>(null)
  const web = useRef<WebViewRef>(null)
  const pending = useRef(new Map<number, Pending>())
  const nextId = useRef(1)
  const queue = useRef<Promise<unknown>>(Promise.resolve())

  useEffect(() => {
    let alive = true
    loadExtractor().then((u) => alive && setUri(u), () => undefined)
    return () => {
      alive = false
    }
  }, [])

  useEffect(
    () => () => {
      registerExtractor(null)
      for (const p of pending.current.values()) {
        clearTimeout(p.timer)
        p.reject(new ArticleError('extractor', 'The page reader was closed.'))
      }
      pending.current.clear()
    },
    [],
  )

  const runOne = (req: ExtractRequest) =>
    new Promise<ExtractedArticle | null>((resolve, reject) => {
      const id = nextId.current++
      const timer = setTimeout(() => {
        pending.current.delete(id)
        reject(new ArticleError('extractor', 'Reading the page took too long.'))
      }, READ_TIMEOUT_MS)
      pending.current.set(id, { resolve, reject, timer })
      web.current?.injectJavaScript(`window.extractArticle(${JSON.stringify({ id, ...req })}); true;`)
    })

  // one page at a time: a big page must not starve a second request's timer
  const run = (req: ExtractRequest) => {
    const next = queue.current.then(() => runOne(req), () => runOne(req))
    queue.current = next.catch(() => undefined)
    return next
  }

  const onMessage = (e: WebViewMessageEvent) => {
    let msg: { type: string; id?: number; article?: ExtractedArticle | null; message?: string }
    try {
      msg = JSON.parse(e.nativeEvent.data)
    } catch {
      return
    }
    if (msg.type === 'ready') {
      registerExtractor(run)
      return
    }
    const p = msg.id !== undefined ? pending.current.get(msg.id) : undefined
    if (!p || msg.id === undefined) return
    pending.current.delete(msg.id)
    clearTimeout(p.timer)
    if (msg.type === 'result') p.resolve(msg.article ?? null)
    else p.reject(new ArticleError('extractor', msg.message || 'Could not read this page.'))
  }

  if (!uri) return null
  return (
    <View pointerEvents="none" style={{ position: 'absolute', width: 1, height: 1, opacity: 0, left: 0, top: 0 }} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
      <WebView
        ref={web}
        source={{ uri }}
        originWhitelist={['*']}
        allowFileAccess
        javaScriptEnabled
        onMessage={onMessage}
        onShouldStartLoadWithRequest={(req) => req.url === uri}
        setSupportMultipleWindows={false}
        javaScriptCanOpenWindowsAutomatically={false}
      />
    </View>
  )
}
