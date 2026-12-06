/** Filtering, sorting and duplicate detection for the Books library (pure, so it is testable). */
export type FormatFilter = 'all' | 'epub' | 'pdf' | 'mobi' | 'audio' | 'other'
export type SortKey = 'recent' | 'title' | 'progress'

export interface ListBook {
  id: string; title: string; author: string; fileName: string; format: string
  addedAt: number; openedAt: number; fraction: number; finishedAt?: number
  durationMs?: number; positionMs?: number
}

export function matchesFormat(format: string, f: FormatFilter): boolean {
  if (f === 'all') return true
  if (f === 'other') return format !== 'epub' && format !== 'pdf' && format !== 'mobi' && format !== 'audio'
  return format === f
}

const label = (b: ListBook) => (b.title || b.fileName).toLowerCase()

export function filterSortBooks<T extends ListBook>(books: T[], o: { format: FormatFilter; query: string; sort: SortKey }): T[] {
  const q = o.query.trim().toLowerCase()
  const out = books.filter((b) => matchesFormat(b.format, o.format) && (!q || label(b).includes(q) || b.author.toLowerCase().includes(q)))
  const cmp: Record<SortKey, (a: T, b: T) => number> = {
    recent: (a, b) => b.openedAt - a.openedAt || b.addedAt - a.addedAt,
    title: (a, b) => label(a).localeCompare(label(b)),
    progress: (a, b) => progressOf(b) - progressOf(a) || b.openedAt - a.openedAt,
  }
  return out.sort(cmp[o.sort])
}

export const progressOf = (b: Pick<ListBook, 'fraction' | 'finishedAt'>) => (b.finishedAt ? 1 : Math.min(1, Math.max(0, b.fraction)))
export const isFinished = (b: Pick<ListBook, 'fraction' | 'finishedAt'>) => !!b.finishedAt || b.fraction >= 0.995

/** Ids of books that share a title+author (case/space-insensitive) with another book. */
export function duplicateIds(books: ListBook[]): Set<string> {
  const key = (b: ListBook) => `${(b.title || b.fileName).toLowerCase().replace(/\s+/g, ' ').trim()}|${b.author.toLowerCase().replace(/\s+/g, ' ').trim()}`
  const groups = new Map<string, string[]>()
  for (const b of books) groups.set(key(b), [...(groups.get(key(b)) ?? []), b.id])
  const dup = new Set<string>()
  for (const ids of groups.values()) if (ids.length > 1) ids.forEach((i) => dup.add(i))
  return dup
}

/** The most recently opened book that is not finished. */
export function continueBook<T extends ListBook>(books: T[]): T | null {
  return books.filter((b) => b.openedAt > 0 && !isFinished(b)).sort((a, b) => b.openedAt - a.openedAt)[0] ?? null
}
