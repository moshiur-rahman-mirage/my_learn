import { describe, expect, it } from 'vitest'
import { Readability } from '@mozilla/readability'
import { parseHTML } from 'linkedom'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { captureArticle, type CaptureDeps } from '@/article/capture'
import { ArticleError } from '@/article/errors'
import { absoluteHttpUrl, extractArticle, type ExtractedArticle } from '@/article/extract'
import type { DomNode } from '@/article/markdown'
import { MAX_LEAD_IMAGE_BYTES } from '@/article/limits'
import { buildNoteMarkdown, leadImageOf, safeDataImage } from '@/article/note'
import {
  archiveRead, createFolder, deleteSavedArticle, getThumbnail, listArticles, listFolders, moveArticle, readFlags,
  saveArticle, searchArticles, setArchived, setFavourite,
} from '@/data/savedArticles'
import { addHighlight, clearHighlights, deleteHighlight, highlightCounts, listHighlights, updateHighlight } from '@/data/highlights'
import { setCompletion } from '@/data/items'
import { createItem, createPlan } from '@/data/structure'
import { migratedDb } from './nodeDb'

const PNG = new Uint8Array([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 1, 2, 3, 4])
const PNG_URI = `data:image/png;base64,${Buffer.from(PNG).toString('base64')}`
const input = (over: object = {}) => ({ title: 'Tides', url: 'https://example.com/tides', body: 'Body about the moon.', kind: 'article' as const, ...over })

describe('lead image', () => {
  const longText = 'word '.repeat(200)
  const art = (over: Partial<ExtractedArticle> = {}): ExtractedArticle => ({
    title: 'T', byline: null, siteName: 'Site', markdown: `${longText}\n\n![a](https://img.example/a.png)`, images: ['https://img.example/a.png'],
    textLength: 1000, truncated: false, ...over,
  })
  const deps = (a: ExtractedArticle, imgs: Record<string, Uint8Array>): CaptureDeps => ({
    fetchPage: async (url) => ({ bytes: new Uint8Array([1]), contentType: 'text/html', finalUrl: url, charset: 'utf-8' }),
    extract: async () => a,
    fetchImage: async (url) => {
      const r = imgs[url]
      if (!r) throw new ArticleError('http', 'nope', 404)
      return { bytes: r, contentType: 'image/x', finalUrl: url }
    },
    toBase64: (b) => Buffer.from(b).toString('base64'),
  })

  it('is downloaded, kept as a data URI and not repeated in the body', async () => {
    const d = await captureArticle('https://example.com/p', null, deps(art({ leadImage: 'https://img.example/a.png' }), { 'https://img.example/a.png': PNG }))
    expect(d.leadImage).toBe(PNG_URI)
    expect(d.body).not.toContain('data:image')
    expect(d.imagesEmbedded).toBe(0)
  })

  it('a separate og:image is kept alongside the body pictures', async () => {
    const d = await captureArticle('https://example.com/p', null, deps(art({ leadImage: 'https://img.example/og.png' }), { 'https://img.example/a.png': PNG, 'https://img.example/og.png': PNG }))
    expect(d.leadImage).toBe(PNG_URI)
    expect(d.body).toContain('![a](data:image/png;base64,')
  })

  it('is skipped when too large, not an image, or missing; the article still saves', async () => {
    const big = new Uint8Array(MAX_LEAD_IMAGE_BYTES + 10).fill(0xff)
    big.set([0xff, 0xd8, 0xff])
    expect((await captureArticle('https://example.com/p', null, deps(art({ leadImage: 'https://img.example/big.jpg' }), { 'https://img.example/big.jpg': big }))).leadImage).toBeNull()
    expect((await captureArticle('https://example.com/p', null, deps(art({ leadImage: 'https://img.example/x.svg' }), { 'https://img.example/x.svg': new TextEncoder().encode('<svg/>') }))).leadImage).toBeNull()
    const d = await captureArticle('https://example.com/p', null, deps(art({ leadImage: 'https://img.example/none.png' }), {}))
    expect(d.leadImage).toBeNull()
    expect(d.thin).toBe(false)
  })

  it('the extractor reads og:image (made absolute) and falls back to the first article picture', () => {
    const page = (head: string) => `<!doctype html><html><head><title>Tides</title>${head}</head><body><article><h1>Tides</h1>${'<p>The tide goes in and out every day because of the moon. </p>'.repeat(20)}<img src="/img/tide.jpg"></article></body></html>`
    const run = (html: string) => extractArticle(parseHTML(html).document as never, 'https://example.com/news/tides', Readability as never,
      (h) => parseHTML(`<!doctype html><html><body>${h}</body></html>`).document.body as unknown as DomNode)
    expect(run(page('<meta property="og:image" content="/og/cover.jpg">'))?.leadImage).toBe('https://example.com/og/cover.jpg')
    expect(run(page(''))?.leadImage).toBe('https://example.com/img/tide.jpg')
    expect(run(page('<meta property="og:image" content="javascript:alert(1)">'))?.leadImage).toBe('https://example.com/img/tide.jpg')
    expect(readFileSync(join(__dirname, 'article-fixtures', 'news.html'), 'utf8')).toContain('og:site_name')
  })

  it('absoluteHttpUrl accepts only http(s)', () => {
    expect(absoluteHttpUrl('//cdn.example/x.jpg', 'https://a.example/p')).toBe('https://cdn.example/x.jpg')
    expect(absoluteHttpUrl('data:image/png;base64,AA', 'https://a.example/')).toBeNull()
    expect(absoluteHttpUrl(null, 'https://a.example/')).toBeNull()
  })

  it('the note starts with the picture, then the title and publisher; the picture can be read back', () => {
    const md = buildNoteMarkdown({ title: 'Tides', url: 'https://www.example.com/a', day: '2026-12-04', siteName: 'Example', body: 'Body.', kind: 'article', leadImage: PNG_URI })
    expect(md.startsWith(`![](${PNG_URI})\n\n# Tides\n\n*[Example](https://www.example.com/a)`)).toBe(true)
    expect(leadImageOf(md)).toBe(PNG_URI)
    expect(leadImageOf('# Tides\n\n![](data:image/png;base64,AA)')).toBeNull()
    expect(buildNoteMarkdown({ title: 'T', url: 'https://example.com/', day: '2026-12-04', body: 'B', kind: 'article' }).startsWith('# T')).toBe(true)
  })

  it('refuses anything but a plain raster data URI', () => {
    expect(safeDataImage(PNG_URI)).toBe(true)
    expect(safeDataImage('data:image/svg+xml;base64,AAAA')).toBe(false)
    expect(safeDataImage('data:image/png;base64,AA)\n\n[x](javascript:1)')).toBe(false)
    expect(safeDataImage(null)).toBe(false)
    const md = buildNoteMarkdown({ title: 'T', url: 'https://example.com/', day: '2026-12-04', body: 'B', kind: 'article', leadImage: 'data:image/svg+xml;base64,AAAA' })
    expect(md).not.toContain('data:image')
  })

  it('the list thumbnail is read from the saved note', async () => {
    const db = await migratedDb()
    const withImg = await saveArticle(db, input({ leadImage: PNG_URI }))
    const without = await saveArticle(db, input({ url: 'https://example.com/other', title: 'Other' }))
    expect(await getThumbnail(db, withImg.itemId)).toBe(PNG_URI)
    expect(await getThumbnail(db, without.itemId)).toBeNull()
    expect(await getThumbnail(db, 99999)).toBeNull()
  })
})

