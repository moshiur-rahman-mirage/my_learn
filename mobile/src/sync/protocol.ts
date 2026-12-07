/** Wire types of POST /api/sync (docs/SYNC_PROTOCOL.md §2); mirror backend sync/SyncDtos. */

export const PROTOCOL = 1

export type Entity = 'plan' | 'item' | 'note' | 'link' | 'timeLog' | 'itemTag' | 'review' | 'confidence' | 'noteRead' | 'flashcard'

/** Upserts are applied in this order (parents first); deletes in reverse. */
export const ENTITY_ORDER: Entity[] = ['plan', 'item', 'note', 'link', 'timeLog', 'itemTag', 'review', 'confidence', 'noteRead', 'flashcard']

export type Snapshot = Record<string, string | number | boolean | null>

export interface Change {
  entity: Entity
  key: string
  changedAt: string
  deleted: boolean
  data: Snapshot | null
}

export interface SyncRequest {
  protocol: number
  deviceId: string
  deviceName: string | null
  epoch: string | null
  since: number
  clientNow: string
  changes: Change[]
  /** If set, only sync changes belonging to these plan UUIDs. */
  planKeys?: string[]
  /** "Send this plan to the computer": whole-plan copies that replace the computer's (§8) */
  forcePlans?: ForcedPlan[]
  /** ids of plans the computer sent that this phone has applied */
  forceAck?: string[]
}

/**
 * A whole plan sent with "Send this plan": the receiver makes its copy identical to it (every row
 * overwritten, rows missing from `changes` deleted), whatever the timestamps say.
 */
export interface ForcedPlan {
  planKey: string
  planName: string
  requestedAt: string
  changes: Change[]
  /** a large copy travels in several requests: true on every piece but the last (rows written, nothing deleted) */
  more?: boolean
  /** on the last piece of a split copy: `entity:key` of every row of the whole copy, so the rest can be deleted */
  keep?: string[]
}

/** The id a received plan is acknowledged by (backend SyncDtos.ForcedPlan.id). */
export const forcedId = (f: Pick<ForcedPlan, 'planKey' | 'requestedAt'>): string => `${f.planKey}@${f.requestedAt}`

export interface SyncResponse {
  protocol: number
  epoch: string
  reset: boolean
  cursor: number
  more: boolean
  serverNow: string
  applied: number
  skipped: { entity: string; key: string; reason: string }[]
  conflicts: { entity: string; key: string; resolution: string }[]
  changes: Change[]
  /** plans the computer sent to this phone (only on the last page) */
  forcePlans?: ForcedPlan[]
}

export interface Ping {
  app: string
  protocol: number
  epoch: string
}

/** `<itemKey>|<rest>` split at the FIRST bar (item keys are UUIDs; a tag name may contain a bar). */
export function splitKey(key: string): [string, string] {
  const bar = key.indexOf('|')
  if (bar <= 0 || bar === key.length - 1) throw new Error(`Not a composite key: ${key}`)
  return [key.substring(0, bar), key.substring(bar + 1)]
}
