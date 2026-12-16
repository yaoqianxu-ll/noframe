/*!
 * @author 程序员七七
 * 抖音号：程序员七七
 * 网站：https://chat4j.com
 * 微信：CODER-77
 */

import { defineStore } from 'pinia';

import {
  cancelAiTask,
  isAiMockFallbackEnabled,
  respondAiInteraction,
  sendAiMessage,
  streamAiMessage,
  type AiStreamEvent,
  normalizeAiStreamEvent,
} from '@/shared/api/ai.api';
import { getAiPayload } from '@/shared/api/ai.api';
import {
  createAiMemory,
  deleteAiConversation,
  deleteAiMemory,
  distillAiConversation,
  getAiMemories,
  renameAiConversation,
  updateAiMemory,
  type AiDistillResultVO,
  type AiMemoryCategory,
} from '@/api/ai';
import type {
  AiCitation,
  AiAskOptions,
  AiConversationSummary,
  AiInteractionRequest,
  AiInteractionResponse,
  AiMessage,
  AiMessageBlock,
  AiMessageStatus,
  AiMemoryItem,
  AiPayload,
  AiProcessKind,
  AiProcessStatus,
  AiProcessStep,
  AiRecommendation,
} from '@/shared/types/ai';
import { appendConversationTurn } from '@/stores/ai-stream-state';
import { blocksToPlainText, normalizeMessageBlock, upsertMessageBlock } from '@/shared/utils/ai-business-card';
import { interactionResponsePayload, isPendingInteraction, normalizeAiInteraction } from '@/shared/utils/ai-interaction';
import { buildSkillShortcutMetadata, normalizeSkillShortcut } from '@/modules/ai/utils/skill-shortcut';
import { clampConversationTitle } from '@/modules/ai/utils/conversation-title';
import { deleteLocalConversation, renameLocalConversation } from '@/modules/ai/utils/local-conversations';

const FALLBACK_MODEL = 'deepseek-v4-pro';
const CONVERSATION_STORAGE_KEY = 'noframe:ai:conversation-id';

type AiConversationRunStatus = 'running' | 'queued';

interface AiConversationRun {
  key: string;
  conversationId?: string;
  title: string;
  messages: AiMessage[];
  assistantMessage: AiMessage;
  status: AiConversationRunStatus;
  queuePosition?: number;
  taskId?: string;
  logId?: string;
}

const runAbortControllers = new Map<string, AbortController>();

const readStoredConversationId = () => {
  if (typeof window === 'undefined') return '';
  try {
    return window.sessionStorage.getItem(CONVERSATION_STORAGE_KEY)?.trim() || '';
  } catch {
    return '';
  }
};

const storeConversationId = (conversationId: string) => {
  if (typeof window === 'undefined') return;
  try {
    if (conversationId) {
      window.sessionStorage.setItem(CONVERSATION_STORAGE_KEY, conversationId);
    } else {
      window.sessionStorage.removeItem(CONVERSATION_STORAGE_KEY);
    }
  } catch {
    // Storage can be unavailable in private browsing or embedded webviews.
  }
};

const hasServerSession = () => {
  if (typeof window === 'undefined') return false;
  try {
    return Boolean(window.localStorage.getItem('noframe_token'));
  } catch {
    return false;
  }
};

const isServerConversationId = (id?: string) => Boolean(id && /^\d+$/.test(id));

const formatNow = () =>
  new Intl.DateTimeFormat('zh-CN', {
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }).format(new Date());

const createId = (prefix: string) => {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return `${prefix}-${crypto.randomUUID()}`;
  }
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
};

const buildAskMetadata = (options: AiAskOptions) => {
  const selectedSkill = normalizeSkillShortcut(options.skill?.selectedSkill ?? null);
  if (!selectedSkill) return undefined;
  return buildSkillShortcutMetadata(selectedSkill, options.skill?.skillQuery);
};

const asRecord = (value: unknown): Record<string, unknown> => {
  return value && typeof value === 'object' && !Array.isArray(value) ? (value as Record<string, unknown>) : {};
};

const asString = (value: unknown) => (typeof value === 'string' || typeof value === 'number' ? String(value) : '');

/** A stream that stopped early leaves any in-flight block unusable. */
const markUnfinishedBlocks = (blocks: AiMessageBlock[] | undefined) => {
  blocks?.forEach((block) => {
    if (block.status === 'streaming') block.status = 'error';
  });
};

const formatConversationTime = (value: unknown) => {
  const raw = asString(value).trim();
  if (!raw) return '';
  const date = new Date(raw);
  if (Number.isNaN(date.getTime())) return raw;
  return new Intl.DateTimeFormat('zh-CN', {
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }).format(date);
};

const normalizeConversationSummary = (value: unknown): AiConversationSummary | null => {
  const item = asRecord(value);
  const id = asString(item.id ?? item.conversationId).trim();
  if (!id) return null;
  const title = asString(item.title ?? item.name).replace(/\s+/g, ' ').trim().slice(0, 80) || '新对话';
  const updatedAt = item.updatedAt ?? item.updated_at;
  const time = asString(item.time).trim() || formatConversationTime(updatedAt) || '刚刚';
  const count = Number(item.taskCount ?? item.task_count ?? item.messageCount ?? item.message_count);
  return {
    id,
    conversationId: asString(item.conversationId) || id,
    title,
    time,
    updatedAt: typeof updatedAt === 'string' || typeof updatedAt === 'number' ? updatedAt : undefined,
    taskCount: Number.isFinite(count) && count >= 0 ? count : undefined,
  };
};

const normalizeConversationSummaries = (value: unknown): AiConversationSummary[] => {
  if (!Array.isArray(value)) return [];
  const seen = new Set<string>();
  return value
    .map(normalizeConversationSummary)
    .filter((item): item is AiConversationSummary => {
      if (!item || seen.has(item.id)) return false;
      seen.add(item.id);
      return true;
    });
};

