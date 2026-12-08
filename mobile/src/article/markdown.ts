/**
 * HTML (a DOM tree) -> clean, safe Markdown for the note viewer.
 *
 * Written against a minimal DOM shape so the same code runs in the extractor WebView (real DOM) and in
 * unit tests (linkedom). The output never contains raw HTML: every character of page text that Markdown
 * could read as syntax is escaped, links are only http(s), images only http(s) (they are replaced by
 * local data: URIs afterwards, or dropped).
 */

export interface DomNode {
  nodeType: number
  nodeName: string
  textContent: string | null
  childNodes: ArrayLike<DomNode>
  getAttribute?: (name: string) => string | null
}

export interface ConvertOptions {
  /** page address, to resolve relative links */
  baseUrl: string
  /** stop after about this many characters of output */
  maxChars?: number
}

export interface ConvertResult {
  markdown: string
  /** absolute http(s) image URLs, in document order, without duplicates */
  images: string[]
  truncated: boolean
}

const ELEMENT = 1
const TEXT = 3

const SKIP = new Set([
  'SCRIPT', 'STYLE', 'NOSCRIPT', 'TEMPLATE', 'IFRAME', 'OBJECT', 'EMBED', 'SVG', 'CANVAS', 'AUDIO', 'VIDEO', 'SOURCE', 'TRACK',
  'FORM', 'INPUT', 'BUTTON', 'SELECT', 'TEXTAREA', 'LABEL', 'LINK', 'META', 'HEAD', 'TITLE', 'NAV', 'DIALOG', 'MAP', 'AREA',
])
const CONTAINERS = new Set([
  'P', 'DIV', 'SECTION', 'ARTICLE', 'MAIN', 'HEADER', 'FOOTER', 'ASIDE', 'BODY', 'HTML', 'FIGURE', 'ADDRESS', 'DETAILS', 'SUMMARY',
  'CENTER', 'FIELDSET', 'HGROUP', 'DD', 'DL', 'LI',
])

interface Block {
  md: string
  list?: boolean
}

interface Ctx {
  base: string
  images: string[]
  seen: Set<string>
  budget: number
  truncated: boolean
  /** set at a trailing References / External links section: nothing more is converted */
  stopped: boolean
  total: number
}

const LEAD_NOISE = /^(\d+\s*(min|mins|minute|minutes)\s+read|-{1,3}|·)$/i

export function convertToMarkdown(root: DomNode, options: ConvertOptions): ConvertResult {
  const ctx: Ctx = { base: options.baseUrl, images: [], seen: new Set(), budget: options.maxChars ?? 400_000, truncated: false, stopped: false, total: 0 }
  let blocks = blocksOf(root, ctx)
  // a trailing References / External links section is noise in an offline read: cut there (only after real content)
  let seen = 0
  const cutAt = blocks.findIndex((b) => {
    const m = /^#{2,6} (.+)$/.exec(b.md)
    if (m && seen > 3000 && STOP_HEADING.test(m[1].replace(/\\([^\\])/g, '$1').trim())) return true
    seen += b.md.length
    return false
  })
  if (cutAt >= 0) blocks = blocks.slice(0, cutAt)
  // the site's own header bits ("9 min read", a lone "--" clap counter) near the top: the reader shows its
  // own reading time, and two different ones on one screen confuse
  blocks = blocks.filter((b, i) => i >= 8 || !LEAD_NOISE.test(b.md.replace(/\\(.)/g, '$1').trim()))
  const md = blocks.map((b) => b.md).join('\n\n').replace(/\n{3,}/g, '\n\n').trim()
  return { markdown: md, images: ctx.images, truncated: ctx.truncated }
}

// --- escaping --------------------------------------------------------------------------------------

