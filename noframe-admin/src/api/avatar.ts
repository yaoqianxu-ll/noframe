import { request, type PageResult } from './http'

export interface AvatarReviewVO {
  userId: number
  nickname: string
  email: string
  avatar: string
  pendingAvatar: string
  avatarSubmitTime?: string
}

export function pageAvatarReviews(params: { page?: number; pageSize?: number } = {}) {
  return request<PageResult<AvatarReviewVO>>({ url: '/admin/avatar-reviews', params })
}

export function reviewAvatar(userId: number, status: 1 | 2) {
  return request<void>({
    url: `/admin/avatar-reviews/${userId}/review`,
    method: 'PATCH',
    data: { status },
  })
}
