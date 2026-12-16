<!--
@author 程序员七七
抖音号：程序员七七
网站：https://chat4j.com
微信：CODER-77
-->

<script setup lang="ts">
import {
  ArrowDown,
  ArrowUp,
  BookOpen,
  Box,
  BrainCircuit,
  CheckCircle2,
  ChevronLeft,
  CircleAlert,
  CircleDot,
  ChevronDown,
  ExternalLink,
  House,
  Image,
  Lightbulb,
  MessageCircle,
  Mic,
  MoreHorizontal,
  NotebookPen,
  Plus,
  Paperclip,
  PhoneCall,
  Copy,
  RefreshCw,
  SlidersHorizontal,
  Square,
  Sparkles,
  Volume2,
  UsersRound,
  Wrench,
  X,
} from 'lucide-vue-next';
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { RouterLink } from 'vue-router';

import { uploadImageToOss } from '@/shared/api/upload.api';
import { isAiInteractionDemoEnabled } from '@/shared/api/ai.api';
import { getAiSkillShortcuts } from '@/shared/api/skill.api';
import SkillManager from '@/modules/ai/components/SkillManager.vue';
import AgentInteractionCard from '@/modules/ai/components/AgentInteractionCard.vue';
import { buildContextualSuggestions } from '@/modules/ai/utils/contextual-recommendations';
import AiMessageRenderer from '@/modules/ai/components/AiMessageRenderer.vue';
import {
  filterSkillShortcuts,
  normalizeSkillShortcut,
  normalizeSkillShortcuts,
  parseSkillShortcutDraft,
} from '@/modules/ai/utils/skill-shortcut';
import { useAiAuth } from '@/modules/ai/composables/useAiAuth';
import { useAiPresence } from '@/modules/ai/composables/useAiPresence';
import { useAiStore } from '@/stores/ai.store';
import { getPastedImageFiles, getPastedText, insertTextAtTextareaCursor } from '@/shared/utils/clipboard';
import { createImeCompositionGuard } from '@/shared/utils/ime-composition';
import type { AiAskOptions, AiInteractionRequest, AiMessage, AiPayload, AiSkill, AiSkillShortcut } from '@/shared/types/ai';

const agentQuickNavItems = [
  { key: 'home', label: '首页', to: '/', icon: House },
  { key: 'journal', label: '文章', to: '/journal', icon: BookOpen },
  { key: 'notes', label: '笔记', to: '/notes', icon: UsersRound },
] as const;

const props = defineProps<{
  payload: AiPayload;
  sending: boolean;
  loadingConversation?: boolean;
}>();

const emit = defineEmits<{
  ask: [content: string, imageUrls?: string[], options?: AiAskOptions];
  newConversation: [];
  selectConversation: [conversationId: string];
  stop: [];
  interactionSubmit: [request: AiInteractionRequest, value: unknown];
  interactionCancel: [request: AiInteractionRequest];
}>();

const aiStore = useAiStore();
const { presenceLabel } = useAiPresence();

const draft = ref('');
const imageInput = ref<HTMLInputElement | null>(null);
const imageUrls = ref<string[]>([]);
const previewImageUrl = ref('');
const uploadingImages = ref(false);
const uploadError = ref('');
const thinkingEnabled = ref(true);
const composerNotice = ref('');
const composerIme = createImeCompositionGuard();
const skillShortcutPool = ref<AiSkillShortcut[]>(normalizeSkillShortcuts(props.payload.skillShortcuts));
const selectedSkillShortcut = ref<AiSkillShortcut | null>(null);
const skillShortcutPanelOpen = ref(false);
const skillShortcutQuery = ref('');
const skillShortcutLoading = ref(false);
const skillShortcutActiveIndex = ref(0);
const skillShortcutHint = ref('');
let pendingComposerSubmit: number | null = null;
let pendingSkillShortcutFetch: number | null = null;
let skillShortcutFetchSeq = 0;

onBeforeUnmount(() => {
  if (pendingComposerSubmit === null) return;
  window.clearTimeout(pendingComposerSubmit);
  pendingComposerSubmit = null;
  if (pendingSkillShortcutFetch !== null) {
    window.clearTimeout(pendingSkillShortcutFetch);
    pendingSkillShortcutFetch = null;
  }
});
const activeMode = ref<'text' | 'voice'>('text');
const conversationStarted = ref(props.payload.messages.length > 0);
const messagesRef = ref<HTMLElement | null>(null);
const composerInput = ref<HTMLTextAreaElement | null>(null);
const traceOpen = ref<Record<string, boolean>>({});
const showJumpToLatest = ref(false);
const showSkillsSheet = ref(false);
const humanVideoSrc = '/assets/home/banner/healing-guide.mp4';
const humanPoster = '/assets/home/banner/healing-guide-poster.jpg';
const humanGifSrc = '/media/agent/agent.gif';
const aiAgentAvatar = '/assets/home/avatar/ai-agent.png';
const voiceBars = [20, 32, 24, 42, 36, 40, 34, 48, 30, 54, 38, 28, 50, 26, 36, 24];
const { displayUserName, displayUserAvatar, ensureAuthenticated } = useAiAuth();
const fastModelLabel = computed(() => props.payload.models?.chat || props.payload.model || 'DeepSeek');
const reasoningModelLabel = computed(() => props.payload.models?.reasoning || fastModelLabel.value);
const chatModelLabel = computed(() => (thinkingEnabled.value ? reasoningModelLabel.value : fastModelLabel.value));
const multimodalModelLabel = computed(() => props.payload.models?.multimodal || 'Qwen multimodal');
const visionModelLabel = computed(() => props.payload.models?.vision || 'Qwen Vision');
const skillShortcutSuggestions = computed(() => filterSkillShortcuts(skillShortcutPool.value, skillShortcutQuery.value).slice(0, 8));
const highlightedSkillShortcut = computed(() => skillShortcutSuggestions.value[skillShortcutActiveIndex.value] ?? skillShortcutSuggestions.value[0] ?? null);
const visibleMessages = computed(() => {
  if (!conversationStarted.value) return [];
  return props.payload.messages;
});

const hasStreamingAssistant = computed(() => visibleMessages.value.some((message) => message.role === 'assistant' && (message.status === 'streaming' || message.status === 'pending')));
const hasPendingInteraction = computed(() => visibleMessages.value.some((message) => message.interactions?.some((interaction) => !interaction.status || interaction.status === 'pending')));
const contextualSuggestions = computed(() => {
  if (props.sending || hasStreamingAssistant.value || hasPendingInteraction.value) return [];
  return buildContextualSuggestions(props.payload.messages, props.payload.suggestions);
});

const traceKey = (messageId: string | number) => String(messageId);

const isTraceOpen = (message: { id: string | number; status?: string }) => {
  const saved = traceOpen.value[traceKey(message.id)];
  return saved ?? (message.status === 'streaming' && !(message as { content?: string }).content);
};

const rememberTraceIntent = (messageId: string | number, event: Event) => {
  const summary = event.currentTarget as HTMLElement | null;
  const details = summary?.closest('details');
  if (details instanceof HTMLDetailsElement) {
    traceOpen.value[traceKey(messageId)] = !details.open;
  }
};

const syncSkillShortcutState = (value: string) => {
  const parsed = parseSkillShortcutDraft(value);
  skillShortcutQuery.value = parsed.active ? parsed.query : '';
  skillShortcutPanelOpen.value = parsed.active;
  skillShortcutActiveIndex.value = 0;
  if (!parsed.active && pendingSkillShortcutFetch !== null) {
    window.clearTimeout(pendingSkillShortcutFetch);
    pendingSkillShortcutFetch = null;
  }
  if (!parsed.active) return;

  if (pendingSkillShortcutFetch !== null) {
    window.clearTimeout(pendingSkillShortcutFetch);
  }
  pendingSkillShortcutFetch = window.setTimeout(() => {
    const requestSeq = ++skillShortcutFetchSeq;
    skillShortcutLoading.value = true;
    void getAiSkillShortcuts(parsed.query, 8)
      .then((response) => {
        if (requestSeq !== skillShortcutFetchSeq) return;
        const shortcuts = normalizeSkillShortcuts(response.data);
        if (shortcuts.length) {
          skillShortcutPool.value = shortcuts;
        }
      })
      .catch(() => {
        if (requestSeq !== skillShortcutFetchSeq) return;
        skillShortcutPool.value = normalizeSkillShortcuts(props.payload.skillShortcuts);
      })
      .finally(() => {
        if (requestSeq === skillShortcutFetchSeq) {
          skillShortcutLoading.value = false;
        }
      });
  }, 180);
};

const pickSkillShortcut = (skill: AiSkillShortcut) => {
  const normalized = normalizeSkillShortcut(skill);
  if (!normalized) return;
  selectedSkillShortcut.value = normalized;
  const parsed = parseSkillShortcutDraft(draft.value);
  draft.value = parsed.active ? parsed.remainder : draft.value;
  skillShortcutPanelOpen.value = false;
  skillShortcutQuery.value = '';
  skillShortcutActiveIndex.value = 0;
  skillShortcutHint.value = `已选技能：${normalized.name}`;
  void nextTick(() => composerInput.value?.focus());
};

const clearSelectedSkillShortcut = () => {
  selectedSkillShortcut.value = null;
  skillShortcutHint.value = '';
};

const resetComposerSkillState = () => {
  clearSelectedSkillShortcut();
  skillShortcutPanelOpen.value = false;
  skillShortcutQuery.value = '';
  skillShortcutActiveIndex.value = 0;
  if (pendingSkillShortcutFetch !== null) {
    window.clearTimeout(pendingSkillShortcutFetch);
    pendingSkillShortcutFetch = null;
  }
};

const messageSkillName = (message: AiMessage) => {
  const value = message.metadata?.selectedSkill;
  return typeof value === 'string' ? value.trim() : '';
};

const useSkillFromManager = (skill: AiSkill) => {
  const normalized = normalizeSkillShortcut({
    ...skill,
    source: skill.scope === 'user' ? 'user' : 'system',
    command: `/${skill.name}`,
    installed: skill.scope === 'user',
    keyword: skill.name,
  });
  if (!normalized) return;
  showSkillsSheet.value = false;
  activeMode.value = 'text';
  selectedSkillShortcut.value = normalized;
  skillShortcutPanelOpen.value = false;
  skillShortcutQuery.value = '';
  skillShortcutActiveIndex.value = 0;
  skillShortcutHint.value = `已选技能：${normalized.name}`;
  void nextTick(() => composerInput.value?.focus());
};

const sendMessage = async (content: string, attachments: string[] = [], options: AiAskOptions = {}) => {
  if (!isAiInteractionDemoEnabled(content) && !(await ensureAuthenticated())) return false;

  conversationStarted.value = true;
  emit('ask', content, attachments, {
    thinking: options.thinking ?? thinkingEnabled.value,
    skill: options.skill,
  });
  return true;
};

const submit = async () => {
  const content = draft.value.trim();
  const skill = selectedSkillShortcut.value;
  const messageContent = content || skill?.command || '';
  if ((!messageContent && !imageUrls.value.length) || props.sending || uploadingImages.value) return;

  const sent = await sendMessage(messageContent || '请识别图片中的关键信息。', imageUrls.value.slice(), {
    thinking: thinkingEnabled.value,
    skill: skill
      ? {
          selectedSkill: skill,
          skillQuery: content,
        }
      : undefined,
  });
  if (!sent) return;

  draft.value = '';
  imageUrls.value = [];
  uploadError.value = '';
  resetComposerSkillState();
  void nextTick(autoSizeComposer);
};

const autoSizeComposer = () => {
  const input = composerInput.value;
  if (!input) return;
  input.style.height = 'auto';
  input.style.height = `${Math.min(input.scrollHeight, 96)}px`;
};

const showNotice = (message: string) => {
  composerNotice.value = message;
  window.setTimeout(() => {
    if (composerNotice.value === message) composerNotice.value = '';
  }, 2200);
};

const openImagePicker = () => imageInput.value?.click();

const openImagePreview = (imageUrl: string) => {
  previewImageUrl.value = imageUrl;
};

