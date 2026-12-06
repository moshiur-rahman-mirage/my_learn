import { memo, useCallback, useLayoutEffect, useMemo, useRef, useState } from 'react'
import { Alert, FlatList, Pressable, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, Stack, useLocalSearchParams } from 'expo-router'
import { useDb } from '@/db/DbProvider'
import { getPlan } from '@/data/plans'
import { isShortReadPlanIncluded, setShortReadPlanIncluded } from '@/data/shortRead'
import { loadTree } from '@/data/tree'
import { RuleError, setCompletion } from '@/data/items'
import { exportPlanCsv } from '@/data/exportCsv'
import { StaleError, updatePlan } from '@/data/structure'
import { haptic } from '@/platform/haptics'
import { shareTextFile } from '@/platform/share'
import { percentLabel } from '@/domain/progress'
import { walk } from '@/domain/tree'
import type { Plan, TreeNode } from '@/domain/types'
import { isDone, parentIds, visibleRows } from '@/domain/visibleRows'
import { useDataVersion, useExpanded } from '@/state/stores'
import { requestPlanSend } from '@/sync/force'
import { readConfig } from '@/sync/client'
import { useSync } from '@/sync/useSync'
import { useQuery } from '@/state/useQuery'
import { ActionSheet, type SheetAction } from '@/ui/ActionSheet'
import { Chip, EmptyState, ErrorText, Loading, PriorityBadge } from '@/ui/components'
import { itemActions } from '@/ui/itemActions'
import { PaceBadge } from '@/ui/PaceBadge'
import { PlanCover } from '@/ui/PlanCover'
import { radius, space, type, useColors } from '@/ui/theme'

const openTopic = (node: TreeNode) =>
  node.hasNotes
    ? router.push({ pathname: '/read/[id]', params: { id: String(node.id) } })
    : router.push({ pathname: '/item/[id]', params: { id: String(node.id) } })

