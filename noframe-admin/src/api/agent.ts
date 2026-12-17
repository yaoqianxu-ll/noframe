import type { PageResult } from './http'
import { request } from './http'

export interface AdminAgentRunVO {
  id: number
  userId: number
  agentType: 'WRITING' | 'ORGANIZING'
  action: string
  targetType?: string | null
  targetIds?: string | null
  goal: string
  model?: string | null
  status: string
  summary?: string | null
  preview?: Record<string, unknown> | null
  result?: Record<string, unknown> | null
  steps?: {
    id: number
    seq: number
    stepType: string
    toolName?: string | null
    arguments?: string | null
    result?: string | null
    status: string
    message?: string | null
    createTime?: string
  }[]
  error?: string | null
  confirmTime?: string | null
  createTime?: string
  updateTime?: string
}

export interface AgentAuditVO {
  id: number
  runId: number
  userId: number
  action: string
  targetType?: string | null
  targetId?: number | null
  success: number
  error?: string | null
  clientIp?: string | null
  createTime?: string
}

export interface AgentAuditDetailVO extends AgentAuditVO {
  beforeJson?: string | null
  afterJson?: string | null
}

export function pageAdminAgentRuns(params: {
  page?: number
  pageSize?: number
  userId?: number
  status?: string
}) {
  return request<PageResult<AdminAgentRunVO>>({ url: '/admin/agents/runs', params })
}

export function getAdminAgentRun(id: number) {
  return request<AdminAgentRunVO>({ url: `/admin/agents/runs/${id}` })
}

export function pageAgentAudits(params: {
  page?: number
  pageSize?: number
  userId?: number
  success?: number | null
}) {
  return request<PageResult<AgentAuditVO>>({ url: '/admin/agents/audits', params })
}

export function getAgentAudit(id: number) {
  return request<AgentAuditDetailVO>({ url: `/admin/agents/audits/${id}` })
}
