import { useCallback, useEffect, useState } from 'react'
import { Alert, Modal, Pressable, Switch, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { LOCK_DELAYS, PIN_MAX, formatWait, validatePin, type LockDelay } from '@/domain/appLock'
import {
  authenticateWithBiometrics, biometricsAvailable, changeAppLockPin, checkAppLockPin, disableAppLock, enableAppLock,
  loadAppLock, setAppLockBiometric, setAppLockDelay, type AppLockConfig,
} from '@/platform/appLock'
import { radius, space, useColors } from '@/ui/theme'

const PAD_KEYS = ['1', '2', '3', '4', '5', '6', '7', '8', '9', '', '0', 'del'] as const

const HELP =
  "Your PIN is never stored, only a salted hash in the phone's secure storage. It is not part of backups and restoring one does not change it. " +
  'With "Immediately", returning from a file or folder picker or the share sheet also locks the app; pick 1 or 5 minutes to avoid that. ' +
  "Forgot the PIN? Clearing the app's data removes the lock, and your data with it."

type Flow = 'enable' | 'disable' | 'change'
type Step = 'verify' | 'new' | 'confirm'

/** Body of the "Privacy / App lock" section in Settings (rendered inside its <Section>). */
export function AppLockSettings() {
  const c = useColors()
  const [cfg, setCfg] = useState<AppLockConfig | null>(null)
  const [bio, setBio] = useState(false)
  const [flow, setFlow] = useState<Flow | null>(null)

  const refresh = useCallback(async () => {
    setCfg(await loadAppLock())
    setBio(await biometricsAvailable())
  }, [])

  useEffect(() => {
    let alive = true
    void Promise.all([loadAppLock(), biometricsAvailable()]).then(([cf, b]) => {
      if (!alive) return
      setCfg(cf)
      setBio(b)
    })
    return () => { alive = false }
  }, [])

  const enabled = cfg?.enabled ?? false

  const toggleBiometric = async (on: boolean) => {
    if (on && !(await authenticateWithBiometrics('Confirm fingerprint / face for Tomo'))) return
    await setAppLockBiometric(on)
    await refresh()
  }

  return (
    <>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
        <View style={{ flex: 1 }}>
          <Text style={{ color: c.text, fontWeight: '700' }}>App lock</Text>
          <Text style={{ color: c.muted, fontSize: 12 }}>Ask for a PIN{bio ? ' or fingerprint / face' : ''} when Tomo opens. Off by default.</Text>
        </View>
        <Switch
          value={enabled}
          disabled={!cfg}
          onValueChange={(on) => setFlow(on ? 'enable' : 'disable')}
          trackColor={{ true: c.primary }}
          accessibilityLabel="App lock"
        />
      </View>

      {enabled ? (
        <>
          <Pressable onPress={() => setFlow('change')} accessibilityRole="button" style={{ minHeight: 44, justifyContent: 'center' }}>
            <Text style={{ color: c.primary, fontWeight: '700' }}>Change PIN</Text>
          </Pressable>

          {bio ? (
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
              <Text style={{ color: c.text, flex: 1, fontWeight: '600' }}>Unlock with fingerprint / face</Text>
              <Switch
                value={cfg?.biometric ?? false}
                onValueChange={(on) => void toggleBiometric(on)}
                trackColor={{ true: c.primary }}
                accessibilityLabel="Unlock with fingerprint or face"
              />
            </View>
          ) : null}

          <View style={{ gap: space.xs }}>
            <Text style={{ color: c.text, fontWeight: '600' }}>Lock after leaving the app</Text>
            <View style={{ flexDirection: 'row', backgroundColor: c.track, borderRadius: radius.md, padding: 4, gap: 4 }} accessibilityRole="radiogroup">
              {LOCK_DELAYS.map((d) => {
                const on = cfg?.delay === d.value
                return (
                  <Pressable
                    key={d.value}
                    onPress={() => { void setAppLockDelay(d.value as LockDelay).then(refresh) }}
                    accessibilityRole="radio"
                    accessibilityState={{ checked: on }}
                    style={{ flex: 1, minHeight: 44, borderRadius: radius.sm, alignItems: 'center', justifyContent: 'center', backgroundColor: on ? c.card : 'transparent', elevation: on ? 2 : 0 }}
                  >
                    <Text style={{ color: on ? c.text : c.muted, fontWeight: on ? '700' : '500' }}>{d.label}</Text>
                  </Pressable>
                )
              })}
            </View>
          </View>
        </>
      ) : null}

      <Text style={{ color: c.muted, fontSize: 12 }}>{HELP}</Text>

      {flow ? (
        <PinFlow
          flow={flow}
          biometric={Boolean(cfg?.biometric)}
          onClose={() => setFlow(null)}
          onDone={() => { setFlow(null); void refresh() }}
        />
      ) : null}
    </>
  )
}

function PinFlow({ flow, biometric, onClose, onDone }: { flow: Flow; biometric: boolean; onClose: () => void; onDone: () => void }) {
  const c = useColors()
  const [step, setStep] = useState<Step>(flow === 'enable' ? 'new' : 'verify')
  const [value, setValue] = useState('')
  const [first, setFirst] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const title = step === 'verify' ? 'Enter current PIN' : step === 'new' ? (flow === 'change' ? 'New PIN' : 'Set a PIN') : 'Confirm PIN'
  const hint = step === 'verify'
    ? (flow === 'disable' ? 'Enter your PIN to turn the lock off.' : 'Enter your PIN to continue.')
    : step === 'new' ? '4 to 6 digits.' : 'Type the same PIN again.'

  const afterVerify = async () => {
    if (flow === 'disable') {
      await disableAppLock()
      onDone()
    } else {
      setStep('new')
      setValue('')
      setError('')
    }
  }

  const unlockWithBiometric = async () => {
    if (busy) return
    setBusy(true)
    try {
      if (await authenticateWithBiometrics('Confirm it is you')) await afterVerify()
    } finally {
      setBusy(false)
    }
  }

  const press = (k: string) => {
    if (busy) return
    setError('')
    if (k === 'del') setValue((v) => v.slice(0, -1))
    else setValue((v) => (v.length < PIN_MAX ? v + k : v))
  }

  const next = async () => {
    if (busy) return
    setBusy(true)
    try {
      if (step === 'verify') {
        const r = await checkAppLockPin(value)
        if (r.ok) { await afterVerify(); return }
        setValue('')
        setError(r.cooldownMs > 0 ? `Too many wrong PINs. Try again in ${formatWait(r.cooldownMs)}.` : `Wrong PIN. ${r.attemptsLeft} tries left before a pause.`)
      } else if (step === 'new') {
        const err = validatePin(value)
        if (err) { setError(err); return }
        setFirst(value)
        setValue('')
        setError('')
        setStep('confirm')
      } else {
        if (value !== first) {
          setError('The PINs do not match. Start again.')
          setValue('')
          setFirst('')
          setStep('new')
          return
        }
        if (flow === 'enable') await enableAppLock(value)
        else await changeAppLockPin(value)
        onDone()
      }
    } catch {
      Alert.alert('App lock', 'Could not save the lock settings.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal transparent animationType="fade" visible onRequestClose={onClose}>
      <View style={{ flex: 1, justifyContent: 'center', padding: space.xl, backgroundColor: '#00000066' }}>
        <View style={{ backgroundColor: c.card, borderRadius: radius.card, borderWidth: 1, borderColor: c.border, padding: space.lg, gap: space.md }}>
          <Text style={{ color: c.text, fontSize: 18, fontWeight: '800' }}>{title}</Text>
          <Text style={{ color: c.muted, fontSize: 13 }}>{hint}</Text>
          {/* No keyboard here on purpose: with a text field, the first tap on Next/Save only hid the keyboard and the action needed a second tap. */}
          <View accessible accessibilityLabel={`${title}, ${value.length} digits entered`} style={{ flexDirection: 'row', justifyContent: 'center', gap: space.md, paddingVertical: space.sm }}>
            {Array.from({ length: Math.max(4, value.length) }, (_, i) => (
              <View key={i} style={{ width: 14, height: 14, borderRadius: 7, borderWidth: 2, borderColor: c.primary, backgroundColor: i < value.length ? c.primary : 'transparent' }} />
            ))}
          </View>
          <View style={{ flexDirection: 'row', flexWrap: 'wrap', justifyContent: 'space-between', rowGap: space.sm }}>
            {PAD_KEYS.map((k, i) => k === '' ? <View key={`gap${i}`} style={{ width: '30%', height: 52 }} /> : (
              <Pressable
                key={k}
                onPress={() => press(k)}
                disabled={busy}
                accessibilityRole="button"
                accessibilityLabel={k === 'del' ? 'Delete' : k}
                style={({ pressed }) => ({ width: '30%', height: 52, borderRadius: radius.md, alignItems: 'center', justifyContent: 'center', backgroundColor: k === 'del' ? 'transparent' : pressed ? c.track : c.bg, borderWidth: k === 'del' ? 0 : 1, borderColor: c.border })}
              >
                {k === 'del' ? <Ionicons name="backspace-outline" size={24} color={c.muted} /> : <Text style={{ color: c.text, fontSize: 22, fontWeight: '700' }}>{k}</Text>}
              </Pressable>
            ))}
          </View>
          {error ? <Text style={{ color: c.danger, fontSize: 13 }} accessibilityLiveRegion="polite">{error}</Text> : null}
          {step === 'verify' && biometric ? (
            <Pressable onPress={() => void unlockWithBiometric()} accessibilityRole="button" style={{ minHeight: 44, justifyContent: 'center' }}>
              <Text style={{ color: c.primary, fontWeight: '700' }}>Use fingerprint / face</Text>
            </Pressable>
          ) : null}
          <View style={{ flexDirection: 'row', justifyContent: 'flex-end', gap: space.sm }}>
            <Pressable onPress={onClose} accessibilityRole="button" style={{ minHeight: 44, justifyContent: 'center', paddingHorizontal: space.md }}>
              <Text style={{ color: c.muted, fontWeight: '700' }}>Cancel</Text>
            </Pressable>
            <Pressable onPress={() => void next()} disabled={busy || value.length === 0} accessibilityRole="button" style={{ minHeight: 44, justifyContent: 'center', paddingHorizontal: space.md, opacity: busy || !value ? 0.5 : 1 }}>
              <Text style={{ color: c.primary, fontWeight: '800' }}>{step === 'confirm' ? 'Save' : 'Next'}</Text>
            </Pressable>
          </View>
        </View>
      </View>
    </Modal>
  )
}
