import '@/platform/crypto'
import { Literata_400Regular, Literata_700Bold, useFonts } from '@expo-google-fonts/literata'
import { Fraunces_700Bold } from '@expo-google-fonts/fraunces'
import { PlusJakartaSans_800ExtraBold } from '@expo-google-fonts/plus-jakarta-sans'
import { SpaceGrotesk_700Bold } from '@expo-google-fonts/space-grotesk'
import { Stack, useRootNavigationState } from 'expo-router'
import { StatusBar } from 'expo-status-bar'
import { View } from 'react-native'
import { DbProvider, useDb } from '@/db/DbProvider'
import { PrefsLoader } from '@/state/PrefsLoader'
import { useDailyReminder } from '@/state/useDailyReminder'
import { useWakeAlarm } from '@/state/useWakeAlarm'
import { AppLockGate } from '@/ui/AppLock'
import { ArticleExtractorHost } from '@/ui/ArticleExtractorHost'
import { BottomNav } from '@/ui/BottomNav'
import { Celebrations } from '@/ui/Celebrations'
import { MiniPlayer } from '@/ui/MiniPlayer'
import { ReadQueueBar } from '@/ui/ReadQueueBar'
import { PomodoroBar } from '@/ui/PomodoroBar'
import { ShareIntentHandler } from '@/ui/ShareIntentHandler'
import { applyDefaultOrientation } from '@/platform/orientation'
import { useColors, useDesign } from '@/ui/theme'

// phones stay portrait, tablets and foldables may rotate (the manifest no longer forces portrait)
applyDefaultOrientation()

export default function RootLayout() {
  // bundled with the app, so this takes a moment at most; on failure the system font is used
  const [fontsLoaded, fontError] = useFonts({ Literata_400Regular, Literata_700Bold, PlusJakartaSans_800ExtraBold, SpaceGrotesk_700Bold, Fraunces_700Bold })
  if (!fontsLoaded && !fontError) return null
  return (
    <DbProvider>
      <PrefsLoader>
        <AppLockGate>
          <AppStack />
        </AppLockGate>
      </PrefsLoader>
    </DbProvider>
  )
}

function AppStack() {
  const db = useDb()
  const navigationState = useRootNavigationState()
  const c = useColors()
  const design = useDesign()
  useDailyReminder(db, Boolean(navigationState?.key))
  useWakeAlarm(db, Boolean(navigationState?.key))
  return (
    <View style={{ flex: 1, backgroundColor: c.bg }}>
      <StatusBar style="auto" />
      <Stack
        screenOptions={{
          headerStyle: { backgroundColor: c.bg },
          headerTintColor: c.text,
          headerTitleStyle: { fontFamily: design.headFont },
          headerShadowVisible: false,
          contentStyle: { backgroundColor: c.bg },
          freezeOnBlur: true,
          // pushed screens slide in with a slight parallax, like turning to a new page
          animation: 'ios_from_right',
        }}
      >
        <Stack.Screen name="(tabs)" options={{ headerShown: false }} />
        <Stack.Screen name="plan/[id]" options={{ title: 'Plan' }} />
        <Stack.Screen name="knowledge-map" options={{ title: 'Knowledge map' }} />
        <Stack.Screen name="item/[id]" options={{ title: 'Topic' }} />
        <Stack.Screen name="read/[id]" options={{ headerShown: false, animation: 'fade' }} />
        <Stack.Screen name="book/[id]" options={{ headerShown: false, animation: 'fade' }} />
        <Stack.Screen name="audio/[id]" options={{ title: '' }} />
        <Stack.Screen name="note/[id]" options={{ title: 'Note' }} />
        <Stack.Screen name="settings" options={{ title: 'Settings' }} />
        <Stack.Screen name="alarm" options={{ title: 'Morning alarm' }} />
        <Stack.Screen name="wake-alarm" options={{ headerShown: false, gestureEnabled: false, animation: 'fade' }} />
        <Stack.Screen name="sync" options={{ title: 'Sync' }} />
        <Stack.Screen name="item-form" options={{ title: 'Item', presentation: 'modal', animation: 'slide_from_bottom' }} />
        <Stack.Screen name="move/[id]" options={{ title: 'Move', presentation: 'modal', animation: 'slide_from_bottom' }} />
        <Stack.Screen name="plan-form" options={{ title: 'Plan', presentation: 'modal', animation: 'slide_from_bottom' }} />
        <Stack.Screen name="plan-delete/[id]" options={{ title: 'Delete plan', presentation: 'modal', animation: 'slide_from_bottom' }} />
        <Stack.Screen name="share" options={{ title: 'Save article', presentation: 'modal', animation: 'slide_from_bottom' }} />
        <Stack.Screen name="import" options={{ title: 'Import', presentation: 'modal', animation: 'slide_from_bottom' }} />
        <Stack.Screen name="pair" options={{ title: 'Pair with computer', presentation: 'modal', animation: 'slide_from_bottom' }} />
      </Stack>
      <MiniPlayer />
      <ReadQueueBar />
      <BottomNav />
      <PomodoroBar />
      <Celebrations />
      <ArticleExtractorHost />
      <ShareIntentHandler />
    </View>
  )
}
