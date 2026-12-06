import { describe, expect, it } from 'vitest'
import { captureArticle, type CaptureDeps } from '@/article/capture'
import { ArticleError } from '@/article/errors'
import type { ExtractedArticle } from '@/article/extract'
import { detectCharset, fetchBytes, readLimited, requireHtml, type FetchLike } from '@/article/fetchLimited'
import { embedImages, ImageBudget, sniffImageType } from '@/article/images'
import { MAX_EMBEDDED_IMAGE_BYTES, MAX_EMBEDDED_TOTAL_BYTES, MAX_IMAGES, MAX_NOTE_CHARS } from '@/article/limits'
import { buildNoteMarkdown, displaySite, fitBody, previewText, usefulByline } from '@/article/note'

const PNG = new Uint8Array([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 1, 2, 3, 4])
const JPG = new Uint8Array([0xff, 0xd8, 0xff, 0xe0, 0, 0])
const SVG = new TextEncoder().encode('<svg xmlns="http://www.w3.org/2000/svg"><script>alert(1)</script></svg>')

function chunks(...parts: Uint8Array[]) {
  let i = 0
  let cancelled = false
  return {
    reader: {
      read: async () => (i < parts.length ? { done: false, value: parts[i++] } : { done: true }),
      cancel: async () => {
        cancelled = true
      },
    },
    get cancelled() {
      return cancelled
    },
  }
}

describe('sniffImageType', () => {
  it('trusts bytes, not the server, and refuses SVG and unknown data', () => {
    expect(sniffImageType(PNG)).toBe('image/png')
    expect(sniffImageType(JPG)).toBe('image/jpeg')
    expect(sniffImageType(new Uint8Array([0x47, 0x49, 0x46, 0x38, 0x39, 0x61]))).toBe('image/gif')
    expect(sniffImageType(new TextEncoder().encode('RIFF....WEBPVP8 '))).toBe('image/webp')
    expect(sniffImageType(SVG)).toBeNull()
    expect(sniffImageType(new Uint8Array([1, 2, 3]))).toBeNull()
  })
})

describe('size caps', () => {
  it('readLimited stops downloading as soon as the cap is passed', async () => {
    const c = chunks(new Uint8Array(600), new Uint8Array(600), new Uint8Array(600))
    await expect(readLimited(c.reader, 1000)).rejects.toMatchObject({ code: 'tooLarge' })
    expect(c.cancelled).toBe(true)
  })

  it('readLimited joins chunks under the cap', async () => {
    const out = await readLimited(chunks(new Uint8Array([1, 2]), new Uint8Array([3])).reader, 10)
    expect([...out]).toEqual([1, 2, 3])
  })

  it('ImageBudget allows 12 images, 150 KB each and 240 KB in total', () => {
    const b = new ImageBudget()
    expect(b.take(MAX_EMBEDDED_IMAGE_BYTES + 1)).toBe(false)
    expect(b.take(0)).toBe(false)
    expect(b.take(MAX_EMBEDDED_IMAGE_BYTES)).toBe(true)
    expect(b.take(MAX_EMBEDDED_TOTAL_BYTES - MAX_EMBEDDED_IMAGE_BYTES + 1)).toBe(false)
    const many = new ImageBudget()
    let n = 0
    while (many.canTry()) {
      many.take(10)
      n++
    }
    expect(n).toBe(MAX_IMAGES)
  })

  it('fitBody drops the largest images first, then cuts text at a paragraph', () => {
    const big = `![big](data:image/png;base64,${'A'.repeat(5000)})`
    const small = `![small](data:image/png;base64,${'B'.repeat(100)})`
    const out = fitBody(`intro\n\n${big}\n\n${small}\n\nend`, 400)
    expect(out).toContain('small')
    expect(out).not.toContain('![big]')
    const long = Array.from({ length: 300 }, (_, i) => `Paragraph ${i} text text text`).join('\n\n')
    const cut = fitBody(long, 2000)
    expect(cut.length).toBeLessThanOrEqual(2200)
    expect(cut).toContain('too long to keep')
    expect(cut).not.toMatch(/Paragraph \d+ text text tex\s*$/)
  })

  it('a note never exceeds what the desktop accepts', () => {
    const body = Array.from({ length: 40000 }, (_, i) => `Paragraph ${i} with some more words.`).join('\n\n')
    const note = buildNoteMarkdown({ title: 'T', url: 'https://example.com/a', day: '2026-12-04', body, kind: 'article' })
    expect(note.length).toBeLessThanOrEqual(MAX_NOTE_CHARS)
  })
})

