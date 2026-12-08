import { describe, expect, it } from 'vitest'
import { speechChunks, speechText } from '@/domain/speechText'

describe('speechText', () => {
  it('drops code, diagrams and formulas, reads flashcards and tables', () => {
    const md = '# Title\n\nSome **bold** [[Link]] text $x^2$.\n\n```mermaid\nA-->B\n```\n\n| a | b |\n|---|---|\n| 1 | 2 |\n\nQ: Why?\nA: Because.'
    const t = speechText(md, 'MARKDOWN')
    expect(t).not.toMatch(/mermaid|A-->B|\$|\*\*|---/)
    expect(t).toContain('Title.')
    expect(t).toContain('Link')
    expect(t).toContain('a, b.')
    expect(t).toContain('Question: Why?')
    expect(t).toContain('Answer: Because.')
  })
  it('reads HTML notes as text', () => {
    expect(speechText('<h1>Hi</h1><p>There <b>you</b></p><pre>code()</pre>', 'HTML')).toContain('There you')
  })
  it('chunks under the limit', () => {
    const chunks = speechChunks(('Sentence one. '.repeat(400)).trim(), 1500)
    expect(chunks.length).toBeGreaterThan(1)
    expect(chunks.every((c) => c.length <= 1500)).toBe(true)
  })
})

describe('pieces for the voice in Bengali and other scripts (L-1, 2026-12-08)', () => {
  it('splits at the danda and never inside a word', () => {
    const text = 'আমি বাংলায় গান গাই। '.repeat(60)
    const pieces = speechChunks(text, 500)
    expect(pieces.length).toBeGreaterThan(1)
    for (const p of pieces) {
      expect(p.length).toBeLessThanOrEqual(500)
      expect(p.endsWith('।')).toBe(true)
    }
  })
  it('cuts a very long sentence at a space', () => {
    const pieces = speechChunks('word '.repeat(300).trim(), 500)
    for (const p of pieces) expect(p.split(' ').every((w) => w === 'word')).toBe(true)
  })
})
