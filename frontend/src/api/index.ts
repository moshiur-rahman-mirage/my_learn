import { request } from './client'
import type {
  Activity,
  LearningStats,
  CompletedHistory,
  BackupCheck,
  BackupFile,
  BackupSettings,
  BackupStatus,
  Backlink,
  CardReviewOutcome,
  ConfidenceRated,
  DueCard,
  ItemCard,
  PlanBackupPreview,
  Retention,
  ShakyItem,
  ColumnRole,
  DashboardSummary,
  DueReview,
  FolderListing,
  ImportPreview,
  ImportResult,
  Item,
  ItemTime,
  ItemType,
  Link,
  Note,
  NoteFormat,
  Plan,
  PlanTag,
  PlanStatus,
  Priority,
  Progress,
  RestoreResult,
  ReviewResult,
  SearchResult,
  SyncPreview,
  SyncResult,
  SyncPairing,
  PendingPlanSend,
  TagCount,
  TimeEntry,
  Today,
  TreeNode,
} from '../types/api'

export interface ItemInput {
  name: string
  type: ItemType
  description: string | null
  priority: Priority | null
}

export const plansApi = {
  list: (search?: string, status?: PlanStatus | null) => {
    const q = new URLSearchParams()
    if (search) q.set('search', search)
    if (status) q.set('status', status)
    const qs = q.toString()
    return request<Plan[]>('GET', '/api/plans' + (qs ? `?${qs}` : ''))
  },
  get: (id: number) => request<Plan>('GET', `/api/plans/${id}`),
  create: (name: string, description: string | null, targetDate: string | null = null, tag: PlanTag | null = null) =>
    request<Plan>('POST', '/api/plans', { name, description, targetDate, tag }),
  update: (plan: Pick<Plan, 'id' | 'name' | 'description' | 'status' | 'version' | 'targetDate' | 'tag'>) =>
    request<Plan>('PUT', `/api/plans/${plan.id}`, {
      name: plan.name,
      description: plan.description,
      status: plan.status,
      version: plan.version,
      targetDate: plan.targetDate,
      tag: plan.tag,
    }),
  remove: (id: number) => request<void>('DELETE', `/api/plans/${id}`),
  progress: (id: number) => request<Progress>('GET', `/api/plans/${id}/progress`),
  exportUrl: (id: number) => `/api/plans/${id}/export`,
  /** Full backup of the plan as JSON (notes, tags, links, time, schedules, ratings). */
  backupUrl: (id: number) => `/api/plans/${id}/backup`,
}

export const itemsApi = {
  tree: (planId: number) => request<TreeNode[]>('GET', `/api/plans/${planId}/items`),
  create: (planId: number, input: ItemInput & { parentId: number | null; position?: number | null }) =>
    request<Item>('POST', `/api/plans/${planId}/items`, input),
  update: (id: number, input: ItemInput & { version: number }) => request<Item>('PUT', `/api/items/${id}`, input),
  remove: (id: number) => request<void>('DELETE', `/api/items/${id}`),
  setCompleted: (id: number, completed: boolean) =>
    request<Item>('PATCH', `/api/items/${id}/completion`, { completed }),
  move: (id: number, parentId: number | null, position: number | null = null) =>
    request<Item>('PATCH', `/api/items/${id}/move`, { parentId, position }),
  reorder: (id: number, position: number) => request<Item>('PATCH', `/api/items/${id}/reorder`, { position }),
  exportUrl: (id: number) => `/api/items/${id}/export`,
}

export const notesApi = {
  get: (itemId: number) => request<Note>('GET', `/api/items/${itemId}/notes`),
  backlinks: (itemId: number) => request<Backlink[]>('GET', `/api/items/${itemId}/notes/backlinks`),
  save: (itemId: number, content: string, format: NoteFormat) =>
    request<Note>('PUT', `/api/items/${itemId}/notes`, { content, format }),
}