describe('favourites and archive', () => {
  it('favourites and the archive are separate views; archived articles leave folders and counts', async () => {
    const db = await migratedDb()
    const a = await saveArticle(db, input({ title: 'A', url: 'https://example.com/a' }))
    const b = await saveArticle(db, input({ title: 'B', url: 'https://example.com/b' }))
    const c = await saveArticle(db, input({ title: 'C', url: 'https://example.com/c' }))
    const folder = await createFolder(db, 'Science')
    await moveArticle(db, c.itemId, folder)
    await setFavourite(db, a.itemId, true)
    await setFavourite(db, c.itemId, true)
    await setArchived(db, b.itemId, true)

    const counts = await listFolders(db)
    expect(counts).toMatchObject({ unsorted: 1, total: 2, favourites: 2, archived: 1 })
    expect(counts.folders).toEqual([{ id: folder, name: 'Science', count: 1 }])
    expect((await listArticles(db, 'all')).map((r) => r.name)).toEqual(['C', 'A'])
    expect((await listArticles(db, 'favourites')).map((r) => r.name)).toEqual(['C', 'A'])
    expect((await listArticles(db, 'archive')).map((r) => r.name)).toEqual(['B'])
    expect((await listArticles(db, null)).map((r) => r.name)).toEqual(['A'])
    expect((await listArticles(db, 'all'))[1]).toMatchObject({ favourite: true, archived: false })

    await setArchived(db, b.itemId, false)
    await setFavourite(db, a.itemId, false)
    expect((await listFolders(db)).archived).toBe(0)
    expect((await listArticles(db, 'favourites')).map((r) => r.name)).toEqual(['C'])
  })

  it('an archived favourite is not listed as a favourite, and is found again when un-archived', async () => {
    const db = await migratedDb()
    const a = await saveArticle(db, input())
    await setFavourite(db, a.itemId, true)
    await setArchived(db, a.itemId, true)
    expect(await listArticles(db, 'favourites')).toEqual([])
    expect((await listFolders(db)).favourites).toBe(0)
    await setArchived(db, a.itemId, false)
    expect((await listArticles(db, 'favourites')).length).toBe(1)
  })

  it('archives everything that was read', async () => {
    const db = await migratedDb()
    const a = await saveArticle(db, input({ title: 'A', url: 'https://example.com/a' }))
    await saveArticle(db, input({ title: 'B', url: 'https://example.com/b' }))
    await setCompletion(db, a.itemId, true)
    expect(await archiveRead(db)).toBe(1)
    expect(await archiveRead(db)).toBe(0)
    expect((await listArticles(db, 'archive')).map((r) => r.name)).toEqual(['A'])
    expect((await listArticles(db, 'all')).map((r) => r.name)).toEqual(['B'])
  })

  it('deleting an article forgets its flags and highlights; damaged flag data is ignored', async () => {
    const db = await migratedDb()
    const a = await saveArticle(db, input())
    await setFavourite(db, a.itemId, true)
    await addHighlight(db, a.itemId, { text: 'moon' })
    await deleteSavedArticle(db, a.itemId)
    expect(await readFlags(db)).toEqual({ favourites: [], archived: [] })
    expect(await db.first("SELECT 1 FROM app_meta WHERE key LIKE 'highlights:%'")).toBeNull()
    await db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES ('saved_articles_flags', '{oops')")
    expect(await readFlags(db)).toEqual({ favourites: [], archived: [] })
    await db.run("INSERT OR REPLACE INTO app_meta (key, value) VALUES ('saved_articles_flags', ?)", [JSON.stringify({ fav: [1, 'x', -2, 3.5, 4], arch: 'no' })])
    expect(await readFlags(db)).toEqual({ favourites: [1, 4], archived: [] })
  })
})

