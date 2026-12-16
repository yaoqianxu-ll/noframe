import { getAiStatus, getAiWorkspace, streamAsk, type AiAskSource, type AiWorkspaceVO } from '@/api/ai';
import type {
  AiCitation,
  AiConversationSummary,
  AiInteractionRequest,
  AiInteractionResponse,
  AiMessage,
  AiProcessStep,
  AiRecommendation,
} from '@/shared/types/ai';
import {
  buildLocalAiPayload,
  getOrCreateLocalConversation,
  saveLocalConversation,
  titleFromMessage,
} from '@/modules/ai/utils/local-conversations';

export { normalizeAiInteraction } from '@/shared/utils/ai-interaction';

export type AiStreamTransport = 'auto' | 'sse' | 'websocket';

export interface AiStreamRequest {
  content: string;
  imageUrls?: string[];
  conversationId?: string;
  taskId?: string;
  agentCode?: string;
  code?: string;
  model?: string;
  thinking?: boolean;
  interactionResponse?: AiInteractionResponse;
  metadata?: Record<string, unknown>;
  transport?: AiStreamTransport;
  signal?: AbortSignal;
  onEvent?: (event: AiStreamEvent) => void;
  onConversation?: (conversationId: string) => void;
  resumeAfterSequence?: number;
}

export interface AiStreamEvent {
  type: string;
  seq?: number;
  id?: string;
  taskId?: string;
  logId?: string;
  messageId?: string | number;
  data?: unknown;
  delta?: string;
  content?: string;
  text?: string;
  message?: string;
  step?: Partial<AiProcessStep> & Record<string, unknown>;
  citation?: Partial<AiCitation> & Record<string, unknown>;
  citations?: Array<Partial<AiCitation> & Record<string, unknown>>;
  recommendation?: Partial<AiRecommendation> & Record<string, unknown>;
  recommendations?: Array<Partial<AiRecommendation> & Record<string, unknown>>;
  interaction?: Partial<AiInteractionRequest> & Record<string, unknown>;
  interactions?: Array<Partial<AiInteractionRequest> & Record<string, unknown>>;
  response?: Partial<AiInteractionResponse> & Record<string, unknown>;
  block?: Record<string, unknown>;
  blocks?: unknown[];
  [key: string]: unknown;
}

export interface AiStreamResult {
  taskId?: string;
  logId?: string;
  conversationId?: string;
  message?: Partial<AiMessage>;
  transport: Exclude<AiStreamTransport, 'auto'> | 'json';
  terminal?: 'complete' | 'error' | 'cancelled' | 'waiting';
  error?: string;
}

export class AiStreamUnavailableError extends Error {
  status: number;

  constructor(message: string, status = 0) {
    super(message);
    this.name = 'AiStreamUnavailableError';
    this.status = status;
  }
}

const isRecord = (value: unknown): value is Record<string, unknown> => (
  Boolean(value) && typeof value === 'object' && !Array.isArray(value)
);

export const isAiMockFallbackEnabled = () => false;

export const isAiInteractionDemoEnabled = (_content: string) => false;

export const normalizeAiStreamEvent = (raw: unknown, eventName?: string): AiStreamEvent => {
  const record = isRecord(raw) ? raw : {};
  const rawType = typeof record.type === 'string'
    ? record.type
    : eventName || 'message';
  return {
    ...record,
    type: rawType.trim().toLowerCase().replace(/[_-]+/g, '.'),
  } as AiStreamEvent;
};

interface ApiEnvelope<T> {
  code: number;
  data: T;
  message: string;
  timestamp?: number;
}

const hasServerSession = () => {
  if (typeof window === 'undefined') return false;
  try {
    return Boolean(window.localStorage.getItem('noframe_token'));
  } catch {
    return false;
  }
};

const formatServerTime = (value?: string | null) => {
  if (!value) return '';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  const now = new Date();
  const sameDay = date.getFullYear() === now.getFullYear()
    && date.getMonth() === now.getMonth()
    && date.getDate() === now.getDate();
  const time = new Intl.DateTimeFormat('zh-CN', {
    ...(sameDay ? {} : { month: '2-digit', day: '2-digit' }),
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }).format(date);
  return time;
};

