import { useState } from 'react'
import { Pressable, Text, View } from 'react-native'
import Svg, { Circle, G, Line, Rect, Text as SvgText } from 'react-native-svg'
import { niceMax, type DayPoint, type WeekCounts } from '@/domain/weeklyReview'
import { radius, space, useColors } from '@/ui/theme'

const fullDay = (d: string) => {
  const [y, m, day] = d.split('-').map(Number)
  return new Date(y, m - 1, day).toLocaleDateString(undefined, { weekday: 'long', day: 'numeric', month: 'short' })
}

const weekday = (d: string) => {
  const [y, m, day] = d.split('-').map(Number)
  return new Date(y, m - 1, day).toLocaleDateString(undefined, { weekday: 'short' })
}

/**
 * Daily learning actions for the 7 days: this week as solid bars, last week's same weekday as a
 * pale bar behind it, and a dashed line for your daily goal. Today is the strongest colour.
 */
export function DailyBars({ daily, lastDaily, goal, selected, onSelect }: {
  daily: DayPoint[]
  lastDaily: DayPoint[]
  goal: number
  /** index of the tapped day */
  selected: number
  onSelect: (index: number) => void
}) {
  const c = useColors()
  const [width, setWidth] = useState(0)
  const height = 170
  const top = 18
  const bottom = 26
  const left = 26
  const plotH = height - top - bottom
  const max = niceMax(Math.max(goal, ...daily.map((d) => d.actions), ...lastDaily.map((d) => d.actions)))
  const slot = width > left ? (width - left) / daily.length : 0
  const barW = Math.min(26, slot * 0.46)
  const y = (v: number) => top + plotH - (v / max) * plotH

  return (
    <View onLayout={(e) => setWidth(e.nativeEvent.layout.width)} style={{ height }}>
      {width > 0 ? (
        <Svg width={width} height={height}>
          {[0, 0.5, 1].map((f) => (
            <G key={f}>
              <Line x1={left} x2={width} y1={y(max * f)} y2={y(max * f)} stroke={c.border} strokeWidth={1} />
              <SvgText x={left - 6} y={y(max * f) + 4} fontSize={10} fill={c.faint} textAnchor="end">{Math.round(max * f)}</SvgText>
            </G>
          ))}
          {daily.map((d, i) => {
            const cx = left + slot * i + slot / 2
            const last = lastDaily[i]?.actions ?? 0
            const isToday = i === daily.length - 1
            const isSel = i === selected
            const h = (d.actions / max) * plotH
            return (
              <G key={d.day}>
                {isSel ? <Rect x={left + slot * i + 2} y={top - 12} width={slot - 4} height={plotH + 12 + bottom - 4} rx={10} fill={c.chipOn} /> : null}
                {last > 0 ? <Rect x={cx - barW / 2 - 4} y={y(last)} width={barW} height={(last / max) * plotH} rx={5} fill={c.track} /> : null}
                {d.actions > 0 ? <Rect x={cx - barW / 2 + 4} y={y(d.actions)} width={barW} height={h} rx={5} fill={c.primary} opacity={isSel || isToday ? 1 : 0.72} /> : null}
                {d.actions > 0 ? <SvgText x={cx + 4} y={y(d.actions) - 5} fontSize={11} fontWeight="700" fill={c.text} textAnchor="middle">{d.actions}</SvgText> : null}
                <SvgText x={cx} y={height - 8} fontSize={11} fontWeight={isSel || isToday ? '800' : '400'} fill={isSel || isToday ? c.text : c.muted} textAnchor="middle">{weekday(d.day)}</SvgText>
              </G>
            )
          })}
          <Line x1={left} x2={width} y1={y(goal)} y2={y(goal)} stroke={c.done} strokeWidth={1.5} strokeDasharray="5 4" />
        </Svg>
      ) : null}
      {width > 0 ? daily.map((d, i) => (
        <Pressable key={d.day} onPress={() => onSelect(i)} accessibilityRole="button" accessibilityState={{ selected: i === selected }}
          accessibilityLabel={`${fullDay(d.day)}: ${d.actions} learning action${d.actions === 1 ? '' : 's'}, ${d.minutes} minutes. Tap for details.`}
          style={{ position: 'absolute', left: left + slot * i, width: slot, top: 0, height }} />
      )) : null}
    </View>
  )
}

/** The tapped day, in words: what you did, for how long, and how it compares with the same weekday last week. */
export function DayDetail({ point, lastPoint, goal, isToday }: { point: DayPoint; lastPoint: DayPoint | undefined; goal: number; isToday: boolean }) {
  const c = useColors()
  const before = lastPoint?.actions ?? 0
  const diff = point.actions - before
  const vs = point.actions === before ? `Same as last ${weekday(point.day)}` : `${diff > 0 ? '+' : '−'}${Math.abs(diff)} vs last ${weekday(point.day)} (${before})`
  const verdict = point.actions >= goal ? `Goal reached (${point.actions}/${goal})` : isToday ? `${goal - point.actions} to go for today's goal` : `${point.actions}/${goal} of the daily goal`
  const rows: [string, number | string][] = [['Topics completed', point.topics], ['Cards reviewed', point.cards], ['Notes read to the end', point.notes], ['Reading and listening', `${point.minutes} min`]]
  return (
    <View accessible accessibilityLiveRegion="polite" style={{ backgroundColor: c.chipOn, borderRadius: radius.md, padding: space.md, gap: 6 }}>
      <View style={{ flexDirection: 'row', justifyContent: 'space-between', alignItems: 'baseline' }}>
        <Text style={{ color: c.text, fontSize: 15, fontWeight: '800' }}>{isToday ? 'Today · ' : ''}{fullDay(point.day)}</Text>
        <Text style={{ color: c.text, fontSize: 18, fontWeight: '800' }}>{point.actions}</Text>
      </View>
      <Text style={{ color: point.actions >= goal ? c.done : c.muted, fontSize: 12, fontWeight: '700' }}>{verdict} · {vs}</Text>
      {rows.map(([label, value]) => (
        <View key={label} style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
          <Text style={{ color: c.muted, fontSize: 13 }}>{label}</Text>
          <Text style={{ color: c.text, fontSize: 13, fontWeight: '700' }}>{value}</Text>
        </View>
      ))}
    </View>
  )
}

