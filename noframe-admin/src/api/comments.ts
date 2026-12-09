import { request, type PageResult } from './http'

export interface AdminCommentVO {
  id: number
  articleId: number
  articleTitle: string
  userId: number
  nickname: string
  email: string
  content: string
  parentId: number
  rootId: number
  status: number
  createTime: string
}

export function pageComments(params: {
  page?: number
  pageSize?: number
  status?: number | null
  articleId?: number | null
  keyword?: string
}) {
  return request<PageResult<AdminCommentVO>>({ url: '/admin/comments', params })
}

export function updateCommentStatus(id: number, status: number) {
  return request<void>({ url: `/admin/comments/${id}/status`, method: 'PATCH', data: { status } })
}

export function deleteComment(id: number) {
  return request<void>({ url: `/admin/comments/${id}`, method: 'DELETE' })
}
