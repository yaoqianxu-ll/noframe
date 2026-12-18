import { request } from './http'

export interface ReadingVO {
  title: string
  path: string
  count: number
}

export interface PresenceSummaryVO {
  online: number
  reading: ReadingVO[]
}

export interface PresenceHeartbeatPayload {
  visitorId: string
  path: string
  title: string
}

export function heartbeatPresence(payload: PresenceHeartbeatPayload) {
  return request<void>({ url: '/presence/heartbeat', method: 'POST', data: payload })
}

export function getPresenceSummary() {
  return request<PresenceSummaryVO>({ url: '/presence/summary' })
}
