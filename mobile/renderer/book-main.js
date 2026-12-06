// The in-WebView book reader: foliate-js (EPUB, MOBI/AZW3, FB2, CBZ, PDF) behind a small bridge to
// the app. Built into ONE offline file by scripts/build-book-viewer.mjs (assets/renderer/book-viewer.html).
import './foliate/view.js'
import { openPdf } from './pdf-scroll.js'
import { Overlayer } from './foliate/overlayer.js'

const post = (o) => window.ReactNativeWebView.postMessage(JSON.stringify(o))
const CHUNK = 512 * 1024

let view = null
let pdfv = null // the PDF reader (pdf-scroll.js), used instead of foliate's view for PDFs
let settings = null
let nextChunk = 0
const waiting = new Map()

/** The app answers a {type:'chunk'} request with the file's bytes (base64) through this. */
window.__chunk = (offset, b64) => {
  const w = waiting.get(offset)
  if (!w || typeof b64 !== 'string') return
  waiting.delete(offset)
  w(b64)
}
const readChunk = (offset, length) => new Promise((resolve) => {
  waiting.set(offset, resolve)
  post({ type: 'chunk', offset, length })
})

/** Reads the whole file into ONE buffer (each chunk decoded straight into place, no per-chunk copies kept). */
async function loadBuffer(size) {
  if (!Number.isInteger(size) || size <= 0 || size > 400 * 1024 * 1024) throw new Error('Invalid book size')
  const buf = new Uint8Array(size)
  waiting.clear()
  for (let off = 0; off < size; off += CHUNK) {
    const want = Math.min(CHUNK, size - off)
    let b64 = await readChunk(off, want)
    const bin = atob(b64)
    b64 = null // let the base64 text go before the next chunk arrives
    if (bin.length !== want) throw new Error('The book file could not be read completely')
    for (let i = 0; i < want; i++) buf[off + i] = bin.charCodeAt(i)
    post({ type: 'loading', value: Math.min(1, (off + CHUNK) / size) })
  }
  return buf
}

const css = (s) => {
  const fam = s.font === 'serif' ? 'Georgia, "Noto Serif", serif' : s.font === 'sans' ? 'system-ui, "Noto Sans", sans-serif' : s.font === 'mono' ? 'monospace' : null
  return `
    html { background: ${s.bg} !important; color: ${s.fg} !important; font-size: ${Math.round(s.px)}px !important; color-scheme: ${s.dark ? 'dark' : 'light'}; }
    body { background: transparent !important; color: ${s.fg} !important; ${fam ? `font-family: ${fam} !important;` : ''} }
    p, li, dd, blockquote, td, th, div, span, h1, h2, h3, h4, h5, h6, section, article { color: inherit !important; ${fam ? `font-family: inherit !important;` : ''} }
    p, li, dd, blockquote, td, th { font-size: 1rem !important; line-height: ${s.lineHeight} !important; text-align: ${s.justify ? 'justify' : 'start'}; hyphens: auto; -webkit-hyphens: auto; }
    a:link, a:visited { color: ${s.link} !important; }
    pre { white-space: pre-wrap !important; }
    img, svg { max-width: 100% !important; height: auto; }
    aside[epub|type~="endnote"], aside[epub|type~="footnote"], aside[epub|type~="note"], aside[epub|type~="rearnote"] { display: none; }
  `
}

function applyToRenderer() {
  if (pdfv && settings) return pdfv.apply(settings)
  if (!view?.renderer || !settings) return
  const r = view.renderer
  document.documentElement.style.background = settings.bg
  document.body.style.background = settings.bg
  r.setAttribute('flow', settings.flow)
  r.setAttribute('gap', '6%')
  const m = { narrow: ['14px', '920px'], wide: ['56px', '600px'] }[settings.margin] ?? ['28px', '720px']
  r.setAttribute('margin', m[0])
  r.setAttribute('max-column-count', '1')
  r.setAttribute('max-inline-size', m[1])
  r.setStyles?.(css(settings))
}

window.applySettings = (s) => {
  settings = s
  applyToRenderer()
}

