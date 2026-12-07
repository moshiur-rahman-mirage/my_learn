import { describe, expect, it } from 'vitest'
import { PLAN_TAGS, parseTag, suggestTag, tagOf, TAG_LABEL } from '../src/domain/planTags'

describe('parseTag', () => {
  it('accepts the eight tags in any case', () => {
    for (const t of PLAN_TAGS) {
      expect(parseTag(t)).toBe(t)
      expect(parseTag(t.toLowerCase())).toBe(t)
    }
    expect(parseTag(' Math ')).toBe('MATH')
  })
  it('turns anything else into null', () => {
    for (const x of ['', 'ART', 'math2', null, undefined, 3, {}]) expect(parseTag(x)).toBeNull()
  })
  it('has a label for every tag', () => {
    expect(PLAN_TAGS.map((t) => TAG_LABEL[t])).toHaveLength(8)
    expect(TAG_LABEL.FINANCE).toBe('Finance & accounting')
  })
})

describe('suggestTag', () => {
  it.each([
    ['DSA', 'CS'], ['aws-saa-plan', 'CS'], ['Calculus', 'MATH'], ['math-05-calculus', 'MATH'], ['personal-finance-plan', 'FINANCE'],
    ['people-skills-plan', 'BUSINESS'], ['ielts-reading-plan', 'LANGUAGE'], ['world-history-plan', 'HUMANITIES'],
    ['critical-thinking-plan-notes', 'HUMANITIES'], ['Saved articles', null], ['Gardening', null],
  ])('%s -> %s', (name, tag) => {
    expect(suggestTag(name)).toBe(tag)
  })
})

describe('tagOf', () => {
  it('prefers the chosen tag, then the guess, then Other', () => {
    expect(tagOf({ name: 'DSA', tag: 'SCIENCE' })).toBe('SCIENCE')
    expect(tagOf({ name: 'DSA', tag: null })).toBe('CS')
    expect(tagOf({ name: 'Gardening', tag: null })).toBe('OTHER')
  })
})
