import { useState } from 'react'
import { Alert, Pressable, ScrollView, Text, View } from 'react-native'
import { router } from 'expo-router'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { useDb } from '@/db/DbProvider'
import { dueCards, retireCard, reviewCard, type DueCard } from '@/data/flashcards'
import { NoteView } from '@/note/NoteView'
import { useDataVersion } from '@/state/stores'
import { useQuery } from '@/state/useQuery'
import { Button, Card, EmptyState, ErrorText, Loading } from '@/ui/components'
import { space, useColors } from '@/ui/theme'
import { StatusBarShade } from '@/ui/dashboard'

/**
 * Flashcard study: due cards from every active plan, one at a time. Cards come from "Q: / A:"
 * lines in notes; Remembered spaces them out (1, 3, 7, 14, 30, 60, 120 days), Forgot brings
 * them back today.
 */
export default function CardsScreen() {
  const db = useDb()
  const c = useColors()
  const insets = useSafeAreaInsets()
  const bump = useDataVersion((s) => s.bump)
  const { data, error } = useQuery((d) => dueCards(d), 'cards')
  const [shown, setShown] = useState(false)
  const [busy, setBusy] = useState(false)
  const [doneCount, setDoneCount] = useState(0)

  if (!data) return error ? <ErrorText message={error} /> : <Loading />
  const card: DueCard | undefined = data[0]

  const answer = async (remembered: boolean) => {
    if (!card) return
    setBusy(true)
    try {
      await reviewCard(db, card.id, remembered)
      setShown(false)
      setDoneCount((n) => n + 1)
      bump() // reloads: the next due card comes first (a forgotten one goes to the back of today's queue)
    } finally {
      setBusy(false)
    }
  }

  const retireCurrent = async () => {
    if (!card) return
    setBusy(true)
    try {
      await retireCard(db, card.id)
      setShown(false)
      bump()
    } catch (e) {
      Alert.alert('Could not retire card', e instanceof Error ? e.message : String(e))
    } finally {
      setBusy(false)
    }
  }

  const retire = () => {
    if (!card) return
    Alert.alert(
      'Stop reviewing this card?',
      'It will no longer appear in your flashcard queue on this phone.',
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: "Don't show again",
          style: 'destructive',
          onPress: () => void retireCurrent(),
        },
      ],
    )
  }

  if (!card) {
    return (
      <EmptyState
        title={doneCount ? `Done: ${doneCount} card${doneCount === 1 ? '' : 's'} reviewed` : 'No flashcards due'}
        message={doneCount
          ? 'Nice work. Cards will appear here again when they are due.'
          : 'Add these lines to a topic note to make a flashcard:\nQ: What does JVM do?\nA: Runs Java bytecode.'}
        action={!doneCount ? <Button title="Browse plans" onPress={() => router.push('/plans')} /> : undefined}
      />
    )
  }

  return (
    <View style={{ flex: 1 }}>
      <ScrollView contentContainerStyle={{ padding: space.lg, paddingTop: insets.top + space.md, gap: space.lg, flexGrow: 1 }}>
        <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }}>
          <Text style={{ color: c.text, fontSize: 24, fontWeight: '800' }}>Flashcards</Text>
          <Text style={{ color: c.primary, fontSize: 13, fontWeight: '700', backgroundColor: c.chipOn, borderRadius: 999, paddingHorizontal: space.md, paddingVertical: space.xs }}>
            {data.length} due{doneCount ? ` · ${doneCount} done` : ''}
          </Text>
        </View>
        <Card style={{ gap: space.lg, padding: space.xl }}>
          <Pressable onPress={() => router.push({ pathname: '/item/[id]', params: { id: String(card.itemId) } })} accessibilityRole="link">
            <Text style={{ color: c.primary, fontSize: 12, fontWeight: '700' }}>
              {card.planName} › {card.itemName}
            </Text>
          </Pressable>
          <Text selectable style={{ color: c.text, fontSize: 22, lineHeight: 30, fontWeight: '700' }}>{card.question}</Text>
          {shown ? (
            <View style={{ borderTopColor: c.border, borderTopWidth: 1, paddingTop: space.md }}>
              {/* answers are Markdown in Markdown notes; HTML notes' answers are plain lines */}
              <NoteView content={card.answer} format="MARKDOWN" names={[]} />
            </View>
          ) : null}
        </Card>
        <View style={{ flex: 1 }} />
        {shown ? (
          <View style={{ flexDirection: 'row', gap: space.sm }}>
            <Button style={{ flex: 1 }} kind="secondary" title="Forgot" busy={busy} onPress={() => answer(false)} />
            <Button style={{ flex: 1 }} title="Remembered" busy={busy} onPress={() => answer(true)} />
          </View>
        ) : (
          <Button title="Show answer" onPress={() => setShown(true)} />
        )}
        <Button kind="secondary" title="Don't show again" onPress={retire} busy={busy} />
      </ScrollView>
      <StatusBarShade />
    </View>
  )
}
