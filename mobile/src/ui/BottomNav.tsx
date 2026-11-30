import { memo, useEffect, useState } from 'react'
import { Keyboard, Pressable, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, usePathname, type Href } from 'expo-router'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { haptic } from '@/platform/haptics'
import { useSync } from '@/sync/useSync'
import { useColors } from './theme'

type IconName = keyof typeof Ionicons.glyphMap

interface Tab {
  path: string
  label: string
  on: IconName
  off: IconName
}

const TABS: Tab[] = [
  { path: '/', label: 'Home', on: 'home', off: 'home-outline' },
  { path: '/plans', label: 'Plans', on: 'library', off: 'library-outline' },
  { path: '/short-read', label: 'Short Read', on: 'book', off: 'book-outline' },
  { path: '/cards', label: 'Cards', on: 'albums', off: 'albums-outline' },
  { path: '/profile', label: 'Profile', on: 'person-circle', off: 'person-circle-outline' },
]

/** Screens that get the whole display: reading mode. */
const hiddenOn = (pathname: string) => pathname.startsWith('/read/')

/**
 * The app's bottom navigation. It lives in the root layout, below every screen, so it stays put
 * when you open a plan, a topic or a note — everywhere except reading mode. Tapping a tab from a
 * deeper screen goes back to that tab.
 */
export function BottomNav() {
  const pathname = usePathname()
  const keyboard = useKeyboardVisible()
  // the tab you came from stays highlighted on deeper screens (a plan opened from Plans)
  const current = TABS.find((t) => t.path === pathname)?.path
  const [lastTab, setLastTab] = useState('/')
  if (current && current !== lastTab) setLastTab(current)
  if (hiddenOn(pathname) || keyboard) return null
  return <Bar active={current ?? lastTab} onTabRoot={current !== undefined} />
}

const Bar = memo(function Bar({ active, onTabRoot }: { active: string; onTabRoot: boolean }) {
  const c = useColors()
  const insets = useSafeAreaInsets()
  const syncError = useSync((s) => s.lastError)

  const go = (tab: Tab) => {
    if (onTabRoot && tab.path === active) return
    haptic.tap()
    if (router.canDismiss()) router.dismissAll()
    router.navigate(tab.path as Href)
  }

  return (
    <View
      style={{
        flexDirection: 'row', backgroundColor: c.card, borderTopWidth: 1, borderTopColor: c.border,
        paddingTop: 6, paddingBottom: insets.bottom + 4, paddingHorizontal: 4, elevation: 12,
      }}
    >
      {TABS.map((tab) => {
        const focused = tab.path === active
        const badge = tab.path === '/profile' && syncError
        return (
          <Pressable
            key={tab.path}
            onPress={() => go(tab)}
            accessibilityRole="tab"
            accessibilityState={{ selected: focused }}
            accessibilityLabel={badge ? `${tab.label}, last sync failed` : tab.label}
            style={{ flex: 1, alignItems: 'center', gap: 3, paddingVertical: 2 }}
          >
            <View style={{
              width: 52, height: 30, borderRadius: 15, alignItems: 'center', justifyContent: 'center',
              backgroundColor: focused ? c.chipOn : 'transparent',
            }}>
              <Ionicons name={focused ? tab.on : tab.off} size={22} color={focused ? c.primary : c.faint} />
              {badge ? (
                <View style={{ position: 'absolute', top: 1, right: 10, width: 9, height: 9, borderRadius: 5, backgroundColor: c.danger, borderWidth: 1.5, borderColor: c.card }} />
              ) : null}
            </View>
            <Text numberOfLines={1} style={{ fontSize: 10.5, fontWeight: focused ? '800' : '600', color: focused ? c.primary : c.faint }}>
              {tab.label}
            </Text>
          </Pressable>
        )
      })}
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
