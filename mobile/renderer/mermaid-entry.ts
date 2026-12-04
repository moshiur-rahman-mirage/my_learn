// The real Mermaid, built on its own into assets/renderer/mermaid.html (JavaScript, despite the name,
// so Metro ships it as an asset). The app injects it into the viewer only when a note has a diagram.
import mermaid from 'mermaid'

window.__mermaidLoaded?.(mermaid)
declare global {
  interface Window { __mermaidLoaded?: (m: typeof mermaid) => void }
}
