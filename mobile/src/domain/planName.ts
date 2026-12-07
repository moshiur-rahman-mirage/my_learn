/**
 * Imported plans take their name from the file ("critical-thinking-plan-notes.csv"). Those slugs
 * read like debug output everywhere a plan appears, so they are turned into titles. Names typed by
 * a person (anything with a space) are left exactly as they are.
 */
const FILLER = new Set(['plan', 'plans', 'notes', 'note', 'with', 'roadmap', 'v1', 'v2', 'final', 'copy'])

/** true for names that look like a file name: no spaces, words joined by - or _ */
export function looksLikeSlug(name: string): boolean {
  const n = name.trim()
  return n.length > 0 && !/\s/.test(n) && /[-_]/.test(n)
}

export function tidyPlanName(name: string): string {
  const raw = name.trim()
  if (!looksLikeSlug(raw)) return raw
  const words = raw.split(/[-_]+/).filter(Boolean)
  // drop filler words at the end ("…-plan-with-notes"), but never everything
  while (words.length > 1 && FILLER.has(words[words.length - 1].toLowerCase())) words.pop()
  const titled = words.map((w) => {
    if (/^\d+$/.test(w)) return w
    // short all-caps words are acronyms (BI, SQL); otherwise Title Case
    if (w.length <= 3 && w === w.toUpperCase() && /[A-Z]/.test(w)) return w
    if (w.length <= 2 && raw === raw.toUpperCase()) return w.toUpperCase()
    return w.charAt(0).toUpperCase() + w.slice(1).toLowerCase()
  })
  const out = titled.join(' ')
  return out || raw
}
