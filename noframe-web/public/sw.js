/* NOFRAME Service Worker：PWA 离线缓存 + Web Push */
const SHELL_CACHE = 'noframe-shell-v2'
const STATIC_CACHE = 'noframe-static-v2'
const PAGE_CACHE = 'noframe-pages-v2'
const SITE_CONFIG_CACHE = 'noframe-site-config-v2'
const CACHE_NAMES = [SHELL_CACHE, STATIC_CACHE, PAGE_CACHE, SITE_CONFIG_CACHE]

const PRECACHE_URLS = [
  '/',
  '/index.html',
  '/site.webmanifest',
  '/icon-192.png',
  '/icon-512.png',
]

// 仅缓存公开、非个性化的站点配置接口；聊天、通知、鉴权与后台接口永不缓存
const SITE_CONFIG_PATHS = [
  /^\/api\/v1\/site\/(config|footer|nav-menus|banners)$/,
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

async function cacheFirst(request) {
  const cache = await caches.open(STATIC_CACHE)
  const cached = await cache.match(request)
  if (cached) {
    return cached
  }
  const response = await fetch(request)
  if (response.ok) {
    cache.put(request, response.clone()).catch(() => undefined)
  }
  return response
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

self.addEventListener('fetch', (event) => {
  const request = event.request
  if (request.method !== 'GET') {
    return
  }
  const url = new URL(request.url)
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
    event.respondWith(cacheFirst(request))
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
