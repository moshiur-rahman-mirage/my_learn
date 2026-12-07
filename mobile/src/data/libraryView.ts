import { Directory, File, Paths } from 'expo-file-system'
import { create } from 'zustand'
import type { FormatFilter, SortKey } from '@/domain/libraryList'

/** How the library list looks (list/grid, filter, sort). Kept in books/view.json, phone-only like the library. */
export interface LibraryView { mode: 'list' | 'grid'; format: FormatFilter; sort: SortKey }
const DEFAULT: LibraryView = { mode: 'list', format: 'all', sort: 'recent' }
const file = () => new File(Paths.document, 'books', 'view.json')

export const useLibraryView = create<LibraryView>(() => DEFAULT)

export async function loadLibraryView(): Promise<void> {
  try {
    const f = file()
    if (!f.exists) return
    const r = JSON.parse(await f.text()) as Partial<LibraryView>
    useLibraryView.setState({
      mode: r.mode === 'grid' ? 'grid' : 'list',
      format: (['all', 'epub', 'pdf', 'mobi', 'audio', 'other'] as const).find((x) => x === r.format) ?? 'all',
      sort: (['recent', 'title', 'progress'] as const).find((x) => x === r.sort) ?? 'recent',
    })
  } catch { /* keep defaults */ }
}

export function setLibraryView(patch: Partial<LibraryView>): void {
  useLibraryView.setState(patch)
  const { mode, format, sort } = useLibraryView.getState()
  try {
    new Directory(Paths.document, 'books').create({ intermediates: true, idempotent: true })
    const f = file()
    if (!f.exists) f.create({ intermediates: true })
    void f.write(JSON.stringify({ mode, format, sort })).catch(() => undefined)
  } catch { /* a view preference is not worth an error */ }
}
