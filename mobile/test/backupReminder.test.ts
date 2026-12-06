import { describe, expect, it } from 'vitest'
import { ageLabel, backupDueAt, isBackupDue, parseBackupInterval, reminderTimes } from '@/domain/backupReminder'

const d = (y: number, m: number, day: number, h = 12) => new Date(y, m - 1, day, h)

describe('backup reminder', () => {
  it('parses unknown values as off', () => {
    expect(parseBackupInterval('weekly')).toBe('weekly')
    expect(parseBackupInterval('daily')).toBe('off')
    expect(parseBackupInterval(null)).toBe('off')
  })
  it('is never due when off, and the clock starts at the setting date without a snapshot', () => {
    expect(backupDueAt(null, d(2026, 12, 1), 'off')).toBeNull()
    expect(isBackupDue(null, d(2026, 12, 1), 'weekly', d(2026, 12, 5))).toBe(false)
    expect(isBackupDue(null, d(2026, 12, 1), 'weekly', d(2026, 12, 9))).toBe(true)
    expect(isBackupDue(null, null, 'weekly', d(2026, 12, 9))).toBe(false)
  })
  it('measures from the last snapshot when there is one', () => {
    expect(isBackupDue(d(2026, 11, 1), d(2026, 1, 1), 'monthly', d(2026, 11, 20))).toBe(false)
    expect(isBackupDue(d(2026, 11, 1), d(2026, 1, 1), 'monthly', d(2026, 12, 2))).toBe(true)
  })
  it('schedules at 10:00 on the due day, or tomorrow if overdue, with weekly follow-ups', () => {
    const future = reminderTimes(d(2026, 12, 1), null, 'weekly', d(2026, 12, 2))
    expect(future[0]).toEqual(new Date(2026, 11, 8, 10, 0))
    expect(future).toHaveLength(4)
    expect(future[1]).toEqual(new Date(2026, 11, 15, 10, 0))
    const overdue = reminderTimes(d(2026, 11, 1), null, 'weekly', d(2026, 12, 2, 15))
    expect(overdue[0]).toEqual(new Date(2026, 11, 3, 10, 0))
    expect(reminderTimes(null, null, 'off', new Date())).toEqual([])
  })
  it('words the age', () => {
    const now = d(2026, 12, 20)
    expect(ageLabel(d(2026, 12, 20, 8), now)).toBe('today')
    expect(ageLabel(d(2026, 12, 19), now)).toBe('yesterday')
    expect(ageLabel(d(2026, 12, 15), now)).toBe('5 days ago')
    expect(ageLabel(d(2026, 11, 20), now)).toBe('4 weeks ago')
    expect(ageLabel(d(2026, 8, 1), now)).toBe('4 months ago')
  })
})
