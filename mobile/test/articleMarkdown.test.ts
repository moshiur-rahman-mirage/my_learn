import { readFileSync } from 'node:fs'
import { Readability } from '@mozilla/readability'
import { parseHTML } from 'linkedom'
import { describe, expect, it } from 'vitest'
import { extractArticle } from '@/article/extract'
import { convertToMarkdown, escapeInline, escapeLineStart, plainTextToMarkdown, safeHttpUrl, type DomNode } from '@/article/markdown'
import { parseCards } from '@/domain/flashcards'
import { linkTargets } from '@/data/notes'

const fixture = (name: string) => readFileSync(new URL(`./article-fixtures/${name}`, import.meta.url), 'utf8')
const body = (html: string): DomNode => parseHTML(`<!doctype html><html><body>${html}</body></html>`).document.body as unknown as DomNode
const md = (html: string, baseUrl = 'https://example.com/a/') => convertToMarkdown(body(html), { baseUrl }).markdown

describe('HTML to Markdown', () => {
  it('converts headings, emphasis, lists, quotes and code', () => {
    const out = md('<h2>Title</h2><p>Some <strong>bold</strong> and <em>italic</em> and <code>x()</code>.</p><ul><li>one</li><li>two<ul><li>deep</li></ul></li></ul><ol start="3"><li>c</li><li>d</li></ol><blockquote><p>quoted</p></blockquote><pre><code class="language-js">let a = 1\nlet b = `t`</code></pre>')
    expect(out).toContain('### Title')
    expect(out).toContain('Some **bold** and *italic* and `x()`.')
    expect(out).toContain('- one\n- two\n  - deep')
    expect(out).toContain('3. c\n4. d')
    expect(out).toContain('> quoted')
    expect(out).toContain('```js\nlet a = 1\nlet b = `t`\n```')
  })

  it('uses a longer fence when the code contains backticks', () => {
    const out = md('<pre>a\n```\nb</pre>')
    expect(out).toBe('````\na\n```\nb\n````')
  })

  it('makes a pipe table and escapes pipes inside cells', () => {
    const out = md('<table><tr><th>A</th><th>B</th></tr><tr><td>1</td><td>x | y</td></tr></table>')
    expect(out).toBe('| A | B |\n| --- | --- |\n| 1 | x \\| y |')
  })

  it('flattens one-column layout tables to paragraphs', () => {
    expect(md('<table><tr><td>Only</td></tr><tr><td>Cells</td></tr></table>')).toBe('Only\n\nCells')
  })

  it('keeps links but only http(s), resolved against the page', () => {
    const out = md('<p><a href="/rel">r</a> <a href="https://x.org/a(b)">p</a> <a href="javascript:alert(1)">j</a> <a href="mailto:a@b.c">m</a> <a href="#top">t</a> <a href="data:text/html,x">d</a></p>', 'https://example.com/a/b')
    expect(out).toContain('[r](https://example.com/rel)')
    expect(out).toContain('[p](https://x.org/a%28b%29)')
    expect(out).not.toContain('javascript')
    expect(out).not.toContain('mailto')
    expect(out).not.toContain('data:')
    expect(out).toContain(' j ')
  })

  it('collects image URLs, skips tracking pixels and data URIs, and resolves lazy images', () => {
    const r = convertToMarkdown(
      body('<img src="/a.png" alt="A [1]"><img src="data:image/gif;base64,AAAA"><img src="https://t.net/p.gif" width="1" height="1"><img data-src="//cdn.example.com/b.jpg" alt=""><img srcset="s.jpg 480w, big.jpg 1200w" alt="c"><img src="/a.png">'),
      { baseUrl: 'https://example.com/post/' },
    )
    expect(r.images).toEqual(['https://example.com/a.png', 'https://cdn.example.com/b.jpg', 'https://example.com/post/big.jpg'])
    expect(r.markdown).toContain('![A \\[1\\]](https://example.com/a.png)')
    expect(r.markdown).not.toContain('t.net')
  })

  it('drops scripts, styles, iframes, forms and navigation', () => {
    const out = md('<script>alert(1)</script><style>p{}</style><nav>menu</nav><iframe src="https://e.x"></iframe><form><input value="x"><button>Go</button></form><p>Kept</p>')
    expect(out).toBe('Kept')
  })

  it('stops at the character budget', () => {
    const html = Array.from({ length: 200 }, (_, i) => `<p>Paragraph number ${i} with some words in it.</p>`).join('')
    const r = convertToMarkdown(body(html), { baseUrl: 'https://e.com', maxChars: 500 })
    expect(r.truncated).toBe(true)
    expect(r.markdown.length).toBeLessThan(700)
  })
})

