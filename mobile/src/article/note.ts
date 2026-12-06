import { MAX_NOTE_CHARS } from './limits'
import { escapeInline, plainTextToMarkdown, safeHttpUrl } from './markdown'
import { cleanTitle, hostOf } from './url'

export interface NoteParts {
  title: string
  url: string
  /** yyyy-MM-dd */
  day: string
  byline?: string | null
  siteName?: string | null
  /** Markdown, already safe (from the converter or plainTextToMarkdown) */
  body: string
  /** lead picture as a data: URI, shown above the title */
  leadImage?: string | null
  kind: 'article' | 'pasted' | 'link'
}

/** The site's name for the header: the page's own name when it matches the domain, otherwise the domain (e.g. "Wikimedia Foundation, Inc." becomes wikipedia.org). */
export function displaySite(siteName: string | null | undefined, url: string): string {
  const host = (hostOf(url) || '').replace(/^www\./, '')
  const label = host.split('.').slice(-2, -1)[0]?.toLowerCase() ?? ''
  const name = (siteName ?? '').trim()
  if (name && label && name.toLowerCase().replace(/[^a-z0-9]/g, '').includes(label.replace(/[^a-z0-9]/g, ''))) return name
  return host || name || 'the web'
}

/** Bylines that say nothing ("Contributors to Wikimedia projects", "Staff", "admin") are left out. */
export function usefulByline(byline: string | null | undefined): string | null {
  const t = (byline ?? '').replace(/\s+/g, ' ').trim()
  if (!t || /^(?:by\s+)?(?:contributors?|staff|admin|editors?|unknown|anonymous)/i.test(t)) return null
  return cleanTitle(t.replace(/^by\s+/i, ''), 120)
}

/** The note of a saved article, in a reader-view layout: title, then site · author · date, then the text. */
export function buildNoteMarkdown(p: NoteParts): string {
  const href = safeHttpUrl(p.url)
  const host = escapeInline(displaySite(p.siteName, p.url))
  const source = href ? `[${host}](${href})` : host
  const author = usefulByline(p.byline)
  const parts = [source]
  if (author) parts.push(`by ${escapeInline(author)}`)
  parts.push(`saved ${p.day}`)
  const lead = safeDataImage(p.leadImage) ? `![](${p.leadImage})

` : ''
  const head = `${lead}# ${escapeInline(cleanTitle(p.title) || 'Untitled')}

*${parts.join(' · ')}*

---

`
  let body = p.body.trim()
  if (p.kind === 'link' && !body) {
    body = href
      ? `Only the link was saved. Open the source to read it online:\n\n[${escapeInline(href)}](${href})`
      : 'Only the link was saved.'
  }
  return head + fitBody(body, MAX_NOTE_CHARS - head.length)
}

/** Only a plain base64 raster data: URI may be embedded as the lead picture. */
export function safeDataImage(uri: string | null | undefined): uri is string {
  return !!uri && /^data:image\/(?:png|jpeg|gif|webp);base64,[A-Za-z0-9+/=]+$/.test(uri)
}

/** The lead picture (data: URI) a saved note starts with, or null. Only the first line is looked at. */
export function leadImageOf(markdown: string | null | undefined): string | null {
  const m = /^!\[\]\((data:image\/[a-z]+;base64,[A-Za-z0-9+/=]+)\)/.exec(markdown ?? '')
  return m ? m[1] : null
}

/** Keeps the note under the size the desktop accepts: drops embedded images (largest first), then cuts text at a paragraph. */
export function fitBody(body: string, max: number): string {
  let text = body
  const images = (): { at: number; len: number }[] => {
    const found: { at: number; len: number }[] = []
    const re = /!\[(?:\\.|[^\]\\])*\]\(data:image\/[a-z]+;base64,[A-Za-z0-9+/=]+\)/g
    for (let m = re.exec(text); m; m = re.exec(text)) found.push({ at: m.index, len: m[0].length })
    return found
  }
  while (text.length > max) {
    const imgs = images().sort((a, b) => b.len - a.len)
    if (!imgs.length) break
    text = text.slice(0, imgs[0].at) + text.slice(imgs[0].at + imgs[0].len)
  }
  if (text.length <= max) return text
  const cut = text.lastIndexOf('\n\n', max - 80)
  return text.slice(0, cut > max / 2 ? cut : max - 80).trimEnd() + '\n\n*(The rest of the article was too long to keep; open the source link to read on.)*'
}

/** Pasted article text as a note body. */
export function pastedBody(text: string): string {
  return plainTextToMarkdown(text)
}

/** The first lines of a Markdown body as plain text, for the preview. */
export function previewText(markdown: string, maxChars = 420): string {
  const plain = markdown
    .replace(/!\[[^\]]*\]\([^)]*\)/g, '')
    .replace(/\[([^\]]*)\]\([^)]*\)/g, '$1')
    .replace(/^[#>\-*+\s]+/gm, '')
    .replace(/\\(.)/g, '$1')
    .replace(/[*_`~]/g, '')
    .replace(/[ 	]+$/gm, '')
    .replace(/\n{2,}/g, '\n')
    .trim()
  return plain.length > maxChars ? plain.slice(0, maxChars).trimEnd() + '…' : plain
}
