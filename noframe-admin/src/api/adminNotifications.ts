import { request, type PageResult } from './http'

export interface AdminNotificationVO {
  id: number
  type: string
  title: string
  content: string
  bizType: string
  bizId?: number
  link: string
  readStatus: number
  readTime?: string
  createTime: string
}

export function pageAdminNotifications(params: {
  page?: number
  pageSize?: number
  readStatus?: number | null
}) {
  return request<PageResult<AdminNotificationVO>>({ url: '/admin/notifications', params })
}

export function recentAdminNotifications() {
  return request<AdminNotificationVO[]>({ url: '/admin/notifications/recent' })
}

export function getAdminNotificationUnreadCount() {
  return request<number>({ url: '/admin/notifications/unread-count' })
}

export function markAdminNotificationRead(id: number) {
  return request<void>({ url: `/admin/notifications/${id}/read`, method: 'POST' })
}

export function markAllAdminNotificationsRead() {
  return request<void>({ url: '/admin/notifications/read-all', method: 'POST' })
}
