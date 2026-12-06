import { describe, expect, it } from 'vitest'
import { canonicalUrl, cleanTitle, extractSharedLink, hostOf, isFetchableUrl } from '@/article/url'

describe('extractSharedLink', () => {
  it('reads the Chrome share format "Title\\nURL"', () => {
    const r = extractSharedLink('How Tides Work - Example Science\nhttps://example.com/tides?id=7')
    expect(r.url).toBe('https://example.com/tides?id=7')
    expect(r.titleHint).toBe('How Tides Work - Example Science')
  })

  it('reads a bare link', () => {
    const r = extractSharedLink('  https://example.com/a/b  ')
    expect(r).toEqual({ url: 'https://example.com/a/b', titleHint: null })
  })

  it('takes the first link and ignores words around it, trailing punctuation and quotes', () => {
    const r = extractSharedLink('Check this out: "https://example.com/x." and also https://other.org/y')
    expect(r.url).toBe('https://example.com/x')
  })

  it('prefers the title the sending app supplies', () => {
    expect(extractSharedLink('https://example.com/p', 'Meta Title').titleHint).toBe('Meta Title')
  })

  it('never picks up non-http schemes', () => {
    for (const bad of ['javascript:alert(1)', 'file:///etc/passwd', 'intent://x#Intent;scheme=https;end', 'ftp://example.com/x', 'data:text/html,<b>x</b>', 'learningtracker://share']) {
      expect(extractSharedLink(bad).url).toBeNull()
    }
  })

  it('refuses credentials in the link and overlong links', () => {
    expect(extractSharedLink('https://user:pw@example.com/x').url).toBeNull()
    expect(extractSharedLink('https://example.com/' + 'a'.repeat(2100)).url).toBeNull()
  })

  it('handles empty and null text', () => {
    expect(extractSharedLink(null)).toEqual({ url: null, titleHint: null })
    expect(extractSharedLink('')).toEqual({ url: null, titleHint: null })
    expect(extractSharedLink('just some words').url).toBeNull()
  })
})

describe('isFetchableUrl', () => {
  it('accepts http and https only', () => {
    expect(isFetchableUrl('https://a.com')).toBe(true)
    expect(isFetchableUrl('http://a.com/x')).toBe(true)
    expect(isFetchableUrl('ftp://a.com')).toBe(false)
    expect(isFetchableUrl('https://')).toBe(false)
    expect(isFetchableUrl('not a url')).toBe(false)
  })
})

describe('canonicalUrl (duplicate detection)', () => {
  it('treats scheme, www, trailing slash, fragment and tracking parameters as the same article', () => {
    const a = canonicalUrl('https://www.Example.com/post/1/?utm_source=x&b=2&a=1#comments')
    const b = canonicalUrl('http://example.com/post/1?a=1&b=2&fbclid=zzz')
    expect(a).toBe(b)
  })

  it('keeps different articles apart', () => {
    expect(canonicalUrl('https://example.com/post/1')).not.toBe(canonicalUrl('https://example.com/post/2'))
    expect(canonicalUrl('https://example.com/p?id=1')).not.toBe(canonicalUrl('https://example.com/p?id=2'))
  })

  it('strips the mobile subdomain', () => {
    expect(canonicalUrl('https://m.example.com/a')).toBe(canonicalUrl('https://example.com/a'))
  })
})

describe('titles', () => {
  it('cleans whitespace and control characters and caps the length', () => {
    expect(cleanTitle('  Hello \n\t world\u0000 ')).toBe('Hello world')
    expect(cleanTitle('x'.repeat(500)).length).toBe(300)
    expect(cleanTitle(null)).toBe('')
  })

  it('shows the host without www', () => {
    expect(hostOf('https://www.example.com/a')).toBe('example.com')
    expect(hostOf('nonsense')).toBe('')
  })
})
