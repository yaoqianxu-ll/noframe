/**
 * 百度地图 JS API 懒加载。
 * AK 由管理后台「站点配置 → 地图配置」维护，随公开站点配置下发。
 */
let pending: Promise<void> | null = null
let loadedAk = ''

declare global {
  interface Window {
    BMapGL?: any
    [key: string]: any
  }
}

export function loadBaiduMap(ak: string): Promise<void> {
  if (typeof window === 'undefined' || typeof document === 'undefined') {
    return Promise.reject(new Error('当前环境不支持百度地图'))
  }
  const key = (ak || '').trim()
  if (!key) {
    return Promise.reject(new Error('管理员尚未配置百度地图 AK'))
  }
  if (window.BMapGL && loadedAk === key) {
    return Promise.resolve()
  }
  if (pending && loadedAk === key) {
    return pending
  }

  loadedAk = key
  pending = new Promise<void>((resolve, reject) => {
    const callbackName = `__noframeBaiduMapReady_${Date.now()}`
    const script = document.createElement('script')
    let settled = false
    let pollId: number | undefined
    const timer = window.setTimeout(() => {
      fail(new Error('百度地图加载超时，请检查 AK 与网络'))
    }, 15000)

    const cleanup = () => {
      window.clearTimeout(timer)
      if (pollId) window.clearInterval(pollId)
      delete window[callbackName]
      script.onerror = null
    }
    const succeed = () => {
      if (settled) return
      settled = true
      cleanup()
      resolve()
    }
    const fail = (error: Error) => {
      if (settled) return
      settled = true
      cleanup()
      script.remove()
      reject(error)
    }

    window[callbackName] = succeed
    // 部分版本不会回调 callback 参数，轮询 BMapGL 作为兜底
    pollId = window.setInterval(() => {
      if (window.BMapGL) succeed()
    }, 100)
    script.async = true
    script.src = `https://api.map.baidu.com/api?v=1.0&type=webgl&ak=${encodeURIComponent(key)}&callback=${callbackName}`
    script.onerror = () => fail(new Error('百度地图脚本加载失败'))
    document.head.appendChild(script)
  }).catch((error) => {
    pending = null
    loadedAk = ''
    throw error
  })
  return pending
}

/** 百度地图地址字段可能是字符串或 AddressComponent 对象，这里统一拼成可读地址。 */
export function composeBaiduAddress(source: any): string {
  if (!source) return ''
  if (typeof source === 'string') return source
  const parts = [
    source.province,
    source.city,
    source.district,
    source.street,
    source.streetNumber || source.street_number,
  ].filter((part: any) => part && String(part) !== 'undefined')
  return parts.join('')
}

/** 选取距离最近的百度地图 POI。 */
export function pickNearestBaiduPoi(pois: any): any | null {
  if (!Array.isArray(pois) || pois.length === 0) return null
  return [...pois].sort((a: any, b: any) => {
    const distanceA = Number(a?.distance)
    const distanceB = Number(b?.distance)
    return (Number.isFinite(distanceA) ? distanceA : Number.MAX_SAFE_INTEGER)
      - (Number.isFinite(distanceB) ? distanceB : Number.MAX_SAFE_INTEGER)
  })[0] || null
}

/**
 * 组合尽可能详细的地址：行政区划 + 街道门牌，并补充最近的学校 / 小区等 POI。
 * 百度 getLocation 的 result.address 有时只到区县，因此优先使用 addressComponents。
 */
export function composeDetailedBaiduAddress(components: any, fallbackAddress = '', poi: any = null): string {
  const composed = composeBaiduAddress(components)
  const candidates = [composed, fallbackAddress, poi?.address]
    .filter((value): value is string => typeof value === 'string' && value.trim().length > 0)
    .map((value) => value.trim())
  const base = candidates.sort((a, b) => b.length - a.length)[0] || ''
  const title = typeof poi?.title === 'string' ? poi.title.trim() : ''
  if (!title) return base
  const coreTitle = title.replace(/[（(].*?[）)]/g, '').trim()
  if (!base || base.includes(title) || (coreTitle && base.includes(coreTitle))) {
    return base || title
  }
  return `${base} · ${title}`
}

/** 生成在百度地图 App / 网页中查看位置的链接，无需 AK。 */
export function baiduMapLink(lat: number, lng: number, name = '', address = ''): string {
  const params = new URLSearchParams({
    location: `${lat},${lng}`,
    title: name || '位置',
    content: address || name || '',
    output: 'html',
    src: 'webapp.noframe',
  })
  return `https://api.map.baidu.com/marker?${params.toString()}`
}
