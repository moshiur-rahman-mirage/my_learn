// PDF reader for the book viewer: pages in one continuous vertical scroll (or one page per swipe),
// pinch to zoom, lazy rendering so a long PDF stays light. It talks to pdf.js directly instead of
// going through foliate's fixed-layout renderer, which shows one page at a time and cannot scroll,
// swipe or zoom.
import './foliate/vendor/pdfjs/pdf.mjs'
import workerSource from './foliate/vendor/pdfjs/pdf.worker.mjs'

import { columnBounds, detectContentBox, extractTitle, medianCrop, smartZoom } from '../src/domain/pdfLayout'

const pdfjsLib = globalThis.pdfjsLib
if (!pdfjsLib.GlobalWorkerOptions.workerSrc) {
  pdfjsLib.GlobalWorkerOptions.workerSrc = URL.createObjectURL(new Blob([workerSource], { type: 'text/javascript' }))
}

const MAX_ZOOM = 5
// per page canvas: keeps memory sane when zoomed (RGBA = 4 bytes a pixel); less on phones with little RAM
const lowMem = (navigator.deviceMemory ?? 4) <= 2
const MAX_PIXELS = lowMem ? 3.5e6 : 6e6
const GAP = 10

/** "pdf:<page index>:<0..1 down the page>" is the saved position (the app keeps it as an opaque string). */
export const parsePos = (s) => {
  const m = /^pdf:(\d+):([\d.]+)$/.exec(s ?? '')
  return m ? { index: Number(m[1]), off: Math.min(1, Number(m[2]) || 0) } : null
}
const fmtPos = (index, off) => `pdf:${index}:${off.toFixed(3)}`

/**
 * @param {Uint8Array} data  the PDF file
 * @param {{ post: (o:any)=>void, settings: any, cfi?: string|null, fraction?: number }} o
 */
