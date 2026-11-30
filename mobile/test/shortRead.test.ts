import { describe, expect, it } from 'vitest'
import { isShortReadPlanIncluded, isShortReadRead, markShortRead, pickShortReads, sampleShortReads, setShortReadPlanIncluded, unreadAmong } from '../src/data/shortRead'
import { rememberReading } from '../src/data/reading'
import { saveNote } from '../src/data/notes'
import { createItem, createPlan } from '../src/data/structure'
import { estimateReadingTime } from '../src/domain/shortRead'
import { migratedDb } from './nodeDb'

const words = (count: number) => Array(count).fill('word').join(' ')
describe('short read estimates', () => {
  it('uses 180 WPM and weights code, tables, and images', () => {
    expect(estimateReadingTime(words(180), 'MARKDOWN')).toEqual({ wordCount: 180, minutes: 1 })
    expect(estimateReadingTime(`\`\`\`java\n${words(120)}\n\`\`\``, 'MARKDOWN')).toEqual({ wordCount: 120, minutes: 1 })
    expect(estimateReadingTime(`<p>${words(100)}</p><pre>${words(60)}</pre><table><tr><td>${words(20)}</td></tr></table>`, 'HTML'))
      .toEqual({ wordCount: 180, minutes: 2 })
    expect(estimateReadingTime(`<p>${words(150)}</p><img src="diagram.png">`, 'HTML').minutes).toBe(2)
  })
})

describe('unread short reads', () => {
  it('loads active unread leaf-topic notes, marks them read on request, and resets read state on edits', async () => {
    const db = await migratedDb()
    const plan = await createPlan(db, { name: 'Java' })
    const module = await createItem(db, plan, { name: 'Collections', type: 'MODULE', parentId: null })
    const topic = await createItem(db, plan, { name: 'HashMap', type: 'TOPIC', parentId: module })
    const noNote = await createItem(db, plan, { name: 'No note', type: 'TOPIC', parentId: module })
    await saveNote(db, topic, words(360))
    await saveNote(db, noNote, '')

    expect(await isShortReadPlanIncluded(db, plan)).toBe(true)
    await setShortReadPlanIncluded(db, plan, false)
    expect(await pickShortReads(db, 3)).toEqual([])
    await setShortReadPlanIncluded(db, plan, true)

    const archived = await createPlan(db, { name: 'Archived' })
    await db.run("UPDATE learning_plan SET status = 'ARCHIVED' WHERE id = ?", [archived])
    const archivedTopic = await createItem(db, archived, { name: 'Old note', type: 'TOPIC', parentId: null })
    await saveNote(db, archivedTopic, 'archived note')

    expect(await pickShortReads(db, 3)).toEqual([{
      itemId: topic, name: 'HashMap', planName: 'Java', parentName: 'Collections', wordCount: 360, minutes: 2,
      excerpt: expect.stringMatching(/^word word/),
    }])
    await rememberReading(db, topic)
    expect(await isShortReadRead(db, topic)).toBe(false)
    expect(await pickShortReads(db, 3)).toHaveLength(1)
    await markShortRead(db, topic)
    expect(await isShortReadRead(db, topic)).toBe(true)
    expect(await pickShortReads(db, 3)).toEqual([])
    await db.run("UPDATE item_note SET content = 'updated note', updated_at = '2026-11-26T00:00:00.000Z' WHERE item_id = ?", [topic])
    expect((await pickShortReads(db, 3)).map((item) => item.itemId)).toEqual([topic])
  })

  it('picks up to the requested number at random, avoiding the replaced picks when it can', async () => {
    const db = await migratedDb()
    const plan = await createPlan(db, { name: 'Many' })
    const ids: number[] = []
    for (let i = 0; i < 5; i++) {
      const id = await createItem(db, plan, { name: `Topic ${i}`, type: 'TOPIC', parentId: null })
      await saveNote(db, id, words(200 * (i + 1)))
      ids.push(id)
    }
    const first = await pickShortReads(db, 3)
    expect(first).toHaveLength(3)
    expect(new Set(first.map((p) => p.itemId)).size).toBe(3)
    const next = await pickShortReads(db, 3, first.map((p) => p.itemId))
    expect(next).toHaveLength(3)
    // only 2 others exist, so one of the old picks fills the third place
    expect(next.filter((p) => !first.some((f) => f.itemId === p.itemId))).toHaveLength(2)

    await markShortRead(db, ids[0])
    expect(await unreadAmong(db, ids)).toEqual(new Set(ids.slice(1)))
    expect((await sampleShortReads(db, 10, 3)).every((p) => p.minutes <= 3)).toBe(true)
  })

  it('picks leaf topics of any length, never modules or topics with sub-items', async () => {
    const db = await migratedDb()
    const plan = await createPlan(db, { name: 'Mixed' })
    const module = await createItem(db, plan, { name: 'Overview', type: 'MODULE', parentId: null })
    const parent = await createItem(db, plan, { name: 'Parent topic', type: 'TOPIC', parentId: module })
    const leaf = await createItem(db, plan, { name: 'Leaf', type: 'TOPIC', parentId: parent })
    await saveNote(db, module, words(200))
    await saveNote(db, parent, words(200))
    await saveNote(db, leaf, words(5400)) // a 30-minute read
    const picked = await pickShortReads(db, 3)
    expect(picked.map((p) => p.itemId)).toEqual([leaf])
    expect(picked[0].minutes).toBe(30)
  })
})
