import { request } from './http'

export interface AiAdminStatusVO {
  enabled: boolean
  searchEnabled: boolean
  chatEnabled: boolean
  indexing: boolean
  chunkCount: number
  lastMessage?: string | null
  lastRunAt?: string | null
}

export function getAiAdminStatus() {
  return request<AiAdminStatusVO>({ url: '/admin/ai/status' })
}

export function reindexAi() {
  return request<string>({ url: '/admin/ai/reindex', method: 'POST' })
}