export const dashboardApi = {
  summary: () => request<DashboardSummary>('GET', '/api/dashboard/summary'),
  /** Level, XP, badges, streak and today's learning actions towards `goal`. */
  stats: (goal: number) =>
    request<LearningStats>(
      'GET',
      `/api/dashboard/stats?goal=${goal}&tz=${encodeURIComponent(Intl.DateTimeFormat().resolvedOptions().timeZone)}`,
    ),
  today: () =>
    request<Today>('GET', `/api/dashboard/today?tz=${encodeURIComponent(Intl.DateTimeFormat().resolvedOptions().timeZone)}`),
  /** days: 0 = all history. Days follow the browser's time zone. */
  activity: (days: number, planId: number | null) => {
    const q = new URLSearchParams({ days: String(days), tz: Intl.DateTimeFormat().resolvedOptions().timeZone })
    if (planId) q.set('planId', String(planId))
    return request<Activity>('GET', `/api/dashboard/activity?${q}`)
  },
  /** Topics you completed from..to (inclusive yyyy-MM-dd days in the browser's time zone). */
  completed: (from: string, to: string, planId: number | null) => {
    const q = new URLSearchParams({ from, to, tz: Intl.DateTimeFormat().resolvedOptions().timeZone })
    if (planId) q.set('planId', String(planId))
    return request<CompletedHistory>('GET', `/api/dashboard/completed?${q}`)
  },
}

export interface ImportParams {
  sheet?: string | null
  headerRow?: number | null
  columnRoles?: ColumnRole[] | null
  newPlanName?: string | null
  allSheets?: boolean
  allowDuplicate?: boolean
}

function importForm(file: File, p: ImportParams): FormData {
  const form = new FormData()
  form.append('file', file)
  if (p.sheet) form.append('sheet', p.sheet)
  if (p.headerRow) form.append('headerRow', String(p.headerRow))
  if (p.columnRoles?.length) form.append('columnRoles', p.columnRoles.join(','))
  if (p.newPlanName) form.append('newPlanName', p.newPlanName)
  if (p.allSheets) form.append('allSheets', 'true')
  if (p.allowDuplicate) form.append('allowDuplicate', 'true')
  return form
}

export const importApi = {
  preview: (planId: number | null, file: File, p: ImportParams) =>
    request<ImportPreview>('POST', planId ? `/api/plans/${planId}/import/preview` : '/api/import/preview', importForm(file, p)),
  confirm: (planId: number | null, file: File, p: ImportParams) =>
    request<ImportResult>('POST', planId ? `/api/plans/${planId}/import/confirm` : '/api/import/confirm', importForm(file, p)),
  /** Header row only, ready to fill in. */
  blankTemplateUrl: '/api/import/template',
  /** Same columns plus example rows showing nesting. */
  exampleTemplateUrl: '/api/import/template?examples=true',
}

export const adminApi = {
  backup: () => request<BackupFile>('POST', '/api/admin/backup'),
  backups: () => request<BackupFile[]>('GET', '/api/admin/backups'),
  backupSettings: () => request<BackupSettings>('GET', '/api/admin/backup-settings'),
  /** blank directory = back to the default folder */
  setBackupDirectory: (directory: string) => request<BackupSettings>('PUT', '/api/admin/backup-settings', { directory }),
  folders: (path: string | null) =>
    request<FolderListing>('GET', '/api/admin/folders' + (path ? `?path=${encodeURIComponent(path)}` : '')),
  restoreBackup: (fileName: string) =>
    request<RestoreResult>('POST', `/api/admin/backups/${encodeURIComponent(fileName)}/restore`),
  /** blank directory = stop copying backups to a second folder */
  setBackupMirror: (directory: string) => request<BackupSettings>('PUT', '/api/admin/backup-mirror', { directory }),
  deleteBackup: (fileName: string) => request<void>('DELETE', `/api/admin/backups/${encodeURIComponent(fileName)}`),
  backupStatus: () => request<BackupStatus>('GET', '/api/admin/backup-status'),
  checkBackup: (fileName: string) => request<BackupCheck>('POST', `/api/admin/backups/${encodeURIComponent(fileName)}/check`),
  setRetention: (r: Retention) => request<BackupSettings>('PUT', '/api/admin/backup-retention', r),
  /** dryRun: list what would be deleted without deleting */
  cleanup: (dryRun: boolean) => request<BackupFile[]>('POST', `/api/admin/backups/cleanup?dryRun=${dryRun}`),
  restoreFile: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return request<RestoreResult>('POST', '/api/admin/restore', form)
  },
}

