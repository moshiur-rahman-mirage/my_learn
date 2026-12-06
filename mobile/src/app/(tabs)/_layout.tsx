import Ionicons from '@expo/vector-icons/Ionicons'
import { router } from 'expo-router'
import { Tabs } from 'expo-router/js-tabs'
import { Pressable, View, type ColorValue } from 'react-native'
import { useSync } from '@/sync/useSync'
import { pickAndAddBooks } from '@/ui/bookImport'
import { useColors, useDesign } from '@/ui/theme'

type IconName = keyof typeof Ionicons.glyphMap

/** Filled icon on the active tab, outline otherwise. */
function icon(active: IconName, inactive: IconName) {
  function TabIcon({ color, focused }: { color: ColorValue; size: number; focused: boolean }) {
    return <Ionicons name={focused ? active : inactive} color={color as string} size={24} />
  }
  return TabIcon
}

export default function TabsLayout() {
  const c = useColors()
  const design = useDesign()
  const syncError = useSync((s) => s.lastError)
  return (
    <Tabs
      // the bottom navigation is drawn by the root layout (ui/BottomNav), so it also shows on pushed screens
      tabBar={() => null}
      screenOptions={{
        headerStyle: { backgroundColor: c.bg },
        headerShadowVisible: false,
        headerTitleStyle: { fontFamily: design.headFont, fontSize: 24 },
        headerTintColor: c.text,
        sceneStyle: { backgroundColor: c.bg },
        freezeOnBlur: true,
      }}
    >
      <Tabs.Screen name="index" options={{ title: 'Home', headerShown: false, tabBarAccessibilityLabel: 'Home', tabBarIcon: icon('home', 'home-outline') }} />
      <Tabs.Screen
        name="plans"
        options={{
          title: 'Plans',
          tabBarAccessibilityLabel: 'Plans',
          tabBarIcon: icon('library', 'library-outline'),
          headerRight: () => (
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: 18, marginRight: 16 }}>
              <Pressable onPress={() => router.push('/import')} hitSlop={12} accessibilityRole="button" accessibilityLabel="Import a plan from CSV or Excel">
                <Ionicons name="cloud-download-outline" size={26} color={c.text} />
              </Pressable>
              <Pressable onPress={() => router.push('/plan-form')} hitSlop={12} accessibilityRole="button" accessibilityLabel="New plan">
                <Ionicons name="add-circle" size={30} color={c.primary} />
              </Pressable>
            </View>
          ),
        }}
      />
      <Tabs.Screen
        name="books"
        options={{
          title: 'Books',
          tabBarAccessibilityLabel: 'Books',
          tabBarIcon: icon('bookmarks', 'bookmarks-outline'),
          headerRight: () => (
            <Pressable onPress={() => void pickAndAddBooks()} hitSlop={12} style={{ marginRight: 16 }} accessibilityRole="button" accessibilityLabel="Add book or audiobook">
              <Ionicons name="add-circle" size={30} color={c.primary} />
            </Pressable>
          ),
        }}
      />
      <Tabs.Screen name="saved" options={{ title: 'Saved', headerShown: false, tabBarAccessibilityLabel: 'Saved articles', tabBarIcon: icon('newspaper', 'newspaper-outline') }} />
      <Tabs.Screen
        name="short-read"
        options={{
          title: 'Short Read',
          tabBarAccessibilityLabel: 'Short Read',
          tabBarIcon: icon('book', 'book-outline'),
        }}
      />
      <Tabs.Screen name="cards" options={{ title: 'Flashcards', headerShown: false, tabBarAccessibilityLabel: 'Flashcards', tabBarIcon: icon('albums', 'albums-outline') }} />
      <Tabs.Screen
        name="profile"
        options={{
          title: 'Profile',
          headerShown: false,
          tabBarAccessibilityLabel: syncError ? 'Profile, last sync failed' : 'Profile',
          tabBarIcon: icon('person-circle', 'person-circle-outline'),
          tabBarBadge: syncError ? '!' : undefined,
        }}
      />
    </Tabs>
  )
}
