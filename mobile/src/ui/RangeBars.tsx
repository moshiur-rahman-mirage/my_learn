import { useState } from 'react'
import { Pressable, Text, View } from 'react-native'
import Svg, { G, Line, Rect, Text as SvgText } from 'react-native-svg'
import { RANGES, type Bar, type RangeKey } from '@/domain/rangeCharts'
import { niceMax } from '@/domain/weeklyReview'
import { radius, space, useColors } from '@/ui/theme'

const parse = (d: string) => { const [y, m, day] = d.split('-').map(Number); return new Date(y, m - 1, day) }
const md = (d: string) => parse(d).toLocaleDateString(undefined, { day: 'numeric', month: 'short' })
const full = (d: string) => parse(d).toLocaleDateString(undefined, { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' })

/** Week / Month / 3 months / Year: one choice that drives both charts. */
export function RangePicker({ value, onChange }: { value: RangeKey; onChange: (k: RangeKey) => void }) {
  const c = useColors()
  return (
    <View style={{ flexDirection: 'row', gap: space.sm }} accessibilityRole="tablist">
      {RANGES.map((r) => {
        const on = r.key === value
        return (
          <Pressable key={r.key} onPress={() => onChange(r.key)} accessibilityRole="tab" accessibilityState={{ selected: on }}
            style={{ flex: 1, minHeight: 40, alignItems: 'center', justifyContent: 'center', borderRadius: radius.md, backgroundColor: on ? c.primary : c.chipOn }}>
            <Text style={{ color: on ? c.primaryText : c.text, fontWeight: '700', fontSize: 13 }} numberOfLines={1}>{r.label}</Text>
          </Pressable>
        )
      })}
    </View>
  )
}

/**
 * One bar per day (Month) or per week (3 months, Year), with the same stretch one range earlier as a pale bar
 * behind it and a dashed line for the goal. Tap a bar to read it.
 */
export function RangeBars({ bars, bucket, goal, selected, onSelect }: { bars: Bar[]; bucket: number; goal: number; selected: number; onSelect: (i: number) => void }) {
  const c = useColors()
  const [width, setWidth] = useState(0)
  const height = 170
  const top = 18
  const bottom = 26
  const left = 30
  const plotH = height - top - bottom
  const n = bars.length
  const target = goal * bucket
  const max = niceMax(Math.max(target, ...bars.map((b) => b.actions), ...bars.map((b) => b.prev), 1))
  const slot = width > left ? (width - left) / n : 0
  const y = (v: number) => top + plotH - (v / max) * plotH
  const labelEvery = Math.ceil(n / 6)
  const showValues = n <= 14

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
          {bars.map((b, i) => {
            const cx = left + slot * i + slot / 2
            const isSel = i === selected
            const w = Math.max(2, slot * 0.5)
            const pw = Math.max(3, slot * 0.82)
            const show = (n - 1 - i) % labelEvery === 0
            return (
              <G key={b.start}>
                {isSel ? <Rect x={left + slot * i} y={top - 12} width={slot} height={plotH + 12 + bottom - 4} rx={Math.min(8, slot / 2)} fill={c.chipOn} /> : null}
                {b.prev > 0 ? <Rect x={cx - pw / 2} y={y(b.prev)} width={pw} height={(b.prev / max) * plotH} rx={Math.min(4, pw / 2)} fill={c.track} /> : null}
                {b.actions > 0 ? <Rect x={cx - w / 2} y={y(b.actions)} width={w} height={(b.actions / max) * plotH} rx={Math.min(4, w / 2)} fill={c.primary} opacity={isSel || i === n - 1 ? 1 : 0.75} /> : null}
                {showValues && b.actions > 0 ? <SvgText x={cx} y={y(b.actions) - 5} fontSize={11} fontWeight="700" fill={c.text} textAnchor="middle">{b.actions}</SvgText> : null}
                {show ? <SvgText x={i === n - 1 ? width - 2 : cx} y={height - 8} fontSize={11} fontWeight={isSel ? '800' : '400'} fill={isSel ? c.text : c.muted} textAnchor={i === n - 1 ? 'end' : 'middle'}>{bucket === 1 ? String(parse(b.end).getDate()) : md(b.start)}</SvgText> : null}
              </G>
            )
          })}
          <Line x1={left} x2={width} y1={y(target)} y2={y(target)} stroke={c.done} strokeWidth={1.5} strokeDasharray="5 4" />
        </Svg>
      ) : null}
      {width > 0 ? bars.map((b, i) => (
        <Pressable key={b.start} onPress={() => onSelect(i)} accessibilityRole="button" accessibilityState={{ selected: i === selected }}
          accessibilityLabel={`${bucket === 1 ? full(b.end) : `${md(b.start)} to ${md(b.end)}`}: ${b.actions} learning actions. Tap for details.`}
          style={{ position: 'absolute', left: left + slot * i, width: slot, top: 0, height }} />
      )) : null}
    </View>
  )
}

/** The tapped bar in words: its total, whether it reached the goal, and how it compares with the stretch before. */
export function RangeBarDetail({ bar, bucket, goal, earlier }: { bar: Bar; bucket: number; goal: number; earlier: string }) {
  const c = useColors()
  const target = goal * bucket
  const diff = bar.actions - bar.prev
  const vs = diff === 0 ? `Same as ${earlier} (${bar.prev})` : `${diff > 0 ? '+' : '−'}${Math.abs(diff)} vs ${earlier} (${bar.prev})`
  const hit = bar.actions >= target
  return (
    <View accessible accessibilityLiveRegion="polite" style={{ backgroundColor: c.chipOn, borderRadius: radius.md, padding: space.md, gap: 4 }}>
      <View style={{ flexDirection: 'row', justifyContent: 'space-between', alignItems: 'baseline' }}>
        <Text style={{ color: c.text, fontSize: 15, fontWeight: '800' }}>{bucket === 1 ? full(bar.end) : `${md(bar.start)} – ${md(bar.end)}`}</Text>
        <Text style={{ color: c.text, fontSize: 18, fontWeight: '800' }}>{bar.actions}</Text>
      </View>
      <Text style={{ color: hit ? c.done : c.muted, fontSize: 12, fontWeight: '700' }}>
        {hit ? `Goal reached (${bar.actions}/${target})` : `${bar.actions}/${target} of the ${bucket === 1 ? 'daily' : 'weekly'} goal`} · {vs}
      </Text>
      {bucket > 1 ? (
        <View style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
          <Text style={{ color: c.muted, fontSize: 13 }}>Active days</Text>
          <Text style={{ color: c.text, fontSize: 13, fontWeight: '700' }}>{bar.activeDays} of {bucket}</Text>
        </View>
      ) : null}
    </View>
  )
}