const summarizeStepValue = (value: unknown): string => {
  if (typeof value === 'string' || typeof value === 'number' || typeof value === 'boolean') {
    return String(value).slice(0, 180);
  }
  if (Array.isArray(value)) return `${value.length} 项结果`;
  if (!value || typeof value !== 'object') return '';
  const record = value as Record<string, unknown>;
  const safeKeys = Object.keys(record).filter((key) => !/(key|token|secret|password|authorization|ak|sk)/i.test(key));
  const summary = safeKeys.slice(0, 3).map((key) => `${key}: ${summarizeStepValue(record[key])}`).join(' · ');
  return summary.slice(0, 180);
};

const eventData = (event: AiStreamEvent) => {
  const data = asRecord(event.data);
  return { ...data, ...event };
};

const processTitle = (kind: AiProcessKind) => {
  if (kind === 'reasoning') return '思考与组织回复';
  if (kind === 'tool') return '调用工具';
  if (kind === 'retrieval') return '检索知识';
  if (kind === 'routing') return '路由决策';
  if (kind === 'vision') return '识别图片内容';
  if (kind === 'citation') return '整理参考';
  if (kind === 'recommendation') return '生成推荐';
  return '执行步骤';
};

const normalizeProcessKind = (value: unknown, fallback: AiProcessKind): AiProcessKind => {
  const kind = asString(value).toLowerCase();
  if (['reasoning', 'thought', 'thinking'].includes(kind)) return 'reasoning';
  if (['tool', 'function'].includes(kind)) return 'tool';
  if (['retrieval', 'rag', 'search', 'knowledge'].includes(kind)) return 'retrieval';
  if (['routing', 'route', 'decision', 'router'].includes(kind)) return 'routing';
  if (['vision', 'image', 'visual'].includes(kind)) return 'vision';
  if (['citation', 'source', 'reference'].includes(kind)) return 'citation';
  if (['recommendation', 'suggestion'].includes(kind)) return 'recommendation';
  return fallback;
};

const normalizeProcessStatus = (value: unknown, fallback: AiProcessStatus): AiProcessStatus => {
  const status = asString(value).toLowerCase();
  if (['pending', 'queued'].includes(status)) return 'pending';
  if (['running', 'start', 'started', 'in_progress'].includes(status)) return 'running';
  if (['complete', 'completed', 'done', 'success', 'end'].includes(status)) return 'complete';
  if (['error', 'failed', 'fail'].includes(status)) return 'error';
  return fallback;
};

const normalizeCitation = (value: unknown): AiCitation | null => {
  const item = asRecord(value);
  const title = asString(item.title ?? item.name ?? item.source);
  if (!title) return null;
  return {
    id: asString(item.id ?? item.documentId ?? item.docId) || undefined,
    title,
    url: asString(item.url ?? item.link) || undefined,
    snippet: asString(item.snippet ?? item.content ?? item.text) || undefined,
    source: asString(item.source ?? item.type) || undefined,
    score: typeof item.score === 'number' ? item.score : undefined,
  };
};

const normalizeRecommendation = (value: unknown): AiRecommendation | null => {
  if (typeof value === 'string' || typeof value === 'number') {
    const text = String(value).trim();
    return text ? { label: text, prompt: text } : null;
  }
  const item = asRecord(value);
  const label = asString(item.label ?? item.title ?? item.name ?? item.prompt);
  const prompt = asString(item.prompt ?? item.content ?? item.query ?? label);
  if (!label || !prompt) return null;
  return {
    id: (item.id ?? item.key) as string | number | undefined,
    label,
    prompt,
    reason: asString(item.reason ?? item.description) || undefined,
  };
};

const resolveStepPayload = (event: AiStreamEvent) => {
  const data = eventData(event);
  const step = asRecord(data.step);
  return { ...data, ...step };
};

const processDetailValue = (kind: AiProcessKind, data: Record<string, unknown>, resultBlock: Record<string, unknown>) => {
  if (kind === 'reasoning') {
    // Do not put raw chain-of-thought in the client timeline. Providers may
    // emit it when exposeReasoning is enabled; the UI only needs a live,
    // auditable phase summary.
    const summary = asString(data.summary ?? data.phase ?? data.stage);
    if (summary) return summary;
    const chunkCount = Number(data.chunkCount ?? data.chunkIndex);
    if (Number.isFinite(chunkCount) && chunkCount > 0) return `已接收 ${chunkCount} 个分析片段`;
    return data.status === 'complete' || data.status === 'completed' ? '分析完成' : '正在分析问题';
  }
  if (kind === 'vision') {
    const error = asString(data.error);
    if (error) return error;
    const model = asString(data.model);
    const latency = Number(data.latencyMs);
    if (model && Number.isFinite(latency) && latency >= 0) return `${model} · ${(latency / 1000).toFixed(1)} 秒`;
    if (model) return model;
  }
  if (kind === 'routing') {
    const detail = asString(data.detail ?? data.reason ?? data.summary ?? data.routeSummary);
    if (detail) return detail;
    const route = asString(data.route);
    if (route === 'SKILL') {
      return asString(data.skill ?? data.skillName) ? `技能 ${asString(data.skill ?? data.skillName)}` : '技能执行';
    }
    if (route === 'RAG') return '先检索知识库，再由基座模型回答';
    if (route === 'BASE_MODEL') return '直接由基座模型回答';
  }
  return data.detail ?? data.output ?? data.result ?? resultBlock.output ?? data.text ?? data.delta ?? data.query ?? data.arguments ?? data.input;
};

const processEventKind = (event: AiStreamEvent): AiProcessKind | null => {
  if (event.type.startsWith('reasoning.')) return 'reasoning';
  if (event.type.startsWith('tool.')) return 'tool';
  if (event.type.startsWith('retrieval.')) return 'retrieval';
  if (event.type.startsWith('routing.')) return 'routing';
  if (event.type.startsWith('vision.')) return 'vision';
  if (event.type === 'citation') return 'citation';
  if (event.type === 'recommendation') return 'recommendation';
  return null;
};

const processEventStatus = (event: AiStreamEvent): AiProcessStatus => {
  if (event.type.endsWith('.start')) return 'running';
  if (event.type.endsWith('.end') || event.type.endsWith('.result') || event.type.endsWith('.complete') || event.type.endsWith('.completed')) return 'complete';
  if (event.type === 'error') return 'error';
  return 'running';
};

