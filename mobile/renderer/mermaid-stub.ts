/**
 * Stands in for the real `mermaid` package inside the note viewer (see scripts/build-renderer.mjs).
 * Mermaid is ~5 MB of script, so it is NOT part of the viewer: the first time a note has a diagram,
 * the page asks the app for it ({type: 'needMermaid'}); the app injects renderer/mermaid-entry.ts's
 * bundle, which calls window.__mermaidLoaded(mermaid). Notes without diagrams never pay for it.
 */
interface RealMermaid {
  initialize(config: object): void
  render(id: string, source: string): Promise<{ svg: string }>
}
declare global {
  interface Window {
    __mermaidLoaded?: (m: RealMermaid) => void
    __mermaidReady?: Promise<RealMermaid>
  }
}

let config: object = {}
let applied: object | null = null

function load(): Promise<RealMermaid> {
  window.__mermaidReady ??= new Promise<RealMermaid>((resolve) => {
    window.__mermaidLoaded = resolve
    window.ReactNativeWebView?.postMessage(JSON.stringify({ type: 'needMermaid' }))
  })
  return window.__mermaidReady
}

const mermaid = {
  initialize(c: object) {
    config = c
  },
  async render(id: string, source: string) {
    const real = await load()
    if (applied !== config) {
      real.initialize(config)
      applied = config
    }
    return real.render(id, source)
  },
}
export default mermaid
