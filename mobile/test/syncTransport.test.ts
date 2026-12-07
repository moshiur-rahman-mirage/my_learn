import { afterEach, describe, expect, it, vi } from 'vitest'
import { fetchTransport, SyncError } from '../src/sync/client'
import { parseCsv } from '../src/domain/spreadsheet'

afterEach(() => vi.unstubAllGlobals())

describe('fetchTransport', () => {
  it('turns a non-JSON 200 reply (captive portal) into a SyncError, not a raw SyntaxError', async () => {
    vi.stubGlobal('fetch', async () => new Response('<html>Sign in</html>', { status: 200 }))
    const err = await fetchTransport(1000)<object>('http://x/api', { method: 'GET', token: 't' }).catch((e: unknown) => e as SyncError)
    expect(err).toBeInstanceOf(SyncError)
    expect((err as SyncError).kind).toBe('protocol')
  })

  it('times out a body that stalls after the headers arrived', async () => {
    vi.stubGlobal('fetch', (_u: string, init: { signal: AbortSignal }) => Promise.resolve({
      ok: true, status: 200, statusText: 'OK',
      json: () => new Promise((_res, rej) => init.signal.addEventListener('abort', () => rej(new Error('aborted')))),
    }))
    const err = await fetchTransport(50)<object>('http://x/api', { method: 'GET', token: 't' }).catch((e: unknown) => e as SyncError)
    expect(err).toBeInstanceOf(SyncError)
    expect((err as SyncError).kind).toBe('unreachable')
  })
})

describe('parseCsv', () => {
  it('refuses a quoted value that is never closed', () => {
    expect(() => parseCsv('a,"b\nc,d', ',')).toThrow(/never closed/)
  })
})