const flatten = (items, level = 0, out = []) => {
  for (const t of items ?? []) {
    out.push({ label: String(t.label ?? '').trim() || 'Untitled', href: t.href, level })
    flatten(t.subitems, level + 1, out)
  }
  return out
}
const text = (x) => (typeof x === 'string' ? x : x ? x[Object.keys(x)[0]] : '') ?? ''
const person = (x) => (Array.isArray(x) ? x.map(person).join(', ') : typeof x === 'string' ? x : text(x?.name))

async function coverData(book) {
  try {
    const blob = await book.getCover?.()
    if (!blob) return null
    const bmp = await createImageBitmap(blob)
    const scale = Math.min(1, 360 / bmp.width)
    const c = document.createElement('canvas')
    c.width = Math.round(bmp.width * scale)
    c.height = Math.round(bmp.height * scale)
    c.getContext('2d').drawImage(bmp, 0, 0, c.width, c.height)
    return c.toDataURL('image/jpeg', 0.8)
  } catch {
    return null
  }
}

window.openBook = async ({ name, size, cfi, fraction, settings: s }) => {
  try {
    if (s) settings = s
    // whatever was open before goes first, so two books are never in memory together
    pdfv?.destroy()
    pdfv = null
    try { view?.close?.() } catch { /* not open */ }
    view?.remove()
    view = null
    let buf = await loadBuffer(size)
    if (/\.pdf$/i.test(name)) {
      // pdf.js takes the buffer itself (and hands it to its worker): no File/Blob copy
      pdfv = await openPdf(buf, { post, settings, cfi, fraction })
      return
    }
    const file = new File([buf], String(name || 'book'))
    buf = null
    view = document.createElement('foliate-view')
    view.style.cssText = 'position:fixed;inset:0;'
    document.body.append(view)
    await view.open(file)
    applyToRenderer()
    view.addEventListener('load', (e) => {
      const doc = e.detail.doc
      watchSelection(doc, e.detail.index)
      doc.addEventListener('click', (ev) => {
        if (ev.target.closest?.('a[href]')) return
        post({ type: 'tap', x: ev.screenX / screen.width })
      })
    })
    view.addEventListener('create-overlay', () => { for (const h of hl.values()) view.addAnnotation({ value: h.cfi, color: h.color }).catch(() => {}) })
    view.addEventListener('draw-annotation', (e) => {
      const { draw, annotation } = e.detail
      draw(Overlayer.highlight, { color: annotation.color })
    })
    view.addEventListener('relocate', (e) => {
      const d = e.detail
      post({ type: 'relocate', fraction: d.fraction ?? 0, cfi: d.cfi ?? null, label: d.tocItem?.label ?? null,
        page: d.location?.current ?? null, total: d.location?.total ?? null })
    })
    view.addEventListener('external-link', (e) => {
      e.preventDefault?.()
      post({ type: 'link', href: e.detail.href })
    })
    const book = view.book
    post({
      type: 'loaded', title: text(book.metadata?.title), author: person(book.metadata?.author),
      toc: flatten(book.toc), cover: await coverData(book), fixed: !!view.isFixedLayout,
    })
    await view.init({ lastLocation: cfi || null, showTextStart: false })
  } catch (e) {
    post({ type: 'error', message: String(e?.message ?? e) })
  }
}

window.nav = (cmd, arg) => {
  if (pdfv) {
    if (cmd === 'next') pdfv.next()
    else if (cmd === 'prev') pdfv.prev()
    else if (cmd === 'fraction') pdfv.fraction(arg)
    else if (cmd === 'href') pdfv.href(arg)
    else if (cmd === 'cfi') pdfv.goPos(arg)
    return
  }
  if (!view) return
  if ((cmd === 'next' || cmd === 'prev') && settings?.flow === 'paginated') {
    // a quick fade as feedback for the page turn (cheap: one compositor animation)
    try { view.animate?.([{ opacity: 0.55 }, { opacity: 1 }], { duration: 160, easing: 'ease-out' }) } catch { /* not supported */ }
  }
  if (cmd === 'next') view.next()
  else if (cmd === 'prev') view.prev()
  else if (cmd === 'fraction') view.goToFraction(arg)
  else if (cmd === 'href') view.goTo(arg).catch(() => {})
  else if (cmd === 'cfi') view.goTo(arg).catch(() => {})
}

