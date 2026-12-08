import { useEffect, useState, type ReactNode } from 'react'
import { Modal, Pressable, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { useDb } from '@/db/DbProvider'
import { LINE_HEIGHTS, SPEECH_RATES, TEXT_SCALES, usePrefs, type Accent, type ReadingFont, type ReadingTheme } from '@/state/prefs'
import { listVoices, previewVoice, type VoiceChoice } from '@/platform/speech'
import { colorsFor, radius, space, SERIF, SERIF_TEXT } from '@/ui/theme'

/** Shared by the note reader and the book reader: page colours, the round icon button and the "Aa" sheet. */

export type Theme = Exclude<ReadingTheme, 'auto'>
export interface Chrome { bg: string; fg: string; muted: string; bar: string; line: string; panel: string }

/** Colours of the reader's controls on each reading background; the progress bar follows the accent. */
export function chromeFor(accent: Accent): Record<Theme, Chrome> {
  return {
    paper: { bg: '#ffffff', fg: '#1c1a17', muted: '#6b645a', bar: colorsFor(false, accent).primary, line: '#0000000f', panel: '#f7f5f0' },
    sepia: { bg: '#f6ecd9', fg: '#433422', muted: '#7a6650', bar: '#9c6a22', line: '#4334221a', panel: '#efe2c9' },
    night: { bg: '#15181b', fg: '#e6e9eb', muted: '#9ba4aa', bar: colorsFor(true, accent).primary, line: '#ffffff14', panel: '#1f2327' },
  }
}

export function IconButton({ name, label, onPress, disabled, color }: {
  name: keyof typeof Ionicons.glyphMap
  label: string
  onPress: () => void
  disabled?: boolean
  color: string
}) {
  return (
    <Pressable onPress={onPress} disabled={disabled} accessibilityState={{ disabled: !!disabled }} hitSlop={8} accessibilityRole="button" accessibilityLabel={label}
      style={{ width: 44, height: 44, borderRadius: 22, alignItems: 'center', justifyContent: 'center', opacity: disabled ? 0.3 : 1 }}>
      <Ionicons name={name} size={22} color={color} />
    </Pressable>
  )
}

/** Icon (or "Aa") with a short caption: the reader's bottom action bar. */
export function ActionButton({ name, text, label, caption, onPress, disabled, color }: {
  name?: keyof typeof Ionicons.glyphMap
  text?: string
  label: string
  caption?: string
  onPress: () => void
  disabled?: boolean
  color: string
}) {
  return (
    <Pressable onPress={onPress} disabled={disabled} accessibilityState={{ disabled: !!disabled }} accessibilityRole="button" accessibilityLabel={label}
      style={{ minWidth: 58, height: 52, borderRadius: 14, alignItems: 'center', justifyContent: 'center', gap: 2, opacity: disabled ? 0.3 : 1 }}>
      {name ? <Ionicons name={name} size={22} color={color} /> : <Text style={{ color, fontFamily: SERIF, fontSize: 20, lineHeight: 24 }}>{text}</Text>}
      <Text style={{ color, fontSize: 10 }} numberOfLines={1}>{caption ?? label}</Text>
    </Pressable>
  )
}

const FONTS: { value: ReadingFont; label: string; family: string | undefined }[] = [
  { value: 'serif', label: 'Serif', family: SERIF_TEXT },
  { value: 'sans', label: 'Sans', family: undefined },
  { value: 'mono', label: 'Mono', family: 'monospace' },
]
const THEMES: { value: Theme; label: string }[] = [
  { value: 'paper', label: 'Paper' },
  { value: 'sepia', label: 'Sepia' },
  { value: 'night', label: 'Night' },
]
const SPACING = ['Compact', 'Normal', 'Airy']

export function Segment({ ui, on, label, onPress, family }: { ui: Chrome; on: boolean; label: string; onPress: () => void; family?: string }) {
  return (
    <Pressable onPress={onPress} accessibilityRole="radio" accessibilityState={{ checked: on }}
      style={{ flex: 1, minHeight: 44, alignItems: 'center', justifyContent: 'center', borderRadius: radius.md, backgroundColor: on ? ui.bg : 'transparent', borderWidth: on ? 1.5 : 0, borderColor: ui.bar }}>
      <Text style={{ color: ui.fg, fontWeight: on ? '800' : '500', fontFamily: family }}>{label}</Text>
    </Pressable>
  )
}

export function Label({ ui, text }: { ui: Chrome; text: string }) {
  return <Text style={{ color: ui.muted, fontSize: 11, fontWeight: '800', letterSpacing: 1.1 }}>{text}</Text>
}

/** "Aa": text size, typeface, line spacing and page colour, in one sheet. */
export function ReadingPanel({ visible, onClose, ui, theme, bottom, extra, hideText }: { visible: boolean; onClose: () => void; ui: Chrome; theme: Theme; bottom: number; extra?: ReactNode; hideText?: boolean }) {
  const db = useDb()
  const prefs = usePrefs()
  const all = chromeFor(prefs.accent)
  const sizeIndex = Math.max(0, TEXT_SCALES.indexOf(prefs.textScale))
  const setSize = (i: number) => void prefs.set(db, 'textScale', TEXT_SCALES[Math.min(TEXT_SCALES.length - 1, Math.max(0, i))])

  return (
    <Modal visible={visible} transparent animationType="slide" onRequestClose={onClose} statusBarTranslucent>
      <Pressable style={{ flex: 1, backgroundColor: '#00000040' }} onPress={onClose} accessibilityLabel="Close settings" />
      <View style={{ backgroundColor: ui.panel, borderTopLeftRadius: 24, borderTopRightRadius: 24, padding: space.lg, paddingBottom: bottom + space.lg, gap: space.lg }}>
        <View style={{ alignSelf: 'center', width: 40, height: 4, borderRadius: 2, backgroundColor: ui.line }} />

        {hideText ? null : (
          <>
        <View style={{ gap: space.sm }}>
          <Label ui={ui} text="TEXT SIZE" />
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
            <Pressable onPress={() => setSize(sizeIndex - 1)} accessibilityRole="button" accessibilityLabel="Smaller text"
              style={{ width: 48, height: 44, borderRadius: radius.md, alignItems: 'center', justifyContent: 'center', backgroundColor: ui.bg }}>
              <Text style={{ color: ui.fg, fontFamily: SERIF, fontSize: 14 }}>A</Text>
            </Pressable>
            <View style={{ flex: 1, flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' }}>
              {TEXT_SCALES.map((s, i) => (
                <Pressable key={s} onPress={() => setSize(i)} hitSlop={8} accessibilityRole="radio" accessibilityState={{ checked: i === sizeIndex }} accessibilityLabel={`Text size ${i + 1}`}>
                  <View style={{ width: i === sizeIndex ? 14 : 8, height: i === sizeIndex ? 14 : 8, borderRadius: 7, backgroundColor: i <= sizeIndex ? ui.bar : ui.line }} />
                </Pressable>
              ))}
            </View>
            <Pressable onPress={() => setSize(sizeIndex + 1)} accessibilityRole="button" accessibilityLabel="Larger text"
              style={{ width: 48, height: 44, borderRadius: radius.md, alignItems: 'center', justifyContent: 'center', backgroundColor: ui.bg }}>
              <Text style={{ color: ui.fg, fontFamily: SERIF, fontSize: 22 }}>A</Text>
            </Pressable>
          </View>
        </View>

        <View style={{ gap: space.sm }}>
          <Label ui={ui} text="TYPEFACE" />
          <View style={{ flexDirection: 'row', gap: space.xs }} accessibilityRole="radiogroup">
            {FONTS.map((f) => (
              <Segment ui={ui} key={f.value} on={prefs.readingFont === f.value} label={f.label} family={f.family} onPress={() => void prefs.set(db, 'readingFont', f.value)} />
            ))}
          </View>
        </View>

        <View style={{ gap: space.sm }}>
          <Label ui={ui} text="LINE SPACING" />
          <View style={{ flexDirection: 'row', gap: space.xs }} accessibilityRole="radiogroup">
            {LINE_HEIGHTS.map((h, i) => (
              <Segment ui={ui} key={h} on={prefs.lineHeight === h} label={SPACING[i] ?? String(h)} onPress={() => void prefs.set(db, 'lineHeight', h)} />
            ))}
          </View>
        </View>

          </>
        )}

        <View style={{ gap: space.sm }}>
          <Label ui={ui} text="READ ALOUD SPEED" />
          <View style={{ flexDirection: 'row', gap: space.xs }} accessibilityRole="radiogroup">
            {SPEECH_RATES.map((r) => (
              <Segment ui={ui} key={r} on={prefs.speechRate === r} label={`${r}×`} onPress={() => void prefs.set(db, 'speechRate', r)} />
            ))}
          </View>
        </View>

        <VoicePicker ui={ui} />

        {extra}

        <View style={{ gap: space.sm }}>
          <Label ui={ui} text="PAGE" />
          <View style={{ flexDirection: 'row', gap: space.md }} accessibilityRole="radiogroup">
            {THEMES.map((t) => {
              const on = theme === t.value
              return (
                <Pressable key={t.value} onPress={() => void prefs.set(db, 'readingTheme', t.value)} accessibilityRole="radio" accessibilityState={{ checked: on }}
                  style={{ flex: 1, alignItems: 'center', gap: 6 }}>
                  <View style={{ width: '100%', height: 52, borderRadius: radius.md, backgroundColor: all[t.value].bg, borderWidth: on ? 2 : 1, borderColor: on ? ui.bar : ui.line, alignItems: 'center', justifyContent: 'center' }}>
                    <Text style={{ color: all[t.value].fg, fontFamily: SERIF, fontSize: 18 }}>Aa</Text>
                  </View>
                  <Text style={{ color: ui.fg, fontSize: 12, fontWeight: on ? '800' : '500' }}>{t.label}</Text>
                </Pressable>
              )
            })}
          </View>
          <Pressable onPress={() => void prefs.set(db, 'readingTheme', 'auto')} accessibilityRole="checkbox" accessibilityState={{ checked: prefs.readingTheme === 'auto' }}
            style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm, paddingVertical: space.xs }}>
            <Ionicons name={prefs.readingTheme === 'auto' ? 'checkbox' : 'square-outline'} size={20} color={ui.bar} />
            <Text style={{ color: ui.fg }}>Match the phone (paper by day, night when dark)</Text>
          </Pressable>
        </View>
      </View>
    </Modal>
  )
}

/** Read-aloud voice choice: "Default" plus the installed voices, one per row; tapping one selects it and plays a sample. */
function VoicePicker({ ui }: { ui: Chrome }) {
  const db = useDb()
  const prefs = usePrefs()
  const [voices, setVoices] = useState<VoiceChoice[]>([])
  useEffect(() => {
    let live = true
    void listVoices().then((v) => { if (live) setVoices(v) })
    return () => { live = false }
  }, [])
  if (voices.length === 0) return null
  const choose = (id: string) => {
    void prefs.set(db, 'speechVoice', id)
    previewVoice(id, prefs.speechRate)
  }
  // "en-us-x-sfg-network" is not a name a person can choose by: label them "EN-US · Voice 2 (online)"
  const seen: Record<string, number> = {}
  const rows = voices.map((v) => {
    const lang = v.language.replace('_', '-').toUpperCase()
    seen[lang] = (seen[lang] ?? 0) + 1
    return { id: v.id, label: `${lang} · Voice ${seen[lang]}${/network/i.test(v.id) ? ' · online' : ''}` }
  })
  const row = (id: string, label: string) => {
    const on = prefs.speechVoice === id
    return (
      <Pressable key={id || 'default'} onPress={() => choose(id)} accessibilityRole="radio" accessibilityState={{ checked: on }} accessibilityLabel={label}
        style={{ minHeight: 44, flexDirection: 'row', alignItems: 'center', gap: space.sm, paddingHorizontal: space.md, borderRadius: radius.md, backgroundColor: on ? ui.bg : 'transparent', borderWidth: on ? 1.5 : 0, borderColor: ui.bar }}>
        <Ionicons name={on ? 'radio-button-on' : 'radio-button-off'} size={18} color={on ? ui.bar : ui.muted} />
        <Text style={{ color: ui.fg, fontWeight: on ? '800' : '500', flexShrink: 1 }}>{label}</Text>
        <Ionicons name="volume-medium-outline" size={16} color={ui.muted} style={{ marginLeft: 'auto' }} />
      </Pressable>
    )
  }
  return (
    <View style={{ gap: space.sm }}>
      <Label ui={ui} text="READ ALOUD VOICE" />
      <View style={{ gap: 2 }} accessibilityRole="radiogroup">
        {row('', 'Phone default')}
        {rows.slice(0, 8).map((r) => row(r.id, r.label))}
      </View>
    </View>
  )
}
