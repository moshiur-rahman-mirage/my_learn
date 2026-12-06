import { memo, useCallback, useEffect, useMemo, useState } from 'react'
import { Alert, FlatList, Image, Pressable, Text, TextInput, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, type Href } from 'expo-router'
import { unloadIfCurrent } from '@/data/audioPlayer'
import { extensionOf } from '@/domain/bookFormat'
import { formatLeft } from '@/domain/audio'
import { coverFile, loadLibrary, removeBook, setFinished, useLibrary, type Book } from '@/data/books'
import { loadLibraryView, setLibraryView, useLibraryView } from '@/data/libraryView'
import { duplicateIds, filterSortBooks, isFinished, progressOf, type FormatFilter, type SortKey } from '@/domain/libraryList'
import { pickAndAddBooks, useBookImport } from '@/ui/bookImport'
import { ActionSheet } from '@/ui/ActionSheet'
import { Button, Card, Chip, EmptyState, Loading } from '@/ui/components'
import { radius, space, type, useColors } from '@/ui/theme'

const formatSize = (n: number) => (n >= 1048576 ? `${(n / 1048576).toFixed(1)} MB` : n > 0 ? `${Math.max(1, Math.round(n / 1024))} KB` : '')

/** Cover stand-in: the format for e-books, a headset for audiobooks. */
function CoverPlaceholder({ book, style, size }: { book: Book; style: object; size: number }) {
  const c = useColors()
  return (
    <View style={{ ...style, backgroundColor: c.primary, alignItems: 'center', justifyContent: 'center' }}>
      {book.format === 'audio'
        ? <Ionicons name="headset" size={size * 2} color={c.primaryText} />
        : <Text style={{ color: c.primaryText, fontWeight: '900', fontSize: size }}>{book.format.toUpperCase()}</Text>}
    </View>
  )
}
const progressText = (b: Book, pct: number, done: boolean) =>
  done ? 'Finished' : b.format === 'audio' && (b.durationMs ?? 0) > 0 ? formatLeft(b.durationMs! - (b.positionMs ?? 0)) : `${pct}%`
const stateWord = (b: Book, pct: number, done: boolean) => (done ? 'finished' : b.format === 'audio' ? (b.durationMs ? progressText(b, pct, done) : `${pct}% played`) : `${pct}% read`)

const FORMATS: [FormatFilter, string][] = [['all', 'All'], ['epub', 'EPUB'], ['pdf', 'PDF'], ['mobi', 'MOBI'], ['audio', 'Audio'], ['other', 'Other']]
const SORTS: [SortKey, string][] = [['recent', 'Recent'], ['title', 'Title'], ['progress', 'Progress']]

