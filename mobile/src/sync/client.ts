import type { Db } from '@/db/types'
import { nowIso } from '@/domain/dates'
import { applyServerChanges } from './apply'
import { chunk, orderForPush, PUSH_BATCH_SIZE, splitForcedPlan } from './batching'
import { applyForcedPlan, clearPlanSends, markApplied, pendingPlanSends, planCopy, wasApplied } from './force'
import { readSnapshot } from './snapshots'
import { forcedId, PROTOCOL, type Change, type Entity, type ForcedPlan, type Ping, type SyncRequest, type SyncResponse } from './protocol'

/**
 * Phone side of two-way sync (docs/SYNC_PROTOCOL.md §4).
 *
 * Analogy: the phone keeps a logbook of rows it changed. Syncing hands the desktop the pages
 * written since the last visit and takes back the desktop's pages; the desktop decides any
 * argument about the same row.
 */

// app_meta keys (V7 creates the phone's OWN `sync_epoch`; the server's is stored separately)
const K = {
  deviceId: 'device_id',
  url: 'sync_server_url',
  token: 'sync_token',
  serverEpoch: 'sync_server_epoch',
  since: 'sync_since',
  pushedSeq: 'sync_pushed_seq',
  lastSyncAt: 'sync_last_at',
  /** the computer whose data this phone holds (set by a completed sync; kept when unpairing) */
  historyUrl: 'sync_history_url',
  historyEpoch: 'sync_history_epoch',
  connections: 'sync_saved_connections',
  /** '1': the next sync discards the phone's synced data and downloads everything again */
  rebuild: 'sync_rebuild',
} as const

export interface SyncConfig {
  deviceId: string
  url: string | null
  token: string | null
  serverEpoch: string | null
  since: number
  pushedSeq: number
  lastSyncAt: string | null
  /** the next sync will download everything again */
  rebuild: boolean
}

export interface SavedConnection {
  label: string | null
  url: string
  token: string
}

export interface SyncReport {
  pushed: number
  pulled: number
  appliedOnServer: number
  skipped: { entity: string; key: string; reason: string }[]
  conflicts: { entity: string; key: string; resolution: string }[]
  reset: boolean
  /** this phone's data was replaced by the computer's (new computer, or "Download everything again") */
  rebuilt: boolean
  pages: number
  /** plans this phone sent to replace the computer's copy ("Send this plan") */
  sentPlans: string[]
  /** plans the computer sent that replaced this phone's copy */
  receivedPlans: string[]
}

/** Sends one request; throws {@link SyncError} for HTTP and network failures. */
export type Transport = <T>(path: string, init: { method: 'GET' | 'POST'; token: string; body?: unknown }) => Promise<T>

export class SyncError extends Error {
  constructor(
    message: string,
    readonly kind: 'not-paired' | 'unreachable' | 'server' | 'protocol' | 'unsent-changes',
  ) {
    super(message)
  }
}

async function meta(db: Db, key: string): Promise<string | null> {
  return (await db.first<{ value: string }>('SELECT value FROM app_meta WHERE key = ?', [key]))?.value ?? null
}

async function setMeta(db: Db, key: string, value: string | null): Promise<void> {
  if (value === null) await db.run('DELETE FROM app_meta WHERE key = ?', [key])
  else await db.run('INSERT OR REPLACE INTO app_meta (key, value) VALUES (?, ?)', [key, value])
}

export async function readConfig(db: Db): Promise<SyncConfig> {
  let deviceId = await meta(db, K.deviceId)
  if (!deviceId) {
    deviceId = (await db.first<{ id: string }>('SELECT lower(hex(randomblob(16))) AS id'))!.id
    await setMeta(db, K.deviceId, deviceId)
  }
  return {
    deviceId,
    url: await meta(db, K.url),
    token: await meta(db, K.token),
    serverEpoch: await meta(db, K.serverEpoch),
    since: Number((await meta(db, K.since)) ?? 0),
    pushedSeq: Number((await meta(db, K.pushedSeq)) ?? 0),
    lastSyncAt: await meta(db, K.lastSyncAt),
    rebuild: (await meta(db, K.rebuild)) === '1',
  }
}