export const useAiStore = defineStore('ai', {
  state: () => ({
    loading: false,
    payload: null as AiPayload | null,
    conversationRuns: {} as Record<string, AiConversationRun>,
    currentConversationKey: '',
    error: null as string | null,
    transport: null as 'sse' | 'websocket' | 'json' | 'mock' | null,
    loadingConversation: false,
    pendingInteractions: {} as Record<string, AiInteractionRequest>,
    memories: [] as AiMemoryItem[],
    memoryEnabled: true,
    memoryPanelOpen: false,
    distillTarget: null as { id: string; title: string } | null,
    distilling: false,
  }),
  getters: {
    currentRun: (state): AiConversationRun | null => (
      state.conversationRuns[state.currentConversationKey] ?? null
    ),
    sending(state): boolean {
      const run = state.conversationRuns[state.currentConversationKey];
      return Boolean(run && (run.status === 'running' || run.status === 'queued'));
    },
    runningCount: (state) => Object.values(state.conversationRuns)
      .filter((run) => run.status === 'running').length,
    queuedCount: (state) => Object.values(state.conversationRuns)
      .filter((run) => run.status === 'queued').length,
    taskId: (state) => state.conversationRuns[state.currentConversationKey]?.taskId ?? null,
    logId: (state) => state.conversationRuns[state.currentConversationKey]?.logId ?? null,
    runStatusFor: (state) => (conversationId?: string): {
      status: AiConversationRunStatus;
      position: number;
    } | null => {
      const runs = Object.values(state.conversationRuns);
      const run = !conversationId || conversationId === 'current'
        ? state.conversationRuns[state.currentConversationKey]
        : runs.find((item) => item.conversationId === conversationId || item.key === conversationId)
          ?? (state.payload?.conversationId === conversationId
            ? state.conversationRuns[state.currentConversationKey]
            : undefined);
      return run ? { status: run.status, position: run.queuePosition ?? 0 } : null;
    },
    pendingInteractionList: (state) => Object.values(state.pendingInteractions),
  },
  actions: {
    syncPendingInteractions() {
      this.pendingInteractions = {};
      this.payload?.messages.forEach((message) => {
        message.interactions?.forEach((interaction) => {
          interaction.status ??= 'pending';
          interaction.taskId ||= message.taskId;
          interaction.conversationId ||= this.payload?.conversationId;
          if (isPendingInteraction(interaction)) this.pendingInteractions[interaction.id] = interaction;
        });
      });
    },

    async bootstrap(options: { fresh?: boolean } = {}) {
      if (this.payload) return;

      this.loading = true;
      this.error = null;
      try {
        const storedConversationId = options.fresh ? '' : readStoredConversationId();
        const response = await getAiPayload(storedConversationId || undefined);
        const payload = response.data;
        if (storedConversationId && !payload.conversationId) {
          payload.conversationId = storedConversationId;
        }
        payload.conversations = normalizeConversationSummaries(payload.conversations);
        storeConversationId(payload.conversationId ?? storedConversationId);
        this.payload = payload;
        this.currentConversationKey = payload.conversationId || createId('draft');
        this.memories = payload.memories ?? [];
        this.memoryEnabled = payload.memoryEnabled !== false;
        this.syncPendingInteractions();
      } catch (error) {
        this.error = error instanceof Error ? error.message : 'AI 助手连接失败';
      } finally {
        this.loading = false;
      }
    },

    findRun(conversationId?: string) {
      const id = conversationId?.trim();
      if (!id) return null;
      return Object.values(this.conversationRuns).find(
        (run) => run.key === id || run.conversationId === id,
      ) ?? null;
    },

    async loadConversation(conversationId: string) {
      const id = conversationId.trim();
      if (!id || !this.payload || id === this.payload.conversationId || this.loadingConversation) return;

      this.loadingConversation = true;
      this.error = null;
      const liveRun = this.findRun(id);
      if (liveRun) {
        this.payload.messages = liveRun.messages;
        // 尚未拿到服务端会话 ID 的排队草稿不能把草稿 key 当成会话 ID。
        this.payload.conversationId = liveRun.conversationId;
        this.currentConversationKey = liveRun.key;
        storeConversationId(liveRun.conversationId ?? '');
        this.syncPendingInteractions();
        this.loadingConversation = false;
        return;
      }
      const previousPayload = this.payload;
      try {
        const response = await getAiPayload(id);
        const nextPayload = response.data;
        nextPayload.conversationId = nextPayload.conversationId || id;
        const loadedSummaries = normalizeConversationSummaries(nextPayload.conversations);
        const previousSummaries = normalizeConversationSummaries(previousPayload.conversations);
        const loadedIds = new Set(loadedSummaries.map((item) => item.id));
        nextPayload.conversations = [
          ...loadedSummaries,
          ...previousSummaries.filter((item) => !loadedIds.has(item.id)),
        ];
        this.payload = nextPayload;
        this.currentConversationKey = nextPayload.conversationId || id;
        this.memories = nextPayload.memories ?? [];
        this.memoryEnabled = nextPayload.memoryEnabled !== false;
        this.syncPendingInteractions();
        storeConversationId(nextPayload.conversationId);
        this.transport = null;
      } catch (error) {
        this.error = error instanceof Error ? error.message : '历史对话加载失败，请稍后重试';
      } finally {
        this.loadingConversation = false;
      }
    },

    upsertConversationSummary(conversationId: string, title: string, time = formatNow()) {
      if (!this.payload || !conversationId.trim()) return;
      const id = conversationId.trim();
      const normalizedTitle = title.replace(/\s+/g, ' ').trim().slice(0, 80) || '新对话';
      const existing = normalizeConversationSummaries(this.payload.conversations).find((item) => item.id === id);
      const summary: AiConversationSummary = {
        ...(existing ?? {}),
        id,
        conversationId: id,
        title: normalizedTitle,
        time: time || existing?.time || '刚刚',
        updatedAt: new Date().toISOString(),
        taskCount: (existing?.taskCount ?? 0) + 1,
      };
      this.payload.conversations = [summary, ...normalizeConversationSummaries(this.payload.conversations).filter((item) => item.id !== id)];
    },

    setAssistantStatus(message: AiMessage, status: AiMessageStatus) {
      message.status = status;
    },

    ensureProcess(message: AiMessage, event: AiStreamEvent, kind: AiProcessKind): AiProcessStep {
      message.process ??= [];
      const data = resolveStepPayload(event);
      const payload = asRecord(data.payload);
      const result = asRecord(data.result);
      const resultBlock = Array.isArray(result.blocks) && result.blocks.length ? asRecord(result.blocks[0]) : {};
      const nestedEvent = asRecord(event.data);
      const nestedPayload = asRecord(nestedEvent.payload);
      const explicitId = asString(
        data.stepId
          ?? data.toolCallId
          ?? data.callId
          ?? payload.stepId
          ?? payload.toolCallId
          ?? payload.callId
          ?? (kind === 'tool' ? payload.id : undefined)
          ?? (kind === 'tool' ? nestedPayload.stepId : undefined)
          ?? (kind === 'tool' ? nestedPayload.toolCallId : undefined)
          ?? (kind === 'tool' ? nestedPayload.callId : undefined)
          ?? (kind === 'tool' ? nestedPayload.id : undefined)
          ?? (kind === 'tool' ? nestedEvent.id : undefined)
          ?? (kind === 'tool' ? resultBlock.id ?? resultBlock.toolCallId : undefined),
      );
      const fallbackTitle = asString(data.title ?? data.name ?? data.tool);
      const runningFallback = message.process.find(
        (item) => item.kind === kind && item.status === 'running' && (!fallbackTitle || item.title === fallbackTitle),
      );
      const id = explicitId || runningFallback?.id || `${kind}-main`;
      const existing = message.process.find((item) => item.id === id);
      const fallbackStatus = processEventStatus(event);
      const status = normalizeProcessStatus(data.status, fallbackStatus);

      if (existing) {
        existing.status = status;
        existing.title = asString(data.title ?? data.name ?? data.tool ?? resultBlock.name ?? existing.title) || existing.title;
        existing.detail = summarizeStepValue(processDetailValue(kind, data, resultBlock)) || existing.detail;
        if (kind !== 'reasoning') {
          existing.output = data.output ?? data.result ?? resultBlock.output ?? existing.output;
        }
        existing.endedAt = status === 'complete' || status === 'error' ? Date.now() : existing.endedAt;
        existing.durationMs = existing.endedAt && existing.startedAt ? existing.endedAt - existing.startedAt : existing.durationMs;
        return existing;
      }

      const now = Date.now();
      const step: AiProcessStep = {
        id,
        kind: normalizeProcessKind(data.kind, kind),
        title: asString(data.title ?? data.name ?? data.tool ?? resultBlock.name) || processTitle(kind),
        status,
        detail: summarizeStepValue(processDetailValue(kind, data, resultBlock)) || undefined,
        input: data.input ?? data.arguments ?? data.query,
        output: kind === 'reasoning' ? undefined : data.output ?? data.result ?? resultBlock.output,
        startedAt: status === 'running' || status === 'complete' ? (typeof data.startedAt === 'number' ? data.startedAt : now) : undefined,
        endedAt: status === 'complete' || status === 'error' ? (typeof data.endedAt === 'number' ? data.endedAt : now) : undefined,
      };
      if (step.endedAt && step.startedAt) step.durationMs = step.endedAt - step.startedAt;
      message.process.push(step);
      return step;
    },

    applyInteractionEvent(message: AiMessage, event: AiStreamEvent, conversationId?: string) {
      const data = eventData(event);
      const rawItems = Array.isArray(event.interactions)
        ? event.interactions
        : Array.isArray(data.interactions)
          ? data.interactions
          : [event.interaction ?? data.interaction ?? data.request ?? data.prompt ?? data];
      rawItems.forEach((raw) => {
        const interaction = normalizeAiInteraction(raw, event.id);
        if (!interaction) return;
        interaction.taskId = interaction.taskId || message.taskId || undefined;
        interaction.conversationId = interaction.conversationId || conversationId || this.payload?.conversationId;
        message.interactions ??= [];
        const existing = message.interactions.find((item) => item.id === interaction.id);
        if (existing) {
          Object.assign(existing, interaction);
          if (!isPendingInteraction(existing)) delete this.pendingInteractions[existing.id];
        } else {
          message.interactions.push(interaction);
        }
        if (interaction.status === 'pending' || !interaction.status) {
          this.pendingInteractions[interaction.id] = existing || interaction;
        }
      });
      message.status = 'waiting';
    },

    applyInteractionResponseEvent(message: AiMessage, event: AiStreamEvent) {
      const data = eventData(event);
      const response = data.response ?? event.response ?? data;
      const responseRecord = asRecord(response);
      const interactionId = asString(responseRecord.interactionId ?? responseRecord.interaction_id ?? data.interactionId ?? data.interaction_id);
      if (!interactionId) return;
      const target = message.interactions?.find((item) => item.id === interactionId) || this.pendingInteractions[interactionId];
      if (!target) return;
      const action = asString(responseRecord.action ?? data.action).toLowerCase();
      target.status = action === 'cancel' || event.type === 'interaction.cancelled' ? 'cancelled' : 'submitted';
      if ('value' in responseRecord) target.response = {
        interactionId,
        value: responseRecord.value,
        action: target.status === 'cancelled' ? 'cancel' : 'submit',
        taskId: target.taskId,
        conversationId: target.conversationId,
      };
      delete this.pendingInteractions[interactionId];
    },

    /**
     * Merge one block.* event into the message. Blocks are keyed by id so a
     * retried or out-of-order patch cannot duplicate a card.
     */
    applyBlockEvent(message: AiMessage, event: AiStreamEvent) {
      const data = asRecord(event.data);
      const raw = asRecord(event.block ?? data.block);
      if (!Object.keys(raw).length) return;
      const incoming = normalizeMessageBlock({
        ...raw,
        status: raw.status
          ?? (event.type === 'block.completed'
            ? 'complete'
            : event.type === 'block.failed'
              ? 'error'
              : 'streaming'),
      });
      if (!incoming) return;

      message.blocks ??= [];
      const delta = asString(event.delta ?? raw.delta ?? data.delta);
      upsertMessageBlock(message.blocks, incoming, event.type === 'block.patched' ? delta : '');
      // Keep `content` in sync so history previews and clients that only read
      // the plain text still show something meaningful.
      message.content = blocksToPlainText(message.blocks);
    },

    applyStreamEvent(
      message: AiMessage,
      event: AiStreamEvent,
      context?: { messages?: AiMessage[]; conversationId?: string },
    ) {
      const data = eventData(event);
      const sequence = Number(event.seq ?? data.seq ?? data.sequence);
      if (Number.isFinite(sequence) && sequence > 0) {
        message.metadata ??= {};
        const previous = Number(message.metadata.__lastAgentSequence ?? 0);
        if (sequence <= previous) return;
        message.metadata.__lastAgentSequence = sequence;
      }
      const taskId = asString(event.taskId ?? data.taskId ?? data.task_id);
      const logId = asString(event.logId ?? data.logId ?? data.log_id);
      const previousTaskId = message.taskId;
      if (taskId) message.taskId = taskId;
      if (logId) message.logId = logId;
      if (taskId || logId) {
        const messages = context?.messages ?? this.payload?.messages;
        const userMessage = messages?.find(
          (item) => item.role === 'user' && (item.taskId === (taskId || previousTaskId)),
        );
        if (userMessage) {
          if (taskId) userMessage.taskId = taskId;
          if (logId) userMessage.logId = logId;
        }
      }

      if (event.type === 'interaction.request') {
        this.applyInteractionEvent(message, event, context?.conversationId);
      }
      if (event.type === 'interaction.response' || event.type === 'interaction.cancelled') {
        this.applyInteractionResponseEvent(message, event);
      }
      if (event.type.startsWith('block.')) {
        this.applyBlockEvent(message, event);
        return;
      }

      const hasBlocks = Boolean(message.blocks?.length);
      const content = asString(event.content ?? data.content ?? data.answer);
      // Once structured blocks exist they own the rendering, so a terminal
      // `content` payload must not flatten the cards back into plain text.
      if (content && !hasBlocks && ['message.end', 'done'].includes(event.type)) message.content = content;
      const recommendationHeading = asString(data.heading ?? data.recommendationHeading ?? data.recommendation_heading);
      if (recommendationHeading) message.recommendationHeading = recommendationHeading;
      const delta = asString(event.delta ?? event.text ?? data.delta ?? data.token ?? data.text);
      if (delta && event.type === 'message.delta' && !hasBlocks) message.content += delta;

      const kind = processEventKind(event);
      if (kind) {
        const callItems: unknown[] = kind === 'tool' && Array.isArray(data.calls) ? data.calls : [];
        const resultData = asRecord(data.result);
        const resultBlocks: unknown[] = kind === 'tool' && Array.isArray(resultData.blocks) ? resultData.blocks : [];
        const payloads: AiStreamEvent[] = callItems.length
          ? callItems.map((item) => ({ ...event, data: { ...data, ...asRecord(item) } }))
          : resultBlocks.length
            ? resultBlocks.map((item) => ({ ...event, data: { ...data, result: { blocks: [item] } } }))
            : [event];
        payloads.forEach((processEvent) => {
          const step = this.ensureProcess(message, processEvent, kind);
          // Never surface raw chain-of-thought. The trace only carries a safe
          // phase summary supplied by the server (detail/output/text).
          if ((event.type.endsWith('.end') || event.type.endsWith('.result')) && step.status !== 'error') step.status = 'complete';
        });
      }

      const retrievalItems = Array.isArray(data.sources)
        ? data.sources
        : Array.isArray(data.documents)
          ? data.documents
          : Array.isArray(data.results)
            ? data.results
            : [];
      const citations = Array.isArray(event.citations)
        ? event.citations
        : Array.isArray(data.citations)
          ? data.citations
          : event.citation || data.citation
            ? [event.citation ?? data.citation]
            : retrievalItems;
      citations.forEach((item) => {
        const citation = normalizeCitation(item);
        if (!citation) return;
        message.citations ??= [];
        const key = citation.id ?? `${citation.title}:${citation.url ?? ''}`;
        if (!message.citations.some((existing) => (existing.id ?? `${existing.title}:${existing.url ?? ''}`) === key)) {
          message.citations.push(citation);
        }
      });

      const recommendationItems = Array.isArray(data.items) ? data.items : [];
      const recommendations = Array.isArray(event.recommendations)
        ? event.recommendations
        : Array.isArray(data.recommendations)
          ? data.recommendations
          : event.recommendation || data.recommendation
            ? [event.recommendation ?? data.recommendation]
            : recommendationItems;
      recommendations.forEach((item) => {
        const recommendation = normalizeRecommendation(item);
        if (!recommendation) return;
        message.recommendations ??= [];
        const key = recommendation.id ?? recommendation.prompt;
        if (!message.recommendations.some((existing) => (existing.id ?? existing.prompt) === key)) {
          message.recommendations.push(recommendation);
        }
      });

      if (event.type === 'task.start' || event.type === 'message.start') this.setAssistantStatus(message, 'streaming');
      if (event.type === 'done') {
        message.process?.forEach((step) => {
          if (step.status === 'running') step.status = 'complete';
        });
        // A card still streaming when the run ends never became valid, so it is
        // marked failed and the renderer shows its fallback text.
        message.blocks?.forEach((block) => {
          if (block.status !== 'streaming') return;
          block.status = block.type === 'business_card' && !block.card ? 'error' : 'complete';
        });
        const hasPendingInteraction = message.interactions?.some(isPendingInteraction);
        this.setAssistantStatus(message, hasPendingInteraction ? 'waiting' : 'complete');
      }
      if (event.type === 'cancelled') {
        message.process?.forEach((step) => {
          if (step.status === 'running') {
            step.status = 'error';
            step.detail = step.detail || '已停止';
          }
        });
        markUnfinishedBlocks(message.blocks);
        this.setAssistantStatus(message, 'cancelled');
        message.error = asString(data.message ?? data.error) || '本次生成已停止';
      }
      if (event.type === 'error') {
        this.setAssistantStatus(message, 'error');
        message.process?.forEach((step) => {
          if (step.status === 'running') step.status = 'error';
        });
        markUnfinishedBlocks(message.blocks);
        message.error = asString(data.message ?? data.error) || 'Agent 执行失败';
      }
    },

    async ask(content: string, imageUrls: string[] = [], options: AiAskOptions = {}) {
      const normalized = content.trim() || (imageUrls.length ? '请识别图片中的关键信息。' : '');
      const activePayload = this.payload;
      if (!normalized || !activePayload) return;
      const runKey = this.currentConversationKey
        || activePayload.conversationId
        || createId('draft');
      if (this.conversationRuns[runKey] || this.findRun(activePayload.conversationId)) return;
      const skillMetadata = buildAskMetadata(options);

      const taskId = createId('task');
      const logId = createId('log');
      const messageId = createId('user');
      const assistantId = createId('assistant');
      const selectedSkillName = typeof skillMetadata?.selectedSkill === 'string'
        ? skillMetadata.selectedSkill.trim()
        : '';
      const userMessage: AiMessage = {
        id: messageId,
        role: 'user',
        content: normalized,
        time: formatNow(),
        taskId,
        logId,
        status: 'complete',
        imageUrls,
        ...(selectedSkillName ? { metadata: { selectedSkill: selectedSkillName } } : {}),
      };
      const assistantMessage: AiMessage = {
        id: assistantId,
        role: 'assistant',
        content: '',
        time: formatNow(),
        taskId,
        logId,
        status: 'streaming',
        process: [],
        imageUrls,
        model: ((options.thinking ?? true)
          ? activePayload.models?.reasoning || activePayload.model
          : activePayload.models?.chat || activePayload.model) ?? FALLBACK_MODEL,
        metadata: {
          thinking: options.thinking ?? true,
          ...(skillMetadata ?? {}),
        },
      };

      // Keep the messages on the run itself so a background stream can keep
      // updating after the user switches to another conversation.
      const messages = activePayload.messages;
      const activeAssistantMessage = appendConversationTurn(messages, userMessage, assistantMessage);
      this.currentConversationKey = runKey;
      this.upsertConversationSummary(activePayload.conversationId ?? '', normalized, userMessage.time);

      const controller = new AbortController();
      runAbortControllers.set(runKey, controller);
      this.conversationRuns[runKey] = {
        key: runKey,
        conversationId: activePayload.conversationId,
        title: normalized,
        messages,
        assistantMessage: activeAssistantMessage,
        status: 'running',
        taskId,
        logId,
      };
      const run = this.conversationRuns[runKey];
      this.error = null;

      const bindConversation = (conversationId: string) => {
        if (!conversationId.trim()) return;
        const id = conversationId.trim();
        run.conversationId = id;
        // 只有用户仍停留在这个会话时才回写当前 payload；否则后台会话的
        // meta 会覆盖用户刚新建的草稿会话 ID（导致草稿被误认为已有会话）。
        if (this.payload === activePayload && this.currentConversationKey === runKey) {
          activePayload.conversationId = id;
          storeConversationId(id);
        }
        this.upsertConversationSummary(id, normalized, userMessage.time);
      };

      try {
        const result = await streamAiMessage({
          content: normalized,
          conversationId: activePayload.conversationId,
          taskId,
          agentCode: 'source-ai',
          code: activePayload.model ?? FALLBACK_MODEL,
          model: activePayload.model ?? FALLBACK_MODEL,
          imageUrls,
          thinking: options.thinking ?? true,
          metadata: skillMetadata,
          signal: controller.signal,
          onConversation: bindConversation,
          onEvent: (event) => {
            if (event.type === 'meta') {
              const data = eventData(event);
              if (Object.prototype.hasOwnProperty.call(data, 'selectedSkill')) {
                const confirmedSkill = asString(data.selectedSkill).trim();
                if (confirmedSkill) {
                  userMessage.metadata = { ...(userMessage.metadata ?? {}), selectedSkill: confirmedSkill };
                } else if (userMessage.metadata) {
                  delete userMessage.metadata.selectedSkill;
                }
              }
              const confirmedModel = asString(data.model).trim();
              if (confirmedModel) activeAssistantMessage.model = confirmedModel;
              if (typeof data.thinking === 'boolean') {
                activeAssistantMessage.metadata = {
                  ...(activeAssistantMessage.metadata ?? {}),
                  thinking: data.thinking,
                };
              }
              return;
            }
            if (event.type === 'queue') {
              const position = Number(event.position);
              run.status = 'queued';
              run.queuePosition = Number.isFinite(position) && position > 0 ? position : 1;
              activeAssistantMessage.status = 'pending';
              activeAssistantMessage.metadata = {
                ...(activeAssistantMessage.metadata ?? {}),
                queuePosition: run.queuePosition,
              };
              return;
            }
            if (event.type === 'queue.ready') {
              run.status = 'running';
              run.queuePosition = undefined;
              activeAssistantMessage.status = 'streaming';
              if (activeAssistantMessage.metadata) delete activeAssistantMessage.metadata.queuePosition;
              return;
            }
            this.applyStreamEvent(activeAssistantMessage, event, {
              messages,
              conversationId: run.conversationId,
            });
          },
        });

        if (this.payload === activePayload) this.transport = result.transport;
        if (result.taskId) {
          run.taskId = result.taskId;
          activeAssistantMessage.taskId = result.taskId;
        }
        if (result.logId) {
          run.logId = result.logId;
          activeAssistantMessage.logId = result.logId;
        }
        if (result.conversationId && run.conversationId !== result.conversationId) {
          bindConversation(result.conversationId);
        }
        if (result.message?.blocks?.length && !activeAssistantMessage.blocks?.length) {
          activeAssistantMessage.blocks = result.message.blocks;
        }
        if (result.message?.content && !activeAssistantMessage.content) {
          activeAssistantMessage.content = result.message.content;
        }
        if (result.terminal === 'error') {
          const message = result.error || activeAssistantMessage.error || 'Agent 执行失败';
          activeAssistantMessage.error = message;
          if (this.payload === activePayload) this.error = message;
          markUnfinishedBlocks(activeAssistantMessage.blocks);
          this.setAssistantStatus(activeAssistantMessage, 'error');
        } else if (result.terminal === 'cancelled') {
          activeAssistantMessage.error = activeAssistantMessage.error || '本次生成已停止';
          activeAssistantMessage.process?.forEach((step) => {
            if (step.status === 'running') {
              step.status = 'error';
              step.detail = step.detail || '已停止';
            }
          });
          markUnfinishedBlocks(activeAssistantMessage.blocks);
          this.setAssistantStatus(activeAssistantMessage, 'cancelled');
        } else if (result.terminal === 'waiting' || activeAssistantMessage.interactions?.some(isPendingInteraction)) {
          this.setAssistantStatus(activeAssistantMessage, 'waiting');
        } else {
          if (!activeAssistantMessage.content && !activeAssistantMessage.blocks?.length) {
            activeAssistantMessage.content = '我正在整理你的问题，请稍等片刻。';
          }
          this.setAssistantStatus(activeAssistantMessage, 'complete');
        }
      } catch (error) {
        if (controller.signal.aborted) {
          this.setAssistantStatus(activeAssistantMessage, 'cancelled');
          activeAssistantMessage.error = '本次请求已取消';
          activeAssistantMessage.process?.forEach((step) => {
            if (step.status === 'running') {
              step.status = 'error';
              step.detail = step.detail || '已停止';
            }
          });
          return;
        }

        const message = error instanceof Error ? error.message : 'AI 回复失败';
        if (!isAiMockFallbackEnabled()) {
          activeAssistantMessage.error = message;
          if (this.payload === activePayload) this.error = message;
          this.setAssistantStatus(activeAssistantMessage, 'error');
          return;
        }

        try {
          const response = await sendAiMessage(normalized, {
            conversationId: run.conversationId,
            code: FALLBACK_MODEL,
            thinking: options.thinking ?? true,
            imageUrls,
            metadata: skillMetadata,
          });
          Object.assign(activeAssistantMessage, response.data, {
            id: assistantId,
            role: 'assistant',
            taskId,
            logId,
            status: response.data.interactions?.some(isPendingInteraction) ? 'waiting' : 'complete',
          });
          if (activeAssistantMessage.interactions?.some(isPendingInteraction)) {
            this.syncPendingInteractions();
          }
          if (this.payload === activePayload) this.transport = 'mock';
        } catch (fallbackError) {
          const fallbackMessage = fallbackError instanceof Error ? fallbackError.message : message;
          activeAssistantMessage.error = fallbackMessage;
          if (this.payload === activePayload) this.error = fallbackMessage;
          this.setAssistantStatus(activeAssistantMessage, 'error');
        }
      } finally {
        runAbortControllers.delete(runKey);
        if (this.conversationRuns[runKey]) {
          const next = { ...this.conversationRuns };
          delete next[runKey];
          this.conversationRuns = next;
        }
        if (hasServerSession() && this.memoryEnabled) {
          void this.refreshMemories().catch(() => undefined);
        }
      }
    },

    async respondInteraction(request: AiInteractionRequest, value: unknown, action: AiInteractionResponse['action'] = 'submit') {
      if (!this.payload || !request.id) return;
      const message = this.payload.messages.find(
        (item) => item.role === 'assistant' && item.interactions?.some((interaction) => interaction.id === request.id),
      );
      const target = message?.interactions?.find((interaction) => interaction.id === request.id) || this.pendingInteractions[request.id];
      if (!target || !isPendingInteraction(target)) return;

      const response = interactionResponsePayload({
        ...target,
        taskId: target.taskId || message?.taskId || undefined,
        conversationId: target.conversationId || this.payload.conversationId,
      }, value, action);
      target.status = 'submitted';
      target.error = undefined;
      try {
        const result = await respondAiInteraction(response);
        delete this.pendingInteractions[target.id];
        const rawResult = asRecord(result.data);
        const followup = rawResult.event ?? rawResult.streamEvent ?? (rawResult.type ? rawResult : undefined);
        const followupEvent = followup ? normalizeAiStreamEvent(followup) : undefined;
        if (followupEvent && message) this.applyStreamEvent(message, followupEvent);

        // A closed SSE stream can ask the client to explicitly resume. Most
        // deployments keep the original stream open, so this is opt-in and
        // cannot duplicate a live model invocation.
        const followupIsTerminal = followupEvent
          && ['done', 'message.end', 'error', 'cancelled', 'interaction.cancelled'].includes(followupEvent.type);
        const shouldResume = rawResult.resume === true
          || rawResult.resumeStream === true
          || rawResult.continueStream === true
          || (!followupIsTerminal && !this.sending && Boolean(response.taskId || message?.taskId));
        if (shouldResume && message && !this.sending) {
          await this.resumeInteractionStream(message, response);
        }
      } catch (error) {
        target.status = 'pending';
        target.error = error instanceof Error ? error.message : '提交失败，请重试';
        this.pendingInteractions[target.id] = target;
      }
    },

    async resumeInteractionStream(message: AiMessage, response: AiInteractionResponse) {
      if (!this.payload || this.sending) return;
      const taskId = response.taskId || message.taskId;
      if (!taskId) return;
      const activePayload = this.payload;
      const runKey = this.currentConversationKey || activePayload.conversationId || createId('draft');
      const controller = new AbortController();
      runAbortControllers.set(runKey, controller);
      this.conversationRuns[runKey] = {
        key: runKey,
        conversationId: response.conversationId || activePayload.conversationId,
        title: message.content.replace(/\s+/g, ' ').trim().slice(0, 80) || '继续任务',
        messages: activePayload.messages,
        assistantMessage: message,
        status: 'running',
        taskId,
      };
      const run = this.conversationRuns[runKey];
      this.error = null;
      try {
        const result = await streamAiMessage({
          content: '继续执行当前任务',
          taskId,
          conversationId: response.conversationId || this.payload.conversationId,
          code: this.payload.model ?? FALLBACK_MODEL,
          model: this.payload.model ?? FALLBACK_MODEL,
          metadata: { interactionResponse: response },
          interactionResponse: response,
          signal: controller.signal,
          onEvent: (event) => this.applyStreamEvent(message, event, {
            messages: run.messages,
            conversationId: run.conversationId,
          }),
        });
        if (this.payload === activePayload) this.transport = result.transport;
        if (result.terminal === 'error') {
          message.status = 'error';
          message.error = result.error || 'Agent 执行失败';
        } else if (result.terminal === 'cancelled') {
          message.status = 'cancelled';
        } else if (result.terminal === 'waiting' || message.interactions?.some(isPendingInteraction)) {
          message.status = 'waiting';
        } else {
          message.status = 'complete';
        }
      } catch (error) {
        if (controller.signal.aborted) return;
        message.status = 'error';
        message.error = error instanceof Error ? error.message : 'Agent 回复失败';
      } finally {
        runAbortControllers.delete(runKey);
        if (this.conversationRuns[runKey]) {
          const next = { ...this.conversationRuns };
          delete next[runKey];
          this.conversationRuns = next;
        }
      }
    },

    cancel(conversationId?: string) {
      const run = conversationId
        ? this.findRun(conversationId)
        : this.conversationRuns[this.currentConversationKey];
      if (!run) return;
      runAbortControllers.get(run.key)?.abort();
      run.messages.forEach((message) => {
        message.interactions?.forEach((interaction) => {
          if (!isPendingInteraction(interaction)) return;
          interaction.status = 'cancelled';
          interaction.response = interactionResponsePayload(interaction, undefined, 'cancel');
          delete this.pendingInteractions[interaction.id];
        });
      });
      if (run.taskId) {
        void cancelAiTask(run.taskId).catch(() => undefined);
      }
    },

    async refreshMemories() {
      if (!hasServerSession()) return [] as AiMemoryItem[];
      const list = await getAiMemories();
      this.memories = list;
      this.memoryEnabled = this.payload?.memoryEnabled !== false;
      if (this.payload) this.payload.memories = list;
      return list;
    },

    async addMemory(content: string, category: AiMemoryCategory = 'PREFERENCE') {
      if (!hasServerSession()) throw new Error('登录后才能保存长期记忆');
      const created = await createAiMemory({ content: content.trim(), category });
      this.memories = [created, ...this.memories];
      if (this.payload) this.payload.memories = this.memories;
      return created;
    },

    async editMemory(
      id: number,
      data: { content: string; category?: AiMemoryCategory; enabled?: boolean },
    ) {
      if (!hasServerSession()) throw new Error('登录后才能编辑长期记忆');
      const updated = await updateAiMemory(id, data);
      this.memories = this.memories.map((item) => (item.id === id ? updated : item));
      if (this.payload) this.payload.memories = this.memories;
      return updated;
    },

    async removeMemory(id: number) {
      if (!hasServerSession()) throw new Error('登录后才能删除长期记忆');
      await deleteAiMemory(id);
      this.memories = this.memories.filter((item) => item.id !== id);
      if (this.payload) this.payload.memories = this.memories;
    },

    openMemoryPanel() {
      this.memoryPanelOpen = true;
    },

    closeMemoryPanel() {
      this.memoryPanelOpen = false;
    },

    openDistillDialog(conversationId?: string, title?: string) {
      const id = conversationId || this.payload?.conversationId || '';
      if (!id) return;
      const summaryTitle = this.payload?.conversations?.find(
        (item) => item.id === id || item.conversationId === id,
      )?.title;
      const firstQuestion = this.payload?.messages.find((item) => item.role === 'user')?.content;
      this.distillTarget = {
        id,
        title: title || summaryTitle || firstQuestion?.replace(/\s+/g, ' ').trim().slice(0, 36) || '新对话',
      };
    },

    closeDistillDialog() {
      this.distillTarget = null;
    },

    async distillConversation(type: 'note' | 'article', title?: string): Promise<AiDistillResultVO> {
      if (!this.distillTarget) throw new Error('请选择要整理的对话');
      if (!isServerConversationId(this.distillTarget.id)) {
        throw new Error('当前对话尚未同步到服务端，请登录后开始一段新对话再沉淀');
      }
      this.distilling = true;
      try {
        const cleanTitle = title?.trim()
        return await distillAiConversation(Number(this.distillTarget.id), {
          type,
          ...(cleanTitle ? { title: cleanTitle.slice(0, 200) } : {}),
        });
      } finally {
        this.distilling = false;
      }
    },

    async renameConversation(id: string, title: string) {
      const clean = clampConversationTitle(title);
      if (!id || !clean) return;
      if (isServerConversationId(id)) {
        if (!hasServerSession()) throw new Error('登录后才能重命名云端会话');
        await renameAiConversation(Number(id), clean);
      } else {
        renameLocalConversation(id, clean);
      }
      if (this.payload) {
        this.payload.conversations = (this.payload.conversations ?? []).map((item) => (
          item.id === id || item.conversationId === id ? { ...item, title: clean } : item
        ));
      }
    },

    async deleteConversation(id: string) {
      if (!id) return;
      this.cancel(id);
      if (isServerConversationId(id)) {
        if (!hasServerSession()) throw new Error('登录后才能删除云端会话');
        await deleteAiConversation(Number(id));
      } else {
        deleteLocalConversation(id);
      }
      const wasActive = this.payload?.conversationId === id;
      if (this.payload) {
        this.payload.conversations = (this.payload.conversations ?? []).filter(
          (item) => item.id !== id && item.conversationId !== id,
        );
      }
      if (wasActive) {
        this.startNewConversation();
      }
    },

    startNewConversation() {
      if (!this.payload) return;
      const nextKey = hasServerSession() ? createId('draft') : createId('conversation');
      this.payload.messages = [];
      this.payload.conversationId = hasServerSession() ? undefined : nextKey;
      this.currentConversationKey = nextKey;
      storeConversationId(this.payload.conversationId ?? '');
      this.error = null;
      this.pendingInteractions = {};
    },
  },
});
