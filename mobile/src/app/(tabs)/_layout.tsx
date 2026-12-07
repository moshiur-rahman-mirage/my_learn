import Ionicons from '@expo/vector-icons/Ionicons'
import { router } from 'expo-router'
import { Tabs } from 'expo-router/js-tabs'
import { Pressable, View, type ColorValue } from 'react-native'
import { useSync } from '@/sync/useSync'
import { HeaderAction } from '@/ui/components'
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
        // same as type.display, which the tabs that draw their own title use (Home, Library, Flashcards, Profile)
        headerTitleStyle: { fontFamily: design.headFont, fontSize: 30 },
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
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: 8, marginRight: 16 }}>
              <HeaderAction icon="document-attach-outline" label="Import" accessibilityLabel="Import a plan from CSV or Excel" onPress={() => router.push('/import')} />
              <HeaderAction icon="add" label="New" accessibilityLabel="New plan" primary onPress={() => router.push('/plan-form')} />
            </View>
          ),
        }}
      />
      <Tabs.Screen
        name="books"
        options={{
          title: 'Library',
          // drawn by the screen (LibraryHeader), exactly like the Articles side
          headerShown: false,
          tabBarAccessibilityLabel: 'Library',
          tabBarIcon: icon('bookmarks', 'bookmarks-outline'),
        }}
      />
      <Tabs.Screen name="saved" options={{ title: 'Saved', headerShown: false, tabBarAccessibilityLabel: 'Saved articles', tabBarIcon: icon('newspaper', 'newspaper-outline') }} />
      <Tabs.Screen
        name="short-read"
        options={{
          title: 'Short Read',
          tabBarAccessibilityLabel: 'Short Read',
          tabBarIcon: icon('book', 'book-outline'),
          // reached from Home ("More picks"), no longer a tab of its own: give it a way back
          headerLeft: () => (
            <Pressable onPress={() => (router.canGoBack() ? router.back() : router.navigate('/'))} hitSlop={12} style={{ marginLeft: 16, marginRight: 8 }} accessibilityRole="button" accessibilityLabel="Back">
              <Ionicons name="arrow-back" size={24} color={c.text} />
            </Pressable>
          ),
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
