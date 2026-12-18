import { request, type PageResult } from './http'

export interface SnippetVO {
  id: number
  title: string
  description?: string | null
  language: string
  tags?: string | null
  code: string
  isPublic?: boolean
  createTime: string
  updateTime: string
}

export function pageSnippets(params: {
  page?: number
  pageSize?: number
  language?: string
  keyword?: string
}) {
  return request<PageResult<SnippetVO>>({ url: '/snippets', params })
}

export function getSnippetLanguages() {
  return request<string[]>({ url: '/snippets/languages' })
}
