import { useEffect, useRef, useState, type ReactNode } from 'react'
import { Animated, PanResponder, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'

interface Side {
  icon: keyof typeof Ionicons.glyphMap
  color: string
  onTrigger: () => void
}

const TRIGGER = 88

/**
 * A row that follows a horizontal drag and runs an action when released far enough: drag right for `right`,
 * left for `left`. The row always springs back (the list reloads with the new state). Vertical scrolling is untouched.
 */
export function SwipeRow({ left, right, children }: { left?: Side; right?: Side; children: ReactNode }) {
  const [x] = useState(() => new Animated.Value(0))
  const [dir, setDir] = useState<'left' | 'right' | null>(null)
  const sides = useRef({ left, right })
  useEffect(() => { sides.current = { left, right } })
  // eslint-disable-next-line react-hooks/refs -- handlers only touch refs from gesture callbacks, never during render
  const [pan] = useState(() => PanResponder.create({
    onMoveShouldSetPanResponder: (_e, g) => Math.abs(g.dx) > 14 && Math.abs(g.dx) > Math.abs(g.dy) * 2,
    onPanResponderTerminationRequest: () => false,
    onPanResponderMove: (_e, g) => {
      const allowed = g.dx > 0 ? sides.current.right : sides.current.left
      if (!allowed) return
      setDir(g.dx > 0 ? 'right' : 'left')
      x.setValue(Math.max(-140, Math.min(140, g.dx)))
    },
    onPanResponderRelease: (_e, g) => {
      const side = g.dx > 0 ? sides.current.right : sides.current.left
      if (side && Math.abs(g.dx) >= TRIGGER) side.onTrigger()
      Animated.spring(x, { toValue: 0, useNativeDriver: true, bounciness: 0 }).start(() => setDir(null))
    },
    onPanResponderTerminate: () => { Animated.spring(x, { toValue: 0, useNativeDriver: true }).start(() => setDir(null)) },
  }))
  const side = dir === 'right' ? right : dir === 'left' ? left : undefined
  return (
    <View>
      {side ? (
        <View style={{ position: 'absolute', top: 0, bottom: 0, left: 0, right: 0, backgroundColor: side.color, justifyContent: 'center', alignItems: dir === 'right' ? 'flex-start' : 'flex-end', paddingHorizontal: 24 }}>
          <Ionicons name={side.icon} size={26} color="#fff" />
        </View>
      ) : null}
      <Animated.View style={{ transform: [{ translateX: x }] }} {...pan.panHandlers}>{children}</Animated.View>
    </View>
  )
}
