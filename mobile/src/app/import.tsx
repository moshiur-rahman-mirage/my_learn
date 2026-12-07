import Ionicons from '@expo/vector-icons/Ionicons'
import * as DocumentPicker from 'expo-document-picker'
import { File } from 'expo-file-system'
import { router, Stack, useLocalSearchParams } from 'expo-router'
import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { Alert, KeyboardAvoidingView, Platform, Pressable, ScrollView, Text, TextInput, View } from 'react-native'
import { useDb } from '@/db/DbProvider'
import { confirmImport, previewImport, type ImportPreview, type ImportTarget } from '@/data/importer'
import { listPlans } from '@/data/plans'
import type { ColumnRole, ImportNode, SheetData } from '@/domain/importParser'
import { readCsvText, readSpreadsheet } from '@/domain/spreadsheet'
import type { Plan } from '@/domain/types'
import { useDataVersion } from '@/state/stores'
import { ActionSheet, type SheetAction } from '@/ui/ActionSheet'
import { Button, Card, Chip, ErrorText } from '@/ui/components'
import { radius, space, useColors } from '@/ui/theme'

/**
 * Import a roadmap from CSV / Excel (.xlsx) or pasted text: the phone version of the desktop's
 * Import page. Same columns, same preview (mapping, errors, warnings, duplicate check), and the
 * same rule: import only adds, it never changes existing content.
 */

type TargetKind = 'new' | 'existing' | 'allSheets'
type Source = 'file' | 'paste'

const PASTED = 'pasted.csv'
const MAX_BYTES = 10 * 1024 * 1024
const TREE_ROWS = 300

const ROLES: { value: ColumnRole; label: string }[] = [
  { value: 'LEVEL', label: 'Hierarchy level / name' },
  { value: 'DEPTH', label: 'Level number (1, 2, 3…)' },
  { value: 'DESCRIPTION', label: 'Description' },
  { value: 'PRIORITY', label: 'Priority' },
  { value: 'COMPLETED', label: 'Completed' },
  { value: 'NOTE', label: 'Note (Markdown / rich text)' },
  { value: 'NOTE_FORMAT', label: 'Note format' },
  { value: 'TYPE', label: 'Type (module/topic)' },
  { value: 'ID', label: 'Id (from an export)' },
  { value: 'IGNORE', label: 'Ignore' },
]

const COLUMNS_HELP: [string, string][] = [
  ['level', 'Required. 1 = top level, 2 = inside the row above it with level 1, and so on.'],
  ['type', 'MODULE (a group) or TOPIC. Leave empty: rows with sub-rows become modules.'],
  ['name', 'Required. The title of the module or topic.'],
  ['description', 'Optional. What to learn, notes, links.'],
  ['priority', 'Optional. MUST, SHOULD or NICE.'],
  ['completed', 'Optional. TRUE if already done (topics without sub-rows only).'],
  ['content', 'Optional. The topic’s note in Markdown. Multi-line text goes in one cell wrapped in double quotes, with " written as "".'],
  ['note_format', 'Optional. MARKDOWN or HTML; detected when empty.'],
]

const EXAMPLE = 'level,type,name,priority,completed,content\n1,MODULE,Spring Core,MUST,,\n2,TOPIC,Dependency injection,MUST,TRUE,"# DI\n\n- constructor injection"\n2,TOPIC,Bean scopes,SHOULD,,'

function flatten(nodes: ImportNode[], depth = 0, out: { node: ImportNode; depth: number }[] = []) {
  for (const n of nodes) {
    if (out.length >= TREE_ROWS) break
    out.push({ node: n, depth })
    flatten(n.children, depth + 1, out)
  }
  return out
}

function suggestedName(p: ImportPreview): string {
  if (p.sheets.length > 1) return p.sheet
  if (p.fileName === PASTED) return p.tree.length === 1 ? p.tree[0].name : 'Pasted plan'
  return p.fileName.replace(/\.[^.]+$/, '')
}

