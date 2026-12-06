import { MAX_EMBEDDED_IMAGE_BYTES, MAX_EMBEDDED_TOTAL_BYTES, MAX_IMAGES, MAX_IMAGE_BYTES } from './limits'

export type ImageType = 'image/png' | 'image/jpeg' | 'image/gif' | 'image/webp'

/** The image type by its first bytes, never by what the server claims. SVG and everything else is refused. */
export function sniffImageType(b: Uint8Array): ImageType | null {
  if (b.length >= 8 && b[0] === 0x89 && b[1] === 0x50 && b[2] === 0x4e && b[3] === 0x47) return 'image/png'
  if (b.length >= 3 && b[0] === 0xff && b[1] === 0xd8 && b[2] === 0xff) return 'image/jpeg'
  if (b.length >= 6 && b[0] === 0x47 && b[1] === 0x49 && b[2] === 0x46 && b[3] === 0x38) return 'image/gif'
  if (b.length >= 12 && b[0] === 0x52 && b[1] === 0x49 && b[2] === 0x46 && b[3] === 0x46 && b[8] === 0x57 && b[9] === 0x45 && b[10] === 0x42 && b[11] === 0x50) return 'image/webp'
  return null
}

/** Tracks how much image data a note may still hold. */
export class ImageBudget {
  private used = 0
  private count = 0
  constructor(
    private readonly maxCount = MAX_IMAGES,
    private readonly maxEach = MAX_EMBEDDED_IMAGE_BYTES,
    private readonly maxTotal = MAX_EMBEDDED_TOTAL_BYTES,
    readonly maxDownload = MAX_IMAGE_BYTES,
  ) {}

  /** Another download is allowed (count only; the size is checked once it is read). */
  canTry(): boolean {
    return this.count < this.maxCount
  }

  /** Counts an image of `bytes` if it fits, and says whether it may be embedded. */
  take(bytes: number): boolean {
    if (bytes <= 0 || bytes > this.maxEach) return false
    if (this.used + bytes > this.maxTotal) return false
    this.used += bytes
    this.count++
    return true
  }

  get embeddedBytes(): number {
    return this.used
  }
}

/**
 * Replaces image URLs in the Markdown by data: URIs; images that are not in `dataUris` are removed
 * (with their link wrapper kept as plain link text).
 */
export function embedImages(markdown: string, dataUris: Map<string, string>): string {
  return markdown.replace(/!\[((?:\\.|[^\]\\])*)\]\((https?:[^)\s]+)\)/g,(_m, alt: string, url: string) => {
    const data = dataUris.get(url)
    return data ? `![${alt}](${data})` : ''
  }).replace(/\[\s*\]\([^)\s]*\)/g, '')
}
