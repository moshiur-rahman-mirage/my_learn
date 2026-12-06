/**
 * The Tomo snapshot file: one streamed container holding the database and every book, audiobook,
 * cover and reading file. It is deliberately a plain format of its own (not a zip) so a multi-gigabyte
 * library can be written and read in small chunks without ever being held in memory.
 *
 *   "TOMOSNAP1\n"                                  magic
 *   repeat: u32 pathLength, path (UTF-8), f64 size, size bytes
 *   u32 0                                          end marker (a missing marker = a cut-off file)
 */

export const SNAPSHOT_MAGIC = 'TOMOSNAP1\n'
export const SNAPSHOT_DB = 'db.sqlite'
export const SNAPSHOT_MANIFEST = 'manifest.json'
export const SNAPSHOT_BOOKS = 'books/'
const CHUNK = 1024 * 1024
const MAX_PATH_BYTES = 1024

/** Where bytes come from (a file handle, or memory in tests). Returns fewer than asked only at the end. */
export interface ByteSource { read(max: number): Promise<Uint8Array> }
export interface ByteSink { write(bytes: Uint8Array): Promise<void> }

export interface SnapshotEntry { path: string; size: number; source: ByteSource }

const enc = new TextEncoder()
const dec = new TextDecoder('utf-8', { fatal: true })

export class SnapshotError extends Error {}

/** Only the database and files under books/ may be restored; no traversal, no odd characters. */
export function isSafeEntryPath(p: string): boolean {
  if (p === SNAPSHOT_DB || p === SNAPSHOT_MANIFEST) return true
  if (!p.startsWith(SNAPSHOT_BOOKS) || p.length === SNAPSHOT_BOOKS.length) return false
  if (p.includes('\\') || p.includes('\0') || p.endsWith('/')) return false
  return p.split('/').every((seg) => seg !== '' && seg !== '.' && seg !== '..')
}

async function readExact(src: ByteSource, n: number): Promise<Uint8Array> {
  const out = new Uint8Array(n)
  let got = 0
  while (got < n) {
    const part = await src.read(n - got)
    if (part.length === 0) throw new SnapshotError('The backup file is cut off (incomplete).')
    out.set(part, got)
    got += part.length
  }
  return out
}

export async function writeSnapshot(sink: ByteSink, entries: AsyncIterable<SnapshotEntry> | Iterable<SnapshotEntry>, onEntry?: (path: string, size: number) => void): Promise<number> {
  let total = 0
  const put = async (b: Uint8Array) => { await sink.write(b); total += b.length }
  await put(enc.encode(SNAPSHOT_MAGIC))
  for await (const e of entries) {
    const name = enc.encode(e.path)
    if (name.length === 0 || name.length > MAX_PATH_BYTES) throw new SnapshotError(`Cannot back up "${e.path}" (name too long)`)
    const head = new Uint8Array(4 + name.length + 8)
    const v = new DataView(head.buffer)
    v.setUint32(0, name.length)
    head.set(name, 4)
    v.setFloat64(4 + name.length, e.size)
    await put(head)
    let left = e.size
    while (left > 0) {
      const part = await e.source.read(Math.min(CHUNK, left))
      if (part.length === 0) throw new SnapshotError(`"${e.path}" changed while it was being backed up. Try again.`)
      await put(part)
      left -= part.length
    }
    onEntry?.(e.path, e.size)
  }
  await put(new Uint8Array(4))
  return total
}

/** A source limited to one entry's bytes. */
function limited(src: ByteSource, size: number): ByteSource & { left(): number } {
  let left = size
  return {
    left: () => left,
    async read(max) {
      if (left <= 0) return new Uint8Array(0)
      const part = await src.read(Math.min(max, left, CHUNK))
      if (part.length === 0) throw new SnapshotError('The backup file is cut off (incomplete).')
      left -= part.length
      return part
    },
  }
}

/**
 * Reads a snapshot, calling `onEntry` for each file with a source for its bytes (unread bytes are skipped).
 * Throws SnapshotError for a wrong file, a cut-off file or an unsafe path, before anything of that entry is used.
 */
export async function readSnapshot(src: ByteSource, onEntry: (path: string, size: number, body: ByteSource) => Promise<void>): Promise<void> {
  const magic = dec.decode(await readExact(src, SNAPSHOT_MAGIC.length).catch((e: unknown) => { throw e instanceof SnapshotError && /cut off/.test(e.message) ? new SnapshotError('That is not a Tomo snapshot.') : e }))
  if (magic !== SNAPSHOT_MAGIC) throw new SnapshotError('That is not a Tomo snapshot.')
  for (;;) {
    const len = new DataView((await readExact(src, 4)).buffer).getUint32(0)
    if (len === 0) return
    if (len > MAX_PATH_BYTES) throw new SnapshotError('The backup file is damaged.')
    let path: string
    try { path = dec.decode(await readExact(src, len)) } catch (e) { if (e instanceof SnapshotError) throw e; throw new SnapshotError('The backup file is damaged.') }
    if (!isSafeEntryPath(path)) throw new SnapshotError('The backup file contains an unexpected file name.')
    const size = new DataView((await readExact(src, 8)).buffer).getFloat64(0)
    if (!Number.isFinite(size) || size < 0) throw new SnapshotError('The backup file is damaged.')
    const body = limited(src, size)
    await onEntry(path, size, body)
    while (body.left() > 0) await body.read(CHUNK) // skip what the handler did not use
  }
}

/** A ByteSource over a Uint8Array (tests, small files). */
export function bytesSource(bytes: Uint8Array): ByteSource {
  let at = 0
  return { async read(max) { const part = bytes.subarray(at, at + max); at += part.length; return part } }
}
