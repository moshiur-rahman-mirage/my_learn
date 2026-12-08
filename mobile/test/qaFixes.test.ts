import { describe, expect, it } from 'vitest'
import { countDueCards, retireCard } from '../src/data/flashcards'
import { listPlans, overallProgress } from '../src/data/plans'
import { createFolder, renameFolder } from '../src/data/savedArticles'
import { estimateReadingTime } from '../src/domain/shortRead'
import { parse } from '../src/state/prefs'
import { isRealDay } from '../src/sync/apply'
import { insertItem, insertPlan, T0 } from './fixtures'
import { migratedDb } from './nodeDb'

describe('QA fixes', () => {
  it('counts Bengali and Hindi words with their vowel signs as one word', () => {
    expect(estimateReadingTime('আমি বাংলায় গান গাই', 'MARKDOWN').wordCount).toBe(4)
    expect(estimateReadingTime('मैं हिंदी में गाना गाता', 'MARKDOWN').wordCount).toBe(5)
    expect(estimateReadingTime("don't stop", 'MARKDOWN').wordCount).toBe(2)
  })

  it('finds plans ignoring case in every alphabet', async () => {
    const db = await migratedDb()
    await insertPlan(db, 'Физика')
    await insertPlan(db, 'Économie')
    expect((await listPlans(db, { search: 'физ' })).map((p) => p.name)).toEqual(['Физика'])
    expect((await listPlans(db, { search: 'éco' })).map((p) => p.name)).toEqual(['Économie'])
  })

  it('leaves the hidden saved-articles plan out of overall progress', async () => {
    const db = await migratedDb()
    const p = await insertPlan(db, 'Visible')
    await insertItem(db, p, 'T', 'TOPIC')
    const saved = await insertPlan(db, 'Saved articles')
    await insertItem(db, saved, 'A1', 'TOPIC')
    await insertItem(db, saved, 'A2', 'TOPIC')
    expect((await overallProgress(db)).total).toBe(1)
  })

  it('does not count retired cards as due', async () => {
    const db = await migratedDb()
    const p = await insertPlan(db, 'P')
    const t = await insertItem(db, p, 'T', 'TOPIC')
    await db.run(`INSERT INTO flashcard (item_id, card_key, question, answer, position, stage, due_on, last_reviewed_at, created_at)
                  VALUES (?, 'k', 'Q', 'A', 0, 1, '2020-01-01', ?, ?)`, [t, T0, T0])
    expect(await countDueCards(db, '2026-12-07')).toBe(1)
    const card = (await db.first<{ id: number }>('SELECT id FROM flashcard'))!
    await retireCard(db, card.id)
    expect(await countDueCards(db, '2026-12-07')).toBe(0)
  })

  it('refuses to rename a folder to another folder’s name in other letter case', async () => {
    const db = await migratedDb()
    await createFolder(db, 'Tech')
    const other = await createFolder(db, 'News')
    await expect(renameFolder(db, other, 'tech')).rejects.toThrow(/already a folder/)
    await renameFolder(db, other, 'news') // its own name, other case: fine
  })

  it('keeps a read-aloud voice whose id has a #', () => {
    expect(parse('speechVoice', 'en-us-x-sfg#male_1-local')).toBe('en-us-x-sfg#male_1-local')
  })

  it('refuses calendar days that do not exist', () => {
    expect(isRealDay('2026-02-28')).toBe(true)
    expect(isRealDay('2028-02-29')).toBe(true)
    expect(isRealDay('2026-02-31')).toBe(false)
    expect(isRealDay('2026-13-01')).toBe(false)
  })
})

describe('links into the local network are not fetched without a tap (S-1, 2026-12-08)', async () => {
  const { isPrivateHost } = await import('@/article/url')
  it('flags LAN, loopback and link-local hosts', () => {
    for (const u of ['http://192.168.1.1/admin', 'http://10.0.0.5', 'http://172.20.1.1', 'http://127.0.0.1:8080', 'http://localhost/x', 'http://router.local', 'http://[::1]/', 'http://[fe80::1]/', 'http://169.254.169.254/', 'http://nas/'])
      expect(isPrivateHost(u), u).toBe(true)
  })
  it('leaves public sites alone', () => {
    for (const u of ['https://example.com/a', 'https://8.8.8.8/', 'https://172.32.0.1/', 'https://en.wikipedia.org/wiki/X'])
      expect(isPrivateHost(u), u).toBe(false)
  })
})
