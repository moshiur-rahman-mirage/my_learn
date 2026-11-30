import { describe, expect, it } from 'vitest'
import { saveNote } from '../src/data/notes'
import { pair, pendingCount, syncNow, type Transport } from '../src/sync/client'
import { pendingPlanSends, requestPlanSend } from '../src/sync/force'
import type { Change, ForcedPlan, SyncRequest, SyncResponse } from '../src/sync/protocol'
import { insertItem, insertPlan, T0 } from './fixtures'
import { migratedDb } from './nodeDb'

const ping = { app: 'learning-tracker', protocol: 1, epoch: 'e1' }

function response(changes: Change[], extra: Partial<SyncResponse> = {}): SyncResponse {
  return { protocol: 1, epoch: 'e1', reset: false, cursor: 10, more: false, serverNow: T0, applied: 0, skipped: [], conflicts: [], changes, ...extra }
}

function fakeServer(answers: ((req: SyncRequest) => SyncResponse)[]) {
  const requests: SyncRequest[] = []
  const transport: Transport = async <T,>(path: string, init: { method: string; body?: unknown }) => {
    if (path.endsWith('/ping')) return ping as T
    const req = init.body as SyncRequest
    requests.push(JSON.parse(JSON.stringify(req)))
    const answer = answers[requests.length - 1]
    if (!answer) throw new Error(`unexpected request #${requests.length}`)
    return answer(req) as T
  }
  return { transport, requests }
}

const extId = async (db: Awaited<ReturnType<typeof migratedDb>>, table: string, id: number) =>
  (await db.first<{ external_id: string }>(`SELECT external_id FROM ${table} WHERE id = ?`, [id]))!.external_id

async function setup() {
  const db = await migratedDb()
  const planId = await insertPlan(db, 'Algorithms')
  const moduleId = await insertItem(db, planId, 'Sorting', 'MODULE')
  const topicId = await insertItem(db, planId, 'Heap sort', 'TOPIC', moduleId)
  const extraId = await insertItem(db, planId, 'Only on phone', 'TOPIC', moduleId, { order: 1 })
  await saveNote(db, topicId, 'Q: Heap?\nA: A tree.', 'MARKDOWN')
  return {
    db, planId, moduleId, topicId, extraId,
    planKey: await extId(db, 'learning_plan', planId),
    moduleKey: await extId(db, 'learning_item', moduleId),
    topicKey: await extId(db, 'learning_item', topicId),
  }
}

describe('send a plan to the computer', () => {
  it('sends the whole plan as one copy, then forgets the request', async () => {
    const { db, planKey, topicKey } = await setup()
    const other = await insertPlan(db, 'Other')
    await insertItem(db, other, 'Not sent', 'TOPIC')
    const server = fakeServer([() => response([])])
    await pair(db, server.transport, 'pc:1', 't')
    await requestPlanSend(db, planKey)
    await requestPlanSend(db, planKey) // once is enough

    const report = await syncNow(db, server.transport)

    const [sent] = server.requests[0].forcePlans!
    expect(sent.planKey).toBe(planKey)
    expect(sent.planName).toBe('Algorithms')
    const entities = sent.changes.map((c) => c.entity)
    expect(entities[0]).toBe('plan')
    expect(entities.filter((e) => e === 'item')).toHaveLength(3)
    expect(entities).toContain('note')
    expect(entities).toContain('flashcard')
    expect(sent.changes.find((c) => c.entity === 'note')!.key).toBe(topicKey)
    expect(sent.changes.some((c) => c.data?.name === 'Not sent')).toBe(false)
    expect(report.sentPlans).toEqual(['Algorithms'])
    expect(await pendingPlanSends(db)).toEqual([])
    expect(await pendingCount(db)).toBe(0)
  })

  it('keeps the request when the sync fails, so the next sync sends it', async () => {
    const { db, planKey } = await setup()
    const failing: Transport = async <T,>(path: string) => {
      if (path.endsWith('/ping')) return ping as T
      throw new Error('offline')
    }
    await pair(db, failing, 'pc:1', 't')
    await requestPlanSend(db, planKey)
    await expect(syncNow(db, failing)).rejects.toThrow('offline')
    expect(await pendingPlanSends(db)).toEqual([planKey])
  })
})

