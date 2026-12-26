/* NOFRAME Service Worker：PWA 离线缓存 + Web Push + 分享目标 */
// 缓存版本号：改动缓存策略时改这里（v3 → v4…），旧页面里的 SW 更新后会清掉所有旧缓存，
// 否则用户会一直看到旧逻辑，只有强刷（会绕过 SW）才正常。
const CACHE_VERSION = 'v4'
const SHELL_CACHE = `noframe-shell-${CACHE_VERSION}`
const STATIC_CACHE = `noframe-static-${CACHE_VERSION}`
const PAGE_CACHE = `noframe-pages-${CACHE_VERSION}`
const SITE_CONFIG_CACHE = `noframe-site-config-${CACHE_VERSION}`
const SHARE_CACHE = 'noframe-share-v1'
const CACHE_NAMES = [SHELL_CACHE, STATIC_CACHE, PAGE_CACHE, SITE_CONFIG_CACHE, SHARE_CACHE]

// 分享目标暂存：manifest 的 share_target 会 POST 到这里，解析后写入 Cache，再由灵感箱页面读取
const SHARE_TARGET_PATH = '/share-target'
const SHARE_REDIRECT_PATH = '/inspiration?shared=1'
const SHARE_PAYLOAD_URL = '/__share_payload__'
const SHARE_IMAGE_URL = '/__share_image__'
const SHARE_IMAGE_MAX_BYTES = 8 * 1024 * 1024
const SHARE_TEXT_LIMIT = 4000

const PRECACHE_URLS = [
  '/',
  '/index.html',
  '/site.webmanifest',
  '/icon-192.png',
  '/icon-512.png',
]

// 只缓存「站点外观」类公开配置，用于离线兜底；文案、导航、页脚都是后台随时会改的内容，
// 一律实时取网络，避免线上题字改了但访客一直看到旧版。
// 聊天、通知、鉴权、内容与后台接口永不缓存。
const SITE_CONFIG_PATHS = [
  /^\/api\/v1\/site\/(image-config)$/,
]

const OFFLINE_HTML = `<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>NOFRAME · 离线</title>
<style>body{margin:0;min-height:100vh;display:grid;place-items:center;background:#0b0b0c;color:#f2efe9;font-family:ui-monospace,monospace;text-align:center;padding:24px}main{max-width:420px}p{color:#8d8d93;line-height:1.8;font-size:14px}a{display:inline-block;margin-top:24px;padding:10px 18px;border:1px solid #c8ff2e;color:#c8ff2e;text-decoration:none}</style>
</head><body><main><p style="color:#c8ff2e;letter-spacing:.2em;font-size:10px">NOFRAME / OFFLINE</p><h1>离线了</h1><p>当前网络不可用。已经保存到离线库的文章和笔记仍然可以阅读。</p><a href="/offline">打开离线库</a></main></body></html>`

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(SHELL_CACHE)
      .then((cache) => Promise.all(PRECACHE_URLS.map((url) => cache.add(url).catch(() => undefined))))
      .then(() => self.skipWaiting()),
  )
})

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((key) => !CACHE_NAMES.includes(key)).map((key) => caches.delete(key))))
      .then(() => self.clients.claim()),
  )
})

async function handleNavigation(request) {
  // 页面本身一律网络优先、缓存只作离线兜底；每次成功都覆盖旧缓存，
  // 这样发版后普通刷新（哪怕带的是旧 URL）也能拿到最新的 index.html 引用的新资源。
  const cache = await caches.open(PAGE_CACHE)
  try {
    const response = await fetch(request)
    if (response && response.ok && response.type === 'basic') {
      cache.put(request, response.clone()).catch(() => undefined)
    }
    return response
  } catch {
    const cached = await cache.match(request, { ignoreSearch: true })
      || await caches.match('/index.html')
      || await caches.match('/')
    if (cached) {
      return cached
    }
    return new Response(OFFLINE_HTML, {
      status: 200,
      headers: { 'Content-Type': 'text/html; charset=utf-8' },
    })
  }
}

// 静态资源优先用缓存在线，但每次都向服务器校验（ETag / Last-Modified）：
// 内容没变返回 304（不重新下载），内容变了立刻换成新文件。
// 原来的纯「缓存优先」会让改过的图片、脚本一直卡在旧版本。
async function cacheFirstRevalidate(request, event) {
  const cache = await caches.open(STATIC_CACHE)
  const cached = await cache.match(request)
  if (!cached) {
    const response = await fetch(request)
    if (response.ok) {
      cache.put(request, response.clone()).catch(() => undefined)
    }
    return response
  }
  const revalidate = fetch(request)
    .then((response) => {
      if (response.status === 304) return cached
      if (response.ok) {
        cache.put(request, response.clone()).catch(() => undefined)
        return response
      }
      return cached
    })
    .catch(() => cached)
  // 先把缓存版本还给页面（快），校验结果在后台落库；极端情况下给 waitUntil 兜住生命周期
  if (event && typeof event.waitUntil === 'function') {
    event.waitUntil(revalidate.then(() => undefined))
  }
  return cached
}