describe('fetchBytes', () => {
  const ok = (body: Uint8Array, headers: Record<string, string> = {}, extra: object = {}) => async () => ({
    ok: true,
    status: 200,
    headers: { get: (n: string) => headers[n.toLowerCase()] ?? null },
    body: { getReader: () => chunks(body).reader },
    arrayBuffer: async () => body.buffer as ArrayBuffer,
    ...extra,
  })

  it('refuses non-http(s) addresses without any request', async () => {
    let called = false
    const fetchImpl: FetchLike = async () => {
      called = true
      throw new Error('should not be called')
    }
    for (const u of ['file:///x', 'javascript:alert(1)', 'ftp://a.com/x', 'intent://x']) {
      await expect(fetchBytes(u, { fetchImpl })).rejects.toMatchObject({ code: 'badUrl' })
    }
    expect(called).toBe(false)
  })

  it('sends a desktop browser user agent and returns the bytes and final address', async () => {
    let ua = ''
    const fetchImpl: FetchLike = async (u, init) => {
      ua = init.headers['User-Agent']
      expect(init.redirect).toBe('follow')
      return (await ok(new Uint8Array([104, 105]), { 'content-type': 'text/html; charset=utf-8' }, { url: 'https://example.com/final' })()) as never
    }
    const r = await fetchBytes('https://example.com/start', { fetchImpl })
    expect(ua).toMatch(/Windows NT 10\.0.*Chrome/)
    expect(new TextDecoder().decode(r.bytes)).toBe('hi')
    expect(r.finalUrl).toBe('https://example.com/final')
  })

  it('refuses a redirect to a non-web address', async () => {
    const fetchImpl: FetchLike = (async () => (await ok(new Uint8Array(1), {}, { url: 'file:///etc/passwd' })()) as never) as FetchLike
    await expect(fetchBytes('https://example.com/a', { fetchImpl })).rejects.toMatchObject({ code: 'badUrl' })
  })

  it('refuses by Content-Length before reading, and by the stream while reading', async () => {
    const declared: FetchLike = (async () => (await ok(new Uint8Array(1), { 'content-length': '999999999' })()) as never) as FetchLike
    await expect(fetchBytes('https://example.com/a', { fetchImpl: declared, maxBytes: 1000 })).rejects.toMatchObject({ code: 'tooLarge' })
    const streamed: FetchLike = (async () => (await ok(new Uint8Array(5000))()) as never) as FetchLike
    await expect(fetchBytes('https://example.com/a', { fetchImpl: streamed, maxBytes: 1000 })).rejects.toMatchObject({ code: 'tooLarge' })
  })

  it('maps HTTP errors, network failures and timeouts', async () => {
    const http: FetchLike = (async () => ({ ok: false, status: 403, headers: { get: () => null }, arrayBuffer: async () => new ArrayBuffer(0) })) as never
    await expect(fetchBytes('https://example.com/a', { fetchImpl: http })).rejects.toMatchObject({ code: 'http', status: 403 })
    const offline: FetchLike = async () => {
      throw new TypeError('Network request failed')
    }
    await expect(fetchBytes('https://example.com/a', { fetchImpl: offline })).rejects.toMatchObject({ code: 'offline' })
    const hang: FetchLike = (_u, init) => new Promise((_res, rej) => init.signal.addEventListener('abort', () => rej(new Error('aborted'))))
    await expect(fetchBytes('https://example.com/a', { fetchImpl: hang, timeoutMs: 20 })).rejects.toMatchObject({ code: 'timeout' })
    const ctl = new AbortController()
    const p = fetchBytes('https://example.com/a', { fetchImpl: hang, signal: ctl.signal, timeoutMs: 5000 })
    ctl.abort()
    await expect(p).rejects.toMatchObject({ code: 'cancelled' })
  })

  it('accepts only HTML-like pages', () => {
    expect(() => requireHtml('text/html; charset=utf-8')).not.toThrow()
    expect(() => requireHtml('application/xhtml+xml')).not.toThrow()
    expect(() => requireHtml('')).not.toThrow()
    expect(() => requireHtml('application/pdf')).toThrow(ArticleError)
    expect(() => requireHtml('image/png')).toThrow(ArticleError)
  })

  it('finds the page encoding from the header or a meta tag', () => {
    expect(detectCharset('text/html; charset=ISO-8859-1', new Uint8Array())).toBe('iso-8859-1')
    expect(detectCharset('text/html', new TextEncoder().encode('<html><head><meta charset="windows-1252">'))).toBe('windows-1252')
    expect(detectCharset('text/html', new TextEncoder().encode('<meta http-equiv="Content-Type" content="text/html; charset=shift_jis">'))).toBe('shift_jis')
    expect(detectCharset('text/html', new TextEncoder().encode('<html>'))).toBe('utf-8')
  })
})

