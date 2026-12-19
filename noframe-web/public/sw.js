/* NOFRAME Service Worker：PWA 离线缓存 + Web Push + 分享目标 */
const SHELL_CACHE = 'noframe-shell-v3'
const STATIC_CACHE = 'noframe-static-v3'
const PAGE_CACHE = 'noframe-pages-v3'
const SITE_CONFIG_CACHE = 'noframe-site-config-v3'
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
