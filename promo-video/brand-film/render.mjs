// 逐帧渲染：film.html 的 renderAt(t) 是时间的纯函数，这里按帧号截图即可。
// 用法：node render.mjs [--workers=4] [--from=0] [--to=1140] [--out=build/frames]
import { fileURLToPath, pathToFileURL } from 'url';
import path from 'path';
import fs from 'fs';
const here = path.dirname(fileURLToPath(import.meta.url));
import { loadChromium, loadTimeline } from './pw.mjs';
const chromium = loadChromium();
const T = loadTimeline();
const arg = (k, d) => { const a = process.argv.find(x => x.startsWith(`--${k}=`)); return a ? a.split('=')[1] : d; };
const total = Math.round(T.duration * T.fps);
const from = Number(arg('from', 0));
const to = Number(arg('to', total));
const workers = Number(arg('workers', 4));
const outDir = path.resolve(here, arg('out', 'build/frames'));
fs.mkdirSync(outDir, { recursive: true });
const name = i => path.join(outDir, `f${String(i).padStart(5, '0')}.png`);
const t0 = Date.now();
let done = 0;
async function run(k) {
  const b = await chromium.launch();
  const p = await b.newPage({ viewport: { width: 1920, height: 1080 }, deviceScaleFactor: 1 });
  p.on('pageerror', e => { console.error('PAGE ERROR:', e.message); process.exitCode = 1; });
  await p.goto(pathToFileURL(path.join(here, 'film.html')).href);
  await p.evaluate(() => window.__ready);
  for (let i = from + k; i < to; i += workers) {
    await p.evaluate(tt => window.renderAt(tt), i / T.fps);
    await p.screenshot({ path: name(i) });
    if (++done % 120 === 0) console.log(`${done}/${to - from} 帧  ${((Date.now() - t0) / 1000).toFixed(1)}s`);
  }
  await b.close();
}
await Promise.all(Array.from({ length: workers }, (_, k) => run(k)));
console.log(`渲染完成：${done} 帧 → ${outDir}，用时 ${((Date.now() - t0) / 1000).toFixed(1)}s`);
