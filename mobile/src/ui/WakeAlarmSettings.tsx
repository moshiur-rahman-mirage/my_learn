import { useCallback, useEffect, useRef, useState } from 'react'
import { Alert, AppState, Modal, Pressable, Switch, Text, TextInput, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { useFocusEffect } from 'expo-router'
import { useDb } from '@/db/DbProvider'
import { useDataVersion } from '@/state/stores'
import { readWakeAlarm, readWakeOutcomes, saveWakeAlarm, wakeAlarmPlans, type WakePlanChoice } from '@/data/wakeAlarm'
import { addDays, formatDay, today } from '@/domain/dates'
import {
  MAX_RINGS, RAMP_SECONDS, READ_MINUTES, RECHECK_MINUTES, emergencyPhrase, nextWakeAlarm, phraseMatches, upcomingWakeAlarm, wakeHistory,
  type WakeAlarmSettings as Settings, type WakeOutcome,
} from '@/domain/wakeAlarm'
import {
  alarmPermissions, alarmState, applyWakeAlarm, nativeAlarm, requestAlarmNotifications, syncWakeOutcomes, wakeAlarmSupported,
  type AlarmPermissions,
} from '@/platform/wakeAlarm'
import { radius, space, useColors } from '@/ui/theme'

const DAY_LABELS = ['S', 'M', 'T', 'W', 'T', 'F', 'S']
const DAY_NAMES = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday']
const TEST_DELAY_MS = 10_000

const timeText = (hour: number, minute: number) => {
  const d = new Date()
  d.setHours(hour, minute, 0, 0)
  return d.toLocaleTimeString(undefined, { hour: 'numeric', minute: '2-digit' })
}
const whenText = (d: Date) => `${d.toLocaleDateString(undefined, { weekday: 'short' })} ${d.toLocaleTimeString(undefined, { hour: 'numeric', minute: '2-digit' })}`

/** Settings → Wake-up alarm: the schedule, what to read, how strict, and how the last week went. */
export function WakeAlarmSettings() {
  const db = useDb()
  const c = useColors()
  const [s, setS] = useState<Settings | null>(null)
  const [plans, setPlans] = useState<WakePlanChoice[]>([])
  const [perms, setPerms] = useState<AlarmPermissions | null>(null)
  const [history, setHistory] = useState<Map<string, WakeOutcome>>(new Map())
  const [busy, setBusy] = useState(false)
  const [timeDraft, setTimeDraft] = useState<string | null>(null)
  const [testAt, setTestAt] = useState<Date | null>(null)
  const mounted = useRef(true)
  const bump = useDataVersion((st) => st.bump)

  const load = useCallback(async () => {
    await syncWakeOutcomes(db).catch(() => undefined)
    const [settings, choices, outcomes, permissions] = await Promise.all([
      readWakeAlarm(db), wakeAlarmPlans(db), readWakeOutcomes(db, addDays(today(), -6)), alarmPermissions(),
    ])
    if (!mounted.current) return
    setS(settings)
    setPlans(choices)
    setHistory(outcomes)
    setPerms(permissions)
  }, [db])

  // reloaded on every visit: a plan's ⋯ menu may have changed the morning plans meanwhile
  useFocusEffect(useCallback(() => {
    void load().catch((e: unknown) => Alert.alert('Couldn’t load the wake-up alarm', e instanceof Error ? e.message : String(e)))
  }, [load]))
  useEffect(() => {
    mounted.current = true
    // coming back from the system's permission screens
    const sub = AppState.addEventListener('change', (st) => { if (st === 'active') void alarmPermissions().then((p) => mounted.current && setPerms(p)).catch(() => undefined) })
    return () => { mounted.current = false; sub.remove() }
  }, [load])

  if (!wakeAlarmSupported) {
    return <Text style={{ color: c.muted, fontSize: 13 }}>The wake-up alarm needs the Android app (a build that includes it).</Text>
  }
  if (!s) return <Text style={{ color: c.muted }}>Loading…</Text>

  const update = async (patch: Partial<Settings>) => {
    if (busy) return
    const next = { ...s, ...patch }
    setBusy(true)
    try {
      await saveWakeAlarm(db, next)
      if (mounted.current) setS(next)
      await applyWakeAlarm(db, next)
      bump()
    } catch (e) {
      if (mounted.current) Alert.alert('Couldn’t update the alarm', e instanceof Error ? e.message : String(e))
    } finally {
      if (mounted.current) setBusy(false)
    }
  }

  const toggle = async (enabled: boolean) => {
    if (enabled) {
      if (!(await requestAlarmNotifications().catch(() => false))) {
        Alert.alert('Notifications are off', 'The alarm shows itself through a notification. Allow notifications for Tomo in system settings.')
        return
      }
      const p = await alarmPermissions()
      setPerms(p)
      if (!p.exact) {
        Alert.alert('Allow alarms', 'Tomo needs “Alarms & reminders” permission to ring at an exact time.', [
          { text: 'Later', style: 'cancel' },
          { text: 'Open settings', onPress: () => nativeAlarm?.openExactAlarmSettings() },
        ])
      }
    }
    await update({ enabled })
  }

  const toggleDay = (d: number) => {
    const days = s.days.includes(d) ? s.days.filter((x) => x !== d) : [...s.days, d].sort()
    if (days.length === 0) {
      Alert.alert('Choose at least one day', 'Turn the alarm off instead to stop it on every day.')
      return
    }
    void update({ days })
  }

  const togglePlan = (id: number) => {
    const planIds = s.planIds.includes(id) ? s.planIds.filter((x) => x !== id) : [...s.planIds, id]
    void update({ planIds })
  }

  const saveTime = () => {
    const m = /^([01]?\d|2[0-3]):([0-5]\d)$/.exec((timeDraft ?? '').trim())
    if (!m) {
      Alert.alert('Invalid time', 'Enter a 24-hour time such as 05:00.')
      return
    }
    setTimeDraft(null)
    void update({ hour: Number(m[1]), minute: Number(m[2]) })
  }

  const saved = plans.find((p) => p.saved) ?? null
  const chosen = plans.filter((p) => !p.saved && s.planIds.includes(p.id))
  const now = new Date()
  const next = nextWakeAlarm(now, s)
  const upcoming = upcomingWakeAlarm(now, s)
  const skipping = !!s.skipDate
  const session = alarmState()?.sessionActive ?? false

  const test = () => {
    if (!nativeAlarm?.testAlarm(TEST_DELAY_MS)) {
      Alert.alert('Not now', 'A morning alarm is in progress.')
      return
    }
    // a line on the page, not a dialog: a dialog would still be open on top of the ringing screen
    setTestAt(new Date(Date.now() + TEST_DELAY_MS))
  }

  const days = wakeHistory(history, today(now))
  const doneCount = days.filter((d) => d.outcome === 'done').length
  const rang = days.filter((d) => d.outcome).length

  return (
    <>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
        <View style={{ flex: 1 }}>
          <Text style={{ color: c.text, fontWeight: '700' }}>Study alarm</Text>
          <Text style={{ color: c.muted, fontSize: 12 }}>No snooze, no stop: read for a few minutes to turn it off. Doze off and it rings again.</Text>
        </View>
        <Switch value={s.enabled} onValueChange={(v) => void toggle(v)} disabled={busy || session} trackColor={{ true: c.primary }} accessibilityLabel="Wake-up study alarm" />
      </View>

      {s.enabled && perms && (!perms.exact || !perms.fullScreen || !perms.notifications) ? (
        <View style={{ gap: space.xs, padding: space.md, borderRadius: radius.md, borderWidth: 1, borderColor: c.warn }}>
          <Text style={{ color: c.warn, fontWeight: '700' }}>The alarm may not ring properly</Text>
          {!perms.notifications ? <Text style={{ color: c.text, fontSize: 13 }}>• Notifications are off for Tomo (system settings → Apps → Tomo).</Text> : null}
          {!perms.exact ? (
            <Pressable onPress={() => nativeAlarm?.openExactAlarmSettings()} accessibilityRole="button" style={{ minHeight: 36, justifyContent: 'center' }}>
              <Text style={{ color: c.primary, fontSize: 13, fontWeight: '700' }}>• Allow “Alarms & reminders” →</Text>
            </Pressable>
          ) : null}
          {!perms.fullScreen ? (
            <Pressable onPress={() => nativeAlarm?.openFullScreenIntentSettings()} accessibilityRole="button" style={{ minHeight: 36, justifyContent: 'center' }}>
              <Text style={{ color: c.primary, fontSize: 13, fontWeight: '700' }}>• Allow full-screen alerts (shows over the lock screen) →</Text>
            </Pressable>
          ) : null}
        </View>
      ) : null}

      <Pressable onPress={() => setTimeDraft(`${String(s.hour).padStart(2, '0')}:${String(s.minute).padStart(2, '0')}`)} disabled={busy || session}
        accessibilityRole="button" accessibilityLabel={`Alarm time, currently ${timeText(s.hour, s.minute)}`}
        style={{ minHeight: 48, flexDirection: 'row', alignItems: 'center', gap: space.md }}>
        <Ionicons name="alarm-outline" size={20} color={c.primary} />
        <Text style={{ color: c.text, flex: 1, fontWeight: '600' }}>Alarm time</Text>
        <Text style={{ color: c.primary, fontWeight: '800', fontSize: 18 }}>{timeText(s.hour, s.minute)}</Text>
        <Ionicons name="chevron-forward" size={18} color={c.faint} />
      </Pressable>

      <View style={{ gap: space.xs }}>
        <Text style={{ color: c.text, fontWeight: '600' }}>Days</Text>
        <View style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
          {DAY_LABELS.map((label, d) => {
            const on = s.days.includes(d)
            return (
              <Pressable key={d} onPress={() => toggleDay(d)} disabled={busy} accessibilityRole="checkbox" accessibilityState={{ checked: on }} accessibilityLabel={DAY_NAMES[d]}
                style={{ width: 40, height: 40, borderRadius: 20, alignItems: 'center', justifyContent: 'center', backgroundColor: on ? c.primary : c.track }}>
                <Text style={{ color: on ? c.primaryText : c.muted, fontWeight: '800' }}>{label}</Text>
              </Pressable>
            )
          })}
        </View>
      </View>

      <View style={{ gap: space.sm }}>
        <Text style={{ color: c.text, fontWeight: '600' }}>Morning reading</Text>
        {saved ? (
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
            <Ionicons name="bookmark-outline" size={18} color={c.primary} />
            <View style={{ flex: 1 }}>
              <Text style={{ color: c.text }}>Saved articles</Text>
              <Text style={{ color: c.muted, fontSize: 12 }}>{saved.notes} article{saved.notes === 1 ? '' : 's'}</Text>
            </View>
            <Switch value={s.planIds.includes(saved.id)} onValueChange={() => togglePlan(saved.id)} disabled={busy} trackColor={{ true: c.primary }} accessibilityLabel="Read saved articles in the morning" />
          </View>
        ) : null}
        <Text style={{ color: c.muted, fontSize: 13 }}>
          {chosen.length
            ? `Plans: ${chosen.map((p) => p.name).join(', ')}`
            : s.planIds.length && saved && s.planIds.every((id) => id === saved.id)
              ? 'No plans chosen besides saved articles.'
              : 'No plans chosen: any Short Read note is used.'}
        </Text>
        <Text style={{ color: c.faint, fontSize: 12 }}>
          To add a plan, open it and choose ⋯ → Include in morning reading. Pick something light.
        </Text>
      </View>

      <Choice label="Read for" value={s.readMinutes} options={READ_MINUTES.map((m) => ({ value: m, label: `${m} min` }))} onChange={(v) => void update({ readMinutes: v })} disabled={busy || session} />
      <Choice label="If I doze off, ring again after" value={s.recheckMinutes} options={RECHECK_MINUTES.map((m) => ({ value: m, label: `${m} min` }))} onChange={(v) => void update({ recheckMinutes: v })} disabled={busy} />
      <Choice label="Get louder over" value={s.rampSeconds} options={RAMP_SECONDS.map((v) => ({ value: v, label: v === 0 ? 'Full at once' : `${v} s` }))} onChange={(v) => void update({ rampSeconds: v })} disabled={busy} />

      <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
        <Text style={{ color: c.text, flex: 1, fontWeight: '600' }}>Vibrate</Text>
        <Switch value={s.vibrate} onValueChange={(v) => void update({ vibrate: v })} disabled={busy} trackColor={{ true: c.primary }} accessibilityLabel="Vibrate" />
      </View>

      {s.enabled ? (
        <View style={{ gap: space.xs }}>
          <Text style={{ color: c.text, fontWeight: '700' }}>
            {next ? `Next alarm: ${whenText(next)}` : 'No alarm scheduled'}
          </Text>
          {upcoming ? (
            <Pressable onPress={() => void update({ skipDate: skipping ? null : formatDay(upcoming) })} disabled={busy || session} accessibilityRole="button" style={{ minHeight: 40, justifyContent: 'center' }}>
              <Text style={{ color: c.primary, fontWeight: '700' }}>
                {skipping ? `Skipping ${new Date(`${s.skipDate}T12:00:00`).toLocaleDateString(undefined, { weekday: 'long', day: 'numeric', month: 'short' })} · undo` : `Skip only the next alarm (${whenText(upcoming)})`}
              </Text>
            </Pressable>
          ) : null}
        </View>
      ) : null}

      <Pressable onPress={test} disabled={busy} accessibilityRole="button"
        style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 44 }}>
        <Ionicons name="play-circle-outline" size={20} color={c.primary} />
        <View style={{ flex: 1 }}>
          <Text style={{ color: c.text, fontWeight: '600' }}>Test the alarm</Text>
          <Text style={{ color: testAt ? c.primary : c.muted, fontSize: 12 }}>
            {testAt
              ? `Rings at ${testAt.toLocaleTimeString(undefined, { hour: 'numeric', minute: '2-digit', second: '2-digit' })}. Lock the phone to see it as at 5 am. Tests are not recorded.`
              : 'Rings in 10 seconds and runs the whole wake-up flow'}
          </Text>
        </View>
      </Pressable>

      {rang > 0 ? (
        <View style={{ gap: space.xs }}>
          <Text style={{ color: c.text, fontWeight: '600' }}>Last 7 mornings · up on time {doneCount} of {rang}</Text>
          <View style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
            {days.map((d) => {
              const color = d.outcome === 'done' ? c.primary : d.outcome === 'skipped' ? c.warn : d.outcome === 'gave-up' ? c.danger : c.track
              const date = new Date(`${d.day}T12:00:00`)
              return (
                <View key={d.day} style={{ alignItems: 'center', gap: 4 }} accessibilityLabel={`${date.toLocaleDateString()}: ${d.outcome ?? 'no alarm'}`}>
                  <View style={{ width: 14, height: 14, borderRadius: 7, backgroundColor: color }} />
                  <Text style={{ color: c.faint, fontSize: 11 }}>{DAY_LABELS[date.getDay()]}</Text>
                </View>
              )
            })}
          </View>
          <Text style={{ color: c.faint, fontSize: 11 }}>Green: read · amber: emergency exit · red: slept through</Text>
        </View>
      ) : null}

      <Text style={{ color: c.muted, fontSize: 12 }}>
        Rings on the alarm volume even in silent mode. After {MAX_RINGS} rings without a finished reading it stops for the day.
      </Text>

      <UninstallProtection />

      {timeDraft !== null ? (
        <Modal transparent animationType="fade" visible onRequestClose={() => setTimeDraft(null)}>
          <View style={{ flex: 1, justifyContent: 'center', padding: space.xl, backgroundColor: '#00000066' }}>
            <View style={{ backgroundColor: c.card, borderRadius: radius.card, borderWidth: 1, borderColor: c.border, padding: space.lg, gap: space.md }}>
              <Text style={{ color: c.text, fontSize: 18, fontWeight: '800' }}>Alarm time</Text>
              <Text style={{ color: c.muted, fontSize: 13 }}>Use 24-hour HH:MM format.</Text>
              <TextInput value={timeDraft} onChangeText={setTimeDraft} keyboardType="numbers-and-punctuation" maxLength={5} placeholder="05:00" placeholderTextColor={c.faint}
                accessibilityLabel="Alarm time in 24-hour format" autoFocus
                style={{ color: c.text, backgroundColor: c.bg, borderWidth: 1, borderColor: c.border, borderRadius: radius.md, padding: space.md, fontSize: 22, fontWeight: '700', textAlign: 'center' }} />
              <View style={{ flexDirection: 'row', justifyContent: 'flex-end', gap: space.sm }}>
                <Pressable onPress={() => setTimeDraft(null)} accessibilityRole="button" style={{ minHeight: 44, justifyContent: 'center', paddingHorizontal: space.md }}>
                  <Text style={{ color: c.muted, fontWeight: '700' }}>Cancel</Text>
                </Pressable>
                <Pressable onPress={saveTime} accessibilityRole="button" style={{ minHeight: 44, justifyContent: 'center', paddingHorizontal: space.md }}>
                  <Text style={{ color: c.primary, fontWeight: '800' }}>Save</Text>
                </Pressable>
              </View>
            </View>
          </View>
        </Modal>
      ) : null}
    </>
  )
}

