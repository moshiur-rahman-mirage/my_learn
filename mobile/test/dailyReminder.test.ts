import { describe, expect, it } from 'vitest'
import { reminderDate, shuffledReminderTopics } from '../src/domain/dailyReminder'

describe('daily reminder scheduling', () => {
  it('cycles shuffled eligible topics to cover the full schedule', () => {
    const topics = ['one', 'two', 'three']
    const selected = shuffledReminderTopics(topics, 7, () => 0)

    expect(selected).toHaveLength(7)
    expect(new Set(selected.slice(0, 3))).toEqual(new Set(topics))
    expect(selected[3]).toBe(selected[0])
  })

  it('schedules the next occurrence when today’s reminder time has passed', () => {
    const now = new Date(2026, 10, 29, 20, 1)

    expect(reminderDate(now, 20, 0, 0)).toEqual(new Date(2026, 10, 30, 20, 0))
    expect(reminderDate(now, 20, 0, 1)).toEqual(new Date(2026, 11, 1, 20, 0))
  })

  it('rejects invalid reminder settings', () => {
    expect(() => reminderDate(new Date(), 24, 0, 0)).toThrow(RangeError)
  })
})
