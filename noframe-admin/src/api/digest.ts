import { request, type PageResult } from './http'

export interface DigestTopArticleVO {
  id: number
  title: string
  viewCount: number
}

export interface DailyDigestVO {
  id: number
  digestDate: string
  visitCount: number
  uniqueVisitorCount: number
  topArticles: DigestTopArticleVO[]
  pendingArticles: number
  pendingComments: number
  pendingGuestbook: number
  pendingQuestions: number
  pendingWebmentions: number
  errorCount: number
  summary: string
  sentEmail: number
  createTime: string
  updateTime: string
}

export interface DailyDigestDetailVO extends DailyDigestVO {
  contentHtml: string
}

export interface DigestSettingsVO {
  enabled: boolean
  time: string
}

export function pageDigests(params: { page?: number; pageSize?: number }) {
  return request<PageResult<DailyDigestVO>>({ url: '/admin/digests', params })
}

export function getDigest(id: number) {
  return request<DailyDigestDetailVO>({ url: `/admin/digests/${id}` })
}

export function generateDigest(date?: string) {
  return request<DailyDigestDetailVO>({
    url: '/admin/digests/generate',
    method: 'POST',
    params: date ? { date } : undefined,
  })
}

export function getDigestSettings() {
  return request<DigestSettingsVO>({ url: '/admin/digests/settings' })
}

export function updateDigestSettings(data: { enabled: boolean; time: string }) {
  return request<DigestSettingsVO>({ url: '/admin/digests/settings', method: 'PUT', data })
}
