import type { TreeNode } from './types'
import { isDone } from './visibleRows'

export interface Stage { id: number; name: string; topics: TreeNode[] }

/**
 * How a level shows its name: "Phase 3 — Models And Orm" becomes number 3 and title "Models And Orm"
 * (so the node's number matches the plan's own numbering); other names keep their title and use
 * their position (index + 1).
 */
export function levelLabel(name: string, index: number): { num: number; title: string } {
  const m = /^\s*(?:phase|week|day|module|chapter|part|unit|step|level|section)\s+(\d+)\s*[-–—:.)]*\s*(.*)$/i.exec(name)
  if (m && m[2].trim()) return { num: Number(m[1]), title: m[2].trim() }
  return { num: index + 1, title: name }
}

/** 0..3 stars for a level: 1 at 25%, 2 at 60%, 3 at 100% of its topics. */
export function starsOf(n: TreeNode): number {
  const { completed, total } = n.progress
  if (total === 0) return 0
  const p = completed / total
  return p >= 1 ? 3 : p >= 0.6 ? 2 : p >= 0.25 ? 1 : 0
}

/** A level's stages: its sub-modules, each with the topics below it (loose topics form one stage). */
export function stagesOf(level: TreeNode): Stage[] {
  const leaves = (n: TreeNode): TreeNode[] => (n.leaf ? (n.checkable ? [n] : []) : n.children.flatMap(leaves))
  if (level.leaf) return level.checkable ? [{ id: level.id, name: level.name, topics: [level] }] : []
  const out: Stage[] = []
  const loose: TreeNode[] = []
  for (const ch of level.children) {
    if (ch.leaf) {
      if (ch.checkable) loose.push(ch)
    } else {
      const topics = leaves(ch)
      if (topics.length) out.push({ id: ch.id, name: ch.name, topics })
    }
  }
  if (loose.length) out.unshift({ id: level.id, name: out.length ? 'Other topics' : level.name, topics: loose })
  return out
}

/** Index of the first unfinished level that has topics; `levels.length` when all are done. */
export function currentLevelIndex(levels: TreeNode[]): number {
  const i = levels.findIndex((n) => n.progress.total > 0 && !isDone(n))
  return i < 0 ? levels.length : i
}

/**
 * Sine-wave centre of each level node on a path `width` wide. With `reverse`, level 0 is at the
 * bottom and the path climbs (y shrinks as the index grows), like a game map.
 */
export function pathPoints(
  count: number,
  width: number,
  { step, top, reverse = false }: { step: number; top: number; reverse?: boolean },
): { x: number; y: number }[] {
  const amp = Math.min(96, width / 2 - 78)
  return Array.from({ length: count }, (_, i) => ({
    x: width / 2 + amp * Math.sin(i * 1.05),
    y: top + (reverse ? count - 1 - i : i) * step,
  }))
}