const closeImagePreview = () => {
  previewImageUrl.value = '';
};

const removeImage = (index: number) => {
  const removedUrl = imageUrls.value[index];
  imageUrls.value = imageUrls.value.filter((_, itemIndex) => itemIndex !== index);
  if (removedUrl && removedUrl === previewImageUrl.value) closeImagePreview();
};

const uploadImageFiles = async (files: File[]) => {
  const available = Math.max(0, 4 - imageUrls.value.length);
  const imageFiles = files.filter((file) => file.type.startsWith('image/')).slice(0, available);
  if (!imageFiles.length) {
    if (!available) uploadError.value = '最多同时附加 4 张图片';
    return;
  }

  if (!(await ensureAuthenticated())) return;

  uploadingImages.value = true;
  uploadError.value = '';
  try {
    const uploaded = await Promise.all(imageFiles.map((file) => uploadImageToOss(file, 'agent')));
    imageUrls.value.push(...uploaded.map((item) => item.data.resourceUrl));
  } catch (error) {
    uploadError.value = error instanceof Error ? error.message : '图片上传失败，请稍后重试';
  } finally {
    uploadingImages.value = false;
  }
};

const uploadImages = async (event: Event) => {
  const input = event.target as HTMLInputElement;
  const files = Array.from(input.files ?? []);
  input.value = '';
  await uploadImageFiles(files);
};

const handleComposerPaste = async (event: ClipboardEvent) => {
  const imageFiles = getPastedImageFiles(event);
  if (!imageFiles.length) return;

  event.preventDefault();
  const pastedText = getPastedText(event);
  if (pastedText && composerInput.value) {
    insertTextAtTextareaCursor(composerInput.value, pastedText);
  }

  await uploadImageFiles(imageFiles);
};

const handleComposerCompositionStart = () => {
  composerIme.start();
};

const handleComposerCompositionEnd = () => {
  composerIme.end();
};

const handleComposerKeydown = (event: KeyboardEvent) => {
  if (event.isComposing || event.keyCode === 229) return;

  if (skillShortcutPanelOpen.value) {
    if (event.key === 'ArrowDown') {
      event.preventDefault();
      if (skillShortcutSuggestions.value.length) {
        skillShortcutActiveIndex.value = (skillShortcutActiveIndex.value + 1) % skillShortcutSuggestions.value.length;
      }
      return;
    }
    if (event.key === 'ArrowUp') {
      event.preventDefault();
      if (skillShortcutSuggestions.value.length) {
        skillShortcutActiveIndex.value = (skillShortcutActiveIndex.value - 1 + skillShortcutSuggestions.value.length) % skillShortcutSuggestions.value.length;
      }
      return;
    }
    if (event.key === 'Escape') {
      event.preventDefault();
      skillShortcutPanelOpen.value = false;
      skillShortcutQuery.value = '';
      return;
    }
    if (event.key === 'Enter' && !event.shiftKey && !event.ctrlKey && !event.altKey && !event.metaKey) {
      const chosen = highlightedSkillShortcut.value;
      if (chosen) {
        event.preventDefault();
        pickSkillShortcut(chosen);
        return;
      }
    }
  }

  if (event.key !== 'Enter' || event.shiftKey || event.ctrlKey || event.altKey || event.metaKey) return;

  event.preventDefault();
  void submit();
};

const usePrompt = (prompt: string) => {
  draft.value = prompt;
  resetComposerSkillState();
  void nextTick(() => composerInput.value?.focus());
};

watch(
  () => draft.value,
  (value) => {
    syncSkillShortcutState(value);
  },
);

watch(
  () => props.payload.skillShortcuts,
  (skills) => {
    skillShortcutPool.value = normalizeSkillShortcuts(skills);
  },
  { immediate: true },
);

const processLabel = (kind: string) => {
  if (kind === 'reasoning') return '推理';
  if (kind === 'tool') return '工具';
  if (kind === 'retrieval') return '知识检索';
  if (kind === 'routing') return '路由决策';
  if (kind === 'vision') return '图像识别';
  if (kind === 'citation') return '参考资料';
  if (kind === 'recommendation') return '推荐话术';
  return '过程';
};

const processStatusLabel = (status: string) => {
  if (status === 'running') return '进行中';
  if (status === 'complete') return '已完成';
  if (status === 'error') return '失败';
  return '等待中';
};

const recommendationHeading = (message: AiPayload['messages'][number]) => {
  if (message.recommendationHeading) return message.recommendationHeading;
  const text = [message.content, ...(message.recommendations ?? []).map((item) => `${item.label} ${item.prompt}`)].join(' ');
  if (/(焦虑|压力|情绪|难过|委屈|睡眠|失眠)/.test(text)) return '照顾好当下';
  if (/(课程|学习|练习|计划|步骤|方案)/.test(text)) return '下一步可以这样做';
  if (/(关系|沟通|家人|伴侣|同事)/.test(text)) return '把这件事再往前聊聊';
  return '你可能还想了解';
};

const switchToVoice = () => {
  activeMode.value = 'voice';
};

const switchToText = () => {
  activeMode.value = 'text';
};

const scrollMessagesToBottom = async () => {
  await nextTick();
  const scroller = messagesRef.value;

  if (!scroller) return;
  scroller.scrollTop = scroller.scrollHeight;
  showJumpToLatest.value = false;
};

const handleMessagesScroll = () => {
  const scroller = messagesRef.value;
  if (!scroller) return;
  showJumpToLatest.value = scroller.scrollHeight - scroller.scrollTop - scroller.clientHeight > 96;
};

const newConversation = () => {
  conversationStarted.value = false;
  draft.value = '';
  showJumpToLatest.value = false;
  resetComposerSkillState();
  emit('newConversation');
};

const openMemory = () => {
  showSkillsSheet.value = false;
  aiStore.openMemoryPanel();
};

const openDistill = () => {
  showSkillsSheet.value = false;
  if (!conversationStarted.value || !props.payload.conversationId) {
    showNotice('先完成一段对话，再整理为草稿');
    return;
  }
  aiStore.openDistillDialog(props.payload.conversationId);
};

const selectHistoryConversation = (conversationId: string) => {
  showSkillsSheet.value = false;
  if (props.loadingConversation) return;
  if (conversationId === props.payload.conversationId) {
    conversationStarted.value = props.payload.messages.length > 0;
    return;
  }
  emit('selectConversation', conversationId);
};

const historyRunLabel = (conversationId: string) => {
  const run = aiStore.runStatusFor(conversationId);
  if (!run) return '';
  if (run.status === 'queued') {
    return run.position > 0 ? `排队 #${run.position}` : '排队中';
  }
  return '进行中';
};

const queueMessageLabel = (message: AiMessage) => {
  const position = Number((message.metadata as Record<string, unknown> | undefined)?.queuePosition);
  return Number.isFinite(position) && position > 0
    ? `排队等待中 · 当前第 ${position} 位`
    : '排队等待中 · 等待可用会话槽位';
};

const historyItems = computed(() => {
  const base = (Array.isArray(props.payload.conversations) ? props.payload.conversations : [])
    .map((item) => ({
      id: String(item.id ?? item.conversationId ?? ''),
      conversationId: String(item.conversationId ?? item.id ?? ''),
      title: item.title || '新对话',
      time: item.time || '刚刚',
    }))
    .filter((item) => item.id);
  const knownIds = new Set(base.map((item) => item.id));
  const knownConversationIds = new Set(base.map((item) => item.conversationId).filter(Boolean));
  const liveItems: Array<{ id: string; conversationId: string; title: string; time: string }> = [];
  for (const run of Object.values(aiStore.conversationRuns)) {
    if (knownIds.has(run.key)) continue;
    if (run.conversationId && (knownIds.has(run.conversationId) || knownConversationIds.has(run.conversationId))) continue;
    const itemId = run.conversationId || run.key;
    liveItems.push({
      id: itemId,
      conversationId: itemId,
      title: run.title || '新对话',
      time: '刚刚',
    });
  }
  return [...liveItems, ...base];
});

const copyMessage = async (content: string) => {
  if (!content || !navigator.clipboard) return;
  await navigator.clipboard.writeText(content);
};

const retryMessage = (messageId: string | number) => {
  const message = props.payload.messages.find((item) => item.id === messageId);
  const source = message?.taskId
    ? props.payload.messages.find((item) => item.role === 'user' && item.taskId === message.taskId)
    : undefined;
  if (!source?.content && !source?.imageUrls?.length) return;
  void sendMessage(source.content || '请识别图片中的关键信息。', source.imageUrls ?? []);
};

const submitInteraction = (message: AiMessage, request: AiInteractionRequest, value: unknown) => {
  emit('interactionSubmit', { ...request, taskId: request.taskId || message.taskId, conversationId: request.conversationId || props.payload.conversationId }, value);
};

const cancelInteraction = (message: AiMessage, request: AiInteractionRequest) => {
  emit('interactionCancel', { ...request, taskId: request.taskId || message.taskId, conversationId: request.conversationId || props.payload.conversationId });
};

watch(
  () => [visibleMessages.value.length, props.sending, activeMode.value, conversationStarted.value, visibleMessages.value.map((message) => `${message.id}:${message.content.length}:${message.process?.length ?? 0}`).join('|')],
  () => {
    if (activeMode.value !== 'text' || !conversationStarted.value) return;
    const scroller = messagesRef.value;
    const distance = scroller ? scroller.scrollHeight - scroller.scrollTop - scroller.clientHeight : 0;
    if (!showJumpToLatest.value && distance <= 120) {
      void scrollMessagesToBottom();
    } else if (distance > 120) {
      showJumpToLatest.value = true;
    }
  },
  { flush: 'post' },
);

watch(
  () => props.payload.messages.length,
  (length) => {
    conversationStarted.value = length > 0;
  },
);

const goBack = () => {
  if (window.history.length > 1) {
    window.history.back();
    return;
  }

  window.location.href = '/';
};

// 刷新页面恢复历史会话后，直接定位到最后一条消息。
onMounted(() => {
  const scrollInitialToBottom = () => {
    if (!conversationStarted.value || activeMode.value !== 'text') return;
    void scrollMessagesToBottom();
  };
  scrollInitialToBottom();
  window.setTimeout(scrollInitialToBottom, 120);
  window.setTimeout(scrollInitialToBottom, 420);
});
</script>