export async function openPdf(data, o) {
  const { post } = o
  let settings = o.settings
  const pdf = await pdfjsLib.getDocument({ data, isEvalSupported: false }).promise
  const n = pdf.numPages

  // ---- DOM -----------------------------------------------------------------------------------
  const scroller = document.createElement('div')
  scroller.style.cssText = 'position:fixed;inset:0;overflow:auto;-webkit-overflow-scrolling:touch;touch-action:pan-x pan-y;overscroll-behavior:contain;'
  const pagesEl = document.createElement('div')
  scroller.append(pagesEl)
  document.body.append(scroller)

  const first = await pdf.getPage(1)
  const v1 = first.getViewport({ scale: 1 })
  const pages = Array.from({ length: n }, (_, i) => {
    const cell = document.createElement('div')
    const sheet = document.createElement('div')
    sheet.style.cssText = 'position:relative;overflow:hidden;background:#fff;'
    cell.append(sheet)
    pagesEl.append(cell)
    return { i, cell, sheet, pw: v1.width, ph: v1.height, known: i === 0, shown: false, scale: 0, busy: false, dirty: false }
  })

  let zoom = 1
  // margin cropping: fractions of the page trimmed from each side (null = show the whole page)
  let cropBox = null // measured once, then cached
  let ready = false
  let crop = null
  let fw = 1, fh = 1
  const setCrop = () => {
    crop = settings.crop === 'on' ? cropBox : null
    fw = crop ? 1 - crop.l - crop.r : 1
    fh = crop ? 1 - crop.t - crop.b : 1
  }
  let flow = settings.flow === 'scrolled' ? 'scrolled' : 'paginated'

  // ---- layout --------------------------------------------------------------------------------
  const view = () => ({ w: scroller.clientWidth || innerWidth, h: scroller.clientHeight || innerHeight })

  function layoutPage(p) {
    const { w, h } = view()
    // cw = width of the whole page bitmap on screen; the sheet shows only the part inside the crop
    let cw
    if (flow === 'scrolled') cw = (w * zoom) / fw
    else cw = p.pw * Math.min(w / (p.pw * fw), h / (p.ph * fh))
    const sw = cw * fw
    const sh = cw * (p.ph / p.pw) * fh
    p.cssW = cw
    if (p.canvas) placeCanvas(p, p.canvas)
    p.sheet.style.width = `${sw}px`
    p.sheet.style.height = `${sh}px`
    if (flow === 'scrolled') {
      p.cell.style.cssText = `width:${Math.max(sw, w)}px;display:flex;justify-content:${sw > w ? 'flex-start' : 'center'};padding-bottom:${GAP}px;`
    } else {
      p.cell.style.cssText = `flex:0 0 ${w}px;width:${w}px;height:${h}px;display:flex;align-items:center;justify-content:center;scroll-snap-align:start;scroll-snap-stop:always;`
    }
  }

  function placeCanvas(p, canvas) {
    const ch = p.cssW * (p.ph / p.pw)
    canvas.style.cssText = `display:block;position:absolute;max-width:none;width:${p.cssW}px;height:${ch}px;left:${-(crop?.l ?? 0) * p.cssW}px;top:${-(crop?.t ?? 0) * ch}px;`
  }

  function applyFlowStyle() {
    if (flow === 'scrolled') {
      pagesEl.style.cssText = `display:block;padding-top:${GAP}px;`
      scroller.style.overflow = 'auto'
      scroller.style.scrollSnapType = 'none'
    } else {
      pagesEl.style.cssText = 'display:flex;flex-direction:row;height:100%;'
      scroller.style.overflowX = 'auto'
      scroller.style.overflowY = 'hidden'
      scroller.style.scrollSnapType = 'x mandatory'
    }
    for (const p of pages) layoutPage(p)
  }

  function paint() {
    document.documentElement.style.background = settings.bg
    document.body.style.background = settings.bg
    scroller.style.background = settings.bg
    for (const p of pages) {
      p.sheet.style.boxShadow = settings.dark ? 'none' : '0 1px 4px rgba(0,0,0,.25)'
      // night: invert the page so it is dark; light themes: multiply so the page takes the paper tint
      p.sheet.style.filter = settings.dark ? 'invert(.9) hue-rotate(180deg)' : 'none'
      p.sheet.style.mixBlendMode = settings.dark ? 'normal' : 'multiply'
    }
  }

  // ---- position ------------------------------------------------------------------------------
  /** The page at the top of the screen and how far down it the screen edge is. */
  function anchor() {
    if (flow === 'paginated') {
      const { w } = view()
      const i = Math.max(0, Math.min(n - 1, Math.round(scroller.scrollLeft / w)))
      return { index: i, off: 0 }
    }
    const top = scroller.scrollTop
    let lo = 0, hi = n - 1
    while (lo < hi) { // pages are in order: binary search on the first one ending below the top
      const mid = (lo + hi) >> 1
      const c = pages[mid].cell
      if (c.offsetTop + c.offsetHeight > top + 1) hi = mid
      else lo = mid + 1
    }
    const c = pages[lo].cell
    const sheetH = pages[lo].sheet.offsetHeight || 1
    return { index: lo, off: Math.max(0, Math.min(1, (top - c.offsetTop) / sheetH)) }
  }

  function goTo(index, off = 0, smooth = false) {
    index = Math.max(0, Math.min(n - 1, index))
    const behavior = smooth ? 'smooth' : 'instant'
    if (flow === 'paginated') {
      scroller.scrollTo({ left: index * view().w, behavior })
    } else {
      const p = pages[index]
      scroller.scrollTo({ top: p.cell.offsetTop + off * p.sheet.offsetHeight, behavior })
    }
  }

  let toc = []
  let tocPages = [] // [{index, label}] ascending, for the "chapter" label
  const labelFor = (idx) => {
    let l = null
    for (const t of tocPages) { if (t.index <= idx) l = t.label; else break }
    return l
  }

  let destroyed = false
  let lastPost = 0
  let postTimer = null
  function report() {
    const a = anchor()
    const frac = Math.min(1, flow === 'paginated' ? (a.index + 1) / n : (a.index + a.off) / n)
    post({
      type: 'relocate', fraction: frac,
      cfi: fmtPos(a.index, a.off), label: labelFor(a.index), page: a.index + 1, total: n,
    })
    lastPost = Date.now()
  }
  const scheduleReport = () => {
    if (postTimer) return
    postTimer = setTimeout(() => { postTimer = null; if (!destroyed) report() }, Math.max(0, 120 - (Date.now() - lastPost)))
  }

  // ---- rendering (only pages near the screen) ------------------------------------------------
  const queue = []
  let running = 0
  const pump = () => {
    while (running < 2 && queue.length) {
      const i = queue.shift()
      pages[i].queued = false
      running++
      renderPage(pages[i]).finally(() => { running--; pump() })
    }
  }
  const want = (p) => {
    if (p.queued) return
    p.queued = true
    queue.push(p.i)
    pump()
  }

  async function renderPage(p) {
    if (!p.shown || destroyed) return
    if (p.busy) { p.dirty = true; return }
    p.busy = true
    try {
      const page = await pdf.getPage(p.i + 1)
      const vp1 = page.getViewport({ scale: 1 })
      if (!p.known || Math.abs(vp1.width - p.pw) > 0.5 || Math.abs(vp1.height - p.ph) > 0.5) {
        p.known = true; p.pw = vp1.width; p.ph = vp1.height
        layoutPage(p)
      }
      const dpr = Math.min(devicePixelRatio || 1, lowMem ? 1.75 : 2.5)
      let scale = (p.cssW / vp1.width) * dpr
      if (vp1.width * vp1.height * scale * scale > MAX_PIXELS) scale = Math.sqrt(MAX_PIXELS / (vp1.width * vp1.height))
      if (p.canvas && Math.abs(p.scale - scale) / scale < 0.02) return
      const vp = page.getViewport({ scale })
      const canvas = document.createElement('canvas')
      canvas.width = Math.max(1, Math.floor(vp.width))
      canvas.height = Math.max(1, Math.floor(vp.height))
      placeCanvas(p, canvas)
      p.task = page.render({ canvasContext: canvas.getContext('2d'), viewport: vp })
      await p.task.promise
      p.task = null
      if (!p.shown) { canvas.width = 0; return }
      p.sheet.replaceChildren(canvas)
      if (p.canvas) p.canvas.width = 0
      p.canvas = canvas
      p.scale = scale
    } catch (e) {
      if (e?.name !== 'RenderingCancelledException') console.warn('pdf page', p.i, e)
    } finally {
      p.busy = false
      p.task = null
      if (p.dirty) { p.dirty = false; if (p.shown) want(p) }
    }
  }

  function release(p) {
    p.shown = false
    try { p.task?.cancel() } catch { /* done already */ }
    if (p.canvas) { p.canvas.width = 0; p.canvas = null }
    p.sheet.replaceChildren()
    p.scale = 0
  }

  let io = null
  function observe() {
    io?.disconnect()
    const margin = flow === 'scrolled' ? '120% 0px 120% 0px' : '0px 120% 0px 120%'
    io = new IntersectionObserver((entries) => {
      for (const e of entries) {
        const p = pages[pageOf(e.target)]
        if (e.isIntersecting) { p.shown = true; want(p) } else if (p.shown) release(p)
      }
    }, { root: scroller, rootMargin: margin })
    for (const p of pages) io.observe(p.cell)
  }
  const cellIndex = new Map(pages.map((p) => [p.cell, p.i]))
  const pageOf = (el) => cellIndex.get(el)

  // ---- zoom (pinch) --------------------------------------------------------------------------
  function setZoom(next, mx, my) {
    next = Math.max(1, Math.min(MAX_ZOOM, next))
    if (flow !== 'scrolled' || Math.abs(next - zoom) < 0.005) return
    const w0 = pagesEl.scrollWidth || 1, h0 = pagesEl.scrollHeight || 1
    const cx = (scroller.scrollLeft + mx) / w0, cy = (scroller.scrollTop + my) / h0
    zoom = next
    for (const p of pages) layoutPage(p)
    scroller.scrollLeft = cx * pagesEl.scrollWidth - mx
    scroller.scrollTop = cy * pagesEl.scrollHeight - my
    for (const p of pages) if (p.shown) want(p)
    scheduleReport()
  }

  let pinch = null
  const dist = (t) => Math.hypot(t[0].clientX - t[1].clientX, t[0].clientY - t[1].clientY)
  scroller.addEventListener('touchstart', (e) => {
    if (e.touches.length === 2 && flow === 'scrolled') {
      pinch = { d: dist(e.touches), z: zoom, k: 1,
        mx: (e.touches[0].clientX + e.touches[1].clientX) / 2, my: (e.touches[0].clientY + e.touches[1].clientY) / 2,
        ox: 0, oy: 0 }
      pagesEl.style.transformOrigin = `${scroller.scrollLeft + pinch.mx}px ${scroller.scrollTop + pinch.my}px`
    }
  }, { passive: true })
  scroller.addEventListener('touchmove', (e) => {
    if (!pinch || e.touches.length !== 2) return
    e.preventDefault()
    // live preview with a cheap transform; the real re-layout happens once, when the fingers lift
    pinch.k = Math.max(1 / zoom, Math.min(MAX_ZOOM / zoom, dist(e.touches) / pinch.d))
    pagesEl.style.transform = `scale(${pinch.k})`
  }, { passive: false })
  const endPinch = () => {
    if (!pinch) return
    const { k, z, mx, my } = pinch
    pinch = null
    pagesEl.style.transform = ''
    pagesEl.style.transformOrigin = ''
    // keep the point under the fingers where it was
    const w0 = pagesEl.scrollWidth || 1, h0 = pagesEl.scrollHeight || 1
    const cx = (scroller.scrollLeft + mx) / w0, cy = (scroller.scrollTop + my) / h0
    zoom = Math.max(1, Math.min(MAX_ZOOM, z * k))
    for (const p of pages) layoutPage(p)
    scroller.scrollLeft = cx * pagesEl.scrollWidth - mx
    scroller.scrollTop = cy * pagesEl.scrollHeight - my
    for (const p of pages) if (p.shown) want(p)
    scheduleReport()
  }
  scroller.addEventListener('touchend', (e) => { if (e.touches.length < 2) endPinch() }, { passive: true })
  scroller.addEventListener('touchcancel', endPinch, { passive: true })

  // ---- taps and scrolling --------------------------------------------------------------------
  // A tap in the middle of the screen (which toggles the app's chrome) waits 250 ms to see whether it is
  // the first half of a double tap; taps near the edges (page turns) go out at once.
  const onClick = (e) => {
    const x = e.clientX / (innerWidth || 1)
    const now = Date.now()
    if (flow === 'scrolled' && lastTap && now - lastTap.t < 280 && Math.hypot(e.clientX - lastTap.x, e.clientY - lastTap.y) < 48) {
      lastTap = null
      clearTimeout(tapTimer); tapTimer = null
      void smartZoomAt(e.clientX, e.clientY)
      return
    }
    const delay = flow === 'scrolled' && ((x > 0.28 && x < 0.72) || zoom > 1.05)
    if (!delay) { lastTap = null; post({ type: 'tap', x }); return }
    lastTap = { t: now, x: e.clientX, y: e.clientY }
    clearTimeout(tapTimer)
    tapTimer = setTimeout(() => { tapTimer = null; lastTap = null; if (!destroyed) post({ type: 'tap', x }) }, 250)
  }
  scroller.addEventListener('click', onClick)
  scroller.addEventListener('scroll', scheduleReport, { passive: true })

  let lastW = view().w, lastH = view().h
  const ro = new ResizeObserver(() => {
    const { w, h } = view()
    if (Math.abs(w - lastW) < 1 && Math.abs(h - lastH) < 1) return
    lastW = w; lastH = h
    const a = anchor()
    for (const p of pages) layoutPage(p)
    goTo(a.index, a.off)
    for (const p of pages) if (p.shown) want(p)
  })
  ro.observe(scroller)

  // ---- crop margins: a 120px-wide thumbnail of sampled pages, median box over them ------------------
  async function measureCrop() {
    const total = Math.min(n, 9)
    const boxes = []
    const t0 = Date.now()
    for (let k = 0; k < total; k++) {
      if (destroyed) return
      if (k >= 3 && Date.now() - t0 > 2000) break // a slow device: the pages measured so far will do
      const idx = total === n ? k : Math.round((k * (n - 1)) / (total - 1))
      try {
        const page = await pdf.getPage(idx + 1)
        const v = page.getViewport({ scale: 120 / page.getViewport({ scale: 1 }).width })
        const c = document.createElement('canvas')
        c.width = Math.max(1, Math.floor(v.width)); c.height = Math.max(1, Math.floor(v.height))
        const ctx = c.getContext('2d')
        ctx.fillStyle = '#fff'; ctx.fillRect(0, 0, c.width, c.height)
        await page.render({ canvasContext: ctx, viewport: v }).promise
        boxes.push(detectContentBox(ctx.getImageData(0, 0, c.width, c.height).data, c.width, c.height))
        c.width = 0
      } catch { /* skip this page */ }
    }
    cropBox = medianCrop(boxes)
    if (ready && !destroyed) { setCrop(); relayoutKeep() } // finished after the book was already shown
  }

  function relayoutKeep() {
    const a = anchor()
    for (const p of pages) layoutPage(p)
    goTo(a.index, a.off)
    for (const p of pages) if (p.shown) want(p)
    scheduleReport()
  }

  // ---- double tap: zoom to the tapped text column, again to reset -----------------------------
  let lastTap = null // { t, x, y }
  let tapTimer = null
  const textBoxes = async (page, vp) => {
    const tc = await page.getTextContent()
    return tc.items.filter((it) => it.str != null && it.transform).map((it) => {
      const m = pdfjsLib.Util.transform(vp.transform, it.transform)
      return { str: it.str, x: Math.min(m[4], m[4] + (it.width ?? 0) * vp.scale), y: m[5], w: Math.abs((it.width ?? 0) * vp.scale), h: Math.hypot(m[2], m[3]) }
    })
  }
  async function smartZoomAt(cx, cy) {
    if (flow !== 'scrolled') return
    const top = scroller.scrollTop + cy
    const pi = pages.findIndex((p) => p.cell.offsetTop + p.cell.offsetHeight > top)
    if (pi < 0) return
    const p = pages[pi]
    const sheetLeft = p.sheet.getBoundingClientRect().left + scroller.scrollLeft // document x of the sheet's left edge
    const fx = (scroller.scrollLeft + cx - sheetLeft) / (p.sheet.offsetWidth || 1)
    const fy = (top - p.cell.offsetTop) / (p.sheet.offsetHeight || 1)
    let next = 1
    let colL = 0
    if (zoom <= 1.05) {
      let colFrac = null
      try {
        const page = await pdf.getPage(pi + 1)
        const vp = page.getViewport({ scale: 1 })
        const px = ((crop?.l ?? 0) + fx * fw) * vp.width
        const py = ((crop?.t ?? 0) + fy * fh) * vp.height
        const col = columnBounds(await textBoxes(page, vp), px, py, vp.width, vp.height)
        if (col) {
          const l = Math.max(0, (col.left / vp.width - (crop?.l ?? 0)) / fw), r = Math.min(1, (col.right / vp.width - (crop?.l ?? 0)) / fw)
          if (r > l) { colFrac = r - l; colL = l }
        }
      } catch { /* fall back */ }
      next = smartZoom(colFrac, MAX_ZOOM)
      if (colFrac == null) colL = Math.max(0, Math.min(1 - 1 / next, fx - 0.5 / next))
    }
    zoom = Math.max(1, Math.min(MAX_ZOOM, next))
    for (const q of pages) layoutPage(q)
    const sw = p.sheet.offsetWidth
    scroller.scrollLeft = zoom <= 1 ? 0 : Math.max(0, colL * sw - view().w * 0.02)
    scroller.scrollTop = p.cell.offsetTop + fy * p.sheet.offsetHeight - cy
    for (const q of pages) if (q.shown) want(q)
    scheduleReport()
  }

  // ---- outline, metadata, cover --------------------------------------------------------------
  async function pageIndexOf(dest) {
    try {
      const d = typeof dest === 'string' ? await pdf.getDestination(dest) : dest
      if (!Array.isArray(d)) return null
      const ref = d[0]
      return typeof ref === 'object' ? await pdf.getPageIndex(ref) : Number(ref)
    } catch { return null }
  }
  async function readOutline() {
    const out = []
    const walk = async (items, level) => {
      for (const t of items ?? []) {
        const index = await pageIndexOf(t.dest)
        out.push({ label: String(t.title ?? '').trim() || 'Untitled', href: index == null ? '' : `p:${index}`, level, index })
        await walk(t.items, level + 1)
      }
    }
    try { await walk(await pdf.getOutline(), 0) } catch { /* no outline */ }
    return out
  }

  async function cover() {
    try {
      const k = 360 / v1.width
      const vp = first.getViewport({ scale: Math.min(1.5, k) })
      const c = document.createElement('canvas')
      c.width = Math.floor(vp.width); c.height = Math.floor(vp.height)
      const ctx = c.getContext('2d')
      ctx.fillStyle = '#fff'; ctx.fillRect(0, 0, c.width, c.height)
      await first.render({ canvasContext: ctx, viewport: vp }).promise
      const url = c.toDataURL('image/jpeg', 0.8)
      c.width = 0 // give the bitmap back right away
      return url
    } catch { return null }
  }

  const meta = (await pdf.getMetadata().catch(() => null)) ?? {}
  const ol = await readOutline()
  toc = ol.filter((t) => t.href).map(({ label, href, level }) => ({ label, href, level }))
  tocPages = ol.filter((t) => t.index != null).sort((a, b) => a.index - b.index).map((t) => ({ index: t.index, label: t.label }))

  // ---- start ---------------------------------------------------------------------------------
  // open with the margins already cropped, but never wait long for the measuring
  if (settings.crop === 'on') await Promise.race([measureCrop(), new Promise((r) => setTimeout(r, 3000))])
  setCrop()
  ready = true
  applyFlowStyle()
  paint()
  observe()
  const start = parsePos(o.cfi) ?? (o.fraction > 0 ? { index: Math.min(n - 1, Math.floor(o.fraction * n)), off: 0 } : { index: 0, off: 0 })
  requestAnimationFrame(() => { goTo(start.index, start.off); scheduleReport() })

  // no usable title in the file: the biggest text at the top of page 1
  let title = String(meta.metadata?.get?.('dc:title') ?? meta.info?.Title ?? '').trim()
  if (!title || /^(untitled|microsoft word\b)/i.test(title)) {
    try { title = extractTitle(await textBoxes(first, v1), v1.height) } catch { title = '' }
  }
  const author = String(meta.metadata?.get?.('dc:creator') ?? meta.info?.Author ?? '').trim()

  post({
    type: 'loaded', title, author,
    toc, cover: await cover(), fixed: true, pdf: true,
  })

  // ---- controls the app calls ----------------------------------------------------------------
  let cropMeasured = settings.crop === 'on'
  const textCache = new Map()
  const textOf = async (index) => {
    if (textCache.has(index)) return textCache.get(index)
    const t = await textOfPage(index)
    if (textCache.size > 60) textCache.delete(textCache.keys().next().value) // oldest out
    textCache.set(index, t)
    return t
  }
  const textOfPage = async (index) => {
    const page = await pdf.getPage(index + 1)
    const tc = await page.getTextContent()
    let s = ''
    for (const it of tc.items) s += it.str + (it.hasEOL ? '\n' : ' ')
    return s.replace(/[ \t]+/g, ' ').replace(/\s*\n\s*/g, '\n').trim()
  }

  return {
    apply(s) {
      settings = s
      const next = s.flow === 'scrolled' ? 'scrolled' : 'paginated'
      if (next !== flow) {
        const a = anchor() // read the old mode's geometry before switching
        flow = next
        flowSwitch(a)
      }
      paint()
      const before = crop
      if (crop === null && settings.crop === 'on' && cropBox === null && !cropMeasured) {
        cropMeasured = true
        void measureCrop()
      } else {
        setCrop()
        if (crop !== before) relayoutKeep()
      }
    },
    next() {
      if (flow === 'paginated') goTo(anchor().index + 1, 0, true)
      else scroller.scrollBy({ top: Math.round(view().h * 0.9), behavior: 'smooth' })
    },
    prev() {
      if (flow === 'paginated') goTo(anchor().index - 1, 0, true)
      else scroller.scrollBy({ top: -Math.round(view().h * 0.9), behavior: 'smooth' })
    },
    fraction(f) { goTo(Math.round(Math.max(0, Math.min(1, f)) * (n - 1))) },
    href(h) {
      const m = /^p:(\d+)$/.exec(h ?? '')
      if (m) goTo(Number(m[1]))
    },
    /** Text of the page on screen; `advance` first moves to the next page that has any text. */
    async pageText(advance) {
      let i = anchor().index
      if (!advance) return textOf(i)
      for (let k = 1; k <= 8 && i + k < n; k++) {
        const t = await textOf(i + k)
        if (t) { goTo(i + k); return t }
      }
      return null
    },
    /** Finds `query` in every page's text; calls emit(hits) in batches until done or cancelled() */
    async search(query, emit, cancelled) {
      const q = query.toLowerCase()
      let batch = []
      for (let i = 0; i < n && !cancelled(); i++) {
        const text = (await textOf(i)).replace(/\s+/g, ' ')
        const low = text.toLowerCase()
        for (let at = low.indexOf(q); at >= 0; at = low.indexOf(q, at + q.length)) {
          batch.push({
            cfi: fmtPos(i, 0), label: `Page ${i + 1}`,
            pre: text.slice(Math.max(0, at - 40), at), match: text.slice(at, at + q.length), post: text.slice(at + q.length, at + q.length + 60),
          })
          if (batch.length >= 20) { emit(batch, (i + 1) / n); batch = [] }
        }
      }
      emit(batch, 1)
    },
    goPos(cfi) {
      const p = parsePos(cfi)
      if (p) goTo(p.index, p.off)
    },
    destroy() {
      if (destroyed) return
      destroyed = true
      clearTimeout(postTimer)
      clearTimeout(tapTimer)
      io?.disconnect()
      io = null
      ro.disconnect()
      queue.length = 0
      for (const p of pages) release(p)
      textCache.clear()
      scroller.removeEventListener('click', onClick)
      scroller.removeEventListener('scroll', scheduleReport)
      scroller.remove()
      first.cleanup?.()
      pdf.destroy() // also stops pdf.js' worker and frees the file's bytes
    },
  }

  /** Changing between paged and scrolled: rebuild the layout and come back to the same place. */
  function flowSwitch(a) {
    zoom = 1
    pagesEl.style.cssText = ''
    scroller.style.overflow = ''
    for (const p of pages) { p.cell.style.cssText = ''; release(p) }
    applyFlowStyle()
    observe()
    requestAnimationFrame(() => { goTo(a.index, a.off); scheduleReport() })
  }
}
