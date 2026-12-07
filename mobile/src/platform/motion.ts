import { AccessibilityInfo } from 'react-native'
import { create } from 'zustand'

/**
 * Follows the system "Remove animations" (reduce motion) setting. Decorative motion (fade-ins,
 * pulsing placeholders, shakes, springy toasts) is skipped while it is on; state still changes.
 */
export const useReduceMotion = create<{ reduce: boolean }>(() => ({ reduce: false }))

/** For code outside React (animation helpers). */
export const reduceMotion = () => useReduceMotion.getState().reduce

try {
  void AccessibilityInfo.isReduceMotionEnabled().then((reduce) => useReduceMotion.setState({ reduce }))
  AccessibilityInfo.addEventListener('reduceMotionChanged', (reduce) => useReduceMotion.setState({ reduce }))
} catch {
  // not available (tests): keep animations on
}