let searchId = 0
/** Search the whole book; hits arrive in batches as {type:'search', id, hits, progress, done}. */
window.searchBook = async (id, query) => {
  searchId = id
  const alive = () => searchId === id
  let sent = 0
  const MAX = 300
  const emit = (hits, progress, done) => {
    if (!alive()) return
    const room = Math.max(0, MAX - sent)
    sent += Math.min(room, hits.length)
    post({ type: 'search', id, hits: hits.slice(0, room), progress, done: !!done || sent >= MAX })
  }
  try {
    if (pdfv) {
      await pdfv.search(query, (h, p) => emit(h, p), () => !alive() || sent >= MAX)
      return emit([], 1, true)
    }
    if (!view) return emit([], 1, true)
    for await (const r of view.search({ query })) {
      if (!alive() || sent >= MAX) break
      if (r === 'done') break
      if (r.subitems) {
        emit(r.subitems.map((x) => ({ cfi: x.cfi, label: r.label || '', pre: x.excerpt?.pre ?? '', match: x.excerpt?.match ?? '', post: x.excerpt?.post ?? '' })), 0.5)
      }
    }
    emit([], 1, true)
  } catch {
    emit([], 1, true)
  }
}
window.searchCancel = () => { searchId = -1 }
window.searchClear = () => { searchId = -1; try { view?.clearSearch() } catch { /* nothing drawn */ } }

/** Text of the section on screen (for read aloud); `advance` first moves on to the next section. */
window.sectionText = async (id, advance) => {
  try {
    if (pdfv) return post({ type: 'text', id, text: await pdfv.pageText(advance) })
    if (advance) {
      const before = view.renderer.getContents()[0]?.index
      await view.renderer.nextSection()
      await new Promise((r) => setTimeout(r, 400))
      if (view.renderer.getContents()[0]?.index === before) return post({ type: 'text', id, text: null })
    }
    const doc = view.renderer.getContents()[0]?.doc
    post({ type: 'text', id, text: (doc?.body?.innerText ?? '').replace(/\s+\n/g, '\n').trim() })
  } catch {
    post({ type: 'text', id, text: null })
  }
}

post({ type: 'ready' })

// ---- highlights (EPUB / MOBI / FB2; not PDF) ----
const hl = new Map() // cfi -> { cfi, color }

/** Reports the text selection of a section to the app ({type:'select', cfi, text}; cfi null = cleared). */
function watchSelection(doc, index) {
  let timer = null
  doc.addEventListener('selectionchange', () => {
    clearTimeout(timer)
    timer = setTimeout(() => {
      try {
        const sel = doc.getSelection()
        if (!sel || sel.isCollapsed || !sel.rangeCount) return post({ type: 'select', cfi: null, text: '' })
        const range = sel.getRangeAt(0)
        const t = sel.toString().trim()
        if (!t) return post({ type: 'select', cfi: null, text: '' })
        post({ type: 'select', cfi: view.getCFI(index, range), text: t.slice(0, 600) })
      } catch { /* selection vanished */ }
    }, 350)
  })
}

/** The app's saved highlights: [{cfi, color}]. Draws new ones, removes the ones that are gone. */
window.hlSet = (list) => {
  if (!view) return
  const next = new Map((list ?? []).map((h) => [h.cfi, h]))
  for (const [cfi, h] of hl) if (!next.has(cfi) || next.get(cfi).color !== h.color) view.deleteAnnotation({ value: cfi }).catch(() => {})
  hl.clear()
  for (const [cfi, h] of next) {
    hl.set(cfi, h)
    view.addAnnotation({ value: cfi, color: h.color }).catch(() => {})
  }
}
window.selectionClear = () => {
  try { for (const c of view?.renderer?.getContents?.() ?? []) c.doc?.getSelection()?.removeAllRanges() } catch { /* nothing selected */ }
}
