import { request } from '@/api/http'

/**
 * 图片优化：OSS 缩略图 + 响应式 srcset。
 *
 * 后端公开接口 `GET /site/image-config` 返回可用的 OSS 域名与目标宽度，
 * 前台据此为命中 OSS 域名的图片生成 `x-oss-process` 缩略图 srcset，
 * 并统一补上懒加载 / 异步解码属性，让文章页在移动端更快。
 */

export interface ImageConfig {
  enabled: boolean
  hosts: string[]
  widths: number[]
  format: string
}

const DEFAULT_IMAGE_CONFIG: ImageConfig = {
  enabled: false,
  hosts: [],
  widths: [],
  format: 'webp',
}

/** 统一的 sizes 断点：移动端占满视口，桌面端按最大宽度固定。 */
const SIZES_TEMPLATE = '(max-width: 768px) 100vw, %dpx'

function defaultConfig(): ImageConfig {
  return { enabled: false, hosts: [], widths: [], format: 'webp' }
}

/** 将后端返回的宽松结构收敛为可靠的 ImageConfig。 */
function normalizeImageConfig(input: Partial<ImageConfig> | null | undefined): ImageConfig {
  if (!input || typeof input !== 'object') {
    return defaultConfig()
  }
  return {
    enabled: input.enabled === true,
    hosts: Array.isArray(input.hosts)
      ? input.hosts.filter((host): host is string => typeof host === 'string' && host.trim() !== '')
      : [],
    widths: Array.isArray(input.widths)
      ? input.widths.filter((width): width is number => typeof width === 'number' && Number.isFinite(width) && width > 0)
      : [],
    format: typeof input.format === 'string' && input.format.trim() !== '' ? input.format.trim() : DEFAULT_IMAGE_CONFIG.format,
  }
}

let configPromise: Promise<ImageConfig> | null = null

/**
 * 加载图片优化配置（模块级缓存 Promise）。
 * 任何失败都返回「关闭」的默认配置，绝不阻塞页面渲染。
 */
export function loadImageConfig(): Promise<ImageConfig> {
  if (!configPromise) {
    configPromise = request<Partial<ImageConfig>>({ url: '/site/image-config' })
      .then((data) => normalizeImageConfig(data))
      .catch(() => defaultConfig())
  }
  return configPromise
}

/** 将配置里的域名统一成小写主机名（兼容可能带协议 / 端口 / 路径的写法）。 */
function normalizeHost(host: string): string {
  const value = host.trim().toLowerCase()
  if (!value) return ''
  if (value.includes('://')) {
    try {
      return new URL(value).hostname.toLowerCase()
    } catch {
      return ''
    }
  }
  return value.split('/')[0].split(':')[0]
}

function isOssHost(url: string, hosts: string[]): boolean {
  let hostname: string
  try {
    hostname = new URL(url).hostname.toLowerCase()
  } catch {
    return false
  }
  if (!hostname) return false
  return hosts.some((host) => normalizeHost(host) === hostname)
}

/**
 * 为单张图片 URL 生成 OSS 缩略图 srcset。
 * 仅在启用、URL 合法且命中 OSS 域名、且尚未携带 x-oss-process 时生成，否则返回空串。
 */
export function buildOssSrcset(url: string, config: ImageConfig): string {
  if (!config.enabled || !url) return ''
  const trimmed = url.trim()
  if (!trimmed) return ''
  if (trimmed.startsWith('data:') || trimmed.startsWith('blob:')) return ''
  if (trimmed.includes('x-oss-process')) return ''
  if (!config.widths.length) return ''
  if (!isOssHost(trimmed, config.hosts)) return ''

  const format = config.format || DEFAULT_IMAGE_CONFIG.format
  const separator = trimmed.includes('?') ? '&' : '?'
  return config.widths
    .map((width) => `${trimmed}${separator}x-oss-process=image/resize,w_${width}/format,${format}`)
    .join(', ')
}

/** 计算 sizes 属性值；宽度列表为空时返回 null。 */
function buildSizes(widths: number[]): string | null {
  const last = widths[widths.length - 1]
  if (typeof last !== 'number' || !Number.isFinite(last)) return null
  return SIZES_TEMPLATE.replace('%d', String(last))
}

/**
 * 为单张图片补齐响应式 srcset / sizes（幂等，带 data-responsive-applied 标记）。
 * 已有 srcset 时保留不动，避免覆盖作者自定义的多分辨率图。
 */
function applyResponsiveSrcset(img: HTMLImageElement, config: ImageConfig): void {
  if (img.dataset.responsiveApplied !== undefined) return
  const existingSrcset = (img.getAttribute('srcset') || '').trim()
  if (!existingSrcset) {
    const srcset = buildOssSrcset(img.getAttribute('src') || '', config)
    const sizes = buildSizes(config.widths)
    if (srcset && sizes) {
      img.setAttribute('srcset', srcset)
      img.setAttribute('sizes', sizes)
    }
  }
  img.dataset.responsiveApplied = 'true'
}

/**
 * 增强 root 内所有图片：统一懒加载 / 异步解码，并为命中 OSS 的图片补 srcset。
 * data-no-lazy 的图片跳过懒加载属性（例如首屏 LCP 图）。
 */
export async function enhanceResponsiveImages(root: HTMLElement | null | undefined): Promise<void> {
  if (!root) return
  const images = Array.from(root.querySelectorAll<HTMLImageElement>('img'))
  if (!images.length) return
  const config = await loadImageConfig()
  for (const img of images) {
    if (img.dataset.noLazy === undefined) {
      img.setAttribute('loading', 'lazy')
      img.setAttribute('decoding', 'async')
    }
    applyResponsiveSrcset(img, config)
  }
}

/**
 * 便捷函数：为单张图片（如文章封面）应用响应式属性。
 * 封面通常是首屏 LCP，故不强加 loading="lazy"，仅补 srcset / sizes 与异步解码。
 */
export async function applyResponsiveImage(img: HTMLImageElement | null | undefined): Promise<void> {
  if (!img) return
  const config = await loadImageConfig()
  img.setAttribute('decoding', 'async')
  applyResponsiveSrcset(img, config)
}
