export type EbookFormat = 'epub' | 'mobi' | 'pdf' | 'fb2' | 'cbz'
/** A library entry is an e-book or an audiobook ('audio'). */
export type BookFormat = EbookFormat | 'audio'

export const EBOOK_EXTENSIONS: Record<string, EbookFormat> = {
  epub: 'epub', mobi: 'mobi', azw: 'mobi', azw3: 'mobi', prc: 'mobi', pdf: 'pdf', fb2: 'fb2', cbz: 'cbz',
}

/** Audio containers the player (ExoPlayer / AVPlayer) can stream from a local file. */
export const AUDIO_EXTENSIONS = ['m4a', 'm4b', 'mp4', 'mp3', 'aac', 'ogg', 'opus', 'flac', 'wav', 'webm', 'mka'] as const

export const BOOK_EXTENSIONS: Record<string, BookFormat> = {
  ...EBOOK_EXTENSIONS,
  ...Object.fromEntries(AUDIO_EXTENSIONS.map((e) => [e, 'audio' as const])),
}

export function extensionOf(fileName: string): string | null {
  return /\.([a-z0-9]+)$/i.exec(fileName)?.[1].toLowerCase() ?? null
}

export function formatOf(fileName: string): BookFormat | null {
  const ext = extensionOf(fileName)
  return ext && Object.hasOwn(BOOK_EXTENSIONS, ext) ? BOOK_EXTENSIONS[ext] : null
}

export const isAudioFile = (fileName: string) => formatOf(fileName) === 'audio'
