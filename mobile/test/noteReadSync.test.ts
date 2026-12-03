import { describe, expect, it } from 'vitest'
import { saveNote } from '../src/data/notes'
import { markShortRead } from '../src/data/shortRead'
import { createItem, createPlan } from '../src/data/structure'
import { applyServerChanges } from '../src/sync/apply'
import { readSnapshot } from '../src/sync/snapshots'
import { migratedDb } from './nodeDb'

/** Notes read to the end sync as 'noteRead' (<itemKey>|<day>), so they count on the computer too. */
describe('noteRead sync', () => {
  async function setup() {
    const db = await migratedDb()
    const plan = await createPlan(db, { name: 'P' })
    const item = await createItem(db, plan, { name: 'A', type: 'TOPIC', parentId: null })
    await saveNote(db, item, 'words to read')
    const { external_id: itemKey } = (await db.first<{ external_id: string }>('SELECT external_id FROM learning_item WHERE id = ?', [item]))!
    return { db, item, itemKey }
  }

  it('a read on the phone becomes a local change line with a snapshot', async () => {
    const { db, item, itemKey } = await setup()
    await markShortRead(db, item, new Date(2026, 11, 3, 9))
    const line = await db.first<{ key: string; origin: string | null }>("SELECT key, origin FROM sync_change WHERE entity = 'noteRead'")
    expect(line).toEqual({ key: `${itemKey}|2026-12-03`, origin: null })
    expect(await readSnapshot(db, 'noteRead', line!.key)).toMatchObject({ itemKey, readOn: '2026-12-03' })
  })

  it('applies reads from the computer and refuses a bad day', async () => {
    const { db, item, itemKey } = await setup()
    const out = await applyServerChanges(db, [
      { entity: 'noteRead', key: `${itemKey}|2026-12-01`, changedAt: '2026-12-01T08:00:00.000Z', deleted: false, data: { itemKey, readOn: '2026-12-01', readAt: '2026-12-01T08:00:00.000Z' } },
      { entity: 'noteRead', key: `${itemKey}|someday`, changedAt: '2026-12-01T08:00:00.000Z', deleted: false, data: { itemKey } },
    ], 0)
    expect(out.applied).toBe(1)
    expect(out.skipped).toEqual([{ entity: 'noteRead', key: `${itemKey}|someday`, reason: 'INVALID' }])
    expect(await db.all('SELECT read_on, read_at FROM note_read WHERE item_id = ?', [item]))
      .toEqual([{ read_on: '2026-12-01', read_at: '2026-12-01T08:00:00.000Z' }])
  })
})