describe('searching the saved articles', () => {
  it('finds words in the title and the article text, only among saved articles', async () => {
    const db = await migratedDb()
    await saveArticle(db, input({ title: 'Tides explained', url: 'https://example.com/a', body: 'The moon pulls the oceans.' }))
    const b = await saveArticle(db, input({ title: 'Cooking', url: 'https://example.com/b', body: 'Boil the pasta in salted water.' }))
    await setArchived(db, b.itemId, true)
    const other = await createPlan(db, { name: 'Other' })
    await createItem(db, other, { name: 'Moon facts', type: 'TOPIC', parentId: null })

    const moon = await searchArticles(db, 'moon oce')
    expect(moon.map((r) => r.name)).toEqual(['Tides explained'])
    expect(moon[0].snippet?.some((s) => s.hit)).toBe(true)
    expect((await searchArticles(db, 'pasta')).map((r) => [r.name, r.archived])).toEqual([['Cooking', true]])
    expect((await searchArticles(db, 'cook')).map((r) => r.name)).toEqual(['Cooking'])
    expect(await searchArticles(db, '   ')).toEqual([])
    expect(await searchArticles(db, '"; DROP TABLE x --')).toEqual([])
  })
})

describe('highlights data', () => {
  it('adds, recolours, annotates, deletes and counts per item', async () => {
    const db = await migratedDb()
    const a = await saveArticle(db, input())
    const h = await addHighlight(db, a.itemId, { text: 'the moon', before: 'about ', after: '.', color: 'green', note: ' remember ' })
    expect(h).toMatchObject({ text: 'the moon', color: 'green', note: 'remember' })
    // the same selection again recolours it
    const again = await addHighlight(db, a.itemId, { text: 'the moon', before: 'about ', after: '.', color: 'pink' })
    expect(again.id).toBe(h.id)
    expect(await listHighlights(db, a.itemId)).toHaveLength(1)
    const two = await addHighlight(db, a.itemId, { text: 'Body' })
    await updateHighlight(db, a.itemId, two.id, { color: 'blue', note: 'a note' })
    expect((await listHighlights(db, a.itemId)).map((x) => [x.color, x.note])).toEqual([['pink', 'remember'], ['blue', 'a note']])
    expect(await highlightCounts(db)).toEqual([{ itemId: a.itemId, name: 'Tides', count: 2 }])
    await updateHighlight(db, a.itemId, two.id, { note: '' })
    expect((await listHighlights(db, a.itemId))[1].note).toBeNull()
    expect(await deleteHighlight(db, a.itemId, h.id)).toHaveLength(1)
    await clearHighlights(db, a.itemId)
    expect(await listHighlights(db, a.itemId)).toEqual([])
    expect(await highlightCounts(db)).toEqual([])
  })

  it('rejects empty text, missing items and unknown highlights; tolerates damaged storage', async () => {
    const db = await migratedDb()
    const a = await saveArticle(db, input())
    await expect(addHighlight(db, a.itemId, { text: '   ' })).rejects.toThrow(/Select some text/)
    await expect(addHighlight(db, 9999, { text: 'x' })).rejects.toThrow(/no longer exists/)
    await expect(updateHighlight(db, a.itemId, 'nope', { color: 'blue' })).rejects.toThrow(/no longer exists/)
    await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [`highlights:${a.itemId}`, '{broken'])
    expect(await listHighlights(db, a.itemId)).toEqual([])
    await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [`highlights:${a.itemId}`, JSON.stringify([{ id: 'x', text: 'ok', color: 'purple' }, { id: 'x', text: 'dup' }, { text: 'no id' }, 5])])
    expect(await listHighlights(db, a.itemId)).toEqual([{ id: 'x', text: 'ok', before: '', after: '', color: 'yellow', note: null, createdAt: '' }])
  })
})
