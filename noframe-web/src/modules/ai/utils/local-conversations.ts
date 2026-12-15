import type {
  AiCitation,
  AiConversationSummary,
  AiMessage,
  AiPayload,
} from '@/shared/types/ai';

export interface LocalConversationMessage {
  id: string;
  role: 'user' | 'assistant';
  content: string;
  createdAt: number;
  citations?: AiCitation[];
}

export interface LocalConversation {
  id: string;
  title: string;
  createdAt: number;
  updatedAt: number;
  messages: LocalConversationMessage[];
}

const STORAGE_NAME = 'noframe_ai_workspace_conversations_v1';
const LEGACY_STORAGE_NAME = 'noframe_ai_conversations_v1';

const isRecord = (value: unknown): value is Record<string, unknown> => (
  Boolean(value) && typeof value === 'object' && !Array.isArray(value)
);

export const createLocalId = (prefix = 'id') => {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return `${prefix}-${crypto.randomUUID()}`;
  }
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
};

const formatClock = (timestamp: number) => {
  try {
    return new Intl.DateTimeFormat('zh-CN', {
      hour: '2-digit',
      minute: '2-digit',
      hour12: false,
    }).format(new Date(timestamp));
  } catch {
    return '';
  }
};

const titleFromContent = (content: string) => {
  const normalized = content.replace(/\s+/g, ' ').trim();
  if (!normalized) return '新对话';
  return normalized.length > 30 ? `${normalized.slice(0, 30)}…` : normalized;
};

const sanitizeCitations = (value: unknown): AiCitation[] => {
  if (!Array.isArray(value)) return [];
  return value
    .filter(isRecord)
    .map((item): AiCitation | null => {
      const title = typeof item.title === 'string' ? item.title.trim() : '';
      if (!title) return null;
      return {
        id: typeof item.id === 'string' ? item.id : undefined,
        title,
        url: typeof item.url === 'string' ? item.url : undefined,
        snippet: typeof item.snippet === 'string' ? item.snippet : undefined,
        source: typeof item.source === 'string' ? item.source : undefined,
      };
    })
    .filter((item): item is AiCitation => Boolean(item));
};

const sanitizeMessage = (value: unknown): LocalConversationMessage | null => {
  if (!isRecord(value)) return null;
  const content = typeof value.content === 'string' ? value.content : '';
  const citations = sanitizeCitations(value.citations);
  if (!content.trim() && !citations.length) return null;
  return {
    id: typeof value.id === 'string' && value.id ? value.id : createLocalId('message'),
    role: value.role === 'user' ? 'user' : 'assistant',
    content,
    createdAt: typeof value.createdAt === 'number' ? value.createdAt : Date.now(),
    citations: citations.length ? citations : undefined,
  };
};

const sanitizeConversation = (value: unknown): LocalConversation | null => {
  if (!isRecord(value)) return null;
  const rawMessages = Array.isArray(value.messages) ? value.messages : [];
  const messages = rawMessages
    .map(sanitizeMessage)
    .filter((item): item is LocalConversationMessage => Boolean(item));
  if (!messages.length) return null;
  const id = typeof value.id === 'string' && value.id ? value.id : createLocalId('conversation');
  const title = typeof value.title === 'string' && value.title.trim()
    ? value.title.trim()
    : titleFromContent(messages.find((item) => item.role === 'user')?.content ?? '');
  const createdAt = typeof value.createdAt === 'number' ? value.createdAt : Date.now();
  const updatedAt = typeof value.updatedAt === 'number' ? value.updatedAt : createdAt;
  return { id, title, createdAt, updatedAt, messages };
};

const sanitizeConversations = (value: unknown): LocalConversation[] => {
  if (!Array.isArray(value)) return [];
  const seen = new Set<string>();
  const result: LocalConversation[] = [];
  for (const item of value) {
    const conversation = sanitizeConversation(item);
    if (!conversation || seen.has(conversation.id)) continue;
    seen.add(conversation.id);
    result.push(conversation);
  }
  return result;
};

