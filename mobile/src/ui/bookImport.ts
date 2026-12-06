import { File } from 'expo-file-system'
import { Alert } from 'react-native'
import * as DocumentPicker from 'expo-document-picker'
import { create } from 'zustand'
import { addBook } from '@/data/books'

export const useBookImport = create<{ adding: number }>(() => ({ adding: 0 }))

/** Opens the file picker and copies every chosen file into the library; alerts about failures. */
export async function pickAndAddBooks(): Promise<void> {
  if (useBookImport.getState().adding > 0) return
  let res: DocumentPicker.DocumentPickerResult
  try {
    res = await DocumentPicker.getDocumentAsync({ type: '*/*', multiple: true, copyToCacheDirectory: true })
  } catch (e) {
    Alert.alert('Could not open files', e instanceof Error ? e.message : String(e))
    return
  }
  if (res.canceled || !res.assets.length) return
  useBookImport.setState({ adding: res.assets.length })
  const failures: string[] = []
  for (const a of res.assets) {
    try {
      await addBook(a.uri, a.name)
    } catch (e) {
      failures.push(e instanceof Error ? e.message : `“${a.name}” could not be added.`)
    } finally {
      // the picker's cache copy is no longer needed once the book is in the library
      try {
        const tmp = new File(a.uri)
        if (tmp.exists && a.uri.includes('/cache/')) tmp.delete()
      } catch {
        // already gone
      }
    }
  }
  useBookImport.setState({ adding: 0 })
  if (failures.length) Alert.alert(failures.length === res.assets.length ? 'Nothing was added' : 'Some files were skipped', failures.join('\n\n'))
}