describe('captureArticle', () => {
  const longText = 'word '.repeat(200)
  const article = (over: Partial<ExtractedArticle> = {}): ExtractedArticle => ({
    title: 'The Title', byline: 'Ann', siteName: 'Site', markdown: `${longText}\n\n![a](https://img.example/a.png)\n\n![b](https://img.example/b.svg)\n\n![c](https://img.example/c.jpg)`,
    images: ['https://img.example/a.png', 'https://img.example/b.svg', 'https://img.example/c.jpg'], textLength: 1000, truncated: false, ...over,
  })
  const deps = (a: ExtractedArticle | null, imgs: Record<string, Uint8Array | Error> = {}): CaptureDeps => ({
    fetchPage: async (url) => ({ bytes: new Uint8Array([1]), contentType: 'text/html', finalUrl: url, charset: 'utf-8' }),
    extract: async () => a,
    fetchImage: async (url) => {
      const r = imgs[url]
      if (!r) throw new ArticleError('http', 'nope', 404)
      if (r instanceof Error) throw r
      return { bytes: r, contentType: 'image/x', finalUrl: url }
    },
    toBase64: (b) => Buffer.from(b).toString('base64'),
  })

  it('embeds images that pass the checks and drops the rest', async () => {
    const d = await captureArticle('https://example.com/p', null, deps(article(), { 'https://img.example/a.png': PNG, 'https://img.example/b.svg': SVG, 'https://img.example/c.jpg': new Uint8Array(200_000).fill(0xff) }))
    expect(d.thin).toBe(false)
    expect(d.title).toBe('The Title')
    expect(d.imagesEmbedded).toBe(1)
    expect(d.body).toContain('![a](data:image/png;base64,')
    expect(d.body).not.toContain('b.svg')
    expect(d.body).not.toContain('c.jpg')
    expect(d.body).not.toContain('https://img.example')
    expect(d.imagesSkipped).toBe(2)
  })

  it('a failing image never fails the article', async () => {
    const d = await captureArticle('https://example.com/p', null, deps(article(), { 'https://img.example/a.png': new ArticleError('offline', 'x') }))
    expect(d.imagesEmbedded).toBe(0)
    expect(d.body).toContain('word word')
  })

  it('uses the share title when the page has none, and the host as a last resort', async () => {
    expect((await captureArticle('https://example.com/p', 'Shared Title', deps(article({ title: '' })))).title).toBe('Shared Title')
    expect((await captureArticle('https://www.example.com/p', null, deps(article({ title: '' })))).title).toBe('example.com')
  })

  it('flags thin pages (paywall or empty extraction) instead of failing', async () => {
    const thin = await captureArticle('https://example.com/p', null, deps(article({ textLength: 120, markdown: 'Subscribe to read' })))
    expect(thin.thin).toBe(true)
    const none = await captureArticle('https://example.com/p', 'Hint', deps(null))
    expect(none.thin).toBe(true)
    expect(none.body).toBe('')
    expect(none.title).toBe('Hint')
  })

  it('never downloads more than 12 images', async () => {
    const urls = Array.from({ length: 30 }, (_, i) => `https://img.example/${i}.png`)
    let fetched = 0
    const base = deps(article({ images: urls, markdown: urls.map((u, i) => `![${i}](${u})`).join('\n\n') }))
    base.fetchImage = async (u) => {
      fetched++
      return { bytes: PNG, contentType: 'image/png', finalUrl: u }
    }
    const d = await captureArticle('https://example.com/p', null, base)
    expect(fetched).toBeLessThanOrEqual(MAX_IMAGES)
    expect(d.imagesEmbedded).toBeLessThanOrEqual(MAX_IMAGES)
  })

  it('stops when cancelled', async () => {
    const ctl = new AbortController()
    const d = deps(article())
    d.fetchPage = async (url) => {
      ctl.abort()
      return { bytes: new Uint8Array([1]), contentType: 'text/html', finalUrl: url, charset: 'utf-8' }
    }
    await expect(captureArticle('https://example.com/p', null, d, { signal: ctl.signal })).rejects.toMatchObject({ code: 'cancelled' })
  })

  it('rejects addresses that are not web links', async () => {
    await expect(captureArticle('file:///etc/passwd', null, deps(article()))).rejects.toMatchObject({ code: 'badUrl' })
  })
})

