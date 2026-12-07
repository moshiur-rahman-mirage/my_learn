import type { Plan } from './types'

/** The fixed subjects a plan can be filed under (the desktop's learning_plan.tag values). */
export const PLAN_TAGS = ['CS', 'MATH', 'SCIENCE', 'FINANCE', 'BUSINESS', 'LANGUAGE', 'HUMANITIES', 'OTHER'] as const
export type PlanTag = (typeof PLAN_TAGS)[number]

export const TAG_LABEL: Record<PlanTag, string> = {
  CS: 'Computer science',
  MATH: 'Mathematics',
  SCIENCE: 'Science',
  FINANCE: 'Finance & accounting',
  BUSINESS: 'Business & leadership',
  LANGUAGE: 'Language',
  HUMANITIES: 'Humanities & thinking',
  OTHER: 'Other',
}

/** Case-insensitive; anything that is not one of the eight tags is null. */
export function parseTag(x: unknown): PlanTag | null {
  if (typeof x !== 'string') return null
  const u = x.trim().toUpperCase()
  return (PLAN_TAGS as readonly string[]).includes(u) ? (u as PlanTag) : null
}

const SOFT = /pksf|\bdsa\b|java|spring|node|odoo|system design|architect|security|software|program|react|python|coding/i
const CLOUD = /\baws\b|aws-|devops|k8s|kubernetes|cloud|data.?engineering|\bbi\b|analyst|\bai\b|ai-|machine learning/i
const MATH = /\b(math|algebra|geometry|trigonometry|calculus|statistics|probability|linear|multivariable|arithmetic)/i
const FINANCE = /account|financ|bookkeep|tony bell/i
const LEAD = /\berp\b|erp-|manager|people|product|business|\bgrc\b|leader/i

/** Best guess of a plan's subject from its name; null when nothing fits. */
export function suggestTag(planName: string): PlanTag | null {
  if (MATH.test(planName)) return 'MATH'
  if (FINANCE.test(planName)) return 'FINANCE'
  if (LEAD.test(planName)) return 'BUSINESS'
  if (CLOUD.test(planName) || SOFT.test(planName)) return 'CS'
  if (/ielts|reading|writing|language|english/i.test(planName)) return 'LANGUAGE'
  if (/critical|history|logic/i.test(planName)) return 'HUMANITIES'
  return null
}

/** The chosen tag, else the name guess, else Other (untagged legacy plans keep working). */
export function tagOf(plan: Pick<Plan, 'name' | 'tag'>): PlanTag {
  return plan.tag ?? suggestTag(plan.name) ?? 'OTHER'
}
