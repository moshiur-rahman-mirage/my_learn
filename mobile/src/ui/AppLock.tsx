import { reduceMotion } from '@/platform/motion'
import type { ReactNode } from 'react'
import { useCallback, useEffect, useRef, useState } from 'react'
import { Animated, AppState, Modal, Pressable, StyleSheet, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { PIN_MAX, formatWait, shouldLockAfterBackground } from '@/domain/appLock'
import { authenticateWithBiometrics, checkAppLockPin, isBiometricPromptOpen, loadAppLock } from '@/platform/appLock'
import { radius, space, useColors } from '@/ui/theme'

/**
 * Wraps the whole app. When the lock is on it covers everything at cold start and when the app
 * returns from the background after the chosen delay. The screen is shown in a Modal (so it also
 * sits above any other modal that was open) over an opaque cover, and the content underneath is
 * hidden from touch and screen readers.
 */
export function AppLockGate({ children }: { children: ReactNode }) {
  const c = useColors()
  const [state, setState] = useState<'loading' | 'locked' | 'unlocked'>('loading')
  const backgroundedAt = useRef<number | null>(null)

  useEffect(() => {
    let alive = true
    void loadAppLock().then((cfg) => { if (alive) setState(cfg.enabled ? 'locked' : 'unlocked') })
    return () => { alive = false }
  }, [])

  useEffect(() => {
    const sub = AppState.addEventListener('change', (next) => {
      if (next === 'background') {
        if (backgroundedAt.current === null) backgroundedAt.current = Date.now()
        return
      }
      if (next !== 'active') return
      const at = backgroundedAt.current
      backgroundedAt.current = null
      if (at === null || isBiometricPromptOpen()) return
      void loadAppLock().then((cfg) => {
        if (cfg.enabled && shouldLockAfterBackground(cfg.delay, at, Date.now())) setState('locked')
      })
    })
    return () => sub.remove()
  }, [])

  const covered = state !== 'unlocked'
  return (
    <View style={{ flex: 1 }}>
      <View
        style={{ flex: 1 }}
        pointerEvents={covered ? 'none' : 'auto'}
        importantForAccessibility={covered ? 'no-hide-descendants' : 'auto'}
        accessibilityElementsHidden={covered}
      >
        {children}
      </View>
      {covered ? <View style={[StyleSheet.absoluteFill, { backgroundColor: c.bg, zIndex: 9999, elevation: 9999 }]} /> : null}
      {state === 'locked' ? (
        <Modal visible animationType="none" statusBarTranslucent navigationBarTranslucent onRequestClose={() => {}}>
          <LockScreen onUnlock={() => { backgroundedAt.current = null; setState('unlocked') }} />
        </Modal>
      ) : null}
    </View>
  )
}

const KEYS = ['1', '2', '3', '4', '5', '6', '7', '8', '9', 'bio', '0', 'del'] as const

function LockScreen({ onUnlock }: { onUnlock: () => void }) {
  const c = useColors()
  const insets = useSafeAreaInsets()
  const [pinLength, setPinLength] = useState(4)
  const [biometric, setBiometric] = useState(false)
  const [pin, setPin] = useState('')
  const [message, setMessage] = useState('')
  const [until, setUntil] = useState(0)
  const [now, setNow] = useState(() => Date.now())
  const [busy, setBusy] = useState(false)
  const [shake] = useState(() => new Animated.Value(0))

  const tryBiometric = useCallback(async () => {
    if (await authenticateWithBiometrics('Unlock Tomo')) onUnlock()
  }, [onUnlock])

  useEffect(() => {
    let alive = true
    let timer: ReturnType<typeof setTimeout> | undefined
    void loadAppLock().then((cfg) => {
      if (!alive) return
      setPinLength(cfg.pin?.length ?? 4)
      setBiometric(cfg.biometric)
      setUntil(cfg.lockedUntil)
      // give the window a moment to settle before the system prompt appears
      if (cfg.biometric) timer = setTimeout(() => { void tryBiometric() }, 350)
    })
    return () => { alive = false; if (timer) clearTimeout(timer) }
  }, [tryBiometric])

  useEffect(() => {
    if (until <= Date.now()) return
    const id = setInterval(() => {
      const t = Date.now()
      setNow(t)
      if (t >= until) clearInterval(id)
    }, 500)
    return () => clearInterval(id)
  }, [until])

  const waitMs = Math.max(0, until - now)
  const waiting = waitMs > 0

  const wiggle = () => {
    shake.setValue(0)
    if (!reduceMotion()) Animated.sequence([10, -10, 8, -8, 4, 0].map((v) => Animated.timing(shake, { toValue: v, duration: 50, useNativeDriver: true }))).start()
  }

  const submit = async (value: string) => {
    setBusy(true)
    try {
      const r = await checkAppLockPin(value)
      if (r.ok) { onUnlock(); return }
      wiggle()
      setPin('')
      if (r.cooldownMs > 0) {
        const t = Date.now()
        setNow(t)
        setUntil(t + r.cooldownMs)
        setMessage('Too many wrong PINs.')
      } else {
        setMessage(`Wrong PIN. ${r.attemptsLeft} ${r.attemptsLeft === 1 ? 'try' : 'tries'} left before a pause.`)
      }
    } finally {
      setBusy(false)
    }
  }

  const press = (k: (typeof KEYS)[number]) => {
    if (busy || waiting) return
    if (k === 'bio') { void tryBiometric(); return }
    if (k === 'del') { setPin((p) => p.slice(0, -1)); return }
    if (pin.length >= Math.min(pinLength, PIN_MAX)) return
    const next = pin + k
    setPin(next)
    setMessage('')
    if (next.length === pinLength) void submit(next)
  }

  return (
    <View style={{ flex: 1, backgroundColor: c.bg, paddingTop: insets.top + space.xl, paddingBottom: insets.bottom + space.lg, alignItems: 'center', justifyContent: 'space-between' }}>
      <View style={{ alignItems: 'center', gap: space.md }}>
        <Ionicons name="lock-closed" size={36} color={c.primary} />
        <Text style={{ color: c.text, fontSize: 22, fontWeight: '800' }}>Tomo is locked</Text>
        <Text style={{ color: waiting || message ? c.danger : c.muted, fontSize: 14, textAlign: 'center', minHeight: 36, paddingHorizontal: space.xl }} accessibilityLiveRegion="polite">
          {waiting ? `Try again in ${formatWait(waitMs)}` : message || 'Enter your PIN'}
        </Text>
        <Animated.View style={{ flexDirection: 'row', gap: space.lg, transform: [{ translateX: shake }] }}>
          {Array.from({ length: pinLength }, (_, i) => (
            <View
              key={i}
              style={{ width: 16, height: 16, borderRadius: 8, borderWidth: 2, borderColor: message && !pin ? c.danger : c.primary, backgroundColor: i < pin.length ? c.primary : 'transparent' }}
            />
          ))}
        </Animated.View>
      </View>

      <View style={{ width: 288, flexDirection: 'row', flexWrap: 'wrap', justifyContent: 'space-between', rowGap: space.md, opacity: waiting ? 0.4 : 1 }}>
        {KEYS.map((k) => {
          if (k === 'bio' && !biometric) return <View key={k} style={{ width: 84, height: 64 }} />
          const label = k === 'bio' ? 'Unlock with fingerprint or face' : k === 'del' ? 'Delete last digit' : k
          return (
            <Pressable
              key={k}
              onPress={() => press(k)}
              accessibilityRole="button"
              accessibilityLabel={label}
              style={({ pressed }) => ({ width: 84, height: 64, borderRadius: radius.lg, alignItems: 'center', justifyContent: 'center', backgroundColor: k === 'bio' || k === 'del' ? 'transparent' : pressed ? c.track : c.card, borderWidth: k === 'bio' || k === 'del' ? 0 : 1, borderColor: c.border })}
            >
              {k === 'bio' ? <Ionicons name="finger-print" size={30} color={c.primary} />
                : k === 'del' ? <Ionicons name="backspace-outline" size={26} color={c.muted} />
                : <Text style={{ color: c.text, fontSize: 26, fontWeight: '700' }}>{k}</Text>}
            </Pressable>
          )
        })}
      </View>
    </View>
  )
}
