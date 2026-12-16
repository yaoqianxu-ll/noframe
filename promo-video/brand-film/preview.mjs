// 渲染若干时间点的静帧，用于检查版式：node preview.mjs 1.5 4.2 9 ...
import { fileURLToPath, pathToFileURL } from 'url';
import path from 'path';
import fs from 'fs';
const here = path.dirname(fileURLToPath(import.meta.url));
import { loadChromium } from './pw.mjs';
const chromium = loadChromium();
const times = process.argv.slice(2).filter(a => !a.startsWith('--')).map(Number);
const scale = Number((process.argv.find(a => a.startsWith('--scale=')) || '--scale=0.5').split('=')[1]);
const outDir = path.join(here, 'build', 'preview');
fs.mkdirSync(outDir, { recursive: true });
const b = await chromium.launch();
const p = await b.newPage({ viewport: { width: 1920, height: 1080 }, deviceScaleFactor: scale });
p.on('pageerror', e => console.error('PAGE ERROR:', e.message));
p.on('console', m => { if (m.type() === 'error') console.error('CONSOLE:', m.text()); });
await p.goto(pathToFileURL(path.join(here, 'film.html')).href);
await p.evaluate(() => window.__ready);
for (const t of times) {
  await p.evaluate(tt => window.renderAt(tt), t);
  const f = path.join(outDir, `t${t.toFixed(2).padStart(5, '0')}.png`);
  await p.screenshot({ path: f });
  console.log(f);
}
await b.close();
