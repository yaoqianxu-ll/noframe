import { request } from './http'

export interface AnnotationVO {
  id: number
  articleId: number
  /** 选中的原文片段 */
  quote: string
  /** 选区起点（正文 textContent 字符偏移，含） */
  startOffset: number
  /** 选区终点（正文 textContent 字符偏移，不含） */
  endOffset: number
  /** 批注内容，为空表示纯划线 */
  note?: string | null
  createTime: string
  updateTime: string
}

export interface AnnotationPayload {
  quote: string
  startOffset: number
  endOffset: number
  note?: string | null
}

/** 划词工具条「划线批注」抛给批注组件的选区信息 */
export interface AnnotationSelection {
  quote: string
  startOffset: number
  endOffset: number
  /** 选区在视口中的位置，用于定位批注输入浮层 */
  rect: { top: number; bottom: number; left: number; right: number }
}

export function listArticleAnnotations(articleId: number) {
  return request<AnnotationVO[]>({ url: `/articles/${articleId}/annotations` })
}

export function createAnnotation(articleId: number, data: AnnotationPayload) {
  return request<AnnotationVO>({ url: `/articles/${articleId}/annotations`, method: 'POST', data })
}

export function updateAnnotation(id: number, note: string) {
  return request<AnnotationVO>({ url: `/annotations/${id}`, method: 'PUT', data: { note } })
}

export function deleteAnnotation(id: number) {
  return request<void>({ url: `/annotations/${id}`, method: 'DELETE' })
}
