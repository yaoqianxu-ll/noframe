import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { getFooter, getSiteConfig, type FooterVO } from '@/api/site'

export const useSiteStore = defineStore('site', () => {
  const config = ref<Record<string, Record<string, string>>>({})
  const footer = ref<FooterVO | null>(null)
  const loading = ref(false)
  const loaded = ref(false)

  const basic = computed(() => config.value.basic ?? {})
  const seo = computed(() => config.value.seo ?? {})
  const other = computed(() => config.value.other ?? {})
  const siteName = computed(() => basic.value.site_name || 'NOFRAME')
  const siteSubtitle = computed(() => basic.value.site_subtitle || '')
  const siteDescription = computed(() => basic.value.site_description || '')
  const siteLogo = computed(() => basic.value.site_logo || '')
  const siteFavicon = computed(() => basic.value.site_favicon || '')
  const siteKeywords = computed(() => basic.value.site_keywords || '')
  const contactEmail = computed(() => basic.value.contact_email || '')
  const announcement = computed(() => other.value.site_announcement || '')
  const maintenanceMode = computed(() => other.value.maintenance_mode === 'true')
  const maintenanceTip = computed(() => other.value.maintenance_tip || '')
  const socialLinks = computed(() => footer.value?.socialLinks ?? [])
  const ready = computed(() => loaded.value)

  let loadingPromise: Promise<void> | null = null

  async function ensureLoaded() {
    if (loaded.value) return
    if (loadingPromise) return loadingPromise
    loadingPromise = (async () => {
      loading.value = true
      try {
        const [configData, footerData] = await Promise.all([getSiteConfig(), getFooter()])
        config.value = configData
        footer.value = footerData
        loaded.value = true
        applyFavicon()
      } catch {
        // 站点配置加载失败时保持基础占位
      } finally {
        loading.value = false
        loadingPromise = null
      }
    })()
    return loadingPromise
  }

  function applyFavicon() {
    if (!siteFavicon.value) return
    let link = document.querySelector<HTMLLinkElement>('link[rel="icon"]')
    if (!link) {
      link = document.createElement('link')
      link.rel = 'icon'
      document.head.appendChild(link)
    }
    link.href = siteFavicon.value
  }

  return {
    config,
    footer,
    loading,
    loaded,
    ready,
    basic,
    seo,
    other,
    siteName,
    siteSubtitle,
    siteDescription,
    siteLogo,
    siteFavicon,
    siteKeywords,
    contactEmail,
    announcement,
    maintenanceMode,
    maintenanceTip,
    socialLinks,
    ensureLoaded,
  }
})
