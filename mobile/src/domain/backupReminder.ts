/** How often to nudge the user to take a full snapshot. */
export type BackupInterval = 'off' | 'weekly' | 'monthly'

export const BACKUP_INTERVALS: BackupInterval[] = ['off', 'weekly', 'monthly']
const DAY = 86_400_000

export function parseBackupInterval(v: string | null | undefined): BackupInterval {
  return v === 'weekly' || v === 'monthly' ? v : 'off'
}

export function intervalDays(i: BackupInterval): number {
  return i === 'weekly' ? 7 : i === 'monthly' ? 30 : 0
}

/**
 * The moment the next backup is due. With no snapshot yet the clock starts when the reminder was turned on,
 * so a new user is not nagged on day one.
 */
export function backupDueAt(last: Date | null, since: Date | null, interval: BackupInterval): Date | null {
  const days = intervalDays(interval)
  const base = last ?? since
  if (!days || !base) return null
  return new Date(base.getTime() + days * DAY)
}

export function isBackupDue(last: Date | null, since: Date | null, interval: BackupInterval, now: Date): boolean {
  const due = backupDueAt(last, since, interval)
  return due !== null && due.getTime() <= now.getTime()
}

/**
 * Local notification times: the due moment at 10:00 (tomorrow 10:00 if that has already passed),
 * then weekly follow-ups in case it is ignored. Rescheduled whenever a snapshot is taken or the app starts.
 */
export function reminderTimes(last: Date | null, since: Date | null, interval: BackupInterval, now: Date, followUps = 3): Date[] {
  const due = backupDueAt(last, since, interval)
  if (!due) return []
  const first = new Date(due)
  first.setHours(10, 0, 0, 0)
  if (first.getTime() <= now.getTime()) {
    first.setTime(now.getTime())
    first.setDate(first.getDate() + 1)
    first.setHours(10, 0, 0, 0)
  }
  return Array.from({ length: followUps + 1 }, (_, i) => {
    const d = new Date(first)
    d.setDate(d.getDate() + 7 * i)
    return d
  })
}

/** "today", "yesterday", "5 days ago", "3 weeks ago", "2 months ago". */
export function ageLabel(then: Date, now: Date): string {
  const days = Math.floor((now.getTime() - then.getTime()) / DAY)
  if (days <= 0) return 'today'
  if (days === 1) return 'yesterday'
  if (days < 14) return `${days} days ago`
  if (days < 60) return `${Math.floor(days / 7)} weeks ago`
  return `${Math.floor(days / 30)} months ago`
}
