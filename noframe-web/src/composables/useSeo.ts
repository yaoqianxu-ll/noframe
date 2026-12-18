import { watchEffect } from 'vue'
import { useSiteStore } from '@/stores/site'

export interface SeoOptions {
  title?: string
  description?: string
  keywords?: string
  image?: string
  type?: 'website' | 'article'
  canonical?: string
  publishedTime?: string
  modifiedTime?: string
  author?: string
  jsonLd?: Record<string, unknown>
}

function setMeta(attr: 'name' | 'property', key: string, content?: string) {
  if (!content) return
  let element = document.head.querySelector<HTMLMetaElement>(`meta[${attr}="${key}"]`)
  if (!element) {
    element = document.createElement('meta')
    element.setAttribute(attr, key)
    document.head.appendChild(element)
  }
  element.setAttribute('content', content)
}

function setLink(rel: string, href?: string) {
  if (!href) return
  let element = document.head.querySelector<HTMLLinkElement>(`link[rel="${rel}"]`)
  if (!element) {
    element = document.createElement('link')
    element.rel = rel
    document.head.appendChild(element)
  }
  element.href = href
}

/** 文章详情页路径：`/journal/{slug}` */
const ARTICLE_PATH = /^\/journal\/([^/?#]+)\/?$/
/** 已百分号编码的路径片段（避免二次编码） */
const ENCODED = /%[0-9a-fA-F]{2}/

/**
 * 分享图优先级：显式封面 > 文章动态 OG 图（后端 Java2D 生成）> 站点默认分享图。
 */
function resolveShareImage(
  options: SeoOptions,
  canonicalPath: string,
  domain: string,
  fallbackImage: string,
): string {
  if (options.image) return options.image
  if (options.type === 'article') {
    const match = ARTICLE_PATH.exec(canonicalPath)
    if (match) {
      const slug = ENCODED.test(match[1]) ? match[1] : encodeURIComponent(match[1])
      return `${domain}/api/v1/og/article/${slug}.png`
    }
  }
  return fallbackImage
}

/**
 * 动态 SEO：标题、Meta、Open Graph、Canonical 与 JSON-LD。
 */
export function useSeo(getOptions: () => SeoOptions) {
  const site = useSiteStore()

  watchEffect(() => {
    const options = getOptions()
    const siteName = site.siteName
    const pageTitle = options.title
    const title = pageTitle
      ? (pageTitle.includes(siteName) ? pageTitle : `${pageTitle} · ${siteName}`)
      : (site.seo.seo_title || siteName)
    const description = options.description || site.seo.seo_description || site.siteDescription
    const keywords = options.keywords || site.seo.seo_keywords || site.siteKeywords
    const domain = (site.basic.site_domain || window.location.origin).replace(/\/$/, '')
    const canonicalPath = options.canonical || window.location.pathname
    const canonical = `${domain}${canonicalPath}`
    const fallbackImage = site.seo.seo_share_image || site.basic.default_share_image || ''
    const image = resolveShareImage(options, canonicalPath, domain, fallbackImage)

    document.title = title
    setMeta('name', 'description', description)
    setMeta('name', 'keywords', keywords)
    setLink('canonical', canonical)

    setMeta('property', 'og:title', title)
    setMeta('property', 'og:description', description)
    setMeta('property', 'og:type', options.type || 'website')
    setMeta('property', 'og:url', canonical)
    setMeta('property', 'og:site_name', siteName)
    if (image) setMeta('property', 'og:image', image)
    if (options.type === 'article') {
      setMeta('property', 'article:published_time', options.publishedTime)
      setMeta('property', 'article:modified_time', options.modifiedTime)
      setMeta('name', 'author', options.author)
    }
    setMeta('name', 'twitter:card', image ? 'summary_large_image' : 'summary')
    setMeta('name', 'twitter:title', title)
    setMeta('name', 'twitter:description', description)
    if (image) setMeta('name', 'twitter:image', image)

    if (site.seo.google_verification) {
      setMeta('name', 'google-site-verification', site.seo.google_verification)
    }
    if (site.seo.baidu_verification) {
      setMeta('name', 'baidu-site-verification', site.seo.baidu_verification)
    }

    const scriptId = 'noframe-json-ld'
    const existing = document.getElementById(scriptId)
    if (options.jsonLd) {
      const script = existing ?? document.createElement('script')
      script.id = scriptId
      ;(script as HTMLScriptElement).type = 'application/ld+json'
      script.textContent = JSON.stringify(options.jsonLd)
      if (!existing) document.head.appendChild(script)
    } else if (existing) {
      existing.remove()
    }
  })
}
