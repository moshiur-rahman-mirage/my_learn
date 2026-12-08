import { useEffect, useState } from 'react'
import { Alert, BackHandler, FlatList, Image, Pressable, RefreshControl, ScrollView, Text, TextInput, ToastAndroid, View } from 'react-native'
import Ionicons from '@expo/vector-icons/Ionicons'
import { router, useFocusEffect } from 'expo-router'
import { useDb } from '@/db/DbProvider'
import { RuleError } from '@/data/items'
import {
  archiveRead, createFolder, deleteDuplicates, deleteFolder, getReadMinutes, deleteSavedArticle, getThumbnail, listArticles, listFolders, moveArticle, renameFolder,
  searchArticles, setArchived, setFavourite, type ArticleScope, type SavedArticleRow, type SavedFolder,
} from '@/data/savedArticles'
import { playQueue } from '@/platform/readQueue'
import { useQuery } from '@/state/useQuery'
import { useDataVersion } from '@/state/stores'
import { ActionSheet, type SheetAction } from '@/ui/ActionSheet'
import { SwipeRow } from '@/ui/SwipeRow'
import { FadeIn, GradientTile } from '@/ui/Fancy'
import { today } from '@/domain/dates'
import { EmptyState, ErrorText, LibraryHeader, Loading, SearchField } from '@/ui/components'
import { radius, space, type, useColors } from '@/ui/theme'

/** What is open: Home (every unarchived article), one folder, Unsorted, favourites or the archive. */
type View_ = { kind: 'folder'; id: ArticleScope; name: string }
const HOME: View_ = { kind: 'folder', id: 'all', name: 'Home' }

/** Lead pictures already read from the database (null = none, or only a small logo), so scrolling back is instant. */
const thumbs = new Map<number, string | null>()
const minutesCache = new Map<number, number | null>()
// any data change (an edit, a sync from the computer, a re-download) may change an article's text: estimate again
useDataVersion.subscribe(() => minutesCache.clear())
const TILE_COLORS = ['#d81b60', '#3949ab', '#00897b', '#f4511e', '#6d4c41', '#8e24aa', '#546e7a']

/** "Medium · saved 2026-12-07" -> site and a relative day. */
function metaOf(description: string | null): { site: string; when: string } {
  const parts = (description ?? '').split(' · ')
  const raw = parts[0] && !parts[0].startsWith('saved ') && parts[0] !== 'link only' ? parts[0] : ''
  // "Wikimedia Foundation, Inc." -> "Wikimedia Foundation"; keep the line short enough for the day and reading time
  const trimmed = raw.replace(/,?\s+(Inc|LLC|Ltd|Corp|Co)\.?$/i, '').replace(/^Encyclopedia /, '')
  const site = trimmed.length > 20 ? `${trimmed.slice(0, 19).trimEnd()}…` : trimmed
  const day = /saved (\d{4})-(\d\d)-(\d\d)/.exec(description ?? '')
  if (!day) return { site, when: '' }
  const then = new Date(Number(day[1]), Number(day[2]) - 1, Number(day[3]))
  const t = today().split('-').map(Number)
  const diff = Math.round((new Date(t[0], t[1] - 1, t[2]).getTime() - then.getTime()) / 86400000)
  const when = diff <= 0 ? 'today' : diff === 1 ? 'yesterday' : diff < 7 ? `${diff} days ago` : then.toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: then.getFullYear() === new Date().getFullYear() ? undefined : 'numeric' })
  return { site, when }
}

/** The lead picture when it is a real photo, else a coloured tile with the site's first letter. */
function Thumb({ id, site }: { id: number; site: string }) {
  const db = useDb()
  const [loaded, setUri] = useState<string | null | undefined>(thumbs.get(id))
  const uri = thumbs.has(id) ? thumbs.get(id) : loaded
  useEffect(() => {
    if (thumbs.has(id)) return
    let alive = true
    const finish = (t: string | null) => {
      if (thumbs.size > 80) thumbs.clear()
      thumbs.set(id, t)
      if (alive) setUri(t)
    }
    void getThumbnail(db, id).then((t) => {
      if (!t) return finish(null)
      // a small or very narrow picture is a site logo, not a lead photo
      Image.getSize(t, (w, h) => finish(w >= 400 && h >= 220 && w / h >= 1.3 && w / h < 3 ? t : null), () => finish(null))
    }, () => {})
    return () => { alive = false }
  }, [db, id])
  const letter = (site.match(/[A-Za-z0-9]/)?.[0] ?? '•').toUpperCase()
  const color = TILE_COLORS[[...site].reduce((n, ch) => n + ch.charCodeAt(0), 0) % TILE_COLORS.length]
  if (uri) {
    return (
      <View style={{ width: 84, height: 84, borderRadius: radius.md, overflow: 'hidden' }} accessible={false}>
        <Image source={{ uri }} style={{ width: 84, height: 84 }} resizeMode="cover" accessibilityIgnoresInvertColors />
      </View>
    )
  }
  return (
    <GradientTile color={color} style={{ width: 84, height: 84, borderRadius: radius.md }}>
      <Text style={{ color: '#fff', fontSize: 34, fontWeight: '800' }}>{letter}</Text>
    </GradientTile>
  )
}

