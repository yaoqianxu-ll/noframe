import { request } from './http'

export type WebhookType = 'FEISHU' | 'DINGTALK'

export interface UserWebhookVO {
  id: number
  type: WebhookType
  url: string
  secretSet: boolean
  enabled: boolean
  lastPushTime?: string
  lastPushStatus?: number
}

export interface WebhookSavePayload {
  type: WebhookType
  url: string
  secret?: string
  enabled: boolean
}

export function getMyWebhook() {
  return request<UserWebhookVO | null>({ url: '/webhooks/me' })
}

export function saveMyWebhook(data: WebhookSavePayload) {
  return request<UserWebhookVO>({ url: '/webhooks/me', method: 'PUT', data })
}

export function deleteMyWebhook() {
  return request<void>({ url: '/webhooks/me', method: 'DELETE' })
}

export function testMyWebhook() {
  return request<void>({ url: '/webhooks/me/test', method: 'POST' })
}
