import { request } from './http'

export interface ArticleAssistVO {
  summary: string
  seoDescription: string
  seoKeywords: string
  tags: string[]
}

export function assistArticle(data: { title: string; content: string }) {
  return request<ArticleAssistVO>({ url: '/admin/ai/article-assist', method: 'POST', data })
}
