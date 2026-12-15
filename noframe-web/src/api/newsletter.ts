import { request } from './http'

export interface NewsletterStatusVO {
  enabled: boolean
  subscribed: boolean
  email?: string
}

export interface PushPublicConfigVO {
  enabled: boolean
  publicKey: string
}

export function getNewsletterStatus() {
  return request<NewsletterStatusVO>({ url: '/newsletter/status' })
}

export function subscribeNewsletter(email?: string) {
  return request<NewsletterStatusVO>({
    url: '/newsletter/subscribe',
    method: 'POST',
    data: { email: email || '' },
  })
}

export function unsubscribeNewsletter(data: { token?: string; email?: string }) {
  return request<void>({ url: '/newsletter/unsubscribe', method: 'POST', data })
}

export function getPushConfig() {
  return request<PushPublicConfigVO>({ url: '/push/config' })
}

export function subscribePush(data: {
  endpoint: string
  keys: { p256dh: string; auth: string }
}) {
  return request<void>({ url: '/push/subscribe', method: 'POST', data })
}

export function unsubscribePush(endpoint: string) {
  return request<void>({ url: '/push/unsubscribe', method: 'POST', data: { endpoint } })
}
