import { create } from 'zustand'
import type { Db } from '@/db/types'
import { pickShortReads, unreadAmong, type ShortReadKind } from '@/data/shortRead'
import type { ShortReadCandidate } from '@/domain/shortRead'

export const PICK_COUNT = 3

/**
 * The Short Read picks and the Home suggestion, kept for the app session so they stay the same
 * while you move between screens. They only change when you ask (Refresh picks) or, for the Home
 * suggestion, once you have read it.
 */
interface ShortReadPicks {
  /** the Short Read tab's picks of unread notes; null until first chosen */
  picks: ShortReadCandidate[] | null
  /** the picks of notes you have read before; null until first chosen */
  rereads: ShortReadCandidate[] | null
  /** the Home suggestion; undefined until chosen, null when nothing is unread */
  featured: ShortReadCandidate | null | undefined
  ensurePicks: (db: Db, kind?: ShortReadKind) => Promise<ShortReadCandidate[]>
  refreshPicks: (db: Db, kind?: ShortReadKind) => Promise<ShortReadCandidate[]>
  /** the current Home suggestion, replaced by a new one when it has been read meanwhile */
  ensureFeatured: (db: Db) => Promise<ShortReadCandidate | null>
  /** forget everything (after a sync replaced the data) */
  reset: () => void
}

const picking: Record<ShortReadKind, Promise<ShortReadCandidate[]> | null> = { unread: null, read: null }
const slot = (kind: ShortReadKind) => (kind === 'read' ? 'rereads' : 'picks') as 'picks' | 'rereads'

export const useShortReadPicks = create<ShortReadPicks>((set, get) => ({
  picks: null,
  rereads: null,
  featured: undefined,
  ensurePicks: async (db, kind = 'unread') => {
    const current = get()[slot(kind)]
    // an empty list ("all caught up") is asked again: new or synced notes may have arrived
    if (current?.length) return current
    picking[kind] ??= pickShortReads(db, PICK_COUNT, [], kind).finally(() => {
      picking[kind] = null
    })
    const picks = await picking[kind]!
    set({ [slot(kind)]: picks })
    return picks
  },
  refreshPicks: async (db, kind = 'unread') => {
    const avoid = (get()[slot(kind)] ?? []).map((p) => p.itemId)
    const picks = await pickShortReads(db, PICK_COUNT, avoid, kind)
    set({ [slot(kind)]: picks })
    return picks
  },
  ensureFeatured: async (db) => {
    const current = get().featured
    if (current && (await unreadAmong(db, [current.itemId])).has(current.itemId)) return current
    const [next = null] = await pickShortReads(db, 1)
    set({ featured: next })
    return next
  },
  reset: () => set({ picks: null, rereads: null, featured: undefined }),
}))
