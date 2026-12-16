import type { AiSkill, AiSkillShortcut } from '@/shared/types/ai'
import { request } from './http'

export interface AiStatusVO {
  enabled: boolean
  searchEnabled: boolean
  chatEnabled: boolean
  indexing: boolean
  chunkCount: number
  chatModel?: string | null
  lastMessage?: string | null
  lastRunAt?: string | null
}

export interface AiSearchResultVO {
  chunkId: string
  type: 'ARTICLE' | 'NOTE' | 'PROJECT'
  id: number
  title: string
  slug: string
  heading: string
  snippet: string
  url: string
  viewCount: number
}

export interface AiAskSource {
  index: number
  title: string
  type: string
  url: string
  heading: string
  snippet: string
}

export interface AiHistoryMessage {
  role: 'user' | 'assistant'
  content: string
}

export interface AiStreamHandlers {
  onMeta?: (meta: {
    conversationId?: number | null
    title?: string | null
    memoryEnabled?: boolean
    selectedSkill?: string | null
    selectedSkillScope?: string | null
    model?: string | null
    thinking?: boolean | null
  }) => void
  onSources?: (sources: AiAskSource[]) => void
  onQueue?: (queue: { position?: number; active?: number; limit?: number }) => void
  onQueueReady?: (queue: { active?: number; limit?: number }) => void
  onEvent?: (event: string, data: unknown) => void
  onToken: (token: string) => void
  onDone?: () => void
}

export interface AiPersonaVO {
  name: string
  title: string
  portrait: string
  description: string
  status: string
}

export interface AiWorkspaceConversation {
  id: number
  title: string
  summary: string
  messageCount: number
  lastMessageAt?: string | null
  updateTime?: string | null
}

export interface AiWorkspaceMessage {
  id: number
  role: 'USER' | 'ASSISTANT'
  content: string
  sources: AiAskSource[]
  model?: string
  createTime?: string
}

export type AiMemoryCategory = 'PREFERENCE' | 'AGREEMENT' | 'FACT'

export interface AiMemoryVO {
  id: number
  category: AiMemoryCategory
  content: string
  sourceConversationId?: number | null
  enabled: boolean
  lastUsedAt?: string | null
  createTime?: string
  updateTime?: string
}

export interface AiWorkspaceVO {
  persona: AiPersonaVO
  suggestions: { id: string; label: string; prompt: string }[]
  conversations: AiWorkspaceConversation[]
  activeConversationId?: number | null
  messages: AiWorkspaceMessage[]
  memories: AiMemoryVO[]
  skills?: AiSkill[]
  skillShortcuts?: AiSkillShortcut[]
  model?: string | null
  models?: {
    chat?: string | null
    reasoning?: string | null
    multimodal?: string | null
    vision?: string | null
  }
  memoryEnabled: boolean
}

export interface AiConversationDetailVO {
  conversation: AiWorkspaceConversation
  messages: AiWorkspaceMessage[]
}

export interface AiDistillResultVO {
  type: 'note' | 'article'
  id: number
  title: string
  url?: string | null
  message: string
}

export function getAiStatus() {
  return request<AiStatusVO>({ url: '/ai/status' })
}

export function getAiWorkspace(conversationId?: string | number) {
  const numericId = typeof conversationId === 'number' ? conversationId : Number(conversationId)
  return request<AiWorkspaceVO>({
    url: '/ai/workspace',
    params: Number.isFinite(numericId) && numericId > 0 ? { conversationId: numericId } : undefined,
  })
}

export function listAiConversations() {
  return request<AiWorkspaceConversation[]>({ url: '/ai/conversations' })
}

export function getAiConversation(id: number) {
  return request<AiConversationDetailVO>({ url: `/ai/conversations/${id}` })
}

export function renameAiConversation(id: number, title: string) {
  return request<AiWorkspaceConversation>({
    url: `/ai/conversations/${id}`,
    method: 'PATCH',
    data: { title },
  })
}

export function deleteAiConversation(id: number) {
  return request<void>({ url: `/ai/conversations/${id}`, method: 'DELETE' })
}

export function distillAiConversation(
  id: number,
  data: { type: 'note' | 'article'; title?: string; categoryId?: number },
) {
  return request<AiDistillResultVO>({
    url: `/ai/conversations/${id}/distill`,
    method: 'POST',
    data,
  })
}

