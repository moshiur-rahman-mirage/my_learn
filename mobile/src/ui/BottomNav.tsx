import { memo, useEffect, useState, type ReactNode } from 'react'
import { Keyboard, Pressable, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, usePathname, type Href } from 'expo-router'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { haptic } from '@/platform/haptics'
import { useSync } from '@/sync/useSync'
import { useColors, useDesign } from './theme'

type IconName = keyof typeof Ionicons.glyphMap

interface Tab {
  path: string
  /** other screens that belong to this tab (Library holds Books and Saved articles) */
  also?: string[]
  label: string
  on: IconName
  off: IconName
}

const TABS: Tab[] = [
  { path: '/', label: 'Home', on: 'home', off: 'home-outline' },
  { path: '/plans', label: 'Plans', on: 'library', off: 'library-outline' },
  { path: '/books', also: ['/saved'], label: 'Library', on: 'bookmarks', off: 'bookmarks-outline' },
  { path: '/cards', label: 'Flashcards', on: 'albums', off: 'albums-outline' },
  { path: '/profile', label: 'Profile', on: 'person-circle', off: 'person-circle-outline' },
]

let lastLibrary = '/books'

/** Screens that get the whole display: reading mode. */
const hiddenOn = (pathname: string) => pathname === '/wake-alarm' || pathname.startsWith('/read/') || pathname.startsWith('/book/') || SECONDARY.includes(pathname)

/** Settings-like screens: the bar would claim you are on some tab, so it steps aside (back returns). */
const SECONDARY = ['/settings', '/alarm', '/plan-form', '/item-form', '/import', '/pair', '/sync', '/weekly-review', '/knowledge-map']

/**
 * The app's bottom navigation. It lives in the root layout, below every screen, so it stays put
 * when you open a plan, a topic or a note — everywhere except reading mode. Tapping a tab from a
 * deeper screen goes back to that tab.
 */
export function BottomNav() {
  const pathname = usePathname()
  const keyboard = useKeyboardVisible()
  // the tab you came from stays highlighted on deeper screens (a plan opened from Plans)
  const current = TABS.find((t) => t.path === pathname || t.also?.includes(pathname))?.path
  const [lastTab, setLastTab] = useState('/')
  // Library reopens on the side you left it (Books or Articles)
  useEffect(() => {
    if (pathname === '/books' || pathname === '/saved') lastLibrary = pathname
  }, [pathname])
  if (current && current !== lastTab) setLastTab(current)
  if (hiddenOn(pathname) || keyboard) return null
  return <Bar active={current ?? lastTab} onTabRoot={current !== undefined} />
}

const Bar = memo(function Bar({ active, onTabRoot }: { active: string; onTabRoot: boolean }) {
  const c = useColors()
  const d = useDesign()
  const insets = useSafeAreaInsets()
  const syncError = useSync((s) => s.lastError)

  const go = (tab: Tab) => {
    if (onTabRoot && tab.path === active) return
    haptic.tap()
    if (router.canDismiss()) router.dismissAll()
    router.navigate((tab.path === '/books' ? lastLibrary : tab.path) as Href)
  }

  const nav = d.nav
  const items = TABS.map((tab) => {
    const focused = tab.path === active
    const badge = tab.path === '/profile' && syncError
    const dot = badge ? (
      <View style={{ position: 'absolute', top: 1, right: nav === 'pill' ? 4 : 10, width: 9, height: 9, borderRadius: 5, backgroundColor: c.danger, borderWidth: 1.5, borderColor: c.card }} />
    ) : null
    const icon = (
      <Ionicons name={focused ? tab.on : tab.off} size={22} color={nav === 'line' ? (focused ? c.text : c.faint) : focused ? c.primary : c.faint} />
    )
    let body: ReactNode
    if (nav === 'pill') {
      body = (
        <View style={{ width: 46, height: 40, borderRadius: 20, alignItems: 'center', justifyContent: 'center', backgroundColor: focused ? c.chipOn : 'transparent' }}>
          {icon}
          {dot}
        </View>
      )
    } else if (nav === 'line') {
      body = (
        <>
          <View style={{ height: 30, alignItems: 'center', justifyContent: 'center' }}>
            {icon}
            {dot}
          </View>
          <Text numberOfLines={1} adjustsFontSizeToFit minimumFontScale={0.85} style={{ fontSize: 12, fontWeight: focused ? '800' : '600', color: focused ? c.text : c.muted }}>{tab.label}</Text>
          <View style={{ width: 18, height: 2, backgroundColor: focused ? c.primary : 'transparent' }} />
        </>
      )
    } else {
      body = (
        <>
          <View style={{ width: 52, height: 30, borderRadius: nav === 'floating' ? 15 : d.radius.pill === 999 ? 15 : 8, alignItems: 'center', justifyContent: 'center', backgroundColor: focused ? c.chipOn : 'transparent' }}>
            {icon}
            {dot}
          </View>
          <Text numberOfLines={1} adjustsFontSizeToFit minimumFontScale={0.85} style={{ fontSize: 12, fontWeight: focused ? '800' : '600', color: focused ? c.primary : c.muted }}>{tab.label}</Text>
        </>
      )
    }
    return (
      <Pressable
        key={tab.path}
        onPress={() => go(tab)}
        accessibilityRole="tab"
        accessibilityState={{ selected: focused }}
        accessibilityLabel={badge ? `${tab.label}, last sync failed` : tab.label}
        style={({ pressed }) => ({ flex: 1, alignItems: 'center', gap: nav === 'pill' ? 0 : 3, paddingVertical: nav === 'pill' ? 0 : 2, opacity: pressed ? 0.6 : 1, transform: [{ scale: pressed ? 0.94 : 1 }] })}
      >
        {body}
      </Pressable>
    )
  })

  if (nav === 'floating' || nav === 'pill') {
    const pill = nav === 'pill'
    return (
      <View style={{ backgroundColor: c.bg, paddingHorizontal: pill ? 28 : 14, paddingTop: 6, paddingBottom: insets.bottom + 8 }}>
        <View
          style={{
            flexDirection: 'row', backgroundColor: c.card, borderRadius: pill ? 999 : d.radius.lg, paddingVertical: pill ? 6 : 8, paddingHorizontal: 6,
            borderWidth: pill ? 1 : 0, borderColor: c.border, elevation: 8, shadowColor: c.shadowColor, shadowOpacity: 0.15, shadowRadius: 12, shadowOffset: { width: 0, height: 4 },
          }}
        >
          {items}
        </View>
      </View>
    )
  }
  return (
    <View
      style={{
        flexDirection: 'row', backgroundColor: nav === 'line' ? c.bg : c.card, borderTopWidth: d.borderWidth, borderTopColor: c.border,
        paddingTop: 6, paddingBottom: insets.bottom + 4, paddingHorizontal: 4, elevation: nav === 'line' ? 0 : 12,
      }}
    >
      {items}
    </View>
  )
})

function useKeyboardVisible(): boolean {
  const [visible, setVisible] = useState(false)
  useEffect(() => {
    const show = Keyboard.addListener('keyboardDidShow', () => setVisible(true))
    const hide = Keyboard.addListener('keyboardDidHide', () => setVisible(false))
    return () => {
      show.remove()
      hide.remove()
    }
  }, [])
  return visible
}
