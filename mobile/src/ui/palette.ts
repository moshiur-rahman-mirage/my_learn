import type { Accent, Design } from '@/state/prefs'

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

const CLASSIC_SHADOW = '#000000'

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

export interface Tile {
  bg: string
  fg: string
}

export type Colors = typeof lightBase & AccentShades & {
  /** completed / progress fill */
  done: string
  /** the accent as it reads on the dark hero cards (always the soft dark-mode shade) */
  heroAccent: string
  /** hero card gradient (classic: flat, both stops the hero colour) */
  gradient: [string, string]
  /** three tinted tiles (stat tiles, quick actions) */
  tiles: Tile[]
  shadowColor: string
}

function mk(base: typeof lightBase, x: AccentShades & { done: string; heroAccent: string; gradient: [string, string]; tiles: Tile[]; shadowColor: string }): Colors {
  return { ...base, ...x }
}

/** Palettes of the non-classic designs: they bring their own accent, so the accent pref is ignored. */
const DESIGN_PALETTES: Record<Exclude<Design, 'classic'>, { light: Colors; dark: Colors }> = {
  aurora: {
    light: mk({
      bg: '#f3f1ff', card: '#ffffff', border: '#dcd8f5', text: '#1a1838', muted: '#5c5a85', faint: '#8f8cb5', track: '#e6e2fa',
      danger: '#c62850', warn: '#b45309', link: '#5a3fd6', must: '#c62850', should: '#b45309', nice: '#0369a1',
      hero: '#4631c9', heroText: '#ffffff', heroMuted: '#d0c9f5',
    }, {
      primary: '#6a4cf0', primaryText: '#ffffff', chipOn: '#ebe6ff', done: '#6a4cf0', heroAccent: '#d6ccff',
      gradient: ['#6a4cf0', '#2f6fe0'], shadowColor: '#4631c9',
      tiles: [{ bg: '#ebe6ff', fg: '#5b3fd6' }, { bg: '#e0ecff', fg: '#2a5bc4' }, { bg: '#dff5f7', fg: '#0e7490' }],
    }),
    dark: mk({
      bg: '#0a0b1a', card: '#14162e', border: '#262a52', text: '#eceefc', muted: '#9aa0c8', faint: '#6e749c', track: '#232648',
      danger: '#ff7a93', warn: '#fbbf24', link: '#8fbaff', must: '#ff7a93', should: '#fbbf24', nice: '#7fd0ff',
      hero: '#3a2c9e', heroText: '#ffffff', heroMuted: '#c4c0f0',
    }, {
      primary: '#9b85ff', primaryText: '#12082e', chipOn: '#272255', done: '#9b85ff', heroAccent: '#d6ccff',
      gradient: ['#5b3df5', '#2563eb'], shadowColor: '#000000',
      tiles: [{ bg: '#221f4d', fg: '#b9a9ff' }, { bg: '#1a2b55', fg: '#8fbaff' }, { bg: '#163a4a', fg: '#7fe0e8' }],
    }),
  },
  sage: {
    light: mk({
      bg: '#f4f1e9', card: '#ffffff', border: '#e6e1d4', text: '#26302b', muted: '#5f6b64', faint: '#94a099', track: '#e8e4d8',
      danger: '#b93b3b', warn: '#a8560f', link: '#3f7a57', must: '#b93b3b', should: '#a8560f', nice: '#2b6f8f',
      hero: '#3d6350', heroText: '#fbf8ef', heroMuted: '#c8d8cd',
    }, {
      primary: '#4f7a63', primaryText: '#ffffff', chipOn: '#dfeadf', done: '#4f7a63', heroAccent: '#bfe3cb',
      gradient: ['#5a8a70', '#3d6350'], shadowColor: '#3d6350',
      tiles: [{ bg: '#fde6d6', fg: '#9a4a1c' }, { bg: '#e7e2f8', fg: '#5a49a8' }, { bg: '#d8efe2', fg: '#2f6b4a' }],
    }),
    dark: mk({
      bg: '#121a16', card: '#1b2520', border: '#2a3730', text: '#e8efe9', muted: '#a2b2a8', faint: '#74857b', track: '#2a3730',
      danger: '#f08a8a', warn: '#f0b45a', link: '#8fc4a3', must: '#f08a8a', should: '#f0b45a', nice: '#7cc0dc',
      hero: '#2d4a3b', heroText: '#f2f7f3', heroMuted: '#b5c9bc',
    }, {
      primary: '#8fc4a3', primaryText: '#0f2318', chipOn: '#243a2e', done: '#8fc4a3', heroAccent: '#b5e0c3',
      gradient: ['#3b6350', '#2d4a3b'], shadowColor: '#000000',
      tiles: [{ bg: '#3a2c22', fg: '#f2b88c' }, { bg: '#2c2943', fg: '#c3b8f2' }, { bg: '#1f3a2c', fg: '#a6dcb8' }],
    }),
  },
  playful: {
    light: mk({
      bg: '#fffaf0', card: '#ffffff', border: '#161616', text: '#161616', muted: '#5a5348', faint: '#8f8778', track: '#efe6d2',
      danger: '#c8102e', warn: '#a8560f', link: '#1f5fd6', must: '#c8102e', should: '#a8560f', nice: '#1f5fd6',
      hero: '#ffd23f', heroText: '#161616', heroMuted: '#4a4230',
    }, {
      primary: '#d81b5e', primaryText: '#ffffff', chipOn: '#ffe0ec', done: '#0f9d6b', heroAccent: '#b3123f',
      gradient: ['#ffd23f', '#ffb340'], shadowColor: '#161616',
      tiles: [{ bg: '#ffd23f', fg: '#161616' }, { bg: '#ff8fb1', fg: '#161616' }, { bg: '#8ecbff', fg: '#161616' }],
    }),
    dark: mk({
      bg: '#1a1612', card: '#26201a', border: '#f3e9d2', text: '#f6efe0', muted: '#b8ad98', faint: '#8a8070', track: '#3a3228',
      danger: '#ff7a8a', warn: '#ffb347', link: '#8ecbff', must: '#ff7a8a', should: '#ffb347', nice: '#8ecbff',
      hero: '#ffd23f', heroText: '#161616', heroMuted: '#4a4230',
    }, {
      primary: '#ff6b9c', primaryText: '#1a0a10', chipOn: '#4a2a38', done: '#3fcf9a', heroAccent: '#b3123f',
      gradient: ['#ffd23f', '#ffb340'], shadowColor: '#f3e9d2',
      tiles: [{ bg: '#ffd23f', fg: '#161616' }, { bg: '#ff8fb1', fg: '#161616' }, { bg: '#8ecbff', fg: '#161616' }],
    }),
  },
  editorial: {
    light: mk({
      bg: '#fafaf8', card: '#fafaf8', border: '#e4e4df', text: '#111111', muted: '#5b5b55', faint: '#8d8d86', track: '#e8e8e3',
      danger: '#b3261e', warn: '#a8560f', link: '#d93a18', must: '#b3261e', should: '#a8560f', nice: '#1f5f8b',
      hero: '#111111', heroText: '#fafaf8', heroMuted: '#b5b5ae',
    }, {
      primary: '#d93a18', primaryText: '#ffffff', chipOn: '#f6e3de', done: '#d93a18', heroAccent: '#ff7a5c',
      gradient: ['#111111', '#111111'], shadowColor: '#111111',
      tiles: [{ bg: '#f6e3de', fg: '#d93a18' }, { bg: '#f6e3de', fg: '#d93a18' }, { bg: '#f6e3de', fg: '#d93a18' }],
    }),
    dark: mk({
      bg: '#0d0d0c', card: '#0d0d0c', border: '#2b2b28', text: '#f2f2ee', muted: '#a3a39b', faint: '#76766f', track: '#262624',
      danger: '#ff8a80', warn: '#f0b45a', link: '#ff6a4a', must: '#ff8a80', should: '#f0b45a', nice: '#7cb8e0',
      hero: '#1a1a18', heroText: '#f2f2ee', heroMuted: '#a3a39b',
    }, {
      primary: '#ff6a4a', primaryText: '#1a0a05', chipOn: '#2e1b16', done: '#ff6a4a', heroAccent: '#ff8a6e',
      gradient: ['#1a1a18', '#1a1a18'], shadowColor: '#000000',
      tiles: [{ bg: '#2e1b16', fg: '#ff6a4a' }, { bg: '#2e1b16', fg: '#ff6a4a' }, { bg: '#2e1b16', fg: '#ff6a4a' }],
    }),
  },
}

const cache = new Map<string, Colors>()

/** The colours for a scheme, accent and design; the same object is returned each time (cheap in render). */
export function colorsFor(dark: boolean, accent: Accent, design: Design = 'classic'): Colors {
  const key = `${dark ? 'd' : 'l'}:${accent}:${design}`
  const hit = cache.get(key)
  if (hit) return hit
  let colors: Colors
  if (design !== 'classic' && DESIGN_PALETTES[design]) {
    colors = DESIGN_PALETTES[design][dark ? 'dark' : 'light']
  } else {
    const base = dark ? darkBase : lightBase
    const a = ACCENTS[accent] ?? ACCENTS.teal
    const shades = a[dark ? 'dark' : 'light']
    colors = {
      ...base, ...shades, done: shades.primary, heroAccent: a.dark.primary,
      gradient: [base.hero, base.hero],
      tiles: [0, 1, 2].map(() => ({ bg: shades.chipOn, fg: shades.primary })),
      shadowColor: CLASSIC_SHADOW,
    }
  }
  cache.set(key, colors)
  return colors
}
