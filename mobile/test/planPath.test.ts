import { describe, expect, it } from 'vitest'
import { currentLevelIndex, pathPoints, stagesOf, starsOf } from '../src/domain/planPath'
import type { TreeNode } from '../src/domain/types'

let nextId = 1

function topic(name: string, completed = false): TreeNode {
  return node({ name, type: 'TOPIC', leaf: true, checkable: true, completed, progress: { completed: completed ? 1 : 0, total: 1, percent: completed ? 100 : 0 } })
}

function mod(name: string, children: TreeNode[]): TreeNode {
  const leaves = (n: TreeNode): TreeNode[] => (n.checkable ? [n] : n.children.flatMap(leaves))
  const all = children.flatMap(leaves)
  const completed = all.filter((t) => t.completed).length
  return node({ name, type: 'MODULE', leaf: children.length === 0, children, progress: { completed, total: all.length, percent: all.length ? (completed * 100) / all.length : null } })
}

/** A module with a fixed progress, regardless of children. */
function level(completed: number, total: number): TreeNode {
  return node({ name: 'L', type: 'MODULE', leaf: false, progress: { completed, total, percent: total ? (completed * 100) / total : null } })
}

function node(p: Partial<TreeNode>): TreeNode {
  const id = nextId++
  return {
    id, externalId: `e${id}`, parentId: null, type: 'MODULE', name: `n${id}`, description: null, priority: null,
    completed: false, completedAt: null, displayOrder: 0, version: 1, leaf: false, checkable: false,
    progress: { completed: 0, total: 0, percent: null }, descendantCount: 0, hasNotes: false, links: [], tags: [],
    minutes: 0, totalMinutes: 0, reviewDueOn: null, children: [], ...p,
  } as TreeNode
}

describe('starsOf', () => {
  it('is 0 for an empty level', () => expect(starsOf(level(0, 0))).toBe(0))
  it('thresholds at 25%, 60% and 100%', () => {
    expect(starsOf(level(0, 4))).toBe(0)
    expect(starsOf(level(1, 5))).toBe(0) // 20%
    expect(starsOf(level(1, 4))).toBe(1) // exactly 25%
    expect(starsOf(level(2, 5))).toBe(1) // 40%
    expect(starsOf(level(3, 5))).toBe(2) // exactly 60%
    expect(starsOf(level(4, 5))).toBe(2)
    expect(starsOf(level(5, 5))).toBe(3)
  })
})

describe('stagesOf', () => {
  it('only loose topics: one stage named after the level', () => {
    const a = topic('a'), b = topic('b')
    const l = mod('Level', [a, b])
    expect(stagesOf(l)).toEqual([{ id: l.id, name: 'Level', topics: [a, b] }])
  })
  it('only sub-modules: one stage each', () => {
    const a = topic('a'), b = topic('b')
    const m1 = mod('M1', [a]), m2 = mod('M2', [b])
    const l = mod('Level', [m1, m2])
    expect(stagesOf(l)).toEqual([{ id: m1.id, name: 'M1', topics: [a] }, { id: m2.id, name: 'M2', topics: [b] }])
  })
  it('a mix puts loose topics first in "Other topics"', () => {
    const a = topic('a'), b = topic('b')
    const m = mod('M', [b])
    const l = mod('Level', [m, a])
    const s = stagesOf(l)
    expect(s.map((x) => x.name)).toEqual(['Other topics', 'M'])
    expect(s[0]).toEqual({ id: l.id, name: 'Other topics', topics: [a] })
  })
  it('a checkable leaf level is its own single stage', () => {
    const t = topic('solo')
    expect(stagesOf(t)).toEqual([{ id: t.id, name: 'solo', topics: [t] }])
  })
  it('an empty leaf module has no stages', () => expect(stagesOf(mod('empty', []))).toEqual([]))
  it('flattens nested modules to leaves and skips empty ones', () => {
    const a = topic('a'), b = topic('b')
    const inner = mod('inner', [b])
    const outer = mod('outer', [a, inner, mod('empty', [])])
    const l = mod('Level', [outer, mod('void', [])])
    expect(stagesOf(l)).toEqual([{ id: outer.id, name: 'outer', topics: [a, b] }])
  })
})

describe('currentLevelIndex', () => {
  it('is the first incomplete level', () => {
    expect(currentLevelIndex([level(2, 2), level(1, 3), level(0, 3)])).toBe(1)
  })
  it('is length when all are done', () => {
    expect(currentLevelIndex([level(2, 2), level(3, 3)])).toBe(2)
  })
  it('skips empty levels', () => {
    expect(currentLevelIndex([level(0, 0), level(2, 2), level(0, 0), level(0, 4)])).toBe(3)
  })
  it('is 0 for no levels', () => expect(currentLevelIndex([])).toBe(0))
})

describe('pathPoints', () => {
  const opts = { step: 104, top: 70 }
  it.each([320, 360, 412])('stays inside [0, %d]', (w) => {
    for (const p of pathPoints(60, w, opts)) {
      expect(p.x).toBeGreaterThanOrEqual(0)
      expect(p.x).toBeLessThanOrEqual(w)
    }
  })
  it('spaces levels exactly by step from top', () => {
    const pts = pathPoints(5, 360, opts)
    expect(pts.map((p) => p.y)).toEqual([70, 174, 278, 382, 486])
  })
  it('starts at the centre and caps the amplitude at 96', () => {
    const pts = pathPoints(10, 800, opts)
    expect(pts[0].x).toBe(400)
    for (const p of pts) expect(Math.abs(p.x - 400)).toBeLessThanOrEqual(96)
  })
  it('is empty for zero levels', () => expect(pathPoints(0, 360, opts)).toEqual([]))
})

import { levelLabel } from '../src/domain/planPath'

describe('levelLabel', () => {
  it('uses the number and title written in the name', () => {
    expect(levelLabel('Phase 3 — Models And Orm', 3)).toEqual({ num: 3, title: 'Models And Orm' })
    expect(levelLabel('Week 12: Review', 0)).toEqual({ num: 12, title: 'Review' })
    expect(levelLabel('Chapter 2. Limits', 5)).toEqual({ num: 2, title: 'Limits' })
  })
  it('falls back to the position and the whole name', () => {
    expect(levelLabel('Foundations', 0)).toEqual({ num: 1, title: 'Foundations' })
    expect(levelLabel('Phase 4', 3)).toEqual({ num: 4, title: 'Phase 4' })
  })
})

describe('pathPoints reversed', () => {
  it('puts level 0 at the bottom and climbs by exactly one step each level', () => {
    const fwd = pathPoints(5, 360, { step: 100, top: 70 })
    const rev = pathPoints(5, 360, { step: 100, top: 70, reverse: true })
    expect(rev[0].y).toBe(70 + 4 * 100)
    expect(rev[4].y).toBe(70)
    for (let i = 1; i < 5; i++) expect(rev[i - 1].y - rev[i].y).toBe(100)
    expect(rev.map((p) => p.x)).toEqual(fwd.map((p) => p.x))
  })
})
