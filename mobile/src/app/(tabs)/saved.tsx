import { useEffect, useState } from 'react'
import { Alert, BackHandler, FlatList, Image, Pressable, RefreshControl, Text, TextInput, ToastAndroid, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, useFocusEffect } from 'expo-router'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { useDb } from '@/db/DbProvider'
import { RuleError } from '@/data/items'
import {
  archiveRead, createFolder, deleteFolder, deleteSavedArticle, getThumbnail, listArticles, listFolders, moveArticle, renameFolder,
  searchArticles, setArchived, setFavourite, type ArticleScope, type SavedArticleRow, type SavedFolder,
} from '@/data/savedArticles'
import { playQueue } from '@/platform/readQueue'
import { useQuery } from '@/state/useQuery'
import { useDataVersion } from '@/state/stores'
import { ActionSheet, type SheetAction } from '@/ui/ActionSheet'
import { Card, EmptyState, ErrorText, Loading } from '@/ui/components'
import { radius, space, type, useColors } from '@/ui/theme'

/** What is open: the folder list, or one folder / Unsorted / every article / favourites / the archive. */
type View_ = { kind: 'folders' } | { kind: 'folder'; id: ArticleScope; name: string }

/** Lead pictures already read from the database (null = the article has none), so scrolling back is instant. */
const thumbs = new Map<number, string | null>()

/** The article's lead picture, loaded when its row is on screen. */
function Thumb({ id }: { id: number }) {
  const db = useDb()
  const c = useColors()
  const [loaded, setUri] = useState<string | null | undefined>(thumbs.get(id))
  const uri = thumbs.has(id) ? thumbs.get(id) : loaded
  useEffect(() => {
    if (thumbs.has(id)) return
    let alive = true
    void getThumbnail(db, id).then((t) => {
      if (thumbs.size > 80) thumbs.clear()
      thumbs.set(id, t)
      if (alive) setUri(t)
    }, () => {})
    return () => { alive = false }
  }, [db, id])
  const box = { width: 64, height: 64, borderRadius: radius.md, backgroundColor: c.chipOn, alignItems: 'center', justifyContent: 'center', overflow: 'hidden' } as const
  return (
    <View style={box} accessible={false}>
      {uri ? <Image source={{ uri }} style={{ width: 64, height: 64 }} resizeMode="cover" accessibilityIgnoresInvertColors /> : <Ionicons name="document-text-outline" size={24} color={c.faint} />}
    </View>
  )
}

const toast = (m: string) => ToastAndroid.show(m, ToastAndroid.SHORT)

/**
 * The Saved section: articles saved from the Share menu, kept in folders. Opening an article reads it
 * in the notes reader (offline, with read aloud). Folders are ordinary topics of a plan underneath, so
 * they sync to the computer, but they are managed here rather than in Plans.
 */