function useReadMinutes(id: number): number | null | undefined {
  const db = useDb()
  const [m, setM] = useState<number | null | undefined>(minutesCache.get(id))
  const version = useDataVersion((s) => s.version)
  useEffect(() => {
    if (minutesCache.has(id)) return
    let alive = true
    void getReadMinutes(db, id).then((v) => {
      if (minutesCache.size > 300) minutesCache.clear()
      minutesCache.set(id, v)
      if (alive) setM(v)
    }, () => {})
    return () => { alive = false }
  }, [db, id, version])
  return minutesCache.has(id) ? minutesCache.get(id) : m
}

function ArticleRow({ item, onOpen, onMenu, onArchive, onFavourite }: {
  item: SavedArticleRow
  onOpen: () => void
  onMenu: () => void
  onArchive: () => void
  onFavourite: () => void
}) {
  const c = useColors()
  const mins = useReadMinutes(item.id)
  const { site, when } = metaOf(item.description)
  const meta = [site, when, mins ? `${mins} min` : null].filter(Boolean).join(' · ')
  return (
    <FadeIn>
    <SwipeRow
      right={{ icon: item.archived ? 'arrow-undo' : 'archive', color: '#00897b', onTrigger: onArchive }}
      left={{ icon: item.favourite ? 'star-outline' : 'star', color: '#f59e0b', onTrigger: onFavourite }}>
      <Pressable onPress={onOpen} onLongPress={onMenu}
        accessibilityRole="button" accessibilityLabel={`${item.name}${item.done ? ', read' : ''}${item.favourite ? ', favourite' : ''}${item.archived ? ', archived' : ''}`}
        style={{ paddingVertical: space.md, borderBottomWidth: 1, borderBottomColor: c.border, backgroundColor: c.bg, flexDirection: 'row', gap: space.md }}>
        <View style={{ flex: 1, gap: 4 }}>
          <Text style={{ ...type.title, color: c.text, fontSize: 18, lineHeight: 24, opacity: item.done || item.archived ? 0.55 : 1 }} numberOfLines={3}>{item.name}</Text>
          {item.snippet ? (
            <Text style={{ ...type.caption, color: c.muted }} numberOfLines={3}>
              {item.snippet.map((p, i) => <Text key={i} style={p.hit ? { fontWeight: '800', color: c.text } : undefined}>{p.text}</Text>)}
            </Text>
          ) : null}
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: 6, marginTop: 2 }}>
            {item.favourite ? <Ionicons name="star" size={13} color={c.primary} /> : null}
            {item.done ? <Ionicons name="checkmark-circle" size={14} color={c.primary} /> : null}
            {item.duplicate ? (
              <Pressable onPress={onMenu} hitSlop={8} accessibilityRole="button" accessibilityLabel="Duplicate of another saved article. Options"
                style={{ flexDirection: 'row', alignItems: 'center', gap: 2, paddingHorizontal: 6, paddingVertical: 1, borderRadius: 999, borderWidth: 1, borderColor: c.danger }}>
                <Text style={{ ...type.caption, color: c.danger, fontWeight: '700' }}>Duplicate</Text>
                <Ionicons name="chevron-down" size={11} color={c.danger} />
              </Pressable>
            ) : null}
            <Text style={{ ...type.caption, color: c.muted, flex: 1 }} numberOfLines={1}>{meta}</Text>
            <Pressable onPress={onMenu} hitSlop={12} accessibilityRole="button" accessibilityLabel={`${item.name} options`}>
              <Ionicons name="ellipsis-horizontal" size={20} color={c.faint} />
            </Pressable>
          </View>
        </View>
        <Thumb id={item.id} site={site} />
      </Pressable>
    </SwipeRow>
    </FadeIn>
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
  const bump = useDataVersion((s) => s.bump)
  const [view, setView] = useState<View_>(HOME)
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

  const key = `folder:${String(view.id)}|${query}`
  const { data, error: loadError, reload } = useQuery(async (d) => {
    const folders = await listFolders(d)
    const articles = query ? await searchArticles(d, query) : await listArticles(d, view.id)
    return { ...folders, articles }
  }, key)

  // Android back clears the search first, then returns from a folder to Home instead of leaving the tab
  useFocusEffect(() => {
    if (view.id === 'all' && !typed) return undefined
    const sub = BackHandler.addEventListener('hardwareBackPress', () => {
      if (typed) setTyped('')
      else setView(HOME)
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
        // the open folder's title follows the new name
        setView((v) => (v.kind === 'folder' && v.id === target.id ? { ...v, name: text.trim() } : v))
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

  const folderTitle = view.name
  const dupCount = data?.articles.filter((x) => x.duplicate).length ?? 0
  const moreMenu = () =>
    setMenu({
      title: 'Saved articles',
      actions: [
        ...(dupCount > 0 ? [{
          // the count in this view leaves out archived copies, which are removed too: no number here
          label: 'Remove duplicates', icon: 'copy-outline' as const,
          onPress: () => Alert.alert('Remove duplicates?', 'The older copy of each page saved twice is deleted, in every folder and the archive; the newest stays.', [
            { text: 'Cancel', style: 'cancel' as const },
            { text: 'Remove', style: 'destructive' as const, onPress: () => void run(async () => { const n = await deleteDuplicates(db); toast(`${n} duplicate${n === 1 ? '' : 's'} removed`) }) },
          ]),
        }] : []),
        {
          label: 'Archive articles I have read', icon: 'archive-outline',
          onPress: () => void run(async () => { const n = await archiveRead(db); toast(n ? `${n} article${n === 1 ? '' : 's'} archived` : 'Nothing read to archive') }),
        },
      ],
    })

  const input = { flex: 1, color: c.text, paddingVertical: 10, fontSize: 16 } as const
  const header = (
    <View>
      <LibraryHeader
        title={searching ? 'Search' : folderTitle === 'Home' ? 'Library' : folderTitle}
        active="saved" onSwitch={() => router.navigate('/books')}
        addLabel="Save an article by link" onAdd={() => router.push({ pathname: '/share', params: {} } as never)}
        extras={<>
          {!searching && data && data.articles.length > 0 ? (
            <Pressable onPress={() => playQueue(db, data.articles.map((x) => ({ id: x.id, title: x.name })))} hitSlop={10} accessibilityRole="button" accessibilityLabel="Listen, read these articles aloud one after another"
              style={{ flexDirection: 'row', alignItems: 'center', gap: 4, height: 36, paddingHorizontal: 10, borderRadius: 18, borderWidth: 1, borderColor: c.border }}>
              <Ionicons name="headset-outline" size={18} color={c.primary} />
              <Text style={{ color: c.primary, fontWeight: '700', fontSize: 14 }}>Listen</Text>
            </Pressable>
          ) : null}
          {!searching ? (
            <Pressable onPress={moreMenu} hitSlop={10} accessibilityRole="button" accessibilityLabel="More" style={{ width: 32, height: 36, alignItems: 'center', justifyContent: 'center' }}>
              <Ionicons name="ellipsis-vertical" size={22} color={c.muted} />
            </Pressable>
          ) : null}
        </>}
      />
      <View style={{ paddingHorizontal: space.lg, paddingBottom: space.sm, gap: space.sm }}>
      <View style={{ flexDirection: 'row' }}><SearchField value={typed} onChangeText={setTyped} placeholder="Search saved articles" /></View>
      {!searching && data ? (
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: space.sm, paddingVertical: 2 }} keyboardShouldPersistTaps="handled">
          {chip('All', data.total, view.id === 'all', () => setView(HOME))}
          {data.favourites > 0 || view.id === 'favourites' ? chip('Favourites', data.favourites, view.id === 'favourites', () => setView({ kind: 'folder', id: 'favourites', name: 'Favourites' })) : null}
          {data.folders.length > 0 && data.unsorted > 0 ? chip('Unsorted', data.unsorted, view.id === null, () => setView({ kind: 'folder', id: null, name: 'Unsorted' })) : null}
          {data.folders.map((f) => chip(f.name, f.count, view.id === f.id, () => setView({ kind: 'folder', id: f.id, name: f.name }), () => folderMenu(f), 'folder-outline'))}
          {data.archived > 0 || view.id === 'archive' ? chip('Archive', data.archived, view.id === 'archive', () => setView({ kind: 'folder', id: 'archive', name: 'Archive' }), undefined, 'archive-outline') : null}
          <Pressable onPress={() => { setNameText(''); setNaming({ mode: 'new' }) }} accessibilityRole="button" accessibilityLabel="New folder"
            style={{ flexDirection: 'row', alignItems: 'center', gap: 4, paddingHorizontal: space.md, paddingVertical: 8, borderRadius: radius.pill, borderWidth: 1, borderColor: c.border, borderStyle: 'dashed' }}>
            <Ionicons name="add" size={16} color={c.muted} />
            <Text style={{ ...type.caption, color: c.muted, fontWeight: '700' }}>Folder</Text>
          </Pressable>
        </ScrollView>
      ) : null}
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
    </View>
  )

  if (!data) return <View style={{ flex: 1 }}>{header}<Loading /></View>

  function chip(title: string, count: number, on: boolean, onPress: () => void, onLong?: () => void, icon?: keyof typeof Ionicons.glyphMap) {
    return (
      <Pressable key={`${title}`} onPress={onPress} onLongPress={onLong} accessibilityRole="button" accessibilityState={{ selected: on }}
        accessibilityLabel={`${title}, ${count} article${count === 1 ? '' : 's'}`}
        style={{ flexDirection: 'row', alignItems: 'center', gap: 6, paddingHorizontal: space.md, paddingVertical: 8, borderRadius: radius.pill, backgroundColor: on ? c.primary : c.chipOn }}>
        {icon ? <Ionicons name={icon} size={14} color={on ? '#fff' : c.muted} /> : null}
        <Text style={{ ...type.caption, fontWeight: '700', color: on ? '#fff' : c.text }} numberOfLines={1}>{title}</Text>
        <Text style={{ ...type.caption, color: on ? '#ffffffcc' : c.faint }}>{count}</Text>
      </Pressable>
    )
  }

  const body = (
    <FlatList
      data={data.articles}
      keyExtractor={(a) => String(a.id)}
      renderItem={({ item }) => (
        <ArticleRow item={item}
          onOpen={() => router.push({ pathname: '/read/[id]', params: { id: String(item.id) } })}
          onMenu={() => articleMenu(item)}
          onArchive={() => void run(() => setArchived(db, item.id, !item.archived))}
          onFavourite={() => void run(() => setFavourite(db, item.id, !item.favourite))} />
      )}
      ListEmptyComponent={searching
        ? <EmptyState icon="search-outline" title="No matches" message="Try other words. The search looks at titles and the full text of every saved article, archived ones too." />
        : view.id === 'all'
          ? <EmptyState icon="newspaper-outline" title="Nothing saved yet" message="In Chrome (or any app) tap Share, then Tomo. Or tap + above and paste a web address." />
          : <EmptyState icon="folder-open-outline" title="Nothing here yet" message={view.id === 'favourites' ? 'Open an article’s menu (⋯) and choose Add to favourites.'
            : view.id === 'archive' ? 'Archived articles are kept here, out of your folders.'
            : 'Open an article’s menu (⋯) and choose Move to folder, or pick this folder when you save.'} />}
      contentContainerStyle={{ paddingHorizontal: space.lg, paddingBottom: space.xl * 3, flexGrow: 1 }}
      refreshControl={<RefreshControl refreshing={false} onRefresh={() => void reload()} colors={[c.primary]} />}
    />
  )

  const moveActions: SheetAction[] = moving
    ? [
        ...(moving.folderId !== null ? [{ label: 'Unsorted', icon: 'file-tray-outline' as const, onPress: () => void run(() => moveArticle(db, moving.id, null)) }] : []),
        ...data.folders.filter((f) => f.id !== moving.folderId).map((f) => ({ label: f.name, icon: 'folder-outline' as const, onPress: () => void run(() => moveArticle(db, moving.id, f.id)) })),
        { label: 'New folder…', icon: 'add-circle-outline', onPress: () => { setNameText(''); setNaming({ mode: 'new' }) } },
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