export default function ImportScreen() {
  const params = useLocalSearchParams<{ planId?: string }>()
  const db = useDb()
  const c = useColors()
  const bump = useDataVersion((s) => s.bump)

  const [plans, setPlans] = useState<Plan[]>([])
  const [target, setTarget] = useState<TargetKind>(params.planId ? 'existing' : 'new')
  const [planId, setPlanId] = useState<number | null>(params.planId ? Number(params.planId) : null)
  const [newPlanName, setNewPlanName] = useState('')
  const lastSuggested = useRef('')
  const [source, setSource] = useState<Source>('file')
  const [pasteText, setPasteText] = useState('')
  const [file, setFile] = useState<{ name: string; sheets: SheetData[] } | null>(null)
  const [sheet, setSheet] = useState<string | null>(null)
  const [headerRow, setHeaderRow] = useState('')
  const [roles, setRoles] = useState<ColumnRole[] | null>(null)
  const [preview, setPreview] = useState<ImportPreview | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [reading, setReading] = useState(false)
  const [importing, setImporting] = useState(false)
  const [allowDuplicate, setAllowDuplicate] = useState(false)
  const [allWarnings, setAllWarnings] = useState(false)
  const [showHelp, setShowHelp] = useState(false)
  const [sheetMenu, setSheetMenu] = useState<{ title: string; actions: SheetAction[] } | null>(null)

  useEffect(() => {
    listPlans(db).then(setPlans).catch(() => setPlans([]))
  }, [db])

  const resetMapping = () => {
    setSheet(null)
    setHeaderRow('')
    setRoles(null)
    setAllowDuplicate(false)
  }

  // --- preview: re-run whenever the input or the mapping changes ---------------------------------
  const runPreview = useCallback(async (input: { name: string; sheets: SheetData[] } | null, opts: { sheet: string | null; headerRow: string; roles: ColumnRole[] | null }) => {
    if (!input) {
      setPreview(null)
      return
    }
    setError(null)
    try {
      const hr = Number(opts.headerRow)
      const p = await previewImport(db, input.name, input.sheets, {
        sheet: opts.sheet, headerRow: opts.headerRow.trim() && hr > 0 ? hr : null, columnRoles: opts.roles,
      })
      setPreview(p)
      if (!opts.sheet) setSheet(p.sheet)
      if (!opts.headerRow.trim() && p.headerRow > 0) setHeaderRow(String(p.headerRow))
      setNewPlanName((current) => {
        if (current && current !== lastSuggested.current) return current
        lastSuggested.current = suggestedName(p)
        return lastSuggested.current
      })
    } catch (e) {
      setPreview(null)
      setError(e instanceof Error ? e.message : String(e))
    }
  }, [db])

  // pasted text: read like a CSV file, 400 ms after typing stops
  useEffect(() => {
    if (source !== 'paste') return
    const t = setTimeout(() => {
      const text = pasteText.trim()
      resetMapping()
      const input = text ? { name: PASTED, sheets: [readCsvText('pasted', text + '\n')] } : null
      setFile(input)
      void runPreview(input, { sheet: null, headerRow: '', roles: null })
    }, 400)
    return () => clearTimeout(t)
  }, [pasteText, source, runPreview])

  const switchSource = (s: Source) => {
    if (s === source) return
    setSource(s)
    setFile(null)
    setPreview(null)
    setError(null)
    resetMapping()
  }

  const chooseFile = async () => {
    setError(null)
    try {
      const picked = await DocumentPicker.getDocumentAsync({ type: '*/*', copyToCacheDirectory: true, multiple: false })
      if (picked.canceled || !picked.assets?.length) return
      const asset = picked.assets[0]
      const name = asset.name ?? 'file.csv'
      if (!/\.(csv|txt|xlsx)$/i.test(name)) throw new Error('Choose a .csv or .xlsx file.')
      if ((asset.size ?? 0) > MAX_BYTES) throw new Error('The file is larger than 10 MB.')
      setReading(true)
      const bytes = new Uint8Array(await new File(asset.uri).arrayBuffer())
      const input = { name, sheets: readSpreadsheet(name, bytes) }
      resetMapping()
      setFile(input)
      await runPreview(input, { sheet: null, headerRow: '', roles: null })
    } catch (e) {
      setFile(null)
      setPreview(null)
      setError(e instanceof Error ? e.message : String(e))
    } finally {
      setReading(false)
    }
  }

  const changeSheet = (name: string) => {
    setSheet(name)
    setHeaderRow('')
    setRoles(null)
    void runPreview(file, { sheet: name, headerRow: '', roles: null })
  }
  const applyHeaderRow = () => {
    setRoles(null) // re-detect the columns for the new header row
    void runPreview(file, { sheet, headerRow, roles: null })
  }
  const setRole = (index: number, role: ColumnRole) => {
    const next = [...(roles ?? preview!.columns.map((col) => col.role))]
    next[index] = role
    setRoles(next)
    void runPreview(file, { sheet, headerRow, roles: next })
  }
  const pickRole = (index: number, header: string) =>
    setSheetMenu({
      title: `Column ${String.fromCharCode(65 + (index % 26))}${header ? ` · ${header}` : ''}: use as`,
      actions: ROLES.map((r) => ({ label: r.label, icon: 'pricetag-outline', onPress: () => setRole(index, r.value) })),
    })

  const canConfirm = !!preview?.canImport && (!preview.duplicateOf || allowDuplicate) && (target !== 'existing' || planId !== null) && !importing

  const doImport = async () => {
    if (!file || !preview || !canConfirm) return
    setImporting(true)
    try {
      // the header row the preview was built with, not a number typed but never applied
      const hr = preview.headerRow
      const t: ImportTarget = target === 'existing' ? { kind: 'existing', planId: planId! } : target === 'allSheets' ? { kind: 'allSheets' } : { kind: 'new', name: newPlanName }
      const result = await confirmImport(db, file.name, file.sheets, { sheet, headerRow: hr > 0 ? hr : null, columnRoles: roles }, t, allowDuplicate)
      bump()
      const total = result.reduce((s, p) => s + p.itemsCreated, 0)
      Alert.alert('Imported', `${total} items into ${result.map((p) => `“${p.planName}”`).join(', ')}. They go to your computer with the next sync.`)
      if (result.length === 1) router.replace({ pathname: '/plan/[id]', params: { id: String(result[0].planId) } })
      else router.back()
    } catch (e) {
      Alert.alert('Couldn’t import', e instanceof Error ? e.message : String(e))
    } finally {
      setImporting(false)
    }
  }

  const tree = useMemo(() => (preview ? flatten(preview.tree) : []), [preview])
  const totalNodes = preview ? preview.stats.modules + preview.stats.topics : 0
  const warnings = preview ? (allWarnings ? preview.warnings : preview.warnings.slice(0, 5)) : []

  const input = { borderWidth: 1, borderColor: c.border, borderRadius: radius.md, padding: space.md, color: c.text, backgroundColor: c.card, fontSize: 15 }
  const label = { color: c.muted, fontSize: 13 }
  const h2 = { color: c.text, fontSize: 15, fontWeight: '700' as const }
  const statChip = (text: string) => (
    <View key={text} style={{ backgroundColor: c.track, borderRadius: radius.pill, paddingHorizontal: space.md, paddingVertical: 4 }}>
      <Text style={{ color: c.text, fontSize: 12 }}>{text}</Text>
    </View>
  )

  return (
    <KeyboardAvoidingView style={{ flex: 1, backgroundColor: c.bg }} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
      <Stack.Screen options={{ title: 'Import a roadmap' }} />
      <ActionSheet visible={sheetMenu !== null} onClose={() => setSheetMenu(null)} title={sheetMenu?.title} actions={sheetMenu?.actions ?? []} />
      <ScrollView contentContainerStyle={{ padding: space.lg, gap: space.lg, paddingBottom: 120 }} keyboardShouldPersistTaps="handled">
        <Text style={{ color: c.muted, fontSize: 14 }}>
          CSV or Excel (.xlsx). Hierarchy, descriptions, priorities, ticks and notes are kept. Existing content is never changed.
        </Text>

        {/* template help */}
        <Card style={{ gap: space.sm }}>
          <Pressable onPress={() => setShowHelp((v) => !v)} accessibilityRole="button" style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }}>
            <Text style={h2}>How to fill in the columns</Text>
            <Ionicons name={showHelp ? 'chevron-up' : 'chevron-down'} size={18} color={c.muted} />
          </Pressable>
          {showHelp ? (
            <View style={{ gap: space.sm }}>
              {COLUMNS_HELP.map(([name, help]) => (
                <View key={name} style={{ flexDirection: 'row', gap: space.sm }}>
                  <Text style={{ color: c.text, fontFamily: 'monospace', fontSize: 12, width: 92 }}>{name}</Text>
                  <Text style={{ color: c.muted, fontSize: 13, flex: 1 }}>{help}</Text>
                </View>
              ))}
              <Button title="Paste an example" kind="secondary" onPress={() => { switchSource('paste'); setPasteText(EXAMPLE) }} />
            </View>
          ) : null}
        </Card>

        {/* 1. target */}
        <Card style={{ gap: space.md }}>
          <Text style={h2}>1. Where should it go?</Text>
          <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: space.sm }}>
            <Chip label="A new plan" on={target === 'new'} onPress={() => setTarget('new')} />
            <Chip label="An existing plan" on={target === 'existing'} onPress={() => setTarget('existing')} />
            <Chip label="One plan per sheet" on={target === 'allSheets'} onPress={() => setTarget('allSheets')} />
          </View>
          {target === 'new' ? (
            <View style={{ gap: space.xs }}>
              <Text style={label}>Plan name</Text>
              <TextInput value={newPlanName} onChangeText={setNewPlanName} maxLength={200} style={input} placeholder="Defaults to the sheet or file name"
                placeholderTextColor={c.faint} accessibilityLabel="New plan name" />
            </View>
          ) : target === 'existing' ? (
            <View style={{ gap: space.xs }}>
              <Text style={label}>Appends after the plan’s current items</Text>
              <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: space.sm }}>
                {plans.map((p) => <Chip key={p.id} label={p.name} on={planId === p.id} onPress={() => setPlanId(p.id)} />)}
                {plans.length === 0 ? <Text style={label}>No plans yet.</Text> : null}
              </View>
            </View>
          ) : (
            <Text style={label}>Each sheet with data becomes a plan named after the sheet. Layouts are detected per sheet.</Text>
          )}
        </Card>

        {/* 2. source */}
        <Card style={{ gap: space.md }}>
          <Text style={h2}>2. {source === 'file' ? 'Choose the file' : 'Paste the CSV'}</Text>
          <View style={{ flexDirection: 'row', gap: space.sm }}>
            <Chip label="File" on={source === 'file'} onPress={() => switchSource('file')} />
            <Chip label="Paste text" on={source === 'paste'} onPress={() => switchSource('paste')} />
          </View>
          {source === 'file' ? (
            <Pressable
              onPress={() => void chooseFile()}
              accessibilityRole="button"
              accessibilityLabel="Choose a CSV or Excel file"
              style={({ pressed }) => ({
                borderWidth: 2, borderStyle: 'dashed', borderColor: c.border, borderRadius: radius.md, padding: space.xl,
                alignItems: 'center', gap: space.sm, opacity: pressed ? 0.7 : 1,
              })}
            >
              <Ionicons name="document-text-outline" size={32} color={c.faint} />
              <Text style={{ color: c.text, fontWeight: '600' }}>{reading ? 'Reading file…' : file ? file.name : 'Tap to choose a .csv or .xlsx file'}</Text>
              <Text style={{ color: c.muted, fontSize: 12 }}>Up to 10 MB · from Files, Drive, Downloads…</Text>
            </Pressable>
          ) : (
            <View style={{ gap: space.xs }}>
              <TextInput value={pasteText} onChangeText={setPasteText} multiline textAlignVertical="top" autoCorrect={false} autoCapitalize="none"
                spellCheck={false} placeholder={EXAMPLE} placeholderTextColor={c.faint} accessibilityLabel="CSV text"
                style={[input, { minHeight: 180, fontFamily: 'monospace', fontSize: 12 }]} />
              <Text style={{ color: c.muted, fontSize: 12 }}>CSV with a header row. Cells copied from Excel or Google Sheets work too. The preview updates as you type.</Text>
            </View>
          )}
        </Card>

        <ErrorText message={error} />

        {/* 3. preview */}
        {preview ? (
          <Card style={{ gap: space.md }}>
            <Text style={h2}>3. Check the preview</Text>
            {preview.sheets.length > 1 ? (
              <View style={{ gap: space.xs }}>
                <Text style={label}>Sheet{target === 'allSheets' ? ' (preview only)' : ''}</Text>
                <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: space.sm }}>
                  {preview.sheets.map((s) => <Chip key={s} label={s} on={sheet === s} onPress={() => changeSheet(s)} />)}
                </View>
              </View>
            ) : null}
            <View style={{ gap: space.xs }}>
              <Text style={label}>Header row</Text>
              <View style={{ flexDirection: 'row', gap: space.sm, alignItems: 'center' }}>
                <TextInput value={headerRow} onChangeText={setHeaderRow} keyboardType="number-pad" maxLength={4} style={[input, { width: 90 }]}
                  accessibilityLabel="Header row number" />
                <Button title="Apply" kind="secondary" onPress={applyHeaderRow} />
              </View>
            </View>
            <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: space.sm }}>
              {statChip(`${preview.stats.modules} modules`)}
              {statChip(`${preview.stats.topics} topics`)}
              {statChip(`${preview.stats.leafTopics} checkable`)}
              {statChip(`${preview.stats.completed} already done`)}
              {preview.stats.notes ? statChip(`${preview.stats.notes} with notes`) : null}
            </View>

            {preview.columns.length ? (
              <View style={{ gap: 2 }}>
                <Text style={label}>Columns (tap to change how one is used)</Text>
                {preview.columns.map((col) => (
                  <Pressable key={col.index} onPress={() => pickRole(col.index, col.header)} accessibilityRole="button"
                    accessibilityLabel={`Column ${col.index + 1}, ${col.header || 'no header'}, used as ${ROLES.find((r) => r.value === col.role)?.label}`}
                    style={({ pressed }) => ({ flexDirection: 'row', alignItems: 'center', gap: space.sm, paddingVertical: 8, opacity: pressed ? 0.6 : 1 })}>
                    <Text style={{ color: c.muted, fontFamily: 'monospace', width: 18 }}>{String.fromCharCode(65 + (col.index % 26))}</Text>
                    <Text style={{ color: c.text, flex: 1 }} numberOfLines={1}>{col.header || '—'}</Text>
                    <Text style={{ color: col.role === 'IGNORE' ? c.faint : c.primary, fontSize: 13 }}>{ROLES.find((r) => r.value === col.role)?.label}</Text>
                    <Ionicons name="chevron-down" size={14} color={c.faint} />
                  </Pressable>
                ))}
              </View>
            ) : null}

            {preview.errors.length ? (
              <View style={{ borderWidth: 1, borderColor: c.danger, borderRadius: radius.md, padding: space.md, gap: 4 }}>
                <Text style={{ color: c.danger, fontWeight: '700' }}>
                  {preview.errors.length} error(s): fix these in the {source === 'paste' ? 'text' : 'file'} (or change the mapping) before importing
                </Text>
                {preview.errors.map((e, i) => <Text key={i} style={{ color: c.danger, fontSize: 13 }}>• {e.row ? `Row ${e.row}: ` : ''}{e.message}</Text>)}
              </View>
            ) : null}

            {preview.warnings.length ? (
              <View style={{ borderWidth: 1, borderColor: c.warn, borderRadius: radius.md, padding: space.md, gap: 4 }}>
                <Text style={{ color: c.warn, fontWeight: '700' }}>{preview.warnings.length} warning(s): import will still work</Text>
                {warnings.map((w, i) => <Text key={i} style={{ color: c.warn, fontSize: 13 }}>• {w.row ? `Row ${w.row}: ` : ''}{w.message}</Text>)}
                {preview.warnings.length > 5 ? (
                  <Pressable onPress={() => setAllWarnings((v) => !v)} accessibilityRole="button">
                    <Text style={{ color: c.warn, textDecorationLine: 'underline', fontSize: 13 }}>{allWarnings ? 'Show fewer' : `Show all ${preview.warnings.length}`}</Text>
                  </Pressable>
                ) : null}
              </View>
            ) : null}

            {preview.duplicateOf ? (
              <View style={{ borderWidth: 1, borderColor: c.warn, borderRadius: radius.md, padding: space.md, gap: space.sm }}>
                <Text style={{ color: c.text }}>
                  This content was already imported into <Text style={{ fontWeight: '700' }}>{preview.duplicateOf.planName}</Text> on {preview.duplicateOf.importedAt.slice(0, 16).replace('T', ' ')}.
                </Text>
                <Pressable onPress={() => setAllowDuplicate((v) => !v)} accessibilityRole="checkbox" accessibilityState={{ checked: allowDuplicate }}
                  style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm }}>
                  <Ionicons name={allowDuplicate ? 'checkbox' : 'square-outline'} size={22} color={c.primary} />
                  <Text style={{ color: c.text }}>Import it again anyway</Text>
                </Pressable>
              </View>
            ) : null}

            {tree.length ? (
              <View style={{ borderWidth: 1, borderColor: c.border, borderRadius: radius.md, padding: space.sm, gap: 2 }}>
                {tree.map(({ node, depth }, i) => (
                  <View key={i} style={{ flexDirection: 'row', alignItems: 'center', gap: 6, paddingLeft: depth * 14, paddingVertical: 2 }}>
                    <Ionicons
                      name={node.type === 'MODULE' ? 'folder-outline' : node.completed ? 'checkmark-circle' : 'ellipse-outline'}
                      size={14}
                      color={node.completed ? c.done : c.muted}
                    />
                    <Text style={{ color: c.text, fontSize: 13, flex: 1, fontWeight: node.type === 'MODULE' ? '600' : '400' }} numberOfLines={1}>{node.name}</Text>
                    {node.note !== null ? <Ionicons name="document-text-outline" size={12} color={c.faint} /> : null}
                    {node.priority ? <Text style={{ color: c.muted, fontSize: 11 }}>{node.priority}</Text> : null}
                  </View>
                ))}
                {totalNodes > tree.length ? <Text style={{ color: c.muted, fontSize: 12, padding: 4 }}>…and {totalNodes - tree.length} more</Text> : null}
              </View>
            ) : null}

            <Button
              title={target === 'allSheets' ? `Import all ${preview.sheets.length} sheets` : 'Import'}
              onPress={() => void doImport()}
              busy={importing}
              disabled={!canConfirm}
              icon={<Ionicons name="cloud-download-outline" size={18} color={c.primaryText} />}
            />
            {target === 'existing' && planId === null ? <Text style={label}>Choose the plan to add to (step 1).</Text> : null}
          </Card>
        ) : null}
      </ScrollView>
    </KeyboardAvoidingView>
  )
}
