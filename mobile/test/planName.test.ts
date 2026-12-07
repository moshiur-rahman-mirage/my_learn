import { describe, expect, it } from 'vitest'
import { looksLikeSlug, tidyPlanName } from '../src/domain/planName'

describe('tidyPlanName', () => {
  it('turns file-style slugs into titles and drops trailing filler', () => {
    expect(tidyPlanName('critical-thinking-plan-notes')).toBe('Critical Thinking')
    expect(tidyPlanName('cybersecurity-plan')).toBe('Cybersecurity')
    expect(tidyPlanName('BI-ANALYST-LEARNING-PLAN-WITH-NOTES')).toBe('BI Analyst Learning')
    expect(tidyPlanName('personal_finance_plan')).toBe('Personal Finance')
    expect(tidyPlanName('cs-theory-plan')).toBe('Cs Theory')
  })
  it('leaves names a person typed alone', () => {
    expect(tidyPlanName('Odoo 19 Developer Learning Roadmap')).toBe('Odoo 19 Developer Learning Roadmap')
    expect(tidyPlanName('System Design')).toBe('System Design')
    expect(tidyPlanName('Kubernetes')).toBe('Kubernetes')
    expect(looksLikeSlug('Spring-Boot basics')).toBe(false)
  })
  it('never empties a name', () => {
    expect(tidyPlanName('plan-notes')).toBe('Plan')
    expect(tidyPlanName('notes')).toBe('notes')
  })
})
