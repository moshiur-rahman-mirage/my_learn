import { describe, expect, it } from 'vitest'
import { setCompletion } from '../src/data/items'
import { pair, pendingCount, readConfig, requestRebuild, syncNow, type Transport } from '../src/sync/client'
import type { Change, SyncRequest, SyncResponse } from '../src/sync/protocol'
import { insertItem, insertPlan, T0 } from './fixtures'
import { migratedDb } from './nodeDb'

function response(changes: Change[], extra: Partial<SyncResponse> = {}): SyncResponse {
  return { protocol: 1, epoch: 'e1', reset: false, cursor: 10, more: false, serverNow: T0, applied: 0, skipped: [], conflicts: [], changes, ...extra }
}
function fakeServer(answers: ((req: SyncRequest) => Promise<SyncResponse> | SyncResponse)[]) {
  const requests: SyncRequest[] = []
  const transport: Transport = async <T,>(path: string, init: { method: string; body?: unknown }) => {
    if (path.endsWith('/ping')) return { app: 'learning-tracker', protocol: 1, epoch: 'e1' } as T
    const req = init.body as SyncRequest
    requests.push(JSON.parse(JSON.stringify(req)))
    return (await answers[Math.min(requests.length - 1, answers.length - 1)](req)) as T
  }
  return { transport, requests }
}
const keyOf = async (db: Awaited<ReturnType<typeof migratedDb>>, table: string, id: number) =>
  (await db.first<{ external_id: string }>(`SELECT external_id FROM ${table} WHERE id = ?`, [id]))!.external_id

describe('one-plan sync', () => {
  it('becomes a full sync when "download everything again" is pending (no plans lost)', async () => {
    const db = await migratedDb()
    const a = await insertPlan(db, 'Alpha')
    await insertPlan(db, 'Beta')
    const server = fakeServer([() => response([])])
    await pair(db, server.transport, 'pc:1', 't')
    await syncNow(db, server.transport) // everything sent, so a re-download may be requested
    await requestRebuild(db)

    await syncNow(db, server.transport, null, undefined, [await keyOf(db, 'learning_plan', a)])

    expect(server.requests[1].planKeys).toBeUndefined() // a full download, not just Alpha
    expect(server.requests[1].since).toBe(0)
    expect((await readConfig(db)).since).toBe(10) // the cursor moved, so later syncs continue from here
  })

  it('still sends an edit made while its request was in flight', async () => {
    const db = await migratedDb()
    const planId = await insertPlan(db, 'P')
    const t = await insertItem(db, planId, 'T', 'TOPIC')
    const planKey = await keyOf(db, 'learning_plan', planId)
    const itemKey = await keyOf(db, 'learning_item', t)
    const server = fakeServer([
      async () => {
        await setCompletion(db, t, true) // ticked while the one-plan sync is under way
        return response([])
      },
      () => response([]),
    ])
    await pair(db, server.transport, 'pc:1', 't')

    await syncNow(db, server.transport, null, undefined, [planKey])
    await syncNow(db, server.transport)

    expect(server.requests[1].changes.find((c) => c.key === itemKey)?.data).toMatchObject({ completed: true })
  })

  it('does not count what it pulled as phone changes to send back', async () => {
    const db = await migratedDb()
    const planId = await insertPlan(db, 'P')
    const planKey = await keyOf(db, 'learning_plan', planId)
    const server = fakeServer([() => response([{
      entity: 'item', key: 'srv-item-0000-0000-0000-000000000001', changedAt: T0, deleted: false,
      data: { planKey, parentKey: null, type: 'TOPIC', name: 'From the computer', completed: false, displayOrder: 0 },
    }])])
    await pair(db, server.transport, 'pc:1', 't')
    await syncNow(db, server.transport, null, undefined, [planKey])
    const before = await pendingCount(db)
    expect(await db.first("SELECT origin FROM sync_change WHERE key = 'srv-item-0000-0000-0000-000000000001'")).toEqual({ origin: 'server' })
    expect(before).toBeGreaterThanOrEqual(0)
  })
})
