import type { PageResult } from './http'
import { request } from './http'

export type AgentType = 'WRITING' | 'ORGANIZING'
export type AgentAction = 'WRITE_ARTICLE' | 'ORGANIZE_ARTICLE' | 'ORGANIZE_NOTE' | 'MERGE_NOTES'
export type AgentStatus = 'RUNNING' | 'APPLYING' | 'PREVIEW' | 'CONFIRMED' | 'CANCELLED' | 'FAILED'
export type AgentSourceMode = 'FREE' | 'SITE'

export interface AgentDiffLine {
  type: 'equal' | 'add' | 'remove'
  text: string
  oldLine?: number | null
  newLine?: number | null
}

export interface AgentPreviewField {
  label: string
  changed?: boolean
  before?: string
  after?: string
  beforeLength?: number
  afterLength?: number
  added?: number
  removed?: number
  truncated?: boolean
  diff?: AgentDiffLine[]
}

export interface AgentPreview {
  applyType: string
  targetType: 'ARTICLE' | 'NOTE'
  targetId?: number | null
  sourceIds?: number[]
  title?: string
  summary?: string | null
  fields: AgentPreviewField[]
  warnings?: string[]
  mergeSources?: { id: number; title: string; status?: number }[]
}

export interface AgentStepVO {
  id: number
  seq: number
  stepType: 'TOOL' | 'MESSAGE' | 'PREVIEW' | 'APPLY' | 'ERROR'
  toolName?: string | null
  arguments?: string | null
  result?: string | null
  status: 'OK' | 'FAILED'
  message?: string | null
  createTime?: string
}

export interface AgentRunResult {
  targetId?: number
  targetType?: 'ARTICLE' | 'NOTE'
  url?: string
  message?: string
  deletedSourceIds?: number[]
}

export interface AgentRunVO {
  id: number
  userId: number
  agentType: AgentType
  action: AgentAction
  targetType?: 'ARTICLE' | 'NOTE' | null
  targetIds?: string | null
  goal: string
  sourceMode?: AgentSourceMode | null
  model?: string | null
  status: AgentStatus
  summary?: string | null
  preview?: AgentPreview | null
  result?: AgentRunResult | null
  steps?: AgentStepVO[]
  error?: string | null
  confirmTime?: string | null
  createTime?: string
  updateTime?: string
}

export interface AgentArticleOption {
  id: number
  title: string
  status: number
  reviewStatus: number
  updateTime?: string
}

export interface AgentNoteOption {
  id: number
  title: string
  status: number
  updateTime?: string
}

export interface AgentTagOption {
  id: number
  name: string
}

export interface AgentCategoryOption {
  id: number
  name: string
  type: 'ARTICLE' | 'NOTE'
}

export interface AgentOptionsVO {
  aiReady: boolean
  model?: string | null
  noteEnabled: boolean
  articles: AgentArticleOption[]
  notes: AgentNoteOption[]
  tags: AgentTagOption[]
  categories: AgentCategoryOption[]
}

export function getAgentOptions() {
  return request<AgentOptionsVO>({ url: '/studio/agents/options' })
}

export function createAgentRun(data: {
  agentType: AgentType
  action: AgentAction
  articleId?: number | null
  noteId?: number | null
  targetNoteId?: number | null
  sourceNoteIds?: number[]
  goal?: string
  sourceMode?: AgentSourceMode
}) {
  return request<AgentRunVO>({ url: '/studio/agents/runs', method: 'POST', data })
}

export function pageAgentRuns(params: { page?: number; pageSize?: number }) {
  return request<PageResult<AgentRunVO>>({ url: '/studio/agents/runs', params })
}

export function getAgentRun(id: number) {
  return request<AgentRunVO>({ url: `/studio/agents/runs/${id}` })
}

export function confirmAgentRun(id: number) {
  return request<AgentRunVO>({ url: `/studio/agents/runs/${id}/confirm`, method: 'POST' })
}

export function cancelAgentRun(id: number) {
  return request<AgentRunVO>({ url: `/studio/agents/runs/${id}/cancel`, method: 'POST' })
}
