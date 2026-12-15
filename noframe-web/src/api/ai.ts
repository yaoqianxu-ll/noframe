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
  onSources?: (sources: AiAskSource[]) => void
  onToken: (token: string) => void
  onDone?: () => void
}

export function getAiStatus() {
  return request<AiStatusVO>({ url: '/ai/status' })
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
): Promise<void> {
  const token = localStorage.getItem('noframe_token')
  const headers: Record<string, string> = { 'Content-Type': 'application/json' }
  if (token) {
    headers.Authorization = `Bearer ${token}`
  }
  const response = await fetch('/api/v1/ai/ask', {
    method: 'POST',
    headers,
    body: JSON.stringify({ question, history }),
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
    } else if (event === 'sources') {
      handlers.onSources?.(data as AiAskSource[])
    } else if (event === 'error') {
      streamError = (data as { message?: string }).message || 'AI 回答失败'
    } else if (event === 'done') {
      handlers.onDone?.()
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
