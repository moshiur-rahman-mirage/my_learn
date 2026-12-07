import { describe, expect, it } from 'vitest'
import { applyServerChanges } from '../src/sync/apply'
import type { Change } from '../src/sync/protocol'
import { insertPlan, T0 } from './fixtures'
import { migratedDb } from './nodeDb'

const plan = (key: string, name: string): Change => ({
  entity: 'plan', key, changedAt: T0, deleted: false, data: { name, status: 'ACTIVE', description: null, targetDate: null },
})

describe('plans renamed on the computer', () => {
  it('a new plan with an old name does not take over the renamed plan', async () => {
    const db = await migratedDb()
    const id = await insertPlan(db, 'Java')
    const oldKey = (await db.first<{ external_id: string }>('SELECT external_id FROM learning_plan WHERE id = ?', [id]))!.external_id
    const newKey = '11111111-1111-4111-8111-111111111111'
    // the desktop renamed Java -> Kotlin and created a new Java (new first in the batch, on purpose)
    await applyServerChanges(db, [plan(newKey, 'Java'), plan(oldKey, 'Kotlin')], Number.MAX_SAFE_INTEGER) // local rows already sent
    const rows = await db.all<{ external_id: string; name: string }>('SELECT external_id, name FROM learning_plan ORDER BY name')
    expect(rows).toEqual([{ external_id: newKey, name: 'Java' }, { external_id: oldKey, name: 'Kotlin' }])
  })

  it('still adopts a same-named plan the computer knows under another key (restores)', async () => {
    const db = await migratedDb()
    await insertPlan(db, 'System Design')
    const serverKey = '22222222-2222-4222-8222-222222222222'
    await applyServerChanges(db, [plan(serverKey, 'System Design')], 0)
    expect(await db.all('SELECT external_id FROM learning_plan')).toEqual([{ external_id: serverKey }])
  })
})
