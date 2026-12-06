/** Hard caps for saving an article. Shared text and web pages are untrusted, so everything is bounded. */
export const FETCH_TIMEOUT_MS = 15_000
export const MAX_PAGE_BYTES = 5 * 1024 * 1024
export const MAX_IMAGES = 12
export const MAX_IMAGE_BYTES = 2 * 1024 * 1024
/**
 * Images are stored inside the note as data: URIs (the note viewer only shows https/data images and the
 * note is synced to the computer as text), so the stored total is far smaller than the download cap.
 */
export const MAX_EMBEDDED_IMAGE_BYTES = 150 * 1024
export const MAX_EMBEDDED_TOTAL_BYTES = 240 * 1024
/** The lead picture (shown above the title and as the list thumbnail) has its own limit, outside the body budget. */
export const MAX_LEAD_IMAGE_BYTES = 160 * 1024
/** The desktop refuses notes over 500,000 characters. */
export const MAX_NOTE_CHARS = 480_000
/** Article text (Markdown) kept per note; with the images this stays under MAX_NOTE_CHARS. */
export const MAX_BODY_CHARS = 150_000
export const MAX_TITLE_CHARS = 300
/** Less readable text than this is treated as a paywall / empty extraction. */
export const MIN_ARTICLE_CHARS = 400
export const MAX_QUEUE = 50
export const MAX_QUEUE_ATTEMPTS = 5
export const MAX_PASTED_CHARS = 200_000
