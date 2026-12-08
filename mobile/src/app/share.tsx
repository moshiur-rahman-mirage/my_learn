import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { ActivityIndicator, BackHandler, Image, KeyboardAvoidingView, Platform, ScrollView, Text, TextInput, ToastAndroid, View } from 'react-native'
import { router, Stack, useLocalSearchParams } from 'expo-router'
import { useDb } from '@/db/DbProvider'
import { queueLink, loadQueue } from '@/data/articleQueue'
import { createFolder, findSavedArticle, lastFolder, listFolders, rememberFolder, saveArticle, SAVED_PLAN_NAME, type ExistingArticle, type SavedFolder } from '@/data/savedArticles'
import { captureArticle, type ArticleDraft, type CaptureProgress } from '@/article/capture'
import { liveDeps } from '@/article/deps'
import { ArticleError, describeError } from '@/article/errors'
import { MAX_PASTED_CHARS } from '@/article/limits'
import { pastedBody, previewText } from '@/article/note'
import { cleanTitle, extractSharedLink, hostOf, isFetchableUrl, isPrivateHost } from '@/article/url'
import { RuleError } from '@/data/items'
import { useDataVersion } from '@/state/stores'
import { Button, Card, Chip, ErrorText } from '@/ui/components'
import { radius, space, type, useColors } from '@/ui/theme'

/**
 * Save an article: opened by the Share sheet (Chrome -> Share -> this app) or from "Save article by link".
 * Everything shown here is built from untrusted text, so it is only ever displayed as plain Text.
 */

type Phase =
  | { kind: 'input' }
  | { kind: 'duplicate'; existing: ExistingArticle }
  | { kind: 'loading'; progress: CaptureProgress | null }
  | { kind: 'ready'; draft: ArticleDraft }
  | { kind: 'failed'; message: string; offline: boolean }
  | { kind: 'paste' }
  | { kind: 'saved'; itemId: number; what: string }

function toast(message: string) {
  if (Platform.OS === 'android') ToastAndroid.show(message, ToastAndroid.SHORT)
}

