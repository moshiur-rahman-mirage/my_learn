import type React from 'react'
import { useEffect, useMemo, useRef, useState } from 'react'
import { Modal, Pressable, ScrollView, Text, View, useWindowDimensions } from 'react-native'
import Svg, { Circle, G, Path } from 'react-native-svg'
import Ionicons from '@expo/vector-icons/Ionicons'
import { TIER_COLOR, XP } from '@/domain/gamification'
import type { TreeNode } from '@/domain/types'
import { currentLevelIndex, pathPoints, stagesOf, starsOf, levelLabel } from '@/domain/planPath'
import { isDone } from '@/domain/visibleRows'
import { Chip } from './components'
import { space, type, useColors, useDesign } from './theme'

const GOLD = TIER_COLOR.gold
const STEP = 104
const TOP = 70
const BASE_R = 28

const starText = (s: number) => '★'.repeat(s) + '☆'.repeat(3 - s)

/**
 * Playful's view of a plan: every top-level module is a level on a winding path, with stars for
 * progress and a "now" marker on the first unfinished one. Nothing is locked, and everything is
 * derived from the same tree as the list (ticks go through `onTick`).
 */
export function PlanPath({ tree, header, onTick, onOpen, bottomPad }: {
  tree: TreeNode[]
  header: { title: string; progress: string; onList: () => void }
  onTick: (n: TreeNode) => void
  onOpen: (n: TreeNode) => void
  bottomPad: number
}) {
  const c = useColors()
  const d = useDesign()
  const { width: W } = useWindowDimensions()
  const [selId, setSelId] = useState<number | null>(null)
  const scroll = useRef<React.ComponentRef<typeof ScrollView>>(null)
  const bw = Math.max(2, d.borderWidth)

  const levels = tree
  const cur = useMemo(() => currentLevelIndex(levels), [levels])
  const pts = useMemo(() => pathPoints(levels.length, W, { step: STEP, top: TOP, reverse: true }), [levels.length, W])
  const H = TOP + Math.max(0, levels.length - 1) * STEP + 120
  const stars = levels.reduce((a, n) => a + starsOf(n), 0)

  // open on the current level (a bit below the middle, so what's next shows above it); all done: the top
  const [viewH, setViewH] = useState(0)
  useEffect(() => {
    if (viewH === 0) return
    const y = cur >= levels.length ? 0 : Math.max(0, pts[cur].y - viewH * 0.6)
    const t = setTimeout(() => scroll.current?.scrollTo({ y, animated: false }), 50)
    return () => clearTimeout(t)
  }, [cur, viewH, levels.length, pts])

  const sel = selId === null ? null : levels.find((n) => n.id === selId) ?? null

  return (
    <>
        <View style={{ paddingHorizontal: space.lg, paddingTop: space.sm, paddingBottom: space.sm, gap: space.sm }}>
          <Text style={{ fontFamily: d.headFont, fontSize: 24, lineHeight: 30, color: c.text }} numberOfLines={3}>{header.title}</Text>
          <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }}>
            <Text style={{ ...type.caption, color: c.muted }}>
              {header.progress} · <Text style={{ color: GOLD, fontWeight: '800' }}>★ {stars}/{levels.length * 3}</Text>
            </Text>
            <Chip label="List" on={false} onPress={header.onList} />
          </View>
        </View>
      <ScrollView ref={scroll} onLayout={(e) => setViewH(e.nativeEvent.layout.height)} contentContainerStyle={{ paddingBottom: bottomPad }}>
        <View style={{ width: W, height: H }}>
          <Svg width={W} height={H} style={{ position: 'absolute', left: 0, top: 0 }}>
            {pts.slice(0, -1).map((a, i) => {
              const b = pts[i + 1]
              const m = (a.y + b.y) / 2
              const path = `M${a.x} ${a.y} C${a.x} ${m} ${b.x} ${m} ${b.x} ${b.y}`
              const cleared = i < cur
              return (
                <G key={levels[i].id}>
                  <Path d={path} stroke={c.track} strokeWidth={22} strokeLinecap="round" fill="none" />
                  <Path d={path} stroke={cleared ? c.primary : c.faint} strokeWidth={5} strokeLinecap="round" fill="none" strokeDasharray={cleared ? undefined : '2 10'} />
                </G>
              )
            })}
            {levels.map((n, i) => {
              const r = (i === cur ? BASE_R + 5 : BASE_R) + 8
              const C = 2 * Math.PI * r
              const p = n.progress.total ? n.progress.completed / n.progress.total : 0
              return (
                <G key={n.id}>
                  <Circle cx={pts[i].x} cy={pts[i].y} r={r} stroke={c.track} strokeWidth={5} fill="none" />
                  {p > 0 ? (
                    <Circle cx={pts[i].x} cy={pts[i].y} r={r} stroke={p >= 1 ? GOLD : c.primary} strokeWidth={5} strokeLinecap="round" fill="none"
                      strokeDasharray={`${Math.max(p, 0.02) * C} ${C}`} rotation={-90} origin={`${pts[i].x}, ${pts[i].y}`} />
                  ) : null}
                </G>
              )
            })}
          </Svg>
          {levels.map((n, i) => {
            const { x, y } = pts[i]
            const isCur = i === cur
            const r = isCur ? BASE_R + 5 : BASE_R
            const done = n.progress.total > 0 && isDone(n)
            const last = i === levels.length - 1
            const st = starsOf(n)
            const lab = levelLabel(n.name, i)
            const right = x <= W / 2
            const labelStyle = right
              ? { left: x + r + 18, width: Math.max(80, W - 12 - (x + r + 18)), alignItems: 'flex-start' as const }
              : { left: 12, width: Math.max(80, x - r - 18 - 12), alignItems: 'flex-end' as const }
            const fg = done ? '#2a1f00' : isCur ? c.primaryText : c.text
            return (
              <View key={n.id} pointerEvents="box-none" style={{ position: 'absolute', left: 0, top: 0, width: W, height: H }}>
                <View pointerEvents="none" style={{ position: 'absolute', left: x - r + 3, top: y - r + 3, width: r * 2, height: r * 2, borderRadius: r, backgroundColor: c.border }} />
                <Pressable
                  onPress={() => setSelId(n.id)}
                  accessibilityRole="button"
                  accessibilityLabel={`Level ${lab.num}, ${lab.title}, ${n.progress.completed} of ${n.progress.total} topics, ${st} of 3 stars${isCur ? ', current level' : ''}`}
                  style={({ pressed }) => ({
                    position: 'absolute', left: x - r, top: y - r, width: r * 2, height: r * 2, borderRadius: r,
                    alignItems: 'center', justifyContent: 'center', borderWidth: bw, borderColor: c.border,
                    backgroundColor: done ? GOLD : isCur ? c.primary : c.card, transform: [{ scale: pressed ? 0.95 : 1 }],
                  })}
                >
                  {last && !done ? (
                    <Ionicons name="trophy" size={22} color={fg} />
                  ) : done ? (
                    <Ionicons name="checkmark" size={26} color={fg} />
                  ) : (
                    <Text style={{ fontFamily: d.headFont, fontSize: isCur ? 24 : 19, color: fg }}>{lab.num}</Text>
                  )}
                </Pressable>
                <View pointerEvents="none" style={{ position: 'absolute', top: y - 24, gap: 1, ...labelStyle }}>
                  {isCur ? <Text style={{ color: c.primary, fontSize: 11, fontWeight: '900', letterSpacing: 1 }}>NOW</Text> : null}
                  <Text style={{ fontFamily: d.headFont, fontSize: 15, lineHeight: 19, color: c.text, textAlign: right ? 'left' : 'right' }} numberOfLines={2}>{lab.title}</Text>
                  <Text style={{ ...type.caption, color: c.muted }}>{n.progress.completed}/{n.progress.total} · <Text style={{ color: GOLD }}>{starText(st)}</Text></Text>
                </View>
              </View>
            )
          })}
        </View>
      </ScrollView>

      <Modal visible={sel !== null} transparent animationType="slide" onRequestClose={() => setSelId(null)}>
        <View style={{ flex: 1, flexDirection: 'column' }}>
          <Pressable style={{ flex: 1, backgroundColor: 'rgba(0,0,0,0.45)' }} onPress={() => setSelId(null)} accessibilityRole="button" accessibilityLabel="Close level" />
          {sel ? <LevelSheet level={sel} index={levels.indexOf(sel)} onClose={() => setSelId(null)} onTick={onTick} onOpen={onOpen} /> : null}
        </View>
      </Modal>
    </>
  )
}