const mapSources = (sources: AiAskSource[] | undefined): AiCitation[] => (
  (sources ?? []).map((source, index) => ({
    id: String(source.index ?? index + 1),
    title: source.heading ? `${source.title} · ${source.heading}` : source.title,
    url: source.url || undefined,
    snippet: source.snippet || undefined,
    source: source.type || undefined,
  }))
);

const mapWorkspacePayload = (workspace: AiWorkspaceVO): ReturnType<typeof buildLocalAiPayload> => {
  const model = workspace.model?.trim() || 'NOFRAME AI';
  const models = workspace.models ?? {};
  const chatModel = models.chat?.trim() || model;
  const reasoningModel = models.reasoning?.trim() || chatModel;
  const base = buildLocalAiPayload(undefined, model);
  const messages: AiMessage[] = workspace.messages.map((message) => ({
    id: String(message.id),
    role: message.role === 'USER' ? 'user' : 'assistant',
    content: message.content,
    time: formatServerTime(message.createTime),
    status: 'complete',
    citations: mapSources(message.sources),
    model: message.model || model,
  }));
  const conversations: AiConversationSummary[] = workspace.conversations.map((item) => ({
    id: String(item.id),
    conversationId: String(item.id),
    title: item.title || '新对话',
    time: formatServerTime(item.lastMessageAt || item.updateTime),
    updatedAt: item.lastMessageAt || item.updateTime || undefined,
    taskCount: item.messageCount,
  }));
  return {
    ...base,
    persona: {
      name: workspace.persona.name || base.persona.name,
      title: workspace.persona.title || base.persona.title,
      portrait: workspace.persona.portrait || base.persona.portrait,
      status: workspace.persona.status || base.persona.status,
      description: workspace.persona.description || base.persona.description,
    },
    suggestions: workspace.suggestions?.length
      ? workspace.suggestions.map((item) => ({ id: item.id, label: item.label, prompt: item.prompt }))
      : base.suggestions,
    messages,
    conversations,
    conversationId: workspace.activeConversationId ? String(workspace.activeConversationId) : undefined,
    model,
    models: {
      chat: chatModel,
      reasoning: reasoningModel,
      multimodal: models.multimodal?.trim() || model,
      vision: models.vision?.trim() || model,
    },
    memories: workspace.memories ?? [],
    skills: workspace.skills ?? base.skills,
    skillShortcuts: workspace.skillShortcuts ?? base.skillShortcuts,
    memoryEnabled: workspace.memoryEnabled,
    metadata: { source: 'noframe-server' },
  };
};

export const getAiPayload = async (conversationId?: string): Promise<ApiEnvelope<ReturnType<typeof buildLocalAiPayload>>> => {
  if (hasServerSession()) {
    try {
      const workspace = await getAiWorkspace(conversationId);
      return {
        code: 0,
        data: mapWorkspacePayload(workspace),
        message: 'success',
        timestamp: Date.now(),
      };
    } catch {
      // 服务端工作台不可用时保留本地会话兜底
    }
  }
  const status = await getAiStatus().catch(() => null);
  const model = status?.chatModel?.trim() || 'NOFRAME AI';
  return {
    code: 0,
    data: buildLocalAiPayload(conversationId, model),
    message: 'success',
    timestamp: Date.now(),
  };
};

const toCitations = (sources: Array<{ index: number; title: string; type: string; url: string; heading?: string; snippet: string }>): AiCitation[] => (
  sources.map((source) => ({
    id: String(source.index),
    title: source.heading ? `${source.title} · ${source.heading}` : source.title,
    url: source.url || undefined,
    snippet: source.snippet || undefined,
    source: source.type || undefined,
  }))
);

