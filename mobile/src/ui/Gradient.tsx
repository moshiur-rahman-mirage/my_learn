import { useId, useState, type ReactNode } from 'react'
import { StyleSheet, View, type LayoutChangeEvent, type StyleProp, type ViewStyle } from 'react-native'
import Svg, { Defs, LinearGradient, Rect, Stop } from 'react-native-svg'

/** A View with a diagonal two-stop gradient painted behind its children (honours borderRadius). */
export function Gradient({ colors, style, children, start, end }: { colors: [string, string]; start?: { x: number; y: number }; end?: { x: number; y: number }; style?: StyleProp<ViewStyle>; children?: ReactNode }) {
  const id = useId().replace(/[^a-zA-Z0-9]/g, '')
  const [size, setSize] = useState({ w: 0, h: 0 })
  const onLayout = (e: LayoutChangeEvent) => {
    const { width, height } = e.nativeEvent.layout
    setSize((p) => (p.w === width && p.h === height ? p : { w: width, h: height }))
  }
  return (
    <View style={[style, { overflow: 'hidden' }]} onLayout={onLayout}>
      {size.w > 0 ? (
        <Svg width={size.w} height={size.h} style={StyleSheet.absoluteFill} pointerEvents="none">
          <Defs>
            <LinearGradient id={id} x1={start?.x ?? 0} y1={start?.y ?? 0} x2={end?.x ?? 1} y2={end?.y ?? 1}>
              <Stop offset="0" stopColor={colors[0]} />
              <Stop offset="1" stopColor={colors[1]} />
            </LinearGradient>
          </Defs>
          <Rect x="0" y="0" width={size.w} height={size.h} fill={`url(#${id})`} />
        </Svg>
      ) : (
        <View style={[StyleSheet.absoluteFill, { backgroundColor: colors[0] }]} pointerEvents="none" />
      )}
      {children}
    </View>
  )
}
