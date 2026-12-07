import { Directory, File, Paths } from 'expo-file-system'
import { create } from 'zustand'
import { base64ToBytes } from '@/domain/base64'
import { coverBase64, maxBytesFor, parseLibrary, sanitizeFileName } from '@/domain/bookSafety'
import { BOOK_EXTENSIONS, extensionOf, formatOf, type BookFormat } from '@/domain/bookFormat'
import { cleanAudioTitle, type AudioBookmark } from '@/domain/audio'
import { cleanBookmarks, cleanHighlights, type Bookmark, type Highlight } from '@/domain/bookMarks'

/**
 * The Books library: e-book files (EPUB, MOBI/AZW3, PDF, FB2, CBZ) kept in the app's document
 * folder, with a small JSON index. Phone-only: books are not part of the plan database or sync,
 * so the database schema and the desktop stay untouched.
 *
 *   <documents>/books/library.json          the index
 *   <documents>/books/<id>/book.<ext>       the file
 *   <documents>/books/<id>/cover.jpg        the cover, once the reader has extracted it
 */
export type { BookFormat }

export interface Book {
  id: string
  title: string
  author: string
  format: BookFormat
  /** the original file name, shown while the title is unknown */
  fileName: string
  size: number
  addedAt: number
  /** last opened (0 = never) */
  openedAt: number
  /** reading position: 0..1, and the exact place (an EPUB CFI) to reopen at */
  fraction: number
  cfi: string | null
  hasCover: boolean
  /** when it was marked finished (unset = not finished) */
  finishedAt?: number
  /** saved places; [] for books saved before bookmarks existed */
  bookmarks: Bookmark[]
  /** text highlights (EPUB, MOBI, FB2) */
  highlights: Highlight[]
  /** audiobooks only (format 'audio'); absent on e-books */
  durationMs?: number
  /** where listening stopped, in ms */
  positionMs?: number
  /** this book's playback speed (0 = none chosen) */
  speed?: number
  audioMarks?: AudioBookmark[]
  lastListenedAt?: number
}

export { BOOK_EXTENSIONS, formatOf }

const root = () => new Directory(Paths.document, 'books')
const indexFile = () => new File(Paths.document, 'books', 'library.json')
export const bookDir = (id: string) => new Directory(Paths.document, 'books', id)
export const bookFile = (b: Book) => new File(Paths.document, 'books', b.id, `book.${b.format === 'audio' ? extensionOf(b.fileName) ?? 'm4a' : b.format}`)
export const coverFile = (b: Book) => new File(Paths.document, 'books', b.id, 'cover.jpg')

interface LibraryState {
  books: Book[]
  loaded: boolean
}
export const useLibrary = create<LibraryState>(() => ({ books: [], loaded: false }))

let writing: Promise<void> = Promise.resolve()

/**
 * Makes `books` the library at once (in memory, so the next change builds on it), then writes the
 * index. Writes run one after another and each writes the latest list: two quick changes (a
 * bookmark, then the reading position) can no longer overwrite each other.
 */
function persist(books: Book[]): Promise<void> {
  useLibrary.setState({ books, loaded: true })
  const next = writing.catch(() => undefined).then(async () => {
    root().create({ intermediates: true, idempotent: true })
    const f = indexFile()
    if (!f.exists) f.create({ intermediates: true })
    await f.write(JSON.stringify({ version: 1, books: useLibrary.getState().books }))
  })
  writing = next
  return next
}

/** Reads the index from disk (also drops entries whose file has gone). */
export async function loadLibrary(): Promise<Book[]> {
  let books: Book[] = []
  try {
    const f = indexFile()
    if (f.exists) books = parseLibrary<Book>(await f.text())
  } catch {
    books = []
  }
  books = books.filter((b) => bookFile(b).exists)
    .map((b) => ({ ...b, bookmarks: cleanBookmarks(b.bookmarks), highlights: cleanHighlights(b.highlights) }))
  useLibrary.setState({ books, loaded: true })
  return books
}

const newId = () => `${Date.now().toString(36)}${Math.random().toString(36).slice(2, 7)}`

/** Copies a picked file into the library. Throws a readable error for unsupported types. */
export async function addBook(uri: string, fileName: string): Promise<Book> {
  fileName = sanitizeFileName(fileName)
  const format = formatOf(fileName)
  if (!format) throw new Error(`“${fileName}” is not a supported book. Use EPUB, MOBI, AZW3, PDF, FB2, CBZ or an audio file (M4B, M4A, MP3, AAC, OGG, OPUS, FLAC, WAV).`)
  if (!useLibrary.getState().loaded) await loadLibrary()
  const src = new File(uri)
  const limit = maxBytesFor(format)
  if ((src.size ?? 0) > limit) throw new Error(`“${fileName}” is too large (limit ${limit >= 1073741824 ? `${limit / 1073741824} GB` : `${Math.round(limit / 1048576)} MB`}).`)
  if ((src.size ?? 1) === 0) throw new Error(`“${fileName}” is empty.`)
  const book: Book = {
    id: newId(), title: format === 'audio' ? cleanAudioTitle(fileName) : fileName.replace(/\.[^.]+$/, ''), author: '', format, fileName, size: src.size ?? 0,
    addedAt: Date.now(), openedAt: 0, fraction: 0, cfi: null, hasCover: false, bookmarks: [], highlights: [],
    ...(format === 'audio' ? { durationMs: 0, positionMs: 0, speed: 0, audioMarks: [], lastListenedAt: 0 } : {}),
  }
  bookDir(book.id).create({ intermediates: true, idempotent: true })
  await src.copy(bookFile(book))
  await persist([book, ...useLibrary.getState().books])
  return book
}

/** Changes one book's record (title/author/cover from the reader, progress, last opened). */
export async function updateBook(id: string, patch: Partial<Omit<Book, 'id'>>): Promise<void> {
  const books = useLibrary.getState().books
  if (!books.some((b) => b.id === id)) return
  await persist(books.map((b) => (b.id === id ? { ...b, ...patch } : b)))
}

/** Marks a book finished (fraction 1) or unread again (fraction 0, position cleared). */
export async function setFinished(id: string, finished: boolean): Promise<void> {
  const audio = bookById(id)?.format === 'audio'
  await updateBook(id, finished
    ? { fraction: 1, finishedAt: Date.now(), ...(audio ? { positionMs: 0 } : {}) }
    : { fraction: 0, cfi: null, finishedAt: undefined, ...(audio ? { positionMs: 0 } : {}) })
}

export async function removeBook(id: string): Promise<void> {
  const dir = bookDir(id)
  if (dir.exists) dir.delete()
  await persist(useLibrary.getState().books.filter((b) => b.id !== id))
}

/** Saves the cover the reader extracted (a data:image/jpeg;base64,… URL). */
export async function saveCover(id: string, dataUrl: string): Promise<void> {
  const book = useLibrary.getState().books.find((b) => b.id === id)
  const b64 = coverBase64(dataUrl)
  if (!book || !b64) return
  const f = coverFile(book)
  if (f.exists) f.delete()
  f.create()
  await f.write(base64ToBytes(b64))
  await updateBook(id, { hasCover: true })
}

export function bookById(id: string): Book | undefined {
  return useLibrary.getState().books.find((b) => b.id === id)
}
