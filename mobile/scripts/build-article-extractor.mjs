// Builds the article extractor (renderer/article-main.ts + Readability + the shared Markdown converter)
// into ONE self-contained HTML file: assets/renderer/article-extractor.html. Run after changing
// renderer/article-main.ts or src/article/{extract,markdown,url}.ts: npm run article-extractor
import { writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { build } from 'esbuild'

const root = join(dirname(fileURLToPath(import.meta.url)), '..')
const r = await build({
  entryPoints: [join(root, 'renderer', 'article-main.ts')],
  bundle: true, format: 'iife', platform: 'browser', target: ['chrome100'],
  minify: true, write: false, outdir: join(root, 'renderer', 'out'),
  legalComments: 'none', logLevel: 'warning',
})
const js = r.outputFiles.find((f) => f.path.endsWith('.js')).text.replace(/<\/script/gi, '<\\/script')
const html = `<!doctype html>
<html><head><meta charset="utf-8"></head>
<body><script>${js}</script></body></html>
`
writeFileSync(join(root, 'assets', 'renderer', 'article-extractor.html'), html)
console.log(`article-extractor.html: ${(html.length / 1024).toFixed(0)} KB`)
