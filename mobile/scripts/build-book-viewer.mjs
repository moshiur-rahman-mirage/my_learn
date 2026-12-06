// Builds the offline book reader (renderer/book-main.js + foliate-js) into ONE self-contained
// HTML file: assets/renderer/book-viewer.html. Run after changing renderer/book-main.js: npm run book-viewer
import { readFileSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { build } from 'esbuild'

const root = join(dirname(fileURLToPath(import.meta.url)), '..')

/** pdf.js' worker is a module we ship as text and start from a Blob. */
const workerAsText = {
  name: 'worker-as-text',
  setup(b) {
    b.onLoad({ filter: /pdf\.worker\.mjs$/ }, (a) => ({ contents: readFileSync(a.path, 'utf8'), loader: 'text' }))
  },
}

const r = await build({
  entryPoints: [join(root, 'renderer', 'book-main.js')],
  bundle: true, format: 'iife', platform: 'browser', target: ['chrome100'],
  minify: true, write: false, outdir: join(root, 'renderer', 'out'),
  loader: { '.css': 'text' }, plugins: [workerAsText], legalComments: 'none', logLevel: 'warning',
})
const js = r.outputFiles.find((f) => f.path.endsWith('.js')).text.replace(/<\/script/gi, '<\\/script')
const html = `<!doctype html>
<html><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no">
<style>html,body{margin:0;height:100%;overflow:hidden}</style></head>
<body><script>${js}</script></body></html>
`
const out = join(root, 'assets', 'renderer', 'book-viewer.html')
writeFileSync(out, html)
console.log(`book-viewer.html: ${(html.length / 1024 / 1024).toFixed(1)} MB`)