function LevelSheet({ level, index, onClose, onTick, onOpen }: {
  level: TreeNode; index: number; onClose: () => void; onTick: (n: TreeNode) => void; onOpen: (n: TreeNode) => void
}) {
  const c = useColors()
  const d = useDesign()
  const bw = Math.max(2, d.borderWidth)
  const stages = stagesOf(level)
  const { completed, total } = level.progress
  const next = stages.flatMap((s) => s.topics).find((t) => !t.completed)
  return (
    <View style={{ maxHeight: '78%', backgroundColor: c.bg, borderTopLeftRadius: d.radius.lg, borderTopRightRadius: d.radius.lg, borderWidth: bw, borderBottomWidth: 0, borderColor: c.border, paddingTop: space.lg }}>
      <View style={{ paddingHorizontal: space.lg, gap: 4 }}>
        <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }}>
          <Text style={{ color: c.primary, fontSize: 12, fontWeight: '900', letterSpacing: 1 }}>LEVEL {levelLabel(level.name, index).num}</Text>
          <Pressable onPress={onClose} hitSlop={12} accessibilityRole="button" accessibilityLabel="Close">
            <Ionicons name="close" size={24} color={c.text} />
          </Pressable>
        </View>
        <Text style={{ fontFamily: d.headFont, fontSize: 22, lineHeight: 28, color: c.text }}>{levelLabel(level.name, index).title}</Text>
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, marginTop: 4 }}>
          <Text style={{ color: GOLD, fontSize: 18, letterSpacing: 2 }}>{starText(starsOf(level))}</Text>
          <View style={{ flex: 1, height: 8, borderRadius: 4, backgroundColor: c.track, overflow: 'hidden', borderWidth: 1, borderColor: c.border }}>
            <View style={{ width: `${total ? (completed / total) * 100 : 0}%`, height: '100%', backgroundColor: GOLD }} />
          </View>
          <Text style={{ ...type.caption, color: c.muted }}>{completed}/{total} · {completed * XP.topic}/{total * XP.topic} XP</Text>
        </View>
      </View>
      <ScrollView contentContainerStyle={{ padding: space.lg, gap: space.lg, paddingBottom: space.xl * 2 }}>
        {stages.map((s) => {
          const sd = s.topics.filter((t) => t.completed).length
          return (
            <View key={s.id} style={{ borderWidth: bw, borderColor: c.border, borderRadius: d.radius.card, backgroundColor: c.card, overflow: 'hidden' }}>
              <View style={{ flexDirection: 'row', justifyContent: 'space-between', paddingHorizontal: space.md, paddingVertical: space.sm, backgroundColor: c.chipOn }}>
                <Text style={{ fontFamily: d.headFont, fontSize: 14, color: c.text, flex: 1 }} numberOfLines={1}>{s.name}</Text>
                <Text style={{ ...type.caption, color: c.muted }}>{sd}/{s.topics.length}</Text>
              </View>
              {s.topics.map((t) => (
                <View key={t.id} style={{ flexDirection: 'row', alignItems: 'center', minHeight: 48, paddingLeft: space.sm, paddingRight: space.md }}>
                  <Pressable onPress={() => onTick(t)} hitSlop={6} accessibilityRole="checkbox" accessibilityState={{ checked: t.completed }} accessibilityLabel={t.name}
                    style={{ width: 44, height: 44, alignItems: 'center', justifyContent: 'center' }}>
                    <Ionicons name={t.completed ? 'checkmark-circle' : 'ellipse-outline'} size={26} color={t.completed ? GOLD : next?.id === t.id ? c.primary : c.faint} />
                  </Pressable>
                  <Pressable onPress={() => onOpen(t)} accessibilityRole="button" style={{ flex: 1, paddingVertical: space.sm }}>
                    <Text style={{ color: t.completed ? c.faint : c.text, fontSize: 15, textDecorationLine: t.completed ? 'line-through' : 'none' }}>{t.name}</Text>
                  </Pressable>
                  {next?.id === t.id ? <Text style={{ color: c.primary, fontSize: 11, fontWeight: '900', letterSpacing: 1 }}>NEXT</Text> : null}
                </View>
              ))}
            </View>
          )
        })}
        {stages.length === 0 ? <Text style={{ ...type.body, color: c.muted }}>No topics in this level yet.</Text> : null}
      </ScrollView>
    </View>
  )
}
