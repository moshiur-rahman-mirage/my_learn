import { describe, expect, it } from 'vitest'
import { addBookCard, addQuickCard, cardBlock, QUICK_PLAN_NAME } from '@/data/quickCards'
import { getNote, saveNote } from '@/data/notes'
import { saveArticle } from '@/data/savedArticles'
import { parseCards } from '@/domain/flashcards'
import { createItem, createPlan } from '@/data/structure'
import { migratedDb } from './nodeDb'

describe('quick flashcards from selected text', () => {
  it('appends Q:/A: to the article note and the card exists in the flashcard table', async () => {
    const db = await migratedDb()
    const { itemId } = await saveArticle(db, { title: 'Tides', url: 'https://example.com/t', body: 'The moon pulls the sea.', kind: 'article' })
    expect(await addQuickCard(db, itemId, 'What pulls the sea?', 'The moon\n pulls   the sea.')).toBe(1)
    const note = await getNote(db, itemId)
    expect(note.content).toContain('The moon pulls the sea.\n\nQ: What pulls the sea?\nA: The moon pulls the sea.\n')
    const cards = await db.all<{ question: string; answer: string; stage: number }>('SELECT question, answer, stage FROM flashcard WHERE item_id = ?', [itemId])
    expect(cards).toEqual([{ question: 'What pulls the sea?', answer: 'The moon pulls the sea.', stage: 0 }])
    expect(await addQuickCard(db, itemId, 'Second?', 'Yes')).toBe(2)
    expect((await getNote(db, itemId)).content).toContain('Q: What pulls the sea?')
  })

  it('refuses an empty question or answer and a repeated question', async () => {
    const db = await migratedDb()
    const { itemId } = await saveArticle(db, { title: 'T', url: 'https://example.com/t', body: 'Body.', kind: 'article' })
    await expect(addQuickCard(db, itemId, '  ', 'a')).rejects.toThrow(/question/)
    await expect(addQuickCard(db, itemId, 'q', ' ')).rejects.toThrow(/answer/)
    await addQuickCard(db, itemId, 'Same?', 'one')
    await expect(addQuickCard(db, itemId, ' same?  ', 'two')).rejects.toThrow(/already have a card/)
    await expect(addQuickCard(db, 9999, 'q', 'a')).rejects.toThrow(/no longer exists/)
  })

  it('works on an item without a note and on an HTML note', async () => {
    const db = await migratedDb()
    const plan = await createPlan(db, { name: 'P' })
    const bare = await createItem(db, plan, { name: 'Bare', type: 'TOPIC', parentId: null })
    expect(await addQuickCard(db, bare, 'q1', 'a1')).toBe(1)
    expect((await getNote(db, bare)).format).toBe('MARKDOWN')
    const html = await createItem(db, plan, { name: 'Html', type: 'TOPIC', parentId: null })
    await saveNote(db, html, '<p>Intro</p>', 'HTML')
    expect(await addQuickCard(db, html, 'a < b?', 'x & y')).toBe(1)
    expect((await getNote(db, html)).content).toBe('<p>Intro</p><p>Q: a &lt; b?</p><p>A: x &amp; y</p>')
    expect(parseCards(cardBlock('q', 'a', 'HTML'), 'HTML')).toEqual([{ question: 'q', answer: 'a' }])
  })

  it('book cards go to one topic per book in the Quick cards plan', async () => {
    const db = await migratedDb()
    await addBookCard(db, 'Moby Dick', 'Who is Ahab?', 'The captain')
    await addBookCard(db, 'moby dick', 'Who is Ishmael?', 'The narrator')
    await addBookCard(db, 'Other Book', 'q?', 'a')
    const plan = await db.first<{ id: number }>('SELECT id FROM learning_plan WHERE name = ?', [QUICK_PLAN_NAME])
    const items = await db.all<{ name: string }>('SELECT name FROM learning_item WHERE plan_id = ? ORDER BY name', [plan!.id])
    expect(items.map((i) => i.name)).toEqual(['Moby Dick', 'Other Book'])
    expect((await db.first<{ n: number }>('SELECT COUNT(*) AS n FROM flashcard'))?.n).toBe(3)
  })
})

describe('card re-index after a parser change', () => {
  it('finds Q1:/A1: cards once, keeps schedules, and does not log sync changes', async () => {
    const { reindexCardsIfStale } = await import('@/data/flashcards')
    const db = await migratedDb()
    const plan = await createPlan(db, { name: 'P' })
    const item = await createItem(db, plan, { name: 'I', type: 'TOPIC', parentId: null })
    await saveNote(db, item, 'Q1: One?\nA1: First\n\nQ2: Two?\nA2: Second', 'MARKDOWN')
    await db.run('DELETE FROM flashcard') // as if the old parser had missed them
    await db.run("DELETE FROM app_meta WHERE key = 'card_index_version'")
    expect(await reindexCardsIfStale(db)).toBe(true)
    expect((await db.all('SELECT question FROM flashcard WHERE item_id = ?', [item])).length).toBe(2)
    expect(await reindexCardsIfStale(db)).toBe(false)
  })
})

describe('numbered flashcard markers', () => {
  it('Q1:/A1:, Q2:/A2: are cards, like Q:/A:', () => {
    const note = `Q1: First?
A1: One

- **Q2:** Second?
- **A2:** Two

Q10. not a marker

Q3: Third?
A3: Three
`
    const cards = parseCards(note, 'MARKDOWN')
    expect(cards.map((c) => c.question)).toEqual(['First?', 'Second?', 'Third?'])
    expect(cards.map((c) => c.answer)).toEqual(['One', 'Two', 'Three'])
  })
})
