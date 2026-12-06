import { ArticleError } from './errors'
import type { ExtractedArticle } from './extract'
import type { FetchedBytes } from './fetchLimited'
import { embedImages, ImageBudget, sniffImageType } from './images'
import { MAX_BODY_CHARS, MAX_IMAGES, MAX_LEAD_IMAGE_BYTES, MIN_ARTICLE_CHARS } from './limits'
import { canonicalUrl, cleanTitle, hostOf, isFetchableUrl } from './url'

/** The article as fetched and read, ready to preview and save. */
export interface ArticleDraft {
  url: string
  canonical: string
  title: string
  byline: string | null
  siteName: string | null
  /** Markdown body, images already embedded as data: URIs */
  body: string
  /** the lead picture as a data: URI (small enough to keep in the note), if one was found */
  leadImage: string | null
  textLength: number
  /** too little text: probably a paywall, a login wall or a page that needs scripts */
  thin: boolean
  imagesEmbedded: number
  imagesSkipped: number
  truncated: boolean
}

export interface ExtractRequest {
  /** page bytes as base64 and the charset to decode them with */
  b64: string
  charset: string
  url: string
  maxChars: number
}

export interface CaptureDeps {
  fetchPage(url: string, signal?: AbortSignal): Promise<FetchedBytes & { charset: string }>
  extract(req: ExtractRequest): Promise<ExtractedArticle | null>
  fetchImage(url: string, signal?: AbortSignal): Promise<FetchedBytes>
  toBase64(bytes: Uint8Array): string
}

export type CaptureProgress = { step: 'fetching' } | { step: 'reading' } | { step: 'images'; done: number; total: number }

const IMAGE_BATCH = 4

/** Fetch, read and clean one article. Never throws for "no text found"; that is a draft with thin = true. */
export async function captureArticle(
  url: string,
  titleHint: string | null,
  deps: CaptureDeps,
  options: { signal?: AbortSignal; onProgress?: (p: CaptureProgress) => void; budget?: ImageBudget } = {},
): Promise<ArticleDraft> {
  if (!isFetchableUrl(url)) throw new ArticleError('badUrl', 'Not a web link')
  const { signal, onProgress } = options
  const cancelled = () => {
    if (signal?.aborted) throw new ArticleError('cancelled', 'Cancelled')
  }
  onProgress?.({ step: 'fetching' })
  const page = await deps.fetchPage(url, signal)
  cancelled()
  onProgress?.({ step: 'reading' })
  const article = await deps.extract({ b64: deps.toBase64(page.bytes), charset: page.charset, url: page.finalUrl, maxChars: MAX_BODY_CHARS })
  cancelled()
  const title = cleanTitle(article?.title) || cleanTitle(titleHint) || hostOf(url) || 'Saved article'
  const base: ArticleDraft = {
    url,
    canonical: canonicalUrl(page.finalUrl !== url ? page.finalUrl : url),
    title,
    byline: article?.byline ?? null,
    siteName: article?.siteName ?? null,
    body: '',
    leadImage: null,
    textLength: article?.textLength ?? 0,
    thin: !article || article.textLength < MIN_ARTICLE_CHARS,
    imagesEmbedded: 0,
    imagesSkipped: 0,
    truncated: article?.truncated ?? false,
  }
  if (!article || !article.markdown.trim()) return { ...base, thin: true }

  const budget = options.budget ?? new ImageBudget()
  const leadUrl = article.leadImage ?? null
  let leadImage: string | null = null
  if (leadUrl) {
    const lead = await downloadImage(leadUrl, deps, MAX_LEAD_IMAGE_BYTES, signal)
    cancelled()
    if (lead) leadImage = `data:${lead.type};base64,${deps.toBase64(lead.bytes)}`
  }
  // the lead picture is shown at the top, so the same picture is not embedded again inside the text
  const wanted = article.images.filter((u) => !(leadImage && u === leadUrl)).slice(0, 40)
  const data = new Map<string, string>()
  let tried = 0
  for (let i = 0; i < wanted.length && budget.canTry(); i += IMAGE_BATCH) {
    const batch = wanted.slice(i, i + IMAGE_BATCH).slice(0, Math.max(0, MAX_IMAGES - tried))
    if (!batch.length) break
    tried += batch.length
    onProgress?.({ step: 'images', done: Math.min(i, wanted.length), total: Math.min(wanted.length, MAX_IMAGES) })
    const got = await Promise.all(batch.map((u) => downloadImage(u, deps, budget.maxDownload, signal)))
    cancelled()
    batch.forEach((u, k) => {
      const img = got[k]
      if (img && budget.take(img.bytes.length)) data.set(u, `data:${img.type};base64,${deps.toBase64(img.bytes)}`)
    })
  }
  const body = embedImages(article.markdown, data)
  return { ...base, body, leadImage, imagesEmbedded: data.size, imagesSkipped: article.images.length - data.size }
}

async function downloadImage(url: string, deps: CaptureDeps, max: number, signal?: AbortSignal) {
  try {
    const r = await deps.fetchImage(url, signal)
    if (r.bytes.length > max) return null
    const type = sniffImageType(r.bytes)
    return type ? { bytes: r.bytes, type } : null
  } catch (e) {
    if (e instanceof ArticleError && e.code === 'cancelled') throw e
    return null // a missing picture never stops the article
  }
}
