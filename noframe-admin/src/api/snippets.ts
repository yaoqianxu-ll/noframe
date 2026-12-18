import { request, type PageResult } from './http'

export interface SnippetVO {
  id: number
  title: string
  description?: string | null
  language: string
  tags?: string | null
  code: string
  isPublic: boolean
  createTime: string
  updateTime: string
}

export interface SnippetPayload {
  title: string
  description?: string | null
  language: string
  tags?: string | null
  code: string
  isPublic: boolean
}

export function pageSnippets(params: {
  page?: number
  pageSize?: number
  language?: string
  keyword?: string
}) {
  return request<PageResult<SnippetVO>>({ url: '/admin/snippets', params })
}

export function createSnippet(data: SnippetPayload) {
  return request<SnippetVO>({ url: '/admin/snippets', method: 'POST', data })
}

export function updateSnippet(id: number, data: SnippetPayload) {
  return request<SnippetVO>({ url: `/admin/snippets/${id}`, method: 'PUT', data })
}

export function deleteSnippet(id: number) {
  return request<void>({ url: `/admin/snippets/${id}`, method: 'DELETE' })
}
