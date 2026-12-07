/**
 * The note viewer that runs inside the app's WebView. It uses the DESKTOP's own renderer
 * (frontend/src/lib/markdown.ts and diagrams.ts), so a note looks the same on both devices:
 * GitHub Markdown, highlighted code, KaTeX math, Mermaid diagrams and [[links]].
 * Built into assets/renderer/note-viewer.html by scripts/build-renderer.mjs: no network needed.
 *
 * Messages: the app calls window.renderNote(payload); the page posts
 * {type: 'ready' | 'height' | 'wiki' | 'link' | 'markdown', ...} back through ReactNativeWebView.postMessage.
 */
import DOMPurify from 'dompurify'
import hljs from 'highlight.js/lib/common'
import { htmlToMarkdown, renderMarkdown } from '../../frontend/src/lib/markdown'
import { renderDiagrams } from '../../frontend/src/lib/diagrams'
import { resolveRanges, type HlMark } from '../src/domain/highlights'
import './note.css'

interface Payload {
  content: string
  format: 'HTML' | 'MARKDOWN'
  dark: boolean
  /** wikiKey()s of item names in the plan, to mark [[links]] to missing items */
  names: string[]
  fontScale?: number
  /** reading font family */
  font?: 'sans' | 'serif' | 'mono'
  lineHeight?: number
  /** page background: 'auto' follows dark/light */
  readingTheme?: 'auto' | 'paper' | 'sepia' | 'night'
  /** 'page': the reader, a full-screen scrolling page (reports scroll progress); default: embedded */
  mode?: 'embedded' | 'page' | 'preview'
}

declare global {
  interface Window {
    ReactNativeWebView?: { postMessage(message: string): void }
    renderNote: (p: Payload) => Promise<void>
    convertToMarkdown: (html: string) => void
    setHighlights: (list: HlMark[]) => void
    clearSelection: () => void
  }
}

function post(message: object) {
  window.ReactNativeWebView?.postMessage(JSON.stringify(message))
}

/** Same rule as the app and the server: trimmed, single spaces, lower case. */
function wikiKey(name: string): string {
  return name.trim().replace(/[ \t\n\x0B\f\r]+/g, ' ').toLowerCase()
}

const root = document.getElementById('note')!

window.renderNote = async (p: Payload) => {
  const html = document.documentElement
  const theme = p.readingTheme && p.readingTheme !== 'auto' ? p.readingTheme : p.dark ? 'night' : 'paper'
  html.classList.toggle('dark', theme === 'night')
  html.dataset.theme = theme
  html.dataset.mode = p.mode ?? 'embedded'
  html.dataset.font = p.font ?? 'sans'
  html.style.fontSize = `${(p.mode === 'page' || p.mode === 'preview' ? 17 : 16) * (p.fontScale ?? 1)}px`
  html.style.setProperty('--line-height', String(p.lineHeight ?? 1.65))
  const names = new Set(p.names)
  if (p.format === 'MARKDOWN') {
    root.innerHTML = renderMarkdown(p.content, { wikiExists: (n) => names.has(wikiKey(n)) })
  } else {
    // rich-text notes from the desktop editor: sanitized, code blocks highlighted like Markdown ones
    root.innerHTML = DOMPurify.sanitize(p.content)
    root.querySelectorAll<HTMLElement>('pre code').forEach((code) => {
      const lang = /language-(\S+)/.exec(code.className)?.[1]
      if (lang === 'mermaid') return
      if (lang && hljs.getLanguage(lang)) code.innerHTML = hljs.highlight(code.textContent ?? '', { language: lang }).value
      code.classList.add('hljs')
    })
  }
  paintHighlights()
  reportHeight()
  await renderDiagrams(root)
  reportHeight()
}

/** Rich-text note → Markdown with the desktop's converter (its "switch to Markdown"). */
window.convertToMarkdown = (html: string) => {
  post({ type: 'markdown', value: htmlToMarkdown(html) })
}

// ---- highlights: the app sends the saved ones; they are drawn as <mark class="hl hl-colour"> around the text ----
let marks: HlMark[] = []

