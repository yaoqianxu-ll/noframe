import { request, type PageResult } from './http'

export interface SiteConfigVO {
  id: number
  configGroup: string
  configKey: string
  configValue: string
  configType: 'text' | 'textarea' | 'image' | 'boolean' | 'number' | 'json' | 'password'
  description: string
  sort: number
}

export interface FooterVO {
  siteName: string
  copyrightOwner: string
  copyrightYear: string
  copyrightStatement: string
  poweredBy: string
  showCopyright: boolean
  icpNumber: string
  icpLink: string
  showIcp: boolean
  policeNumber: string
  policeLink: string
  showPolice: boolean
  socialLinks: { name: string; url: string }[]
  footerExtra: string
}

export type NavGroup = 'main' | 'explore'

export interface NavMenuVO {
  id: number
  label: string
  path: string
  icon: string
  groupName?: NavGroup
  sort: number
  status: number
}

export interface NavMenuPayload {
  label: string
  path: string
  icon?: string
  groupName?: NavGroup
  sort?: number
  status?: number
}

export function listNavMenus() {
  return request<NavMenuVO[]>({ url: '/admin/nav-menus' })
}

export function createNavMenu(data: NavMenuPayload) {
  return request<NavMenuVO>({ url: '/admin/nav-menus', method: 'POST', data })
}

export function updateNavMenu(id: number, data: NavMenuPayload) {
  return request<NavMenuVO>({ url: `/admin/nav-menus/${id}`, method: 'PUT', data })
}

export function deleteNavMenu(id: number) {
  return request<void>({ url: `/admin/nav-menus/${id}`, method: 'DELETE' })
}

export function updateNavMenuStatus(id: number, status: number) {
  return request<void>({ url: `/admin/nav-menus/${id}/status`, method: 'PATCH', data: { status } })
}

export function sortNavMenus(ids: number[]) {
  return request<void>({ url: '/admin/nav-menus/sort', method: 'PUT', data: { ids } })
}

export interface BannerVO {
  id: number
  title: string
  subtitle: string
  imageUrl: string
  mobileImageUrl: string
  linkUrl: string
  linkTarget: '_self' | '_blank'
  position: string
  startTime?: string | null
  endTime?: string | null
  sort: number
  status: number
  clickCount: number
  createTime: string
}

export function getSiteConfigs() {
  return request<SiteConfigVO[]>({ url: '/admin/site/configs' })
}

export function updateSiteConfigs(configs: { configKey: string; configValue: string }[]) {
  return request<void>({ url: '/admin/site/configs', method: 'PUT', data: { configs } })
}

export function getPublicSiteConfig() {
  return request<Record<string, Record<string, string>>>({ url: '/site/config' })
}

export function sendTestMail(email: string) {
  return request<void>({ url: '/admin/mail/test', method: 'POST', data: { email } })
}

export function sendTestAlert() {
  return request<void>({ url: '/admin/site/configs/alert/test', method: 'POST', timeout: 30000 })
}

export function getFooter() {
  return request<FooterVO>({ url: '/site/footer' })
}

export function pageBanners(params: {
  page?: number
  pageSize?: number
  position?: string
  status?: number | null
}) {
  return request<PageResult<BannerVO>>({ url: '/admin/banners', params })
}

export interface BannerPayload {
  title: string
  subtitle?: string
  imageUrl?: string
  mobileImageUrl?: string
  linkUrl?: string
  linkTarget?: string
  position: string
  startTime?: string | null
  endTime?: string | null
  sort?: number
  status?: number
}

export function createBanner(data: BannerPayload) {
  return request<BannerVO>({ url: '/admin/banners', method: 'POST', data })
}

export function updateBanner(id: number, data: BannerPayload) {
  return request<BannerVO>({ url: `/admin/banners/${id}`, method: 'PUT', data })
}

export function deleteBanner(id: number) {
  return request<void>({ url: `/admin/banners/${id}`, method: 'DELETE' })
}

export function updateBannerStatus(id: number, status: number) {
  return request<void>({ url: `/admin/banners/${id}/status`, method: 'PATCH', data: { status } })
}

export function sortBanners(ids: number[]) {
  return request<void>({ url: '/admin/banners/sort', method: 'PUT', data: { ids } })
}
