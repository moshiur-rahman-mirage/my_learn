import type { CaptureDeps } from './capture'
import { detectCharset, fetchBytes, requireHtml } from './fetchLimited'
import { runExtractor } from './extractorBridge'

/** Bytes to base64 in slices (no huge argument lists). */
function bytesToBase64(bytes: Uint8Array): string {
  let bin = ''
  for (let i = 0; i < bytes.length; i += 8192) bin += String.fromCharCode(...bytes.subarray(i, i + 8192))
  return btoa(bin)
}

/** The real network and WebView behind captureArticle (tests pass fakes instead). */
export const liveDeps: CaptureDeps = {
  fetchPage: async (url, signal) => {
    const r = await fetchBytes(url, { signal, checkType: requireHtml })
    return { ...r, charset: detectCharset(r.contentType, r.bytes) }
  },
  extract: (req) => runExtractor(req),
  fetchImage: (url, signal) =>
    fetchBytes(url, { signal, maxBytes: 2 * 1024 * 1024, timeoutMs: 10_000, accept: 'image/avif,image/webp,image/png,image/jpeg,image/gif;q=0.9,*/*;q=0.1' }),
  toBase64: bytesToBase64,
}
