import { useCallback, useEffect, useRef, useState, type ComponentRef, type ReactNode } from 'react'
import { Alert, Modal, Pressable, ScrollView, Switch, Text, TextInput, View, useColorScheme } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import Constants from 'expo-constants'
import { router } from 'expo-router'
import { readDailyReminderSettings, refreshDailyReminderSchedule, requestDailyReminderPermission, saveDailyReminderSettings, type DailyReminderSettings } from '@/data/dailyReminder'
import * as DocumentPicker from 'expo-document-picker'
import { File, Paths } from 'expo-file-system'
import { activateKeepAwakeAsync, deactivateKeepAwake } from 'expo-keep-awake'
import { LLM_PROMPT, SAMPLE_CSV } from '@/data/sampleCsv'
import { looksLikeSqlite, openAppDb, restoreAppDb } from '@/db/expoDb'
import { useDb, useReloadDb } from '@/db/DbProvider'
import { NoteView } from '@/note/NoteView'
import { shareTextFile, sharePhoneBackup } from '@/platform/share'
import { chooseSnapshotFolder, hasSnapshotFolder, restoreSnapshot, saveSnapshotToFolder, shareSnapshot, verifySnapshotFile } from '@/platform/snapshot'
import { readBackupStatus, refreshBackupReminderSchedule, requestBackupNotificationPermission, saveBackupInterval } from '@/data/backupReminder'
import { ageLabel, type BackupInterval } from '@/domain/backupReminder'
import { SNAPSHOT_MAGIC } from '@/domain/snapshot'
import { DAILY_GOALS, LINE_HEIGHTS, TEXT_SCALES, usePrefs, type Accent, type Design, type ReadingFont, type ReadingTheme, type ThemeMode } from '@/state/prefs'
import { ACCENTS, DESIGNS, colorsFor, radius, space, useColors } from '@/ui/theme'
import { AppLockSettings } from '@/ui/AppLockSettings'
import { AlarmLink } from '@/ui/AlarmLink'

const SAMPLE = `## Why practice beats rereading

Retrieval practice strengthens memory: each time you **recall** an idea, it becomes easier to recall again.

> Read a section, close it, then explain it in your own words.`

/** Where each section starts, for the jump links at the top. */
const sectionY = new Map<string, number>()

function Section({ title, children }: { title: string; children: ReactNode }) {
  const c = useColors()
  return (
    <View style={{ gap: space.sm }} onLayout={(e) => sectionY.set(title, e.nativeEvent.layout.y)}>
      <Text style={{ color: c.muted, fontSize: 13, fontWeight: '700', letterSpacing: 0.5, textTransform: 'uppercase' }}>{title}</Text>
      <View style={{ backgroundColor: c.card, borderRadius: radius.card, borderWidth: 1, borderColor: c.border, padding: space.lg, gap: space.lg }}>
        {children}
      </View>
    </View>
  )
}

/** A row of equal-width choices (segmented control). */
function Segmented<T extends string | number>({ label, value, options, onChange }: {
  label?: string
  value: T
  /** size: draw the label at this font size (text-size picker shows each size as it is) */
  options: { value: T; label: string; icon?: keyof typeof Ionicons.glyphMap; size?: number; a11y?: string }[]
  onChange: (v: T) => void
}) {
  const c = useColors()
  return (
    <View style={{ gap: space.xs }}>
      {label ? <Text style={{ color: c.text, fontWeight: '600' }}>{label}</Text> : null}
      <View style={{ flexDirection: 'row', backgroundColor: c.track, borderRadius: radius.md, padding: 4, gap: 4 }} accessibilityRole="radiogroup" accessibilityLabel={label}>
        {options.map((o) => {
          const on = o.value === value
          return (
            <Pressable
              key={String(o.value)}
              onPress={() => onChange(o.value)}
              accessibilityRole="radio"
              accessibilityState={{ checked: on }}
              accessibilityLabel={o.a11y}
              style={{
                flex: 1, minHeight: 44, borderRadius: radius.sm, alignItems: 'center', justifyContent: 'center', flexDirection: 'row', gap: 6,
                backgroundColor: on ? c.card : 'transparent', elevation: on ? 2 : 0,
              }}
            >
              {o.icon ? <Ionicons name={o.icon} size={16} color={on ? c.primary : c.muted} /> : null}
              <Text style={{ color: on ? c.text : c.muted, fontWeight: on ? '700' : '500', ...(o.size ? { fontSize: o.size, lineHeight: o.size + 4 } : null) }}>{o.label}</Text>
            </Pressable>
          )
        })}
      </View>
    </View>
  )
}

