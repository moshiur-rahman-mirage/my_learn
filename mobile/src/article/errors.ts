export type ArticleErrorCode = 'offline' | 'timeout' | 'http' | 'notHtml' | 'tooLarge' | 'badUrl' | 'empty' | 'cancelled' | 'extractor' | 'notReady'

/** A failure while saving an article, with a code the screen turns into a plain message. */
export class ArticleError extends Error {
  constructor(readonly code: ArticleErrorCode, message: string, readonly status?: number) {
    super(message)
    this.name = 'ArticleError'
  }
}

export function describeError(e: unknown): string {
  if (e instanceof ArticleError) {
    switch (e.code) {
      case 'offline': return 'No internet connection.'
      case 'timeout': return 'The site took too long to answer.'
      case 'http': return e.status === 401 || e.status === 403 ? 'The site refused to share this page (login or paywall).' : `The site answered with an error (${e.status ?? '?'}).`
      case 'notHtml': return 'This link is not a web page.'
      case 'tooLarge': return 'The page is too large to save.'
      case 'badUrl': return 'This is not a valid web link.'
      case 'empty': return 'No readable article text was found.'
      case 'cancelled': return 'Cancelled.'
      case 'notReady': return 'The page reader is not ready yet. Try again in a moment.'
      case 'extractor': return e.message || 'Could not read this page.'
    }
  }
  return e instanceof Error ? e.message : 'Something went wrong.'
}
