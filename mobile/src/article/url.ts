import { MAX_TITLE_CHARS } from './limits'

/** What an app put in the Share sheet: the first web link, and any other text as a title hint. */
export interface SharedLink {
  url: string | null
  titleHint: string | null
}

const URL_IN_TEXT = /\bhttps?:\/\/[^\s<>"'`]+/i
const TRAILING = /[.,;:!?)\]}>'"”’]+$/

/** Collapses whitespace and cuts to the title limit. */
export function cleanTitle(raw: string | null | undefined, max = MAX_TITLE_CHARS): string {
  const t = (raw ?? '').replace(/[\u0000-\u001f\u007f\u200b-\u200f\u202a-\u202e\ufeff]/g, ' ').replace(/\s+/g, ' ').trim()
  if (t.length <= max) return t
  let cut = t.slice(0, max - 1)
  // never leave half of an emoji (a lone high surrogate) at the cut
  if (/[\ud800-\udbff]$/.test(cut)) cut = cut.slice(0, -1)
  return cut.trimEnd() + '…'
}

/**
 * Chrome shares "Title\nhttps://…" (older versions: just the link); other apps add words around it.
 * Only http(s) links count: javascript:, file:, intent: and friends are never picked up.
 */
export function extractSharedLink(text: string | null | undefined, metaTitle?: string | null): SharedLink {
  const raw = (text ?? '').slice(0, 20_000)
  const m = URL_IN_TEXT.exec(raw)
  let url: string | null = null
  if (m) {
    const candidate = m[0].replace(TRAILING, '')
    if (isFetchableUrl(candidate)) url = candidate
  }
  let hint = m ? (raw.slice(0, m.index) + ' ' + raw.slice(m.index + m[0].length)) : raw
  hint = hint.replace(/^[\s"'“”‘’\-–—:|]+|[\s"'“”‘’\-–—:|]+$/g, '')
  const title = cleanTitle(metaTitle) || (m ? cleanTitle(hint) : '')
  return { url, titleHint: title || null }
}

/** http(s) with a host, no embedded credentials, not absurdly long. */
export function isFetchableUrl(raw: string): boolean {
  if (raw.length > 2000) return false
  let u: URL
  try {
    u = new URL(raw)
  } catch {
    return false
  }
  return (u.protocol === 'http:' || u.protocol === 'https:') && u.hostname.length > 0 && !u.username && !u.password
}

const TRACKING = /^(utm_[a-z]+|fbclid|gclid|dclid|msclkid|mc_cid|mc_eid|igshid|yclid|ref|ref_src|ref_url|source|spm|_hsenc|_hsmi|cmpid|ocid|share|s_cid)$/i

/**
 * The key two links to the same article share: lower-case host without "www." / "m.", no fragment, no
 * tracking parameters, sorted query, no trailing slash, https and http equal. Used for duplicate detection.
 */
export function canonicalUrl(raw: string): string {
  let u: URL
  try {
    u = new URL(raw.trim())
  } catch {
    return raw.trim()
  }
  const host = u.hostname.toLowerCase().replace(/^(www|m|mobile|amp)\./, '')
  const params = [...u.searchParams.entries()].filter(([k]) => !TRACKING.test(k)).sort(([a], [b]) => (a < b ? -1 : a > b ? 1 : 0))
  const query = params.length ? '?' + params.map(([k, v]) => `${encodeURIComponent(k)}=${encodeURIComponent(v)}`).join('&') : ''
  const path = u.pathname.replace(/\/+$/, '') || ''
  const port = u.port && u.port !== '80' && u.port !== '443' ? ':' + u.port : ''
  // "#/page" and "#!/page" are routes in single-page sites (different articles), not in-page anchors
  const route = /^#!?\//.test(u.hash) ? u.hash : ''
  return `${host}${port}${path}${query}${route}`
}

/** "example.com" for display. */
export function hostOf(raw: string): string {
  try {
    return new URL(raw).hostname.replace(/^www\./, '')
  } catch {
    return ''
  }
}
