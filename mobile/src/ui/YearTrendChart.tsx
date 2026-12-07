import { useState } from 'react'
import { Pressable, Text, View } from 'react-native'
import Svg, { Circle, G, Line, Path, Text as SvgText } from 'react-native-svg'
import { niceMax } from '@/domain/weeklyReview'
import { axisTicks, type Trend } from '@/domain/yearTrend'
import { radius, space, useColors } from '@/ui/theme'

const fullDay = (d: string) => {
  const [y, m, day] = d.split('-').map(Number)
  return new Date(y, m - 1, day).toLocaleDateString(undefined, { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' })
}
const short = (d: string) => {
  const [y, m, day] = d.split('-').map(Number)
  return new Date(y, m - 1, day).toLocaleDateString(undefined, { day: 'numeric', month: 'short' })
}
const one = (n: number) => (Math.round(n * 10) / 10).toString()

/** Totals for the span, in three numbers. */
export function TrendSummary({ trend }: { trend: Trend }) {
  const c = useColors()
  const cells: [string, string, string][] = [
    ['Actions', trend.total.toLocaleString('en-US'), `${one(trend.perDay)} a day`],
    ['Active days', String(trend.activeDays), `of ${trend.points.length}`],
    ['Best week', String(trend.best.sum), `ending ${short(trend.best.end)}`],
  ]
  return (
    <View style={{ flexDirection: 'row', gap: space.sm }}>
      {cells.map(([label, value, sub]) => (
        <View key={label} style={{ flex: 1, backgroundColor: c.chipOn, borderRadius: radius.md, padding: space.sm, gap: 1 }}>
          <Text style={{ color: c.muted, fontSize: 11 }}>{label}</Text>
          <Text style={{ color: c.text, fontSize: 20, fontWeight: '800' }}>{value}</Text>
          <Text style={{ color: c.muted, fontSize: 11 }} numberOfLines={1}>{sub}</Text>
        </View>
      ))}
    </View>
  )
}

/**
 * The last 365 days as one smooth line (7-day average of daily actions) with a soft fill, a dashed line
 * for your daily goal, and month names along the bottom. Tap anywhere to read that day.
 */
export function TrendLine({ trend, goal, selected, onSelect }: { trend: Trend; goal: number; selected: number; onSelect: (i: number) => void }) {
  const c = useColors()
  const [width, setWidth] = useState(0)
  const height = 180
  const top = 16
  const bottom = 24
  const left = 30
  const right = 12
  const plotH = height - top - bottom
  const pts = trend.points
  const n = pts.length
  const max = niceMax(Math.ceil(Math.max(goal, ...pts.map((p) => p.avg7))))
  const plotW = Math.max(1, width - left - right)
  const x = (i: number) => left + (n === 1 ? plotW / 2 : (plotW * i) / (n - 1))
  const y = (v: number) => top + plotH - (v / max) * plotH
  const line = pts.map((p, i) => `${i === 0 ? 'M' : 'L'}${x(i).toFixed(1)} ${y(p.avg7).toFixed(1)}`).join(' ')
  const area = `${line} L${x(n - 1).toFixed(1)} ${y(0)} L${x(0).toFixed(1)} ${y(0)} Z`
  const ticks = axisTicks(pts)
  const sel = pts[selected]
  const pick = (locationX: number) => onSelect(Math.max(0, Math.min(n - 1, Math.round(((locationX - left) / plotW) * (n - 1)))))

  return (
    <View onLayout={(e) => setWidth(e.nativeEvent.layout.width)} style={{ height }}>
      {width > 0 ? (
        <>
          <Svg width={width} height={height}>
            {[0, 0.5, 1].map((f) => (
              <G key={f}>
                <Line x1={left} x2={width - right} y1={y(max * f)} y2={y(max * f)} stroke={c.border} strokeWidth={1} />
                <SvgText x={left - 6} y={y(max * f) + 4} fontSize={10} fill={c.faint} textAnchor="end">{Math.round(max * f)}</SvgText>
              </G>
            ))}
            <Path d={area} fill={c.primary} opacity={0.12} />
            <Line x1={left} x2={width - right} y1={y(goal)} y2={y(goal)} stroke={c.muted} strokeWidth={1.5} strokeDasharray="5 4" />
            <Path d={line} stroke={c.primary} strokeWidth={2.5} fill="none" strokeLinecap="round" strokeLinejoin="round" />
            {sel ? (
              <G>
                <Line x1={x(selected)} x2={x(selected)} y1={top} y2={top + plotH} stroke={c.muted} strokeWidth={1} />
                <Circle cx={x(selected)} cy={y(sel.avg7)} r={5.5} fill={c.primary} stroke={c.card} strokeWidth={2} />
              </G>
            ) : null}
            {ticks.map((t) => (
              <SvgText key={t.index} x={t.index === n - 1 ? width - 2 : x(t.index)} y={height - 7} fontSize={11} fill={c.muted} textAnchor={t.index === n - 1 ? 'end' : 'middle'}>{t.label}</SvgText>
            ))}
          </Svg>
          <Pressable
            onPress={(e) => pick(e.nativeEvent.locationX)}
            accessibilityRole="adjustable"
            accessibilityLabel={`Learning actions over ${n} days. ${sel ? `${fullDay(sel.day)}: ${sel.actions} actions, ${one(sel.avg7)} a day over the week.` : ''}`}
            accessibilityActions={[{ name: 'increment', label: 'Next day' }, { name: 'decrement', label: 'Previous day' }]}
            onAccessibilityAction={(e) => onSelect(Math.max(0, Math.min(n - 1, selected + (e.nativeEvent.actionName === 'increment' ? 1 : -1))))}
            style={{ position: 'absolute', left: 0, top: 0, width, height }}
          />
        </>
      ) : null}
    </View>
  )
}

/** The tapped day: its own count, the week around it, and how that week compares with your usual. */
export function TrendDetail({ trend, index, goal }: { trend: Trend; index: number; goal: number }) {
  const c = useColors()
  const p = trend.points[index]
  if (!p) return null
  const usual = trend.perDay
  const vs = p.avg7 >= usual ? `${one(p.avg7 - usual)} above` : `${one(usual - p.avg7)} below`
  return (
    <View accessible accessibilityLiveRegion="polite" style={{ backgroundColor: c.chipOn, borderRadius: radius.md, padding: space.md, gap: 4 }}>
      <View style={{ flexDirection: 'row', justifyContent: 'space-between', alignItems: 'baseline' }}>
        <Text style={{ color: c.text, fontSize: 15, fontWeight: '800' }}>{fullDay(p.day)}</Text>
        <Text style={{ color: c.text, fontSize: 18, fontWeight: '800' }}>{p.actions}</Text>
      </View>
      <Text style={{ color: p.actions >= goal ? c.done : c.muted, fontSize: 12, fontWeight: '700' }}>
        {p.actions >= goal ? `Goal reached (${p.actions}/${goal})` : `${p.actions}/${goal} of the daily goal`}
      </Text>
      <View style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
        <Text style={{ color: c.muted, fontSize: 13 }}>That week (7 days)</Text>
        <Text style={{ color: c.text, fontSize: 13, fontWeight: '700' }}>{p.sum7} actions · {one(p.avg7)} a day</Text>
      </View>
      <View style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
        <Text style={{ color: c.muted, fontSize: 13 }}>Your usual</Text>
        <Text style={{ color: c.text, fontSize: 13, fontWeight: '700' }}>{one(usual)} a day ({vs})</Text>
      </View>
    </View>
  )
}