/** A plan read like a book: its cover, then a table of contents with chapters and sections. */
export default function PlanScreen() {
  const { id } = useLocalSearchParams<{ id: string }>()
  const planId = Number(id)
  const db = useDb()
  const c = useColors()
  const bump = useDataVersion((s) => s.bump)
  const runSync = useSync((s) => s.run)
  const syncRunning = useSync((s) => s.running)
  const [hideDone, setHideDone] = useState(false)
  const [sheet, setSheet] = useState<{ title: string; actions: SheetAction[] } | null>(null)
  const { data, error } = useQuery(async (d) => ({
    plan: await getPlan(d, planId),
    tree: await loadTree(d, planId),
    shortReadIncluded: await isShortReadPlanIncluded(d, planId),
  }), `plan:${planId}`)

  const expandedIds = useExpanded((s) => s.byPlan[planId])
  const setExpanded = useExpanded((s) => s.set)
  const toggle = useExpanded((s) => s.toggle)
  // first visit: open the top level, like a table of contents
  const expanded = useMemo(
    () => new Set(expandedIds ?? data?.tree.filter((n) => !n.leaf).map((n) => n.id) ?? []),
    [expandedIds, data],
  )
  const rows = useMemo(() => (data ? visibleRows(data.tree, expanded, hideDone) : []), [data, expanded, hideDone])
  // chapter numbers: position among the top-level items
  const chapterNo = useMemo(() => new Map((data?.tree ?? []).map((n, i) => [n.id, i + 1])), [data])
  // the first topic not yet done, in reading order: where "Continue" takes you
  const resume = useMemo(() => {
    if (!data) return null
    for (const n of walk(data.tree)) if (n.checkable && !n.completed) return n
    return null
  }, [data])

  // stable row callbacks (rows are memoized, so expanding one doesn't re-render the others)
  const expandState = useRef({ expandedIds, expanded })
  useLayoutEffect(() => {
    expandState.current = { expandedIds, expanded }
  })
  const onToggleExpand = useCallback((node: TreeNode) => {
    const { expandedIds: ids, expanded: open } = expandState.current
    if (!ids) setExpanded(planId, [...open])
    toggle(planId, node.id)
  }, [planId, setExpanded, toggle])

  const onTick = useCallback(async (node: TreeNode) => {
    try {
      if (!node.completed) haptic.success()
      else haptic.tap()
      await setCompletion(db, node.id, !node.completed)
      bump()
    } catch (e) {
      Alert.alert('Can’t tick this', e instanceof RuleError ? e.message : String(e))
    }
  }, [db, bump])

  const rowMenu = useCallback((node: TreeNode) =>
    setSheet({
      title: node.name,
      actions: [
        { label: 'Topic details (notes, tags, links)', icon: 'information-circle-outline', onPress: () => router.push({ pathname: '/item/[id]', params: { id: String(node.id) } }) },
        ...itemActions(db, { id: node.id, name: node.name, planId, parentId: node.parentId }, bump),
      ],
    }),
  [db, planId, bump])

  if (!data) return error ? <ErrorText message={error} /> : <Loading />
  if (!data.plan) return <EmptyState title="This plan is gone" message="It was deleted, maybe on your computer." />
  const plan: Plan = data.plan
  const allIds = parentIds(data.tree)

  const addTopLevel = () => router.push({ pathname: '/item-form', params: { planId: String(planId), parentId: '' } })
  const toggleArchived = async () => {
    try {
      await updatePlan(db, plan.id, {
        name: plan.name, description: plan.description, targetDate: plan.targetDate,
        status: plan.status === 'ACTIVE' ? 'ARCHIVED' : 'ACTIVE', version: plan.version,
      })
      bump()
    } catch (e) {
      Alert.alert(e instanceof StaleError ? 'Changed meanwhile' : 'Can’t change it', e instanceof Error ? e.message : String(e))
    }
  }
  const toggleShortReadIncluded = async () => {
    try {
      await setShortReadPlanIncluded(db, plan.id, !data.shortReadIncluded)
      bump()
    } catch (e) {
      Alert.alert('Can’t update Short Read', e instanceof Error ? e.message : String(e))
    }
  }
  const exportCsv = async () => {
    try {
      const { fileName, content } = await exportPlanCsv(db, plan.id)
      await shareTextFile(fileName, content, 'text/csv')
    } catch (e) {
      Alert.alert('Couldn’t export', e instanceof Error ? e.message : String(e))
    }
  }
  const syncPlan = async () => {
    const report = await runSync(db, [plan.externalId])
    if (report) Alert.alert('Plan synced', `Sent ${report.pushed} · received ${report.pulled}`)
  }
  const sendPlan = () => {
    Alert.alert(
      'Send this plan to your computer?',
      `Your computer’s copy of “${plan.name}” becomes exactly this phone’s copy: topics, ticks, notes and schedules. `
        + 'Anything changed there and not on this phone is overwritten, and topics that exist only there are deleted.',
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Send and replace',
          style: 'destructive',
          onPress: () => void (async () => {
            try {
              const cfg = await readConfig(db)
              if (!cfg.url || !cfg.token) {
                Alert.alert('Not paired', 'Pair with your computer first (Profile → Sync → Pair).')
                return
              }
              await requestPlanSend(db, plan.externalId)
              const report = await runSync(db)
              if (report?.sentPlans.length) Alert.alert('Plan sent', `Your computer now has this phone’s copy of “${plan.name}”.`)
              else if (!report) Alert.alert('Not sent yet', useSync.getState().lastError
                ? `${useSync.getState().lastError}

It will be sent with the next successful sync.`
                : 'A sync was already running. It will be sent with the next sync.')
            } catch (e) {
              Alert.alert('Couldn’t send', e instanceof Error ? e.message : String(e))
            }
          })(),
        },
      ],
    )
  }
  const planMenu = () =>
    setSheet({
      title: plan.name,
      actions: [
        { label: 'Add a top-level item', icon: 'add-circle-outline', onPress: addTopLevel },
        { label: 'Edit plan (name, target date)', icon: 'create-outline', onPress: () => router.push({ pathname: '/plan-form', params: { id: String(plan.id) } }) },
        data.shortReadIncluded
          ? { label: 'Leave out of Short Read', icon: 'eye-off-outline', onPress: () => void toggleShortReadIncluded() }
          : { label: 'Include in Short Read', icon: 'book-outline', onPress: () => void toggleShortReadIncluded() },
        plan.status === 'ACTIVE'
          ? { label: 'Archive plan', icon: 'archive-outline', onPress: () => void toggleArchived() }
          : { label: 'Make active again', icon: 'refresh-outline', onPress: () => void toggleArchived() },
        { label: 'Export as CSV (for the desktop or Excel)', icon: 'share-outline', onPress: () => void exportCsv() },
        { label: syncRunning ? 'Syncing this plan…' : 'Sync only this plan', icon: 'sync-outline', onPress: () => void syncPlan() },
        { label: 'Send to computer (replace its copy)…', icon: 'cloud-upload-outline', onPress: sendPlan },
        { label: 'Import rows from CSV / Excel', icon: 'cloud-download-outline', onPress: () => router.push({ pathname: '/import', params: { planId: String(plan.id) } }) },
        { label: 'Delete plan…', icon: 'trash-outline', destructive: true, onPress: () => router.push({ pathname: '/plan-delete/[id]', params: { id: String(plan.id) } }) },
      ],
    })

  return (
    <View style={{ flex: 1, backgroundColor: c.bg }}>
      <Stack.Screen
        options={{
          title: '',
          headerStyle: { backgroundColor: c.bg },
          headerRight: () => (
            <View style={{ flexDirection: 'row', gap: space.lg }}>
              <Pressable onPress={addTopLevel} hitSlop={12} accessibilityRole="button" accessibilityLabel="Add a top-level item">
                <Ionicons name="add" size={26} color={c.text} />
              </Pressable>
              <Pressable onPress={planMenu} hitSlop={12} accessibilityRole="button" accessibilityLabel="Plan actions">
                <Ionicons name="ellipsis-vertical" size={22} color={c.text} />
              </Pressable>
            </View>
          ),
        }}
      />
      <ActionSheet visible={sheet !== null} onClose={() => setSheet(null)} title={sheet?.title} actions={sheet?.actions ?? []} />
      <FlatList
        data={rows}
        keyExtractor={(r) => String(r.node.id)}
        initialNumToRender={30}
        windowSize={11}
        contentContainerStyle={{ paddingBottom: resume ? 96 : space.xl }}
        ListHeaderComponent={
          <View style={{ paddingHorizontal: space.lg, paddingTop: space.sm, paddingBottom: space.lg, gap: space.lg }}>
            <View style={{ alignItems: 'center', gap: space.md }}>
              <PlanCover name={plan.name} width={120} height={164} />
              <Text style={{ ...type.display, fontSize: 26, lineHeight: 32, color: c.text, textAlign: 'center' }} numberOfLines={3}>{plan.name}</Text>
              {plan.description ? <Text style={{ ...type.body, color: c.muted, textAlign: 'center' }} numberOfLines={3}>{plan.description}</Text> : null}
            </View>
            <View style={{ flexDirection: 'row', borderRadius: radius.card, borderWidth: 1, borderColor: c.border, backgroundColor: c.card }}>
              <Fact value={percentLabel(plan.progress)} label="read" accent />
              <Fact value={`${plan.progress.completed}/${plan.progress.total}`} label="topics" />
              <Fact value={String(data.tree.length)} label="chapters" />
            </View>
            <PaceBadge pace={plan.pace} detailed />
            <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }}>
              <Text style={{ ...type.overline, color: c.muted }}>CONTENTS</Text>
              <View style={{ flexDirection: 'row', gap: space.sm }}>
                <Chip label="Hide done" on={hideDone} onPress={() => setHideDone((h) => !h)} />
                <Chip
                  label={expanded.size > 0 ? 'Collapse' : 'Expand'}
                  on={false}
                  onPress={() => setExpanded(planId, expanded.size > 0 ? [] : allIds)}
                />
              </View>
            </View>
          </View>
        }
        ListEmptyComponent={
          <EmptyState title={hideDone ? 'Everything here is done' : 'This plan is empty'} message={hideDone ? 'Nice work.' : undefined} />
        }
        renderItem={({ item }) => (
          <TocRow
            node={item.node}
            depth={item.depth}
            chapter={item.depth === 0 && !item.node.leaf ? chapterNo.get(item.node.id) ?? null : null}
            expanded={expanded.has(item.node.id)}
            onToggle={onToggleExpand}
            onTick={onTick}
            onMenu={rowMenu}
          />
        )}
      />
      {resume ? (
        <View pointerEvents="box-none" style={{ position: 'absolute', left: space.lg, right: space.lg, bottom: space.lg }}>
          <Pressable
            onPress={() => openTopic(resume)}
            accessibilityRole="button"
            accessibilityLabel={`Continue with ${resume.name}`}
            style={({ pressed }) => ({
              flexDirection: 'row', alignItems: 'center', gap: space.md, paddingVertical: 14, paddingHorizontal: space.lg,
              borderRadius: radius.pill, backgroundColor: c.primary, elevation: 6,
              shadowColor: '#000', shadowOpacity: 0.18, shadowRadius: 10, shadowOffset: { width: 0, height: 4 },
              transform: [{ scale: pressed ? 0.98 : 1 }],
            })}
          >
            <Ionicons name={resume.hasNotes ? 'book' : 'play'} size={18} color={c.primaryText} />
            <View style={{ flex: 1 }}>
              <Text style={{ color: c.primaryText, fontSize: 11, fontWeight: '800', letterSpacing: 0.8, opacity: 0.85 }}>CONTINUE</Text>
              <Text style={{ color: c.primaryText, fontWeight: '700', fontSize: 15 }} numberOfLines={1}>{resume.name}</Text>
            </View>
            <Ionicons name="arrow-forward" size={18} color={c.primaryText} />
          </Pressable>
        </View>
      ) : null}
    </View>
  )
}