const BACKGROUNDS: { value: ReadingTheme; label: string; swatch: string; ink: string }[] = [
  { value: 'auto', label: 'Auto', swatch: 'transparent', ink: '#888' },
  { value: 'paper', label: 'Paper', swatch: '#ffffff', ink: '#222' },
  { value: 'sepia', label: 'Sepia', swatch: '#f6ecd9', ink: '#433422' },
  { value: 'night', label: 'Night', swatch: '#15181b', ink: '#e6e9eb' },
]

/** A tiny live preview of a design: its background, a card with a text line, and the accent dot. */
function DesignSwatch({ id, dark, accent }: { id: Design; dark: boolean; accent: Accent }) {
  const sc = colorsFor(dark, accent, id)
  const t = DESIGNS[id]
  return (
    <View style={{ width: 64, height: 52, borderRadius: Math.min(t.radius.card, 14), backgroundColor: sc.bg, borderWidth: 1, borderColor: sc.border, padding: 6, justifyContent: 'center' }}>
      <View style={{
        flex: 1, borderRadius: Math.min(t.radius.md, 8), backgroundColor: sc.card, borderWidth: Math.min(t.borderWidth, 2), borderColor: sc.border,
        flexDirection: 'row', alignItems: 'center', gap: 5, paddingHorizontal: 6,
      }}>
        <View style={{ width: 12, height: 12, borderRadius: id === 'editorial' ? 0 : 6, backgroundColor: sc.primary }} />
        <View style={{ flex: 1, gap: 3 }}>
          <View style={{ height: 3, borderRadius: 2, backgroundColor: sc.text }} />
          <View style={{ height: 3, width: '60%', borderRadius: 2, backgroundColor: sc.muted }} />
        </View>
      </View>
    </View>
  )
}

const SECTIONS = ['Appearance', 'Reading', 'Daily goal', 'Reading reminder', 'Wake-up alarm', 'Privacy / App lock', 'Data', 'Sync'] as const

