import type React from 'react'
import { Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import Svg, { Defs, LinearGradient, Rect, Stop } from 'react-native-svg'

/** Pairs of gradient colours; a plan always gets the same one (hash of its name). */
const GRADIENTS: [string, string][] = [
  ['#3f7f78', '#2c5c57'], // deep teal
  ['#4f6d9a', '#384f73'], // slate blue
  ['#6f7f4a', '#525f35'], // olive
  ['#b0694a', '#8a4f36'], // terracotta
  ['#7a5a83', '#5b4262'], // plum
  ['#3d7a96', '#2b5a6f'], // ocean
  ['#a8874f', '#7f6538'], // ochre
  ['#5c6670', '#434b53'], // graphite
  ['#4f8a66', '#3a684c'], // forest
  ['#9a5f6f', '#764654'], // rosewood
]

/** A fitting icon from words in the plan name; a book otherwise. */
const ICONS: [RegExp, keyof typeof Ionicons.glyphMap][] = [
  [/java|spring|kotlin/i, 'cafe'],
  [/aws|cloud|azure|gcp|devops|docker|kubernetes/i, 'cloud'],
  [/math|calculus|algebra|geometry|trigonometry|statistic|probability|linear/i, 'calculator'],
  [/dsa|algorithm|data struct|leetcode/i, 'git-network'],
  [/node|javascript|typescript|react|vue|web/i, 'logo-nodejs'],
  [/python|django|flask/i, 'logo-python'],
  [/design|architect|system/i, 'construct'],
  [/account|finance|mba|business|odoo|economics/i, 'briefcase'],
  [/analyst|data|sql|bi\b/i, 'stats-chart'],
  [/manager|leader|engineering-manager/i, 'people'],
  [/language|english|french|spanish|german/i, 'language'],
]

export function hashOf(s: string): number {
  let h = 0
  for (let i = 0; i < s.length; i++) h = (h * 31 + s.charCodeAt(i)) | 0
  return Math.abs(h)
}

export function coverFor(name: string): { from: string; to: string; icon: keyof typeof Ionicons.glyphMap } {
  const [from, to] = GRADIENTS[hashOf(name) % GRADIENTS.length]
  const icon = ICONS.find(([re]) => re.test(name))?.[1] ?? 'book'
  return { from, to, icon }
}

function initials(name: string): string {
  const all = name.replace(/[-_]/g, ' ').split(/\s+/).filter((w) => /[\p{L}\p{N}]/u.test(w))
  // prefer words that start with a letter: "Odoo 19 Developer" is OD, not O1 (which reads as "01")
  const lettered = all.filter((w) => /^\p{L}/u.test(w))
  const words = lettered.length ? lettered : all
  const first = (w: string) => Array.from(w)[0] ?? ''
  return (words.length >= 2 ? first(words[0]) + first(words[1]) : Array.from(words[0] ?? '?').slice(0, 2).join('')).toUpperCase()
}

/** A generated "book cover" for a plan: gradient, icon and initials. */
export function PlanCover({ name, width = 64, height = 86 }: { name: string; width?: number; height?: number }) {
  const { from, to, icon } = coverFor(name)
  const id = `g${hashOf(name)}`
  return (
    <View style={{ width, height, borderRadius: 12, overflow: 'hidden', elevation: 4, shadowColor: '#000', shadowOpacity: 0.25, shadowRadius: 6, shadowOffset: { width: 0, height: 3 } }} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
      <Svg width={width} height={height} style={{ position: 'absolute' }}>
        <Defs>
          <LinearGradient id={id} x1="0" y1="0" x2="1" y2="1">
            <Stop offset="0" stopColor={from} />
            <Stop offset="1" stopColor={to} />
          </LinearGradient>
        </Defs>
        <Rect x="0" y="0" width={width} height={height} fill={`url(#${id})`} />
        <Rect x="0" y="0" width={5} height={height} fill="#00000022" />
      </Svg>
      <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center', gap: 4 }}>
        <Ionicons name={icon} size={Math.min(52, Math.round(width * 0.38))} color="#ffffffee" />
        <Text style={{ color: '#ffffffcc', fontWeight: '900', fontSize: Math.min(24, Math.round(width * 0.17)), letterSpacing: 1.5 }}>{initials(name)}</Text>
      </View>
    </View>
  )
}

/**
 * A wide cover for a note or article: its plan's gradient and icon, with soft shapes, so notes
 * from one plan look like they belong together. Children sit on top (labels, numbers).
 */
export function ArticleCover({ seed, height, radiusTop = 18, children }: {
  seed: string
  height: number
  radiusTop?: number
  children?: React.ReactNode
}) {
  const { from, to, icon } = coverFor(seed)
  const id = `a${hashOf(seed)}`
  return (
    <View style={{ height, borderTopLeftRadius: radiusTop, borderTopRightRadius: radiusTop, overflow: 'hidden' }}>
      <Svg width="100%" height={height} style={{ position: 'absolute' }}>
        <Defs>
          <LinearGradient id={id} x1="0" y1="0" x2="1" y2="1">
            <Stop offset="0" stopColor={from} />
            <Stop offset="1" stopColor={to} />
          </LinearGradient>
        </Defs>
        <Rect x="0" y="0" width="100%" height={height} fill={`url(#${id})`} />
      </Svg>
      <View pointerEvents="none" style={{ position: 'absolute', right: -40, top: -50, width: 180, height: 180, borderRadius: 90, backgroundColor: '#ffffff14' }} />
      <View pointerEvents="none" style={{ position: 'absolute', left: -30, bottom: -70, width: 150, height: 150, borderRadius: 75, backgroundColor: '#0000001a' }} />
      <View pointerEvents="none" style={{ position: 'absolute', right: 18, bottom: 14 }} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
        <Ionicons name={icon} size={Math.min(64, height * 0.4)} color="#ffffff38" />
      </View>
      {children}
    </View>
  )
}
