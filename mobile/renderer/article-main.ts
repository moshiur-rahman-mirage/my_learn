// Runs inside the hidden extractor WebView (assets/renderer/article-extractor.html, built by
// `npm run article-extractor`). The page is parsed with DOMParser, which is inert: its scripts never run
// and its images and styles are never fetched. Readability picks the article, then the shared converter
// turns it into safe Markdown.
import { Readability } from '@mozilla/readability'
import { extractArticle } from '../src/article/extract'

declare global {
  interface Window {
    ReactNativeWebView?: { postMessage(s: string): void }
    extractArticle: (req: { id: number; b64: string; charset: string; url: string; maxChars: number }) => void
  }
}

const post = (m: object) => window.ReactNativeWebView?.postMessage(JSON.stringify(m))

function decode(b64: string, charset: string): string {
  const bin = atob(b64)
  const bytes = new Uint8Array(bin.length)
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i)
  try {
    return new TextDecoder(charset).decode(bytes)
  } catch {
    return new TextDecoder('utf-8').decode(bytes)
  }
}

window.extractArticle = (req) => {
  try {
    const doc = new DOMParser().parseFromString(decode(req.b64, req.charset), 'text/html')
    const base = doc.createElement('base')
    base.href = req.url
    doc.head.prepend(base)
    const article = extractArticle(
      doc as never,
      req.url,
      Readability as never,
      (html) => new DOMParser().parseFromString(html, 'text/html').body as never,
      { maxChars: req.maxChars },
    )
    post({ type: 'result', id: req.id, article })
  } catch (e) {
    post({ type: 'error', id: req.id, message: e instanceof Error ? e.message : String(e) })
  }
}

post({ type: 'ready' })