export default function SettingsScreen() {
  const scroller = useRef<ComponentRef<typeof ScrollView>>(null)
  const db = useDb()
  const c = useColors()
  const p = usePrefs()
  const scheme = useColorScheme()
  const [reminder, setReminder] = useState<DailyReminderSettings | null>(null)
  const [snapBusy, setSnapBusy] = useState<string | null>(null)
  const [canCancel, setCanCancel] = useState(false)
  const cancelRef = useRef(false)
  const [lastSnap, setLastSnap] = useState<Date | null>(null)
  const [backupInterval, setBackupInterval] = useState<BackupInterval>('off')
  const [folderSet, setFolderSet] = useState(false)
  const [reminderBusy, setReminderBusy] = useState(false)
  const [showReminderTime, setShowReminderTime] = useState(false)
  const [reminderTimeDraft, setReminderTimeDraft] = useState('20:00')
  const mounted = useRef(true)

  useEffect(() => {
    mounted.current = true
    let active = true
    readDailyReminderSettings(db).then((settings) => {
      if (active && mounted.current) setReminder(settings)
    }).catch((error: unknown) => {
      if (active && mounted.current) Alert.alert('Couldn’t load reminder settings', error instanceof Error ? error.message : String(error))
    })
    return () => {
      active = false
      mounted.current = false
    }
  }, [db])

  const loadBackup = useCallback(async () => {
    const st = await readBackupStatus(db)
    if (!mounted.current) return
    setLastSnap(st.last)
    setBackupInterval(st.interval)
    setFolderSet(await hasSnapshotFolder(db))
  }, [db])
  useEffect(() => { void loadBackup().catch(() => undefined) }, [loadBackup])

  const updateReminder = async (patch: Partial<DailyReminderSettings>) => {
    if (!reminder || reminderBusy) return
    const next = { ...reminder, ...patch }
    setReminderBusy(true)
    let saved = false
    try {
      await saveDailyReminderSettings(db, next)
      saved = true
      if (mounted.current) setReminder(next)
      const count = await refreshDailyReminderSchedule(db)
      if (mounted.current && next.enabled && count === 0) {
        Alert.alert('No Short Reads available', 'The reminder will start when an unread note of 15 minutes or less is available.')
      }
    } catch (error) {
      if (mounted.current) {
        if (!saved) setReminder(reminder)
        Alert.alert('Couldn’t update reminder', error instanceof Error ? error.message : String(error))
      }
    } finally {
      if (mounted.current) setReminderBusy(false)
    }
  }

  const toggleReminder = async (enabled: boolean) => {
    if (enabled) {
      try {
        if (!await requestDailyReminderPermission()) {
          if (mounted.current) Alert.alert('Notifications are off', 'Allow notifications in system settings to receive reading reminders.')
          return
        }
      } catch (error) {
        if (mounted.current) Alert.alert('Couldn’t request notifications', error instanceof Error ? error.message : String(error))
        return
      }
    }
    await updateReminder({ enabled })
  }

  const openReminderTime = () => {
    setReminderTimeDraft(`${String(reminder?.hour ?? 20).padStart(2, '0')}:${String(reminder?.minute ?? 0).padStart(2, '0')}`)
    setShowReminderTime(true)
  }

  const saveReminderTime = () => {
    const match = /^([01]\d|2[0-3]):([0-5]\d)$/.exec(reminderTimeDraft.trim())
    if (!match) {
      Alert.alert('Invalid time', 'Enter a time in 24-hour HH:MM format, for example 20:00.')
      return
    }
    setShowReminderTime(false)
    void updateReminder({ hour: Number(match[1]), minute: Number(match[2]) })
  }

  const backup = async () => {
    try {
      await sharePhoneBackup(db)
    } catch (e) {
      Alert.alert('Backup failed', e instanceof Error ? e.message : String(e))
    }
  }

  const mb = (n: number) => (n >= 1073741824 ? `${(n / 1073741824).toFixed(1)} GB` : `${Math.max(1, Math.round(n / 1048576))} MB`)
  /** Runs a long snapshot job: shows its progress line, keeps the screen awake, and always clears the busy state. */
  const longTask = async (label: string, cancellable: boolean, job: () => Promise<void>) => {
    if (snapBusy) return
    cancelRef.current = false
    setCanCancel(cancellable)
    setSnapBusy(label)
    await activateKeepAwakeAsync('tomo-snapshot').catch(() => undefined)
    try { await job() } finally {
      void Promise.resolve(deactivateKeepAwake('tomo-snapshot')).catch(() => undefined)
      setSnapBusy(null)
      setCanCancel(false)
      void loadBackup().catch(() => undefined)
    }
  }
  const fail = (title: string, e: unknown, tail = '') => Alert.alert(title, `${e instanceof Error ? e.message : String(e)}${tail}`)

  const snapshot = () => longTask('Preparing…', false, async () => {
    try {
      const info = await shareSnapshot(db, (done, total) => setSnapBusy(`Packing ${mb(done)} of ${mb(total)}…`))
      Alert.alert('Snapshot ready', `It holds your data and ${info.files} book file${info.files === 1 ? '' : 's'} (${mb(info.bytes)}). If you saved it from the share sheet, it is now your latest snapshot. Tip: Check a snapshot file confirms it is readable.`)
    } catch (e) { fail('Snapshot failed', e) }
  })

  const saveToFolder = (change: boolean) => longTask('Preparing…', false, async () => {
    try {
      if (change && !(await chooseSnapshotFolder(db))) return
      const r = await saveSnapshotToFolder(db, (done, total) => setSnapBusy(`Saving ${mb(done)} of ${mb(total)}…`))
      if (r) Alert.alert('Snapshot saved', `${r.name} is in “${r.folder}” (${r.files} book file${r.files === 1 ? '' : 's'}, ${mb(r.bytes)} of books).`)
    } catch (e) { fail('Could not save the snapshot', e, '\n\nTry “Full snapshot” (share sheet) instead.') }
  })

  const reloadDb = useReloadDb()

  /** Picks a backup without copying a multi-gigabyte snapshot into the cache (reads it in place). */
  const pickBackup = async () => {
    const r = await DocumentPicker.getDocumentAsync({ type: '*/*', copyToCacheDirectory: false })
    if (r.canceled || !r.assets[0]) return null
    const name = r.assets[0].name
    let file = new File(r.assets[0].uri)
    const magic = async (f: File) => {
      const head = f.open()
      try { return String.fromCharCode(...(await head.readBytes(SNAPSHOT_MAGIC.length))) === SNAPSHOT_MAGIC } finally { head.close() }
    }
    let isSnapshot: boolean
    try { isSnapshot = await magic(file) } catch {
      // some providers cannot be read in place: fall back to a copy in the cache
      const copy = new File(Paths.cache, 'picked-backup.tmp')
      if (copy.exists) copy.delete()
      await file.copy(copy)
      file = copy
      isSnapshot = await magic(file)
    }
    return { file, name, isSnapshot }
  }

  const checkSnapshot = async () => {
    if (snapBusy) return
    try {
      const picked = await pickBackup()
      if (!picked) return
      if (!picked.isSnapshot) {
        const ok = await looksLikeSqlite(picked.file).catch(() => false)
        Alert.alert(ok ? 'Data backup looks fine' : 'Not a Tomo backup', ok ? `“${picked.name}” is a data-only backup (${mb(picked.file.size)}). It has the SQLite header; it is fully checked when restored.` : `“${picked.name}” is not a Tomo snapshot or data backup.`)
        return
      }
      await longTask('Checking 0%…', true, async () => {
        try {
          const rep = await verifySnapshotFile(picked.file, (d, t) => setSnapBusy(`Checking ${Math.round((d / Math.max(1, t)) * 100)}%…`), () => cancelRef.current)
          const when = rep.createdAt ? new Date(rep.createdAt) : null
          Alert.alert('Snapshot is intact', `“${picked.name}”\n\n${rep.files} book file${rep.files === 1 ? '' : 's'} (${mb(rep.bytes)}), database ${mb(rep.dbBytes)}.${when ? `\nMade ${when.toLocaleString()} (${ageLabel(when, new Date())}).` : ''}\n\nThe whole file was read to the end and the database header is valid. Nothing was changed.`)
        } catch (e) { fail('Snapshot problem', e, '\n\nDo not rely on this file.') }
      })
    } catch (e) { fail('Could not check the file', e) }
  }

  /** Restores a snapshot file (inside longTask) and tells the user what to expect next. */
  const runSnapshotRestore = async (file: File) => {
    try {
      const info = await restoreSnapshot(
        file,
        (done, total) => setSnapBusy(done >= total ? 'Installing…' : `Restoring ${Math.round((done / Math.max(1, total)) * 100)}%…`),
        () => cancelRef.current,
      )
      reloadDb()
      // the snapshot brings its old sync pairing along: if the computer's history changed since, the next sync re-downloads everything
      const paired = await (await openAppDb()).first<{ value: string }>("SELECT value FROM app_meta WHERE key = 'sync_token'").catch(() => null)
      Alert.alert('Restored', `Your data and ${info.files} book file${info.files === 1 ? '' : 's'} are back. If the Books tab looks stale, close and reopen Tomo.${paired ? '\n\nThis phone is still paired with your computer as it was when the snapshot was made. Sync once now; if the computer’s data has changed since, it will replace the phone’s data with the computer’s.' : ''}`)
    } catch (e) { fail('Restore failed', e, '\n\nYour current data was left unchanged.') }
  }

  const restore = async () => {
    if (snapBusy) return
    try {
      const picked = await pickBackup()
      if (!picked) return
      const { file, name, isSnapshot } = picked
      if (isSnapshot) {
        Alert.alert(
          'Restore this snapshot?',
          `“${name}” will REPLACE everything on this phone: plans, notes, progress, books and audiobooks. Your current data is kept until the restore has finished and is put back if it fails or the app is closed half way. Tip: run “Check a snapshot file” first.`,
          [
            { text: 'Cancel', style: 'cancel' },
            {
              text: 'Back up first, then replace',
              onPress: () => void longTask('Backing up first…', true, async () => {
                // a snapshot of what is on the phone now, so nothing is lost if the restored data is not what was expected
                try {
                  const saved = await saveSnapshotToFolder(db, (done, total) => setSnapBusy(`Backing up first: ${mb(done)} of ${mb(total)}…`))
                  if (!saved) return
                } catch (e) { fail('Backup failed, so nothing was restored', e); return }
                await runSnapshotRestore(file)
              }),
            },
            {
              text: 'Replace everything',
              style: 'destructive',
              onPress: () => void longTask('Restoring 0%…', true, () => runSnapshotRestore(file)),
            },
          ],
        )
        return
      }
      // a data-only backup is small: make sure it is a real file before the database is swapped
      let local = file
      if (!file.uri.startsWith('file:')) {
        local = new File(Paths.cache, 'picked-backup.db')
        if (local.exists) local.delete()
        await file.copy(local)
      }
      Alert.alert(
        'Restore this backup?',
        `“${name}” will REPLACE everything on this phone (plans, notes, progress). A safety copy is kept and used automatically if the restore fails.`,
        [
          { text: 'Cancel', style: 'cancel' },
          {
            text: 'Replace my data',
            style: 'destructive',
            onPress: () => {
              restoreAppDb(local, new File(Paths.cache, 'pre-restore.db'))
                .then(() => {
                  reloadDb()
                  Alert.alert('Restored', 'Your backup is back on this phone.')
                })
                .catch((e: unknown) => fail('Restore failed', e, '\n\nYour current data was left unchanged.'))
            },
          },
        ],
      )
    } catch (e) {
      fail('Restore failed', e)
    }
  }

  const changeBackupInterval = async (next: BackupInterval) => {
    setBackupInterval(next)
    try {
      await saveBackupInterval(db, next)
      if (next !== 'off' && !(await requestBackupNotificationPermission())) {
        Alert.alert('Notifications are off', 'You will still see a reminder on the Home screen. Allow notifications in system settings to get one outside the app too.')
      }
      await refreshBackupReminderSchedule(db)
    } catch (e) { fail('Could not save the reminder', e) }
    void loadBackup().catch(() => undefined)
  }
  const shareSample = async (kind: 'csv' | 'prompt') => {
    try {
      if (kind === 'csv') await shareTextFile('learning-tracker-sample.csv', SAMPLE_CSV, 'text/csv')
      else await shareTextFile('learning-tracker-llm-prompt.md', LLM_PROMPT, 'text/markdown')
    } catch (e) {
      Alert.alert('Couldn’t share', e instanceof Error ? e.message : String(e))
    }
  }

  const jump = (title: string) => scroller.current?.scrollTo({ y: Math.max(0, (sectionY.get(title) ?? 0) - space.sm), animated: true })
  return (
    <ScrollView ref={scroller} contentContainerStyle={{ padding: space.lg, gap: space.xl, paddingBottom: space.xl * 2 }}>
      {/* a long page: jump links instead of scrolling past everything */}
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: space.sm }} style={{ marginHorizontal: -space.lg, paddingHorizontal: space.lg, flexGrow: 0 }}>
        {SECTIONS.map((t) => (
          <Pressable key={t} onPress={() => jump(t)} accessibilityRole="link" accessibilityLabel={`Jump to ${t}`}
            style={({ pressed }) => ({ minHeight: 36, justifyContent: 'center', paddingHorizontal: 14, borderRadius: 999, borderWidth: 1, borderColor: c.border, backgroundColor: pressed ? c.chipOn : c.card })}>
            <Text style={{ color: c.text, fontWeight: '600', fontSize: 13 }}>{t}</Text>
          </Pressable>
        ))}
        <View style={{ width: space.lg }} />
      </ScrollView>
      <Section title="Appearance">
        <View style={{ gap: space.xs }}>
          <Text style={{ color: c.text, fontWeight: '600' }}>Design</Text>
          <View style={{ gap: space.sm }} accessibilityRole="radiogroup" accessibilityLabel="Design">
            {(Object.keys(DESIGNS) as Design[]).map((id) => {
              const on = p.design === id
              return (
                <Pressable key={id} onPress={() => p.set(db, 'design', id)} accessibilityRole="radio" accessibilityState={{ checked: on }}
                  accessibilityLabel={`${DESIGNS[id].label} design`}
                  style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.sm, borderRadius: radius.md, borderWidth: on ? 2 : 1, borderColor: on ? c.primary : c.border, backgroundColor: on ? c.chipOn : 'transparent' }}>
                  <DesignSwatch id={id} dark={scheme === 'dark'} accent={p.accent} />
                  <View style={{ flex: 1 }}>
                    <Text style={{ color: c.text, fontWeight: '700' }}>{DESIGNS[id].label}</Text>
                    <Text style={{ color: c.muted, fontSize: 12 }}>{DESIGNS[id].blurb}</Text>
                  </View>
                  {on ? <Ionicons name="checkmark-circle" size={22} color={c.primary} /> : null}
                </Pressable>
              )
            })}
          </View>
        </View>
        <Segmented<ThemeMode>
          label="Theme"
          value={p.theme}
          onChange={(v) => p.set(db, 'theme', v)}
          options={[
            { value: 'system', label: 'System', icon: 'phone-portrait-outline' },
            { value: 'light', label: 'Light', icon: 'sunny-outline' },
            { value: 'dark', label: 'Dark', icon: 'moon-outline' },
          ]}
        />
        {p.design !== 'classic' ? (
          <Text style={{ color: c.muted, fontSize: 13 }}>This design has its own colours.</Text>
        ) : (
        <View style={{ gap: space.xs }}>
          <Text style={{ color: c.text, fontWeight: '600' }}>Accent colour</Text>
          <View style={{ flexDirection: 'row', justifyContent: 'space-between' }} accessibilityRole="radiogroup">
            {(Object.keys(ACCENTS) as Accent[]).map((a) => {
              const on = p.accent === a
              const swatch = ACCENTS[a][scheme === 'dark' ? 'dark' : 'light'].primary
              return (
                <Pressable key={a} onPress={() => p.set(db, 'accent', a)} accessibilityRole="radio" accessibilityState={{ checked: on }}
                  accessibilityLabel={`${ACCENTS[a].label} accent`} style={{ alignItems: 'center', gap: 4, minWidth: 52 }}>
                  <View style={{ width: 44, height: 44, borderRadius: 22, backgroundColor: swatch, borderWidth: on ? 3 : 0, borderColor: c.text,
                    alignItems: 'center', justifyContent: 'center' }}>
                    {on ? <Ionicons name="checkmark" size={20} color={ACCENTS[a][scheme === 'dark' ? 'dark' : 'light'].primaryText} /> : null}
                  </View>
                  <Text style={{ color: on ? c.text : c.muted, fontSize: 12, fontWeight: on ? '700' : '400' }}>{ACCENTS[a].label}</Text>
                </Pressable>
              )
            })}
          </View>
        </View>
        )}
      </Section>

      <Section title="Reading">
        <Segmented<ReadingFont>
          label="Font"
          value={p.readingFont}
          onChange={(v) => p.set(db, 'readingFont', v)}
          options={[
            { value: 'sans', label: 'Sans' },
            { value: 'serif', label: 'Serif' },
            { value: 'mono', label: 'Mono' },
          ]}
        />
        <Segmented<number>
          label="Text size"
          value={p.textScale}
          onChange={(v) => p.set(db, 'textScale', v)}
          options={TEXT_SCALES.map((s) => ({ value: s, label: 'A', size: Math.round(15 * s), a11y: `${Math.round(s * 100)}% text size` }))}
        />
        <Segmented<number>
          label="Line spacing"
          value={p.lineHeight}
          onChange={(v) => p.set(db, 'lineHeight', v)}
          options={LINE_HEIGHTS.map((h, i) => ({ value: h, label: ['Compact', 'Comfortable', 'Airy'][i] }))}
        />
        <View style={{ gap: space.xs }}>
          <Text style={{ color: c.text, fontWeight: '600' }}>Reading background</Text>
          <View style={{ flexDirection: 'row', gap: space.md }} accessibilityRole="radiogroup">
            {BACKGROUNDS.map((b) => {
              const on = p.readingTheme === b.value
              return (
                <Pressable key={b.value} onPress={() => p.set(db, 'readingTheme', b.value)} accessibilityRole="radio"
                  accessibilityState={{ checked: on }} accessibilityLabel={`${b.label} background`} style={{ alignItems: 'center', gap: 4, flex: 1 }}>
                  <View style={{
                    width: 52, height: 52, borderRadius: 26, borderWidth: on ? 3 : 1, borderColor: on ? c.primary : c.border,
                    backgroundColor: b.value === 'auto' ? c.bg : b.swatch, alignItems: 'center', justifyContent: 'center',
                  }}>
                    <Text style={{ color: b.value === 'auto' ? c.text : b.ink, fontWeight: '700' }}>{b.value === 'auto' ? 'A' : 'Aa'}</Text>
                  </View>
                  <Text style={{ color: on ? c.text : c.muted, fontSize: 12, fontWeight: on ? '700' : '400' }}>{b.label}</Text>
                </Pressable>
              )
            })}
          </View>
        </View>
        <View style={{ height: 260, borderRadius: radius.md, overflow: 'hidden', borderWidth: 1, borderColor: c.border }}>
          <NoteView content={SAMPLE} format="MARKDOWN" names={[]} mode="preview" />
        </View>
      </Section>

      <Section title="Daily goal">
        <Segmented<number>
          label="Learning actions a day"
          value={p.dailyGoal}
          onChange={(v) => p.set(db, 'dailyGoal', v)}
          options={DAILY_GOALS.map((g) => ({ value: g, label: String(g) }))}
        />
        <Text style={{ color: c.muted, fontSize: 13 }}>Each ticked topic, review and flashcard counts as one action.</Text>
      </Section>

      <Section title="Reading reminder">
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
          <View style={{ flex: 1 }}>
            <Text style={{ color: c.text, fontWeight: '700' }}>Daily Short Read reminder</Text>
            <Text style={{ color: c.muted, fontSize: 12 }}>
              Suggests a random unread note of 15 minutes or less. Pauses when none are available.
            </Text>
          </View>
          <Switch
            value={reminder?.enabled ?? false}
            onValueChange={(enabled) => void toggleReminder(enabled)}
            disabled={!reminder || reminderBusy}
            trackColor={{ true: c.primary }}
            accessibilityLabel="Daily Short Read reminder"
          />
        </View>
        <Pressable
          onPress={openReminderTime}
          disabled={!reminder || reminderBusy}
          accessibilityRole="button"
          accessibilityLabel={`Choose reminder time, currently ${formatTime(reminder?.hour ?? 20, reminder?.minute ?? 0)}`}
          style={{ minHeight: 48, flexDirection: 'row', alignItems: 'center', gap: space.md, opacity: reminderBusy ? 0.5 : 1 }}
        >
          <Ionicons name="time-outline" size={20} color={c.primary} />
          <Text style={{ color: c.text, flex: 1, fontWeight: '600' }}>Reminder time</Text>
          <Text style={{ color: c.primary, fontWeight: '800' }}>{formatTime(reminder?.hour ?? 20, reminder?.minute ?? 0)}</Text>
          <Ionicons name="chevron-forward" size={18} color={c.faint} />
        </Pressable>
        {showReminderTime ? (
          <Modal transparent animationType="fade" visible onRequestClose={() => setShowReminderTime(false)}>
            <View style={{ flex: 1, justifyContent: 'center', padding: space.xl, backgroundColor: '#00000066' }}>
              <View style={{ backgroundColor: c.card, borderRadius: radius.card, borderWidth: 1, borderColor: c.border, padding: space.lg, gap: space.md }}>
                <Text style={{ color: c.text, fontSize: 18, fontWeight: '800' }}>Reminder time</Text>
                <Text style={{ color: c.muted, fontSize: 13 }}>Use 24-hour HH:MM format.</Text>
                <TextInput
                  value={reminderTimeDraft}
                  onChangeText={setReminderTimeDraft}
                  keyboardType="numbers-and-punctuation"
                  maxLength={5}
                  placeholder="20:00"
                  placeholderTextColor={c.faint}
                  accessibilityLabel="Reminder time in 24-hour format"
                  style={{ color: c.text, backgroundColor: c.bg, borderWidth: 1, borderColor: c.border, borderRadius: radius.md, padding: space.md, fontSize: 22, fontWeight: '700', textAlign: 'center' }}
                />
                <View style={{ flexDirection: 'row', justifyContent: 'flex-end', gap: space.sm }}>
                  <Pressable onPress={() => setShowReminderTime(false)} accessibilityRole="button" style={{ minHeight: 44, justifyContent: 'center', paddingHorizontal: space.md }}>
                    <Text style={{ color: c.muted, fontWeight: '700' }}>Cancel</Text>
                  </Pressable>
                  <Pressable onPress={saveReminderTime} accessibilityRole="button" style={{ minHeight: 44, justifyContent: 'center', paddingHorizontal: space.md }}>
                    <Text style={{ color: c.primary, fontWeight: '800' }}>Save</Text>
                  </Pressable>
                </View>
              </View>
            </View>
          </Modal>
        ) : null}
        <Text style={{ color: c.muted, fontSize: 12 }}>Uses local time. Android may deliver a little later.</Text>
      </Section>

      <Section title="Wake-up alarm">
        <AlarmLink variant="row" />
        <Text style={{ color: c.muted, fontSize: 12 }}>A study alarm you turn off by reading. Also on Home.</Text>
      </Section>

      <Section title="Privacy / App lock">
        <AppLockSettings />
      </Section>

      <Section title="Data">
        <Pressable onPress={() => void backup()} accessibilityRole="button"
          style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 44 }}>
          <Ionicons name="archive-outline" size={20} color={c.primary} />
          <View style={{ flex: 1 }}>
            <Text style={{ color: c.text, fontWeight: '600' }}>Back up data only</Text>
            <Text style={{ color: c.muted, fontSize: 12 }}>Small file: plans, notes, progress and saved articles (no books)</Text>
          </View>
          <Ionicons name="share-outline" size={18} color={c.faint} />
        </Pressable>
        <Pressable onPress={() => void snapshot()} disabled={!!snapBusy} accessibilityRole="button"
          style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 44 }}>
          <Ionicons name="cube-outline" size={20} color={c.primary} />
          <View style={{ flex: 1 }}>
            <Text style={{ color: c.text, fontWeight: '600' }}>{snapBusy ?? 'Full snapshot'}</Text>
            <Text style={{ color: c.muted, fontSize: 12 }}>Everything: data plus all books, audiobooks, covers and reading positions. Needs free space for a temporary copy</Text>
          </View>
          <Ionicons name="share-outline" size={18} color={c.faint} />
        </Pressable>
        {snapBusy && canCancel ? (
          <Pressable onPress={() => { cancelRef.current = true }} accessibilityRole="button" style={{ minHeight: 44, justifyContent: 'center' }}>
            <Text style={{ color: c.danger ?? c.primary, fontWeight: '700' }}>Cancel (nothing is changed)</Text>
          </Pressable>
        ) : null}
        <Pressable onPress={() => void saveToFolder(false)} disabled={!!snapBusy} accessibilityRole="button"
          style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 44, opacity: snapBusy ? 0.5 : 1 }}>
          <Ionicons name="folder-outline" size={20} color={c.primary} />
          <View style={{ flex: 1 }}>
            <Text style={{ color: c.text, fontWeight: '600' }}>Save snapshot to a folder</Text>
            <Text style={{ color: c.muted, fontSize: 12 }}>Writes the .tomo file straight into a folder you choose (Drive, SD card, Downloads) with no temporary copy</Text>
          </View>
        </Pressable>
        {folderSet ? (
          <Pressable onPress={() => void saveToFolder(true)} disabled={!!snapBusy} accessibilityRole="button" style={{ minHeight: 44, justifyContent: 'center', opacity: snapBusy ? 0.5 : 1 }}>
            <Text style={{ color: c.primary, fontWeight: '600' }}>Choose a different snapshot folder</Text>
          </Pressable>
        ) : null}
        <Text style={{ color: lastSnap ? c.muted : c.faint, fontSize: 13 }}>
          {lastSnap ? `Last snapshot: ${lastSnap.toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' })} (${ageLabel(lastSnap, new Date())})` : 'Last snapshot: never'}
        </Text>
        <Segmented
          label="Remind me to back up"
          value={backupInterval}
          options={[{ value: 'off', label: 'Off' }, { value: 'weekly', label: 'Weekly' }, { value: 'monthly', label: 'Monthly' }]}
          onChange={(v) => void changeBackupInterval(v)}
        />
        <Pressable onPress={() => void checkSnapshot()} disabled={!!snapBusy} accessibilityRole="button"
          style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 44, opacity: snapBusy ? 0.5 : 1 }}>
          <Ionicons name="shield-checkmark-outline" size={20} color={c.primary} />
          <View style={{ flex: 1 }}>
            <Text style={{ color: c.text, fontWeight: '600' }}>Check a snapshot file</Text>
            <Text style={{ color: c.muted, fontSize: 12 }}>Reads a .tomo file to the end and reports what is inside, without restoring it</Text>
          </View>
        </Pressable>
        <Pressable onPress={() => void restore()} disabled={!!snapBusy} accessibilityRole="button"
          style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 44, opacity: snapBusy ? 0.5 : 1 }}>
          <Ionicons name="download-outline" size={20} color={c.primary} />
          <View style={{ flex: 1 }}>
            <Text style={{ color: c.text, fontWeight: '600' }}>Restore from a backup</Text>
            <Text style={{ color: c.muted, fontSize: 12 }}>Pick a data backup (.db) or a full snapshot (.tomo); it replaces what is on this phone</Text>
          </View>
          <Ionicons name="folder-open-outline" size={18} color={c.faint} />
        </Pressable>
        <Pressable onPress={() => void shareSample('csv')} accessibilityRole="button"
          style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 44 }}>
          <Ionicons name="document-text-outline" size={20} color={c.primary} />
          <View style={{ flex: 1 }}>
            <Text style={{ color: c.text, fontWeight: '600' }}>Share sample CSV</Text>
            <Text style={{ color: c.muted, fontSize: 12 }}>A full example plan (all columns, notes, flashcards) to give to an LLM</Text>
          </View>
          <Ionicons name="share-outline" size={18} color={c.faint} />
        </Pressable>
        <Pressable onPress={() => void shareSample('prompt')} accessibilityRole="button"
          style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 44 }}>
          <Ionicons name="sparkles-outline" size={20} color={c.primary} />
          <View style={{ flex: 1 }}>
            <Text style={{ color: c.text, fontWeight: '600' }}>Share LLM prompt + sample</Text>
            <Text style={{ color: c.muted, fontSize: 12 }}>Instructions and the sample in one file: paste it into an LLM, name your subject, import the CSV it returns</Text>
          </View>
          <Ionicons name="share-outline" size={18} color={c.faint} />
        </Pressable>
        <Text style={{ color: c.muted, fontSize: 12 }}>To export one plan as CSV (for the desktop or Excel), open the plan → ⋯ → Export as CSV.</Text>
      </Section>

      <Section title="Sync">
        <Pressable onPress={() => router.push('/sync')} accessibilityRole="button"
          style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 44 }}>
          <Ionicons name="sync" size={20} color={c.primary} />
          <Text style={{ color: c.text, flex: 1, fontWeight: '600' }}>Phone ⇄ computer sync</Text>
          <Ionicons name="chevron-forward" size={18} color={c.faint} />
        </Pressable>
      </Section>

      <Text style={{ color: c.muted, textAlign: 'center', fontSize: 12 }}>
        Tomo {Constants.expoConfig?.version ?? ''} · your data stays on this phone and your computer
      </Text>
    </ScrollView>
  )
}

function formatTime(hour: number, minute: number): string {
  const date = new Date()
  date.setHours(hour, minute, 0, 0)
  return date.toLocaleTimeString(undefined, { hour: 'numeric', minute: '2-digit' })
}
