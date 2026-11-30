import type { Accent } from '@/state/prefs'

/**
 * A calm, reading-first palette: warm paper by day, soft ink at night (never pure white on
 * black), and one accent the user chooses in Settings. Colour is kept for meaning: progress,
 * done, the thing to tap.
 */
const lightBase = {
  bg: '#f7f5f0',
  card: '#ffffff',
  border: '#e9e4da',
  text: '#1c1a17',
  muted: '#6b645a',
  faint: '#a39b8f',
  track: '#ece7dd',
  danger: '#c62828',
  warn: '#b45309',
  link: '#047857',
  must: '#c62828',
  should: '#b45309',
  nice: '#0369a1',
  /** the dark feature surfaces (Continue reading, focus timer) */
  hero: '#22201c',
  heroText: '#f7f5f0',
  heroMuted: '#b8b0a4',
}

const darkBase: typeof lightBase = {
  bg: '#131211',
  card: '#1d1c1a',
  border: '#2d2b28',
  text: '#ece8e1',
  muted: '#a8a196',
  faint: '#79736a',
  track: '#2d2b28',
  danger: '#f87171',
  warn: '#fbbf24',
  link: '#34d399',
  must: '#f87171',
  should: '#fbbf24',
  nice: '#38bdf8',
  hero: '#262421',
  heroText: '#f3efe8',
  heroMuted: '#b0a89c',
}

interface AccentShades {
  primary: string
  primaryText: string
  /** soft tinted background for selected chips, banners, icon circles */
  chipOn: string
}

/** Each accent: [light mode, dark mode]. */
export const ACCENTS: Record<Accent, { label: string; light: AccentShades; dark: AccentShades }> = {
  teal: {
    label: 'Teal',
    light: { primary: '#087f8c', primaryText: '#ffffff', chipOn: '#ddf4f2' },
    dark: { primary: '#62d3c8', primaryText: '#092523', chipOn: '#153835' },
  },
  blue: {
    label: 'Blue',
    light: { primary: '#315fc1', primaryText: '#ffffff', chipOn: '#e5edff' },
    dark: { primary: '#96b5ff', primaryText: '#101d38', chipOn: '#1b2b47' },
  },
  green: {
    label: 'Green - Desktop',
    light: { primary: '#047857', primaryText: '#ffffff', chipOn: '#d1fae5' },
    dark: { primary: '#10b981', primaryText: '#062e1b', chipOn: '#064e3b' },
  },
  amber: {
    label: 'Amber',
    light: { primary: '#9c570d', primaryText: '#ffffff', chipOn: '#f8ecdc' },
    dark: { primary: '#efb96d', primaryText: '#2a1c0c', chipOn: '#382a1b' },
  },
  violet: {
    label: 'Violet',
    light: { primary: '#6852c6', primaryText: '#ffffff', chipOn: '#eeebff' },
    dark: { primary: '#b7a9ff', primaryText: '#21183f', chipOn: '#292445' },
  },
}

export type Colors = typeof lightBase & AccentShades & {
  /** completed / progress fill */
  done: string
  /** the accent as it reads on the dark hero cards (always the soft dark-mode shade) */
  heroAccent: string
}

const cache = new Map<string, Colors>()

/** The colours for a scheme and accent; the same object is returned each time (cheap in render). */
export function colorsFor(dark: boolean, accent: Accent): Colors {
  const key = `${dark ? 'd' : 'l'}:${accent}`
  const hit = cache.get(key)
  if (hit) return hit
  const base = dark ? darkBase : lightBase
  const shades = (ACCENTS[accent] ?? ACCENTS.teal)[dark ? 'dark' : 'light']
  const colors = { ...base, ...shades, done: shades.primary, heroAccent: (ACCENTS[accent] ?? ACCENTS.teal).dark.primary }
  cache.set(key, colors)
  return colors
}
