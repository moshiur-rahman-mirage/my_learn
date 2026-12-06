import { beforeEach, describe, expect, it, vi } from 'vitest'

/**
 * restoreAppDb against fakes that behave like the real expo modules where it matters:
 * File.copy is ASYNCHRONOUS (finishes a moment later), and opening a database that is not there creates an empty one.
 * The missing `await` on copy once restored an empty database and wiped a phone; these tests pin that down.
 */
type Content = { plans: number; deviceId: string | null; foreign?: boolean }
const { disk, copies, DIR } = vi.hoisted(() => ({
  disk: new Map<string, { plans: number; deviceId: string | null; foreign?: boolean }>(), // path -> database contents (foreign: valid SQLite, but not a Tomo database)
  copies: [] as Array<'lost' | 'wrong'>, // how the next copy() calls misbehave (empty = behave)
  DIR: '/data/SQLite',
}))

vi.mock('@/db/migrate', () => ({ configure: async () => {}, migrate: async () => 9 }))
vi.mock('expo-sqlite', () => ({
  defaultDatabaseDirectory: DIR,
  openDatabaseAsync: async (name: string, _o: unknown, dir: string = DIR) => {
    const path = `${dir}/${name}`
    if (!disk.has(path)) disk.set(path, { plans: 0, deviceId: null }) // like SQLite: a missing file becomes a new empty database
    const content = () => disk.get(path)!
    return {
      execAsync: async (sql: string) => {
        const m = /VACUUM INTO '(.*)'/.exec(sql)
        if (m) disk.set(m[1], { ...content() })
      },
      runAsync: async () => ({ changes: 0, lastInsertRowId: 0 }),
      getAllAsync: async () => [],
      getFirstAsync: async (sql: string) => {
        if (sql.includes('sqlite_master')) return { n: 1 }
        if (sql.includes('COUNT(*) AS n FROM learning_plan')) { if (content().foreign) throw new Error('no such table: learning_plan'); return { n: content().plans } }
        if (sql.includes('device_id')) return content().deviceId === null ? null : { value: content().deviceId }
        return null
      },
      closeAsync: async () => {},
    }
  },
}))
vi.mock('expo-file-system', () => {
  class File {
    uri: string
    constructor(uri: string) { this.uri = uri }
    get path() { return decodeURIComponent(this.uri.replace(/^file:\/\//, '')) }
    get name() { return this.path.split('/').pop()! }
    get parentDirectory() { return { uri: `file://${this.path.split('/').slice(0, -1).join('/')}` } }
    get exists() { return disk.has(this.path) }
    get size() { return this.exists ? 1000 : 0 }
    delete() { disk.delete(this.path) }
    open() { return { readBytes: async () => new TextEncoder().encode('SQLite format 3\0'), close: () => {} } }
    async copy(to: File) {
      await new Promise((r) => setTimeout(r, 5)) // the real one finishes later
      const how = copies.shift()
      if (how === 'lost') return // reported as done, but nothing arrived
      disk.set(to.path, how === 'wrong' ? { plans: 0, deviceId: 'new-empty' } : { ...disk.get(this.path)! })
    }
  }
  return { File }
})

import { restoreAppDb } from '@/db/expoDb'
import { File } from 'expo-file-system'
import { fingerprintOf, sameData } from '@/db/fingerprint'

const live = `${DIR}/learning-tracker.db`
const f = (p: string) => new File(`file://${p}`)

beforeEach(() => { disk.clear(); copies.length = 0 })

describe('restoreAppDb', () => {
  it('puts the backup in place even though copy() finishes later', async () => {
    disk.set(live, { plans: 2, deviceId: 'phone-now' })
    disk.set('/data/backup.db', { plans: 36, deviceId: 'phone-then' })
    await restoreAppDb(f('/data/backup.db'), f('/data/safety.db'))
    expect(disk.get(live)).toEqual({ plans: 36, deviceId: 'phone-then' })
  })

  it('refuses to report success when the copy silently did not happen, and puts the old data back', async () => {
    disk.set(live, { plans: 2, deviceId: 'phone-now' })
    disk.set('/data/backup.db', { plans: 36, deviceId: 'phone-then' })
    copies.push('lost')
    await expect(restoreAppDb(f('/data/backup.db'), f('/data/safety.db'))).rejects.toThrow(/could not be copied|does not match/)
    expect(disk.get(live)).toEqual({ plans: 2, deviceId: 'phone-now' })
  })

  it('rejects a SQLite file that is not a Tomo database before touching anything (it would otherwise be migrated into an empty one)', async () => {
    disk.set(live, { plans: 2, deviceId: 'phone-now' })
    disk.set('/data/other.db', { plans: 0, deviceId: null, foreign: true })
    await expect(restoreAppDb(f('/data/other.db'), f('/data/safety.db'))).rejects.toThrow(/not a Tomo database/)
    expect(disk.get(live)).toEqual({ plans: 2, deviceId: 'phone-now' })
    expect(disk.has('/data/safety.db')).toBe(false)
  })

  it('undoes a restore whose contents differ from the backup (an empty database has the same tables)', async () => {
    disk.set(live, { plans: 2, deviceId: 'phone-now' })
    disk.set('/data/backup.db', { plans: 36, deviceId: 'phone-then' })
    copies.push('wrong') // a copy that "succeeds" but leaves different contents behind
    await expect(restoreAppDb(f('/data/backup.db'), f('/data/safety.db'))).rejects.toThrow(/does not match/)
    expect(disk.get(live)).toEqual({ plans: 2, deviceId: 'phone-now' })
  })
})

describe('sameData', () => {
  it('needs equal plan counts and, when the backup has one, the same device id', () => {
    expect(sameData({ plans: 3, deviceId: 'a' }, { plans: 3, deviceId: 'a' })).toBe(true)
    expect(sameData({ plans: 3, deviceId: 'a' }, { plans: 0, deviceId: 'a' })).toBe(false)
    expect(sameData({ plans: 3, deviceId: 'a' }, { plans: 3, deviceId: 'b' })).toBe(false)
    expect(sameData({ plans: 3, deviceId: null }, { plans: 3, deviceId: 'b' })).toBe(true)
  })
  it('reads both values from a database', async () => {
    const db = { first: async (sql: string) => (sql.includes('learning_plan') ? { n: 4 } : { value: 'dev' }) } as never
    expect(await fingerprintOf(db)).toEqual({ plans: 4, deviceId: 'dev' })
  })
})