describe('receive a plan from the computer', () => {
  it('replaces the phone copy, deletes rows the copy lacks, and acknowledges it once', async () => {
    const { db, planId, extraId, topicId, planKey, moduleKey, topicKey } = await setup()
    const server0 = fakeServer([() => response([])])
    await pair(db, server0.transport, 'pc:1', 't')
    await syncNow(db, server0.transport) // everything pushed
    // an unsent phone edit of the plan: the computer's copy overrides it
    await db.run("UPDATE learning_item SET name = 'Phone rename', updated_at = '2030-01-01T00:00:00.000Z' WHERE id = ?", [topicId])

    const copy: ForcedPlan = {
      planKey, planName: 'Algorithms (desk)', requestedAt: '2026-11-30T08:00:00.000Z',
      changes: [
        { entity: 'plan', key: planKey, changedAt: T0, deleted: false, data: { name: 'Algorithms (desk)', description: null, status: 'ACTIVE', targetDate: null, createdAt: T0, updatedAt: T0 } },
        { entity: 'item', key: moduleKey, changedAt: T0, deleted: false, data: { planKey, parentKey: null, type: 'MODULE', name: 'Sorting', description: null, priority: null, completed: false, completedAt: null, displayOrder: 0, createdAt: T0, updatedAt: T0 } },
        { entity: 'item', key: topicKey, changedAt: T0, deleted: false, data: { planKey, parentKey: moduleKey, type: 'TOPIC', name: 'Heap sort (desk)', description: null, priority: 'MUST', completed: true, completedAt: T0, displayOrder: 0, createdAt: T0, updatedAt: T0 } },
        { entity: 'item', key: 'aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee', changedAt: T0, deleted: false, data: { planKey, parentKey: moduleKey, type: 'TOPIC', name: 'From desk', description: null, priority: null, completed: false, completedAt: null, displayOrder: 1, createdAt: T0, updatedAt: T0 } },
      ],
    }
    const server = fakeServer([
      () => response([], { forcePlans: [copy] }),
      () => response([], { cursor: 11 }), // the acknowledgement round
    ])
    const report = await syncNow(db, server.transport)

    expect(report.receivedPlans).toEqual(['Algorithms (desk)'])
    expect(server.requests[1].forceAck).toEqual([`${planKey}@2026-11-30T08:00:00.000Z`])
    expect(server.requests[1].changes).toEqual([])
    const items = await db.all<{ name: string; is_completed: number }>('SELECT name, is_completed FROM learning_item WHERE plan_id = ? ORDER BY name', [planId])
    expect(items).toEqual([{ name: 'From desk', is_completed: 0 }, { name: 'Heap sort (desk)', is_completed: 1 }, { name: 'Sorting', is_completed: 0 }])
    expect(await db.first('SELECT 1 FROM learning_item WHERE id = ?', [extraId])).toBeNull()
    expect(await db.first('SELECT 1 FROM item_note WHERE item_id = ?', [topicId])).toBeNull() // the copy has no note
    expect((await db.first<{ name: string }>('SELECT name FROM learning_plan WHERE id = ?', [planId]))!.name).toBe('Algorithms (desk)')
    expect(await pendingCount(db)).toBe(0) // nothing of it is pushed back

    // the acknowledgement got lost and the computer sends the same copy again: not re-applied
    await db.run("UPDATE learning_item SET name = 'Edited after' WHERE id = ?", [topicId])
    const again = fakeServer([() => response([], { forcePlans: [copy] }), () => response([])])
    const second = await syncNow(db, again.transport)
    expect(second.receivedPlans).toEqual([])
    expect(again.requests[1].forceAck).toEqual([`${planKey}@2026-11-30T08:00:00.000Z`])
    expect((await db.first<{ name: string }>('SELECT name FROM learning_item WHERE id = ?', [topicId]))!.name).toBe('Edited after')
  })

  it('ignores a copy without its plan row instead of wiping the plan', async () => {
    const { db, planId, planKey } = await setup()
    const server = fakeServer([
      () => response([], { forcePlans: [{ planKey, planName: 'x', requestedAt: T0, changes: [] }] }),
      () => response([]),
    ])
    await pair(db, server.transport, 'pc:1', 't')
    const report = await syncNow(db, server.transport)
    expect(report.skipped).toEqual([{ entity: 'plan', key: planKey, reason: 'INVALID' }])
    expect((await db.first<{ n: number }>('SELECT COUNT(*) AS n FROM learning_item WHERE plan_id = ?', [planId]))!.n).toBe(3)
  })
})
