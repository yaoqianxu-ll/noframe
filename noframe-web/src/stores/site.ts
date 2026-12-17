import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { getFooter, getNavMenus, getSiteConfig, type FooterVO, type NavMenuVO } from '@/api/site'

// 后端未配置或加载失败时的兜底导航
const DEFAULT_NAV_MENUS: NavMenuVO[] = [
  { id: 1, label: '文章', path: '/journal', icon: 'book-open', groupName: 'main', sort: 1, status: 1 },
  { id: 2, label: '作品', path: '/works', icon: 'briefcase', groupName: 'main', sort: 2, status: 1 },
  { id: 3, label: '实验室', path: '/lab', icon: 'flask', groupName: 'main', sort: 3, status: 1 },
  { id: 4, label: '笔记', path: '/notes', icon: 'notebook', groupName: 'main', sort: 4, status: 1 },
  { id: 5, label: '创作中心', path: '/studio', icon: 'sparkles', groupName: 'main', sort: 5, status: 1 },
  { id: 6, label: '关于', path: '/about', icon: 'user', groupName: 'main', sort: 6, status: 1 },
  { id: 7, label: '专栏', path: '/series', icon: 'carbon:catalog', groupName: 'explore', sort: 7, status: 1 },
  { id: 8, label: '相册', path: '/gallery', icon: 'carbon:image', groupName: 'explore', sort: 8, status: 1 },
  { id: 9, label: '留言板', path: '/guestbook', icon: 'carbon:message-queue', groupName: 'explore', sort: 9, status: 1 },
  { id: 10, label: '友链', path: '/links', icon: 'carbon:link', groupName: 'explore', sort: 10, status: 1 },
  { id: 11, label: '归档', path: '/archive', icon: 'carbon:archive', groupName: 'explore', sort: 11, status: 1 },
]

export const useSiteStore = defineStore('site', () => {
  const config = ref<Record<string, Record<string, string>>>({})
  const footer = ref<FooterVO | null>(null)
  const navMenus = ref<NavMenuVO[]>([])
  const navLoaded = ref(false)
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
  const navItems = computed(() => (navLoaded.value ? navMenus.value : DEFAULT_NAV_MENUS))
  const ready = computed(() => loaded.value)

  let loadingPromise: Promise<void> | null = null

  async function ensureLoaded() {
    if (loaded.value) return
    if (loadingPromise) return loadingPromise
    loadingPromise = (async () => {
      loading.value = true
      try {
        const [configData, footerData, navData] = await Promise.all([
          getSiteConfig(),
          getFooter(),
          getNavMenus().catch(() => null),
        ])
        config.value = configData
        footer.value = footerData
        if (navData) {
          navMenus.value = navData
          navLoaded.value = true
        }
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
    navMenus,
    navItems,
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