function Fact({ value, label, accent }: { value: string; label: string; accent?: boolean }) {
  const c = useColors()
  return (
    <View style={{ flex: 1, alignItems: 'center', paddingVertical: space.md, gap: 2 }}>
      <Text style={{ color: accent ? c.primary : c.text, fontSize: 18, fontWeight: '900' }}>{value}</Text>
      <Text style={{ ...type.caption, color: c.muted }}>{label}</Text>
    </View>
  )
}

const TocRow = memo(function TocRow({ node, depth, chapter, expanded, onToggle, onTick, onMenu }: {
  node: TreeNode
  depth: number
  /** set on top-level modules: shown as a chapter number */
  chapter: number | null
  expanded: boolean
  onToggle: (n: TreeNode) => void
  onTick: (n: TreeNode) => void
  onMenu: (n: TreeNode) => void
}) {
  const c = useColors()
  const done = isDone(node)

  if (chapter !== null) {
    return (
      <Pressable
        onPress={() => onToggle(node)}
        onLongPress={() => onMenu(node)}
        accessibilityRole="button"
        accessibilityLabel={`Chapter ${chapter}, ${node.name}, ${percentLabel(node.progress)}. ${expanded ? 'Collapse' : 'Expand'}`}
        style={({ pressed }) => ({
          flexDirection: 'row', alignItems: 'center', gap: space.md, paddingHorizontal: space.lg, paddingTop: space.lg, paddingBottom: space.md,
          borderTopWidth: 1, borderTopColor: c.border, backgroundColor: pressed ? c.card : 'transparent',
        })}
      >
        <Text style={{ ...type.display, fontSize: 28, lineHeight: 32, color: done ? c.primary : c.faint, width: 44 }}>
          {String(chapter).padStart(2, '0')}
        </Text>
        <View style={{ flex: 1, gap: 6 }}>
          <Text style={{ ...type.bookTitle, color: done ? c.faint : c.text, opacity: done ? 0.55 : 1, textDecorationLine: done ? 'line-through' : 'none', textDecorationColor: c.text }} numberOfLines={2}>{node.name}</Text>
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm }}>
            <View style={{ flex: 1, maxWidth: 140, height: 3, borderRadius: 2, backgroundColor: c.track, overflow: 'hidden' }}>
              <View style={{ width: `${node.progress.percent ?? 0}%`, height: '100%', backgroundColor: c.primary }} />
            </View>
            <Text style={{ ...type.caption, color: c.muted }}>{node.progress.completed}/{node.progress.total}</Text>
          </View>
        </View>
        <Ionicons name={expanded ? 'chevron-up' : 'chevron-down'} size={18} color={c.muted} />
        <Pressable onPress={() => onMenu(node)} hitSlop={8} accessibilityRole="button" accessibilityLabel={`Actions for ${node.name}`}
          style={{ width: 32, height: 40, alignItems: 'center', justifyContent: 'center' }}>
          <Ionicons name="ellipsis-vertical" size={16} color={c.faint} />
        </Pressable>
      </Pressable>
    )
  }

  return (
    <View style={{ flexDirection: 'row', alignItems: 'center', minHeight: 50, paddingRight: space.sm, paddingLeft: space.lg + Math.max(0, depth - 1) * 16 + (depth > 0 ? 44 : 0), gap: space.xs }}>
      {node.checkable ? (
        <Pressable onPress={() => onTick(node)} hitSlop={8} accessibilityRole="checkbox" accessibilityState={{ checked: node.completed }} accessibilityLabel={node.name}
          style={{ width: 34, height: 40, alignItems: 'center', justifyContent: 'center' }}>
          <Ionicons name={node.completed ? 'checkmark-circle' : 'ellipse-outline'} size={22} color={node.completed ? c.done : c.faint} />
        </Pressable>
      ) : node.leaf ? (
        <View style={{ width: 34 }} />
      ) : (
        <Pressable onPress={() => onToggle(node)} hitSlop={8} accessibilityRole="button" accessibilityLabel={`${expanded ? 'Collapse' : 'Expand'} ${node.name}`}
          style={{ width: 34, height: 40, alignItems: 'center', justifyContent: 'center' }}>
          <Ionicons name={expanded ? 'chevron-down' : 'chevron-forward'} size={17} color={c.muted} />
        </Pressable>
      )}
      <Pressable
        style={{ flex: 1, paddingVertical: space.sm, gap: 2 }}
        onPress={() => (node.leaf ? openTopic(node) : onToggle(node))}
        onLongPress={() => onMenu(node)}
        accessibilityActions={[{ name: 'longpress', label: 'Edit, move or delete' }]}
        onAccessibilityAction={(e) => e.nativeEvent.actionName === 'longpress' && onMenu(node)}
        accessibilityRole="button"
        accessibilityHint={node.hasNotes ? 'Opens the note in reading mode; long-press to edit, move or delete' : 'Opens the topic; long-press to edit, move or delete'}
      >
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.xs, flexWrap: 'wrap' }}>
          <Text style={{
            color: done ? c.faint : c.text, opacity: done ? 0.55 : 1, textDecorationLine: done ? 'line-through' : 'none', textDecorationColor: c.text, fontSize: 15, lineHeight: 21,
            fontWeight: node.type === 'MODULE' ? '700' : '400', flexShrink: 1,
          }}>
            {node.name}
          </Text>
          <PriorityBadge priority={node.priority} />
        </View>
        {!node.leaf ? (
          <Text style={{ ...type.caption, color: c.faint }}>{percentLabel(node.progress)} · {node.progress.completed}/{node.progress.total}</Text>
        ) : node.type === 'MODULE' ? (
          <Text style={{ ...type.caption, color: c.faint }}>Empty module</Text>
        ) : null}
      </Pressable>
      {node.hasNotes ? <Ionicons name="book-outline" size={15} color={c.faint} accessibilityLabel="has a note" /> : null}
      {node.flashcards > 0 ? (
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: 2, marginLeft: 6 }} accessibilityLabel={`${node.flashcards} flashcards`}>
          <Ionicons name="albums-outline" size={13} color={c.faint} />
          <Text style={{ color: c.faint, fontSize: 11 }}>{node.flashcards}</Text>
        </View>
      ) : null}
      <Pressable onPress={() => onMenu(node)} hitSlop={8} accessibilityRole="button" accessibilityLabel={`Actions for ${node.name}`}
        style={{ width: 34, height: 44, alignItems: 'center', justifyContent: 'center' }}>
        <Ionicons name="ellipsis-vertical" size={16} color={c.faint} />
      </Pressable>
    </View>
  )
})