<template>
  <section class="ai-mobile-page ai-page__mobile" :class="`ai-mobile-page--${activeMode}`" aria-label="NOFRAME AI 助手移动端">
    <div class="mobile-scale-stage">
      <header class="mobile-header">
        <div class="mobile-header__left">
          <button type="button" aria-label="返回" @click="goBack">
            <ChevronLeft :size="20" :stroke-width="2.3" />
          </button>
          <button type="button" aria-label="新建对话" title="新建对话" @click="newConversation">
            <Plus :size="20" :stroke-width="2.3" />
          </button>
          <button type="button" aria-label="打开快捷入口" :aria-expanded="showSkillsSheet" @click="showSkillsSheet = true">
            <MoreHorizontal :size="20" :stroke-width="2.3" />
          </button>
        </div>
        <div class="mobile-header__title">
          <strong>{{ payload.persona.name }}</strong>
          <span>{{ activeMode === 'voice' ? '语音通话中' : presenceLabel }}</span>
        </div>
        <div class="mobile-header__spacer" aria-hidden="true" />
      </header>

      <div v-if="showSkillsSheet" class="mobile-skills-overlay" role="presentation" @click.self="showSkillsSheet = false">
        <section class="mobile-skills-sheet" role="dialog" aria-modal="true" aria-label="Agent 快捷入口与技能管理">
          <button class="mobile-skills-sheet__close" type="button" aria-label="关闭快捷入口" @click="showSkillsSheet = false">
            <X :size="28" />
          </button>
          <div class="mobile-quick-nav__section">
            <h2>快捷入口</h2>
            <nav class="mobile-quick-nav" aria-label="快捷入口">
              <RouterLink
                v-for="item in agentQuickNavItems"
                :key="item.key"
                class="mobile-quick-nav__link"
                :to="item.to"
                @click="showSkillsSheet = false"
              >
                <component :is="item.icon" :size="18" :stroke-width="2" aria-hidden="true" />
                <span>{{ item.label }}</span>
              </RouterLink>
            </nav>
          </div>
          <div class="mobile-skills__section mobile-history-section">
            <h2>对话历史</h2>
            <div v-if="historyItems.length" class="mobile-history-list">
              <button
                v-for="item in historyItems"
                :key="item.id"
                type="button"
                :class="{ active: item.id === payload.conversationId || (!payload.conversationId && item.id === aiStore.currentConversationKey) }"
                :disabled="loadingConversation"
                @click="selectHistoryConversation(item.id)"
              >
                <strong>{{ item.title || '新对话' }}</strong>
                <span>
                  {{ item.time || '刚刚' }}
                  <em
                    v-if="historyRunLabel(item.id)"
                    class="mobile-history-run"
                    :class="{ 'mobile-history-run--queued': aiStore.runStatusFor(item.id)?.status === 'queued' }"
                  >
                    {{ historyRunLabel(item.id) }}
                  </em>
                </span>
              </button>
            </div>
            <p v-else class="mobile-history-empty">暂无历史对话</p>
          </div>
          <div class="mobile-skills__section">
            <h2>技能管理</h2>
            <SkillManager compact :initial-skills="payload.skills" @use="useSkillFromManager" />
          </div>
          <div class="mobile-skills__section mobile-memory-actions">
            <h2>记忆与沉淀</h2>
            <div>
              <button type="button" @click="openMemory">
                <BrainCircuit :size="17" />
                <span>
                  <strong>长期记忆</strong>
                  <small>查看、编辑或删除跨会话偏好</small>
                </span>
              </button>
              <button type="button" @click="openDistill">
                <NotebookPen :size="17" />
                <span>
                  <strong>沉淀当前对话</strong>
                  <small>整理成笔记或文章草稿</small>
                </span>
              </button>
            </div>
          </div>
        </section>
      </div>

      <main
        v-if="activeMode === 'text'"
        class="mobile-chat-view"
        :class="{ 'mobile-chat-view--empty': !conversationStarted, 'mobile-chat-view--active': conversationStarted }"
        aria-label="文字对话"
      >
        <section v-if="!conversationStarted" class="mobile-welcome" aria-label="数字人助手介绍">
          <div class="mobile-welcome__visual">
            <img :src="payload.persona.portrait || humanGifSrc" alt="" />
          </div>
          <div class="mobile-welcome__copy">
            <span class="mobile-welcome__eyebrow">NOFRAME AI 助手 · 站内知识</span>
            <h1>从一个问题开始</h1>
            <p>检索站内文章与笔记，梳理知识要点，交流实践经验</p>
          </div>
        </section>

        <section v-if="conversationStarted" ref="messagesRef" class="mobile-messages" @scroll="handleMessagesScroll">
          <article
            v-for="message in visibleMessages"
            :key="message.id"
            class="mobile-message"
            :class="`mobile-message--${message.role}`"
          >
            <img v-if="message.role === 'assistant'" class="chat-message__avatar chat-message__avatar--assistant" :src="aiAgentAvatar" :alt="payload.persona.name" />
            <div
              class="mobile-message__body"
              :class="{
                'mobile-message__body--user': message.role === 'user',
                'mobile-message__body--has-process': message.role === 'assistant' && Boolean(message.process?.length),
              }"
            >
              <div
                v-if="message.role === 'user' && messageSkillName(message)"
                class="mobile-message__skill"
                :title="`本轮已启用技能：${messageSkillName(message)}`"
              >
                <Wrench :size="11" :stroke-width="2.2" />
                <span>{{ messageSkillName(message) }}</span>
              </div>
              <div v-if="message.role === 'user' && message.imageUrls?.length" class="mobile-message__images" aria-label="消息图片">
                <button
                  v-for="imageUrl in message.imageUrls"
                  :key="imageUrl"
                  class="mobile-message__image-preview"
                  type="button"
                  aria-label="放大查看图片"
                  @click="openImagePreview(imageUrl)"
                >
                  <img :src="imageUrl" alt="用户上传的图片" />
                </button>
              </div>
              <details
                v-if="message.role === 'assistant' && message.process?.length"
                class="mobile-agent-trace"
                :open="isTraceOpen(message)"
              >
                <summary @click="rememberTraceIntent(message.id, $event)">
                  <span><Lightbulb class="mobile-agent-trace__summary-icon" :size="15" :stroke-width="1.8" />思考过程</span>
                  <small>{{ message.process.length }} 步 <ChevronDown :size="14" /></small>
                </summary>
                <div class="mobile-agent-trace__list">
                  <div v-for="step in message.process" :key="step.id" class="mobile-agent-trace__item" :class="`mobile-agent-trace__item--${step.status}`">
                    <CheckCircle2 v-if="step.status === 'complete'" :size="14" class="mobile-agent-trace__done" />
                    <CircleAlert v-else-if="step.status === 'error'" :size="14" class="mobile-agent-trace__error" />
                    <span v-else class="mobile-agent-trace__spinner" />
                    <div>
                      <strong>{{ processLabel(step.kind) }} · {{ step.title }}</strong>
                      <span>{{ processStatusLabel(step.status) }}<template v-if="step.detail"> · {{ step.detail }}</template></span>
                    </div>
                  </div>
                </div>
              </details>
              <div
                v-if="message.content || message.blocks?.length"
                class="mobile-message__content"
                :class="{ 'mobile-message__content--streaming': message.role === 'assistant' && message.status === 'streaming' }"
              >
                <AiMessageRenderer
                  :message="message"
                  :streaming="message.role === 'assistant' && message.status === 'streaming'"
                />
              </div>
              <div v-if="message.role === 'assistant' && (message.status === 'streaming' || message.status === 'pending') && !message.content && !message.blocks?.length" class="mobile-message__status">
                <CircleDot :size="15" />
                {{ message.status === 'pending' ? queueMessageLabel(message) : '正在组织回复' }}
              </div>
              <div v-if="message.role === 'assistant' && message.citations?.length" class="mobile-agent-citations" aria-label="参考资料">
                <span>参考资料</span>
                <a v-for="citation in message.citations" :key="citation.id ?? citation.title" :href="citation.url || undefined" target="_blank" rel="noreferrer">
                  {{ citation.title }} <ExternalLink v-if="citation.url" :size="12" />
                </a>
              </div>
              <div v-if="message.role === 'assistant' && message.recommendations?.length" class="mobile-agent-recommendations" aria-label="推荐话术">
                <span><Sparkles :size="13" /> {{ recommendationHeading(message) }}</span>
                <button v-for="recommendation in message.recommendations" :key="recommendation.id ?? recommendation.prompt" type="button" @click="usePrompt(recommendation.prompt)">
                  {{ recommendation.label }}
                </button>
              </div>
              <template v-for="interaction in message.interactions || []" :key="interaction.id">
                <AgentInteractionCard
                  v-if="!interaction.status || interaction.status === 'pending'"
                  :request="interaction"
                  surface="mobile"
                  :disabled="Boolean(interaction.status && interaction.status !== 'pending')"
                  @submit="submitInteraction(message, interaction, $event)"
                  @cancel="cancelInteraction(message, interaction)"
                />
              </template>
              <div v-if="message.role === 'assistant' && (message.taskId || message.logId)" class="mobile-message__trace-id">
                <span v-if="message.taskId">任务 {{ message.taskId.slice(-10) }}</span>
                <span v-if="message.logId">日志 {{ message.logId.slice(-10) }}</span>
              </div>
              <div v-if="message.error" class="mobile-message__error" role="alert">
                <CircleAlert :size="14" /> {{ message.error }}
              </div>
              <div v-if="message.role === 'assistant' && message.status !== 'streaming' && message.status !== 'waiting' && message.status !== 'pending'" class="mobile-message__actions" aria-label="消息操作">
                <button type="button" aria-label="复制回答" title="复制回答" @click="copyMessage(message.content)"><Copy :size="14" /></button>
                <button type="button" aria-label="重新生成" title="重新生成" @click="retryMessage(message.id)"><RefreshCw :size="14" /></button>
                <button type="button" aria-label="沉淀为草稿" title="沉淀为草稿" @click="openDistill"><NotebookPen :size="14" /></button>
              </div>
            </div>
            <time class="mobile-message__time">{{ message.time }}</time>
            <img v-if="message.role === 'user'" class="chat-message__avatar chat-message__avatar--user" :src="displayUserAvatar" :alt="displayUserName" />
          </article>

          <article v-if="sending && !hasStreamingAssistant && !hasPendingInteraction" class="mobile-message mobile-message--assistant">
            <img class="chat-message__avatar chat-message__avatar--assistant" :src="aiAgentAvatar" :alt="payload.persona.name" />
            <div class="mobile-message__body mobile-message__body--typing">
              <span />
              <span />
              <span />
            </div>
          </article>

        </section>

      <footer class="mobile-input-area" aria-label="对话输入区">
        <button v-if="showJumpToLatest" class="mobile-jump-to-latest" type="button" aria-label="回到底部" title="回到底部" @click="scrollMessagesToBottom">
          <ArrowDown :size="17" />
        </button>
        <section v-if="contextualSuggestions.length" class="mobile-prompts" aria-label="基于当前对话的推荐问题">
          <button v-for="item in contextualSuggestions" :key="item.id" type="button" @click="usePrompt(item.prompt)">
            {{ item.label }}
          </button>
        </section>

        <form class="mobile-composer" @submit.prevent="submit">
          <input ref="imageInput" class="visually-hidden" type="file" accept="image/*" multiple @change="uploadImages" />
          <div v-if="imageUrls.length" class="mobile-composer__attachments" aria-label="待发送图片">
            <div v-for="(imageUrl, imageIndex) in imageUrls" :key="imageUrl" class="mobile-composer__attachment">
              <button
                class="mobile-composer__attachment-preview"
                type="button"
                aria-label="放大查看图片"
                @click="openImagePreview(imageUrl)"
              >
                <img :src="imageUrl" alt="待发送图片" />
              </button>
              <button
                class="mobile-composer__attachment-remove"
                type="button"
                aria-label="删除图片"
                @click="removeImage(imageIndex)"
              >
                <X :size="11" :stroke-width="2.2" />
              </button>
            </div>
          </div>
          <p v-if="uploadError" class="mobile-composer__upload-error">{{ uploadError }}</p>
          <p v-if="composerNotice" class="mobile-composer__notice">{{ composerNotice }}</p>
          <div v-if="selectedSkillShortcut" class="mobile-composer__skill-selection" aria-label="已选技能">
            <span class="mobile-composer__skill-selection-label">已选技能</span>
            <span class="mobile-composer__skill-selection-chip">
              <Wrench :size="13" :stroke-width="2" />
              {{ selectedSkillShortcut.name }}
            </span>
            <button type="button" class="mobile-composer__skill-selection-clear" aria-label="移除已选技能" @click="clearSelectedSkillShortcut">
              <X :size="11" :stroke-width="2.2" />
            </button>
          </div>
          <p v-if="skillShortcutHint" class="mobile-composer__skill-hint">{{ skillShortcutHint }}</p>
          <div v-if="skillShortcutPanelOpen" class="mobile-composer__skill-panel" role="listbox" aria-label="技能快捷选择">
            <div class="mobile-composer__skill-panel-head">
              <strong>选择技能</strong>
              <span>{{ skillShortcutQuery || '全部' }}</span>
            </div>
            <p v-if="skillShortcutLoading" class="mobile-composer__skill-panel-empty">正在联想技能…</p>
            <template v-else>
              <button
                v-for="(skill, index) in skillShortcutSuggestions"
                :key="skill.id"
                type="button"
                class="mobile-composer__skill-panel-item"
                :class="{ 'mobile-composer__skill-panel-item--active': index === skillShortcutActiveIndex }"
                @mousedown.prevent
                @click="pickSkillShortcut(skill)"
              >
                <span class="mobile-composer__skill-panel-item-main">
                  <strong>{{ skill.name }}</strong>
                  <small>{{ skill.description || skill.command }}</small>
                </span>
                <em>{{ skill.installed ? '用户安装' : '系统技能' }}</em>
              </button>
              <p v-if="!skillShortcutSuggestions.length" class="mobile-composer__skill-panel-empty">没有匹配的技能</p>
            </template>
          </div>
          <div class="mobile-composer__field">
            <textarea
              ref="composerInput"
              v-model="draft"
              rows="1"
              maxlength="2000"
              placeholder="输入你的问题..."
              @input="autoSizeComposer"
              @compositionstart="handleComposerCompositionStart"
              @compositionend="handleComposerCompositionEnd"
              @paste="handleComposerPaste"
              @keydown="handleComposerKeydown"
            />
          </div>

          <div class="mobile-composer__toolbar">
            <div class="mobile-composer__chips" aria-label="AI 能力选项">
              <button
                class="mobile-composer__chip"
                :class="{ 'mobile-composer__chip--active': thinkingEnabled }"
                type="button"
                :aria-pressed="thinkingEnabled"
                :title="thinkingEnabled ? '深度思考已开启：使用推理模型，回答更慢更深入' : '深度思考已关闭：使用快速模型'"
                @click="thinkingEnabled = !thinkingEnabled"
              >
                <BrainCircuit :size="25" :stroke-width="2" />
                深度思考
              </button>
              <button class="mobile-composer__chip mobile-composer__chip--model" type="button" @click="showNotice(`${thinkingEnabled ? '深度思考' : '快速'}模型 ${chatModelLabel} · OCR ${visionModelLabel} · 图片理解 ${multimodalModelLabel}`)">
                <Box :size="24" :stroke-width="2.2" />
                {{ chatModelLabel }}
                <i />
                <SlidersHorizontal :size="22" :stroke-width="2" />
              </button>
            </div>

            <div class="mobile-composer__tools" aria-label="输入工具">
              <button type="button" aria-label="上传图片" :disabled="uploadingImages" @click="openImagePicker">
                <Image :size="29" :stroke-width="2" />
              </button>
              <button type="button" aria-label="上传附件" title="上传图片附件" @click="openImagePicker">
                <Paperclip :size="29" :stroke-width="2" />
              </button>
              <button type="button" aria-label="切换语音对话" @click="switchToVoice">
                <Mic :size="29" :stroke-width="2" />
              </button>
              <button v-if="sending" class="mobile-composer__send mobile-composer__stop" type="button" aria-label="停止生成" title="停止生成" @click="emit('stop')">
                <Square :size="17" fill="currentColor" />
              </button>
              <button v-else class="mobile-composer__send" type="submit" :disabled="!draft.trim() && !imageUrls.length && !selectedSkillShortcut" aria-label="发送" title="发送">
                <ArrowUp :size="31" :stroke-width="2.2" />
              </button>
            </div>
          </div>
        </form>
      </footer>
      </main>

      <main v-else class="mobile-voice-view" aria-label="语音对话">
        <div class="voice-avatar">
          <img :src="payload.persona.portrait || humanGifSrc" alt="NOFRAME AI 助手" />
        </div>

        <h1>正在交流...</h1>
        <p>我在这里陪着你</p>

        <div class="voice-wave" aria-hidden="true">
          <span v-for="(height, index) in voiceBars" :key="index" :style="`--bar-height: ${height}px`" />
        </div>

        <div class="voice-actions">
          <button type="button" aria-label="切换文字对话" @click="switchToText">
            <MessageCircle :size="18" :stroke-width="2" />
          </button>
          <button type="button" class="voice-actions__hangup" aria-label="结束语音">
            <PhoneCall :size="20" :stroke-width="2" />
          </button>
          <button type="button" aria-label="音量">
            <Volume2 :size="18" :stroke-width="2" />
          </button>
        </div>
      </main>
    </div>
  </section>

  <Teleport to="body">
    <div
      v-if="previewImageUrl"
      class="mobile-image-preview"
      role="dialog"
      aria-modal="true"
      aria-label="图片预览"
      @keydown.esc.window="closeImagePreview"
      @click.self="closeImagePreview"
    >
      <button class="mobile-image-preview__close" type="button" aria-label="关闭图片预览" @click="closeImagePreview">
        <X :size="21" :stroke-width="2" />
      </button>
      <img class="mobile-image-preview__image" :src="previewImageUrl" alt="图片预览" />
    </div>
  </Teleport>