/** Escapes Markdown syntax in page text. A backslash before ASCII punctuation is always legal Markdown. */
export function escapeInline(text: string): string {
  return text.replace(/[\\`*_{}[\]<>#|~$&]/g, (c) => (c === '&' ? '&amp;' : '\\' + c))
}

/** Escapes what only matters at the start of a line (list markers, quotes, setext rules, Q:/A: flashcard lines). */
export function escapeLineStart(line: string): string {
  return line
    .replace(/^(\s*)([-+])(\s|$)/, '$1\\$2$3')
    .replace(/^(\s*)(\d{1,9})([.)])(\s|$)/, '$1$2\\$3$4')
    .replace(/^(\s*)([=]+\s*)$/, '$1\\$2')
    .replace(/^(\s*)(?:(\*\*|__)?)([QqAa])(\2?)(\s*[:：])/, (m, ws: string, b: string | undefined, letter: string, b2: string, colon: string) => `${ws}${b ?? ''}\\${letter}${b2}${colon}`)
    .replace(/^(\s*)(---+|___+|\*\*\*+)\s*$/, '$1\\$2')
}

/** A URL that is safe inside a Markdown link: absolute http(s) only, no characters that end the link early. */
export function safeHttpUrl(raw: string | null | undefined, base?: string): string | null {
  if (!raw) return null
  const t = raw.trim()
  if (!t || t.startsWith('#')) return null
  if (/^[a-z][a-z0-9+.-]*:/i.test(t) && !/^https?:/i.test(t)) return null
  let u: URL
  try {
    u = base ? new URL(t, base) : new URL(t)
  } catch {
    return null
  }
  if (u.protocol !== 'http:' && u.protocol !== 'https:') return null
  if (!u.hostname || u.username || u.password) return null
  const href = u.href
  if (href.length > 2000) return null
  return href.replace(/[()<>"\\\s]/g, (c) => '%' + c.charCodeAt(0).toString(16).toUpperCase().padStart(2, '0'))
}

// --- walking ---------------------------------------------------------------------------------------

function tag(n: DomNode): string {
  return n.nodeName.toUpperCase()
}

function attr(n: DomNode, name: string): string | null {
  return n.getAttribute ? n.getAttribute(name) : null
}

function kids(n: DomNode): DomNode[] {
  return Array.from(n.childNodes)
}

/** Page furniture a reader view leaves out: citation marks, info boxes, nav boxes, edit links, tables of contents, hidden bits. */
const NOISE_CLASS = /(?:^|\s)(?:reference|reflist|references|mw-editsection|mw-empty-elt|infobox|navbox|vertical-navbox|sidebar|ambox|mbox-small|hatnote|noprint|metadata|navigation-not-searchable|mw-cite-backlink|toc|printfooter|catlinks|shortdescription|sr-only|visually-hidden)(?:\s|$)/
const STOP_HEADING = /^(?:references|notes and references|footnotes|citations|external links|see also|further reading)$/i

function isNoise(n: DomNode): boolean {
  if (n.nodeType !== ELEMENT) return false
  if (attr(n, 'hidden') !== null || attr(n, 'aria-hidden') === 'true') return true
  if (/display\s*:\s*none/i.test(attr(n, 'style') ?? '')) return true
  if (NOISE_CLASS.test(attr(n, 'class') ?? '')) return true
  // a bare footnote marker like [12]
  return tag(n) === 'SUP' && /^\[\s*(?:\d{1,4}|[a-z])\s*\]$/i.test((n.textContent ?? '').trim())
}

/** Block-level children of a node; stray inline content between them becomes paragraphs. */
function blocksOf(node: DomNode, ctx: Ctx): Block[] {
  const out: Block[] = []
  let inline = ''
  const flush = () => {
    const p = finishParagraph(inline)
    inline = ''
    if (p) push({ md: p })
  }
  const push = (b: Block) => {
    if (ctx.budget <= 0) {
      ctx.truncated = true
      return
    }
    ctx.budget -= b.md.length
    ctx.total += b.md.length
    out.push(b)
  }
  for (const child of kids(node)) {
    if (ctx.stopped) break
    if (ctx.budget <= 0) {
      ctx.truncated = true
      break
    }
    if (child.nodeType === TEXT) {
      inline += inlineNode(child, ctx)
      continue
    }
    if (child.nodeType !== ELEMENT) continue
    const t = tag(child)
    if (SKIP.has(t) || isNoise(child)) continue
    if (/^H[1-6]$/.test(t)) {
      flush()
      const text = finishParagraph(inlineOf(child, ctx)).replace(/\n/g, ' ')
      if (text) push({ md: '#'.repeat(Math.min(6, Number(t[1]) + 1)) + ' ' + text })
    } else if (t === 'UL' || t === 'OL') {
      flush()
      const list = listMd(child, ctx)
      if (list) push({ md: list, list: true })
    } else if (t === 'BLOCKQUOTE') {
      flush()
      const inner = blocksOf(child, ctx).map((b) => b.md).join('\n\n')
      if (inner.trim()) push({ md: inner.split('\n').map((l) => (l ? '> ' + l : '>')).join('\n') })
    } else if (t === 'PRE') {
      flush()
      const code = codeBlock(child)
      if (code) push({ md: code })
    } else if (t === 'TABLE') {
      flush()
      const tbl = tableMd(child, ctx)
      if (tbl) push({ md: tbl })
    } else if (t === 'HR') {
      flush()
      push({ md: '---' })
    } else if (t === 'DT') {
      flush()
      const text = finishParagraph(inlineOf(child, ctx))
      if (text) push({ md: '**' + text.replace(/\n/g, ' ') + '**' })
    } else if (t === 'FIGCAPTION' || t === 'CAPTION') {
      flush()
      const text = finishParagraph(inlineOf(child, ctx))
      if (text) push({ md: '*' + text.replace(/\n/g, ' ') + '*' })
    } else if (t === 'IMG') {
      inline += imageMd(child, ctx)
    } else if (CONTAINERS.has(t)) {
      // a container: its own paragraphs; inline-only containers (p) become one paragraph
      flush()
      // already counted against the budget where they were made: forward without counting again
      if (ctx.budget > 0) out.push(...blocksOf(child, ctx))
      else ctx.truncated = true
    } else if (hasBlockChild(child)) {
      flush()
      // already counted against the budget where they were made: forward without counting again
      if (ctx.budget > 0) out.push(...blocksOf(child, ctx))
      else ctx.truncated = true
    } else {
      inline += inlineNode(child, ctx)
    }
  }
  flush()
  return out
}

const BLOCK_TAGS = new Set(['P', 'DIV', 'UL', 'OL', 'BLOCKQUOTE', 'PRE', 'TABLE', 'HR', 'H1', 'H2', 'H3', 'H4', 'H5', 'H6', 'FIGURE', 'SECTION', 'ARTICLE', 'DL'])

function hasBlockChild(n: DomNode): boolean {
  return kids(n).some((c) => c.nodeType === ELEMENT && (BLOCK_TAGS.has(tag(c)) || (!SKIP.has(tag(c)) && hasBlockChild(c))))
}

/** Inline Markdown of a node's children: escaped text, emphasis, code, links, images. */
function inlineOf(node: DomNode, ctx: Ctx): string {
  let out = ''
  for (const child of kids(node)) out += inlineNode(child, ctx)
  return out
}

/** Inline Markdown of one node (a text node or an inline element). */
function inlineNode(child: DomNode, ctx: Ctx): string {
  if (child.nodeType === TEXT) return escapeInline((child.textContent ?? '').replace(/[\s\u00a0]+/g, ' '))
  if (child.nodeType !== ELEMENT) return ''
  const t = tag(child)
  if (SKIP.has(t) || isNoise(child)) return ''
  switch (t) {
    case 'BR':
      return '\\\n'
    case 'STRONG':
    case 'B':
      return wrap('**', inlineOf(child, ctx))
    case 'EM':
    case 'I':
    case 'CITE':
    case 'DFN':
      return wrap('*', inlineOf(child, ctx))
    case 'DEL':
    case 'S':
    case 'STRIKE':
      return wrap('~~', inlineOf(child, ctx))
    case 'CODE':
    case 'KBD':
    case 'SAMP':
    case 'TT':
      return inlineCode(child.textContent ?? '')
    case 'A': {
      const text = inlineOf(child, ctx)
      const href = safeHttpUrl(attr(child, 'href'), ctx.base)
      return href && text.trim() ? `[${text.trim().replace(/\n/g, ' ')}](${href})` : text
    }
    case 'IMG':
      return imageMd(child, ctx)
    default:
      return BLOCK_TAGS.has(t) || /^H[1-6]$/.test(t) || t === 'LI' ? ' ' + inlineOf(child, ctx) + ' ' : inlineOf(child, ctx)
  }
}

function wrap(marker: string, inner: string): string {
  if (!inner.trim()) return inner
  const lead = /^\s*/.exec(inner)![0]
  const trail = /\s*$/.exec(inner)![0]
  return lead + marker + inner.trim() + marker + trail
}

function inlineCode(text: string): string {
  const t = text.replace(/\s+/g, ' ').trim()
  if (!t) return ''
  const longest = Math.max(0, ...(t.match(/`+/g) ?? []).map((r) => r.length))
  const fence = '`'.repeat(longest + 1)
  return fence + (t.startsWith('`') || t.endsWith('`') ? ` ${t} ` : t) + fence
}