function paintHighlights() {
  root.querySelectorAll('mark.hl').forEach((m) => {
    const parent = m.parentNode
    if (!parent) return
    while (m.firstChild) parent.insertBefore(m.firstChild, m)
    parent.removeChild(m)
  })
  root.normalize()
  if (!marks.length) return
  const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT)
  const nodes: Text[] = []
  const starts: number[] = []
  let full = ''
  for (let n = walker.nextNode(); n; n = walker.nextNode()) {
    nodes.push(n as Text)
    starts.push(full.length)
    full += (n as Text).data
  }
  const byId = new Map(marks.map((m) => [m.id, m]))
  // last first: splitting a text node never moves the start of the ones before it
  for (const r of resolveRanges(full, marks).reverse()) {
    const m = byId.get(r.id)!
    for (let i = nodes.length - 1; i >= 0; i--) {
      const ns = starts[i]
      const ne = ns + nodes[i].data.length
      const a = Math.max(r.start, ns)
      const b = Math.min(r.end, ne)
      if (a >= b) continue
      let node = nodes[i]
      if (b - ns < node.data.length) node.splitText(b - ns)
      if (a - ns > 0) node = node.splitText(a - ns)
      const el = document.createElement('mark')
      el.className = `hl hl-${m.color}`
      el.dataset.id = m.id
      if (m.hasNote) el.dataset.note = '1'
      node.parentNode!.insertBefore(el, node)
      el.appendChild(node)
    }
  }
}

window.setHighlights = (list) => {
  marks = Array.isArray(list) ? list : []
  paintHighlights()
  reportHeight()
}

// ---- selection: reports the selected text with a few characters around it, so the app can highlight it or make a card ----
const MAX_SELECTION = 2000
const CONTEXT = 40
let selTimer: number | undefined
document.addEventListener('selectionchange', () => {
  window.clearTimeout(selTimer)
  selTimer = window.setTimeout(() => {
    const sel = window.getSelection()
    if (!sel || sel.isCollapsed || !sel.rangeCount) return post({ type: 'selection', text: '' })
    const range = sel.getRangeAt(0)
    if (!root.contains(range.commonAncestorContainer)) return post({ type: 'selection', text: '' })
    // Range.toString() is the plain concatenation of the text nodes, the same text the highlights are matched against
    const head = document.createRange()
    head.selectNodeContents(root)
    head.setEnd(range.startContainer, range.startOffset)
    const start = head.toString().length
    const full = root.textContent ?? ''
    const end = Math.min(start + range.toString().length, start + MAX_SELECTION)
    const text = full.slice(start, end)
    if (!text.trim()) return post({ type: 'selection', text: '' })
    post({ type: 'selection', text, before: full.slice(Math.max(0, start - CONTEXT), start), after: full.slice(end, end + CONTEXT) })
  }, 300)
})

window.clearSelection = () => {
  window.getSelection()?.removeAllRanges()
}

// taps: [[links]] open the item in the app, web links open in the browser
document.addEventListener('click', (e) => {
  const hl = (e.target as HTMLElement).closest('mark.hl') as HTMLElement | null
  if (hl?.dataset.id && !(e.target as HTMLElement).closest('a')) {
    post({ type: 'highlight', id: hl.dataset.id })
    return
  }
  const a = (e.target as HTMLElement).closest('a')
  if (!a) {
    // a tap on the text itself (not a link, not a checkbox): the reader shows/hides its controls
    if (!(e.target as HTMLElement).closest('input, summary, pre')) post({ type: 'tap' })
    return
  }
  e.preventDefault()
  const wiki = a.getAttribute('data-wiki')
  if (wiki) post({ type: 'wiki', target: wiki })
  else if (a.href) post({ type: 'link', href: a.href })
})

// task-list checkboxes are display-only here
document.addEventListener('change', (e) => {
  const t = e.target as HTMLInputElement
  if (t.type === 'checkbox') t.checked = !t.checked
})

let lastHeight = 0
function reportHeight() {
  const h = Math.ceil(document.documentElement.scrollHeight)
  if (h !== lastHeight) {
    lastHeight = h
    post({ type: 'height', value: h })
  }
}
new ResizeObserver(reportHeight).observe(document.body)

// page mode: how far through the note the reader is (0..1)
let lastProgress = -1
window.addEventListener('scroll', () => {
  const max = document.documentElement.scrollHeight - window.innerHeight
  const p = max <= 0 ? 1 : Math.min(1, Math.max(0, window.scrollY / max))
  if (Math.abs(p - lastProgress) >= 0.01 || p === 1) {
    lastProgress = p
    post({ type: 'progress', value: p })
  }
}, { passive: true })

post({ type: 'ready' })