export default function SavedScreen() {
  const db = useDb()
  const c = useColors()
  const insets = useSafeAreaInsets()
  const bump = useDataVersion((s) => s.bump)
  const [view, setView] = useState<View_>({ kind: 'folders' })
  const [error, setError] = useState<string | null>(null)
  const [menu, setMenu] = useState<{ title: string; actions: SheetAction[] } | null>(null)
  const [naming, setNaming] = useState<{ mode: 'new' } | { mode: 'rename'; id: number } | null>(null)
  const [nameText, setNameText] = useState('')
  const [moving, setMoving] = useState<SavedArticleRow | null>(null)
  const [typed, setTyped] = useState('')
  const [query, setQuery] = useState('')
  useEffect(() => {
    const t = setTimeout(() => setQuery(typed.trim()), 250)
    return () => clearTimeout(t)
  }, [typed])
  const searching = query.length > 0

  const key = `${view.kind === 'folders' ? 'folders' : `folder:${String(view.id)}`}|${query}`
  const { data, error: loadError, reload } = useQuery(async (d) => {
    const folders = await listFolders(d)
    const articles = query ? await searchArticles(d, query) : view.kind === 'folder' ? await listArticles(d, view.id) : []
    return { ...folders, articles }
  }, key)

  // Android back clears the search first, then returns from a folder to the folder list instead of leaving the tab
  useFocusEffect(() => {
    if (view.kind === 'folders' && !typed) return undefined
    const sub = BackHandler.addEventListener('hardwareBackPress', () => {
      if (typed) setTyped('')
      else setView({ kind: 'folders' })
      return true
    })
    return () => sub.remove()
  })
  const [seenView, setSeenView] = useState(view)
  if (seenView !== view) { setSeenView(view); setError(null) }

  const run = async (job: () => Promise<void>) => {
    setError(null)
    try {
      await job()
      bump()
      await reload()
    } catch (e) {
      setError(e instanceof RuleError ? e.message : e instanceof Error ? e.message : String(e))
    }
  }

  const submitName = () => {
    const text = nameText
    const target = naming
    setNaming(null)
    setNameText('')
    if (!target) return
    void run(async () => {
      if (target.mode === 'new') {
        const id = await createFolder(db, text)
        if (moving) { await moveArticle(db, moving.id, id); setMoving(null); toast('Moved to the new folder') }
      } else {
        await renameFolder(db, target.id, text)
      }
    })
  }

  const folderMenu = (f: SavedFolder) =>
    setMenu({
      title: f.name,
      actions: [
        { label: 'Rename folder', icon: 'create-outline', onPress: () => { setNameText(f.name); setNaming({ mode: 'rename', id: f.id }) } },
        {
          label: 'Delete folder', icon: 'trash-outline', destructive: true,
          onPress: () => Alert.alert(`Delete "${f.name}"?`, f.count ? `Its ${f.count} article${f.count === 1 ? '' : 's'} stay saved, in Unsorted.` : 'The folder is empty.', [
            { text: 'Cancel', style: 'cancel' },
            { text: 'Delete folder', style: 'destructive', onPress: () => void run(() => deleteFolder(db, f.id)) },
          ]),
        },
      ],
    })

  const articleMenu = (a: SavedArticleRow) =>
    setMenu({
      title: a.name,
      actions: [
        { label: 'Open', icon: 'book-outline', onPress: () => router.push({ pathname: '/read/[id]', params: { id: String(a.id) } }) },
        {
          label: 'Read aloud from here', icon: 'headset-outline',
          onPress: () => {
            const list = data?.articles ?? [a]
            const from = Math.max(0, list.findIndex((x) => x.id === a.id))
            playQueue(db, list.map((x) => ({ id: x.id, title: x.name })), from)
          },
        },
        { label: a.favourite ? 'Remove from favourites' : 'Add to favourites', icon: a.favourite ? 'star' : 'star-outline', onPress: () => void run(() => setFavourite(db, a.id, !a.favourite)) },
        { label: a.archived ? 'Move back from archive' : 'Archive', icon: a.archived ? 'arrow-undo-outline' : 'archive-outline', onPress: () => void run(() => setArchived(db, a.id, !a.archived)) },
        { label: 'Move to folder…', icon: 'folder-open-outline', onPress: () => setMoving(a) },
        {
          label: 'Delete article', icon: 'trash-outline', destructive: true,
          onPress: () => Alert.alert('Delete this article?', `"${a.name}" is removed from this phone (and from your computer after the next sync).`, [
            { text: 'Cancel', style: 'cancel' },
            { text: 'Delete', style: 'destructive', onPress: () => void run(() => deleteSavedArticle(db, a.id)) },
          ]),
        },
      ],
    })

  const moreMenu = () =>
    setMenu({
      title: 'Saved articles',
      actions: [
        {
          label: 'Archive articles I have read', icon: 'archive-outline',
          onPress: () => void run(async () => { const n = await archiveRead(db); toast(n ? `${n} article${n === 1 ? '' : 's'} archived` : 'Nothing read to archive') }),
        },
      ],
    })

  const input = { flex: 1, color: c.text, paddingVertical: 10, fontSize: 16 } as const
  const header = (
    <View style={{ paddingTop: insets.top + space.md, paddingHorizontal: space.lg, paddingBottom: space.sm, gap: space.sm }}>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm }}>
        {view.kind === 'folder' && !searching ? (
          <Pressable onPress={() => setView({ kind: 'folders' })} hitSlop={12} accessibilityRole="button" accessibilityLabel="Back to folders">
            <Ionicons name="chevron-back" size={26} color={c.text} />
          </Pressable>
        ) : null}
        <Text style={{ ...type.display, color: c.text, flex: 1 }} numberOfLines={1}>{searching ? 'Search' : view.kind === 'folder' ? view.name : 'Saved'}</Text>
        {view.kind === 'folder' && !searching && data && data.articles.length > 0 ? (
          <Pressable onPress={() => playQueue(db, data.articles.map((x) => ({ id: x.id, title: x.name })))} hitSlop={10} accessibilityRole="button" accessibilityLabel="Play all, read these articles aloud one after another">
            <Ionicons name="play-circle" size={30} color={c.primary} />
          </Pressable>
        ) : null}
        <Pressable onPress={() => router.push({ pathname: '/share', params: {} } as never)} hitSlop={10} accessibilityRole="button" accessibilityLabel="Save an article by link">
          <Ionicons name="link" size={24} color={c.primary} />
        </Pressable>
        {view.kind === 'folders' && !searching ? (
          <Pressable onPress={() => { setNameText(''); setNaming({ mode: 'new' }) }} hitSlop={10} accessibilityRole="button" accessibilityLabel="New folder">
            <Ionicons name="add-circle" size={30} color={c.primary} />
          </Pressable>
        ) : null}
        {view.kind === 'folders' && !searching ? (
          <Pressable onPress={moreMenu} hitSlop={10} accessibilityRole="button" accessibilityLabel="More">
            <Ionicons name="ellipsis-vertical" size={22} color={c.muted} />
          </Pressable>
        ) : null}
      </View>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm, backgroundColor: c.card, borderRadius: radius.md, borderWidth: 1, borderColor: c.border, paddingHorizontal: space.md }}>
        <Ionicons name="search" size={18} color={c.faint} />
        <TextInput value={typed} onChangeText={setTyped} placeholder="Search saved articles" placeholderTextColor={c.faint}
          style={input} returnKeyType="search" autoCorrect={false} accessibilityLabel="Search saved articles" />
        {typed ? (
          <Pressable onPress={() => setTyped('')} hitSlop={8} accessibilityRole="button" accessibilityLabel="Clear search"><Ionicons name="close-circle" size={20} color={c.faint} /></Pressable>
        ) : null}
      </View>
      {naming ? (
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.sm, backgroundColor: c.card, borderRadius: radius.md, borderWidth: 1, borderColor: c.border, paddingHorizontal: space.md }}>
          <Ionicons name="folder-outline" size={18} color={c.faint} />
          <TextInput autoFocus value={nameText} onChangeText={setNameText} onSubmitEditing={submitName} placeholder="Folder name" placeholderTextColor={c.faint}
            style={input} maxLength={80} returnKeyType="done" accessibilityLabel="Folder name" />
          <Pressable onPress={submitName} hitSlop={8} accessibilityRole="button" accessibilityLabel="Save folder name"><Ionicons name="checkmark-circle" size={26} color={c.primary} /></Pressable>
          <Pressable onPress={() => { setNaming(null); setNameText(''); setMoving(null) }} hitSlop={8} accessibilityRole="button" accessibilityLabel="Cancel"><Ionicons name="close-circle" size={24} color={c.faint} /></Pressable>
        </View>
      ) : null}
      <ErrorText message={error ?? loadError} />
    </View>
  )

  if (!data) return <View style={{ flex: 1 }}>{header}<Loading /></View>

  const folderRow = (title: string, count: number, icon: keyof typeof Ionicons.glyphMap, onPress: () => void, onLong?: () => void) => (
    <Pressable key={title} onPress={onPress} onLongPress={onLong} accessibilityRole="button" accessibilityLabel={`${title}, ${count} article${count === 1 ? '' : 's'}`}>
      <Card style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.md }}>
        <View style={{ width: 44, height: 44, borderRadius: radius.md, backgroundColor: c.chipOn, alignItems: 'center', justifyContent: 'center' }}>
          <Ionicons name={icon} size={22} color={c.primary} />
        </View>
        <View style={{ flex: 1 }}>
          <Text style={{ ...type.title, color: c.text, fontSize: 17 }} numberOfLines={1}>{title}</Text>
          <Text style={{ ...type.caption, color: c.muted }}>{count} article{count === 1 ? '' : 's'}</Text>
        </View>
        {onLong ? (
          <Pressable onPress={onLong} hitSlop={10} accessibilityRole="button" accessibilityLabel={`${title} options`}>
            <Ionicons name="ellipsis-vertical" size={20} color={c.faint} />
          </Pressable>
        ) : <Ionicons name="chevron-forward" size={18} color={c.faint} />}
      </Card>
    </Pressable>
  )

  const body =
    view.kind === 'folders' && !searching ? (
      <FlatList
        data={data.folders}
        keyExtractor={(f) => String(f.id)}
        ListHeaderComponent={
          <View style={{ gap: space.sm, marginBottom: space.sm }}>
            {folderRow('All articles', data.total, 'albums-outline', () => setView({ kind: 'folder', id: 'all', name: 'All articles' }))}
            {data.favourites > 0 ? folderRow('Favourites', data.favourites, 'star-outline', () => setView({ kind: 'folder', id: 'favourites', name: 'Favourites' })) : null}
            {data.unsorted > 0 || data.folders.length === 0 ? folderRow('Unsorted', data.unsorted, 'file-tray-outline', () => setView({ kind: 'folder', id: null, name: 'Unsorted' })) : null}
          </View>
        }
        renderItem={({ item }) => <View style={{ marginBottom: space.sm }}>{folderRow(item.name, item.count, 'folder-outline', () => setView({ kind: 'folder', id: item.id, name: item.name }), () => folderMenu(item))}</View>}
        ListFooterComponent={
          data.archived > 0
            ? <View style={{ marginTop: space.sm }}>{folderRow('Archive', data.archived, 'archive-outline', () => setView({ kind: 'folder', id: 'archive', name: 'Archive' }))}</View>
            : undefined
        }
        ListEmptyComponent={
          data.total === 0
            ? <EmptyState title="No saved articles yet" message="In Chrome (or any app) tap Share, then Tomo. Or tap the link icon above and paste a web address. Make folders with +." />
            : <View />
        }
        contentContainerStyle={{ paddingHorizontal: space.lg, paddingBottom: space.xl * 3, flexGrow: 1 }}
        refreshControl={<RefreshControl refreshing={false} onRefresh={() => void reload()} colors={[c.primary]} />}
      />
    ) : (
      <FlatList
        data={data.articles}
        keyExtractor={(a) => String(a.id)}
        renderItem={({ item }) => (
          <Pressable onPress={() => router.push({ pathname: '/read/[id]', params: { id: String(item.id) } })} onLongPress={() => articleMenu(item)}
            accessibilityRole="button" accessibilityLabel={`${item.name}${item.done ? ', read' : ''}${item.favourite ? ', favourite' : ''}${item.archived ? ', archived' : ''}`} style={{ marginBottom: space.sm }}>
            <Card style={{ flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.md }}>
              <Thumb id={item.id} />
              <View style={{ flex: 1, gap: 2 }}>
                <Text style={{ ...type.title, color: c.text, fontSize: 17, opacity: item.done || item.archived ? 0.6 : 1 }} numberOfLines={2}>{item.name}</Text>
                {item.snippet ? (
                  <Text style={{ ...type.caption, color: c.muted }} numberOfLines={2}>
                    {item.snippet.map((p, i) => <Text key={i} style={p.hit ? { fontWeight: '800', color: c.text } : undefined}>{p.text}</Text>)}
                  </Text>
                ) : item.description ? <Text style={{ ...type.caption, color: c.muted }} numberOfLines={1}>{item.description}</Text> : null}
              </View>
              {item.favourite ? <Ionicons name="star" size={16} color={c.primary} /> : null}
              {item.done ? <Ionicons name="checkmark-circle" size={20} color={c.primary} /> : null}
              <Pressable onPress={() => articleMenu(item)} hitSlop={10} accessibilityRole="button" accessibilityLabel={`${item.name} options`}>
                <Ionicons name="ellipsis-vertical" size={20} color={c.faint} />
              </Pressable>
            </Card>
          </Pressable>
        )}
        ListEmptyComponent={searching
          ? <EmptyState title="No matches" message="Try other words. The search looks at titles and the full text of every saved article, archived ones too." />
          : <EmptyState title="Nothing here yet" message={view.kind === 'folder' && view.id === 'favourites' ? 'Open an article’s menu (⋮) and choose Add to favourites.'
            : view.kind === 'folder' && view.id === 'archive' ? 'Archived articles are kept here, out of your folders.'
            : view.kind === 'folder' && (view.id === 'all' || view.id === null) ? 'Saved articles appear here.' : 'Open an article’s menu (⋮) and choose Move to folder, or pick this folder when you save.'} />}
        contentContainerStyle={{ paddingHorizontal: space.lg, paddingBottom: space.xl * 3, flexGrow: 1 }}
        refreshControl={<RefreshControl refreshing={false} onRefresh={() => void reload()} colors={[c.primary]} />}
      />
    )

  const moveActions: SheetAction[] = moving
    ? [
        ...(moving.folderId !== null ? [{ label: 'Unsorted', icon: 'file-tray-outline' as const, onPress: () => void run(() => moveArticle(db, moving.id, null)) }] : []),
        ...data.folders.filter((f) => f.id !== moving.folderId).map((f) => ({ label: f.name, icon: 'folder-outline' as const, onPress: () => void run(() => moveArticle(db, moving.id, f.id)) })),
        { label: 'New folder…', icon: 'add-circle-outline', onPress: () => { setView({ kind: 'folders' }); setNameText(''); setNaming({ mode: 'new' }) } },
      ]
    : []

  return (
    <View style={{ flex: 1 }}>
      {header}
      {body}
      <ActionSheet visible={!!menu} title={menu?.title} actions={menu?.actions ?? []} onClose={() => setMenu(null)} />
      <ActionSheet visible={!!moving && !naming} title="Move to…" actions={moveActions} onClose={() => setMoving(null)} />
    </View>
  )
}