/** The library of e-books kept on this phone only. */
export default function BooksScreen() {
  const c = useColors()
  const books = useLibrary((s) => s.books)
  const loaded = useLibrary((s) => s.loaded)
  const adding = useBookImport((s) => s.adding)
  const [menu, setMenu] = useState<Book | null>(null)
  const [query, setQuery] = useState('')
  const { mode, format, sort } = useLibraryView()
  useEffect(() => {
    void loadLibrary()
    void loadLibraryView()
  }, [])
  const sorted = useMemo(() => filterSortBooks(books, { format, query, sort }), [books, format, query, sort])
  const dups = useMemo(() => duplicateIds(books), [books])

  const confirmRemove = (b: Book) =>
    Alert.alert('Remove from library?', `“${b.title || b.fileName}” and its reading position will be deleted from this phone.`, [
      { text: 'Cancel', style: 'cancel' },
      { text: 'Remove', style: 'destructive', onPress: () => { unloadIfCurrent(b.id); void removeBook(b.id) } },
    ])

  const grid = mode === 'grid'
  const open = useCallback((b: Book) => (b.format === 'audio' ? router.push(`/audio/${b.id}` as Href) : router.push({ pathname: '/book/[id]', params: { id: b.id } })), [])
  const openMenu = useCallback((b: Book) => setMenu(b), [])

  if (!loaded) return <Loading />

  return (
    <View style={{ flex: 1 }}>
      <FlatList
        key={mode}
        data={sorted}
        numColumns={grid ? 3 : 1}
        keyExtractor={(b) => b.id}
        initialNumToRender={8}
        windowSize={7}
        removeClippedSubviews
        keyboardShouldPersistTaps="handled"
        columnWrapperStyle={grid ? { gap: space.md } : undefined}
        contentContainerStyle={{ padding: space.lg, paddingTop: space.sm, gap: space.md, flexGrow: 1, paddingBottom: space.xl * 2 }}
        ListHeaderComponent={
          <View style={{ gap: space.sm }}>
            {adding > 0 ? (
              <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm, marginBottom: space.xs }}>
                <Ionicons name="hourglass-outline" size={18} color={c.muted} />
                <Text style={{ ...type.caption, color: c.muted }}>Adding {adding === 1 ? 'a file' : `${adding} files`}… large files take a moment.</Text>
              </View>
            ) : null}
            {books.length > 0 ? (
              <>
                <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm }}>
                  <View style={{ flex: 1, flexDirection: 'row', alignItems: 'center', gap: space.sm, backgroundColor: c.card, borderRadius: radius.pill, borderWidth: 1, borderColor: c.border, paddingHorizontal: space.lg }}>
                    <Ionicons name="search" size={18} color={c.faint} />
                    <TextInput value={query} onChangeText={setQuery} placeholder="Search title or author" placeholderTextColor={c.faint}
                      style={{ flex: 1, color: c.text, paddingVertical: 10, fontSize: 15 }} accessibilityLabel="Search books by title or author" autoCorrect={false} />
                    {query ? (
                      <Pressable onPress={() => setQuery('')} hitSlop={10} accessibilityRole="button" accessibilityLabel="Clear search">
                        <Ionicons name="close-circle" size={18} color={c.faint} />
                      </Pressable>
                    ) : null}
                  </View>
                  <Pressable onPress={() => setLibraryView({ mode: grid ? 'list' : 'grid' })} hitSlop={8} accessibilityRole="button"
                    accessibilityLabel={grid ? 'Switch to list view' : 'Switch to grid view'}
                    style={{ width: 44, height: 44, borderRadius: 22, backgroundColor: c.card, borderWidth: 1, borderColor: c.border, alignItems: 'center', justifyContent: 'center' }}>
                    <Ionicons name={grid ? 'list' : 'grid-outline'} size={20} color={c.text} />
                  </Pressable>
                </View>
                <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: space.sm }} accessibilityRole="radiogroup">
                  {FORMATS.map(([k, l]) => <Chip key={k} label={l} on={format === k} onPress={() => setLibraryView({ format: k })} />)}
                </View>
                <View style={{ flexDirection: 'row', alignItems: 'center', flexWrap: 'wrap', gap: space.sm }} accessibilityRole="radiogroup">
                  <Text style={{ ...type.caption, color: c.muted }}>Sort</Text>
                  {SORTS.map(([k, l]) => <Chip key={k} label={l} on={sort === k} onPress={() => setLibraryView({ sort: k })} />)}
                </View>
              </>
            ) : null}
          </View>
        }
        ListEmptyComponent={
          books.length > 0 ? (
            <EmptyState title="No matching items" message="Try another search or filter." />
          ) : (
            <EmptyState
              title="No books or audiobooks yet"
              message="Add EPUB, MOBI, AZW3, PDF, FB2 or CBZ books, or audio files (M4B, M4A, MP3, AAC, OGG, OPUS, FLAC, WAV), from your phone. They stay on this phone only and are not synced."
              action={<Button title="Add a book or audiobook" busy={adding > 0} onPress={() => void pickAndAddBooks()} />}
            />
          )
        }
        renderItem={({ item: b }) => (grid
          ? <BookTile book={b} dup={dups.has(b.id)} onOpen={open} onMenu={openMenu} />
          : <BookRow book={b} dup={dups.has(b.id)} onOpen={open} onMenu={openMenu} />)}
      />
      <ActionSheet
        visible={menu !== null}
        title={menu ? menu.title || menu.fileName : undefined}
        onClose={() => setMenu(null)}
        actions={[
          menu && isFinished(menu)
            ? { label: 'Mark as unread', icon: 'refresh-outline' as const, onPress: () => void setFinished(menu.id, false) }
            : { label: 'Mark as finished', icon: 'checkmark-done-outline' as const, onPress: () => menu && void setFinished(menu.id, true) },
          { label: 'Remove from library', icon: 'trash-outline' as const, destructive: true, onPress: () => menu && confirmRemove(menu) },
        ]}
      />
    </View>
  )
}

