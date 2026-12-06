import { useState } from 'react'
import { Modal, Pressable, ScrollView, Text, TextInput, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { HL_COLORS, HL_SWATCH, MAX_HL_NOTE, type HlColor, type NoteHighlight } from '@/domain/highlights'
import { radius, space } from '@/ui/theme'
import type { Chrome } from '@/ui/readingChrome'

/** The pieces of highlighting that the note reader and (for flashcards) the book reader share. */

const oneLine = (s: string, max = 160) => {
  const t = s.replace(/\s+/g, ' ').trim()
  return t.length > max ? t.slice(0, max - 1) + '…' : t
}

function Swatches({ ui, value, onPick, size = 32 }: { ui: Chrome; value?: HlColor; onPick: (c: HlColor) => void; size?: number }) {
  return (
    <View style={{ flexDirection: 'row', gap: space.md }}>
      {HL_COLORS.map((c) => (
        <Pressable key={c} onPress={() => onPick(c)} hitSlop={6} accessibilityRole="button" accessibilityLabel={`Highlight ${c}`}
          accessibilityState={{ selected: value === c }}
          style={{ width: size, height: size, borderRadius: size / 2, backgroundColor: HL_SWATCH[c], borderWidth: value === c ? 3 : 1, borderColor: value === c ? ui.fg : ui.line }} />
      ))}
    </View>
  )
}

function Action({ ui, icon, label, onPress }: { ui: Chrome; icon: keyof typeof Ionicons.glyphMap; label: string; onPress: () => void }) {
  return (
    <Pressable onPress={onPress} accessibilityRole="button" accessibilityLabel={label} hitSlop={6} style={{ alignItems: 'center', gap: 2, minWidth: 64, paddingVertical: 4 }}>
      <Ionicons name={icon} size={22} color={ui.fg} />
      <Text style={{ color: ui.muted, fontSize: 11 }}>{label}</Text>
    </Pressable>
  )
}

/** Shown while text is selected in the page: pick a colour to highlight, add a note, make a flashcard, copy. */
export function SelectionBar({ ui, bottom, onColor, onNote, onFlashcard, onCopy }: {
  ui: Chrome
  bottom: number
  onColor: (c: HlColor) => void
  onNote: () => void
  onFlashcard: () => void
  onCopy: () => void
}) {
  return (
    <View style={{ position: 'absolute', left: space.md, right: space.md, bottom, gap: 8, paddingHorizontal: space.md, paddingVertical: 10, borderRadius: 16, backgroundColor: ui.panel, borderWidth: 1, borderColor: ui.line }}>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
        <Ionicons name="color-fill-outline" size={18} color={ui.muted} />
        <Text style={{ color: ui.fg, fontWeight: '700' }}>Highlight</Text>
        <View style={{ flex: 1, alignItems: 'flex-end' }}><Swatches ui={ui} onPick={onColor} /></View>
      </View>
      <View style={{ flexDirection: 'row', justifyContent: 'space-around' }}>
        <Action ui={ui} icon="create-outline" label="Add note" onPress={onNote} />
        <Action ui={ui} icon="albums-outline" label="Flashcard" onPress={onFlashcard} />
        <Action ui={ui} icon="copy-outline" label="Copy" onPress={onCopy} />
      </View>
    </View>
  )
}

/** One highlight: change its colour, write or edit a note, make a flashcard from it, delete it. */
export function HighlightEditor({ ui, highlight, onClose, onSave, onDelete, onFlashcard }: {
  ui: Chrome
  highlight: NoteHighlight | null
  onClose: () => void
  onSave: (id: string, patch: { color?: HlColor; note?: string | null }) => void
  onDelete: (id: string) => void
  onFlashcard: (text: string) => void
}) {
  const [note, setNote] = useState('')
  const [seen, setSeen] = useState({ id: highlight?.id, note: highlight?.note })
  if (seen.id !== highlight?.id || seen.note !== highlight?.note) {
    setSeen({ id: highlight?.id, note: highlight?.note })
    setNote(highlight?.note ?? '')
  }
  if (!highlight) return null
  const save = () => { onSave(highlight.id, { note: note.trim() || null }); onClose() }
  return (
    <Modal visible transparent animationType="fade" onRequestClose={onClose} statusBarTranslucent>
      <Pressable style={{ flex: 1, backgroundColor: '#00000060' }} onPress={onClose} accessibilityLabel="Close" />
      <View style={{ position: 'absolute', left: space.md, right: space.md, top: '12%', backgroundColor: ui.panel, borderRadius: 20, padding: space.lg, gap: space.sm }}>
        <Text style={{ color: ui.muted, fontSize: 11, fontWeight: '800', letterSpacing: 1.1 }}>HIGHLIGHT</Text>
        <Text style={{ color: ui.fg, fontSize: 14, fontStyle: 'italic', borderLeftWidth: 4, borderLeftColor: HL_SWATCH[highlight.color], paddingLeft: 10 }} numberOfLines={5}>
          {oneLine(highlight.text, 400)}
        </Text>
        <Swatches ui={ui} value={highlight.color} onPick={(c) => onSave(highlight.id, { color: c })} />
        <TextInput value={note} onChangeText={setNote} multiline maxLength={MAX_HL_NOTE} placeholder="Your note (optional)" placeholderTextColor={ui.muted}
          accessibilityLabel="Highlight note"
          style={{ minHeight: 70, maxHeight: 160, color: ui.fg, borderWidth: 1, borderColor: ui.line, borderRadius: 12, padding: 10, fontSize: 15, textAlignVertical: 'top' }} />
        <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }}>
          <View style={{ flexDirection: 'row' }}>
            <Action ui={ui} icon="albums-outline" label="Flashcard" onPress={() => { onClose(); onFlashcard(highlight.text) }} />
            <Action ui={ui} icon="trash-outline" label="Delete" onPress={() => { onDelete(highlight.id); onClose() }} />
          </View>
          <View style={{ flexDirection: 'row', gap: space.md, alignItems: 'center' }}>
            <Pressable onPress={onClose} accessibilityRole="button" style={{ padding: space.sm }}><Text style={{ color: ui.muted, fontWeight: '700' }}>Close</Text></Pressable>
            <Pressable onPress={save} accessibilityRole="button" style={{ paddingHorizontal: 16, paddingVertical: 8, borderRadius: 12, backgroundColor: ui.bar }}>
              <Text style={{ color: ui.bg, fontWeight: '800' }}>Save note</Text>
            </Pressable>
          </View>
        </View>
      </View>
    </Modal>
  )
}