function Choice<T extends number>({ label, value, options, onChange, disabled }: {
  label: string
  value: T
  options: { value: T; label: string }[]
  onChange: (v: T) => void
  disabled?: boolean
}) {
  const c = useColors()
  return (
    <View style={{ gap: space.xs }}>
      <Text style={{ color: c.text, fontWeight: '600' }}>{label}</Text>
      <View style={{ flexDirection: 'row', backgroundColor: c.track, borderRadius: radius.md, padding: 4, gap: 4, opacity: disabled ? 0.6 : 1 }} accessibilityRole="radiogroup" accessibilityLabel={label}>
        {options.map((o) => {
          const on = o.value === value
          return (
            <Pressable key={o.value} onPress={() => onChange(o.value)} disabled={disabled} accessibilityRole="radio" accessibilityState={{ checked: on }}
              style={{ flex: 1, minHeight: 40, borderRadius: radius.sm, alignItems: 'center', justifyContent: 'center', backgroundColor: on ? c.card : 'transparent', elevation: on ? 2 : 0 }}>
              <Text style={{ color: on ? c.text : c.muted, fontWeight: on ? '700' : '500', fontSize: 13 }}>{o.label}</Text>
            </Pressable>
          )
        })}
      </View>
    </View>
  )
}

/**
 * Uninstall protection: Tomo becomes a device admin app (no policies), so Android won't uninstall it
 * until that is switched off. Off from here needs the emergency exit's typed sentence.
 */