export async function readSavedConnections(db: Db): Promise<SavedConnection[]> {
  const value = await meta(db, K.connections)
  if (!value) return []
  let connections: unknown
  try {
    connections = JSON.parse(value)
  } catch {
    return [] // damaged list: forget it (pairing again saves a fresh one); there is no remove button to point to
  }
  if (!Array.isArray(connections) || connections.some((entry) =>
    !entry || typeof entry !== 'object' ||
    (entry.label !== null && typeof entry.label !== 'string') ||
    typeof entry.url !== 'string' || typeof entry.token !== 'string')) {
    return [] // damaged list: forget it (pairing again saves a fresh one); there is no remove button to point to
  }
  return connections as SavedConnection[]
}

/** Normalizes what the user typed or scanned: "192.168.1.20:38427" → "http://192.168.1.20:38427". */
export function normalizeUrl(raw: string): string {
  let url = raw.trim().replace(/\/+$/, '')
  if (!/^https?:\/\//i.test(url)) url = 'http://' + url
  return url
}

/** Parses the desktop's pairing QR code: {"url":"http://…","token":"…"}. */
export function parsePairingCode(text: string): { url: string; token: string } | null {
  try {
    const v = JSON.parse(text) as { url?: unknown; token?: unknown }
    return typeof v.url === 'string' && typeof v.token === 'string' && v.token.length > 0 ? { url: normalizeUrl(v.url), token: v.token } : null
  } catch {
    return null
  }
}

/**
 * Checks the address and token with the desktop, then stores them.
 *
 * Pairing with a DIFFERENT computer than the one this phone's data came from makes the next sync
 * start fresh: the phone's synced data is replaced by that computer's. (Two databases give the same
 * plan different sync keys, so merging them would duplicate plans.) Changes not yet sent to the
 * previous computer would be lost, so that needs `discardUnsent`; without it a SyncError of kind
 * 'unsent-changes' is thrown. A phone that never synced keeps its data and uploads it.
 */
export async function pair(
  db: Db,
  transport: Transport,
  rawUrl: string,
  token: string,
  discardUnsent = false,
  label: string | null = null,
): Promise<Ping> {
  const url = normalizeUrl(rawUrl)
  const ping = await transport<Ping>(`${url}/api/sync/ping`, { method: 'GET', token })
  if (ping.app !== 'learning-tracker') throw new SyncError('That address is not a Learning Tracker.', 'protocol')
  if (ping.protocol !== PROTOCOL) {
    throw new SyncError(`The computer speaks sync protocol ${ping.protocol}, this app ${PROTOCOL}. Update the older one.`, 'protocol')
  }
  const old = await readConfig(db)
  const history = await meta(db, K.historyUrl)
  const historyEpoch = await meta(db, K.historyEpoch)
  const sameComputer = history !== null && (history === url || historyEpoch === ping.epoch)
  const otherComputer = history !== null && !sameComputer
  if (otherComputer && !discardUnsent) {
    const unsent = await pendingCount(db)
    if (unsent > 0) {
      throw new SyncError(
        `This phone has ${unsent} change(s) not yet sent to ${history}. Pairing with another computer replaces this phone's data with that computer's, so they would be lost.`,
        'unsent-changes',
      )
    }
  }
  await db.transaction(async () => {
    if (old.url !== url && !sameComputer) {
      await setMeta(db, K.since, '0')
      await setMeta(db, K.serverEpoch, null)
      await setMeta(db, K.lastSyncAt, null)
    }
    if (otherComputer) await setMeta(db, K.rebuild, '1')
    await setMeta(db, K.url, url)
    await setMeta(db, K.token, token)
    const connections = await readSavedConnections(db)
    const next: SavedConnection = { label: label?.trim() || null, url, token }
    const existing = connections.findIndex((connection) => connection.url === url)
    if (existing < 0) connections.push(next)
    else connections[existing] = next
    await setMeta(db, K.connections, JSON.stringify(connections))
  })
  return ping
}

/**
 * Makes the next sync replace this phone's synced data with the computer's (Sync tab →
 * "Download everything again"). Refuses while changes are unsent, unless `discardUnsent`.
 */
export async function requestRebuild(db: Db, discardUnsent = false): Promise<void> {
  if (!discardUnsent) {
    const unsent = await pendingCount(db)
    if (unsent > 0) throw new SyncError(`${unsent} change(s) on this phone haven't been sent yet. Sync first, or discard them.`, 'unsent-changes')
  }
  await setMeta(db, K.rebuild, '1')
}

export async function unpair(db: Db): Promise<void> {
  await db.transaction(async () => {
    for (const k of [K.url, K.token, K.serverEpoch, K.since]) await setMeta(db, k, null)
  })
}

/** Local changes not yet sent: lines changed on this phone after the last successful push. */
async function localChanges(db: Db, pushedSeq: number, planKeys: string[] | null = null): Promise<Change[]> {
  const lines = await db.all<{ entity: Entity; key: string; changed_at: string; deleted: number }>(
    'SELECT entity, key, changed_at, deleted FROM sync_change WHERE origin IS NULL AND seq > ? ORDER BY seq',
    [pushedSeq],
  )
  const changes: Change[] = []
  for (const l of lines) {
    const data = l.deleted ? null : await readSnapshot(db, l.entity, l.key)
    if (planKeys && !(await changeBelongsToPlan(db, l.entity, l.key, data, planKeys))) continue
    changes.push({ entity: l.entity, key: l.key, changedAt: l.changed_at, deleted: data === null, data })
  }
  return changes
}

async function changeBelongsToPlan(
  db: Db,
  entity: Entity,
  key: string,
  data: import('./protocol').Snapshot | null,
  planKeys: string[],
): Promise<boolean> {
  if (entity === 'plan') return planKeys.includes(key)
  const itemKey = entity === 'item'
    ? key
    : entity === 'itemTag' || entity === 'flashcard' || entity === 'noteRead'
      ? key.substring(0, key.indexOf('|'))
      : typeof data?.itemKey === 'string'
        ? data.itemKey
        : await db.first<{ key: string }>(
          entity === 'link'
            ? 'SELECT i.external_id AS key FROM item_link x JOIN learning_item i ON i.id = x.item_id WHERE x.external_id = ?'
            : entity === 'timeLog'
              ? 'SELECT i.external_id AS key FROM time_log x JOIN learning_item i ON i.id = x.item_id WHERE x.external_id = ?'
              : 'SELECT i.external_id AS key FROM learning_item i WHERE i.external_id = ?',
          [key],
        ).then((row) => row?.key) ?? null
  if (!itemKey) return false
  const plan = await db.first<{ key: string }>(
    'SELECT p.external_id AS key FROM learning_item i JOIN learning_plan p ON p.id = i.plan_id WHERE i.external_id = ?',
    [itemKey],
  )
  return plan !== null && plan !== undefined && planKeys.includes(plan.key)
}

/** Number of local changes waiting to be synced (shown on the Sync button). */
export async function pendingCount(db: Db): Promise<number> {
  const cfg = await readConfig(db)
  return (await db.first<{ n: number }>('SELECT COUNT(*) AS n FROM sync_change WHERE origin IS NULL AND seq > ?', [cfg.pushedSeq]))?.n ?? 0
}

async function maxSeq(db: Db): Promise<number> {
  return (await db.first<{ s: number }>('SELECT COALESCE(MAX(seq), 0) AS s FROM sync_change'))!.s
}

/** Removes every synced row before rebuilding from the server (its history was replaced). */
async function wipe(db: Db): Promise<void> {
  await db.run('DELETE FROM learning_plan') // cascades items and everything hanging off them
  await db.run('DELETE FROM tag')
  await db.run('DELETE FROM sync_change')
}

export interface SyncProgress {
  /** pages received so far */
  pages: number
  /** changes applied on this phone so far */
  received: number
  /** more pages are coming */
  more: boolean
  /** while pushing: changes the computer has taken so far, and how many there are in all */
  sent?: number
  toSend?: number
}

const activeSyncs = new WeakMap<Db, Promise<SyncReport>>()

/** Pushes local changes and pulls the desktop's, page by page; `onProgress` runs after each page. */
export async function syncNow(
  db: Db,
  transport: Transport,
  deviceName: string | null = null,
  onProgress?: (p: SyncProgress) => void,
  planKeys: string[] | null = null,
): Promise<SyncReport> {
  const active = activeSyncs.get(db)
  if (active) return active

  const run = performSync(db, transport, deviceName, onProgress, planKeys)
  activeSyncs.set(db, run)
  try {
    return await run
  } finally {
    if (activeSyncs.get(db) === run) activeSyncs.delete(db)
  }
}

async function performSync(
  db: Db,
  transport: Transport,
  deviceName: string | null,
  onProgress?: (p: SyncProgress) => void,
  requestedPlanKeys: string[] | null = null,
): Promise<SyncReport> {
  const cfg = await readConfig(db)
  if (!cfg.url || !cfg.token) throw new SyncError('Pair with your computer first (Sync → Pair).', 'not-paired')
  // A pending "download everything again" wipes the phone first, so it must be a full sync: a
  // one-plan sync would wipe, bring back only that plan, and clear the flag (the rest gone for good).
  const planKeys = cfg.rebuild ? null : requestedPlanKeys

  // starting fresh: push nothing, pull everything, and replace the local data with it
  const rebuild = cfg.rebuild
  const pushedUpTo = await maxSeq(db)
  const changes = rebuild ? [] : await localChanges(db, cfg.pushedSeq, planKeys)
  // "Send this plan": whole-plan copies that replace the computer's (not when starting fresh)
  const sendKeys = await pendingPlanSends(db)
  const forcePlans: ForcedPlan[] = []
  if (!rebuild) {
    const requestedAt = nowIso()
    for (const key of sendKeys) {
      const copy = await planCopy(db, key, requestedAt)
      if (copy) forcePlans.push(copy)
    }
  }
  const report: SyncReport = {
    pushed: changes.length, pulled: 0, appliedOnServer: 0, skipped: [], conflicts: [], reset: false, rebuilt: false, pages: 0,
    sentPlans: forcePlans.map((f) => f.planName), receivedPlans: [],
  }

  // Push in batches. Every part but the last goes in its own request whose answer is not used: the
  // cursor stays put, so the last request (which does the pulling) sees the same history and a
  // reset is still noticed. Parts are ordinary changes first, then the pieces of each plan copy
  // ("Send this plan"; a copy is replaced as a whole, so its pieces keep their order). Nothing is
  // marked sent until the last request succeeds, and the computer applies repeats harmlessly, so a
  // failure part-way is simply retried.
  const parts: { changes: Change[]; forcePlans: ForcedPlan[] }[] = [
    ...chunk(orderForPush(changes), PUSH_BATCH_SIZE).map((batch) => ({ changes: batch, forcePlans: [] as ForcedPlan[] })),
    ...forcePlans.flatMap((f) => splitForcedPlan(f)).map((piece) => ({ changes: [] as Change[], forcePlans: [piece] })),
  ]
  let lastPart = parts.pop() ?? { changes: [], forcePlans: [] }
  // a plan copy that fits in one piece rides with the last ordinary changes, as one request
  const before = parts.at(-1)
  if (lastPart.forcePlans.length > 0 && before && before.forcePlans.length === 0) {
    parts.pop()
    lastPart = { changes: before.changes, forcePlans: lastPart.forcePlans }
  }
  const toSend = changes.length + forcePlans.reduce((n, f) => n + f.changes.length, 0)
  let sentSoFar = 0
  for (const part of parts) {
    const res = await transport<SyncResponse>(`${cfg.url}/api/sync`, {
      method: 'POST', token: cfg.token,
      body: {
        protocol: PROTOCOL, deviceId: cfg.deviceId, deviceName, epoch: cfg.serverEpoch, since: cfg.since,
        clientNow: nowIso(), changes: part.changes, ...(planKeys ? { planKeys } : {}),
        ...(part.forcePlans.length ? { forcePlans: part.forcePlans } : {}),
      } satisfies SyncRequest,
    })
    if (res.protocol !== PROTOCOL) throw new SyncError('The computer answered with another sync protocol version.', 'protocol')
    report.appliedOnServer += res.applied
    report.skipped.push(...res.skipped)
    report.conflicts.push(...res.conflicts)
    sentSoFar += part.changes.length + part.forcePlans.reduce((n, f) => n + f.changes.length, 0)
    onProgress?.({ pages: 0, received: 0, more: true, sent: sentSoFar, toSend })
  }

  let request: SyncRequest = {
    protocol: PROTOCOL, deviceId: cfg.deviceId, deviceName,
    epoch: rebuild ? null : cfg.serverEpoch, since: rebuild ? 0 : cfg.since, clientNow: nowIso(), changes: lastPart.changes,
    ...(planKeys ? { planKeys } : {}),
    ...(lastPart.forcePlans.length ? { forcePlans: lastPart.forcePlans } : {}),
  }
  let deferred: Change[] = []
  let acks: string[] = []
  let ackRounds = 0
  for (;;) {
    const res = await transport<SyncResponse>(`${cfg.url}/api/sync`, { method: 'POST', token: cfg.token, body: request })
    if (res.protocol !== PROTOCOL) throw new SyncError('The computer answered with another sync protocol version.', 'protocol')
    const first = report.pages === 0
    report.pages++
    await db.transaction(async () => {
      if (first && (res.reset || rebuild)) {
        report.reset = res.reset
        report.rebuilt = rebuild
        await wipe(db)
      }
      const before = await maxSeq(db)
      const combined = [...deferred, ...res.changes].filter((change, index, all) =>
        all.findIndex((candidate) => candidate.entity === change.entity && candidate.key === change.key) === index)
      const outcome = await applyServerChanges(db, combined, first && (res.reset || rebuild) ? 0 : pushedUpTo)
      deferred = outcome.skipped
        .filter((skip) => skip.reason === 'PARENT_DELETED' || skip.reason === 'PLAN_DELETED')
        .map((skip) => combined.find((change) => change.entity === skip.entity && change.key === skip.key))
        .filter((change): change is Change => change !== undefined)
      // what came from the server is not ours to push back
      if (planKeys) {
        // only the rows that were sent: an edit made while the request was in flight has a higher
        // seq and must still go out next time
        for (const change of changes) {
          await db.run("UPDATE sync_change SET origin = 'server' WHERE origin IS NULL AND seq <= ? AND entity = ? AND key = ?",
            [pushedUpTo, change.entity, change.key])
        }
        // and what this page brought in is the computer's, not ours to send back
        await db.run("UPDATE sync_change SET origin = 'server' WHERE seq > ?", [before])
      } else {
        await db.run("UPDATE sync_change SET origin = 'server' WHERE seq > ?", [before])
      }
      report.pulled += outcome.applied
      report.skipped.push(...outcome.skipped.filter((skip) =>
        skip.reason !== 'PARENT_DELETED' && skip.reason !== 'PLAN_DELETED'))

      // plans the computer sent: they replace this phone's copy, after the ordinary changes
      if (res.forcePlans?.length) {
        const beforeForce = await maxSeq(db)
        for (const f of res.forcePlans) {
          const id = forcedId(f)
          if (!(await wasApplied(db, id))) {
            const forced = await applyForcedPlan(db, f)
            report.pulled += forced.applied
            report.skipped.push(...forced.skipped)
            report.receivedPlans.push(f.planName)
            await markApplied(db, id)
          }
          acks.push(id)
        }
        await db.run("UPDATE sync_change SET origin = 'server' WHERE seq > ?", [beforeForce])
      }
      if (first) {
        // the computer took the copies sent with this request: they are done, as are their rows
        await clearPlanSends(db, sendKeys)
        for (const f of forcePlans) {
          for (const change of f.changes) {
            await db.run("UPDATE sync_change SET origin = 'server' WHERE origin IS NULL AND seq <= ? AND entity = ? AND key = ?",
              [pushedUpTo, change.entity, change.key])
          }
        }
        report.appliedOnServer += res.applied
        report.skipped.push(...res.skipped)
        report.conflicts.push(...res.conflicts)
        if (planKeys) {
          // A plan-only sync must not mark unrelated local changes or advance the global cursor.
          await setMeta(db, K.pushedSeq, String(cfg.pushedSeq))
        } else {
          await setMeta(db, K.pushedSeq, String(first && (res.reset || rebuild) ? await maxSeq(db) : pushedUpTo))
        }
      }
      if (!res.more) {
        if (!planKeys) await setMeta(db, K.since, String(res.cursor))
        await setMeta(db, K.serverEpoch, res.epoch)
        await setMeta(db, K.lastSyncAt, nowIso())
        await setMeta(db, K.historyUrl, cfg.url)
        await setMeta(db, K.historyEpoch, res.epoch)
        await setMeta(db, K.rebuild, null)
      }
    })
    onProgress?.({ pages: report.pages, received: report.pulled, more: res.more })
    // tell the computer which sent plans arrived, so it stops sending them (one short extra request)
    const ack = acks.length > 0 && ackRounds < 3
    if (!res.more && !ack) return report
    if (!res.more) ackRounds++
    request = {
      protocol: request.protocol, deviceId: request.deviceId, deviceName: request.deviceName,
      epoch: res.epoch, since: res.cursor, clientNow: nowIso(), changes: [],
      ...(planKeys ? { planKeys } : {}),
      ...(acks.length ? { forceAck: acks } : {}),
    }
    acks = []
  }
}

/** The real transport: fetch with a timeout and readable errors. */
export function fetchTransport(timeoutMs = 60_000): Transport {
  return async <T,>(url: string, init: { method: 'GET' | 'POST'; token: string; body?: unknown }): Promise<T> => {
    const controller = new AbortController()
    const timer = setTimeout(() => controller.abort(), timeoutMs)
    let res: Response
    // the timer covers the whole exchange, body included: a server that sends headers and stalls must not hang a sync
    try {
      res = await fetch(url, {
        method: init.method,
        headers: { Authorization: `Bearer ${init.token}`, 'Content-Type': 'application/json', Accept: 'application/json' },
        body: init.body === undefined ? undefined : JSON.stringify(init.body),
        signal: controller.signal,
      })
    } catch {
      clearTimeout(timer)
      if (controller.signal.aborted) {
        throw new SyncError('Your computer took too long to answer. It may be busy or asleep; try again in a moment.', 'unreachable')
      }
      throw new SyncError(
        "Can't reach your computer. Check that it's on, the Learning Tracker is running, and both are on the same Wi-Fi.",
        'unreachable',
      )
    }
    try {
      if (res.status === 401) throw new SyncError('Not paired: the token is wrong or was reset. Pair again.', 'not-paired')
      if (res.status === 403) throw new SyncError('The computer refused the connection (403). Update the desktop app.', 'server')
      if (!res.ok) {
        let message = `${res.status} ${res.statusText}`
        try {
          message = ((await res.json()) as { message?: string }).message ?? message
        } catch {
          // not JSON
        }
        throw new SyncError(`Sync failed on the computer: ${message}`, res.status === 409 ? 'protocol' : 'server')
      }
      try {
        return (await res.json()) as T
      } catch {
        if (controller.signal.aborted) throw new SyncError('The computer stopped answering partway through. Try again.', 'unreachable')
        throw new SyncError("The address answered, but not like the Learning Tracker (a Wi-Fi sign-in page, or another app?). Check the address.", 'protocol')
      }
    } finally {
      clearTimeout(timer)
    }
  }
}
