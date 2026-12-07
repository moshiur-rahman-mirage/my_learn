import { ScrollView, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { Stack } from 'expo-router'
import { useMemo, useState } from 'react'
import { loadLibrary, useLibrary } from '@/data/books'
import { loadReadingTime, useReadingTime } from '@/data/readingTime'
import { loadDays } from '@/data/yearTrend'
import { today as todayLocal } from '@/domain/dates'
import { barsFor, rangeDays, rangeLabel, type RangeKey } from '@/domain/rangeCharts'
import { buildTrend } from '@/domain/yearTrend'
import { loadWeeklyReview } from '@/data/weeklyReview'
import { usePrefs } from '@/state/prefs'
import { useQuery } from '@/state/useQuery'
import { Card, ErrorText, Loading } from '@/ui/components'
import { chartCard, DailyBars, DayDetail, Legend, MixDonut } from '@/ui/WeekCharts'
import { RangeBarDetail, RangeBars, RangePicker } from '@/ui/RangeBars'
import { TrendDetail, TrendLine, TrendSummary } from '@/ui/YearTrendChart'
import { space, useColors } from '@/ui/theme'

const dayLabel = (d: string) => { const [y, m, day] = d.split('-').map(Number); return new Date(y, m - 1, day).toLocaleDateString(undefined, { day: 'numeric', month: 'short' }) }

/** The last 7 days compared with the 7 before, from the plan database and the phone's reading-time file. */
export default function WeeklyReviewScreen() {
  const c = useColors()
  const goal = usePrefs((s) => s.dailyGoal)
  const [picked, setPicked] = useState<number | null>(null) // the tapped day; today until you tap one
  const [range, setRange] = useState<RangeKey>('week') // one choice for both charts
  const [barPick, setBarPick] = useState<number | null>(null)
  const [trendPick, setTrendPick] = useState<number | null>(null)
  const days = useQuery(async (db) => loadDays(db), 'days3y')
  const today = todayLocal()
  const bars = useMemo(() => (days.data ? barsFor(days.data, today, range) : null), [days.data, today, range])
  const trend = useMemo(() => (days.data ? buildTrend(days.data, today, rangeDays(range)) : null), [days.data, today, range])
  const pick = (k: RangeKey) => { setRange(k); setBarPick(null); setTrendPick(null) }
  const earlier = range === 'week' ? 'last week' : range === 'month' ? 'the 30 days before' : range === 'quarter' ? 'the 13 weeks before' : 'a year ago'
  const { data, error } = useQuery(async (db) => {
    await Promise.all([loadReadingTime(), useLibrary.getState().loaded ? null : loadLibrary()])
    const audioIds = new Set(useLibrary.getState().books.filter((b) => b.format === 'audio').map((b) => b.id))
    return loadWeeklyReview(db, useReadingTime.getState().days, audioIds, goal)
  }, `weekly:${goal}`)

  return (
    <ScrollView style={{ backgroundColor: c.bg }} contentContainerStyle={{ padding: space.lg, gap: space.lg, paddingBottom: 120 }}>
      <Stack.Screen options={{ title: 'Weekly review' }} />
      {!data ? (error ? <ErrorText message={error} /> : <Loading />) : (
        <>
          <View style={{ gap: 2 }}>
            <Text style={{ color: c.text, fontSize: 22, fontWeight: '800' }}>{dayLabel(data.from)} to {dayLabel(data.to)}</Text>
            <Text style={{ color: c.muted, fontSize: 13 }}>The last 7 days, compared with the 7 days before.</Text>
          </View>
          <Card style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.lg }}>
            <Ionicons name="flame" size={26} color={data.streak > 0 ? '#e8833a' : c.faint} />
            <View style={{ flex: 1 }}>
              <Text style={{ color: c.text, fontSize: 20, fontWeight: '800' }}>{data.streak} day{data.streak === 1 ? '' : 's'} streak</Text>
              <Text style={{ color: c.muted, fontSize: 13 }}>{data.streak > 0 ? 'Keep it alive with one action today.' : 'Do one learning action to start one.'}</Text>
            </View>
          </Card>
          <RangePicker value={range} onChange={pick} />
          {range === 'week' ? (
            <View style={chartCard(c)}>
              <Text style={{ color: c.text, fontSize: 16, fontWeight: '800' }}>Your week, day by day</Text>
              <Text style={{ color: c.muted, fontSize: 12 }}>Learning actions per day: topics ticked, cards reviewed, notes read. Tap a day for details.</Text>
              <DailyBars daily={data.daily} lastDaily={data.lastDaily} goal={goal} selected={picked ?? data.daily.length - 1} onSelect={setPicked} />
              <DayDetail point={data.daily[picked ?? data.daily.length - 1]} lastPoint={data.lastDaily[picked ?? data.daily.length - 1]} goal={goal} isToday={(picked ?? data.daily.length - 1) === data.daily.length - 1} />
              <Legend items={[{ color: c.primary, label: 'This week' }, { color: c.track, label: 'Last week' }, { color: c.done, label: `Goal ${goal}/day`, dashed: true }]} />
            </View>
          ) : bars ? (
            <View style={chartCard(c)}>
              <Text style={{ color: c.text, fontSize: 16, fontWeight: '800' }}>{rangeLabel(range)}, {bars.bucket === 1 ? 'day by day' : 'week by week'}</Text>
              <Text style={{ color: c.muted, fontSize: 12 }}>Learning actions per {bars.bucket === 1 ? 'day' : 'week'}. Tap a bar for details.</Text>
              <RangeBars bars={bars.bars} bucket={bars.bucket} goal={goal} selected={barPick ?? bars.bars.length - 1} onSelect={setBarPick} />
              <RangeBarDetail bar={bars.bars[barPick ?? bars.bars.length - 1]} bucket={bars.bucket} goal={goal} earlier={earlier} />
              <Legend items={[{ color: c.primary, label: 'Now' }, { color: c.track, label: earlier.charAt(0).toUpperCase() + earlier.slice(1) }, { color: c.done, label: `Goal ${goal}/${bars.bucket === 1 ? 'day' : 'week'}`, dashed: true }]} />
            </View>
          ) : <Loading />}
          {trend ? (
            <View style={chartCard(c)}>
              <Text style={{ color: c.text, fontSize: 16, fontWeight: '800' }}>Trend, {rangeLabel(range).toLowerCase()}</Text>
              <Text style={{ color: c.muted, fontSize: 12 }}>
                {trend.trimmed ? `Since your first activity on ${dayLabel(trend.from)}. ` : ''}Learning actions per day, smoothed over 7 days. Tap the line to read a day.
              </Text>
              <TrendSummary trend={trend} />
              <TrendLine trend={trend} goal={goal} selected={trendPick ?? trend.points.length - 1} onSelect={setTrendPick} />
              <TrendDetail trend={trend} index={trendPick ?? trend.points.length - 1} goal={goal} />
              <Legend items={[{ color: c.primary, label: '7-day average' }, { color: c.muted, label: `Goal ${goal}/day`, dashed: true }]} />
            </View>
          ) : null}
          <View style={chartCard(c)}>
            <Text style={{ color: c.text, fontSize: 16, fontWeight: '800' }}>Where your effort went</Text>
            <MixDonut counts={data.thisWeek} />
          </View>
          <Text style={{ color: c.muted, fontSize: 12 }}>
            Reading and listening time is kept on this phone only. For cards, only each card&apos;s latest review is stored, so a card reviewed again this week counts for this week only.
          </Text>
        </>
      )}
    </ScrollView>
  )
}
