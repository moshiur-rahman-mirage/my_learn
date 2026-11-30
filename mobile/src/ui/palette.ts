import type { Accent } from '@/state/prefs'

/**
 * A crisp, study-friendly palette: cool paper surfaces by day, deep blue slate at night, and one
 * confident accent the user can choose in Settings. Dark accents stay luminous without glowing.
 */
const lightBase = {
  bg: '#f8fafc',
  card: '#ffffff',
  border: '#e2e8f0',
  text: '#0f172a',
  muted: '#64748b',
  faint: '#94a3b8',
  track: '#e2e8f0',
  danger: '#dc2626',
  warn: '#d97706',
  link: '#059669',
  must: '#dc2626',
  should: '#d97706',
  nice: '#0369a1',
  /** the dark feature cards (Continue reading, library header, focus timer) */
  hero: '#0f172a',
  heroText: '#f8fafc',
  heroMuted: '#94a3b8',
}

const darkBase: typeof lightBase = {
  bg: '#020617',
  card: '#0f172a',
  border: '#1e293b',
  text: '#f1f5f9',
  muted: '#94a3b8',
  faint: '#64748b',
  track: '#1e293b',
  danger: '#f87171',
  warn: '#fbbf24',
  link: '#34d399',
  must: '#f87171',
  should: '#fbbf24',
  nice: '#38bdf8',
  hero: '#0f172a',
  heroText: '#f8fafc',
  heroMuted: '#94a3b8',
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

export function colorsFor(dark: boolean, accent: Accent): Colors {
  const base = dark ? darkBase : lightBase
  const shades = (ACCENTS[accent] ?? ACCENTS.teal)[dark ? 'dark' : 'light']
  return { ...base, ...shades, done: shades.primary, heroAccent: (ACCENTS[accent] ?? ACCENTS.teal).dark.primary }
}
