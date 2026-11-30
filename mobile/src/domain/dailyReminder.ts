/** Repeats a shuffled set of eligible topics to cover the requested number of days. */
export function shuffledReminderTopics<T>(
  topics: readonly T[],
  count: number,
  random: () => number = Math.random,
): T[] {
  if (!topics.length || !Number.isInteger(count) || count <= 0) return []
  const shuffled = [...topics]
  for (let i = shuffled.length - 1; i > 0; i--) {
    const j = Math.floor(random() * (i + 1))
    ;[shuffled[i], shuffled[j]] = [shuffled[j], shuffled[i]]
  }
  return Array.from({ length: count }, (_, index) => shuffled[index % shuffled.length])
}

/** Returns the local date for one reminder, always strictly after `now`. */
export function reminderDate(now: Date, hour: number, minute: number, dayOffset: number): Date {
  if (!Number.isInteger(hour) || hour < 0 || hour > 23 ||
      !Number.isInteger(minute) || minute < 0 || minute > 59 ||
      !Number.isInteger(dayOffset) || dayOffset < 0) {
    throw new RangeError('The daily reminder time or day offset is invalid.')
  }
  const result = new Date(now)
  result.setHours(hour, minute, 0, 0)
  if (result <= now) result.setDate(result.getDate() + 1)
  result.setDate(result.getDate() + dayOffset)
  return result
}