async function networkFirstApi(request) {
  const cache = await caches.open(SITE_CONFIG_CACHE)
  try {
    const response = await fetch(request)
    if (response.ok) {
      cache.put(request, response.clone()).catch(() => undefined)
    }
    return response
  } catch {
    const cached = await cache.match(request)
    if (cached) {
      return cached
    }
    return new Response(JSON.stringify({ code: 503, message: '当前处于离线状态', data: null }), {
      status: 200,
      headers: { 'Content-Type': 'application/json; charset=utf-8' },
    })
  }
}

function shareText(value) {
  if (typeof value !== 'string') return ''
  return value.trim().slice(0, SHARE_TEXT_LIMIT)
}

/**
 * 处理系统分享：把 title / text / url 与图片暂存到 Cache，然后 303 跳到灵感箱。
 * 无论解析成功与否都重定向，避免用户停在空白页。
 */
async function handleShareTarget(request) {
  try {
    const form = await request.formData()
    const cache = await caches.open(SHARE_CACHE)

    const payload = {
      title: shareText(form.get('title')),
      text: shareText(form.get('text')),
      url: shareText(form.get('url')),
      sharedAt: Date.now(),
    }
    await cache.put(SHARE_PAYLOAD_URL, new Response(JSON.stringify(payload), {
      headers: { 'Content-Type': 'application/json; charset=utf-8' },
    }))

    const file = form.get('image')
    const isBlob = file && typeof file === 'object' && typeof file.size === 'number'
    if (isBlob && file.size > 0 && file.size <= SHARE_IMAGE_MAX_BYTES) {
      const safeName = encodeURIComponent(file.name || `shared-${Date.now()}.jpg`)
      await cache.put(SHARE_IMAGE_URL, new Response(file, {
        headers: {
          'Content-Type': file.type || 'image/jpeg',
          'x-file-name': safeName,
        },
      }))
    } else {
      await cache.delete(SHARE_IMAGE_URL)
    }
  } catch (error) {
    // 解析失败也放行，前端会展示空表单
  }
  return Response.redirect(new URL(SHARE_REDIRECT_PATH, self.location.origin).toString(), 303)
}

self.addEventListener('fetch', (event) => {
  const request = event.request
  const url = new URL(request.url)
  // 分享目标：必须最先拦截 POST，否则会被下面的 GET 判断直接放过
  if (url.origin === self.location.origin && url.pathname === SHARE_TARGET_PATH && request.method === 'POST') {
    event.respondWith(handleShareTarget(request))
    return
  }
  if (request.method !== 'GET') {
    return
  }
  if (url.origin !== self.location.origin || url.pathname === '/sw.js') {
    return
  }
  if (request.mode === 'navigate') {
    event.respondWith(handleNavigation(request))
    return
  }
  if (url.pathname.startsWith('/api/')) {
    if (SITE_CONFIG_PATHS.some((pattern) => pattern.test(url.pathname))) {
      event.respondWith(networkFirstApi(request))
    }
    return
  }
  const isDevAsset = url.pathname.startsWith('/src/')
    || url.pathname.startsWith('/@')
    || url.pathname.startsWith('/node_modules/')
  const isStaticAsset = url.pathname.startsWith('/assets/')
    || ['script', 'style', 'font', 'image'].includes(request.destination)
  if (!isDevAsset && isStaticAsset) {
    event.respondWith(cacheFirstRevalidate(request, event))
  }
})

self.addEventListener('push', (event) => {
  let data = {}
  try {
    data = event.data ? event.data.json() : {}
  } catch (e) {
    data = { body: event.data ? event.data.text() : '' }
  }
  const title = data.title || 'NOFRAME'
  const options = {
    body: data.body || '',
    icon: data.icon || '/icon-192.png',
    badge: data.badge || '/icon-192.png',
    tag: data.tag || undefined,
    data: { url: data.url || '/' },
  }
  event.waitUntil(self.registration.showNotification(title, options))
})

self.addEventListener('notificationclick', (event) => {
  event.notification.close()
  const targetUrl = (event.notification.data && event.notification.data.url) || '/'
  event.waitUntil(
    self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((clients) => {
      for (const client of clients) {
        if ('focus' in client) {
          if ('navigate' in client) client.navigate(targetUrl).catch(() => undefined)
          return client.focus()
        }
      }
      if (self.clients.openWindow) {
        return self.clients.openWindow(targetUrl)
      }
      return undefined
    }),
  )
})
