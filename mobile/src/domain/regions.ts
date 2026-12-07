import { PLAN_TAGS, TAG_LABEL, tagOf, type PlanTag } from './planTags'
import type { Plan } from './types'

/**
 * Knowledge-map regions: one per plan tag. A plan's region is its chosen tag, or the guess from
 * its name when it has none (see planTags.tagOf).
 */
export type RegionId = PlanTag

export interface RegionDef {
  id: RegionId
  name: string
  short: string
  /** region colour (a map needs eight that stay apart, so these don't follow the accent) */
  color: string
  /** where its bubble sits on a 390 x 480 map */
  x: number
  y: number
}

const def = (id: RegionId, short: string, color: string, x: number, y: number): RegionDef =>
  ({ id, name: TAG_LABEL[id], short, color, x, y })

/** Three columns (60 / 195 / 330) and three rows (85 / 240 / 395); Other sits in the bottom-right corner. */
const BY_ID: Record<RegionId, RegionDef> = {
  MATH: def('MATH', 'Math', '#c084fc', 60, 85),
  CS: def('CS', 'Computer science', '#2bb5c4', 195, 85),
  SCIENCE: def('SCIENCE', 'Science', '#60a5fa', 330, 85),
  FINANCE: def('FINANCE', 'Finance', '#a3e635', 60, 240),
  LANGUAGE: def('LANGUAGE', 'Language', '#fb7185', 195, 240),
  BUSINESS: def('BUSINESS', 'Business', '#f59e0b', 330, 240),
  HUMANITIES: def('HUMANITIES', 'Humanities', '#818cf8', 195, 395),
  OTHER: def('OTHER', 'Other', '#a8a196', 330, 395),
}

export const REGIONS: RegionDef[] = PLAN_TAGS.map((t) => BY_ID[t])

/** Which regions lean on each other (drawn as dotted links on the map). */
export const REGION_LINKS: [RegionId, RegionId][] = [
  ['MATH', 'CS'], ['MATH', 'SCIENCE'], ['CS', 'SCIENCE'], ['CS', 'LANGUAGE'], ['CS', 'BUSINESS'],
  ['FINANCE', 'BUSINESS'], ['FINANCE', 'MATH'], ['LANGUAGE', 'HUMANITIES'], ['LANGUAGE', 'BUSINESS'],
]

export function regionOf(plan: Pick<Plan, 'name' | 'tag'>): RegionDef {
  return BY_ID[tagOf(plan)]
}

export interface RegionStat {
  def: RegionDef
  plans: Plan[]
  topics: number
  done: number
  /** 0..1 */
  pct: number
}

/** Plans grouped by region, with their topic totals. Regions with no plan are left out. */
export function regionStats(plans: Plan[]): RegionStat[] {
  const out: RegionStat[] = []
  for (const def of REGIONS) {
    const mine = plans.filter((p) => tagOf(p) === def.id)
    if (mine.length === 0) continue
    const topics = mine.reduce((a, p) => a + p.progress.total, 0)
    const done = mine.reduce((a, p) => a + p.progress.completed, 0)
    out.push({ def, plans: mine, topics, done, pct: topics > 0 ? done / topics : 0 })
  }
  return out
}

/** Topic count at which a bubble stops growing, so no layout can ever overlap. */
export const MAX_BUBBLE_TOPICS = 1000

/** Bubble radius for a region: grows with its topic count (capped). */
export const bubbleRadius = (topics: number) => 18 + 0.9 * Math.sqrt(Math.min(MAX_BUBBLE_TOPICS, Math.max(0, topics)))

/**
 * A plan name made for reading: imported plans are often named like files
 * ("financial-accounting-beginner-plan"); those become "Financial accounting beginner".
 * Names a person typed (spaces, capitals) are left alone.
 */
const ACRONYMS = new Set(['erp', 'bi', 'ai', 'aws', 'dsa', 'it', 'grc', 'saa', 'k8s', 'ielts', 'sql', 'api', 'ui', 'ux'])

export function prettyPlanName(name: string): string {
  if (/\s/.test(name) || !/[-_]/.test(name)) return name
  const words = name.replace(/[-_]+(?:plan|notes|with)(?=[-_]|$)/gi, '').split(/[-_]+/).filter(Boolean)
  if (words.length === 0) return name
  const text = words.map((w) => (ACRONYMS.has(w.toLowerCase()) ? w.toUpperCase() : w)).join(' ')
  return text.charAt(0).toUpperCase() + text.slice(1)
}