describe('sanitisation: page text can never become Markdown syntax or HTML', () => {
  it('escapes markup characters in text', () => {
    expect(escapeInline('a <b> *c* _d_ `e` [f](g) # h | i ~j~ $k$ & l')).toBe('a \\<b\\> \\*c\\* \\_d\\_ \\`e\\` \\[f\\](g) \\# h \\| i \\~j\\~ \\$k\\$ &amp; l')
  })

  it('keeps raw HTML typed in the page as text', () => {
    const out = md('<p>&lt;script&gt;alert(1)&lt;/script&gt; and &lt;img src=x onerror=alert(1)&gt;</p>')
    expect(out).not.toMatch(/(^|[^\\])</)
    expect(out).toContain('\\<script\\>')
  })

  it('escapes line starts so text cannot become lists, rules or flashcards', () => {
    expect(escapeLineStart('- item')).toBe('\\- item')
    expect(escapeLineStart('1. item')).toBe('1\\. item')
    expect(escapeLineStart('---')).toBe('\\---')
    expect(escapeLineStart('Q: why')).toBe('\\Q: why')
    expect(escapeLineStart('**A:** because')).toBe('**\\A:** because')
    expect(escapeLineStart('plain')).toBe('plain')
  })

  it('page text that looks like flashcards, [[wiki links]] or math creates none', () => {
    const out = md('<p>Q: What is a tide?</p><p>A: The rise and fall of the sea.</p><p>See [[Other Note]] and $5 and $10, or $x$.</p>')
    expect(parseCards(out, 'MARKDOWN')).toEqual([])
    expect(linkTargets(out, 'MARKDOWN')).toEqual([])
    expect(out).toContain('\\$5 and \\$10')
  })

  it('refuses unsafe URLs', () => {
    expect(safeHttpUrl('javascript:alert(1)')).toBeNull()
    expect(safeHttpUrl('JaVaScRiPt:alert(1)')).toBeNull()
    expect(safeHttpUrl('//evil.com/x', 'https://a.com')).toBe('https://evil.com/x')
    expect(safeHttpUrl('https://u:p@a.com/')).toBeNull()
    expect(safeHttpUrl('https://a.com/x y)z')).toBe('https://a.com/x%20y%29z')
    expect(safeHttpUrl('')).toBeNull()
  })

  it('pasted text becomes escaped paragraphs', () => {
    expect(plainTextToMarkdown('First line\nsecond line\n\n- not a list\n\n<b>x</b> Q: no')).toBe('First line second line\n\n\\- not a list\n\n\\<b\\>x\\</b\\> Q: no')
    expect(plainTextToMarkdown('one\ntwo')).toBe('one\n\ntwo')
    expect(plainTextToMarkdown('x'.repeat(50), 10)).toBe('x'.repeat(10))
  })
})

describe('article extraction (Readability + linkedom on a fixture page)', () => {
  const run = (name: string, url = 'https://example.com/news/tides') => {
    const doc = parseHTML(fixture(name)).document
    return extractArticle(doc as never, url, Readability as never, (html) => parseHTML(`<!doctype html><html><body>${html}</body></html>`).document.body as unknown as DomNode)
  }

  it('finds the title, byline and clean Markdown, without page chrome or script', () => {
    const a = run('news.html')!
    expect(a).not.toBeNull()
    expect(a.title).toMatch(/How Tides Work/)
    expect(a.byline).toMatch(/Jane Doe/)
    expect(a.markdown).toContain('**bold words**')
    expect(a.markdown).toContain('[relative link](https://example.com/moon)')
    expect(a.markdown).toContain('- Spring tides: Sun and Moon line up')
    expect(a.markdown).toContain('```python')
    expect(a.markdown).toContain('| Phase | Range |')
    expect(a.markdown).toContain('> The sea is never still.')
    expect(a.markdown).not.toMatch(/alert\('inline'\)|evil\.example|javascript:/)
    expect(a.markdown).not.toMatch(/(^|[^\\])</)
    expect(a.images).toEqual(['https://example.com/img/tide.jpg'])
    expect(a.textLength).toBeGreaterThan(400)
  })

  it('makes an article full of flashcard-like and wiki-like text inert', () => {
    const a = run('news.html')!
    expect(parseCards(a.markdown, 'MARKDOWN')).toEqual([])
    expect(linkTargets(a.markdown, 'MARKDOWN')).toEqual([])
  })

  it('reports little text for a paywall page', () => {
    const a = run('paywall.html')
    expect(a === null || a.textLength < 400).toBe(true)
  })
})

