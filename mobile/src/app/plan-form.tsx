import { useEffect, useRef, useState, type ComponentRef } from 'react'
import { Alert, Keyboard, KeyboardAvoidingView, Platform, Pressable, ScrollView, Text, TextInput, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, Stack, useLocalSearchParams } from 'expo-router'
import { useDb } from '@/db/DbProvider'
import { getPlan } from '@/data/plans'
import { createPlan, StaleError, updatePlan } from '@/data/structure'
import { formatDay, today } from '@/domain/dates'
import { DatePickerSheet, dayLabel } from '@/ui/DatePickerSheet'
import { PLAN_TAGS, TAG_LABEL, type PlanTag } from '@/domain/planTags'
import type { PlanStatus } from '@/domain/types'
import { useDataVersion } from '@/state/stores'
import { Button, Chip, ErrorText, Loading } from '@/ui/components'
import { radius, space, useColors } from '@/ui/theme'

function monthsFromNow(n: number): string {
  const d = new Date()
  const day = d.getDate()
  d.setDate(1) // so a 31st never rolls into the month after the one we want
  d.setMonth(d.getMonth() + n)
  d.setDate(Math.min(day, new Date(d.getFullYear(), d.getMonth() + 1, 0).getDate()))
  return formatDay(d)
}

/** New plan, or edit name, description and target date (`id` param). */
export default function PlanForm() {
  const { id } = useLocalSearchParams<{ id?: string }>()
  const editing = !!id
  const db = useDb()
  const c = useColors()
  const bump = useDataVersion((s) => s.bump)
  const [loaded, setLoaded] = useState(!editing)
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [targetDate, setTargetDate] = useState('')
  const [tag, setTag] = useState<PlanTag | null>(null)
  const [status, setStatus] = useState<PlanStatus>('ACTIVE')
  const [version, setVersion] = useState(0)
  const [busy, setBusy] = useState(false)
  const [picking, setPicking] = useState(false)
  const descriptionRef = useRef<ComponentRef<typeof TextInput>>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!editing) return
    let active = true
    getPlan(db, Number(id)).then((p) => {
      if (!active) return
      if (!p) return setError('This plan no longer exists.')
      setName(p.name)
      setDescription(p.description ?? '')
      setTargetDate(p.targetDate ?? '')
      setTag(p.tag)
      setStatus(p.status)
      setVersion(p.version)
      setLoaded(true)
    }).catch((e: unknown) => {
      if (!active) return
      setError(e instanceof Error ? e.message : String(e))
    })
    return () => {
      active = false
    }
  }, [db, editing, id])

  const save = async () => {
    setBusy(true)
    setError(null)
    try {
      const input = { name, description, targetDate: targetDate.trim() || null, tag }
      if (editing) {
        await updatePlan(db, Number(id), { ...input, status, version })
        bump()
        router.back()
      } else {
        const newId = await createPlan(db, input)
        bump()
        router.replace({ pathname: '/plan/[id]', params: { id: String(newId) } })
      }
    } catch (e) {
      if (e instanceof StaleError) Alert.alert('Changed meanwhile', e.message)
      else setError(e instanceof Error ? e.message : String(e))
    } finally {
      setBusy(false)
    }
  }

  if (!loaded) return error ? <View style={{ flex: 1, backgroundColor: c.bg, padding: space.lg, gap: space.lg }}><ErrorText message={error} /><Button title="Go back" kind="secondary" onPress={() => router.back()} /></View> : <Loading />
  const input = { borderWidth: 1, borderColor: c.border, borderRadius: radius.md, padding: space.md, color: c.text, backgroundColor: c.card, fontSize: 16 }
  const label = { color: c.muted, fontSize: 13 }

  return (
    <KeyboardAvoidingView style={{ flex: 1, backgroundColor: c.bg }} behavior={Platform.OS === 'ios' ? 'padding' : 'height'}>
      <Stack.Screen options={{ title: editing ? 'Edit plan' : 'New plan' }} />
      <ScrollView contentContainerStyle={{ padding: space.lg, gap: space.lg }} keyboardShouldPersistTaps="handled">
        <View style={{ gap: space.xs }}>
          <Text style={label}>Name</Text>
          <TextInput value={name} onChangeText={setName} autoFocus={!editing} maxLength={200} style={input} accessibilityLabel="Plan name"
            placeholder="e.g. Kubernetes" placeholderTextColor={c.faint} returnKeyType="next" submitBehavior="submit"
            onSubmitEditing={() => descriptionRef.current?.focus()} />
        </View>
        <View style={{ gap: space.xs }}>
          <Text style={label}>Description (optional)</Text>
          <TextInput ref={descriptionRef} value={description} onChangeText={setDescription} multiline maxLength={4000} textAlignVertical="top"
            style={[input, { minHeight: 80 }]} accessibilityLabel="Description" />
        </View>
        <View style={{ gap: space.xs }}>
          <Text style={label}>Finish by (optional)</Text>
          <Pressable onPress={() => { Keyboard.dismiss(); setPicking(true) }} accessibilityRole="button"
            accessibilityLabel={targetDate ? `Finish by ${dayLabel(targetDate)}. Change the date` : 'Pick a finish date'}
            style={[input, { flexDirection: 'row', alignItems: 'center', gap: space.sm }]}>
            <Ionicons name="calendar-outline" size={18} color={c.muted} />
            <Text style={{ flex: 1, color: targetDate ? c.text : c.faint, fontSize: 16 }}>{targetDate ? dayLabel(targetDate) : 'Pick a date'}</Text>
            <Ionicons name="chevron-down" size={16} color={c.muted} />
          </Pressable>
          <DatePickerSheet key={targetDate} visible={picking} value={targetDate} min={today()} onPick={setTargetDate} onClose={() => setPicking(false)} />
          <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: space.sm }}>
            {[1, 3, 6].map((m) => (
              <Chip key={m} label={`+${m} month${m === 1 ? '' : 's'}`} on={targetDate === monthsFromNow(m)} onPress={() => setTargetDate(monthsFromNow(m))} />
            ))}
            <Chip label="No date" on={!targetDate.trim()} onPress={() => setTargetDate('')} />
          </View>
          <Text style={{ color: c.muted, fontSize: 12 }}>With a date, the plan shows whether your pace will finish it on time.</Text>
        </View>
        <View style={{ gap: space.xs }}>
          <Text style={label}>Subject</Text>
          <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: space.sm }}>
            <Chip label="Auto" on={tag === null} onPress={() => setTag(null)} />
            {PLAN_TAGS.map((t) => (
              <Chip key={t} label={TAG_LABEL[t]} on={tag === t} onPress={() => setTag(t)} />
            ))}
          </View>
          <Text style={{ color: c.muted, fontSize: 12 }}>Auto guesses from the name</Text>
        </View>
        <ErrorText message={error} />
      </ScrollView>
      {/* stays above the keyboard, so the form can always be finished */}
      <View style={{ paddingHorizontal: space.lg, paddingTop: space.sm, paddingBottom: space.lg, borderTopWidth: 1, borderTopColor: c.border, backgroundColor: c.bg }}>
        <Button title={editing ? 'Save' : 'Create plan'} onPress={save} busy={busy} disabled={!name.trim()} />
      </View>
    </KeyboardAvoidingView>
  )
}