const readLegacyConversations = (): LocalConversation[] => {
  try {
    const raw = localStorage.getItem(LEGACY_STORAGE_NAME);
    if (!raw) return [];
    const parsed = JSON.parse(raw) as unknown;
    const rawConversations = Array.isArray(parsed)
      ? parsed
      : isRecord(parsed) && Array.isArray(parsed.conversations)
        ? parsed.conversations
        : [];
    return rawConversations
      .filter(isRecord)
      .map((item): LocalConversation | null => {
        const messages = (Array.isArray(item.messages) ? item.messages : [])
          .filter(isRecord)
          .map((message): LocalConversationMessage | null => {
            const content = typeof message.content === 'string' ? message.content : '';
            const sources = Array.isArray(message.sources) ? message.sources.filter(isRecord) : [];
            const citations = sources
              .map((source, index): AiCitation | null => {
                const title = typeof source.title === 'string' ? source.title : '';
                if (!title) return null;
                return {
                  id: String(source.index ?? index + 1),
                  title,
                  url: typeof source.url === 'string' ? source.url : undefined,
                  snippet: typeof source.snippet === 'string' ? source.snippet : undefined,
                  source: typeof source.type === 'string' ? source.type : undefined,
                };
              })
              .filter((citation): citation is AiCitation => Boolean(citation));
            if (!content.trim() && !citations.length) return null;
            return {
              id: typeof message.id === 'string' && message.id ? message.id : createLocalId('message'),
              role: message.role === 'user' ? 'user' : 'assistant',
              content,
              createdAt: typeof message.createdAt === 'number' ? message.createdAt : Date.now(),
              citations: citations.length ? citations : undefined,
            };
          })
          .filter((message): message is LocalConversationMessage => Boolean(message));
        if (!messages.length) return null;
        const createdAt = typeof item.createdAt === 'number' ? item.createdAt : Date.now();
        const updatedAt = typeof item.updatedAt === 'number' ? item.updatedAt : createdAt;
        const title = typeof item.title === 'string' && item.title.trim()
          ? item.title.trim()
          : titleFromContent(messages.find((message) => message.role === 'user')?.content ?? '');
        return {
          id: typeof item.id === 'string' && item.id ? item.id : createLocalId('conversation'),
          title,
          createdAt,
          updatedAt,
          messages,
        };
      })
      .filter((conversation): conversation is LocalConversation => Boolean(conversation));
  } catch {
    return [];
  }
};

export const getLocalConversations = (): LocalConversation[] => {
  if (typeof window === 'undefined') return [];
  try {
    const raw = localStorage.getItem(STORAGE_NAME);
    if (raw) {
      const parsed = JSON.parse(raw) as unknown;
      const conversations = sanitizeConversations(
        isRecord(parsed) && Array.isArray(parsed.conversations) ? parsed.conversations : parsed,
      );
      if (conversations.length) {
        return conversations.sort((a, b) => b.updatedAt - a.updatedAt);
      }
    }
    const legacy = readLegacyConversations();
    if (legacy.length) {
      const sorted = legacy.sort((a, b) => b.updatedAt - a.updatedAt);
      saveLocalConversations(sorted);
      return sorted;
    }
    return [];
  } catch {
    return [];
  }
};

export const saveLocalConversations = (conversations: LocalConversation[]) => {
  if (typeof window === 'undefined') return;
  try {
    const sorted = [...conversations]
      .filter((item) => item.messages.length > 0)
      .sort((a, b) => b.updatedAt - a.updatedAt)
      .slice(0, 50);
    localStorage.setItem(STORAGE_NAME, JSON.stringify({ conversations: sorted }));
    localStorage.removeItem(LEGACY_STORAGE_NAME);
  } catch {
    // 存储空间不足或隐私模式下忽略
  }
};