</template>

<style scoped>
.ai-mobile-page {
  height: 100svh;
  overflow: hidden;
  background:
    radial-gradient(circle at 78% 4%, rgba(235, 241, 255, 0.72), transparent 34%),
    linear-gradient(180deg, #fbfcff 0%, #f8faff 100%);
  color: #101828;
}

.mobile-scale-stage {
  position: relative;
  width: 200vw;
  height: 200svh;
  overflow: hidden;
  transform: scale(0.5);
  transform-origin: left top;
}

.mobile-skills-overlay {
  position: absolute;
  z-index: 30;
  inset: 0;
  display: flex;
  align-items: flex-end;
  background: rgba(27, 32, 39, 0.3);
  backdrop-filter: blur(3px);
}

.mobile-skills-sheet {
  position: relative;
  width: 100%;
  height: calc(100dvh - 18px);
  min-height: calc(100svh - 18px);
  padding: 58px 18px calc(18px + env(safe-area-inset-bottom));
  overflow: hidden;
  border-radius: 8px 8px 0 0;
  background: #fbfcfd;
  box-shadow: 0 -24px 70px rgba(27, 32, 39, 0.14);
}

.mobile-skills-sheet__close {
  position: absolute;
  z-index: 2;
  top: 12px;
  right: 14px;
  display: grid;
  width: 36px;
  height: 36px;
  place-items: center;
  border: 0;
  border-radius: 7px;
  background: #eef0f2;
  color: #4f5660;
  cursor: pointer;
}

.mobile-header,
.mobile-header span,
.mobile-message,
.mobile-prompts,
.mobile-input-area,
.mobile-composer,
.voice-wave,
.voice-actions {
  display: flex;
}

.mobile-header {
  position: relative;
  z-index: 2;
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: flex-start;
  gap: 12px;
  height: calc(148px + env(safe-area-inset-top));
  padding: calc(42px + env(safe-area-inset-top)) 24px 18px;
}

.mobile-header button,
.mobile-prompts button,
.mobile-composer button,
.voice-actions button {
  border: 0;
  cursor: pointer;
  font-family: inherit;
}

.mobile-header button {
  display: grid;
  width: 44px;
  height: 44px;
  flex: 0 0 auto;
  place-items: center;
  border-radius: 50%;
  background: transparent;
  color: #101828;
}

.mobile-header__title {
  min-width: 0;
  text-align: center;
}

.mobile-header strong,
.mobile-header span {
  display: block;
}

.mobile-header strong {
  color: #101828;
  font-size: 29px;
  font-weight: 900;
  letter-spacing: 0;
  line-height: 1.06;
}

.mobile-header span {
  justify-content: center;
  margin-top: 13px;
  color: #81cfa9;
  font-size: 20px;
  font-weight: 850;
}

.mobile-chat-view {
  display: flex;
  height: calc(200svh - 148px - env(safe-area-inset-top));
  min-height: 0;
  flex-direction: column;
  padding: 0;
  overflow: hidden;
}

.mobile-chat-view--empty {
  justify-content: center;
  gap: 0;
  padding: 0 17px calc(26px + env(safe-area-inset-bottom));
}

.mobile-chat-view--active {
  justify-content: flex-start;
}

.mobile-welcome {
  display: grid;
  justify-items: center;
  margin: 0 auto 18px;
  text-align: center;
  transform: translateY(-40px);
}

.mobile-welcome__visual {
  position: relative;
  width: min(70vw, 350px);
  height: min(70vw, 350px);
  overflow: hidden;
  background:
    radial-gradient(circle at 50% 52%, #ffffff 0 48%, rgba(255, 255, 255, 0.72) 49% 70%, transparent 71%),
    linear-gradient(180deg, rgba(247, 250, 255, 0), rgba(247, 250, 255, 0.66));
}

.mobile-welcome__visual img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  object-position: center bottom;
}

.mobile-welcome__copy {
  margin-top: -12px;
}

.mobile-welcome__copy h1,
.mobile-welcome__copy p {
  margin: 0;
  letter-spacing: 0;
}

.mobile-welcome__copy h1 {
  color: #101828;
  font-size: 48px;
  font-weight: 900;
  line-height: 1.1;
}

.mobile-welcome__copy p {
  margin-top: 18px;
  color: #344054;
  font-size: 34px;
  font-weight: 850;
  line-height: 1.35;
}

.mobile-messages {
  display: flex;
  flex: 1 1 auto;
  flex-direction: column;
  gap: 32px;
  min-height: 0;
  overflow-y: auto;
  padding: 22px 17px 30px;
  scroll-behavior: smooth;
  scrollbar-width: thin;
}

.mobile-message {
  align-items: flex-start;
  gap: 17px;
}

.mobile-message--user {
  justify-content: flex-end;
}

.mobile-message img {
  width: 63px;
  height: 63px;
  flex: 0 0 auto;
  border-radius: 50%;
  object-fit: cover;
}

.mobile-message > .mobile-message__body {
  max-width: 150vw;
  padding: 28px 29px;
  border-radius: 25px;
  background: #ffffff;
  color: #5e687c;
}

.mobile-message--assistant > .mobile-message__body {
  border-top-left-radius: 10px;
}

.mobile-message--user > .mobile-message__body {
  max-width: 150vw;
  border-top-right-radius: 5px;
  background: #f7f7f7;
  color: #343a40;
}

.mobile-message__content p {
  margin: 0;
  font-size: 24px;
  font-weight: 650;
  line-height: 1.7;
  letter-spacing: 0;
  white-space: pre-wrap;
}

.mobile-message__images,
.mobile-composer__attachments {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 11px;
}

.mobile-message__images img,
.mobile-composer__attachments img {
  width: 78px !important;
  height: 78px !important;
  border-radius: 11px !important;
  object-fit: cover;
}

.mobile-composer__attachments {
  align-items: center;
  margin: 0;
  color: #667085;
  font-size: 15px;
  font-weight: 700;
}

.mobile-composer__upload-error {
  margin: -13px 0 0;
  color: #c2415d;
  font-size: 15px;
  font-weight: 700;
}

.mobile-composer__notice {
  margin: -5px 0 0;
  color: #718178;
  font-size: 11px;
}

.visually-hidden {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

.mobile-message__status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
  color: #6d78ee;
  font-size: 17px;
  font-weight: 750;
}

.mobile-agent-trace {
  margin-top: 13px;
  border-top: 0;
  color: #60697a;
}

.mobile-agent-trace summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-top: 10px;
  cursor: pointer;
  list-style: none;
  font-size: 16px;
  font-weight: 800;
}

.mobile-agent-trace summary::-webkit-details-marker {
  display: none;
}