describe('reader header', () => {
  it('uses the domain when the site name does not match it, and drops empty bylines', () => {
    expect(displaySite('Wikimedia Foundation, Inc.', 'https://en.wikipedia.org/wiki/X')).toBe('en.wikipedia.org')
    expect(displaySite('The Example Times', 'https://www.example.com/a')).toBe('The Example Times')
    expect(displaySite(null, 'https://www.example.com/a')).toBe('example.com')
    expect(usefulByline('Contributors to Wikimedia projects')).toBeNull()
    expect(usefulByline('By Jane Roe')).toBe('Jane Roe')
  })
})

describe('notes', () => {
  it('starts with the title, the source link and the date', () => {
    const n = buildNoteMarkdown({ title: 'My *Title*', url: 'https://www.example.com/a?b=1', day: '2026-12-04', byline: 'Ann', siteName: 'Example', body: 'Body text.', kind: 'article' })
    expect(n.startsWith('# My \\*Title\\*\n\n*[Example](https://www.example.com/a?b=1) · by Ann · saved 2026-12-04*\n\n---\n\nBody text.')).toBe(true)
  })

  it('a link-only note says so and links the page', () => {
    const n = buildNoteMarkdown({ title: 'T', url: 'https://example.com/x', day: '2026-12-04', body: '', kind: 'link' })
    expect(n).toContain('Only the link was saved')
    expect(n).toContain('(https://example.com/x)')
  })

  it('embedImages removes links that lose their picture', () => {
    const out = embedImages('[![alt](https://i/a.png)](https://site/p) and ![ok](https://i/b.png)', new Map([['https://i/b.png', 'data:image/png;base64,AA']]))
    expect(out).toBe(' and ![ok](data:image/png;base64,AA)')
  })

  it('previewText shows readable lines', () => {
    expect(previewText('# Head\n\nSome **bold** [link](https://x.y) text ![i](https://i/a.png)\n\n- item')).toBe('Head\nSome bold link text\nitem')
  })
})
