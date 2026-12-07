import { describe, expect, it } from 'vitest'
import { chunk, orderForPush } from '../src/sync/batching'
import { pair, syncNow, type Transport } from '../src/sync/client'
import type { Change, SyncRequest, SyncResponse } from '../src/sync/protocol'
import { insertItem, insertPlan, T0 } from './fixtures'
import { migratedDb } from './nodeDb'

const item = (key: string, parentKey: string | null): Change =>
  ({ entity: 'item', key, changedAt: T0, deleted: false, data: { parentKey, planKey: 'p' } })

describe('orderForPush', () => {
  it('puts parents before children whatever the input order, and deletes last', () => {
    const input: Change[] = [
      { entity: 'item', key: 'gone', changedAt: T0, deleted: true, data: null },
      item('c', 'b'), item('b', 'a'), item('a', null),
      { entity: 'plan', key: 'p', changedAt: T0, deleted: false, data: {} },
    ]
    expect(orderForPush(input).map((c) => c.key)).toEqual(['p', 'a', 'b', 'c', 'gone'])
  })
  it('survives a parent cycle without looping', () => {
    expect(orderForPush([item('x', 'y'), item('y', 'x')])).toHaveLength(2)
  })
  it('chunks', () => {
    expect(chunk([1, 2, 3, 4, 5], 2)).toEqual([[1, 2], [3, 4], [5]])
    expect(chunk([], 2)).toEqual([])
  })
})

describe('batched push', () => {
  const ok = (extra: Partial<SyncResponse> = {}): SyncResponse =>
    ({ protocol: 1, epoch: 'e1', reset: false, cursor: 7, more: false, serverNow: T0, applied: 0, skipped: [], conflicts: [], changes: [], ...extra })

  async function setup(failOn = Infinity) {
    const db = await migratedDb()
    const plan = await insertPlan(db, 'P')
    for (let i = 0; i < 1200; i++) await insertItem(db, plan, `T${i}`, 'TOPIC')
    const requests: SyncRequest[] = []
    let failed = false
    const transport: Transport = async <T,>(path: string, init: { body?: unknown }) => {
      if (path.endsWith('/ping')) return { app: 'learning-tracker', protocol: 1, epoch: 'e1' } as T
      requests.push(JSON.parse(JSON.stringify(init.body)))
      if (requests.length === failOn && !failed) { failed = true; throw new Error('boom') }
      return ok({ applied: (init.body as SyncRequest).changes.length }) as T
    }
    await pair(db, transport, 'pc:1', 't')
    return { db, requests, transport }
  }

  it('splits a large push into several requests that together carry every change once', async () => {
    const { db, requests, transport } = await setup()
    const seen: number[] = []
    const report = await syncNow(db, transport, null, (p) => { if (p.sent !== undefined) seen.push(p.sent) })
    expect(requests.length).toBe(3) // 1201 changes at 500 each
    expect(requests.map((r) => r.changes.length)).toEqual([500, 500, 201])
    expect(new Set(requests.flatMap((r) => r.changes.map((c) => c.key))).size).toBe(1201)
    expect(requests[0].changes[0].entity).toBe('plan') // parent first
    expect(requests.every((r) => r.since === 0)).toBe(true)
    expect(report.pushed).toBe(1201)
    expect(report.appliedOnServer).toBe(1201)
    expect(seen).toEqual([500, 1000])
  })

  it('marks nothing as sent when a later batch fails, then resends everything', async () => {
    const { db, requests, transport } = await setup(2)
    await expect(syncNow(db, transport)).rejects.toThrow('boom')
    const { pendingCount } = await import('../src/sync/client')
    expect(await pendingCount(db)).toBe(1201)
    requests.length = 0
    await syncNow(db, transport)
    expect(requests.map((r) => r.changes.length)).toEqual([500, 500, 201])
    expect(await pendingCount(db)).toBe(0)
  })
})

describe('splitForcedPlan', () => {
  const rows = (n: number): Change[] => [
    { entity: 'plan', key: 'p', changedAt: T0, deleted: false, data: {} },
    ...Array.from({ length: n }, (_, i) => item(`i${i}`, null)),
  ]
  const copy = (n: number) => ({ planKey: 'p', planName: 'P', requestedAt: T0, changes: rows(n) })

  it('leaves a copy that fits untouched', async () => {
    const { splitForcedPlan } = await import('../src/sync/batching')
    const f = copy(10)
    expect(splitForcedPlan(f)).toEqual([f])
  })
  it('marks every piece but the last as "more" and lists all rows on the last', async () => {
    const { splitForcedPlan } = await import('../src/sync/batching')
    const pieces = splitForcedPlan(copy(1100), 500)
    expect(pieces.map((p) => p.changes.length)).toEqual([500, 500, 101])
    expect(pieces.map((p) => p.more ?? false)).toEqual([true, true, false])
    expect(pieces[0].keep).toBeUndefined()
    expect(pieces[2].keep).toHaveLength(1101)
    expect(pieces[2].keep).toContain('plan:p')
    expect(pieces[0].changes[0].entity).toBe('plan')
  })
})

describe('a large "Send this plan"', () => {
  it('sends the copy in pieces, the last one in the request that pulls', async () => {
    const db = await migratedDb()
    const plan = await insertPlan(db, 'Big')
    for (let i = 0; i < 1100; i++) await insertItem(db, plan, `T${i}`, 'TOPIC')
    const { requestPlanSend } = await import('../src/sync/force')
    const requests: SyncRequest[] = []
    const transport: Transport = async <T,>(path: string, init: { body?: unknown }) => {
      if (path.endsWith('/ping')) return { app: 'learning-tracker', protocol: 1, epoch: 'e1' } as T
      requests.push(JSON.parse(JSON.stringify(init.body)))
      return { protocol: 1, epoch: 'e1', reset: false, cursor: 3, more: false, serverNow: T0, applied: 0, skipped: [], conflicts: [], changes: [] } as T
    }
    await pair(db, transport, 'pc:1', 't')
    const key = (await db.first<{ external_id: string }>('SELECT external_id FROM learning_plan'))!.external_id
    await requestPlanSend(db, key)
    const report = await syncNow(db, transport)
    const pieces = requests.flatMap((r) => r.forcePlans ?? [])
    expect(pieces.length).toBeGreaterThan(1)
    expect(pieces.slice(0, -1).every((p) => p.more === true)).toBe(true)
    expect(requests.at(-1)!.forcePlans).toHaveLength(1)
    expect(requests.at(-1)!.forcePlans![0].keep!.length).toBe(1101)
    expect(report.sentPlans).toEqual(['Big'])
  })
})
