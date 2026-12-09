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
    const image = options.image || site.seo.seo_share_image || site.basic.default_share_image || ''
    const domain = site.basic.site_domain || window.location.origin
    const canonical = options.canonical
      ? `${domain.replace(/\/$/, '')}${options.canonical}`
      : `${domain.replace(/\/$/, '')}${window.location.pathname}`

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