describe('size budget with deeply nested containers', () => {
  it('counts text once, however deep it is nested (regression: Wikipedia-style pages came out empty)', async () => {
    const { parseHTML } = await import('linkedom')
    const para = '<p>' + 'word '.repeat(400) + '</p>'
    let html = para.repeat(60) // ~120k characters
    for (let i = 0; i < 8; i++) html = `<div>${html}</div>`
    const root = parseHTML(`<!DOCTYPE html><html><body>${html}</body></html>`).document.body as never
    const out = convertToMarkdown(root, { baseUrl: 'https://example.org/', maxChars: 200_000 })
    expect(out.markdown.length).toBeGreaterThan(100_000)
    expect(out.truncated).toBe(false)
  })
})

describe('reader-view cleanup', () => {
  const md = (html: string) => convertToMarkdown(parseHTML(`<!DOCTYPE html><html><body>${html}</body></html>`).document.body as never, { baseUrl: 'https://example.org/' }).markdown

  it('drops citation marks, info boxes, nav boxes, edit links and hidden bits', () => {
    const out = md(
      '<div class="hatnote">For other uses, see X.</div>' +
        '<table class="infobox"><tr><td>Capital: Napata</td></tr></table>' +
        '<p>Kush was a kingdom.<sup class="reference"><a href="#cite_note-1">[1]</a></sup> It lasted long.<sup>[2]</sup></p>' +
        '<h2>History<span class="mw-editsection">[edit]</span></h2><p>More text.</p>' +
        '<div class="navbox">Navigation links</div><p aria-hidden="true">hidden</p>',
    )
    expect(out).toContain('Kush was a kingdom. It lasted long.')
    expect(out).toContain('More text.')
    for (const bad of ['[1]', '[2]', 'Napata', 'other uses', 'Navigation', 'hidden', '[edit]']) expect(out).not.toContain(bad)
  })

  it('stops at a trailing References section, but only after real content', () => {
    const body = '<p>' + 'text '.repeat(900) + '</p>'
    const long = md(body + '<h2>References</h2><ol><li>Cite A</li></ol><h2>External links</h2><p>Link</p>')
    expect(long).toContain('text text')
    expect(long).not.toContain('Cite A')
    expect(long).not.toContain('Link')
    const short = md('<p>Short intro.</p><h2>References</h2><p>Kept because the page is short.</p>')
    expect(short).toContain('Kept because the page is short.')
  })
})

describe('site header noise at the top of an article (U-4, 2026-12-08)', () => {
  it('drops "N min read" and a lone "--" near the top, keeps the text', () => {
    const { markdown } = convertToMarkdown(body('<p>9 min read</p><p>Apr 20, 2023</p><p>--</p><h2>Introduction</h2><p>Caching is a technique.</p>'), { baseUrl: 'https://medium.com/x' })
    expect(markdown).not.toMatch(/min read/)
    expect(markdown).not.toMatch(/^\?-\?-$/m)
    expect(markdown).toContain('Apr 20, 2023')
    expect(markdown).toContain('Caching is a technique.')
  })
  it('keeps such a line further down, where it is part of the text', () => {
    const paras = Array.from({ length: 10 }, (_, i) => `<p>Paragraph ${i}.</p>`).join('')
    const { markdown } = convertToMarkdown(body(`${paras}<p>5 min read</p>`), { baseUrl: 'https://example.com' })
    expect(markdown).toContain('5 min read')
  })
})