const BookRow = memo(function BookRow({ book, dup, onOpen, onMenu }: { book: Book; dup: boolean; onOpen: (b: Book) => void; onMenu: (b: Book) => void }) {
  const c = useColors()
  const pct = Math.round(progressOf(book) * 100)
  const done = isFinished(book)
  const meta = [book.format === 'audio' ? `AUDIO · ${(extensionOf(book.fileName) ?? '').toUpperCase()}` : book.format.toUpperCase(), formatSize(book.size)].filter(Boolean).join(' · ')
  return (
    <Pressable onPress={() => onOpen(book)} onLongPress={() => onMenu(book)} accessibilityRole="button" accessibilityLabel={`${book.title || book.fileName}${book.author ? ` by ${book.author}` : ''}, ${stateWord(book, pct, done)}${dup ? ', possible duplicate' : ''}`} accessibilityHint={book.format === 'audio' ? 'Opens the player. Long press for more actions.' : 'Opens the book. Long press for more actions.'}>
      <Card>
        <View style={{ flexDirection: 'row', gap: space.md }}>
          {book.hasCover ? (
            <Image source={{ uri: coverFile(book).uri }} accessible={false} fadeDuration={0} style={{ width: 56, height: 80, borderRadius: radius.sm ?? 6, backgroundColor: c.track }} resizeMode="cover" />
          ) : (
            <CoverPlaceholder book={book} size={13} style={{ width: 56, height: 80, borderRadius: radius.sm ?? 6 }} />
          )}
          <View style={{ flex: 1, gap: 3, justifyContent: 'center' }}>
            <Text numberOfLines={2} style={{ ...type.body, color: c.text, fontWeight: '700' }}>{book.title || book.fileName}</Text>
            {book.author ? <Text numberOfLines={1} style={{ ...type.caption, color: c.muted }}>{book.author}</Text> : null}
            <Text numberOfLines={1} style={{ ...type.caption, color: c.faint }}>{meta}{dup ? ' · duplicate' : ''}</Text>
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm, marginTop: 4 }}>
              <View style={{ flex: 1, height: 3, borderRadius: 2, backgroundColor: c.track, overflow: 'hidden' }}>
                <View style={{ height: 3, width: `${pct}%`, backgroundColor: c.primary }} />
              </View>
              <Text style={{ ...type.caption, color: done ? c.primary : c.muted, fontWeight: done ? '700' : '400' }}>{progressText(book, pct, done)}</Text>
            </View>
          </View>
          <Pressable onPress={() => onMenu(book)} hitSlop={12} accessibilityRole="button" accessibilityLabel="Book actions" style={{ alignSelf: 'flex-start' }}>
            <Ionicons name="ellipsis-vertical" size={20} color={c.faint} />
          </Pressable>
        </View>
      </Card>
    </Pressable>
  )
})

/** Grid cell: cover, title, a thin progress line. */
const BookTile = memo(function BookTile({ book, dup, onOpen, onMenu }: { book: Book; dup: boolean; onOpen: (b: Book) => void; onMenu: (b: Book) => void }) {
  const c = useColors()
  const pct = Math.round(progressOf(book) * 100)
  const done = isFinished(book)
  return (
    <Pressable onPress={() => onOpen(book)} onLongPress={() => onMenu(book)} accessibilityRole="button"
      accessibilityLabel={`${book.title || book.fileName}${book.author ? ` by ${book.author}` : ''}, ${stateWord(book, pct, done)}${dup ? ', possible duplicate' : ''}`}
      accessibilityHint={book.format === 'audio' ? 'Opens the player. Long press for more actions.' : 'Opens the book. Long press for more actions.'} style={{ flex: 1 / 3, gap: 4 }}>
      {book.hasCover ? (
        <Image source={{ uri: coverFile(book).uri }} accessible={false} fadeDuration={0} style={{ width: '100%', aspectRatio: 0.7, borderRadius: radius.sm ?? 6, backgroundColor: c.track }} resizeMode="cover" />
      ) : (
        <CoverPlaceholder book={book} size={15} style={{ width: '100%', aspectRatio: 0.7, borderRadius: radius.sm ?? 6 }} />
      )}
      <View style={{ height: 3, borderRadius: 2, backgroundColor: c.track, overflow: 'hidden' }}>
        <View style={{ height: 3, width: `${pct}%`, backgroundColor: c.primary }} />
      </View>
      <Text numberOfLines={2} style={{ ...type.caption, color: c.text, fontWeight: '700' }}>{book.title || book.fileName}</Text>
      {done || dup ? <Text numberOfLines={1} style={{ ...type.caption, color: c.muted }}>{[done ? 'Finished' : '', dup ? 'duplicate' : ''].filter(Boolean).join(' · ')}</Text> : null}
    </Pressable>
  )
})
