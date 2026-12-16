// 接触表：一次看很多时间点，用于检查节奏与转场。
// 用法：node sheet.mjs [--cols=4] [--scale=0.25] [--name=flow] 0.3 1.2 2.6 ...
import { fileURLToPath, pathToFileURL } from 'url';
import path from 'path';
import fs from 'fs';
const here = path.dirname(fileURLToPath(import.meta.url));
import { loadChromium } from './pw.mjs';
const chromium = loadChromium();
const arg = (k, d) => { const a = process.argv.find(x => x.startsWith(`--${k}=`)); return a ? a.split('=')[1] : d; };
const times = process.argv.slice(2).filter(a => !a.startsWith('--')).map(Number);
const cols = Number(arg('cols', 4));
const scale = Number(arg('scale', 0.25));
const name = arg('name', 'sheet');
const outDir = path.join(here, 'build');
fs.mkdirSync(outDir, { recursive: true });
const b = await chromium.launch();
const p = await b.newPage({ viewport: { width: 1920, height: 1080 }, deviceScaleFactor: scale });
p.on('pageerror', e => console.error('PAGE ERROR:', e.message));
await p.goto(pathToFileURL(path.join(here, 'film.html')).href);
await p.evaluate(() => window.__ready);
const shots = [];
for (const t of times) {
  await p.evaluate(tt => window.renderAt(tt), t);
  shots.push({ t, buf: (await p.screenshot({ type: 'jpeg', quality: 88 })).toString('base64') });
}
const cw = Math.round(1920 * scale), ch = Math.round(1080 * scale);
const rows = Math.ceil(times.length / cols);
const q = await b.newPage({ viewport: { width: cols * cw, height: rows * ch } });
await q.setContent(`<body style="margin:0;background:#000;display:grid;grid-template-columns:repeat(${cols},${cw}px)">${shots.map(s => `<div style="position:relative;width:${cw}px;height:${ch}px"><img src="data:image/jpeg;base64,${s.buf}" style="display:block"><span style="position:absolute;left:6px;top:4px;font:600 15px Menlo;color:#fff;background:rgba(0,0,0,.7);padding:1px 6px">${s.t.toFixed(2)}s</span></div>`).join('')}</body>`);
await q.waitForFunction(() => Array.from(document.images).every(i => i.complete));
const f = path.join(outDir, `${name}.jpg`);
await q.screenshot({ path: f, type: 'jpeg', quality: 85 });
console.log(f, `${times.length} frames`);
await b.close();