function imageMd(img: DomNode, ctx: Ctx): string {
  const w = Number(attr(img, 'width'))
  const h = Number(attr(img, 'height'))
  if ((w > 0 && w <= 40) || (h > 0 && h <= 40)) return ''
  let src = attr(img, 'src') || attr(img, 'data-src') || attr(img, 'data-original') || attr(img, 'data-lazy-src')
  if (!src || src.startsWith('data:')) {
    const srcset = attr(img, 'srcset') || attr(img, 'data-srcset')
    src = srcset ? (srcset.split(',').pop() ?? '').trim().split(/\s+/)[0] : src
  }
  const url = safeHttpUrl(src, ctx.base)
  if (!url) return ''
  const alt = escapeInline((attr(img, 'alt') ?? '').replace(/\s+/g, ' ').trim()).slice(0, 200)
  if (!ctx.seen.has(url)) {
    ctx.seen.add(url)
    ctx.images.push(url)
  }
  return `![${alt}](${url})`
}

/** Trims a paragraph, tidies spaces around hard breaks, and escapes line-start syntax. */
function finishParagraph(inline: string): string {
  const t = inline
    .replace(/[ \t]+\\\n/g, '\\\n')
    .replace(/\\\n[ \t]+/g, '\\\n')
    .replace(/(?:\\\n)+$/g, '')
    .replace(/^(?:\\\n)+/g, '')
    .replace(/ {2,}/g, ' ')
    .trim()
  if (!t) return ''
  return t.split('\n').map(escapeLineStart).join('\n')
}

