/**
 * NOFRAME 前台预渲染脚本（快照式 SEO）
 *
 * 前置条件：
 *   1. 已执行 `npm run build` 生成 dist
 *   2. 后端服务可访问（默认 http://localhost:8080）
 *   3. 本机安装 Chrome / Chromium，或设置 CHROME_PATH
 *
 * 用法：
 *   npm run prerender
 *   CHROME_PATH=/usr/bin/chromium PRERENDER_API=https://api.example.com npm run prerender
 *
 * 产出：
 *   dist/index.html
 *   dist/journal/index.html
 *   dist/journal/<slug>/index.html
 *   ...作品 / 实验室 / 笔记详情
 *   dist/series/index.html、dist/series/<slug>/index.html（专栏列表与详情）
 *   dist/gallery/index.html、dist/gallery/<slug>/index.html（相册列表与相册详情）
 *   dist/archive/index.html、dist/guestbook/index.html、dist/links/index.html（归档 / 留言板 / 友链）
 */
import { createServer } from 'node:http'
import { readFile, writeFile, mkdir, stat } from 'node:fs/promises'
import { existsSync } from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { chromium } from 'playwright-core'

const rootDir = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const distDir = path.join(rootDir, 'dist')
const previewPort = Number(process.env.PRERENDER_PORT || 4173)
const apiBase = process.env.PRERENDER_API || 'http://localhost:8080'
const baseUrl = `http://127.0.0.1:${previewPort}`

const chromeCandidates = [
  process.env.CHROME_PATH,
  '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',
  '/Applications/Chromium.app/Contents/MacOS/Chromium',
  '/usr/bin/google-chrome',
  '/usr/bin/chromium',
  '/usr/bin/chromium-browser',
].filter(Boolean)
const executablePath = chromeCandidates.find((candidate) => existsSync(candidate))
if (!executablePath) {
  console.error('未找到 Chrome/Chromium，请设置 CHROME_PATH 环境变量')
  process.exit(1)
}
if (!existsSync(path.join(distDir, 'index.html'))) {
  console.error('未找到 dist/index.html，请先执行 npm run build')
  process.exit(1)
}

const mimeTypes = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript',
  '.css': 'text/css',
  '.json': 'application/json',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.webp': 'image/webp',
  '.ico': 'image/x-icon',
  '.woff2': 'font/woff2',
  '.txt': 'text/plain; charset=utf-8',
  '.xml': 'application/xml',
}

const server = createServer(async (req, res) => {
  try {
    const url = new URL(req.url, baseUrl)
    if (url.pathname.startsWith('/api/') || url.pathname.startsWith('/uploads/')) {
      const chunks = []
      for await (const chunk of req) chunks.push(chunk)
      const upstream = await fetch(apiBase + url.pathname + url.search, {
        method: req.method,
        headers: {
          'content-type': req.headers['content-type'] || 'application/json',
          'user-agent': req.headers['user-agent'] || 'noframe-prerender',
        },
        body: ['GET', 'HEAD'].includes(req.method) ? undefined : Buffer.concat(chunks),
      })
      res.writeHead(upstream.status, {
        'content-type': upstream.headers.get('content-type') || 'application/json',
      })
      res.end(Buffer.from(await upstream.arrayBuffer()))
      return
    }

    let filePath = path.join(distDir, decodeURIComponent(url.pathname))
    if (url.pathname === '/') filePath = path.join(distDir, 'index.html')
    try {
      const info = await stat(filePath)
      if (info.isDirectory()) filePath = path.join(filePath, 'index.html')
    } catch {
      filePath = path.join(distDir, 'index.html')
    }
    const content = await readFile(filePath)
    res.writeHead(200, { 'content-type': mimeTypes[path.extname(filePath)] || 'application/octet-stream' })
    res.end(content)
  } catch (error) {
    res.writeHead(500)
    res.end(String(error))
  }
})

async function apiData(pathname) {
  const response = await fetch(`${apiBase}/api/v1${pathname}`)
  if (!response.ok) throw new Error(`API ${pathname} -> HTTP ${response.status}`)
  const json = await response.json()
  return json.data
}

async function collectRoutes() {
  const staticRoutes = [
    '/',
    '/journal',
    '/works',
    '/lab',
    '/notes',
    '/series',
    '/gallery',
    '/archive',
    '/guestbook',
    '/links',
    '/tools',
    '/about',
    '/stats',
    '/now',
  ]
  const [articles, projects, labs, notes, series, albums] = await Promise.all([
    apiData('/articles?page=1&pageSize=100'),
    apiData('/projects?page=1&pageSize=100'),
    apiData('/labs?page=1&pageSize=100'),
    apiData('/notes?page=1&pageSize=100'),
    // 专栏 / 相册接口返回 Result<List>，data 直接是数组（非分页结构）
    apiData('/series?page=1&pageSize=100'),
    apiData('/gallery?page=1&pageSize=100'),
  ])
  const routes = [...staticRoutes]
  articles.records.forEach((item) => routes.push(`/journal/${item.slug}`))
  projects.records.forEach((item) => routes.push(`/works/${item.slug}`))
  labs.records.forEach((item) => routes.push(`/lab/${item.slug}`))
  notes.records.forEach((item) => routes.push(`/notes/${item.slug}`))
  series.forEach((item) => routes.push(`/series/${item.slug}`))
  albums.forEach((item) => routes.push(`/gallery/${item.slug}`))
  return Array.from(new Set(routes))
}

function outputPath(route) {
  if (route === '/') return path.join(distDir, 'index.html')
  return path.join(distDir, route.replace(/^\//, ''), 'index.html')
}

const routes = await collectRoutes()
console.log(`开始预渲染 ${routes.length} 个页面…`)

await new Promise((resolve) => server.listen(previewPort, '127.0.0.1', resolve))
const browser = await chromium.launch({ executablePath, headless: true })
const context = await browser.newContext({ viewport: { width: 1440, height: 900 } })
const page = await context.newPage()

let success = 0
for (const route of routes) {
  try {
    await page.goto(baseUrl + route, { waitUntil: 'networkidle', timeout: 45000 })
    await page.waitForTimeout(400)
    await page.evaluate(() => {
      document.querySelectorAll('.nf-reveal').forEach((el) => el.classList.add('nf-reveal-visible'))
    })
    const html = await page.content()
    const target = outputPath(route)
    await mkdir(path.dirname(target), { recursive: true })
    await writeFile(target, html, 'utf-8')
    success += 1
    console.log(`  ✓ ${route}`)
  } catch (error) {
    console.warn(`  ✗ ${route}: ${error.message}`)
  }
}

await browser.close()
await new Promise((resolve) => server.close(resolve))
console.log(`预渲染完成：${success}/${routes.length}`)
