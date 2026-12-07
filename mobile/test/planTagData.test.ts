import { describe, expect, it } from 'vitest'
import { getPlan, listPlans } from '../src/data/plans'
import { createPlan, updatePlan } from '../src/data/structure'
import { applyServerChanges } from '../src/sync/apply'
import type { Change } from '../src/sync/protocol'
import { readSnapshot } from '../src/sync/snapshots'
import { migratedDb } from './nodeDb'

const KEY = '11111111-1111-4111-8111-111111111111'
const change = (data: Record<string, string | null>): Change => ({
  entity: 'plan', key: KEY, changedAt: '2026-01-01T00:00:00Z', deleted: false,
  data: { name: 'Synced', description: null, status: 'ACTIVE', targetDate: null, createdAt: '2026-01-01T00:00:00Z', updatedAt: '2026-01-01T00:00:00Z', ...data },
})
const tagOfKey = async (db: Awaited<ReturnType<typeof migratedDb>>) =>
  (await db.first<{ tag: string | null }>('SELECT tag FROM learning_plan WHERE external_id = ?', [KEY]))!.tag

describe('plan tag in the data layer', () => {
  it('defaults to null, and create/update/read round-trip it', async () => {
    const db = await migratedDb()
    const a = await createPlan(db, { name: 'Plain' })
    expect((await getPlan(db, a))!.tag).toBeNull()
    const b = await createPlan(db, { name: 'Tagged', tag: 'SCIENCE' })
    expect((await getPlan(db, b))!.tag).toBe('SCIENCE')
    const p = (await getPlan(db, b))!
    await updatePlan(db, b, { name: 'Tagged', status: 'ACTIVE', version: p.version, tag: 'FINANCE' })
    const after = (await getPlan(db, b))!
    expect(after.tag).toBe('FINANCE')
    expect(after.version).toBe(p.version + 1)
    await updatePlan(db, b, { name: 'Tagged', status: 'ACTIVE', version: after.version, tag: null })
    expect((await listPlans(db)).find((x) => x.id === b)!.tag).toBeNull()
  })
})

describe('plan tag in sync', () => {
  it('applies a tag from the payload', async () => {
    const db = await migratedDb()
    await applyServerChanges(db, [change({ tag: 'MATH' })], 1e9)
    expect(await tagOfKey(db)).toBe('MATH')
    await applyServerChanges(db, [change({ tag: 'language' })], 1e9)
    expect(await tagOfKey(db)).toBe('LANGUAGE')
    await applyServerChanges(db, [change({ tag: null })], 1e9)
    expect(await tagOfKey(db)).toBeNull()
  })
  it('turns an unknown value into null', async () => {
    const db = await migratedDb()
    await applyServerChanges(db, [change({ tag: 'MATH' })], 1e9)
    await applyServerChanges(db, [change({ tag: 'ASTROLOGY' })], 1e9)
    expect(await tagOfKey(db)).toBeNull()
  })
  it('keeps the local tag when the payload has no tag key', async () => {
    const db = await migratedDb()
    await applyServerChanges(db, [change({ tag: 'FINANCE' })], 1e9)
    await applyServerChanges(db, [change({ name: 'Renamed' })], 1e9)
    expect(await tagOfKey(db)).toBe('FINANCE')
  })
  it('includes the tag in the plan snapshot', async () => {
    const db = await migratedDb()
    await applyServerChanges(db, [change({ tag: 'HUMANITIES' })], 1e9)
    expect((await readSnapshot(db, 'plan', KEY))!.tag).toBe('HUMANITIES')
  })
})
