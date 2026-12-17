import { request } from './http'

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

export interface BannerVO {
  id: number
  title: string
  subtitle: string
  imageUrl: string
  mobileImageUrl: string
  linkUrl: string
  linkTarget: '_self' | '_blank'
  position: string
  sort: number
  status: number
  clickCount: number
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

export function getSiteConfig() {
  return request<Record<string, Record<string, string>>>({ url: '/site/config' })
}

export function getFooter() {
  return request<FooterVO>({ url: '/site/footer' })
}

export function getNavMenus() {
  return request<NavMenuVO[]>({ url: '/site/nav-menus' })
}

export function getBanners(position = 'home') {
  return request<BannerVO[]>({ url: '/site/banners', params: { position } })
}

export function trackBannerClick(id: number) {
  return request<void>({ url: `/site/banners/${id}/click`, method: 'POST' })
}

export function recordVisit(data: { path: string; pageType: string; articleId?: number }) {
  return request<void>({ url: '/site/visit', method: 'POST', data })
}
