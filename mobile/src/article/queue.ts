import { MAX_QUEUE, MAX_QUEUE_ATTEMPTS } from './limits'
import { canonicalUrl, isFetchableUrl } from './url'

/** A link saved while offline, to download when the app next has internet. */
export interface QueueEntry {
  url: string
  titleHint: string | null
  addedAt: string
  attempts: number
  lastError: string | null
}

export type EnqueueResult = { queue: QueueEntry[]; added: boolean; reason?: 'duplicate' | 'full' | 'invalid' }

export function parseQueue(json: string | null | undefined): QueueEntry[] {
  if (!json) return []
  let raw: unknown
  try {
    raw = JSON.parse(json)
  } catch {
    return []
  }
  if (!Array.isArray(raw)) return []
  const out: QueueEntry[] = []
  for (const e of raw) {
    if (!e || typeof e !== 'object') continue
    const o = e as Record<string, unknown>
    if (typeof o.url !== 'string' || !isFetchableUrl(o.url)) continue
    out.push({
      url: o.url,
      titleHint: typeof o.titleHint === 'string' ? o.titleHint : null,
      addedAt: typeof o.addedAt === 'string' ? o.addedAt : '',
      attempts: typeof o.attempts === 'number' && o.attempts >= 0 ? Math.floor(o.attempts) : 0,
      lastError: typeof o.lastError === 'string' ? o.lastError : null,
    })
  }
  return out.slice(0, MAX_QUEUE)
}

export function serializeQueue(queue: QueueEntry[]): string {
  return JSON.stringify(queue)
}

export function enqueue(queue: QueueEntry[], url: string, titleHint: string | null, now: string): EnqueueResult {
  if (!isFetchableUrl(url)) return { queue, added: false, reason: 'invalid' }
  const key = canonicalUrl(url)
  if (queue.some((e) => canonicalUrl(e.url) === key)) return { queue, added: false, reason: 'duplicate' }
  if (queue.length >= MAX_QUEUE) return { queue, added: false, reason: 'full' }
  return { queue: [...queue, { url, titleHint, addedAt: now, attempts: 0, lastError: null }], added: true }
}

export function removeFromQueue(queue: QueueEntry[], url: string): QueueEntry[] {
  const key = canonicalUrl(url)
  return queue.filter((e) => canonicalUrl(e.url) !== key)
}

export function recordFailure(queue: QueueEntry[], url: string, error: string): QueueEntry[] {
  const key = canonicalUrl(url)
  return queue.map((e) => (canonicalUrl(e.url) === key ? { ...e, attempts: e.attempts + 1, lastError: error } : e))
}

/** An entry that failed too often for a reason that isn't "no internet": saved as a plain link instead. */
export function isGivenUp(entry: QueueEntry): boolean {
  return entry.attempts >= MAX_QUEUE_ATTEMPTS
}