function UninstallProtection() {
  const c = useColors()
  const read = () => nativeAlarm?.isUninstallProtected() ?? false
  const [on, setOn] = useState(read)
  const [phrase, setPhrase] = useState<string | null>(null)
  const [typed, setTyped] = useState('')

  useEffect(() => {
    if (!nativeAlarm) return
    // the answer to Android's activation screen arrives on return to the app, or as a native event
    const sub = AppState.addEventListener('change', (st) => { if (st === 'active') setOn(read()) })
    const changes = nativeAlarm.addListener('onChange', () => setOn(read()))
    return () => { sub.remove(); changes.remove() }
  }, [])

  const toggle = (next: boolean) => {
    if (next) {
      nativeAlarm?.requestUninstallProtection()
      return
    }
    setTyped('')
    setPhrase(emergencyPhrase())
  }
  const turnOff = () => {
    nativeAlarm?.removeUninstallProtection()
    setPhrase(null)
    setOn(false)
  }

  return (
    <View style={{ gap: space.xs }}>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
        <Ionicons name={on ? 'lock-closed' : 'lock-open-outline'} size={20} color={c.primary} />
        <View style={{ flex: 1 }}>
          <Text style={{ color: c.text, fontWeight: '600' }}>Uninstall protection</Text>
          <Text style={{ color: c.muted, fontSize: 12 }}>
            {on
              ? 'On: Tomo can’t be uninstalled until you turn this off.'
              : 'Stops you uninstalling Tomo half asleep to get rid of the alarm.'}
          </Text>
        </View>
        <Switch value={on} onValueChange={toggle} trackColor={{ true: c.primary }} accessibilityLabel="Uninstall protection" />
      </View>
      {phrase ? (
        <Modal transparent animationType="fade" visible onRequestClose={() => setPhrase(null)}>
          <View style={{ flex: 1, justifyContent: 'center', padding: space.xl, backgroundColor: '#00000088' }}>
            <View style={{ backgroundColor: c.card, borderRadius: radius.card, borderWidth: 1, borderColor: c.border, padding: space.lg, gap: space.md }}>
              <Text style={{ color: c.text, fontSize: 18, fontWeight: '800' }}>Turn off uninstall protection?</Text>
              <Text style={{ color: c.muted, lineHeight: 20 }}>Tomo, and the morning alarm with it, can then be uninstalled. To confirm, type:</Text>
              <Text style={{ color: c.text, fontWeight: '800' }}>{phrase}</Text>
              <TextInput value={typed} onChangeText={setTyped} autoCorrect={false} autoCapitalize="none" contextMenuHidden
                accessibilityLabel="Type the sentence shown"
                style={{ color: c.text, backgroundColor: c.bg, borderWidth: 1, borderColor: c.border, borderRadius: radius.md, padding: space.md }} />
              <View style={{ flexDirection: 'row', justifyContent: 'flex-end', gap: space.sm }}>
                <Pressable onPress={() => setPhrase(null)} accessibilityRole="button" style={{ minHeight: 44, justifyContent: 'center', paddingHorizontal: space.md }}>
                  <Text style={{ color: c.primary, fontWeight: '800' }}>Keep it on</Text>
                </Pressable>
                <Pressable onPress={turnOff} disabled={!phraseMatches(typed, phrase)} accessibilityRole="button"
                  style={{ minHeight: 44, justifyContent: 'center', paddingHorizontal: space.md, opacity: phraseMatches(typed, phrase) ? 1 : 0.4 }}>
                  <Text style={{ color: c.danger, fontWeight: '800' }}>Turn off</Text>
                </Pressable>
              </View>
            </View>
          </View>
        </Modal>
      ) : null}
    </View>
  )
}
