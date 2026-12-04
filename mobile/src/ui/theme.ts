import { useColorScheme } from 'react-native'
import { usePrefs, type Design } from '@/state/prefs'
import { colorsFor, type Colors } from './palette'

export { ACCENTS, colorsFor, type Colors } from './palette'

export function useColors(): Colors {
  const dark = useColorScheme() === 'dark'
  const accent = usePrefs((s) => s.accent)
  const design = usePrefs((s) => s.design)
  return colorsFor(dark, accent, design)
}

export interface DesignTokens {
  id: Design
  label: string
  blurb: string
  radius: { sm: number; md: number; card: number; lg: number; pill: number }
  borderWidth: number
  shadow: 'none' | 'soft' | 'hard'
  /** headline font family (undefined = system) */
  headFont: string | undefined
  nav: 'bar' | 'floating' | 'pill' | 'line'
  /** translucent "glass" surfaces */
  glass: boolean
}

export const DESIGNS: Record<Design, DesignTokens> = {
  classic: {
    id: 'classic', label: 'Classic', blurb: 'Warm paper, the original',
    radius: { sm: 8, md: 12, card: 16, lg: 22, pill: 999 }, borderWidth: 1, shadow: 'none', headFont: 'Literata_700Bold', nav: 'bar', glass: false,
  },
  aurora: {
    id: 'aurora', label: 'Aurora', blurb: 'Dark glass, violet and blue',
    radius: { sm: 10, md: 14, card: 22, lg: 28, pill: 999 }, borderWidth: 1, shadow: 'none', headFont: 'PlusJakartaSans_800ExtraBold', nav: 'pill', glass: true,
  },
  sage: {
    id: 'sage', label: 'Sage', blurb: 'Soft pastels, calm',
    radius: { sm: 12, md: 18, card: 26, lg: 32, pill: 999 }, borderWidth: 0, shadow: 'soft', headFont: 'PlusJakartaSans_800ExtraBold', nav: 'floating', glass: false,
  },
  playful: {
    id: 'playful', label: 'Playful', blurb: 'Bold outlines, bright colours',
    radius: { sm: 10, md: 14, card: 18, lg: 22, pill: 999 }, borderWidth: 2.5, shadow: 'hard', headFont: 'SpaceGrotesk_700Bold', nav: 'bar', glass: false,
  },
  editorial: {
    id: 'editorial', label: 'Editorial', blurb: 'Black, white, one coral accent',
    radius: { sm: 2, md: 2, card: 0, lg: 0, pill: 4 }, borderWidth: 1, shadow: 'none', headFont: 'Fraunces_700Bold', nav: 'line', glass: false,
  },
}

export function useDesign(): DesignTokens {
  return DESIGNS[usePrefs((s) => s.design)] ?? DESIGNS.classic
}

/** The design in force right now (for the module-level `radius` / `type` getters). */
function current(): DesignTokens {
  return DESIGNS[usePrefs.getState().design] ?? DESIGNS.classic
}

export const space = { xs: 4, sm: 8, md: 12, lg: 16, xl: 24 }
/** Corner radii of the current design; read at render time, so screens follow the design when they re-render. */
export const radius = {
  get sm() { return current().radius.sm },
  get md() { return current().radius.md },
  get card() { return current().radius.card },
  get lg() { return current().radius.lg },
  get pill() { return current().radius.pill },
}

/**
 * The content faces, bundled (Literata) so titles look the same on every phone. Custom fonts on
 * Android carry their weight in the family name, so never add fontWeight to these.
 */
export const SERIF = 'Literata_700Bold'
export const SERIF_TEXT = 'Literata_400Regular'

/**
 * The type scale. Content (anything you read) is set in the serif; the interface in the system
 * sans. Spread these into a Text style and add the colour.
 */
export const type = {
  get display() { return { fontFamily: current().headFont, fontSize: 30, lineHeight: 36 } },
  get title() { return { fontFamily: current().headFont, fontSize: 22, lineHeight: 28 } },
  get bookTitle() { return { fontFamily: current().headFont, fontSize: 17, lineHeight: 22 } },
  heading: { fontSize: 17, lineHeight: 22 },
  body: { fontSize: 15, lineHeight: 21 },
  caption: { fontSize: 12, lineHeight: 16 },
  overline: { fontSize: 11, lineHeight: 14, fontWeight: '800' as const, letterSpacing: 1.2 },
}
