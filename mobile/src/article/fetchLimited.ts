import { ArticleError } from './errors'
import { FETCH_TIMEOUT_MS, MAX_PAGE_BYTES } from './limits'
import { isFetchableUrl } from './url'

export const DESKTOP_UA = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36'

export interface FetchedBytes {
  bytes: Uint8Array
  contentType: string
  /** the address after redirects */
  finalUrl: string
}

interface ReaderLike {
  read(): Promise<{ done: boolean; value?: Uint8Array }>
  cancel(reason?: unknown): Promise<void> | void
}

interface ResponseLike {
  ok: boolean
  status: number
  url?: string
  headers: { get(name: string): string | null }
  body?: { getReader(): ReaderLike } | null
  arrayBuffer(): Promise<ArrayBuffer>
}

export type FetchLike = (url: string, init: { headers: Record<string, string>; signal: AbortSignal; redirect: 'follow' }) => Promise<ResponseLike>

/** Reads a stream into one array, giving up as soon as it grows past `max` (the rest is never downloaded). */
export async function readLimited(reader: ReaderLike, max: number): Promise<Uint8Array> {
  const chunks: Uint8Array[] = []
  let total = 0
  for (;;) {
    const { done, value } = await reader.read()
    if (done) break
    if (!value) continue
    total += value.length
    if (total > max) {
      await reader.cancel()
      throw new ArticleError('tooLarge', 'The download is larger than the limit')
    }
    chunks.push(value)
  }
  const out = new Uint8Array(total)
  let at = 0
  for (const c of chunks) {
    out.set(c, at)
    at += c.length
  }
  return out
}

export interface FetchOptions {
  maxBytes?: number
  timeoutMs?: number
  accept?: string
  signal?: AbortSignal
  fetchImpl?: FetchLike
  /** called with the response's content type before the body is read; throw to refuse it */
  checkType?: (contentType: string) => void
}

/** GET with a timeout, a size cap, redirects followed, http(s) only and a desktop browser's User-Agent. */
export async function fetchBytes(url: string, options: FetchOptions = {}): Promise<FetchedBytes> {
  if (!isFetchableUrl(url)) throw new ArticleError('badUrl', 'Not a web link')
  const maxBytes = options.maxBytes ?? MAX_PAGE_BYTES
  const controller = new AbortController()
  let timedOut = false
  const timer = setTimeout(() => {
    timedOut = true
    controller.abort()
  }, options.timeoutMs ?? FETCH_TIMEOUT_MS)
  const onAbort = () => controller.abort()
  if (options.signal?.aborted) controller.abort()
  options.signal?.addEventListener('abort', onAbort)
  try {
    const doFetch = options.fetchImpl ?? ((u, init) => fetch(u, init as RequestInit) as unknown as Promise<ResponseLike>)
    const res = await doFetch(url, {
      headers: { 'User-Agent': DESKTOP_UA, Accept: options.accept ?? 'text/html,application/xhtml+xml;q=0.9,*/*;q=0.5', 'Accept-Language': 'en-US,en;q=0.8' },
      signal: controller.signal,
      redirect: 'follow',
    })
    if (!res.ok) throw new ArticleError('http', `HTTP ${res.status}`, res.status)
    const finalUrl = res.url && isFetchableUrl(res.url) ? res.url : url
    if (res.url && !isFetchableUrl(res.url)) throw new ArticleError('badUrl', 'The link redirected to something that is not a web page')
    const contentType = res.headers.get('content-type') ?? ''
    options.checkType?.(contentType)
    const declared = Number(res.headers.get('content-length'))
    if (Number.isFinite(declared) && declared > maxBytes) {
      await res.body?.getReader().cancel()
      throw new ArticleError('tooLarge', 'The download is larger than the limit')
    }
    let bytes: Uint8Array
    if (res.body) bytes = await readLimited(res.body.getReader(), maxBytes)
    else {
      bytes = new Uint8Array(await res.arrayBuffer())
      if (bytes.length > maxBytes) throw new ArticleError('tooLarge', 'The download is larger than the limit')
    }
    return { bytes, contentType, finalUrl }
  } catch (e) {
    if (e instanceof ArticleError) throw e
    if (options.signal?.aborted) throw new ArticleError('cancelled', 'Cancelled')
    if (timedOut) throw new ArticleError('timeout', 'Timed out')
    if (controller.signal.aborted) throw new ArticleError('cancelled', 'Cancelled')
    throw new ArticleError('offline', e instanceof Error ? e.message : 'Network error')
  } finally {
    clearTimeout(timer)
    options.signal?.removeEventListener('abort', onAbort)
  }
}

/** Pages must be HTML, XHTML or plain text. */
export function requireHtml(contentType: string): void {
  if (contentType && !/(text\/html|application\/xhtml|text\/plain)/i.test(contentType)) {
    throw new ArticleError('notHtml', `Not a web page (${contentType.split(';')[0]})`)
  }
}

/** The text encoding of a page: the HTTP header, else a <meta charset>, else UTF-8. */
export function detectCharset(contentType: string, bytes: Uint8Array): string {
  const fromHeader = /charset\s*=\s*["']?([\w.:-]+)/i.exec(contentType)?.[1]
  if (fromHeader) return fromHeader.toLowerCase()
  let head = ''
  const n = Math.min(bytes.length, 4096)
  for (let i = 0; i < n; i++) head += String.fromCharCode(bytes[i])
  const meta = /<meta[^>]+charset\s*=\s*["']?([\w.:-]+)/i.exec(head)?.[1]
  return (meta ?? 'utf-8').toLowerCase()
}
