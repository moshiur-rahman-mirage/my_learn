import { create } from 'zustand'
import type { Db } from '@/db/types'
import { pickShortReads, unreadAmong } from '@/data/shortRead'
import type { ShortReadCandidate } from '@/domain/shortRead'

export const PICK_COUNT = 3

/**
 * The Short Read picks and the Home suggestion, kept for the app session so they stay the same
 * while you move between screens. They only change when you ask (Refresh picks) or, for the Home
 * suggestion, once you have read it.
 */
interface ShortReadPicks {
  /** the Short Read tab's picks; null until first chosen */
  picks: ShortReadCandidate[] | null
  /** the Home suggestion; undefined until chosen, null when nothing is unread */
  featured: ShortReadCandidate | null | undefined
  ensurePicks: (db: Db) => Promise<ShortReadCandidate[]>
  refreshPicks: (db: Db) => Promise<ShortReadCandidate[]>
  /** the current Home suggestion, replaced by a new one when it has been read meanwhile */
  ensureFeatured: (db: Db) => Promise<ShortReadCandidate | null>
  /** forget everything (after a sync replaced the data) */
  reset: () => void
}

let picking: Promise<ShortReadCandidate[]> | null = null

export const useShortReadPicks = create<ShortReadPicks>((set, get) => ({
  picks: null,
  featured: undefined,
  ensurePicks: async (db) => {
    const current = get().picks
    if (current) return current
    picking ??= pickShortReads(db, PICK_COUNT).finally(() => {
      picking = null
    })
    const picks = await picking
    set({ picks })
    return picks
  },
  refreshPicks: async (db) => {
    const avoid = (get().picks ?? []).map((p) => p.itemId)
    const picks = await pickShortReads(db, PICK_COUNT, avoid)
    set({ picks })
    return picks
  },
  ensureFeatured: async (db) => {
    const current = get().featured
    if (current && (await unreadAmong(db, [current.itemId])).has(current.itemId)) return current
    const [next = null] = await pickShortReads(db, 1)
    set({ featured: next })
    return next
  },
  reset: () => set({ picks: null, featured: undefined }),
}))
