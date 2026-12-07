import { htmlToPlainText } from './text'
import type { NoteFormat } from './types'

// \p{M}: vowel signs and other combining marks belong to the word (Bengali, Hindi, Thai…)
const WORD = /[\p{L}\p{N}][\p{L}\p{M}\p{N}]*(?:['’][\p{L}\p{M}\p{N}]+)*/gu
/** The reading speed used until the app has measured yours. */
export const DEFAULT_WPM = 180

export interface ReadingEstimate {
  wordCount: number
  minutes: number
}

function countWords(text: string): number {
  return [...text.matchAll(WORD)].length
}

function markdownText(text: string): string {
  return text
    .replace(/!\[([^\]]*)\]\([^)]+\)/g, '$1')
    .replace(/\[([^\]]+)\]\([^)]+\)/g, '$1')
    .replace(/<\/?[^>]+>/g, ' ')
    .replace(/[`*_~#>]/g, ' ')
}

function estimateMarkdown(content: string): { words: number; weightedWords: number; imageSeconds: number } {
  let codeWords = 0
  let text = content.replace(/(```|~~~)[^\n]*\n([\s\S]*?)\1/g, (_block, _fence: string, code: string) => {
    codeWords += countWords(code)
    return ' '
  })

  let tableWords = 0
  text = text.split('\n').map((line) => {
    if (!line.includes('|')) return line
    if (!/^\s*\|?[\s:|-]+\|?\s*$/.test(line)) tableWords += countWords(line)
    return ' '
  }).join('\n')

  const imageCount = [...text.matchAll(/!\[[^\]]*\]\([^)]+\)/g)].length
  text = text.replace(/!\[[^\]]*\]\([^)]+\)/g, ' ')
  const normalWords = countWords(markdownText(text))
  return {
    words: normalWords + codeWords + tableWords,
    weightedWords: normalWords + codeWords * 1.5 + tableWords * 1.3,
    imageSeconds: imageCount * 30,
  }
}

function estimateHtml(content: string): { words: number; weightedWords: number; imageSeconds: number } {
  let codeWords = 0
  let tableWords = 0
  let text = content.replace(/<pre\b[^>]*>([\s\S]*?)<\/pre\s*>/gi, (_block, code: string) => {
    codeWords += countWords(htmlToPlainText(code))
    return ' '
  })
  text = text.replace(/<code\b[^>]*>([\s\S]*?)<\/code\s*>/gi, (_block, code: string) => {
    codeWords += countWords(htmlToPlainText(code))
    return ' '
  })
  text = text.replace(/<table\b[^>]*>([\s\S]*?)<\/table\s*>/gi, (_block, table: string) => {
    tableWords += countWords(htmlToPlainText(table))
    return ' '
  })
  const imageCount = [...text.matchAll(/<img\b/gi)].length
  const normalWords = countWords(htmlToPlainText(text))
  return {
    words: normalWords + codeWords + tableWords,
    weightedWords: normalWords + codeWords * 1.5 + tableWords * 1.3,
    imageSeconds: imageCount * 30,
  }
}

/** Estimates note reading time (180 words per minute unless measured), weighting code and tables. */
export function estimateReadingTime(content: string, format: NoteFormat, wpm: number = DEFAULT_WPM): ReadingEstimate {
  const { words, weightedWords, imageSeconds } = format === 'HTML'
    ? estimateHtml(content)
    : estimateMarkdown(content)
  return {
    wordCount: words,
    minutes: words === 0 ? 0 : Math.max(1, Math.ceil((weightedWords + imageSeconds * wpm / 60) / wpm)),
  }
}

/** The opening words of a note as plain text (code, headings markup and links removed). */
export function excerptOf(content: string, format: NoteFormat, max = 160): string {
  const text = format === 'HTML'
    ? htmlToPlainText(content.replace(/<(pre|table|h[1-6])\b[^>]*>[\s\S]*?<\/\1\s*>/gi, ' '))
    : markdownText(
      content
        .replace(/(```|~~~)[^\n]*\n[\s\S]*?\1/g, ' ')
        .split('\n')
        .filter((line) => !/^\s*(#|\||[-*_]{3,}\s*$|Q:|A:)/.test(line))
        .join(' '),
    )
  const flat = text.replace(/\s+/g, ' ').trim()
  if (flat.length <= max) return flat
  const cut = flat.slice(0, max)
  return `${cut.slice(0, Math.max(cut.lastIndexOf(' '), max - 20)).replace(/[,.;:\s]+$/, '')}…`
}

export interface ShortReadCandidate extends ReadingEstimate {
  /** the note's opening words */
  excerpt: string
  itemId: number
  name: string
  planName: string
  parentName: string | null
}

/**
 * Folds one measured reading into the running speed. Readings that are too short or implausible
 * (skimming, leaving the phone open) are ignored; each counts for 30% so one odd session can't
 * swing it.
 */
export function nextWpm(current: number | null, words: number, seconds: number): number | null {
  if (words < 80 || seconds < 20) return null
  const measured = words / (seconds / 60)
  if (measured < 60 || measured > 700) return null
  const base = current ?? DEFAULT_WPM
  return Math.round(base * 0.7 + measured * 0.3)
}
