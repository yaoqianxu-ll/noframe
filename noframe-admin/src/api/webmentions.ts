import { request, type PageResult } from './http'

export interface AdminWebmentionVO {
  id: number
  articleId: number
  articleTitle?: string | null
  sourceUrl: string
  targetUrl: string
  status: number
  mentionType: string
  authorName?: string | null
  authorUrl?: string | null
  contentExcerpt?: string | null
  verifiedAt?: string | null
  createTime: string
}

export function pageWebmentions(params: {
  page?: number
  pageSize?: number
  status?: number | null
  keyword?: string
}) {
  return request<PageResult<AdminWebmentionVO>>({ url: '/admin/webmentions', params })
}

export function updateWebmentionStatus(id: number, status: number) {
  return request<void>({ url: `/admin/webmentions/${id}/status`, method: 'PATCH', data: { status } })
}

export function deleteWebmention(id: number) {
  return request<void>({ url: `/admin/webmentions/${id}`, method: 'DELETE' })
}
