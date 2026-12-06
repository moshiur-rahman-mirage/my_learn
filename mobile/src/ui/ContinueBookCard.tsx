import { useEffect, useMemo } from 'react'
import { Image, Pressable, Text, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, type Href } from 'expo-router'
import { useAudio } from '@/data/audioPlayer'
import { formatLeft } from '@/domain/audio'
import { coverFile, loadLibrary, useLibrary } from '@/data/books'
import { loadReadingTime, useMinutesToday } from '@/data/readingTime'
import { continueBook } from '@/domain/libraryList'
import { radius, space, type, useColors } from '@/ui/theme'

/** A compact card inside Home's scrolling content, just above the plans section: the e-book you opened last and have not finished. Hidden when there is none. */
export function ContinueBookCard({ padX = space.lg }: { padX?: number } = {}) {
  const c = useColors()
  const books = useLibrary((s) => s.books)
  const book = useMemo(() => continueBook(books), [books])
  const readToday = useMinutesToday()
  const playingId = useAudio((s) => s.bookId)
  useEffect(() => {
    void loadLibrary()
    void loadReadingTime()
  }, [])
  // the mini-player already shows the audiobook that is loaded
  if (!book || (book.format === 'audio' && book.id === playingId)) return null
  const audio = book.format === 'audio'
  const pct = Math.round(Math.min(1, Math.max(0, book.fraction)) * 100)
  const left = Math.max(0, (book.durationMs ?? 0) - (book.positionMs ?? 0))
  const sub = audio
    ? `${book.durationMs ? formatLeft(left) : `${pct}%`}${readToday > 0 ? ` · Today: ${readToday} min` : ''}`
    : `${pct}%${readToday > 0 ? ` · Read today: ${readToday} min` : ''}`
  return (
    <View style={{ paddingHorizontal: padX }}>
      <Pressable
        onPress={() => (audio ? router.push(`/audio/${book.id}` as Href) : router.push({ pathname: '/book/[id]', params: { id: book.id } }))}
        accessibilityRole="button"
        accessibilityLabel={`${audio ? 'Continue listening to' : 'Continue book'} ${book.title || book.fileName}, ${audio && book.durationMs ? formatLeft(left) : `${pct}% ${audio ? 'played' : 'read'}`}${readToday > 0 ? `, read ${readToday} minutes today` : ''}`}
        style={({ pressed }) => ({
          flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.sm, paddingRight: space.md, borderRadius: radius.card,
          backgroundColor: c.card, borderWidth: 1, borderColor: c.border, opacity: pressed ? 0.9 : 1,
        })}
      >
        {audio ? (
          <View style={{ width: 36, height: 50, borderRadius: 4, backgroundColor: c.primary, alignItems: 'center', justifyContent: 'center' }}>
            <Ionicons name="headset" size={20} color={c.primaryText} />
          </View>
        ) : book.hasCover ? (
          <Image source={{ uri: coverFile(book).uri }} accessible={false} fadeDuration={0} style={{ width: 36, height: 50, borderRadius: 4, backgroundColor: c.track }} resizeMode="cover" />
        ) : (
          <View style={{ width: 36, height: 50, borderRadius: 4, backgroundColor: c.primary, alignItems: 'center', justifyContent: 'center' }}>
            <Text style={{ color: c.primaryText, fontWeight: '900', fontSize: 10 }}>{book.format.toUpperCase()}</Text>
          </View>
        )}
        <View style={{ flex: 1, gap: 2 }}>
          <Text style={{ ...type.overline, color: c.primary }}>{audio ? 'CONTINUE LISTENING' : 'CONTINUE BOOK'}</Text>
          <Text numberOfLines={1} style={{ ...type.body, color: c.text, fontWeight: '700' }}>{book.title || book.fileName}</Text>
          <Text numberOfLines={1} style={{ ...type.caption, color: c.muted }}>{sub}</Text>
        </View>
        <Ionicons name="play-circle" size={32} color={c.primary} />
      </Pressable>
    </View>
  )
}
