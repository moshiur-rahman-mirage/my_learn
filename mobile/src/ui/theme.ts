import { useColorScheme } from 'react-native'
import { usePrefs } from '@/state/prefs'
import { colorsFor, type Colors } from './palette'

export { ACCENTS, colorsFor, type Colors } from './palette'

export function useColors(): Colors {
  const dark = useColorScheme() === 'dark'
  const accent = usePrefs((s) => s.accent)
  return colorsFor(dark, accent)
}

export const space = { xs: 4, sm: 8, md: 12, lg: 16, xl: 24 }
export const radius = { sm: 8, md: 12, card: 16, lg: 22, pill: 999 }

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
  display: { fontFamily: SERIF, fontSize: 30, lineHeight: 36 },
  title: { fontFamily: SERIF, fontSize: 22, lineHeight: 28 },
  bookTitle: { fontFamily: SERIF, fontSize: 17, lineHeight: 22 },
  heading: { fontSize: 17, lineHeight: 22 },
  body: { fontSize: 15, lineHeight: 21 },
  caption: { fontSize: 12, lineHeight: 16 },
  overline: { fontSize: 11, lineHeight: 14, fontWeight: '800' as const, letterSpacing: 1.2 },
}