/** All highlights of this note, in the order they were made; tap one to edit it. */
export function HighlightsList({ visible, ui, bottom, list, onClose, onOpen, onExport }: {
  visible: boolean
  ui: Chrome
  bottom: number
  list: NoteHighlight[]
  onClose: () => void
  onOpen: (h: NoteHighlight) => void
  onExport: () => void
}) {
  return (
    <Modal visible={visible} transparent animationType="slide" onRequestClose={onClose} statusBarTranslucent>
      <Pressable style={{ flex: 1, backgroundColor: '#00000040' }} onPress={onClose} accessibilityLabel="Close highlights" />
      <View style={{ maxHeight: '70%', backgroundColor: ui.panel, borderTopLeftRadius: 24, borderTopRightRadius: 24, padding: space.lg, paddingBottom: bottom + space.lg, gap: space.sm }}>
        <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }}>
          <Text style={{ color: ui.fg, fontSize: 18, fontWeight: '800' }}>Highlights{list.length ? ` (${list.length})` : ''}</Text>
          {list.length ? (
            <Pressable onPress={onExport} accessibilityRole="button" accessibilityLabel="Share highlights and notes" hitSlop={8} style={{ flexDirection: 'row', alignItems: 'center', gap: 6 }}>
              <Ionicons name="share-outline" size={18} color={ui.bar} />
              <Text style={{ color: ui.bar, fontWeight: '800' }}>Share</Text>
            </Pressable>
          ) : null}
        </View>
        {list.length === 0 ? (
          <Text style={{ color: ui.muted, paddingVertical: space.md }}>No highlights yet. Press and hold a word, drag to select, then pick a colour.</Text>
        ) : (
          <ScrollView>
            {list.map((h) => (
              <Pressable key={h.id} onPress={() => onOpen(h)} accessibilityRole="button" accessibilityLabel={`Highlight: ${oneLine(h.text, 80)}`}
                style={{ flexDirection: 'row', gap: 10, paddingVertical: 10, borderTopWidth: 1, borderTopColor: ui.line }}>
                <View style={{ width: 6, borderRadius: 3, backgroundColor: HL_SWATCH[h.color] }} />
                <View style={{ flex: 1, gap: 2 }}>
                  <Text style={{ color: ui.fg, fontSize: 14 }} numberOfLines={4}>{oneLine(h.text, 300)}</Text>
                  {h.note ? <Text style={{ color: ui.muted, fontSize: 13, fontStyle: 'italic' }} numberOfLines={3}>{h.note}</Text> : null}
                </View>
              </Pressable>
            ))}
          </ScrollView>
        )}
      </View>
    </Modal>
  )
}

