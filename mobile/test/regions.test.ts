import { describe, expect, it } from 'vitest'
import { regionOf, regionStats } from '../src/domain/regions'
import type { Plan } from '../src/domain/types'

// The plan names on the author's phone (snapshot of 2026-12-05) and the region each belongs in.
const EXPECTED: Record<string, string> = {
  'PKSF STUDY PLAN': 'CS', 'aws-saa-plan': 'CS', 'DSA': 'CS', 'JAVA SPRING BOOT': 'CS',
  'math-02-algebra-functions': 'MATH', 'math-05-calculus': 'MATH', 'math-03-geometry': 'MATH',
  'math-06-statistics-probability': 'MATH', 'math-08-multivariable-de': 'MATH', 'math-07-linear-algebra': 'MATH',
  'math-01-numbers-arithmetic': 'MATH', 'Trigonometry': 'MATH', 'Tony Bells Accounting Foundations': 'FINANCE',
  'NodeJs': 'CS', 'Engineering Manager Learning Plan': 'BUSINESS', 'Software Architect Learning Plan': 'CS',
  'Odoo 19 Developer Learning Roadmap': 'CS', 'ielts-reading-plan': 'LANGUAGE', 'System Design': 'CS',
  'ielts-writing-plan': 'LANGUAGE', 'bi-analyst-learning-plan-with-notes': 'CS', 'ai-engineering-plan': 'CS',
  'devops-k8s-plan': 'CS', 'personal-finance-plan': 'FINANCE', 'app-security-plan': 'CS',
  'people-skills-plan': 'BUSINESS', 'world-history-plan': 'HUMANITIES', 'critical-thinking-plan-notes': 'HUMANITIES',
  'business-analysis-plan': 'BUSINESS', 'erp-architecture-plan': 'BUSINESS', 'product-management-plan': 'BUSINESS',
  'data-engineering-plan': 'CS', 'it-grc-plan': 'BUSINESS', 'Saved articles': 'OTHER',
  'financial-accounting-beginner-plan': 'FINANCE', 'intermediate-accounting-1-plan': 'FINANCE',
}

const plan = (name: string, completed: number, total: number): Plan => ({
  id: 1, externalId: name, name, description: null, status: 'ACTIVE', targetDate: null, tag: null, version: 1,
  createdAt: '', updatedAt: '', progress: { completed, total, percent: total ? (completed / total) * 100 : null }, pace: null,
})

describe('regionOf', () => {
  it.each(Object.entries(EXPECTED))('%s -> %s', (name, region) => {
    expect(regionOf({ name, tag: null }).id).toBe(region)
  })
})

describe('regionStats', () => {
  it('sums topics per region and leaves empty regions out', () => {
    const s = regionStats([plan('DSA', 2, 370), plan('NodeJs', 3, 36), plan('Calculus', 0, 61)])
    expect(s.map((r) => r.def.id)).toEqual(['CS', 'MATH'])
    const soft = s.find((r) => r.def.id === 'CS')!
    expect(soft.topics).toBe(406)
    expect(soft.done).toBe(5)
    expect(soft.pct).toBeCloseTo(5 / 406)
  })
  it('groups by the chosen tag, falling back to the name guess', () => {
    const s = regionStats([{ ...plan('DSA', 1, 10), tag: 'MATH' }, plan('Calculus', 0, 5), { ...plan('Mystery', 0, 1), tag: 'SCIENCE' }, plan('Mystery 2', 0, 1)])
    expect(s.map((r) => [r.def.id, r.plans.length])).toEqual([['MATH', 2], ['SCIENCE', 1], ['OTHER', 1]])
  })
  it('handles a region with no topics', () => {
    expect(regionStats([plan('Calculus', 0, 0)])[0].pct).toBe(0)
  })
})

import { prettyPlanName } from '../src/domain/regions'

describe('prettyPlanName', () => {
  it('makes file-style names readable', () => {
    expect(prettyPlanName('financial-accounting-beginner-plan')).toBe('Financial accounting beginner')
    expect(prettyPlanName('bi-analyst-learning-plan-with-notes')).toBe('BI analyst learning')
    expect(prettyPlanName('erp-architecture-plan')).toBe('ERP architecture')
    expect(prettyPlanName('aws-saa-plan')).toBe('AWS SAA')
    expect(prettyPlanName('math-05-calculus')).toBe('Math 05 calculus')
    expect(prettyPlanName('critical-thinking-plan-notes')).toBe('Critical thinking')
  })
  it('leaves typed names alone', () => {
    expect(prettyPlanName('Odoo 19 Developer Learning Roadmap')).toBe('Odoo 19 Developer Learning Roadmap')
    expect(prettyPlanName('NodeJs')).toBe('NodeJs')
    expect(prettyPlanName('DSA')).toBe('DSA')
  })
})

import { REGIONS, bubbleRadius } from '../src/domain/regions'

describe('map layout', () => {
  it('has one region per tag, inside the 390 x 480 map', () => {
    expect(REGIONS).toHaveLength(8)
    const r = bubbleRadius(1e9) + 9
    for (const g of REGIONS) {
      expect(g.x).toBeGreaterThanOrEqual(r)
      expect(g.x).toBeLessThanOrEqual(390 - r)
      expect(g.y).toBeGreaterThanOrEqual(r)
      expect(g.y).toBeLessThanOrEqual(480 - r - 24)
    }
  })
  it('keeps bubble centres far enough apart that none overlap, whatever their size', () => {
    const big = bubbleRadius(1e9) // radii are capped, so this is the worst case for every pair
    for (let i = 0; i < REGIONS.length; i++) {
      for (let j = i + 1; j < REGIONS.length; j++) {
        const dist = Math.hypot(REGIONS[i].x - REGIONS[j].x, REGIONS[i].y - REGIONS[j].y)
        expect(dist, `${REGIONS[i].id} / ${REGIONS[j].id}`).toBeGreaterThan(big * 2 + 18)
      }
    }
  })
})
