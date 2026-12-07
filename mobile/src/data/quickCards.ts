import type { Db } from '@/db/types'
import { cardsOf, MAX_ANSWER, MAX_CARDS, MAX_QUESTION } from '@/domain/flashcards'
import { MAX_NOTE_LENGTH } from '@/domain/importParser'
import { RuleError } from './items'
import { getNote, saveNote } from './notes'
import { createItem, createPlan } from './structure'

/**
 * Quick-add flashcards from selected text. A card is two lines of the item's own note ("Q: …" and
 * "A: …"), exactly as if you had typed them, so the existing note-to-flashcard sync, the desktop and
 * the review screen all pick it up with no new storage.
 */
export const QUICK_PLAN_NAME = 'Quick cards'

const oneLine = (s: string) => s.replace(/\s+/g, ' ').trim()
const escapeHtml = (s: string) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')

/** The text appended to a note for one card (Markdown or HTML note). */
export function cardBlock(question: string, answer: string, format: 'MARKDOWN' | 'HTML'): string {
  return format === 'HTML'
    ? `<p>Q: ${escapeHtml(question)}</p><p>A: ${escapeHtml(answer)}</p>`
    : `\n\nQ: ${question}\nA: ${answer}\n`
}

/** Adds a flashcard to an item's note. Returns how many cards the note has now. */
export async function addQuickCard(db: Db, itemId: number, rawQuestion: string, rawAnswer: string): Promise<number> {
  const question = oneLine(rawQuestion).slice(0, MAX_QUESTION)
  const answer = oneLine(rawAnswer).slice(0, MAX_ANSWER)
  if (!question) throw new RuleError('Type the question for the card')
  if (!answer) throw new RuleError('The answer is empty')
  return db.transaction(async () => {
    if (!(await db.first('SELECT 1 FROM learning_item WHERE id = ?', [itemId]))) throw new RuleError('That note no longer exists')
    const note = await getNote(db, itemId)
    const format = note.format ?? 'MARKDOWN'
    const old = note.content ?? ''
    const before = (await cardsOf(old, format)).length
    if (before >= MAX_CARDS) throw new RuleError(`A note can hold up to ${MAX_CARDS} cards`)
    // a note that ends inside an unclosed ``` code block would swallow the card: close the block first
    const fences = format === 'MARKDOWN' ? (old.match(/^\s*(```|~~~)/gm) ?? []).length : 0
    const next = old + (fences % 2 === 1 ? '\n```' : '') + cardBlock(question, answer, format)
    if (next.length > MAX_NOTE_LENGTH) throw new RuleError('This note is too long to add another card')
    const after = (await cardsOf(next, format)).length
    if (after <= before) throw new RuleError('You already have a card with that question')
    await saveNote(db, itemId, next, format)
    return after
  })
}

/** The topic that holds quick cards made from a book (plan "Quick cards", one topic per book title). */
export async function ensureBookCardItem(db: Db, bookTitle: string): Promise<number> {
  const name = oneLine(bookTitle).slice(0, 200) || 'Book'
  return db.transaction(async () => {
    let plan = await db.first<{ id: number }>('SELECT id FROM learning_plan WHERE name = ? COLLATE NOCASE', [QUICK_PLAN_NAME])
    if (!plan) plan = { id: await createPlan(db, { name: QUICK_PLAN_NAME, description: 'Flashcards made from selected text in books and articles.' }) }
    const item = await db.first<{ id: number }>(
      "SELECT id FROM learning_item WHERE plan_id = ? AND parent_id IS NULL AND item_type = 'TOPIC' AND name = ? COLLATE NOCASE", [plan.id, name])
    return item ? item.id : createItem(db, plan.id, { name, type: 'TOPIC', parentId: null })
  })
}

/** Adds a flashcard made from a book's selected text. */
export async function addBookCard(db: Db, bookTitle: string, question: string, answer: string): Promise<number> {
  const itemId = await ensureBookCardItem(db, bookTitle)
  return addQuickCard(db, itemId, question, answer)
}
