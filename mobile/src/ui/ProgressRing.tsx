import type { ReactNode } from 'react'
import { View } from 'react-native'
import Svg, { Circle } from 'react-native-svg'
import { useColors } from './theme'

/** A circular progress indicator; `fraction` is 0..1 and `children` sit in the middle. */
export function ProgressRing({ fraction, size = 44, stroke = 5, label, children }: { fraction: number; size?: number; stroke?: number; label: string; children?: ReactNode }) {
  const c = useColors()
  const f = Math.max(0, Math.min(1, Number.isFinite(fraction) ? fraction : 0))
  const r = (size - stroke) / 2
  const circumference = 2 * Math.PI * r
  return (
    <View
      style={{ width: size, height: size, alignItems: 'center', justifyContent: 'center' }}
      accessibilityRole="progressbar"
      accessibilityLabel={label}
      accessibilityValue={{ min: 0, max: 100, now: Math.round(f * 100) }}
    >
      <Svg width={size} height={size} style={{ position: 'absolute' }}>
        <Circle cx={size / 2} cy={size / 2} r={r} stroke={c.track} strokeWidth={stroke} fill="none" />
        {f > 0 ? <Circle
          cx={size / 2} cy={size / 2} r={r} stroke={c.primary} strokeWidth={stroke} fill="none" strokeLinecap="round"
          strokeDasharray={`${circumference} ${circumference}`} strokeDashoffset={circumference * (1 - f)}
          transform={`rotate(-90 ${size / 2} ${size / 2})`}
        /> : null}
      </Svg>
      {children}
    </View>
  )
}