export const getLocalConversation = (id: string): LocalConversation | null => (
  getLocalConversations().find((item) => item.id === id) ?? null
);

export const getOrCreateLocalConversation = (id?: string, titleSeed = ''): LocalConversation => {
  const existing = id ? getLocalConversation(id) : null;
  if (existing) return existing;
  const now = Date.now();
  const conversation: LocalConversation = {
    id: id || createLocalId('conversation'),
    title: titleSeed ? titleFromContent(titleSeed) : '新对话',
    createdAt: now,
    updatedAt: now,
    messages: [],
  };
  const list = getLocalConversations();
  saveLocalConversations([conversation, ...list]);
  return conversation;
};

export const saveLocalConversation = (conversation: LocalConversation) => {
  const list = getLocalConversations().filter((item) => item.id !== conversation.id);
  saveLocalConversations([conversation, ...list]);
};

export const renameLocalConversation = (id: string, title: string) => {
  const list = getLocalConversations();
  const target = list.find((item) => item.id === id);
  if (!target) return;
  const normalized = title.replace(/\s+/g, ' ').trim().slice(0, 80);
  if (normalized) {
    target.title = normalized;
    saveLocalConversations(list);
  }
};

export const deleteLocalConversation = (id: string) => {
  saveLocalConversations(getLocalConversations().filter((item) => item.id !== id));
};

const toAiMessage = (message: LocalConversationMessage): AiMessage => ({
  id: message.id,
  role: message.role,
  content: message.content,
  time: formatClock(message.createdAt),
  status: 'complete',
  citations: message.citations?.length ? message.citations : undefined,
});

const toSummary = (conversation: LocalConversation): AiConversationSummary => ({
  id: conversation.id,
  conversationId: conversation.id,
  title: conversation.title || '新对话',
  time: formatClock(conversation.updatedAt),
  updatedAt: conversation.updatedAt,
  taskCount: conversation.messages.filter((item) => item.role === 'user').length,
});

export const buildLocalAiPayload = (conversationId?: string, chatModel = 'NOFRAME AI'): AiPayload => {
  const conversations = getLocalConversations();
  const requested = conversationId ? conversations.find((item) => item.id === conversationId) : null;
  const active = requested ?? conversations[0] ?? null;
  const activeId = active?.id ?? (conversationId || createLocalId('conversation'));
  return {
    persona: {
      name: 'NOFRAME AI 助手',
      title: '站内知识助手',
      portrait: '/media/agent/agent.gif',
      status: '知识与交流',
      description: '帮助你检索站内文章、笔记与作品，梳理问题和知识要点。',
    },
    capabilities: [
      { key: 'content', title: '内容查找', desc: '检索站内文章、笔记与作品' },
      { key: 'learning', title: '知识梳理', desc: '整理问题脉络与知识要点' },
      { key: 'practice', title: '实践复盘', desc: '总结开发过程与经验' },
    ],
    suggestions: [
      { id: 's1', label: '站点技术架构', prompt: 'NOFRAME 的技术架构是怎样的？' },
      { id: 's2', label: '权限设计', prompt: 'NOFRAME 的权限设计是怎么做的？' },
      { id: 's3', label: '最近的学习笔记', prompt: '最近有哪些学习笔记？' },
      { id: 's4', label: '介绍你自己', prompt: '你是什么模型？' },
    ],
    messages: active ? active.messages.map(toAiMessage) : [],
    sources: [],
    insights: [],
    skills: [],
    skillShortcuts: [],
    conversationId: activeId,
    conversations: conversations.map(toSummary),
    model: chatModel,
    models: {
      chat: chatModel,
      multimodal: chatModel,
      vision: chatModel,
    },
    visionEnabled: false,
    metadata: { source: 'noframe-local' },
  };
};

export const titleFromMessage = (content: string) => titleFromContent(content);
