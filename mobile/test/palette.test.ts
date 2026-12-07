import { describe, expect, it } from 'vitest'
import { ACCENTS, colorsFor } from '../src/ui/palette'
import { parse } from '../src/state/prefs'
import type { Accent, Design } from '../src/state/prefs'

/** WCAG relative luminance and contrast ratio. */
function luminance(hex: string): number {
  const [r, g, b] = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255).map((c) => (c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4))
  return 0.2126 * r + 0.7152 * g + 0.0722 * b
}
function contrast(a: string, b: string): number {
  const [x, y] = [luminance(a), luminance(b)].sort((p, q) => q - p)
  return (x + 0.05) / (y + 0.05)
}

describe('palette readability (WCAG AA)', () => {
  for (const dark of [false, true]) {
    for (const accent of Object.keys(ACCENTS) as Accent[]) {
      it(`${dark ? 'dark' : 'light'} · ${accent}`, () => {
        const c = colorsFor(dark, accent)
        expect(contrast(c.text, c.bg)).toBeGreaterThanOrEqual(7) // body text: AAA
        expect(contrast(c.text, c.card)).toBeGreaterThanOrEqual(7)
        expect(contrast(c.muted, c.card)).toBeGreaterThanOrEqual(4.5) // secondary text: AA
        expect(contrast(c.primaryText, c.primary)).toBeGreaterThanOrEqual(4.5) // text on buttons
        expect(contrast(c.primary, c.card)).toBeGreaterThanOrEqual(3) // accent links/icons on cards
        expect(contrast(c.heroText, c.hero)).toBeGreaterThanOrEqual(7)
        expect(contrast(c.heroAccent, c.hero)).toBeGreaterThanOrEqual(4.5)
      })
    }
  }

  it('dark mode is soft: text is not pure white and the background not pure black', () => {
    const c = colorsFor(true, 'teal')
    expect(c.text).not.toBe('#ffffff')
    expect(c.bg).not.toBe('#000000')
    expect(contrast(c.text, c.bg)).toBeLessThan(21) // less glare than pure white on pure black (21:1)
  })
})

describe('design palettes', () => {
  const designs: Design[] = ['classic', 'aurora', 'sage', 'playful', 'editorial']
  const hex = /^#[0-9a-f]{6}$/i
  for (const design of designs) {
    for (const dark of [false, true]) {
      it(`${dark ? 'dark' : 'light'} · ${design}`, () => {
        const c = colorsFor(dark, 'green', design)
        expect(contrast(c.text, c.bg)).toBeGreaterThanOrEqual(7)
        expect(contrast(c.text, c.card)).toBeGreaterThanOrEqual(7)
        expect(contrast(c.muted, c.card)).toBeGreaterThanOrEqual(4.5)
        expect(contrast(c.muted, c.bg)).toBeGreaterThanOrEqual(4.5)
        expect(contrast(c.faint, c.bg)).toBeGreaterThanOrEqual(3) // icons, placeholders: non-text 3:1
        expect(contrast(c.faint, c.card)).toBeGreaterThanOrEqual(3)
        expect(contrast(c.track, c.bg)).toBeGreaterThanOrEqual(1.25) // empty progress tracks stay visible
        expect(contrast(c.track, c.card)).toBeGreaterThanOrEqual(1.25)
        expect(contrast(c.primaryText, c.primary)).toBeGreaterThanOrEqual(4.5)
        expect(contrast(c.primary, c.card)).toBeGreaterThanOrEqual(3)
        expect(contrast(c.heroText, c.hero)).toBeGreaterThanOrEqual(4.5)
        expect(contrast(c.heroAccent, c.hero)).toBeGreaterThanOrEqual(3)
        expect(c.tiles).toHaveLength(3)
        for (const t of c.tiles) expect(contrast(t.fg, t.bg)).toBeGreaterThanOrEqual(3)
        for (const v of [c.bg, c.card, c.border, c.text, c.primary, c.hero, c.chipOn, c.done, c.shadowColor, ...c.gradient, ...c.tiles.flatMap((t) => [t.bg, t.fg])]) {
          expect(v).toMatch(hex)
        }
      })
    }
  }

  it('non-classic designs ignore the accent; classic follows it', () => {
    expect(colorsFor(false, 'teal', 'sage')).toBe(colorsFor(false, 'violet', 'sage'))
    expect(colorsFor(false, 'teal').primary).not.toBe(colorsFor(false, 'violet').primary)
  })
})

describe('design pref parsing', () => {
  it('accepts the known designs and rejects junk', () => {
    for (const d of ['classic', 'aurora', 'sage', 'playful', 'editorial']) expect(parse('design', d)).toBe(d)
    expect(parse('design', 'neon')).toBeUndefined()
    expect(parse('design', '')).toBeUndefined()
  })
})