export function Legend({ items }: { items: { color: string; label: string; dashed?: boolean }[] }) {
  const c = useColors()
  return (
    <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: space.md }}>
      {items.map((it) => (
        <View key={it.label} style={{ flexDirection: 'row', alignItems: 'center', gap: 6 }}>
          <View style={{ width: it.dashed ? 14 : 10, height: it.dashed ? 0 : 10, borderRadius: 3, backgroundColor: it.dashed ? 'transparent' : it.color, borderTopWidth: it.dashed ? 2 : 0, borderStyle: 'dashed', borderColor: it.color }} />
          <Text style={{ color: c.muted, fontSize: 12 }}>{it.label}</Text>
        </View>
      ))}
    </View>
  )
}

/** Two thin bars on one scale: this week (solid) and last week (pale), so the change reads at a glance. */
export function PairBars({ now, before }: { now: number; before: number }) {
  const c = useColors()
  const max = Math.max(now, before, 1)
  return (
    <View style={{ gap: 3, marginTop: 6 }}>
      <View style={{ height: 6, borderRadius: 3, backgroundColor: c.track, overflow: 'hidden' }}>
        <View style={{ width: `${(now / max) * 100}%`, height: 6, borderRadius: 3, backgroundColor: c.primary }} />
      </View>
      <View style={{ height: 4, borderRadius: 2, backgroundColor: c.track, overflow: 'hidden' }}>
        <View style={{ width: `${(before / max) * 100}%`, height: 4, borderRadius: 2, backgroundColor: c.faint, opacity: 0.55 }} />
      </View>
    </View>
  )
}

/** A donut of what this week's learning was made of (topics, cards, notes read, articles saved). */
export function MixDonut({ counts }: { counts: WeekCounts }) {
  const c = useColors()
  const parts = [
    { label: 'Topics completed', value: counts.topics, color: c.primary },
    { label: 'Cards reviewed', value: counts.cards, color: '#3b6ea8' },
    { label: 'Notes read', value: counts.notesRead, color: '#0b7a57' },
    { label: 'Articles saved', value: counts.articles, color: '#a07cc5' },
  ]
  const total = parts.reduce((a, p) => a + p.value, 0)
  const size = 132
  const stroke = 22
  const r = (size - stroke) / 2
  const circ = 2 * Math.PI * r
  let offset = 0
  return (
    <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.lg }}
      accessible accessibilityLabel={total === 0 ? 'No learning activity yet this week' : `This week: ${parts.map((p) => `${p.value} ${p.label.toLowerCase()}`).join(', ')}`}>
      <View style={{ width: size, height: size, alignItems: 'center', justifyContent: 'center' }}>
        <Svg width={size} height={size} style={{ position: 'absolute' }}>
          <Circle cx={size / 2} cy={size / 2} r={r} stroke={c.track} strokeWidth={stroke} fill="none" />
          {total > 0 ? (
            <G rotation={-90} origin={`${size / 2}, ${size / 2}`}>
              {parts.filter((p) => p.value > 0).map((p) => {
                const len = (p.value / total) * circ
                const el = (
                  <Circle key={p.label} cx={size / 2} cy={size / 2} r={r} stroke={p.color} strokeWidth={stroke} fill="none"
                    strokeDasharray={`${Math.max(0, len - 2)} ${circ}`} strokeDashoffset={-offset} />
                )
                offset += len
                return el
              })}
            </G>
          ) : null}
        </Svg>
        <Text style={{ color: c.text, fontSize: 26, fontWeight: '800' }}>{total}</Text>
        <Text style={{ color: c.muted, fontSize: 11 }}>actions</Text>
      </View>
      <View style={{ flex: 1, gap: 8 }}>
        {parts.map((p) => (
          <View key={p.label} style={{ flexDirection: 'row', alignItems: 'center', gap: 8 }}>
            <View style={{ width: 10, height: 10, borderRadius: 3, backgroundColor: p.color }} />
            <Text style={{ color: c.text, fontSize: 13, flex: 1 }}>{p.label}</Text>
            <Text style={{ color: c.text, fontSize: 13, fontWeight: '700' }}>{p.value}</Text>
            <Text style={{ color: c.faint, fontSize: 11, width: 34, textAlign: 'right' }}>{total ? `${Math.round((p.value / total) * 100)}%` : ''}</Text>
          </View>
        ))}
      </View>
    </View>
  )
}

export const chartCard = (c: ReturnType<typeof useColors>) => ({
  backgroundColor: c.card, borderRadius: radius.card, borderWidth: 1, borderColor: c.border, padding: space.lg, gap: space.md,
})
