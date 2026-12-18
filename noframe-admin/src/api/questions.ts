import { request, type PageResult } from './http'

export interface AdminQuestionVO {
  id: number
  userId: number | null
  nickname: string
  email: string | null
  content: string
  status: number
  answerContent?: string | null
  answerTime?: string | null
  createTime: string
}

export function pageQuestions(params: {
  page?: number
  pageSize?: number
  status?: number | null
  keyword?: string
}) {
  return request<PageResult<AdminQuestionVO>>({ url: '/admin/questions', params })
}

export function answerQuestion(id: number, content: string) {
  return request<void>({ url: `/admin/questions/${id}/answer`, method: 'PUT', data: { content } })
}

export function updateQuestionStatus(id: number, status: number) {
  return request<void>({ url: `/admin/questions/${id}/status`, method: 'PATCH', data: { status } })
}

export function deleteQuestion(id: number) {
  return request<void>({ url: `/admin/questions/${id}`, method: 'DELETE' })
}
