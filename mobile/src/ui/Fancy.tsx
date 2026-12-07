import { reduceMotion } from '@/platform/motion'
import { useEffect, useState, type ReactNode } from 'react'
import { Animated, Pressable, StyleSheet, View, type PressableProps, type StyleProp, type ViewStyle } from 'react-native'
import Svg, { Circle, Defs, LinearGradient, Rect, Stop } from 'react-native-svg'
import { useColors, useDesign } from './theme'

/** Scales a #rrggbb colour (f < 1 darker, f > 1 lighter); anything else is returned unchanged. */
export function shade(hex: string, f: number): string {
  const m = /^#([0-9a-f]{6})$/i.exec(hex)
  if (!m) return hex
  const n = parseInt(m[1], 16)
  const ch = (v: number) => Math.max(0, Math.min(255, Math.round(v * f))).toString(16).padStart(2, '0')
  return `#${ch((n >> 16) & 255)}${ch((n >> 8) & 255)}${ch(n & 255)}`
}

let gradientCount = 0

/** A rounded tile filled with a soft diagonal gradient of one colour. Children are centred on top. */
export function GradientTile({ color, style, children }: { color: string; style?: StyleProp<ViewStyle>; children?: ReactNode }) {
  const [id] = useState(() => `grad${++gradientCount}`)
  const d = useDesign()
  const c = useColors()
  const flat = d.id === 'editorial'
  // Playful wears a bold outline like its cards; Editorial stays flat and solid
  const outline = d.shadow === 'hard' ? { borderWidth: d.borderWidth, borderColor: c.border } : null
  return (
    <View style={[{ overflow: 'hidden', alignItems: 'center', justifyContent: 'center', backgroundColor: color }, outline, style]}>
      {flat ? null : <Svg style={StyleSheet.absoluteFill} width="100%" height="100%" pointerEvents="none">
        <Defs>
          <LinearGradient id={id} x1="0" y1="0" x2="1" y2="1">
            <Stop offset="0" stopColor={shade(color, 1.18)} />
            <Stop offset="1" stopColor={shade(color, 0.68)} />
          </LinearGradient>
        </Defs>
        <Rect x="0" y="0" width="100%" height="100%" fill={`url(#${id})`} />
      </Svg>}
      {children}
    </View>
  )
}

/** A thin circular progress ring (0..1) drawn around whatever sits inside it. */
export function ProgressRing({ size, stroke, fraction, color, track, children }: {
  size: number; stroke: number; fraction: number; color: string; track: string; children?: ReactNode
}) {
  const r = (size - stroke) / 2
  const len = 2 * Math.PI * r
  const f = Math.max(0, Math.min(1, fraction))
  return (
    <View style={{ width: size, height: size, alignItems: 'center', justifyContent: 'center' }}>
      <Svg width={size} height={size} style={StyleSheet.absoluteFill} pointerEvents="none">
        <Circle cx={size / 2} cy={size / 2} r={r} stroke={track} strokeWidth={stroke} fill="none" />
        <Circle cx={size / 2} cy={size / 2} r={r} stroke={color} strokeWidth={stroke} fill="none" strokeLinecap="round"
          strokeDasharray={`${len * f} ${len}`} transform={`rotate(-90 ${size / 2} ${size / 2})`} />
      </Svg>
      {children}
    </View>
  )
}

/** Pressable that dips slightly while pressed. */
export function PressScale({ style, scale = 0.97, ...rest }: PressableProps & { scale?: number; style?: StyleProp<ViewStyle> }) {
  return <Pressable {...rest} style={({ pressed }) => [style, { transform: [{ scale: pressed ? scale : 1 }], opacity: pressed ? 0.92 : 1 }]} />
}

/** Fades (and lifts 6px) its children in when first shown. */
export function FadeIn({ children, delay = 0, style }: { children: ReactNode; delay?: number; style?: StyleProp<ViewStyle> }) {
  const [v] = useState(() => new Animated.Value(reduceMotion() ? 1 : 0))
  useEffect(() => { Animated.timing(v, { toValue: 1, duration: reduceMotion() ? 0 : 260, delay: reduceMotion() ? 0 : delay, useNativeDriver: true }).start() }, [v, delay])
  return <Animated.View style={[style, { opacity: v, transform: [{ translateY: v.interpolate({ inputRange: [0, 1], outputRange: [6, 0] }) }] }]}>{children}</Animated.View>
}

const SHADOWS = {
  lg: { shadowColor: '#000', shadowOpacity: 0.22, shadowRadius: 12, shadowOffset: { width: 0, height: 6 }, elevation: 8 },
  md: { shadowColor: '#000', shadowOpacity: 0.2, shadowRadius: 8, shadowOffset: { width: 0, height: 4 }, elevation: 5 },
  sm: { shadowColor: '#000', shadowOpacity: 0.18, shadowRadius: 4, shadowOffset: { width: 0, height: 2 }, elevation: 3 },
} as const

/** A soft drop shadow for the current design: none for the flat and outlined designs (Editorial, Playful) and dark glass (Aurora). */
export function useShadow(size: keyof typeof SHADOWS = 'lg'): ViewStyle {
  const d = useDesign()
  return d.shadow === 'hard' || d.id === 'editorial' || d.glass ? {} : SHADOWS[size]
}
