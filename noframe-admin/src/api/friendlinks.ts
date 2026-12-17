import { request, type PageResult } from './http'

export interface AdminFriendLinkVO {
  id: number
  name: string
  url: string
  avatar: string
  description: string
  applicantId: number
  applicantNickname: string
  status: number
  sort: number
  createTime: string
}

export function pageFriendLinks(params: {
  page?: number
  pageSize?: number
  status?: number | null
  keyword?: string
}) {
  return request<PageResult<AdminFriendLinkVO>>({ url: '/admin/friend-links', params })
}

export function updateFriendLinkStatus(id: number, status: number) {
  return request<void>({ url: `/admin/friend-links/${id}/status`, method: 'PATCH', data: { status } })
}

export function updateFriendLink(
  id: number,
  data: {
    name: string
    url: string
    avatar?: string
    description?: string
    sort?: number
    status?: number
  },
) {
  return request<void>({ url: `/admin/friend-links/${id}`, method: 'PUT', data })
}

export function deleteFriendLink(id: number) {
  return request<void>({ url: `/admin/friend-links/${id}`, method: 'DELETE' })
}