export function getAiMemories() {
  return request<AiMemoryVO[]>({ url: '/ai/memories' })
}

export function createAiMemory(data: { content: string; category?: AiMemoryCategory }) {
  return request<AiMemoryVO>({ url: '/ai/memories', method: 'POST', data })
}

export function updateAiMemory(
  id: number,
  data: { content: string; category?: AiMemoryCategory; enabled?: boolean },
) {
  return request<AiMemoryVO>({ url: `/ai/memories/${id}`, method: 'PUT', data })
}

export function deleteAiMemory(id: number) {
  return request<void>({ url: `/ai/memories/${id}`, method: 'DELETE' })
}

export function searchAi(query: string, type?: string, limit = 8) {
  return request<AiSearchResultVO[]>({
    url: '/ai/search',
    params: { query, type: type === 'ALL' ? undefined : type, limit },
  })
}

/**
 * 调用站内 RAG 问答接口并解析 SSE。
 * 服务端事件：sources / token / error / done。
 */
export async function streamAsk(
  question: string,
  history: AiHistoryMessage[],
  handlers: AiStreamHandlers,
  signal?: AbortSignal,
  conversationId?: number,
  metadata?: Record<string, unknown>,
  thinking?: boolean,
): Promise<void> {
  const token = localStorage.getItem('noframe_token')
  const headers: Record<string, string> = { 'Content-Type': 'application/json' }
  if (token) {
    headers.Authorization = `Bearer ${token}`
  }
  const response = await fetch('/api/v1/ai/ask', {
    method: 'POST',
    headers,
    body: JSON.stringify({
      question,
      history,
      conversationId,
      ...(metadata && Object.keys(metadata).length ? { metadata } : {}),
      ...(typeof thinking === 'boolean' ? { thinking } : {}),
    }),
    signal,
  })
  if (!response.ok) {
    let message = 'AI 请求失败'
    try {
      const data = await response.json()
      message = data?.message || message
    } catch {
      // 忽略非 JSON 错误体
    }
    throw new Error(message)
  }
  if (!response.body) {
    throw new Error('当前浏览器不支持流式响应')
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  let eventName = 'message'
  let dataLines: string[] = []
  let streamError = ''

  const dispatch = () => {
    if (!dataLines.length) {
      return
    }
    const raw = dataLines.join('\n')
    const event = eventName
    eventName = 'message'
    dataLines = []
    let data: unknown
    try {
      data = JSON.parse(raw)
    } catch {
      return
    }
    if (event === 'token') {
      const content = (data as { content?: string }).content || ''
      if (content) {
        handlers.onToken(content)
      }
    } else if (event === 'meta') {
      handlers.onMeta?.(data as {
        conversationId?: number | null
        title?: string | null
        memoryEnabled?: boolean
        selectedSkill?: string | null
        selectedSkillScope?: string | null
      })
    } else if (event === 'sources') {
      handlers.onSources?.(data as AiAskSource[])
    } else if (event === 'queue') {
      handlers.onQueue?.(data as { position?: number; active?: number; limit?: number })
    } else if (event === 'queue.ready') {
      handlers.onQueueReady?.(data as { active?: number; limit?: number })
    } else if (event === 'error') {
      streamError = (data as { message?: string }).message || 'AI 回答失败'
    } else if (event === 'done') {
      handlers.onDone?.()
    } else {
      handlers.onEvent?.(event, data)
    }
  }

  const consumeLine = (line: string) => {
    if (line === '') {
      dispatch()
      return
    }
    if (line.startsWith('event:')) {
      eventName = line.slice(6).trim() || 'message'
    } else if (line.startsWith('data:')) {
      dataLines.push(line.slice(5).trimStart())
    }
  }

  try {
    while (true) {
      const { done, value } = await reader.read()
      if (done) {
        break
      }
      buffer += decoder.decode(value, { stream: true })
      let index = buffer.indexOf('\n')
      while (index >= 0) {
        const line = buffer.slice(0, index).replace(/\r$/, '')
        buffer = buffer.slice(index + 1)
        consumeLine(line)
        index = buffer.indexOf('\n')
      }
    }
    if (buffer.trim()) {
      consumeLine(buffer.replace(/\r$/, ''))
      dispatch()
    }
  } finally {
    reader.releaseLock()
  }

  if (streamError) {
    throw new Error(streamError)
  }
}
