import { request, type PageResult } from './http'

export type NotificationType =
  | 'SYSTEM'
  | 'ANNOUNCEMENT'
  | 'ARTICLE_REVIEW'
  | 'ARTICLE_COLLAB'
  | 'CHAT_INVITE'
  | 'ARTICLE_SHARE'
  | 'ARTICLE_LIKE'
  | 'ARTICLE_COMMENT'
  | 'COMMENT_MENTION'
  | 'PROFILE_CARD_SHARE'

export interface NotificationVO {
  id: number
  type: NotificationType
  title: string
  content: string
  bizType: string
  bizId?: number
  link: string
  readStatus: number
  actionStatus: number
  createTime: string
  readTime?: string
}

export function pageNotifications(params: { page?: number; pageSize?: number; readStatus?: number | null }) {
  return request<PageResult<NotificationVO>>({ url: '/notifications', params })
}

export function recentNotifications() {
  return request<NotificationVO[]>({ url: '/notifications/recent' })
}

export function getUnreadNotificationCount() {
  return request<number>({ url: '/notifications/unread-count' })
}

export function markNotificationRead(id: number) {
  return request<void>({ url: `/notifications/${id}/read`, method: 'POST' })
}

export function markAllNotificationsRead() {
  return request<void>({ url: '/notifications/read-all', method: 'POST' })
}
