import { Dimensions } from 'react-native'
import * as ScreenOrientation from 'expo-screen-orientation'

/** Tablets and unfolded foldables (smallest side ≥ 600 dp) may rotate; phones stay in portrait. */
export function isLargeScreen(): boolean {
  const { width, height } = Dimensions.get('screen')
  return Math.min(width, height) >= 600
}

/** The app-wide rule: portrait on phones, free rotation on large screens. */
export function applyDefaultOrientation(): void {
  const p = isLargeScreen() ? ScreenOrientation.unlockAsync() : ScreenOrientation.lockAsync(ScreenOrientation.OrientationLock.PORTRAIT_UP)
  void p.catch(() => undefined)
}
