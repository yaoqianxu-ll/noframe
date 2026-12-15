import { getAiStatus, streamAsk } from '@/api/ai';
import type {
  AiCitation,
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

export const getAiPayload = async (conversationId?: string): Promise<ApiEnvelope<ReturnType<typeof buildLocalAiPayload>>> => {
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

  const conversation = getOrCreateLocalConversation(requestData.conversationId, content);
  const history = conversation.messages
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

  requestData.onEvent?.({ type: 'task.start', taskId });
  requestData.onEvent?.({ type: 'message.start', taskId });

  let answer = '';
  let citations: AiCitation[] = [];
  let terminal: AiStreamResult['terminal'] = 'complete';
  let errorMessage = '';

  try {
    await streamAsk(content, history, {
      onSources: (sources) => {
        citations = toCitations(sources);
        requestData.onEvent?.({ type: 'citation', citations: citations.map((item) => ({ ...item })) });
      },
      onToken: (token) => {
        answer += token;
        requestData.onEvent?.({ type: 'message.delta', delta: token });
      },
    }, requestData.signal);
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
    if (answer.trim() || citations.length) {
      conversation.messages.push({
        id: `assistant-${taskId || Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
        role: 'assistant',
        content: answer,
        createdAt: Date.now(),
        citations: citations.length ? citations : undefined,
      });
    }
    conversation.updatedAt = Date.now();
    saveLocalConversation(conversation);
  }

  return {
    transport: 'sse',
    taskId,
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