function codeBlock(pre: DomNode): string {
  const code = kids(pre).find((c) => c.nodeType === ELEMENT && tag(c) === 'CODE')
  const lang = /(?:language|lang)-([a-z0-9+#-]{1,20})/i.exec((code ? attr(code, 'class') : null) ?? attr(pre, 'class') ?? '')?.[1]?.toLowerCase() ?? ''
  const text = (pre.textContent ?? '').replace(/\r\n?/g, '\n').replace(/^\n+|\s+$/g, '')
  if (!text.trim()) return ''
  const body = text.length > 60_000 ? text.slice(0, 60_000) + '\n…' : text
  const longest = Math.max(2, ...(body.match(/`+/g) ?? []).map((r) => r.length))
  const fence = '`'.repeat(longest + 1)
  return `${fence}${lang}\n${body}\n${fence}`
}

function listMd(list: DomNode, ctx: Ctx): string {
  const ordered = tag(list) === 'OL'
  let n = Number(attr(list, 'start')) || 1
  const items: string[] = []
  for (const li of kids(list)) {
    if (li.nodeType !== ELEMENT || tag(li) !== 'LI') continue
    const blocks = blocksOf(li, ctx)
    if (!blocks.length) continue
    const marker = ordered ? `${n++}. ` : '- '
    const pad = ' '.repeat(marker.length)
    let body = blocks[0].md
    for (let i = 1; i < blocks.length; i++) body += (blocks[i].list ? '\n' : '\n\n') + blocks[i].md
    items.push(body.split('\n').map((l, i) => (i === 0 ? marker + l : l ? pad + l : '')).join('\n'))
  }
  return items.join('\n')
}

function tableMd(table: DomNode, ctx: Ctx): string {
  const rows: string[][] = []
  const collect = (n: DomNode) => {
    for (const c of kids(n)) {
      if (c.nodeType !== ELEMENT) continue
      const t = tag(c)
      if (t === 'TR') {
        const cells = kids(c).filter((x) => x.nodeType === ELEMENT && (tag(x) === 'TD' || tag(x) === 'TH'))
        rows.push(cells.map((x) => finishParagraph(inlineOf(x, ctx)).replace(/\n|\\$/g, ' ').trim()))
      } else if (t === 'THEAD' || t === 'TBODY' || t === 'TFOOT') collect(c)
    }
  }
  collect(table)
  const filled = rows.filter((r) => r.some((c) => c))
  const width = Math.max(0, ...filled.map((r) => r.length))
  // a one-column "table" is page layout, not data: show its cells as paragraphs
  if (width < 2) return filled.map((r) => r[0]).filter(Boolean).join('\n\n')
  const line = (r: string[]) => '| ' + Array.from({ length: width }, (_, i) => r[i] ?? '').join(' | ') + ' |'
  const head = filled[0]
  return [line(head), '|' + ' --- |'.repeat(width), ...filled.slice(1, 301).map(line)].join('\n')
}

// --- plain text ------------------------------------------------------------------------------------

/** Pasted article text -> Markdown paragraphs, escaped like page text. */
export function plainTextToMarkdown(text: string, maxChars = 200_000): string {
  const clean = text.replace(/\r\n?/g, '\n').replace(/[\u0000-\u0008\u000b\u000c\u000e-\u001f\u007f]/g, '').slice(0, maxChars)
  const hasBlank = /\n[ \t]*\n/.test(clean)
  const parts = hasBlank ? clean.split(/\n[ \t]*\n+/) : clean.split('\n')
  return parts
    .map((p) => finishParagraph(escapeInline(p.replace(/\s+/g, ' '))))
    .filter(Boolean)
    .join('\n\n')
}
