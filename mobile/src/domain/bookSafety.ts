/** Pure checks for the e-book import and the WebView bridge (kept free of React Native so they are testable). */
import { normalizeAudioFields } from './audio'

/** Largest file the library accepts (the reader holds the whole file in memory while opening it). */
export const MAX_BOOK_BYTES = 300 * 1024 * 1024
/** Audiobooks are streamed from the file (never loaded into memory), so they may be much larger. */
export const MAX_AUDIO_BYTES = 2 * 1024 * 1024 * 1024
export const maxBytesFor = (format: string) => (format === 'audio' ? MAX_AUDIO_BYTES : MAX_BOOK_BYTES)
/** Largest piece of a book the WebView may ask for in one request. */
export const MAX_CHUNK_BYTES = 1024 * 1024
/** Largest cover image we store (a data URL's base64 text). */
export const MAX_COVER_B64 = 2 * 1024 * 1024

/** Validates a {offset, length} request from the WebView against the file size; clamps the length. Null = reject. */
export function clampChunk(offset: unknown, length: unknown, size: number): { offset: number; length: number } | null {
  if (typeof offset !== 'number' || typeof length !== 'number') return null
  if (!Number.isInteger(offset) || !Number.isInteger(length)) return null
  if (!Number.isInteger(size) || size < 0 || offset < 0 || length <= 0 || offset >= size) return null
  return { offset, length: Math.min(length, MAX_CHUNK_BYTES, size - offset) }
}

/** A file name safe to show and store: no path parts or control characters, bounded length. */
export function sanitizeFileName(name: unknown): string {
  const base = String(name ?? '').split(/[/\\]/).pop() ?? ''
  const clean = base.replace(/[\u0000-\u001f\u007f<>:"|?*]/g, '').trim()
  if (!clean || /^\.+$/.test(clean)) return 'book'
  if (clean.length <= 120) return clean
  const ext = /\.[a-z0-9]{1,8}$/i.exec(clean)?.[0] ?? ''
  return clean.slice(0, 120 - ext.length) + ext
}

/** The base64 of a data:image/(jpeg|png|webp);base64 URL, or null if it is anything else or too big. */
export function coverBase64(dataUrl: unknown): string | null {
  if (typeof dataUrl !== 'string' || dataUrl.length > MAX_COVER_B64 + 40) return null
  const m = /^data:image\/(?:jpeg|png|webp);base64,([A-Za-z0-9+/]+={0,2})$/.exec(dataUrl)
  return m && m[1].length <= MAX_COVER_B64 ? m[1] : null
}

const FORMATS = new Set(['epub', 'mobi', 'pdf', 'fb2', 'cbz', 'audio'])

/** Reads library.json text tolerantly: bad JSON or bad entries are dropped, fields are coerced. */
export function parseLibrary<T extends { id: string }>(text: string): T[] {
  let raw: unknown
  try {
    raw = JSON.parse(text)
  } catch {
    return []
  }
  const list = (raw as { books?: unknown } | null)?.books
  if (!Array.isArray(list)) return []
  const seen = new Set<string>()
  const out: T[] = []
  const num = (v: unknown, d = 0) => (typeof v === 'number' && Number.isFinite(v) ? v : d)
  const str = (v: unknown) => (typeof v === 'string' ? v : '')
  for (const b of list) {
    if (!b || typeof b !== 'object') continue
    const r = b as Record<string, unknown>
    const id = str(r.id)
    if (!/^[a-z0-9]{1,40}$/i.test(id) || seen.has(id) || !FORMATS.has(str(r.format))) continue
    seen.add(id)
    out.push({
      ...r, id, title: str(r.title), author: str(r.author), format: r.format, fileName: sanitizeFileName(r.fileName),
      size: Math.max(0, num(r.size)), addedAt: num(r.addedAt), openedAt: num(r.openedAt),
      fraction: Math.min(1, Math.max(0, num(r.fraction))), cfi: typeof r.cfi === 'string' ? r.cfi : null, hasCover: r.hasCover === true,
      ...(r.format === 'audio' ? normalizeAudioFields(r) : {}),
      ...(typeof r.finishedAt === 'number' && Number.isFinite(r.finishedAt) && r.finishedAt > 0 ? { finishedAt: r.finishedAt } : { finishedAt: undefined }),
    } as unknown as T)
  }
  return out
}
