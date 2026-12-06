/**
 * Chapter list of an .m4b/.mp4 audiobook, read from the file's "chpl" box (the Nero/mp4v2 chapter format that
 * most audiobook tools write). expo-audio does not expose chapters, so the file is read directly: only the
 * box headers on the way to moov/udta/chpl and the chapter box itself, never the audio.
 * Files with chapters stored another way (QuickTime text tracks, MP3 ID3 CHAP frames) simply show none;
 * bookmarks cover those.
 */
export interface AudioChapter { startMs: number; title: string }

/** Reads `length` bytes at `offset` (fewer at the end of the file). */
export type RangeReader = (offset: number, length: number) => Promise<Uint8Array>

const MAX_CHAPTERS = 1000
const MAX_DEPTH_BOXES = 2000

const u32 = (b: Uint8Array, at: number) => new DataView(b.buffer, b.byteOffset, b.byteLength).getUint32(at)
const u64 = (b: Uint8Array, at: number) => { const v = new DataView(b.buffer, b.byteOffset, b.byteLength); return v.getUint32(at) * 2 ** 32 + v.getUint32(at + 4) }
const fourcc = (b: Uint8Array, at: number) => String.fromCharCode(b[at], b[at + 1], b[at + 2], b[at + 3])

interface Box { type: string; start: number; payload: number; end: number }

/** The boxes lying between `from` and `to`, found by reading headers only. */
async function childBoxes(read: RangeReader, from: number, to: number, want: string): Promise<Box | null> {
  let at = from
  for (let n = 0; at + 8 <= to && n < MAX_DEPTH_BOXES; n++) {
    const h = await read(at, 16)
    if (h.length < 8) return null
    let size = u32(h, 0)
    const type = fourcc(h, 4)
    let header = 8
    if (size === 1) { if (h.length < 16) return null; size = u64(h, 8); header = 16 } else if (size === 0) size = to - at
    if (size < header) return null // damaged
    const end = Math.min(at + size, to)
    if (type === want) return { type, start: at, payload: at + header, end }
    at += size
  }
  return null
}

export function parseChplPayload(b: Uint8Array): AudioChapter[] {
  if (b.length < 5) return []
  let at = 4 // version + flags
  if (b[0] !== 0) at += 4 // reserved
  const count = b[at++]
  const out: AudioChapter[] = []
  const dec = new TextDecoder('utf-8')
  for (let i = 0; i < count && out.length < MAX_CHAPTERS; i++) {
    if (at + 9 > b.length) break
    const startMs = Math.round(u64(b, at) / 10_000) // 100 ns units
    const len = b[at + 8]
    at += 9
    if (at + len > b.length) break
    out.push({ startMs, title: dec.decode(b.subarray(at, at + len)).trim() })
    at += len
  }
  return out.sort((x, y) => x.startMs - y.startMs).map((c, i) => ({ ...c, title: c.title || `Chapter ${i + 1}` }))
}

/** Chapters of an MP4-family file, or [] when it has none (or is not an MP4). Never throws. */
export async function readMp4Chapters(read: RangeReader, fileSize: number): Promise<AudioChapter[]> {
  try {
    const head = await read(0, 12)
    if (head.length < 12 || fourcc(head, 4) !== 'ftyp') return []
    const moov = await childBoxes(read, 0, fileSize, 'moov')
    if (!moov) return []
    const udta = await childBoxes(read, moov.payload, moov.end, 'udta')
    if (!udta) return []
    const chpl = await childBoxes(read, udta.payload, udta.end, 'chpl')
    if (!chpl || chpl.end - chpl.payload > 256 * 1024) return []
    return parseChplPayload(await read(chpl.payload, chpl.end - chpl.payload))
  } catch { return [] }
}

/** Index of the chapter playing at `positionMs` (-1 before the first). */
export function chapterIndexAt(chapters: AudioChapter[], positionMs: number): number {
  let idx = -1
  for (let i = 0; i < chapters.length; i++) { if (chapters[i].startMs <= positionMs + 250) idx = i; else break }
  return idx
}