export const streamAiMessage = async (requestData: AiStreamRequest): Promise<AiStreamResult> => {
  const content = requestData.content.trim();
  const taskId = requestData.taskId;
  if (!content) {
    return { transport: 'sse', taskId, terminal: 'error', error: '消息内容不能为空' };
  }

  const authenticated = hasServerSession();
  let conversation: ReturnType<typeof getOrCreateLocalConversation> | null = null;
  let history: Array<{ role: 'user' | 'assistant'; content: string }> = [];
  let serverConversationId: number | undefined;

  if (authenticated) {
    const numericId = Number(requestData.conversationId);
    if (Number.isInteger(numericId) && numericId > 0) {
      serverConversationId = numericId;
    }
  } else {
    conversation = getOrCreateLocalConversation(requestData.conversationId, content);
    history = conversation.messages
      .filter((message) => message.content.trim())
      .slice(-20)
      .map((message) => ({ role: message.role, content: message.content }));
    const userMessage = {
      id: `user-${requestData.taskId || Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
      role: 'user' as const,
      content,
      createdAt: Date.now(),
    };
    conversation.messages.push(userMessage);
    if (!conversation.title || conversation.title === '新对话') {
      conversation.title = titleFromMessage(content);
    }
    conversation.updatedAt = Date.now();
    saveLocalConversation(conversation);
  }

  requestData.onEvent?.({ type: 'task.start', taskId });
  requestData.onEvent?.({ type: 'message.start', taskId });

  let answer = '';
  let citations: AiCitation[] = [];
  let terminal: AiStreamResult['terminal'] = 'complete';
  let errorMessage = '';
  let resolvedConversationId = serverConversationId ? String(serverConversationId) : undefined;

  try {
    await streamAsk(content, history, {
      onMeta: (meta) => {
        if (meta?.conversationId) {
          resolvedConversationId = String(meta.conversationId);
          requestData.onConversation?.(resolvedConversationId);
        }
        if (meta) {
          requestData.onEvent?.({ type: 'meta', ...meta });
        }
      },
      onSources: (sources) => {
        citations = toCitations(sources);
        requestData.onEvent?.({ type: 'citation', citations: citations.map((item) => ({ ...item })) });
      },
      onQueue: (queue) => {
        requestData.onEvent?.({ type: 'queue', ...queue });
      },
      onQueueReady: (queue) => {
        requestData.onEvent?.({ type: 'queue.ready', ...queue });
      },
      onEvent: (event, data) => {
        const record = data && typeof data === 'object' && !Array.isArray(data)
          ? data as Record<string, unknown>
          : {};
        requestData.onEvent?.({ ...record, type: event });
      },
      onToken: (token) => {
        answer += token;
        requestData.onEvent?.({ type: 'message.delta', delta: token });
      },
    }, requestData.signal, serverConversationId, requestData.metadata, requestData.thinking);
    requestData.onEvent?.({ type: 'done' });
  } catch (error) {
    const aborted = (error as Error)?.name === 'AbortError' || requestData.signal?.aborted;
    if (aborted) {
      terminal = 'cancelled';
    } else {
      terminal = 'error';
      errorMessage = (error as Error)?.message || 'AI 回复失败';
      requestData.onEvent?.({ type: 'error', message: errorMessage });
    }
  } finally {
    if (!authenticated && conversation && (answer.trim() || citations.length)) {
      conversation.messages.push({
        id: `assistant-${taskId || Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
        role: 'assistant',
        content: answer,
        createdAt: Date.now(),
        citations: citations.length ? citations : undefined,
      });
    }
    if (!authenticated && conversation) {
      conversation.updatedAt = Date.now();
      saveLocalConversation(conversation);
    }
  }

  return {
    transport: 'sse',
    taskId,
    conversationId: resolvedConversationId,
    terminal,
    error: terminal === 'error' ? errorMessage : undefined,
  };
};

export const sendAiMessage = async (
  _content: string,
  _options?: Record<string, unknown>,
): Promise<ApiEnvelope<AiMessage>> => {
  throw new AiStreamUnavailableError('当前环境未启用流式对话接口');
};

export const cancelAiTask = async (_taskId: string) => {
  // 当前通过浏览器 AbortController 取消，无需服务端任务取消接口
};

export const respondAiInteraction = async (_response: AiInteractionResponse): Promise<ApiEnvelope<Record<string, unknown>>> => ({
  code: 0,
  data: {},
  message: 'success',
});
