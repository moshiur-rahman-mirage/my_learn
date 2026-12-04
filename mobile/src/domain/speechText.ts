import { htmlToLines } from './text'

/** Android refuses a single speech request over ~4000 characters; stay well below. */
const MAX_CHUNK = 1500

/** A note as text for a voice: no code, diagrams, formulas or markup; flashcards read as Question / Answer. */
export function speechText(content: string, format: 'HTML' | 'MARKDOWN'): string {
  let t = format === 'HTML'
    ? htmlToLines(content.replace(/<(pre|script|style)\b[^>]*>[\s\S]*?<\/\1\s*>/gi, ' '))
    : content
  t = t
    .replace(/(```|~~~)[^\n]*\n[\s\S]*?\n?\1/g, '\n') // code and mermaid blocks
    .replace(/\$\$[\s\S]*?\$\$/g, ' ')
    .replace(/\$[^$\n]+\$/g, ' ')
    .replace(/!\[[^\]]*\]\([^)]*\)/g, ' ')
    .replace(/\[\[([^\]|]+)(?:\|([^\]]+))?\]\]/g, (_m, a: string, b?: string) => b ?? a)
    .replace(/\[([^\]]+)\]\([^)]*\)/g, '$1')
    .replace(/<[^>]+>/g, ' ')
  const lines: string[] = []
  for (const raw of t.split('\n')) {
    let line = raw.trim()
    if (!line) { lines.push(''); continue }
    if (/^\|?[\s:|-]+\|?$/.test(line) && line.includes('-')) continue // table rule
    if (/^[-*_]{3,}$/.test(line)) continue
    if (line.startsWith('|')) line = line.replace(/^\||\|$/g, '').split('|').map((c) => c.trim()).filter(Boolean).join(', ')
    line = line
      .replace(/^#{1,6}\s+/, '')
      .replace(/^>\s?/, '')
      .replace(/^([-*+]|\d+[.)])\s+/, '')
      .replace(/^Q:\s*/i, 'Question: ')
      .replace(/^A:\s*/i, 'Answer: ')
      .replace(/(\*\*|__|\*|_|~~|`)/g, '')
      .replace(/\s+/g, ' ')
      .trim()
    if (line && !/[.!?:;,]$/.test(line)) line += '.'
    lines.push(line)
  }
  return lines.join('\n').replace(/\n{3,}/g, '\n\n').trim()
}

/** Splits text into pieces a speech engine accepts, at paragraph then sentence boundaries. */
export function speechChunks(text: string, max = MAX_CHUNK): string[] {
  const out: string[] = []
  let cur = ''
  const push = (piece: string) => {
    if (cur && cur.length + piece.length + 1 > max) { out.push(cur); cur = '' }
    cur = cur ? `${cur}\n${piece}` : piece
  }
  for (const para of text.split(/\n+/).map((p) => p.trim()).filter(Boolean)) {
    if (para.length <= max) { push(para); continue }
    for (const s of para.match(/[^.!?]+[.!?]*\s*/g) ?? [para]) {
      for (let i = 0; i < s.length; i += max) push(s.slice(i, i + max).trim())
    }
  }
  if (cur) out.push(cur)
  return out
}