export default function ShareScreen() {
  const params = useLocalSearchParams<{ text?: string; title?: string; fromShare?: string }>()
  const fromShare = params.fromShare === '1'
  const db = useDb()
  const c = useColors()
  const bump = useDataVersion((s) => s.bump)
  const shared = useMemo(() => extractSharedLink(params.text, params.title), [params.text, params.title])
  // a link into the local network is filled in, not fetched: it waits for "Fetch article"
  const autoFetch = !!shared.url && !isPrivateHost(shared.url)
  const [typed, setTyped] = useState(shared.url && !autoFetch ? shared.url : '')
  const [url, setUrl] = useState<string | null>(shared.url)
  const [hint, setHint] = useState<string | null>(shared.titleHint)
  const [phase, setPhase] = useState<Phase>(autoFetch ? { kind: 'loading', progress: null } : { kind: 'input' })
  const [title, setTitle] = useState('')
  const [pasted, setPasted] = useState('')
  const [busy, setBusy] = useState(false)
  /** taps within one frame both see busy=false: the ref stops the second save */
  const busyRef = useRef(false)
  const [error, setError] = useState<string | null>(null)
  const [waiting, setWaiting] = useState(0)
  const abort = useRef<AbortController | null>(null)
  const generation = useRef(0)
  /** set when the user chose "Save it again anyway": the later save must not refuse the duplicate */
  const allowDup = useRef(false)
  const [folders, setFolders] = useState<SavedFolder[]>([])
  const [folderId, setFolderId] = useState<number | null>(null)
  const [newFolder, setNewFolder] = useState<string | null>(null)

  const load = useCallback(
    async (target: string, titleHint: string | null, allowDuplicate: boolean) => {
      const mine = ++generation.current
      allowDup.current = allowDuplicate
      abort.current?.abort()
      const ctl = new AbortController()
      abort.current = ctl
      setError(null)
      try {
        if (!allowDuplicate) {
          const existing = await findSavedArticle(db, target)
          if (mine !== generation.current) return
          if (existing) {
            setPhase({ kind: 'duplicate', existing })
            return
          }
        }
        setPhase({ kind: 'loading', progress: null })
        const draft = await captureArticle(target, titleHint, liveDeps, {
          signal: ctl.signal,
          onProgress: (progress) => mine === generation.current && setPhase({ kind: 'loading', progress }),
        })
        if (mine !== generation.current) return
        setTitle(draft.title)
        setPhase({ kind: 'ready', draft })
      } catch (e) {
        if (mine !== generation.current || (e instanceof ArticleError && e.code === 'cancelled')) return
        setPhase({ kind: 'failed', message: describeError(e), offline: e instanceof ArticleError && (e.code === 'offline' || e.code === 'timeout') })
      }
    },
    [db],
  )

  useEffect(() => {
    const start = autoFetch ? setTimeout(() => void load(shared.url!, shared.titleHint, false), 0) : null
    void loadQueue(db).then((q) => setWaiting(q.length))
    void (async () => { setFolders((await listFolders(db)).folders); setFolderId(await lastFolder(db)) })()
    return () => {
      if (start) clearTimeout(start)
      // the refs are read on purpose: leaving the screen must stop whatever download is running now
      /* eslint-disable react-hooks/exhaustive-deps */
      generation.current++
      abort.current?.abort()
      /* eslint-enable react-hooks/exhaustive-deps */
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const finish = () => {
    if (fromShare) BackHandler.exitApp() // back to the browser the link came from
    else if (router.canGoBack()) router.back()
    else router.replace('/')
  }

  const save = async (opts: { kind: 'article' | 'pasted' | 'link'; body: string; draft?: ArticleDraft; open?: boolean }) => {
    if (!url || busyRef.current) return
    busyRef.current = true
    setBusy(true)
    setError(null)
    try {
      const name = cleanTitle(title) || opts.draft?.title || hint || hostOf(url)
      const { itemId } = await saveArticle(db, {
        title: name, url, byline: opts.draft?.byline, siteName: opts.draft?.siteName, leadImage: opts.draft?.leadImage, body: opts.body, kind: opts.kind,
        allowDuplicate: allowDup.current, folderId,
      })
      await rememberFolder(db, folderId)
      bump()
      toast(`Saved to ${SAVED_PLAN_NAME}`)
      if (opts.open) router.replace({ pathname: '/read/[id]', params: { id: String(itemId) } })
      else setPhase({ kind: 'saved', itemId, what: name })
    } catch (e) {
      setError(e instanceof RuleError ? e.message : e instanceof Error ? e.message : String(e))
    } finally {
      busyRef.current = false
      setBusy(false)
    }
  }

  const readLater = async () => {
    if (!url || busyRef.current) return
    busyRef.current = true
    setBusy(true)
    try {
      const r = await queueLink(db, url, hint)
      bump()
      if (!r.added && r.reason === 'full') setError('Too many links are waiting. Open the app online first.')
      else if (!r.added && r.reason === 'invalid') setError('This is not a valid web link.')
      else {
        toast(r.added ? 'Link saved. It downloads when you are online.' : 'This link is already waiting.')
        finish()
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : String(e))
    } finally {
      busyRef.current = false
      setBusy(false)
    }
  }

  const addFolder = async () => {
    const name = newFolder ?? ''
    setNewFolder(null)
    if (!name.trim()) return
    try {
      const id = await createFolder(db, name)
      setFolders((await listFolders(db)).folders)
      setFolderId(id)
    } catch (e) {
      setError(e instanceof RuleError ? e.message : e instanceof Error ? e.message : String(e))
    }
  }

  const submitTyped = () => {
    const link = extractSharedLink(typed)
    if (!link.url || !isFetchableUrl(link.url)) {
      setError('Paste a web link that starts with http:// or https://')
      return
    }
    setUrl(link.url)
    setHint(link.titleHint)
    void load(link.url, link.titleHint, false)
  }

  const label = { ...type.overline, color: c.muted }
  const input = {
    color: c.text, backgroundColor: c.card, borderWidth: 1, borderColor: c.border, borderRadius: radius.md,
    paddingHorizontal: space.md, paddingVertical: 12, fontSize: 16,
  } as const

  const folderPicker = (
    <View style={{ gap: space.sm }}>
      <Text style={label}>FOLDER</Text>
      <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: space.sm }}>
        <Chip label="Unsorted" on={folderId === null} onPress={() => setFolderId(null)} />
        {folders.map((f) => <Chip key={f.id} label={f.name} on={folderId === f.id} onPress={() => setFolderId(f.id)} />)}
        <Chip label="+ New folder" on={newFolder !== null} onPress={() => setNewFolder(newFolder === null ? '' : null)} />
      </View>
      {newFolder !== null ? (
        <TextInput value={newFolder} onChangeText={setNewFolder} onSubmitEditing={() => void addFolder()} onBlur={() => void addFolder()} autoFocus
          placeholder="Folder name, then Done" placeholderTextColor={c.faint} style={input} maxLength={80} returnKeyType="done" accessibilityLabel="New folder name" />
      ) : null}
    </View>
  )

  return (
    <KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
      <Stack.Screen options={{ title: 'Save article', presentation: 'modal', animation: 'slide_from_bottom' }} />
      <ScrollView contentContainerStyle={{ padding: space.lg, gap: space.md, paddingBottom: space.xl * 3 }} keyboardShouldPersistTaps="handled">
        {url ? (
          <Card>
            <Text style={label}>LINK</Text>
            <Text style={{ ...type.body, color: c.text }} numberOfLines={3} selectable>{url}</Text>
          </Card>
        ) : null}

        {phase.kind === 'input' ? (
          <View style={{ gap: space.md }}>
            <Text style={{ ...type.body, color: c.text }}>
              Paste the link of an article. It is saved as a topic in the “{SAVED_PLAN_NAME}” plan and can be read offline.
            </Text>
            <TextInput value={typed} onChangeText={setTyped} placeholder="https://…" placeholderTextColor={c.faint} autoCapitalize="none" autoCorrect={false}
              keyboardType="url" style={input} accessibilityLabel="Article link" onSubmitEditing={submitTyped} />
            <Button title="Fetch article" onPress={submitTyped} disabled={!typed.trim()} />
            {waiting > 0 ? <Text style={{ ...type.caption, color: c.muted }}>{waiting} link{waiting === 1 ? '' : 's'} waiting to download when you are online.</Text> : null}
          </View>
        ) : null}

        {phase.kind === 'duplicate' ? (
          <Card>
            <Text style={{ ...type.title, color: c.text }}>Already saved</Text>
            <Text style={{ ...type.body, color: c.muted }}>“{phase.existing.name}” is already in {SAVED_PLAN_NAME}.</Text>
            <View style={{ gap: space.sm, marginTop: space.sm }}>
              <Button title="Open the saved article" onPress={() => router.replace({ pathname: '/read/[id]', params: { id: String(phase.existing.itemId) } })} />
              <Button title="Save it again anyway" kind="secondary" onPress={() => url && void load(url, hint, true)} />
              <Button title="Close" kind="secondary" onPress={finish} />
            </View>
          </Card>
        ) : null}

        {phase.kind === 'loading' ? (
          <Card>
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: space.md }}>
              <ActivityIndicator color={c.primary} />
              <Text style={{ ...type.body, color: c.text, flex: 1 }}>
                {phase.progress?.step === 'images'
                  ? `Saving pictures (${Math.min(phase.progress.done, phase.progress.total)} of ${phase.progress.total})…`
                  : phase.progress?.step === 'reading' ? 'Reading the article…' : 'Downloading the page…'}
              </Text>
            </View>
            <View style={{ gap: space.sm, marginTop: space.sm }}>
              <Button title="Read later (fetch when online)" kind="secondary" onPress={() => void readLater()} busy={busy} />
              <Button title="Cancel" kind="secondary" onPress={() => { abort.current?.abort(); finish() }} />
            </View>
          </Card>
        ) : null}

        {phase.kind === 'ready' ? (
          <View style={{ gap: space.md }}>
            {phase.draft.thin ? (
              <Card>
                <Text style={{ ...type.title, color: c.text }}>Very little text found</Text>
                <Text style={{ ...type.body, color: c.muted }}>
                  This page may be behind a paywall or login, or it needs scripts to show its text. You can paste the article text yourself, or save just the link.
                </Text>
              </Card>
            ) : null}
            {phase.draft.leadImage ? <Image source={{ uri: phase.draft.leadImage }} style={{ width: '100%', height: 150, borderRadius: radius.md }} resizeMode="cover" accessibilityLabel="Lead picture" /> : null}
            <Text style={label}>TITLE</Text>
            <TextInput value={title} onChangeText={setTitle} style={input} maxLength={300} accessibilityLabel="Title" multiline />
            {phase.draft.byline ? <Text style={{ ...type.caption, color: c.muted }}>{phase.draft.byline}</Text> : null}
            {folderPicker}
            {phase.draft.body.trim() ? (
              <Card>
                <Text style={label}>PREVIEW</Text>
                <Text style={{ ...type.body, color: c.text }} numberOfLines={9}>{previewText(phase.draft.body)}</Text>
                <Text style={{ ...type.caption, color: c.muted, marginTop: space.xs }}>
                  {phase.draft.imagesEmbedded} picture{phase.draft.imagesEmbedded === 1 ? '' : 's'} saved
                  {phase.draft.imagesSkipped > 0 ? `, ${phase.draft.imagesSkipped} skipped (too large or unavailable)` : ''}
                  {phase.draft.truncated ? '. A very long article was shortened.' : ''}
                </Text>
              </Card>
            ) : null}
            <ErrorText message={error} />
            {phase.draft.thin ? (
              <View style={{ gap: space.sm }}>
                <Button title="Paste the text instead" onPress={() => setPhase({ kind: 'paste' })} />
                <Button title="Save the link only" kind="secondary" busy={busy} onPress={() => void save({ kind: 'link', body: '', draft: phase.draft })} />
                {phase.draft.body.trim() ? (
                  <Button title="Save what was found" kind="secondary" busy={busy} onPress={() => void save({ kind: 'article', body: phase.draft.body, draft: phase.draft })} />
                ) : null}
              </View>
            ) : (
              <View style={{ gap: space.sm }}>
                <Button title={`Save to ${SAVED_PLAN_NAME}`} busy={busy} onPress={() => void save({ kind: 'article', body: phase.draft.body, draft: phase.draft })} />
                <Button title="Save & read now" kind="secondary" busy={busy} onPress={() => void save({ kind: 'article', body: phase.draft.body, draft: phase.draft, open: true })} />
              </View>
            )}
          </View>
        ) : null}

        {phase.kind === 'failed' ? (
          <View style={{ gap: space.md }}>
            <Card>
              <Text style={{ ...type.title, color: c.text }}>{phase.offline ? 'No internet' : 'Could not save the article'}</Text>
              <Text style={{ ...type.body, color: c.muted }}>
                {phase.message}{phase.offline ? ' Save the link now; the article is downloaded when the app next opens online.' : ''}
              </Text>
            </Card>
            <ErrorText message={error} />
            <View style={{ gap: space.sm }}>
              {phase.offline ? <Button title="Read later (fetch when online)" onPress={() => void readLater()} busy={busy} /> : null}
              {!phase.offline ? <Button title="Try again" onPress={() => url && void load(url, hint, false)} /> : null}
              <Button title="Paste the text instead" kind="secondary" onPress={() => setPhase({ kind: 'paste' })} />
              <Button title="Save the link only" kind="secondary" busy={busy} onPress={() => { if (!title.trim()) setTitle(hint || (url ? hostOf(url) : '')); void save({ kind: 'link', body: '' }) }} />
              <Button title="Close" kind="secondary" onPress={finish} />
            </View>
          </View>
        ) : null}

        {phase.kind === 'paste' ? (
          <View style={{ gap: space.md }}>
            <Text style={label}>TITLE</Text>
            <TextInput value={title} onChangeText={setTitle} style={input} maxLength={300} placeholder={hint || 'Title'} placeholderTextColor={c.faint} accessibilityLabel="Title" />
            <Text style={label}>ARTICLE TEXT</Text>
            <TextInput value={pasted} onChangeText={(t) => setPasted(t.slice(0, MAX_PASTED_CHARS))} style={{ ...input, minHeight: 220, textAlignVertical: 'top' }}
              multiline placeholder="Paste the article text here" placeholderTextColor={c.faint} accessibilityLabel="Article text" />
            <ErrorText message={error} />
            <Button title={`Save to ${SAVED_PLAN_NAME}`} busy={busy} disabled={pasted.trim().length < 20}
              onPress={() => { if (!title.trim()) setTitle(hint || (url ? hostOf(url) : '')); void save({ kind: 'pasted', body: pastedBody(pasted) }) }} />
            <Button title="Back" kind="secondary" onPress={() => setPhase(url ? { kind: 'failed', message: 'You can paste the text, or save just the link.', offline: false } : { kind: 'input' })} />
          </View>
        ) : null}

        {phase.kind === 'saved' ? (
          <Card>
            <Text style={{ ...type.title, color: c.text }}>Saved</Text>
            <Text style={{ ...type.body, color: c.muted }} numberOfLines={3}>“{phase.what}” is in {SAVED_PLAN_NAME}. You can read it offline.</Text>
            <View style={{ gap: space.sm, marginTop: space.sm }}>
              <Button title="Read now" onPress={() => router.replace({ pathname: '/read/[id]', params: { id: String(phase.itemId) } })} />
              <Button title={fromShare ? 'Back to browser' : 'Done'} kind="secondary" onPress={finish} />
            </View>
          </Card>
        ) : null}
      </ScrollView>
    </KeyboardAvoidingView>
  )
}
