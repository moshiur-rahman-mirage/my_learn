import { ArticleError } from './errors'
import type { ExtractedArticle } from './extract'
import type { ExtractRequest } from './capture'

type Extractor = (req: ExtractRequest) => Promise<ExtractedArticle | null>

let current: Extractor | null = null
const waiting: ((e: Extractor) => void)[] = []

/** The hidden WebView registers itself here once it is ready, so any screen can read a page. */
export function registerExtractor(fn: Extractor | null): void {
  current = fn
  if (fn) while (waiting.length) waiting.shift()!(fn)
}

export async function runExtractor(req: ExtractRequest, waitMs = 15_000): Promise<ExtractedArticle | null> {
  const fn = current ?? (await new Promise<Extractor>((resolve, reject) => {
    const t = setTimeout(() => reject(new ArticleError('notReady', 'The page reader is not ready')), waitMs)
    waiting.push((e) => {
      clearTimeout(t)
      resolve(e)
    })
  }))
  return fn(req)
}