export const linksApi = {
  list: (itemId: number) => request<Link[]>('GET', `/api/items/${itemId}/links`),
  add: (itemId: number, url: string, title: string | null) => request<Link>('POST', `/api/items/${itemId}/links`, { url, title }),
  remove: (id: number) => request<void>('DELETE', `/api/links/${id}`),
}

export const timeApi = {
  forItem: (itemId: number) => request<ItemTime>('GET', `/api/items/${itemId}/time`),
  log: (itemId: number, minutes: number) => request<TimeEntry>('POST', `/api/items/${itemId}/time`, { minutes }),
  remove: (id: number) => request<void>('DELETE', `/api/time/${id}`),
}

export const tagsApi = {
  all: () => request<TagCount[]>('GET', '/api/tags'),
  set: (itemId: number, tags: string[]) => request<string[]>('PUT', `/api/items/${itemId}/tags`, { tags }),
}

export const reviewsApi = {
  due: () => request<DueReview[]>('GET', '/api/reviews/due'),
  review: (itemId: number, remembered: boolean) => request<ReviewResult>('POST', `/api/reviews/${itemId}`, { remembered }),
  stop: (itemId: number) => request<void>('DELETE', `/api/reviews/${itemId}`),
}

export const searchApi = {
  search: (q: string, tag: string | null) => {
    const p = new URLSearchParams()
    if (q.trim()) p.set('q', q.trim())
    if (tag) p.set('tag', tag)
    return request<SearchResult>('GET', `/api/search?${p}`)
  },
}

export const syncApi = {
  preview: (planId: number, file: File) => {
    const form = new FormData()
    form.append('file', file)
    return request<SyncPreview>('POST', `/api/plans/${planId}/sync/preview`, form)
  },
  apply: (planId: number, file: File, selected: string[]) => {
    const form = new FormData()
    form.append('file', file)
    selected.forEach((k) => form.append('selected', k))
    return request<SyncResult>('POST', `/api/plans/${planId}/sync/apply`, form)
  },
}

export const flashcardsApi = {
  due: (planId: number | null = null) =>
    request<DueCard[]>('GET', '/api/flashcards/due' + (planId ? `?planId=${planId}` : '')),
  review: (id: number, remembered: boolean) => request<CardReviewOutcome>('POST', `/api/flashcards/${id}/review`, { remembered }),
  forItem: (itemId: number) => request<ItemCard[]>('GET', `/api/items/${itemId}/flashcards`),
}

export const confidenceApi = {
  /** level null clears the rating */
  rate: (itemId: number, level: number | null) => request<ConfidenceRated>('PUT', `/api/items/${itemId}/confidence`, { level }),
  shaky: () => request<ShakyItem[]>('GET', '/api/confidence/shaky'),
}

export const planBackupApi = {
  preview: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return request<PlanBackupPreview>('POST', '/api/import/backup/preview', form)
  },
  restore: (file: File, newPlanName: string | null) => {
    const form = new FormData()
    form.append('file', file)
    if (newPlanName) form.append('newPlanName', newPlanName)
    return request<ImportResult>('POST', '/api/import/backup/confirm', form)
  },
}

export const phoneSyncApi = {
  pairing: () => request<SyncPairing>('GET', '/api/sync/pairing'),
  /** A new token unpairs every phone. */
  newToken: () => request<SyncPairing>('POST', '/api/sync/pairing/token'),
  /** Queues the whole plan for every paired phone; each phone's copy is replaced on its next sync. */
  sendPlan: (planId: number) => request<PendingPlanSend[]>('POST', `/api/sync/send/${planId}`),
  pendingSends: () => request<PendingPlanSend[]>('GET', '/api/sync/send'),
  cancelSend: (planKey: string, deviceId: string) =>
    request<void>('DELETE', `/api/sync/send/${encodeURIComponent(planKey)}/${encodeURIComponent(deviceId)}`),
}
