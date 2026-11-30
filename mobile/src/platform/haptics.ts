import * as Haptics from 'expo-haptics'

/**
 * Small, physical confirmations. Failures are ignored: a phone without a vibration motor (or with
 * haptics turned off) simply stays quiet.
 */
export const haptic = {
  /** a light tick: selecting, flipping a card */
  tap: () => void Haptics.selectionAsync().catch(() => undefined),
  /** something finished: a topic done, a note read, a card remembered */
  success: () => void Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success).catch(() => undefined),
  /** a softer "not yet": a card forgotten */
  soft: () => void Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Light).catch(() => undefined),
}
