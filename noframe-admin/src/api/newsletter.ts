import { request, type PageResult } from './http'

export interface NewsletterSubscriberVO {
  id: number
  userId?: number | null
  email: string
  status: number
  subscribeTime?: string
  unsubscribeTime?: string
  createTime: string
}

export interface NewsletterSendLogVO {
  id: number
  triggerType: string
  subject: string
  articleCount: number
  recipientCount: number
  successCount: number
  failCount: number
  status: string
  message: string
  startTime?: string
  finishTime?: string
  createTime: string
}

export interface NewsletterStatsVO {
  subscriberCount: number
  unsubscribedCount: number
  lastLog?: NewsletterSendLogVO | null
  settings?: {
    enabled: boolean
    weekday: number
    hour: number
    minute: number
    subject: string
    maxArticles: number
  }
}

export function getNewsletterStats() {
  return request<NewsletterStatsVO>({ url: '/admin/newsletter/stats' })
}

export function pageNewsletterSubscribers(params: {
  page?: number
  pageSize?: number
  keyword?: string
  status?: number | null
}) {
  return request<PageResult<NewsletterSubscriberVO>>({ url: '/admin/newsletter/subscribers', params })
}

export function deleteNewsletterSubscriber(id: number) {
  return request<void>({ url: `/admin/newsletter/subscribers/${id}`, method: 'DELETE' })
}

export function pageNewsletterLogs(params: { page?: number; pageSize?: number }) {
  return request<PageResult<NewsletterSendLogVO>>({ url: '/admin/newsletter/logs', params })
}

export function sendNewsletterNow() {
  return request<NewsletterSendLogVO>({ url: '/admin/newsletter/send', method: 'POST' })
}

export function sendNewsletterTest(email: string) {
  return request<void>({ url: '/admin/newsletter/test', method: 'POST', data: { email } })
}

export function generateWebPushKeys() {
  return request<{ publicKey: string; privateKey: string }>({
    url: '/admin/site/configs/web-push/generate-keys',
    method: 'POST',
  })
}
