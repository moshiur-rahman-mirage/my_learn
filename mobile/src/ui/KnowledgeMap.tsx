import { useMemo, useState } from 'react'
import { Pressable, Text, View, useWindowDimensions } from 'react-native'
import Svg, { Circle, G, Line, Text as SvgText } from 'react-native-svg'
import { router } from 'expo-router'
import { bubbleRadius, REGION_LINKS, regionStats, type RegionStat, prettyPlanName } from '@/domain/regions'
import type { Plan } from '@/domain/types'
import { HardBlock } from '@/ui/homes/shared'
import { space, type, useColors, useDesign } from '@/ui/theme'

const W = 390
const H = 480

function statusWord(p: Plan): string {
  if (p.status === 'ARCHIVED') return 'Paused'
  if (p.progress.total > 0 && p.progress.completed >= p.progress.total) return 'Done'
  if (p.progress.completed > 0) return 'In progress'
  return 'Not started'
}

/** Constellation of regions (one bubble each) with the selected region's plans listed below. */
export function KnowledgeMap({ plans }: { plans: Plan[] }) {
  const c = useColors()
  const d = useDesign()
  const { width } = useWindowDimensions()
  const stats = useMemo(() => regionStats(plans), [plans])
  const [picked, setPicked] = useState<string | null>(null)

  const best = useMemo(() => stats.reduce<RegionStat | null>((b, s) => (!b || s.pct > b.pct ? s : b), null), [stats])
  const selected = stats.find((s) => s.def.id === picked) ?? best
  const done = stats.reduce((a, s) => a + s.done, 0)
  const total = stats.reduce((a, s) => a + s.topics, 0)

  const mapW = width - space.lg * 2
  const sx = mapW / W
  const sy = sx
  const bw = Math.max(2, d.borderWidth)
  const byId = new Map(stats.map((s) => [s.def.id, s]))

  return (
    <View style={{ gap: space.lg }}>
      <View style={{ gap: 2 }}>
        <Text style={{ fontFamily: d.headFont, fontSize: 26, color: c.text }}>Your knowledge map</Text>
        <Text style={{ ...type.caption, color: c.muted }}>
          {stats.length} regions, {plans.length} plans · {done} of {total} topics
        </Text>
      </View>

      <View style={{ width: mapW, height: H * sy }}>
        <Svg width={mapW} height={H * sy} viewBox={`0 0 ${W} ${H}`} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
          {REGION_LINKS.map(([a, b]) => {
            const A = byId.get(a)
            const B = byId.get(b)
            if (!A || !B) return null
            return <Line key={`${a}-${b}`} x1={A.def.x} y1={A.def.y} x2={B.def.x} y2={B.def.y} stroke={c.faint} strokeWidth={1.5} strokeDasharray="2 5" strokeLinecap="round" />
          })}
          {stats.map((s) => {
            const r = bubbleRadius(s.topics)
            const circ = 2 * Math.PI * (r - 3)
            const isSel = selected?.def.id === s.def.id
            return (
              <G key={s.def.id}>
                {isSel ? <Circle cx={s.def.x} cy={s.def.y} r={r + 9} stroke={s.def.color} strokeWidth={2} strokeDasharray="5 5" fill="none" /> : null}
                <Circle cx={s.def.x} cy={s.def.y} r={r} fill={c.card} stroke={c.track} strokeWidth={6} />
                <Circle
                  cx={s.def.x} cy={s.def.y} r={r - 3} fill="none" stroke={s.def.color} strokeWidth={6} strokeLinecap="round"
                  strokeDasharray={`${circ * s.pct} ${circ}`} rotation={-90} origin={`${s.def.x}, ${s.def.y}`}
                />
                <SvgText x={s.def.x} y={s.def.y + 5} fontSize={14} fontWeight="bold" fill={c.text} textAnchor="middle">{Math.round(s.pct * 100)}%</SvgText>
                <SvgText x={s.def.x} y={s.def.y + r + 20} fontSize={12} fontWeight="bold" fill={c.muted} textAnchor="middle">{s.def.short}</SvgText>
              </G>
            )
          })}
        </Svg>
        {stats.map((s) => {
          const r = bubbleRadius(s.topics) + 9
          const size = Math.max(44, r * 2 * sx)
          return (
            <Pressable
              key={s.def.id}
              onPress={() => setPicked(s.def.id)}
              accessibilityRole="button"
              accessibilityState={{ selected: selected?.def.id === s.def.id }}
              accessibilityLabel={`${s.def.name}, ${s.done} of ${s.topics} topics done`}
              style={{ position: 'absolute', left: s.def.x * sx - size / 2, top: s.def.y * sy - size / 2, width: size, height: size, borderRadius: size / 2 }}
            />
          )
        })}
      </View>

      {selected ? (
        <HardBlock color={c.border} radius={d.radius.card} border={bw} bg={c.card}>
          <View style={{ padding: space.md, gap: space.sm }}>
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm }}>
              <View style={{ width: 14, height: 14, borderRadius: 7, backgroundColor: selected.def.color, borderWidth: 2, borderColor: c.border }} />
              <Text style={{ fontFamily: d.headFont, fontSize: 18, color: c.text, flex: 1 }}>{selected.def.name}</Text>
              <Text style={{ ...type.caption, color: c.muted }}>{selected.done} / {selected.topics}</Text>
            </View>
            {selected.plans.map((p) => {
              const pct = p.progress.total > 0 ? Math.min(100, (p.progress.completed / p.progress.total) * 100) : 0
              return (
                <Pressable
                  key={p.id}
                  accessibilityRole="button"
                  accessibilityLabel={`${prettyPlanName(p.name)}, ${p.progress.completed} of ${p.progress.total} topics, ${statusWord(p)}`}
                  onPress={() => router.push({ pathname: '/plan/[id]', params: { id: String(p.id) } })}
                  style={({ pressed }) => ({ minHeight: 44, justifyContent: 'center', gap: 4, paddingVertical: 6, opacity: pressed ? 0.7 : 1 })}
                >
                  <View style={{ flexDirection: 'row', alignItems: 'baseline', gap: space.sm }}>
                    <Text style={{ flex: 1, fontWeight: '700', fontSize: 14, color: c.text }} numberOfLines={1}>{prettyPlanName(p.name)}</Text>
                    <Text style={{ ...type.caption, color: c.muted }}>{p.progress.completed} / {p.progress.total}</Text>
                  </View>
                  <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm }}>
                    <View style={{ flex: 1, height: 4, borderRadius: 2, backgroundColor: c.track, overflow: 'hidden' }}>
                      <View style={{ width: `${pct}%`, height: 4, backgroundColor: selected.def.color }} />
                    </View>
                    <Text style={{ ...type.caption, color: c.muted, minWidth: 68, textAlign: 'right' }}>{statusWord(p)}</Text>
                  </View>
                </Pressable>
              )
            })}
          </View>
        </HardBlock>
      ) : null}
    </View>
  )
}