.mobile-agent-trace summary span,
.mobile-agent-trace summary small {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.mobile-agent-trace summary small {
  color: #929aaa;
  font-size: 14px;
  font-weight: 650;
}

.mobile-agent-trace__list {
  display: grid;
  gap: 9px;
  padding-top: 10px;
}

.mobile-agent-trace__item {
  display: grid;
  grid-template-columns: 16px minmax(0, 1fr);
  gap: 7px;
  align-items: start;
}

.mobile-agent-trace__item strong,
.mobile-agent-trace__item span {
  display: block;
}

.mobile-agent-trace__item strong {
  color: #485164;
  font-size: 15px;
  font-weight: 800;
}

.mobile-agent-trace__item div span {
  margin-top: 2px;
  overflow: hidden;
  color: #8992a4;
  font-size: 14px;
  line-height: 1.35;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mobile-agent-trace__done {
  color: #58b97f;
}

.mobile-agent-trace__error {
  color: #e46c78;
}

.mobile-agent-trace__spinner {
  width: 11px;
  height: 11px;
  margin: 1px;
  border: 2px solid #d9dcff;
  border-top-color: #6875ff;
  border-radius: 50%;
  animation: mobile-typing 900ms linear infinite;
}

.mobile-agent-citations,
.mobile-agent-recommendations {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 12px;
}

.mobile-agent-citations > span,
.mobile-agent-recommendations > span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #8992a4;
  font-size: 14px;
  font-weight: 750;
}

.mobile-agent-citations a,
.mobile-agent-recommendations button {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-height: 28px;
  padding: 0 8px;
  border: 1px solid rgba(104, 117, 255, 0.2);
  border-radius: 8px;
  background: #f5f6ff;
  color: #5d68db;
  cursor: pointer;
  font-family: inherit;
  font-size: 14px;
  font-weight: 700;
  text-decoration: none;
}

.mobile-message__trace-id {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 9px;
  color: #a0a6b2;
  font-size: 12px;
  font-weight: 600;
}

.mobile-message__typing {
  display: inline-flex !important;
  gap: 6px;
  width: max-content;
  padding: 20px !important;
}

.mobile-message__typing span {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #8d95ff;
  animation: mobile-typing 920ms ease-in-out infinite;
}

.mobile-message__typing span:nth-child(2) {
  animation-delay: 120ms;
}

.mobile-message__typing span:nth-child(3) {
  animation-delay: 240ms;
}

.mobile-input-area {
  flex: 0 0 auto;
  flex-direction: column;
  gap: 18px;
  padding: 0 17px calc(18px + env(safe-area-inset-bottom));
  background:
    linear-gradient(180deg, rgba(248, 250, 255, 0), #f8faff 22%, #f8faff 100%);
}

.mobile-chat-view--empty .mobile-input-area {
  padding: 0;
  background: transparent;
}

.mobile-chat-view--active .mobile-input-area {
  margin-top: auto;
}

.mobile-prompts {
  flex-wrap: wrap;
  gap: 16px;
  padding: 0;
}

.mobile-prompts button {
  min-height: 58px;
  padding: 0 27px;
  border-radius: 999px;
  background: #ffffff;
  color: #667085;
  font-size: 22px;
  font-weight: 900;
}

.mobile-composer {
  display: grid;
  gap: 24px;
  min-height: 188px;
  padding: 26px 24px 18px;
  border: 2px solid #6d8cff;
  border-radius: 30px;
  background: rgba(255, 255, 255, 0.98);
}

.mobile-composer__field input,
.mobile-composer__field textarea {
  min-width: 160px;
  width: 100%;
  min-height: 22px;
  max-height: 96px;
  box-sizing: border-box;
  resize: none;
  border: 0;
  outline: 0;
  background: transparent;
  color: #101828;
  font-size: 25px;
  font-weight: 650;
}

.mobile-composer__field input::placeholder,
.mobile-composer__field textarea::placeholder {
  color: #8f96a6;
}

.mobile-composer__toolbar,
.mobile-composer__chips,
.mobile-composer__tools {
  display: flex;
  align-items: center;
}

.mobile-composer__toolbar {
  justify-content: space-between;
  gap: 18px;
}

.mobile-composer__chips {
  flex-wrap: wrap;
  gap: 11px;
  min-width: 0;
}

.mobile-composer__chip {
  display: inline-flex !important;
  width: auto !important;
  height: 48px !important;
  align-items: center;
  gap: 9px;
  padding: 0 16px;
  border: 1px solid rgba(17, 24, 39, 0.12) !important;
  border-radius: 17px !important;
  background: #ffffff !important;
  color: #2f3238 !important;
  font-size: 20px;
  font-weight: 850;
}

.mobile-composer__chip--model i {
  width: 1px;
  height: 22px;
  background: rgba(17, 24, 39, 0.18);
}

.mobile-composer__chip--active {
  border-color: #b8d6bd !important;
  background: #f2faf2 !important;
  color: #4d815d !important;
}

.mobile-composer__tools {
  gap: 9px;
  margin-left: auto;
}

.mobile-composer button {
  display: grid;
  width: 48px;
  height: 48px;
  flex: 0 0 auto;
  place-items: center;
  border-radius: 50%;
  background: transparent;
  color: #2f3238;
}

.mobile-composer__send {
  width: 58px !important;
  height: 58px !important;
  background: linear-gradient(135deg, #6f7bff, #5f69ff) !important;
  color: #ffffff !important;
}

.mobile-composer__send:disabled {
  cursor: not-allowed;
  opacity: 0.48;
}

.mobile-voice-view {
  display: grid;
  height: calc(200svh - 148px - env(safe-area-inset-top));
  min-height: 0;
  grid-template-rows: auto auto auto 1fr auto;
  justify-items: center;
  padding: 14px 0 calc(14px + env(safe-area-inset-bottom));
  text-align: center;
}

.voice-avatar {
  position: relative;
  width: min(46vw, 210px);
  height: min(46vw, 210px);
  overflow: hidden;
  border-radius: 50%;
  background:
    radial-gradient(circle at 50% 48%, #ffffff 0 43%, rgba(231, 238, 255, 0.9) 44% 100%),
    linear-gradient(180deg, #ffffff, #eef4ff);
}

.voice-avatar video,
.voice-avatar img {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  object-fit: contain;
  object-position: center bottom;
  mix-blend-mode: multiply;
}

.mobile-voice-view h1 {
  margin: 18px 0 0;
  color: #101828;
  font-size: 23px;
  font-weight: 850;
  letter-spacing: 0;
  line-height: 1.1;
}

.mobile-voice-view p {
  margin: 7px 0 0;
  color: #98a2b3;
  font-size: 13px;
  font-weight: 600;
  line-height: 1.35;
}

.voice-wave {
  align-items: center;
  justify-content: center;
  gap: 4px;
  height: 42px;
  margin-top: 16px;
}

.voice-wave span {
  width: 4px;
  height: var(--bar-height);
  border-radius: 999px;
  background: linear-gradient(180deg, #9fa6ff, #5f69ff);
  animation: mobile-wave 1300ms ease-in-out infinite;
}

.voice-wave span:nth-child(2n) {
  animation-delay: 130ms;
}

.voice-wave span:nth-child(3n) {
  animation-delay: 260ms;
}

.voice-actions {
  width: auto;
  align-items: center;
  justify-content: center;
  gap: 18px;
  padding: 0 0 2px;
}

.voice-actions button {
  display: grid;
  width: 52px;
  height: 52px;
  place-items: center;
  border-radius: 50%;
  background: #ffffff;
  color: #344054;
  box-shadow: 0 20px 50px rgba(82, 96, 139, 0.08);
}

.voice-actions button svg {
  width: 18px;
  height: 18px;
}

.voice-actions__hangup {
  width: 60px !important;
  height: 60px !important;
  background: #ff5968 !important;
  color: #ffffff !important;
  transform: rotate(135deg);
}

.mobile-header button:active,
.mobile-prompts button:active,
.mobile-composer button:active,
.voice-actions button:active {
  transform: scale(0.97);
}

@keyframes mobile-typing {
  0%,
  80%,
  100% {
    opacity: 0.35;
    transform: translateY(0);
  }

  40% {
    opacity: 1;
    transform: translateY(-4px);
  }
}

@keyframes mobile-wave {
  0%,
  100% {
    transform: scaleY(0.58);
  }

  50% {
    transform: scaleY(1);
  }
}

@media (max-width: 380px) {
  .mobile-header {
    padding-inline: 18px;
  }

  .mobile-message p {
    font-size: 22px;
  }

  .mobile-message div {
    padding: 24px 25px;
  }

  .mobile-voice-view h1 {
    font-size: 21px;
  }

  .mobile-voice-view p {
    font-size: 12px;
  }

  .voice-avatar {
    width: min(44vw, 180px);
    height: min(44vw, 180px);
  }

  .voice-wave {
    height: 36px;
    margin-top: 12px;
  }

  .voice-wave span {
    width: 3px;
  }

  .voice-actions {
    gap: 14px;
  }

  .voice-actions button {
    width: 46px;
    height: 46px;
  }

  .voice-actions button svg {
    width: 16px;
    height: 16px;
  }

  .voice-actions__hangup {
    width: 54px !important;
    height: 54px !important;
  }

  .mobile-composer__toolbar {
    align-items: flex-start;
    flex-direction: column;
  }

  .mobile-composer__tools {
    margin-left: 0;
  }
}

/* Mobile chat surface: normal pixels, quiet assistant prose, and a compact
   composer that stays usable while tokens stream in. */
.ai-mobile-page,
.mobile-scale-stage {
  width: 100%;
  height: 100dvh;
  min-height: 100svh;
}

.ai-mobile-page {
  background: #ffffff;
}

.mobile-scale-stage {
  transform: none;
}

.mobile-header {
  height: calc(52px + env(safe-area-inset-top));
  padding: calc(8px + env(safe-area-inset-top)) 16px 6px;
  align-items: center;
}

.mobile-header button {
  width: 32px;
  height: 32px;
}

.mobile-header button svg {
  width: 18px;
  height: 18px;
}

.mobile-header strong {
  font-size: 15px;
  font-weight: 700;
}

.mobile-header span {
  margin-top: 2px;
  color: #6a9d78;
  font-size: 10px;
  font-weight: 600;
}

.mobile-chat-view {
  height: calc(100dvh - 58px - env(safe-area-inset-top));
  min-height: calc(100svh - 58px - env(safe-area-inset-top));
  padding: 0;
}

.mobile-chat-view--empty {
  padding: 0 16px calc(16px + env(safe-area-inset-bottom));
}

.mobile-welcome {
  transform: none;
  margin-bottom: 20px;
}

.mobile-welcome__visual {
  width: min(52vw, 220px);
  height: min(52vw, 220px);
}

.mobile-welcome__copy h1 {
  font-size: 27px;
}

.mobile-welcome__copy p {
  margin-top: 8px;
  font-size: 16px;
  font-weight: 600;
}

.mobile-messages {
  position: relative;
  gap: 24px;
  padding: 18px 16px 136px;
  scrollbar-width: none;
}

.mobile-messages::-webkit-scrollbar {
  display: none;
}

.mobile-message {
  gap: 9px;
}

.mobile-message img {
  width: 30px;
  height: 30px;
}

/* Reset the legacy broad selector before applying styles to the direct body. */
.mobile-message > .mobile-message__body {
  max-width: none;
  padding: 0;
  border-radius: 0;
  background: transparent;
  box-shadow: none;
}

.mobile-message > .mobile-message__body {
  display: flex;
  flex-direction: column;
  max-width: calc(100% - 39px);
  min-width: 0;
  color: #343a40;
}

.mobile-message__images { order: 0; }
.mobile-agent-trace { order: 1; }
.mobile-message__content,
.mobile-message__status { order: 2; }
.mobile-agent-citations,
.mobile-agent-recommendations,
.mobile-message__trace-id,
.mobile-message__error,
.mobile-message__actions,
.mobile-message__time { order: 3; }

.mobile-message__body--user {
  max-width: 78% !important;
  padding: 10px 13px !important;
  border-radius: 5px !important;
  background: #f7f7f7 !important;
  color: #343a40 !important;
}

.mobile-message__skill {
  display: inline-flex;
  align-self: flex-end;
  align-items: center;
  gap: 4px;
  max-width: 100%;
  margin-bottom: 6px;
  padding: 1px 7px;
  border-radius: 999px;
  background: rgba(24 24 27 / 0.07);
  color: #52525b;
  font-size: 10px;
  font-weight: 650;
  line-height: 1.6;
}

.mobile-message__skill span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mobile-message__content {
  color: inherit;
  font-size: 14px;
  font-weight: 420;
  line-height: 1.72;
  overflow-wrap: anywhere;
}

:deep(.mobile-message__content p) {
  margin: 0 0 12px;
}

:deep(.mobile-message__content p:last-child) {
  margin-bottom: 0;
}

:deep(.mobile-message__content h1),
:deep(.mobile-message__content h2),
:deep(.mobile-message__content h3) {
  margin: 16px 0 7px;
  color: #20262d;
  font-weight: 720;
  line-height: 1.35;
}

:deep(.mobile-message__content h1) { font-size: 18px; }
:deep(.mobile-message__content h2) { font-size: 17px; }
:deep(.mobile-message__content h3) { font-size: 15px; }

:deep(.mobile-message__content ul),
:deep(.mobile-message__content ol) {
  margin: 7px 0 12px;
  padding-left: 21px;
}

:deep(.mobile-message__content li) {
  margin: 5px 0;
  padding-left: 3px;
}

:deep(.mobile-message__content code) {
  padding: 1px 4px;
  border-radius: 4px;
  background: #f1f3f5;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 0.9em;
}

:deep(.mobile-message__content pre) {
  margin: 10px 0;
  padding: 10px 11px;
  overflow-x: auto;
  border-radius: 8px;
  background: #f6f7f8;
}

:deep(.mobile-message__content pre code) {
  padding: 0;
  background: transparent;
}

:deep(.mobile-message__content a) {
  color: #40765b;
  text-decoration: underline;
}

:deep(.mobile-message__content blockquote) {
  margin: 10px 0;
  padding: 7px 10px;
  border-left: 2px solid #cfe4d4;
  color: #718078;
  background: #f8faf9;
}

:deep(.mobile-message__content hr) {
  margin: 14px 0;
  border: 0;
  border-top: 1px solid #e5e9e7;
}

:deep(.agent-markdown-table-wrap) {
  max-width: 100%;
  margin: 10px 0;
  overflow-x: auto;
  border: 1px solid #e2e9e4;
  border-radius: 6px;
}

:deep(.mobile-message__content table) {
  width: 100%;
  min-width: 390px;
  border-collapse: collapse;
  font-size: 12px;
  line-height: 1.45;
}

:deep(.mobile-message__content th),
:deep(.mobile-message__content td) {
  padding: 7px 9px;
  border-bottom: 1px solid #e7ece8;
  text-align: left;
  vertical-align: top;
}

:deep(.mobile-message__content th) {
  color: #53665a;
  font-weight: 680;
  background: #f6faf7;
}

:deep(.mobile-message__content tr:last-child td) {
  border-bottom: 0;
}

.mobile-message__body--user .mobile-message__content {
  font-size: 13px;
  line-height: 1.55;
}

.mobile-message__time {
  display: block;
  margin-top: 7px;
  color: #a0a7ad;
  font-size: 10px;
  line-height: 1;
}

.mobile-message__body--user .mobile-message__time {
  color: #7d9884;
}

.mobile-message__status {
  margin-top: 8px;
  color: #6d8f78;
  font-size: 12px;
}

.mobile-agent-trace {
  margin-top: 13px;
  border-top: 0;
  border-bottom: 1px solid #edf0f2;
}

.mobile-agent-trace summary {
  padding: 8px 0;
  color: #59636e;
  font-size: 12px;
  font-weight: 650;
}

.mobile-agent-trace summary small {
  font-size: 11px;
}

.mobile-agent-trace summary svg:last-child {
  transition: transform 160ms ease;
}

.mobile-agent-trace[open] summary svg:last-child {
  transform: rotate(180deg);
}

.mobile-agent-trace__list {
  gap: 7px;
  padding: 2px 0 9px 2px;
}

.mobile-agent-trace__item strong {
  color: #4e5964;
  font-size: 11px;
}

.mobile-agent-trace__item div span {
  color: #89939a;
  font-size: 10px;
}

.mobile-agent-citations,
.mobile-agent-recommendations {
  gap: 5px;
  margin-top: 11px;
}

.mobile-agent-citations > span,
.mobile-agent-recommendations > span {
  font-size: 11px;
}

.mobile-agent-citations a,
.mobile-agent-recommendations button {
  min-height: 25px;
  padding: 0 8px;
  border-color: #dfe9e1;
  border-radius: 999px;
  background: #f6fbf6;
  color: #4d815d;
  font-size: 11px;
}

.mobile-message__trace-id {
  gap: 6px;
  margin-top: 8px;
  color: #adb3ba;
  font-size: 9px;
}

.mobile-message__error {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-top: 8px;
  color: #bd5a63;
  font-size: 11px;
}

.mobile-message__actions {
  display: flex;
  gap: 2px;
  margin-top: 6px;
}

.mobile-message__actions button {
  display: grid;
  width: 25px;
  height: 25px;
  place-items: center;
  padding: 0;
  border: 0;
  border-radius: 6px;
  background: transparent;
  color: #9aa1aa;
}

.mobile-message__body--typing {
  display: inline-flex !important;
  gap: 5px;
  padding: 8px !important;
}

.mobile-message__body--typing span {
  width: 6px;
  height: 6px;
  background: #7ca588;
}

.mobile-jump-to-latest {
  position: absolute;
  right: 50%;
  bottom: 122px;
  z-index: 4;
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  border: 1px solid #dfe5e1;
  border-radius: 50%;
  background: #ffffff;
  color: #5f7867;
  box-shadow: 0 5px 18px rgba(44, 63, 51, 0.12);
  transform: translateX(50%);
}

.mobile-voice-view {
  height: calc(100dvh - 52px - env(safe-area-inset-top));
  min-height: calc(100svh - 52px - env(safe-area-inset-top));
}

.mobile-input-area {
  gap: 9px;
  padding: 0 12px calc(10px + env(safe-area-inset-bottom));
  background: linear-gradient(180deg, rgba(255, 255, 255, 0), #ffffff 18%, #ffffff 100%);
}

.mobile-prompts {
  gap: 6px;
}

.mobile-prompts button {
  min-height: 29px;
  padding: 0 11px;
  border: 1px solid #e1e7e3;
  border-radius: 999px;
  color: #63716a;
  font-size: 11px;
  font-weight: 620;
  box-shadow: none;
}

.mobile-composer {
  gap: 9px;
  min-height: 96px;
  padding: 11px 12px 9px;
  border: 1px solid #d8dee2;
  border-radius: 18px;
  background: #ffffff;
  box-shadow: 0 7px 22px rgba(30, 45, 36, 0.06);
}

.mobile-composer:focus-within {
  border-color: #9ab7a1;
}

.mobile-composer__field input,
.mobile-composer__field textarea {
  min-width: 0;
  font-size: 14px;
  font-weight: 450;
}

.mobile-composer__toolbar {
  gap: 8px;
}

.mobile-composer__chips {
  gap: 5px;
}

.mobile-composer__chip {
  height: 27px !important;
  gap: 4px;
  padding: 0 8px;
  border-color: #e1e6e8 !important;
  border-radius: 999px !important;
  color: #5b656d !important;
  font-size: 11px;
  font-weight: 620;
}

.mobile-composer__chip svg {
  width: 13px;
  height: 13px;
}

.mobile-composer__chip--model i {
  height: 13px;
}

.mobile-composer__tools {
  gap: 1px;
}

.mobile-composer button {
  width: 30px;
  height: 30px;
}

.mobile-composer__tools button svg {
  width: 17px;
  height: 17px;
}

.mobile-composer__send {
  width: 32px !important;
  height: 32px !important;
  background: #587b63 !important;
}

.mobile-composer__stop {
  background: #6c7770 !important;
}

@media (max-width: 380px) {
  .mobile-message__content {
    font-size: 14px;
  }

  .mobile-composer__toolbar {
    align-items: center;
    flex-direction: row;
  }

  .mobile-composer__tools {
    margin-left: auto;
  }
}

.mobile-input-area {
  position: relative;
}

.mobile-input-area .mobile-jump-to-latest {
  top: -42px;
  right: 50%;
  bottom: auto;
}

.mobile-chat-view--empty {
  justify-content: flex-start;
}

.mobile-chat-view--empty .mobile-welcome {
  margin-top: clamp(70px, 14vh, 120px);
}

.mobile-chat-view--empty .mobile-input-area {
  margin-top: auto;
}

/* On first load the welcome pair owns the open space; messages switch back to flex. */
.mobile-chat-view--empty {
  display: grid;
  grid-template-rows: minmax(0, 1fr) auto;
  align-items: center;
  justify-content: stretch;
}

.mobile-chat-view--empty .mobile-welcome {
  margin: 0 auto;
  align-self: center;
}

.mobile-chat-view--empty .mobile-input-area {
  margin-top: 0;
  align-self: end;
}

/* Refined mobile agent surface: an aligned trace rail and calmer message hierarchy. */
.mobile-message {
  gap: 9px;
}

.mobile-message--assistant > .mobile-message__body {
  width: auto;
  max-width: calc(100% - 39px);
  padding: 4px 0 11px;
  border: 0;
  border-radius: 0;
  background: transparent;
  box-shadow: none;
}

.mobile-message > .chat-message__avatar {
  border: 0;
  border-radius: 50%;
  background: transparent;
  box-shadow: none;
}

.mobile-message--assistant > .chat-message__avatar {
  margin-top: 4px;
}

.mobile-message--user > .mobile-message__body {
  max-width: min(78%, 320px);
  padding: 10px 13px !important;
  border: 0;
  border-radius: 5px !important;
  background: #f7f7f7 !important;
  color: #343a40;
}

.mobile-message--assistant .mobile-message__content {
  color: #29332d;
  font-size: 14px;
  line-height: 1.74;
}

.mobile-message__body--has-process .mobile-message__content {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 0;
}

.mobile-message__content--streaming::after {
  display: inline-block;
  width: 2px;
  height: 1.05em;
  margin-left: 3px;
  vertical-align: -0.15em;
  border-radius: 2px;
  background: #5d8b69;
  content: '';
  animation: mobile-stream-caret 860ms steps(1, end) infinite;
}

.mobile-agent-trace {
  margin-top: 0;
  border: 0;
  color: #56625a;
}

.mobile-agent-trace summary {
  min-height: 28px;
  padding: 0;
  color: #7f8983;
  font-size: 12px;
  font-weight: 400;
  line-height: 1.2;
}

.mobile-agent-trace summary:focus {
  outline: none;
}

.mobile-agent-trace summary:focus-visible {
  outline: 2px solid #a8d5b3;
  outline-offset: 3px;
  border-radius: 5px;
}

.mobile-agent-trace summary span {
  gap: 7px;
}

.mobile-agent-trace summary span svg {
  color: #5e8669;
}

.mobile-agent-trace summary small {
  gap: 4px;
  color: #a3aba6;
  font-size: 10px;
  font-weight: 400;
}

.mobile-agent-trace__list {
  position: relative;
  display: grid;
  gap: 0;
  padding: 8px 0 0;
  isolation: isolate;
}

.mobile-agent-trace__list::before {
  display: none;
}

.mobile-agent-trace__item {
  position: relative;
  display: grid;
  grid-template-columns: 18px minmax(0, 1fr);
  gap: 9px;
  align-items: start;
  min-height: 40px;
  padding: 0 0 11px;
}

.mobile-agent-trace__item:not(:last-child)::after {
  position: absolute;
  z-index: 0;
  top: 9px;
  right: auto;
  bottom: -9px;
  left: 8px;
  width: 2px;
  border-radius: 999px;
  background: #c7ddcd;
  content: '';
  pointer-events: none;
}

.mobile-agent-trace__item:last-child {
  min-height: 0;
  padding-bottom: 0;
}

.mobile-agent-trace__item > svg,
.mobile-agent-trace__spinner {
  position: relative;
  z-index: 1;
  box-sizing: border-box;
  margin-top: 1px;
  background: #ffffff;
}

.mobile-agent-trace__item > svg {
  width: 17px;
  height: 17px;
  padding: 1px;
}

.mobile-agent-trace__spinner {
  width: 15px;
  height: 15px;
  margin-left: 1px;
  border: 2px solid #d6e4da;
  border-top-color: #5a956d;
  border-radius: 50%;
}

.mobile-agent-trace__item strong {
  color: #8d9691;
  font-size: 10px;
  font-weight: 400;
  line-height: 1.35;
}

.mobile-agent-trace__item div span {
  display: -webkit-box;
  margin-top: 3px;
  overflow: hidden;
  color: #abb2ae;
  font-size: 10px;
  font-weight: 400;
  line-height: 1.4;
  white-space: normal;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.mobile-agent-trace__item--running strong {
  color: #82978a;
}

.mobile-agent-trace__item--running div span {
  color: #9eaaa2;
}

.mobile-agent-trace__done {
  color: #55b37a;
}

.mobile-agent-trace__error {
  color: #d46b72;
}

.mobile-agent-citations,
.mobile-agent-recommendations {
  margin-top: 12px;
  padding-top: 2px;
}

.mobile-agent-citations > span,
.mobile-agent-recommendations > span {
  color: #7d8b82;
  font-size: 11px;
  font-weight: 650;
}

.mobile-agent-citations a,
.mobile-agent-recommendations button {
  min-height: 26px;
  border-color: #dceadf;
  background: #f7fbf7;
  color: #4e805d;
  font-size: 11px;
  transition: background 160ms ease, border-color 160ms ease, transform 160ms ease;
}

.mobile-agent-citations a:active,
.mobile-agent-recommendations button:active {
  border-color: #b9d9c0;
  background: #edf8ef;
  transform: translateY(1px);
}

@keyframes mobile-stream-caret {
  0%,
  45% {
    opacity: 1;
  }

  46%,
  100% {
    opacity: 0;
  }
}

@media (max-width: 380px) {
  .mobile-message--assistant .mobile-message__content {
    font-size: 14px;
  }

  .mobile-agent-trace__item {
    grid-template-columns: 18px minmax(0, 1fr);
    gap: 7px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .mobile-agent-trace__spinner,
  .mobile-message__content--streaming::after {
    animation: none;
  }
}

/* Keep the first-load welcome and composer together in the chat area. Once a
   conversation has messages, the existing flex layout docks the composer at
   the bottom instead. */
.mobile-chat-view--empty {
  display: flex;
  align-items: center;
  flex-direction: column;
  justify-content: center;
  gap: 16px;
  padding: 16px 16px calc(16px + env(safe-area-inset-bottom));
}

.mobile-chat-view--empty .mobile-welcome {
  width: 100%;
  margin: 0;
  transform: none;
}

.mobile-chat-view--empty .mobile-input-area {
  width: 100%;
  margin: 0;
  padding: 0;
  background: transparent;
}

.mobile-chat-view--active .mobile-input-area {
  margin-top: auto;
}

.mobile-composer {
  border-color: #d8dee2;
  box-shadow: none;
}

.mobile-composer:focus-within {
  border-color: #111111;
  box-shadow: none;
}

/* Keep the mobile Agent palette aligned with desktop: warm blush for selected
   and actionable states, restrained coral for the primary send action. */
.ai-mobile-page {
  --agent-warm-surface: #FFF4F2;
  --agent-warm-surface-hover: #FFE9E5;
  --agent-warm-border: #EFCFC8;
  --agent-warm-border-strong: #DFA39A;
  --agent-warm-ink: #8F5148;
  --agent-warm-ink-strong: #7D4038;
  --agent-accent: #C96E61;
  --agent-accent-hover: #B65C50;
  --agent-accent-muted: #E8C3BD;
  --agent-neutral-border: #E6DEDB;
  --agent-neutral-hover: #FFF9F7;
}

/* Keep assistant replies transparent and free of card decoration. */
.mobile-message--assistant > .mobile-message__body {
  background: transparent;
  border: 0;
  box-shadow: none;
}

.mobile-message--user > .mobile-message__body,
.mobile-message__body--user {
  background: #f7f7f7 !important;
  border: 0 !important;
  border-radius: 5px !important;
  color: #343a40 !important;
  box-shadow: none !important;
}

.mobile-message__body--user .mobile-message__time {
  color: #A86C62;
}

.mobile-agent-recommendations button,
.mobile-agent-recommendations button:hover,
.mobile-agent-recommendations button:active,
.mobile-prompts button,
.mobile-prompts button:hover,
.mobile-prompts button:active {
  border-color: var(--agent-warm-border);
  background: var(--agent-warm-surface);
  color: var(--agent-warm-ink);
  box-shadow: none;
}

.mobile-agent-recommendations button:hover,
.mobile-prompts button:hover {
  border-color: var(--agent-warm-border-strong);
  background: var(--agent-warm-surface-hover);
  color: var(--agent-warm-ink-strong);
}

.mobile-agent-recommendations > span {
  color: #A36B61;
}

.mobile-agent-recommendations > span svg {
  color: var(--agent-accent);
}

.mobile-composer {
  border-color: var(--agent-neutral-border);
  background: #FFFFFF;
  box-shadow: none;
}

.mobile-composer:hover {
  border-color: #D9C8C3;
}

.mobile-composer:focus-within {
  border-color: var(--agent-accent);
  outline: 2px solid rgba(201, 110, 97, 0.16);
  outline-offset: 1px;
  box-shadow: none;
}

.mobile-composer__chip {
  border-color: var(--agent-neutral-border) !important;
  background: #FFFFFF !important;
  color: #56615C !important;
}

.mobile-composer__chip:hover,
.mobile-composer__chip--active {
  border-color: var(--agent-warm-border-strong) !important;
  background: var(--agent-warm-surface) !important;
  color: var(--agent-warm-ink-strong) !important;
}

.mobile-composer__tools button:hover {
  background: var(--agent-neutral-hover);
  color: var(--agent-warm-ink-strong);
}

.mobile-composer__send {
  background: var(--agent-accent) !important;
  color: #FFFFFF !important;
  box-shadow: none;
}

.mobile-composer__send:hover {
  background: var(--agent-accent-hover) !important;
}

.mobile-composer__send:disabled {
  background: var(--agent-accent-muted) !important;
  color: #FFFFFF !important;
  box-shadow: none;
}

.mobile-composer__stop {
  background: #8D776F !important;
}

/* Compact image attachments with a clear remove affordance and tap-to-preview. */
.mobile-message__image-preview,
.mobile-composer__attachment-preview {
  appearance: none;
  display: block;
  padding: 0;
  overflow: hidden;
  border: 1px solid #d9d9d9;
  border-radius: 7px;
  background: #ffffff;
  cursor: zoom-in;
}

.mobile-composer .mobile-composer__attachment-preview {
  width: 66px !important;
  height: 66px !important;
  flex: 0 0 auto;
}

.mobile-message__image-preview img,
.mobile-composer__attachment-preview img {
  display: block;
  width: 64px !important;
  height: 64px !important;
  object-fit: cover;
}

.mobile-message__image-preview:hover,
.mobile-composer__attachment-preview:hover {
  border-color: #bfc3c6;
}

.mobile-composer__attachments {
  align-items: flex-start;
  gap: 8px;
  margin: 0;
}

.mobile-composer__attachment {
  position: relative;
}

.mobile-composer__attachment-remove {
  position: absolute;
  top: -5px;
  right: -5px;
  display: grid;
  width: 19px;
  height: 19px;
  place-items: center;
  padding: 0;
  border: 1px solid #ffffff;
  border-radius: 50%;
  background: #697178;
  color: #ffffff;
  cursor: pointer;
}

.mobile-composer .mobile-composer__attachment-remove {
  width: 20px !important;
  height: 20px !important;
  flex: 0 0 auto;
}

.mobile-composer__attachment-remove:hover {
  background: #4f575e;
}

.mobile-image-preview {
  position: fixed;
  z-index: 1000;
  inset: 0;
  display: grid;
  place-items: center;
  padding: 18px;
  background: rgba(20, 24, 27, 0.72);
}

.mobile-image-preview__image {
  display: block;
  max-width: 94vw;
  max-height: 86vh;
  border: 1px solid #d9d9d9;
  object-fit: contain;
}

.mobile-image-preview__close {
  position: absolute;
  top: 14px;
  right: 14px;
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  padding: 0;
  border: 1px solid rgba(255, 255, 255, 0.65);
  border-radius: 50%;
  background: rgba(20, 24, 27, 0.52);
  color: #ffffff;
}

/* On small screens the five destinations live in the existing header sheet,
   keeping the top bar clear while preserving one-tap access. */
.mobile-skills-sheet {
  overflow-y: auto;
  background: #ffffff;
}

.mobile-quick-nav__section,
.mobile-skills__section {
  width: 100%;
}

.mobile-quick-nav__section h2,
.mobile-skills__section h2 {
  margin: 0 0 12px;
  color: #493b38;
  font-size: 15px;
  font-weight: 760;
  letter-spacing: 0;
}

.mobile-quick-nav {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
  margin-bottom: 24px;
}

.mobile-quick-nav__link {
  display: flex;
  min-height: 44px;
  align-items: center;
  gap: 8px;
  padding: 0 12px;
  border: 1px solid var(--agent-warm-border);
  border-radius: 10px;
  background: var(--agent-warm-surface);
  color: var(--agent-warm-ink-strong);
  font-size: 13px;
  font-weight: 650;
  text-decoration: none;
  transition: background 160ms ease, border-color 160ms ease;
}

.mobile-quick-nav__link:hover,
.mobile-quick-nav__link:active {
  border-color: var(--agent-warm-border-strong);
  background: var(--agent-warm-surface-hover);
}

.mobile-quick-nav__link svg {
  flex: 0 0 auto;
  color: var(--agent-accent);
}

.mobile-skills__section {
  padding-top: 20px;
  border-top: 1px solid #eee8e5;
}

.mobile-memory-actions > div {
  display: grid;
  gap: 10px;
}

.mobile-history-list {
  display: grid;
  gap: 9px;
}

.mobile-history-list button {
  display: flex;
  min-width: 0;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 14px;
  border: 1px solid #e4e7ec;
  border-radius: 11px;
  background: #fff;
  color: #182230;
  text-align: left;
  cursor: pointer;
}

.mobile-history-list button.active {
  border-color: #111318;
  background: #f8fafc;
}

.mobile-history-list button:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}

.mobile-history-list button strong {
  min-width: 0;
  overflow: hidden;
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mobile-history-list button span {
  flex: none;
  color: #667085;
  font-size: 10px;
}

.mobile-history-run {
  margin-left: 6px;
  padding: 1px 6px;
  border-radius: 999px;
  background: rgba(37, 99, 235, 0.1);
  color: #2563eb;
  font-style: normal;
  font-weight: 700;
}

.mobile-history-run--queued {
  background: rgba(217, 119, 6, 0.12);
  color: #b45309;
}

.mobile-history-empty {
  margin: 0;
  padding: 14px;
  border: 1px dashed #d0d5dd;
  border-radius: 11px;
  color: #667085;
  font-size: 12px;
  text-align: center;
}

.mobile-memory-actions button {
  display: flex;
  min-height: 58px;
  align-items: center;
  gap: 12px;
  padding: 10px 14px;
  border: 1px solid #e4e7ec;
  border-radius: 12px;
  background: #f8fafc;
  color: #182230;
  text-align: left;
  cursor: pointer;
}

.mobile-memory-actions button span {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 2px;
}

.mobile-memory-actions button strong {
  font-size: 14px;
}

.mobile-memory-actions button small {
  color: #667085;
  font-size: 11px;
}

.mobile-memory-actions button svg {
  flex: none;
  color: #5f69ff;
}

/* Keep mobile controls on the same shadcn Zinc scale as the desktop agent. */
.ai-mobile-page {
  --agent-background: #ffffff;
  --agent-foreground: var(--sh-foreground, #18181b);
  --agent-card: var(--sh-card, #ffffff);
  --agent-muted: var(--sh-muted, #f4f4f5);
  --agent-muted-foreground: var(--sh-muted-foreground, #71717a);
  --agent-border: var(--sh-border, #e4e4e7);
  --agent-primary: var(--sh-primary, #18181b);
  --agent-primary-foreground: var(--sh-primary-foreground, #fafafa);
  --agent-ring: var(--sh-ring, #a1a1aa);
  background: var(--agent-background);
  color: var(--agent-foreground);
}

.mobile-header {
  border-bottom: 1px solid var(--agent-border);
  background: var(--agent-card);
}

.mobile-header__left {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  justify-self: start;
}

.mobile-header__title {
  justify-self: center;
  text-align: center;
}

.mobile-header__spacer {
  justify-self: end;
}

.mobile-header__left,
.mobile-header__title,
.mobile-header__spacer {
  align-self: center;
}

.mobile-header button {
  border: 1px solid transparent;
  border-radius: 6px;
  color: var(--agent-muted-foreground);
}

.mobile-header button:hover {
  border-color: var(--agent-border);
  background: var(--agent-muted);
  color: var(--agent-foreground);
}

.mobile-header strong {
  color: var(--agent-foreground);
  font-weight: 650;
}

.mobile-header span {
  color: var(--agent-muted-foreground);
  font-weight: 500;
}

.mobile-chat-view {
  background: var(--agent-background);
}

.mobile-welcome__visual {
  background: transparent;
}

.mobile-welcome__copy h1 {
  color: var(--agent-foreground);
  font-weight: 700;
}

.mobile-welcome__eyebrow {
  display: block;
  margin-bottom: 7px;
  color: var(--agent-muted-foreground);
  font-size: 11px;
  font-weight: 650;
  letter-spacing: 0.06em;
}

.mobile-welcome__copy p {
  max-width: 280px;
  margin: 8px auto 0;
  color: var(--agent-muted-foreground);
  font-weight: 500;
  line-height: 1.55;
}

.mobile-message--user > .mobile-message__body,
.mobile-message__body--user {
  padding: 4px 0 !important;
  border: 0 !important;
  border-radius: 5px !important;
  background: #f7f7f7 !important;
  box-shadow: none !important;
  color: #343a40 !important;
}

.mobile-message--user .mobile-message__content {
  color: #52525b;
  font-weight: 500;
}

.mobile-message--assistant .mobile-message__content {
  color: var(--agent-foreground);
}

.mobile-message__time,
.mobile-message__trace-id {
  color: var(--agent-muted-foreground);
}

.mobile-message__body--user .mobile-message__time {
  color: var(--agent-muted-foreground);
}

.mobile-agent-trace {
  border-top: 0 !important;
  border-bottom: 0 !important;
}

.mobile-agent-trace__summary-icon {
  flex: 0 0 auto;
}

.mobile-agent-trace summary {
  color: var(--agent-muted-foreground);
}

.mobile-agent-trace summary small {
  color: var(--agent-muted-foreground);
}

.mobile-agent-trace__item:not(:last-child)::after {
  background: var(--agent-border);
}

.mobile-agent-trace__item > svg,
.mobile-agent-trace__spinner {
  background: var(--agent-background);
}

.mobile-agent-trace__item strong,
.mobile-agent-trace__item div span {
  color: var(--agent-muted-foreground);
}

.mobile-agent-trace__done {
  color: #16a34a;
}

.mobile-agent-trace__error {
  color: #dc2626;
}

.mobile-agent-trace__spinner {
  border-color: var(--agent-border);
  border-top-color: var(--agent-primary);
}

.mobile-agent-citations > span,
.mobile-agent-recommendations > span {
  color: var(--agent-muted-foreground);
}

.mobile-agent-citations a,
.mobile-agent-recommendations button,
.mobile-prompts button {
  min-height: 30px;
  padding: 0 10px;
  border: 1px solid var(--agent-border);
  border-radius: 6px;
  background: var(--agent-card);
  color: var(--agent-muted-foreground);
  font-size: 11px;
  font-weight: 550;
  box-shadow: none;
}

.mobile-agent-citations a:hover,
.mobile-agent-recommendations button:hover,
.mobile-prompts button:hover {
  border-color: var(--agent-ring);
  background: var(--agent-muted);
  color: var(--agent-foreground);
}

.mobile-input-area {
  padding-bottom: calc(10px + env(safe-area-inset-bottom));
  background: var(--agent-background);
}

.mobile-composer {
  min-height: 108px;
  gap: 5px;
  padding: 7px 11px 5px;
  border: 1px solid var(--agent-border);
  border-radius: 8px;
  background: var(--agent-card);
  box-shadow: 0 1px 2px rgba(24, 24, 27, 0.04);
}

.mobile-composer:hover {
  border-color: var(--agent-ring);
}

.mobile-composer:focus-within {
  border-color: var(--agent-ring);
  outline: 2px solid rgba(161, 161, 170, 0.22);
  outline-offset: 1px;
  box-shadow: 0 1px 2px rgba(24, 24, 27, 0.04);
}

.mobile-composer__field input,
.mobile-composer__field textarea {
  color: var(--agent-foreground);
  font-size: 14px;
  font-weight: 450;
}

.mobile-composer__field input::placeholder,
.mobile-composer__field textarea::placeholder {
  color: #a1a1aa;
}

.mobile-composer__chip {
  height: 28px !important;
  gap: 5px;
  padding: 0 8px;
  border: 1px solid var(--agent-border) !important;
  border-radius: 6px !important;
  background: var(--agent-card) !important;
  color: var(--agent-muted-foreground) !important;
  font-size: 11px;
  font-weight: 550;
}

.mobile-composer__chip:hover,
.mobile-composer__chip--active {
  border-color: var(--agent-primary) !important;
  background: var(--agent-primary) !important;
  color: var(--agent-primary-foreground) !important;
}

.mobile-composer__chip--model:hover {
  border-color: var(--agent-ring) !important;
  background: var(--agent-muted) !important;
  color: var(--agent-foreground) !important;
}

.mobile-composer__tools button,
.mobile-composer__send {
  width: 32px !important;
  height: 32px !important;
  border-radius: 6px;
}

.mobile-composer__tools {
  gap: 4px;
}

.mobile-composer__tools button {
  color: var(--agent-muted-foreground);
}

.mobile-composer__tools button:hover {
  background: var(--agent-muted);
  color: var(--agent-foreground);
}

.mobile-composer__send {
  border-radius: 50%;
  background: var(--agent-primary) !important;
  color: var(--agent-primary-foreground) !important;
}

.mobile-composer__tools button.mobile-composer__send {
  border-radius: 50%;
}

.mobile-composer__send:hover {
  background: #27272a !important;
}

.mobile-composer__send:disabled {
  background: #d4d4d8 !important;
  color: #fafafa !important;
}

.mobile-composer__stop {
  background: #52525b !important;
}

.mobile-jump-to-latest {
  border: 1px solid var(--agent-border);
  border-radius: 6px;
  background: var(--agent-card);
  color: var(--agent-muted-foreground);
  box-shadow: 0 1px 2px rgba(24, 24, 27, 0.08);
}

.mobile-skills-overlay {
  background: rgba(24, 24, 27, 0.32);
  backdrop-filter: blur(2px);
}

.mobile-skills-sheet {
  border: 1px solid var(--agent-border);
  border-bottom: 0;
  border-radius: 8px 8px 0 0;
  background: var(--agent-card);
  box-shadow: 0 -16px 40px rgba(24, 24, 27, 0.12);
}

.mobile-skills-sheet__close {
  border: 1px solid var(--agent-border);
  border-radius: 6px;
  background: var(--agent-card);
  color: var(--agent-muted-foreground);
}

.mobile-quick-nav__link {
  border-color: var(--agent-border);
  border-radius: 6px;
  background: var(--agent-card);
  color: var(--agent-foreground);
}

.mobile-quick-nav__link:hover,
.mobile-quick-nav__link:active {
  border-color: var(--agent-ring);
  background: var(--agent-muted);
}

.mobile-quick-nav__link svg {
  color: var(--agent-muted-foreground);
}

.mobile-skills__section {
  border-top-color: var(--agent-border);
}

.mobile-voice-view {
  background: var(--agent-background);
}

.voice-wave span {
  background: var(--agent-primary);
}

.voice-actions button {
  border: 1px solid var(--agent-border);
  border-radius: 6px;
  background: var(--agent-card);
  color: var(--agent-foreground);
  box-shadow: none;
}

.voice-actions__hangup {
  border-color: #dc2626 !important;
  border-radius: 50% !important;
  background: #dc2626 !important;
  color: #ffffff !important;
}

@media (max-width: 380px) {
  /* Give the capability chips their own row so the tool buttons never push
     the composer past the viewport on narrow phones. */
  .mobile-composer {
    min-height: 140px;
  }

  .mobile-composer__toolbar {
    flex-wrap: wrap;
    row-gap: 8px;
  }

  .mobile-composer__chips {
    min-width: 0;
    flex: 1 0 100%;
    max-width: 100%;
  }

  .mobile-composer__tools {
    margin-left: auto;
  }
}

button:focus-visible,
a:focus-visible,
summary:focus-visible {
  outline: 2px solid var(--agent-ring);
  outline-offset: 2px;
}

.mobile-composer {
  position: relative;
  overflow: visible;
}

.mobile-composer__skill-selection {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 6px;
}

.mobile-composer__skill-selection-label,
.mobile-composer__skill-hint,
.mobile-composer__skill-selection-chip small,
.mobile-composer__skill-selection-clear {
  color: var(--agent-muted-foreground);
  font-size: 11px;
}

.mobile-composer__skill-selection-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 5px 10px;
  border: 1px solid rgba(94, 106, 255, 0.24);
  border-radius: 999px;
  background: rgba(94, 106, 255, 0.09);
  color: #4250d6;
  font-size: 12px;
  font-weight: 700;
}

.mobile-composer__skill-selection-clear {
  display: inline-grid;
  width: 20px;
  height: 20px;
  place-items: center;
  border: 0;
  border-radius: 999px;
  background: transparent;
}

.mobile-composer__skill-selection-clear:hover {
  background: rgba(17, 24, 39, 0.08);
  color: var(--agent-foreground);
}

.mobile-composer__skill-hint {
  margin: -2px 0 4px;
}

.mobile-composer__skill-panel {
  position: absolute;
  right: 0;
  bottom: calc(100% + 10px);
  left: 0;
  z-index: 40;
  display: grid;
  gap: 6px;
  max-height: 240px;
  overflow: auto;
  padding: 12px;
  border: 1px solid rgba(148, 163, 184, 0.28);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.98);
  box-shadow: 0 18px 36px rgba(15, 23, 42, 0.14);
}

.mobile-composer__skill-panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  color: var(--agent-muted-foreground);
  font-size: 11px;
}

.mobile-composer__skill-panel-head strong {
  color: var(--agent-foreground);
  font-size: 13px;
}

.mobile-composer__skill-panel-item {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 8px;
  align-items: center;
  padding: 10px 12px;
  border: 1px solid rgba(226, 232, 240, 0.95);
  border-radius: 12px;
  background: #ffffff;
  color: var(--agent-foreground);
  text-align: left;
}

.mobile-composer__skill-panel-item:hover,
.mobile-composer__skill-panel-item--active {
  border-color: rgba(94, 106, 255, 0.24);
  background: rgba(94, 106, 255, 0.06);
}

.mobile-composer__skill-panel-item-main {
  display: grid;
  gap: 3px;
}

.mobile-composer__skill-panel-item-main strong {
  font-size: 13px;
}

.mobile-composer__skill-panel-item-main small,
.mobile-composer__skill-panel-item em {
  color: var(--agent-muted-foreground);
  font-size: 11px;
  font-style: normal;
}

.mobile-composer__skill-panel-empty {
  margin: 0;
  padding: 8px 2px 2px;
  color: var(--agent-muted-foreground);
  font-size: 11px;
}

/* 时间放在气泡外部，避免出现在消息卡片内 */
.mobile-message {
  display: grid;
  width: 100%;
  grid-template-columns: 30px minmax(0, 1fr);
  column-gap: 9px;
  row-gap: 7px;
  align-items: start;
  justify-content: normal;
}

.mobile-message--user {
  grid-template-columns: minmax(0, 1fr) 30px;
  justify-content: normal;
}

.mobile-message > .chat-message__avatar--assistant {
  grid-column: 1;
  grid-row: 1;
}

.mobile-message > .chat-message__avatar--user {
  grid-column: 2;
  grid-row: 1;
  justify-self: end;
}

.mobile-message > .mobile-message__body {
  grid-column: 2;
  grid-row: 1;
  width: auto;
  max-width: 100% !important;
}

.mobile-message--user > .mobile-message__body {
  grid-column: 1;
  justify-self: end;
  max-width: min(86%, 320px) !important;
}

.mobile-message > .mobile-message__time {
  display: block;
  grid-row: 2;
  margin-top: 0;
  color: var(--agent-muted-foreground, #9aa1aa);
  font-size: 10px;
  line-height: 1;
}

.mobile-message--assistant > .mobile-message__time {
  grid-column: 2;
  justify-self: start;
}

.mobile-message--user > .mobile-message__time {
  grid-column: 1;
  justify-self: end;
  color: var(--agent-muted-foreground, #9aa1aa);
}
</style>
