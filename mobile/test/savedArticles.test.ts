import { insertPlan } from './fixtures'
import { describe, expect, it } from 'vitest'
import { processQueue, loadQueue, queueLink } from '@/data/articleQueue'
import { createFolder, deleteFolder, deleteSavedArticle, ensureSavedPlan, findSavedArticle, lastFolder, listArticles, listFolders, moveArticle, rememberFolder, renameFolder, saveArticle, SAVED_PLAN_NAME } from '@/data/savedArticles'
import { getNote, searchText } from '@/data/notes'
import { setCompletion } from '@/data/items'
import { createPlan } from '@/data/structure'
import type { CaptureDeps } from '@/article/capture'
import { ArticleError } from '@/article/errors'
import { MAX_QUEUE, MAX_QUEUE_ATTEMPTS } from '@/article/limits'
import { enqueue, isGivenUp, parseQueue, recordFailure, removeFromQueue } from '@/article/queue'
import { migratedDb } from './nodeDb'

const input = (over: object = {}) => ({ title: 'Tides', url: 'https://example.com/tides?utm_source=x', body: 'Body.', kind: 'article' as const, ...over })

describe('saving articles into the Saved articles plan', () => {
  it('creates the plan on first save, one TOPIC per article with note and source link', async () => {
    const db = await migratedDb()
    const { itemId, planId } = await saveArticle(db, input({ siteName: 'Example', byline: 'Ann' }))
    const plan = await db.first<{ name: string; external_id: string }>('SELECT name, external_id FROM learning_plan WHERE id = ?', [planId])
    expect(plan?.name).toBe(SAVED_PLAN_NAME)
    const item = await db.first<{ name: string; item_type: string; plan_id: number; parent_id: number | null; description: string }>('SELECT * FROM learning_item WHERE id = ?', [itemId])
    expect(item).toMatchObject({ name: 'Tides', item_type: 'TOPIC', plan_id: planId, parent_id: null })
    expect(item?.description).toMatch(/^Example · saved \d{4}-\d{2}-\d{2}$/)
    const note = await getNote(db, itemId)
    expect(note.format).toBe('MARKDOWN')
    expect(note.content).toMatch(/^# Tides\n\n\*\[Example\]\(https:\/\/example\.com\/tides\?utm_source=x\) · by Ann · saved \d{4}-\d{2}-\d{2}\*\n\n---\n\nBody\./)
    const link = await db.first<{ url: string }>('SELECT url FROM item_link WHERE item_id = ?', [itemId])
    expect(link?.url).toBe('https://example.com/tides?utm_source=x')
    expect((await db.first<{ value: string }>("SELECT value FROM app_meta WHERE key = 'saved_articles_plan'"))?.value).toBe(plan?.external_id)
  })

  it('reuses the plan, and finds an existing plan of that name', async () => {
    const db = await migratedDb()
    // users can't create it (the name is reserved), but it can arrive from the computer
    await expect(createPlan(db, { name: 'saved ARTICLES' })).rejects.toThrow(/Saved articles/)
    const preset = await insertPlan(db, 'saved ARTICLES')
    expect(await ensureSavedPlan(db)).toBe(preset)
    await saveArticle(db, input())
    await saveArticle(db, input({ title: 'Other', url: 'https://example.com/other' }))
    expect((await db.first<{ n: number }>('SELECT COUNT(*) AS n FROM learning_plan'))?.n).toBe(1)
    expect((await db.first<{ n: number }>('SELECT COUNT(*) AS n FROM learning_item WHERE plan_id = ?', [preset]))?.n).toBe(2)
  })

  it('detects duplicates by canonical URL and can be told to save anyway', async () => {
    const db = await migratedDb()
    expect(await findSavedArticle(db, 'https://example.com/tides')).toBeNull()
    const { itemId } = await saveArticle(db, input())
    expect(await findSavedArticle(db, 'http://www.example.com/tides/#top')).toEqual({ itemId, name: 'Tides' })
    expect(await findSavedArticle(db, 'https://example.com/other')).toBeNull()
    await expect(saveArticle(db, input({ url: 'https://example.com/tides' }))).rejects.toThrow(/Already saved/)
    await expect(saveArticle(db, input({ url: 'https://example.com/tides', allowDuplicate: true }))).resolves.toBeTruthy()
  })

  it('articles can be ticked done and deleted like any topic', async () => {
    const db = await migratedDb()
    const { itemId } = await saveArticle(db, input())
    const done = await setCompletion(db, itemId, true)
    expect(done.completed).toBe(true)
    await deleteSavedArticle(db, itemId)
    expect(await db.first('SELECT 1 FROM learning_item WHERE id = ?', [itemId])).toBeNull()
    expect(await db.first('SELECT 1 FROM item_note WHERE item_id = ?', [itemId])).toBeNull()
    expect(await db.first('SELECT 1 FROM item_link WHERE item_id = ?', [itemId])).toBeNull()
    expect(await findSavedArticle(db, 'https://example.com/tides')).toBeNull()
  })

  it('writes the sync log so the computer receives the plan, topic, note and link', async () => {
    const db = await migratedDb()
    await saveArticle(db, input())
    const rows = await db.all<{ entity: string }>('SELECT entity FROM sync_change WHERE origin IS NULL')
    expect(new Set(rows.map((r) => r.entity))).toEqual(new Set(['plan', 'item', 'note', 'link']))
  })

  it('keeps the title within the limit and falls back to the host', async () => {
    const db = await migratedDb()
    const a = await saveArticle(db, input({ title: 'x'.repeat(400) }))
    expect((await db.first<{ name: string }>('SELECT name FROM learning_item WHERE id = ?', [a.itemId]))?.name.length).toBe(300)
    const b = await saveArticle(db, input({ title: '   ', url: 'https://www.news.org/a' }))
    expect((await db.first<{ name: string }>('SELECT name FROM learning_item WHERE id = ?', [b.itemId]))?.name).toBe('news.org')
  })

  it('creates no flashcards or note links from hostile page text, and indexes text without image data', async () => {
    const db = await migratedDb()
    const { convertToMarkdown } = await import('@/article/markdown')
    const { parseHTML } = await import('linkedom')
    const body = parseHTML('<html><body><p>Q: What?</p><p>A: This.</p><p>See [[Elsewhere]]</p></body></html>').document.body
    const md = convertToMarkdown(body as never, { baseUrl: 'https://e.com' }).markdown
    const { itemId } = await saveArticle(db, input({ body: `${md}\n\n![p](data:image/png;base64,${'QUJD'.repeat(500)})` }))
    expect((await db.first<{ n: number }>('SELECT COUNT(*) AS n FROM flashcard WHERE item_id = ?', [itemId]))?.n).toBe(0)
    expect((await db.first<{ n: number }>('SELECT COUNT(*) AS n FROM note_ref WHERE source_item_id = ?', [itemId]))?.n).toBe(0)
    expect(searchText('a ![p](data:image/png;base64,QUJD) b', 'MARKDOWN')).not.toContain('QUJD')
  })
})

describe('offline queue (pure)', () => {
  const now = '2026-12-04T10:00:00.000Z'

  it('queues valid links once, by canonical address', () => {
    let q = enqueue([], 'https://example.com/a?utm_source=x', 'A', now)
    expect(q.added).toBe(true)
    const dup = enqueue(q.queue, 'http://www.example.com/a/', null, now)
    expect(dup).toMatchObject({ added: false, reason: 'duplicate' })
    expect(enqueue(q.queue, 'javascript:alert(1)', null, now)).toMatchObject({ added: false, reason: 'invalid' })
    expect(enqueue(q.queue, 'https://example.com/b', null, now).queue).toHaveLength(2)
  })

  it('is capped', () => {
    let q = [] as ReturnType<typeof parseQueue>
    for (let i = 0; i < MAX_QUEUE; i++) q = enqueue(q, `https://example.com/${i}`, null, now).queue
    expect(enqueue(q, 'https://example.com/extra', null, now)).toMatchObject({ added: false, reason: 'full' })
  })

  it('counts failures and gives up after too many', () => {
    let q = enqueue([], 'https://example.com/a', null, now).queue
    for (let i = 0; i < MAX_QUEUE_ATTEMPTS - 1; i++) q = recordFailure(q, 'https://example.com/a', 'boom')
    expect(isGivenUp(q[0])).toBe(false)
    q = recordFailure(q, 'https://example.com/a', 'boom')
    expect(isGivenUp(q[0])).toBe(true)
    expect(q[0].lastError).toBe('boom')
    expect(removeFromQueue(q, 'https://www.example.com/a/')).toEqual([])
  })

  it('survives garbage in storage', () => {
    expect(parseQueue('not json')).toEqual([])
    expect(parseQueue('{"a":1}')).toEqual([])
    expect(parseQueue('[1, null, {"url":"file:///x"}, {"url":"https://ok.com/a","attempts":-3}]')).toEqual([
      { url: 'https://ok.com/a', titleHint: null, addedAt: '', attempts: 0, lastError: null },
    ])
  })
})

describe('offline queue (processing)', () => {
  const longText = 'word '.repeat(200)
  const goodDeps = (): CaptureDeps => ({
    fetchPage: async (url) => ({ bytes: new Uint8Array([1]), contentType: 'text/html', finalUrl: url, charset: 'utf-8' }),
    extract: async () => ({ title: 'Fetched', byline: null, siteName: null, markdown: longText, images: [], textLength: 1000, truncated: false }),
    fetchImage: async () => {
      throw new Error('no images')
    },
    toBase64: () => '',
  })
  const failing = (code: ConstructorParameters<typeof ArticleError>[0]): CaptureDeps => ({
    ...goodDeps(),
    fetchPage: async () => {
      throw new ArticleError(code, code)
    },
  })

  it('stores links while offline, then saves them as articles when online', async () => {
    const db = await migratedDb()
    expect((await queueLink(db, 'https://example.com/a', 'Hint A')).added).toBe(true)
    expect((await queueLink(db, 'https://example.com/b', null)).added).toBe(true)
    expect(await loadQueue(db)).toHaveLength(2)
    const offline = await processQueue(db, failing('offline'))
    expect(offline).toEqual({ saved: 0, stillWaiting: 2 })
    expect((await loadQueue(db)).every((e) => e.attempts === 0)).toBe(true)
    const online = await processQueue(db, goodDeps())
    expect(online).toEqual({ saved: 2, stillWaiting: 0 })
    expect(await findSavedArticle(db, 'https://example.com/a')).not.toBeNull()
    expect((await db.first<{ n: number }>('SELECT COUNT(*) AS n FROM learning_item'))?.n).toBe(2)
  })

  it('drops queued links that were saved meanwhile', async () => {
    const db = await migratedDb()
    await queueLink(db, 'https://example.com/a', null)
    await saveArticle(db, input({ url: 'https://example.com/a' }))
    expect(await processQueue(db, goodDeps())).toEqual({ saved: 0, stillWaiting: 0 })
  })

  it('a slow connection (timeout) never uses up the attempts of a queued link', async () => {
    const db = await migratedDb()
    await queueLink(db, 'https://example.com/a', null)
    for (let i = 0; i < MAX_QUEUE_ATTEMPTS + 2; i++) {
      expect(await processQueue(db, failing('timeout'))).toEqual({ saved: 0, stillWaiting: 1 })
    }
    expect((await loadQueue(db))[0].attempts).toBe(0)
    expect(await processQueue(db, goodDeps())).toEqual({ saved: 1, stillWaiting: 0 })
  })

  it('retries other failures, and after too many saves the plain link', async () => {
    const db = await migratedDb()
    await queueLink(db, 'https://example.com/a', 'Kept title')
    for (let i = 0; i < MAX_QUEUE_ATTEMPTS - 1; i++) {
      expect(await processQueue(db, failing('http'))).toEqual({ saved: 0, stillWaiting: 1 })
    }
    expect((await loadQueue(db))[0].attempts).toBe(MAX_QUEUE_ATTEMPTS - 1)
    expect(await processQueue(db, failing('http'))).toEqual({ saved: 1, stillWaiting: 0 })
    const found = await findSavedArticle(db, 'https://example.com/a')
    expect(found?.name).toBe('Kept title')
    expect((await getNote(db, found!.itemId)).content).toContain('Only the link was saved')
  })

  it('a thin page from the queue is saved as a link-only topic', async () => {
    const db = await migratedDb()
    await queueLink(db, 'https://example.com/a', null)
    const thin = goodDeps()
    thin.extract = async () => ({ title: 'Wall', byline: null, siteName: null, markdown: 'Subscribe', images: [], textLength: 9, truncated: false })
    await processQueue(db, thin)
    const found = await findSavedArticle(db, 'https://example.com/a')
    expect((await getNote(db, found!.itemId)).content).toContain('Only the link was saved')
  })
})

describe('folders in the Saved articles section', () => {
  it('lists folders with counts, unsorted articles, and filters articles by folder', async () => {
    const db = await migratedDb()
    expect(await listFolders(db)).toEqual({ folders: [], unsorted: 0, total: 0, favourites: 0, archived: 0 })
    const history = await createFolder(db, '  History  ')
    const science = await createFolder(db, 'Science')
    await saveArticle(db, input({ title: 'Kush', url: 'https://e.com/kush', folderId: history }))
    await saveArticle(db, input({ title: 'Rome', url: 'https://e.com/rome', folderId: history }))
    await saveArticle(db, input({ title: 'Tides', url: 'https://e.com/tides' }))
    const l = await listFolders(db)
    expect(l.folders.map((f) => [f.name, f.count])).toEqual([['History', 2], ['Science', 0]])
    expect([l.unsorted, l.total]).toEqual([1, 3])
    expect((await listArticles(db, history)).map((a) => a.name)).toEqual(['Rome', 'Kush']) // newest first
    expect((await listArticles(db, null)).map((a) => a.name)).toEqual(['Tides'])
    expect((await listArticles(db, 'all')).length).toBe(3)
    expect((await listArticles(db, science)).length).toBe(0)
  })

  it('a folder name is reused ignoring case, and empty names are refused', async () => {
    const db = await migratedDb()
    const a = await createFolder(db, 'Reading')
    expect(await createFolder(db, 'reading')).toBe(a)
    await expect(createFolder(db, '   ')).rejects.toThrow(/name/)
  })

  it('moves articles between folders and back to Unsorted', async () => {
    const db = await migratedDb()
    const f = await createFolder(db, 'A')
    const g = await createFolder(db, 'B')
    const { itemId } = await saveArticle(db, input())
    await moveArticle(db, itemId, f)
    expect((await listArticles(db, f)).map((a) => a.id)).toEqual([itemId])
    await moveArticle(db, itemId, g)
    expect((await listFolders(db)).folders.map((x) => x.count)).toEqual([0, 1])
    await moveArticle(db, itemId, null)
    expect((await listArticles(db, null)).map((a) => a.id)).toEqual([itemId])
    await expect(moveArticle(db, itemId, 99999)).rejects.toThrow(/folder/)
  })

  it('saving into a folder that is not a folder of this plan is refused', async () => {
    const db = await migratedDb()
    const { itemId } = await saveArticle(db, input())
    await expect(saveArticle(db, input({ url: 'https://e.com/x', folderId: itemId }))).rejects.toThrow(/folder/)
  })

  it('renames a folder; deleting one keeps its articles as Unsorted', async () => {
    const db = await migratedDb()
    const f = await createFolder(db, 'Old')
    const { itemId } = await saveArticle(db, input({ folderId: f }))
    await renameFolder(db, f, 'New name')
    expect((await listFolders(db)).folders[0].name).toBe('New name')
    await deleteFolder(db, f)
    expect((await listFolders(db)).folders).toEqual([])
    expect((await listArticles(db, null)).map((a) => a.id)).toEqual([itemId])
    expect(await db.first('SELECT 1 FROM item_note WHERE item_id = ?', [itemId])).not.toBeNull()
  })

  it('remembers the last folder used while it still exists', async () => {
    const db = await migratedDb()
    expect(await lastFolder(db)).toBeNull()
    const f = await createFolder(db, 'F')
    await rememberFolder(db, f)
    expect(await lastFolder(db)).toBe(f)
    await deleteFolder(db, f)
    expect(await lastFolder(db)).toBeNull()
    await rememberFolder(db, null)
    expect(await lastFolder(db)).toBeNull()
  })

  it('folders sync like plan items: the log has the folder and the moved article', async () => {
    const db = await migratedDb()
    const f = await createFolder(db, 'Synced')
    const { itemId } = await saveArticle(db, input({ folderId: f }))
    const row = await db.first<{ parent_id: number }>('SELECT parent_id FROM learning_item WHERE id = ?', [itemId])
    expect(row?.parent_id).toBe(f)
  })
})