/** Make a card: the selected text is the answer, you write the question. */
export function FlashcardDialog({ ui, answer, onClose, onSave }: {
  ui: Chrome
  /** the selected text (null: dialog closed) */
  answer: string | null
  onClose: () => void
  onSave: (question: string, answer: string) => void
}) {
  const [q, setQ] = useState('')
  const [a, setA] = useState('')
  const [seenAnswer, setSeenAnswer] = useState(answer)
  if (seenAnswer !== answer) {
    setSeenAnswer(answer)
    if (answer !== null) { setQ(''); setA(answer.replace(/\s+/g, ' ').trim()) }
  }
  if (answer === null) return null
  const ok = q.trim().length > 0 && a.trim().length > 0
  const input = { color: ui.fg, borderWidth: 1, borderColor: ui.line, borderRadius: 12, padding: 10, fontSize: 15, textAlignVertical: 'top' as const }
  return (
    <Modal visible transparent animationType="fade" onRequestClose={onClose} statusBarTranslucent>
      <Pressable style={{ flex: 1, backgroundColor: '#00000060' }} onPress={onClose} accessibilityLabel="Cancel flashcard" />
      <View style={{ position: 'absolute', left: space.md, right: space.md, top: '10%', backgroundColor: ui.panel, borderRadius: 20, padding: space.lg, gap: space.sm }}>
        <Text style={{ color: ui.muted, fontSize: 11, fontWeight: '800', letterSpacing: 1.1 }}>NEW FLASHCARD</Text>
        <Text style={{ color: ui.muted, fontSize: 12 }}>Question</Text>
        <TextInput value={q} onChangeText={setQ} autoFocus multiline placeholder="What do you want to recall?" placeholderTextColor={ui.muted}
          accessibilityLabel="Flashcard question" style={{ ...input, minHeight: 56, maxHeight: 120 }} />
        <Text style={{ color: ui.muted, fontSize: 12 }}>Answer (the text you selected)</Text>
        <TextInput value={a} onChangeText={setA} multiline accessibilityLabel="Flashcard answer" style={{ ...input, minHeight: 70, maxHeight: 160 }} />
        <View style={{ flexDirection: 'row', justifyContent: 'flex-end', gap: space.md }}>
          <Pressable onPress={onClose} accessibilityRole="button" style={{ padding: space.sm }}><Text style={{ color: ui.muted, fontWeight: '700' }}>Cancel</Text></Pressable>
          <Pressable onPress={() => ok && onSave(q, a)} disabled={!ok} accessibilityRole="button"
            style={{ paddingHorizontal: 16, paddingVertical: 8, borderRadius: radius.md, backgroundColor: ui.bar, opacity: ok ? 1 : 0.4 }}>
            <Text style={{ color: ui.bg, fontWeight: '800' }}>Add card</Text>
          </Pressable>
        </View>
      </View>
    </Modal>
  )
}
