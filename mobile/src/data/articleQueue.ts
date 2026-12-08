import type { Db } from '@/db/types'
import { nowIso } from '@/domain/dates'
import { ArticleError } from '@/article/errors'
import { captureArticle, type CaptureDeps } from '@/article/capture'
import { enqueue, isGivenUp, parseQueue, recordFailure, removeFromQueue, serializeQueue, type QueueEntry } from '@/article/queue'
import { findSavedArticle, saveArticle } from './savedArticles'

const KEY = 'article_queue'

/** The links waiting for internet. Kept in app_meta, which is local to this phone and never synced. */
export async function loadQueue(db: Db): Promise<QueueEntry[]> {
  return parseQueue((await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [KEY]))?.value)
}

async function storeQueue(db: Db, queue: QueueEntry[]): Promise<void> {
  if (queue.length === 0) await db.run('DELETE FROM app_meta WHERE key = ?', [KEY])
  else await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [KEY, serializeQueue(queue)])
}

export async function queueLink(db: Db, url: string, titleHint: string | null) {
  const result = enqueue(await loadQueue(db), url, titleHint, nowIso())
  if (result.added) await storeQueue(db, result.queue)
  return result
}

export async function unqueueLink(db: Db, url: string): Promise<void> {
  await storeQueue(db, removeFromQueue(await loadQueue(db), url))
}

export interface QueueRun {
  saved: number
  stillWaiting: number
}

/**
 * Downloads queued links one by one. Stops at the first "no internet" (they stay queued). A link that fails
 * for another reason is retried on later runs; after too many failures it is saved as a plain link so it is
 * not lost.
 */
export async function processQueue(db: Db, deps: CaptureDeps, signal?: AbortSignal): Promise<QueueRun> {
  let saved = 0
  for (const entry of await loadQueue(db)) {
    if (signal?.aborted) break
    if (await findSavedArticle(db, entry.url)) {
      await unqueueLink(db, entry.url)
      continue
    }
    try {
      const draft = await captureArticle(entry.url, entry.titleHint, deps, { signal })
      await saveArticle(db, {
        title: draft.title, url: entry.url, byline: draft.byline, siteName: draft.siteName, leadImage: draft.leadImage,
        body: draft.thin ? '' : draft.body, kind: draft.thin ? 'link' : 'article',
      })
      await unqueueLink(db, entry.url)
      saved++
    } catch (e) {
      if (e instanceof ArticleError && (e.code === 'offline' || e.code === 'cancelled' || e.code === 'notReady')) break
      // a slow connection is not the link's fault: it stays queued without using up an attempt (the
      // others still get their turn)
      if (e instanceof ArticleError && e.code === 'timeout') continue
      const next = recordFailure(await loadQueue(db), entry.url, e instanceof Error ? e.message : 'failed')
      const failed = next.find((x) => x.url === entry.url)
      if (failed && isGivenUp(failed)) {
        await saveArticle(db, { title: entry.titleHint || entry.url, url: entry.url, kind: 'link', body: '' })
        await storeQueue(db, removeFromQueue(next, entry.url))
        saved++
      } else await storeQueue(db, next)
    }
  }
  return { saved, stillWaiting: (await loadQueue(db)).length }
}
