import { cleanTitle } from './url'
import { convertToMarkdown, type DomNode } from './markdown'

/** What the extractor returns for one page (it runs inside the extractor WebView, or in tests on linkedom). */
export interface ExtractedArticle {
  title: string
  byline: string | null
  siteName: string | null
  /** Markdown with absolute http(s) image URLs still in it */
  markdown: string
  images: string[]
  /** the page's main picture (og:image / twitter:image, else the first picture of the article), absolute http(s) URL */
  leadImage?: string | null
  /** readable characters, to spot paywalls and empty pages */
  textLength: number
  truncated: boolean
}

interface ReadabilityResult {
  title?: string | null
  byline?: string | null
  siteName?: string | null
  content?: string | null
  textContent?: string | null
}

/** Readability's constructor shape (the library is bundled into the WebView only, not into the app). */
export type ReadabilityCtor = new (doc: unknown, options?: object) => { parse(): ReadabilityResult | null }

/** The parts of a Document the extractor needs. */
export interface DocLike {
  title?: string
  documentElement?: DomNode | null
  body?: DomNode | null
  querySelector?: (sel: string) => { getAttribute(n: string): string | null } | null
}

/**
 * Reads the main article out of a parsed page (the document is modified: pass a throwaway parse). Readability picks the content block; the Markdown
 * converter turns it into safe Markdown. `parseHtml` turns Readability's cleaned HTML back into a DOM.
 */
export function extractArticle(
  doc: DocLike,
  url: string,
  Readability: ReadabilityCtor,
  parseHtml: (html: string) => DomNode,
  options: { maxChars?: number } = {},
): ExtractedArticle | null {
  const meta = (sel: string) => doc.querySelector?.(sel)?.getAttribute('content') ?? null
  const ogTitle = meta('meta[property="og:title"]')
  const ogSite = meta('meta[property="og:site_name"]')
  const ogImage = meta('meta[property="og:image"]') ?? meta('meta[property="og:image:url"]') ?? meta('meta[name="twitter:image"]') ?? meta('meta[property="twitter:image"]')
  let result: ReadabilityResult | null = null
  try {
    result = new Readability(doc, { charThreshold: 200, keepClasses: true }).parse()
  } catch {
    result = null
  }
  if (!result?.content) return null
  const root = parseHtml(result.content)
  const converted = convertToMarkdown(root, { baseUrl: url, maxChars: options.maxChars })
  const text = (result.textContent ?? root.textContent ?? '').replace(/\s+/g, ' ').trim()
  return {
    title: cleanTitle(result.title || ogTitle || doc.title || ''),
    byline: cleanTitle(result.byline, 200) || null,
    siteName: cleanTitle(result.siteName || ogSite, 100) || null,
    markdown: converted.markdown,
    images: converted.images,
    leadImage: absoluteHttpUrl(ogImage, url) ?? converted.images[0] ?? null,
    textLength: text.length,
    truncated: converted.truncated,
  }
}

/** An http(s) address from a meta tag value, made absolute against the page; anything else is null. */
export function absoluteHttpUrl(value: string | null | undefined, base: string): string | null {
  const v = (value ?? '').trim()
  if (!v || v.length > 2000) return null
  try {
    const u = new URL(v, base)
    return u.protocol === 'http:' || u.protocol === 'https:' ? u.href : null
  } catch {
    return null
  }
}
