import { request } from './http'

export interface FriendLinkVO {
  id: number
  name: string
  url: string
  avatar: string
  description: string
  sort: number
}

export interface FriendLinkApplyPayload {
  name: string
  url: string
  avatar?: string
  description?: string
}

export function getFriendLinks() {
  return request<FriendLinkVO[]>({ url: '/friend-links' })
}

export function applyFriendLink(data: FriendLinkApplyPayload) {
  return request<void>({ url: '/friend-links/apply', method: 'POST', data })
}
