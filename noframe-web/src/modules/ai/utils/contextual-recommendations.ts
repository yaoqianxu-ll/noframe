/*!
 * @author 程序员七七
 * 抖音号：程序员七七
 * 网站：https://chat4j.com
 * 微信：CODER-77
 */

import type { AiMessage, AiRecommendation, AiSuggestion } from '../../../shared/types/ai';

type TopicRule = {
  key: string;
  label: string;
  pattern: RegExp;
  build: (label: string) => Array<{ label: string; prompt: string }>;
};

const topicRules: TopicRule[] = [
  {
    key: 'sleep',
    label: '睡眠',
    pattern: /睡眠|失眠|入睡|早醒|噩梦|睡前|做梦/,
    build: () => [
      {
        label: '帮我排一个今晚的睡前步骤',
        prompt: '根据刚才关于睡眠的讨论，帮我排一份今晚可以照着做的睡前步骤。',
      },
      {
        label: '如果还是睡不着怎么办？',
        prompt: '如果今晚还是睡不着，我应该按什么顺序调整，避免越躺越焦虑？',
      },
    ],
  },
  {
    key: 'relationship',
    label: '关系沟通',
    pattern: /关系|沟通|家人|父母|伴侣|恋爱|同事|边界|冲突|争吵/,
    build: () => [
      {
        label: '帮我把这句话说得更合适',
        prompt: '结合刚才的关系情境，帮我把想表达的话改得清楚、坚定，也不伤害对方。',
      },
      {
        label: '如何设定一个不伤人的边界？',
        prompt: '针对刚才提到的关系问题，我可以怎样设定一个具体又不伤人的边界？',
      },
    ],
  },
  {
    key: 'emotion',
    label: '情绪稳定',
    pattern: /焦虑|压力|情绪|难过|委屈|低落|愤怒|崩溃|内耗|紧张|害怕/,
    build: () => [
      {
        label: '下一次情绪上来时先做什么？',
        prompt: '结合刚才关于情绪的讨论，给我一个情绪上来时可以立刻执行的 3 分钟步骤。',
      },
      {
        label: '帮我把这个方法坚持下来',
        prompt: '根据刚才的情况，帮我把情绪稳定方法拆成今天和本周可以完成的小计划。',
      },
    ],
  },
  {
    key: 'work',
    label: '工作压力',
    pattern: /工作|职场|领导|同事|项目|加班|学习|考试|作业|效率/,
    build: () => [
      {
        label: '帮我拆解当前的压力来源',
        prompt: '根据刚才的工作或学习情境，帮我把压力来源拆成可处理的几类。',
      },
      {
        label: '明天先做哪一件事？',
        prompt: '结合刚才的情况，帮我选出明天最值得先完成的一件小事。',
      },
    ],
  },
  {
    key: 'self',
    label: '持续学习',
    pattern: /自己|自我|成长|价值感|自信|接纳|改变|习惯|目标|意义/,
    build: () => [
      {
        label: '怎样开始一个不费力的练习？',
        prompt: '根据刚才的讨论，帮我设计一个今天就能开始、不会给自己增加负担的小练习。',
      },
      {
        label: '如何判断自己正在变好？',
        prompt: '针对刚才提到的成长目标，我可以用哪些具体信号判断自己正在变好？',
      },
    ],
  },
];

const cleanText = (value: string) => {
  return value
    .replace(/```[\s\S]*?```/g, ' ')
    .replace(/!?(\[[^\]]*\])\([^)]*\)/g, '$1')
    .replace(/[#>*_`~-]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
};

const normalizeRecommendation = (item: AiRecommendation | AiSuggestion, index: number): AiSuggestion | null => {
  const label = typeof item.label === 'string' ? item.label.trim() : '';
  const prompt = typeof item.prompt === 'string' ? item.prompt.trim() : '';
  if (!label || !prompt) return null;

  return {
    id: typeof item.id === 'number' || typeof item.id === 'string' ? item.id : `context-${index}`,
    label,
    prompt,
  };
};

const uniqueSuggestions = (items: AiSuggestion[], limit: number) => {
  const seen = new Set<string>();
  return items.filter((item) => {
    const key = item.prompt.replace(/\s+/g, ' ').trim();
    if (!key || seen.has(key)) return false;
    seen.add(key);
    return true;
  }).slice(0, limit);
};

const latestMessage = (messages: AiMessage[], role: AiMessage['role']) => {
  const latest = [...messages].reverse().find((message) => message.role === role && message.content.trim());
  if (!latest || ['streaming', 'error', 'cancelled'].includes(latest.status ?? '')) return undefined;
  return latest;
};

const fallbackContextSuggestions = (focus: string) => [
  {
    id: 'context-next-step',
    label: '把刚才的分析变成下一步',
    prompt: `结合刚才关于${focus}的分析，帮我拆成一个今天可以完成的下一步。`,
  },
  {
    id: 'context-check-in',
    label: '我可以怎样判断有好转？',
    prompt: `针对刚才提到的${focus}，我可以用哪些具体信号判断自己正在好转？`,
  },
];

/**
 * Build the prompts shown below the composer. Configured questions are the
 * source of truth; contextual prompts are only a fallback for legacy payloads.
 */
export const buildContextualSuggestions = (
  messages: AiMessage[],
  fallback: AiSuggestion[],
  limit = 3,
): AiSuggestion[] => {
  const configuredSuggestions = uniqueSuggestions(
    fallback
      .map((item, index) => normalizeRecommendation(item, index))
      .filter((item): item is AiSuggestion => Boolean(item)),
    limit,
  );
  if (configuredSuggestions.length) return configuredSuggestions;

  const assistant = latestMessage(messages, 'assistant');
  if (!assistant) {
    const hasConversation = messages.some((message) => message.role === 'user' && message.content.trim());
    return hasConversation ? [] : fallback.slice(0, limit);
  }

  const user = latestMessage(messages, 'user');
  const context = cleanText([user?.content, assistant.content].filter(Boolean).join(' '));
  const topic = topicRules.find((rule) => rule.pattern.test(context));
  const focus = topic?.label || cleanText(user?.content || assistant.content).slice(0, 16) || '刚才的内容';
  const derived = topic?.build(focus) ?? fallbackContextSuggestions(focus);
  const serverRecommendations = (assistant.recommendations ?? [])
    .map((item, index) => normalizeRecommendation(item, index))
    .filter((item): item is AiSuggestion => Boolean(item));
  const localRecommendations = derived
    .map((item, index) => normalizeRecommendation({ ...item, id: `context-${topic?.key || 'general'}-${index}` }, index))
    .filter((item): item is AiSuggestion => Boolean(item));

  return uniqueSuggestions([...serverRecommendations, ...localRecommendations], limit);
};
