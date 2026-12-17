import { request, type PageResult } from './http'

export interface AdminGuestbookVO {
  id: number
  userId: number
  nickname: string
  email: string
  content: string
  status: number
  replyContent?: string | null
  replyTime?: string | null
  createTime: string
}

export function pageGuestbook(params: {
  page?: number
  pageSize?: number
  status?: number | null
  keyword?: string
}) {
  return request<PageResult<AdminGuestbookVO>>({ url: '/admin/guestbook', params })
}

export function updateGuestbookStatus(id: number, status: number) {
  return request<void>({ url: `/admin/guestbook/${id}/status`, method: 'PATCH', data: { status } })
}

export function replyGuestbook(id: number, content: string) {
  return request<void>({ url: `/admin/guestbook/${id}/reply`, method: 'PUT', data: { content } })
}

export function clearGuestbookReply(id: number) {
  return request<void>({ url: `/admin/guestbook/${id}/reply`, method: 'DELETE' })
}

export function deleteGuestbook(id: number) {
  return request<void>({ url: `/admin/guestbook/${id}`, method: 'DELETE' })
}
