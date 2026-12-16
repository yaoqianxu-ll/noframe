// 找到 playwright-core：优先用本目录的 node_modules，其次借用项目里 noframe-web 的安装。
import { createRequire } from 'module';
import { fileURLToPath } from 'url';
import path from 'path';

const here = path.dirname(fileURLToPath(import.meta.url));
const require = createRequire(import.meta.url);

export function loadChromium() {
  const candidates = ['playwright-core', 'playwright', '../../noframe-web/node_modules/playwright-core', '../../noframe-web/node_modules/playwright'];
  for (const name of candidates) {
    try {
      return require(name).chromium;
    } catch (e) {
      /* 试下一个 */
    }
  }
  throw new Error('找不到 playwright-core：请先在 noframe-web 里执行 npm install');
}

export const dir = here;

export function loadTimeline() {
  return require('./timeline.js');
}
