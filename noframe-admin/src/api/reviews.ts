import { request, type PageResult } from './http'
import type { ArticleVO } from './content'

export function pageReviewArticles(params: {
  page?: number
  pageSize?: number
  reviewStatus?: number
  keyword?: string
}) {
  return request<PageResult<ArticleVO>>({ url: '/admin/articles/reviews', params })
}

export function reviewArticle(id: number, data: { pass: boolean; remark?: string }) {
  return request<void>({ url: `/admin/articles/${id}/review`, method: 'POST', data })
}

export interface NoticeVO {
  id: number
  title: string
  content: string
  type: 'NOTICE' | 'ANNOUNCEMENT' | 'ACTIVITY'
  status: number
  publisherId?: number
  publisherName?: string
  publishTime?: string
  createTime: string
  updateTime: string
}

export interface NoticePayload {
  title: string
  content?: string
  type?: string
  status?: number
}

export function pageNotices(params: { page?: number; pageSize?: number; status?: number | null; keyword?: string }) {
  return request<PageResult<NoticeVO>>({ url: '/admin/notices', params })
}

export function getNotice(id: number) {
  return request<NoticeVO>({ url: `/admin/notices/${id}` })
}

export function createNotice(data: NoticePayload) {
  return request<NoticeVO>({ url: '/admin/notices', method: 'POST', data })
}

export function updateNotice(id: number, data: NoticePayload) {
  return request<NoticeVO>({ url: `/admin/notices/${id}`, method: 'PUT', data })
}

export function deleteNotice(id: number) {
  return request<void>({ url: `/admin/notices/${id}`, method: 'DELETE' })
}

export function publishNotice(id: number) {
  return request<void>({ url: `/admin/notices/${id}/publish`, method: 'POST' })
}

export function withdrawNotice(id: number) {
  return request<void>({ url: `/admin/notices/${id}/withdraw`, method: 'POST' })
}
