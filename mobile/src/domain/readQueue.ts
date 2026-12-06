/** The read-aloud queue: which saved articles are lined up and which one is speaking. Pure, so it is tested. */
export interface QueueItem {
  id: number
  title: string
}

export interface QueueState {
  items: QueueItem[]
  /** the one speaking (or about to) */
  index: number
  active: boolean
}

export const MAX_QUEUE_ITEMS = 100
export const idleQueue: QueueState = { items: [], index: 0, active: false }

export function startQueue(items: QueueItem[], start = 0): QueueState {
  const list = items.slice(0, MAX_QUEUE_ITEMS)
  if (list.length === 0) return idleQueue
  return { items: list, index: Math.min(Math.max(0, start), list.length - 1), active: true }
}

/** After one article finished (or was skipped): the next one, or the end of the queue. */
export function advance(q: QueueState): QueueState {
  if (!q.active) return q
  return q.index + 1 < q.items.length ? { ...q, index: q.index + 1 } : idleQueue
}

/** Previous article (the first one starts over). */
export function back(q: QueueState): QueueState {
  return q.active ? { ...q, index: Math.max(0, q.index - 1) } : q
}

export const currentItem = (q: QueueState): QueueItem | null => (q.active ? q.items[q.index] ?? null : null)
