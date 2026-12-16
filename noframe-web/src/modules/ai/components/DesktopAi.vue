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
  ChevronDown,
  CircleAlert,
  CircleDot,
  ExternalLink,
  House,
  Image,
  LibraryBig,
  Lightbulb,
  LogIn,
  LogOut,
  Mic,
  MoreHorizontal,
  NotebookPen,
  PanelLeftClose,
  PanelLeftOpen,
  Paperclip,
  PenLine,
  Plus,
  Copy,
  RefreshCw,
  SlidersHorizontal,
  Square,
  Sparkles,
  Trash2,
  UsersRound,
  Wrench,
  X,
} from 'lucide-vue-next';
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { RouterLink, useRouter } from 'vue-router';

import { uploadImageToOss } from '@/shared/api/upload.api';
import { isAiInteractionDemoEnabled } from '@/shared/api/ai.api';
import { getAiSkillShortcuts } from '@/shared/api/skill.api';
import SkillManager from '@/modules/ai/components/SkillManager.vue';
import AgentInteractionCard from '@/modules/ai/components/AgentInteractionCard.vue';
import AiConversationDialog from '@/modules/ai/components/AiConversationDialog.vue';
import { clampConversationTitle } from '@/modules/ai/utils/conversation-title';
import { buildContextualSuggestions } from '@/modules/ai/utils/contextual-recommendations';
import AiMessageRenderer from '@/modules/ai/components/AiMessageRenderer.vue';
import {
  filterSkillShortcuts,
  normalizeSkillShortcut,
  normalizeSkillShortcuts,
  parseSkillShortcutDraft,
} from '@/modules/ai/utils/skill-shortcut';
import { useAiAuth } from '@/modules/ai/composables/useAiAuth';
import { useAiStore } from '@/stores/ai.store';
import type { AiAskOptions, AiConversationSummary, AiInteractionRequest, AiMessage, AiPayload, AiSkill, AiSkillShortcut } from '@/shared/types/ai';
import { getPastedImageFiles, getPastedText, insertTextAtTextareaCursor } from '@/shared/utils/clipboard';
import { createImeCompositionGuard } from '@/shared/utils/ime-composition';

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

const AGENT_SIDEBAR_COLLAPSED_KEY = 'knowin-agent-sidebar-collapsed';

const readSidebarCollapsed = () => {
  if (typeof window === 'undefined') return false;
  try {
    return window.localStorage.getItem(AGENT_SIDEBAR_COLLAPSED_KEY) === '1';
  } catch {
    return false;
  }
};

const persistSidebarCollapsed = (value: boolean) => {
  try {
    window.localStorage.setItem(AGENT_SIDEBAR_COLLAPSED_KEY, value ? '1' : '0');
  } catch {
    // Keep the sidebar usable when storage is unavailable or restricted.
  }
};

const emit = defineEmits<{
  ask: [content: string, imageUrls?: string[], options?: AiAskOptions];
  newConversation: [];
  selectConversation: [conversationId: string];
  stop: [];
  interactionSubmit: [request: AiInteractionRequest, value: unknown];
  interactionCancel: [request: AiInteractionRequest];
}>();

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
  document.removeEventListener('pointerdown', onDocumentPointerDown);
  if (pendingComposerSubmit === null) return;
  window.clearTimeout(pendingComposerSubmit);
  pendingComposerSubmit = null;
  if (pendingSkillShortcutFetch !== null) {
    window.clearTimeout(pendingSkillShortcutFetch);
    pendingSkillShortcutFetch = null;
  }
});
const messagesRef = ref<HTMLElement | null>(null);
const composerInput = ref<HTMLTextAreaElement | null>(null);
const router = useRouter();
const aiStore = useAiStore();
const sidebarCollapsed = ref(readSidebarCollapsed());
const userMenuOpen = ref(false);
const userMenuRef = ref<HTMLElement | null>(null);
const conversationStarted = ref(props.payload.messages.length > 0);
const showJumpToLatest = ref(false);
const traceOpen = ref<Record<string, boolean>>({});
const activeMenu = ref<'knowledge' | 'skills' | 'assets' | 'settings'>('knowledge');
const humanGifSrc = '/media/agent/agent.gif';
const aiAgentAvatar = '/assets/home/avatar/ai-agent.png';
const { displayUserName, displayUserAccount, displayUserAvatar, ensureAuthenticated, isLoggedIn, logout } = useAiAuth();
const fastModelLabel = computed(() => props.payload.models?.chat || props.payload.model || 'DeepSeek');
const reasoningModelLabel = computed(() => props.payload.models?.reasoning || fastModelLabel.value);
const chatModelLabel = computed(() => (thinkingEnabled.value ? reasoningModelLabel.value : fastModelLabel.value));
const multimodalModelLabel = computed(() => props.payload.models?.multimodal || 'Qwen multimodal');
const visionModelLabel = computed(() => props.payload.models?.vision || 'Qwen Vision');
const skillShortcutSuggestions = computed(() => filterSkillShortcuts(skillShortcutPool.value, skillShortcutQuery.value).slice(0, 8));
const highlightedSkillShortcut = computed(() => skillShortcutSuggestions.value[skillShortcutActiveIndex.value] ?? skillShortcutSuggestions.value[0] ?? null);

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
  activeMenu.value = 'knowledge';
  selectedSkillShortcut.value = normalized;
  skillShortcutPanelOpen.value = false;
  skillShortcutQuery.value = '';
  skillShortcutActiveIndex.value = 0;
  skillShortcutHint.value = `已选技能：${normalized.name}`;
  void nextTick(() => composerInput.value?.focus());
};

const toggleSidebar = () => {
  sidebarCollapsed.value = !sidebarCollapsed.value;
  persistSidebarCollapsed(sidebarCollapsed.value);
};

const handleLoginFromMenu = () => {
  userMenuOpen.value = false;
  void router.push({ path: '/login', query: { redirect: '/ask' } });
};

const handleLogoutFromMenu = async () => {
  userMenuOpen.value = false;
  await logout();
};

const onDocumentPointerDown = (event: PointerEvent) => {
  if (!userMenuOpen.value) return;
  if (userMenuRef.value?.contains(event.target as Node)) return;
  userMenuOpen.value = false;
};

type HistoryItem = AiConversationSummary & { time: string; active: boolean };

const currentHistoryItem = (payload: AiPayload): HistoryItem | null => {
  const firstUserMessage = payload.messages.find((message) => message.role === 'user');
  if (!firstUserMessage) return null;
  return {
    id: payload.conversationId ?? 'current',
    conversationId: payload.conversationId ?? 'current',
    title: firstUserMessage.content.replace(/\s+/g, ' ').trim().slice(0, 24) || '新对话',
    time: firstUserMessage.time || '刚刚',
    active: true,
  };
};

const toHistoryItem = (item: AiConversationSummary, activeId?: string): HistoryItem => ({
  ...item,
  id: item.id || item.conversationId || 'current',
  conversationId: item.conversationId || item.id,
  title: item.title || '新对话',
  time: item.time || '刚刚',
  active: item.id === activeId || item.conversationId === activeId,
});

const buildHistoryItems = (payload: AiPayload): HistoryItem[] => {
  const activeId = payload.conversationId ?? 'current';
  const items = (Array.isArray(payload.conversations) ? payload.conversations : []).map((item) => toHistoryItem(item, activeId));
  const current = currentHistoryItem(payload);
  if (current && !items.some((item) => item.id === current.id)) items.unshift(current);
  return items.map((item) => ({ ...item, active: item.id === activeId }));
};

const historyItems = ref<HistoryItem[]>(buildHistoryItems(props.payload));

// 还没有服务端会话 ID 的进行中/排队中会话（新对话草稿）也要出现在历史列表里，
// 否则用户切走后排队会话会从列表里消失，无法再切回来。
const displayHistoryItems = computed<HistoryItem[]>(() => {
  const base = historyItems.value;
  const knownIds = new Set(base.map((item) => item.id));
  const knownConversationIds = new Set(base.map((item) => item.conversationId).filter(Boolean));
  const hasCurrentPlaceholder = base.some((item) => item.id === 'current');
  const liveItems: HistoryItem[] = [];
  for (const run of Object.values(aiStore.conversationRuns)) {
    if (run.key === aiStore.currentConversationKey && hasCurrentPlaceholder) continue;
    if (knownIds.has(run.key)) continue;
    if (run.conversationId && (knownIds.has(run.conversationId) || knownConversationIds.has(run.conversationId))) continue;
    const itemId = run.conversationId || run.key;
    liveItems.push({
      id: itemId,
      conversationId: itemId,
      title: run.title || '新对话',
      time: '刚刚',
      active: run.conversationId
        ? run.conversationId === props.payload.conversationId
        : run.key === aiStore.currentConversationKey && !props.payload.conversationId,
    });
  }
  return [...liveItems, ...base];
});

const historyRunLabel = (conversationId: string) => {
  const run = aiStore.runStatusFor(conversationId);
  if (!run) return '';
  if (run.status === 'queued') {
    return run.position > 0 ? `排队中 #${run.position}` : '排队中';
  }
  return '进行中';
};

const queueMessageLabel = (message: AiMessage) => {
  const position = Number((message.metadata as Record<string, unknown> | undefined)?.queuePosition);
  return Number.isFinite(position) && position > 0
    ? `排队等待中 · 当前第 ${position} 位`
    : '排队等待中 · 等待可用会话槽位';
};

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

const scrollToBottom = () => {
  const el = messagesRef.value;
  if (!el) return;
  el.scrollTop = el.scrollHeight;
  showJumpToLatest.value = false;
};

const handleMessagesScroll = () => {
  const el = messagesRef.value;
  if (!el) return;
  const distance = el.scrollHeight - el.scrollTop - el.clientHeight;
  showJumpToLatest.value = distance > 120;
};

const traceKey = (messageId: string | number) => String(messageId);

const isTraceOpen = (message: { id: string | number; status?: string }) => {
  const saved = traceOpen.value[traceKey(message.id)];
  return saved ?? (message.status === 'streaming' && !(message as { content?: string }).content);
};

const rememberTraceIntent = (messageId: string | number, event: Event) => {
  const summary = event.currentTarget as HTMLElement | null;
  const details = summary?.closest('details');
  if (details instanceof HTMLDetailsElement) {
    // The click runs before the native <details> toggle. Recording the next
    // state here avoids treating reactive auto-open/auto-close as user intent.
    traceOpen.value[traceKey(messageId)] = !details.open;
  }
};

const autoSizeComposer = () => {
  const input = composerInput.value;
  if (!input) return;
  input.style.height = 'auto';
  input.style.height = `${Math.min(input.scrollHeight, 120)}px`;
};

const sendMessage = async (content: string, attachments: string[] = [], options: AiAskOptions = {}) => {
  if (!isAiInteractionDemoEnabled(content) && !(await ensureAuthenticated())) return false;

  conversationStarted.value = true;
  const currentId = props.payload.conversationId || aiStore.currentConversationKey || 'current';
  const currentItem: HistoryItem = {
    id: currentId,
    conversationId: currentId,
    title: content.replace(/\s+/g, ' ').trim().slice(0, 80) || '新对话',
    time: '刚刚',
    active: true,
  };
  historyItems.value = [currentItem, ...historyItems.value.filter((item) => item.id !== currentId).map((item) => ({ ...item, active: false }))];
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
  void nextTick(() => {
    autoSizeComposer();
    scrollToBottom();
  });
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

const showNotice = (message: string) => {
  composerNotice.value = message;
  window.setTimeout(() => {
    if (composerNotice.value === message) composerNotice.value = '';
  }, 2200);
};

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

const newConversation = () => {
  activeMenu.value = 'knowledge';
  conversationStarted.value = false;
  draft.value = '';
  showJumpToLatest.value = false;
  resetComposerSkillState();
  historyItems.value = historyItems.value.map((item) => ({ ...item, active: false }));
  emit('newConversation');
};

const selectHistory = (id: string) => {
  const currentId = props.payload.conversationId ?? 'current';
  if (props.loadingConversation) return;
  if (id === currentId) {
    historyItems.value = historyItems.value.map((item) => ({ ...item, active: item.id === id }));
    conversationStarted.value = props.payload.messages.length > 0;
    resetComposerSkillState();
    return;
  }
  showNotice('正在加载历史对话');
  emit('selectConversation', id);
};

type ConversationDialogMode = 'rename' | 'delete';

const conversationDialog = ref<{ mode: ConversationDialogMode; id: string; title: string } | null>(null);
const conversationDialogLoading = ref(false);
const conversationDialogError = ref('');
const conversationDialogOpen = computed(() => Boolean(conversationDialog.value));
const conversationDialogMode = computed<ConversationDialogMode>(() => conversationDialog.value?.mode ?? 'rename');
const conversationDialogTitle = computed(() => conversationDialog.value?.title ?? '');

const openConversationDialog = (mode: ConversationDialogMode, id: string) => {
  const current = displayHistoryItems.value.find((item) => item.id === id)
    ?? historyItems.value.find((item) => item.id === id);
  if (!current) return;
  conversationDialogError.value = '';
  conversationDialog.value = { mode, id, title: current.title || '新对话' };
};

const closeConversationDialog = () => {
  if (conversationDialogLoading.value) return;
  conversationDialog.value = null;
  conversationDialogError.value = '';
};

const confirmConversationDialog = async (nextTitle?: string) => {
  const target = conversationDialog.value;
  if (!target || conversationDialogLoading.value) return;
  conversationDialogError.value = '';

  if (target.mode === 'rename') {
    const title = clampConversationTitle(nextTitle ?? '');
    if (!title) {
      conversationDialogError.value = '对话标题不能为空';
      return;
    }
    if (title === target.title) {
      conversationDialog.value = null;
      return;
    }
    conversationDialogLoading.value = true;
    try {
      await aiStore.renameConversation(target.id, title);
      historyItems.value = historyItems.value.map((item) => (item.id === target.id ? { ...item, title } : item));
      conversationDialog.value = null;
    } catch (error) {
      conversationDialogError.value = error instanceof Error ? error.message : '重命名失败，请稍后重试';
    } finally {
      conversationDialogLoading.value = false;
    }
    return;
  }

  conversationDialogLoading.value = true;
  const activeConversationId = props.payload.conversationId ?? 'current';
  try {
    await aiStore.deleteConversation(target.id);
    historyItems.value = historyItems.value.filter((item) => item.id !== target.id);
    if (target.id === activeConversationId) {
      conversationStarted.value = false;
    }
    conversationDialog.value = null;
  } catch (error) {
    conversationDialogError.value = error instanceof Error ? error.message : '删除失败，请稍后重试';
  } finally {
    conversationDialogLoading.value = false;
  }
};

const openMemory = () => {
  aiStore.openMemoryPanel();
};

const openDistill = (id?: string, title?: string) => {
  if (!conversationStarted.value && !id) {
    showNotice('先完成一段对话，再整理为草稿');
    return;
  }
  aiStore.openDistillDialog(id, title);
};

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
  () => [visibleMessages.value.length, props.sending, visibleMessages.value.map((message) => `${message.id}:${message.content.length}:${message.process?.length ?? 0}`).join('|')],
  async () => {
    if (!conversationStarted.value) return;
    await nextTick();
    const el = messagesRef.value;
    if (!el || el.scrollHeight - el.scrollTop - el.clientHeight < 180) scrollToBottom();
  },
);

watch(
  () => props.payload,
  (payload) => {
    historyItems.value = buildHistoryItems(payload);
    conversationStarted.value = payload.messages.length > 0;
    traceOpen.value = {};
    void nextTick(() => {
      if (conversationStarted.value) scrollToBottom();
    });
  },
);

watch(
  () => [
    props.payload.conversationId,
    (props.payload.conversations ?? []).map((item) => `${item.id}:${item.title}`).join('|'),
  ],
  () => {
    historyItems.value = buildHistoryItems(props.payload);
  },
);

// 外部直接调用 store.ask（例如首页带 ?q= 跳转过来）时只会往 messages 里追加，
// payload 对象本身没换，必须单独跟踪长度，否则会话区不会从初始页切过来。
watch(
  () => props.payload.messages.length,
  (length) => {
    if (length > 0) conversationStarted.value = true;
  },
);

// 刷新页面恢复历史会话后，直接定位到最后一条消息。
onMounted(() => {
  document.addEventListener('pointerdown', onDocumentPointerDown);
  const scrollInitialToBottom = () => {
    if (!conversationStarted.value) return;
    void nextTick(() => {
      scrollToBottom();
      window.requestAnimationFrame(() => scrollToBottom());
    });
  };
  scrollInitialToBottom();
  window.setTimeout(scrollInitialToBottom, 120);
  window.setTimeout(scrollInitialToBottom, 420);
});
</script>

<template>
  <section class="ai-desktop-page ai-page__desktop" aria-label="NOFRAME AI 助手 PC 端">
    <div class="desktop-scale-stage">
      <article class="desktop-shell" :class="{ 'desktop-shell--collapsed': sidebarCollapsed }">
        <aside
          class="ai-sidebar"
          :class="{ 'ai-sidebar--collapsed': sidebarCollapsed }"
          :aria-hidden="sidebarCollapsed"
          aria-label="AI 助手导航"
        >
          <header class="sidebar-head">
            <div class="desktop-brand-lockup">
              <img class="desktop-brand-logo" src="/assets/brand/noframe-ai-wordmark.svg" alt="NOFRAME AI 助手" />
              <span class="desktop-brand-tag">智能助手</span>
            </div>
          </header>

          <nav class="sidebar-nav" aria-label="功能菜单">
            <section class="nav-section nav-section--primary" aria-label="主要操作">
              <button class="new-chat-button" type="button" @click="newConversation">
                <Plus :size="39" :stroke-width="1.85" />
                <span>新的对话</span>
              </button>
            </section>

            <section class="nav-section nav-section--menu" aria-label="助手菜单">
              <button
                class="nav-item"
                :class="{ 'nav-item--active': activeMenu === 'knowledge' }"
                type="button"
                @click="activeMenu = 'knowledge'"
              >
                <BookOpen :size="32" :stroke-width="2" />
                <span>知识</span>
              </button>

              <button
                class="nav-item"
                type="button"
                @click="openMemory"
              >
                <BrainCircuit :size="32" :stroke-width="2" />
                <span>记忆</span>
              </button>

              <button
                class="nav-item"
                :class="{ 'nav-item--active': activeMenu === 'skills' }"
                type="button"
                @click="activeMenu = 'skills'"
              >
                <Wrench :size="32" :stroke-width="2" />
                <span>技能</span>
              </button>

              <button
                class="nav-item"
                type="button"
                @click="$router.push('/notes/graph')"
              >
                <LibraryBig :size="32" :stroke-width="2" />
                <span>图谱</span>
              </button>

            </section>

            <span class="sidebar-divider" aria-hidden="true" />

            <section class="history-section" aria-label="对话历史" :aria-busy="loadingConversation || undefined">
              <div class="history-section__head">
                <span>对话历史</span>
                <em>{{ displayHistoryItems.length }}</em>
              </div>
              <p v-if="aiStore.runningCount || aiStore.queuedCount" class="history-section__summary">
                <span>{{ aiStore.runningCount }} 个进行中</span>
                <span v-if="aiStore.queuedCount">{{ aiStore.queuedCount }} 个排队中</span>
              </p>

              <div class="history-list">
                <p v-if="!displayHistoryItems.length" class="history-empty">暂无历史对话</p>
                <article
                  v-for="item in displayHistoryItems"
                  :key="item.id"
                  class="history-item"
                  :class="{ 'history-item--active': item.active }"
                >
                  <button
                    class="history-item__main"
                    type="button"
                    :aria-current="item.active ? 'page' : undefined"
                    :disabled="loadingConversation"
                    @click="selectHistory(item.id)"
                  >
                    <strong>{{ item.title }}</strong>
                    <span class="history-item__meta">
                      <span>{{ item.time }}</span>
                      <em
                        v-if="historyRunLabel(item.id)"
                        class="history-item__run"
                        :class="{ 'history-item__run--queued': aiStore.runStatusFor(item.id)?.status === 'queued' }"
                      >
                        {{ historyRunLabel(item.id) }}
                      </em>
                    </span>
                  </button>

                  <div class="history-item__actions" aria-label="历史对话操作">
                    <button type="button" aria-label="重命名历史对话" @click="openConversationDialog('rename', item.id)">
                      <PenLine :size="22" :stroke-width="2" />
                    </button>
                    <button type="button" aria-label="删除历史对话" @click="openConversationDialog('delete', item.id)">
                      <Trash2 :size="22" :stroke-width="2" />
                    </button>
                    <button
                      type="button"
                      aria-label="把对话沉淀为草稿"
                      title="沉淀为草稿"
                      @click="openDistill(item.id, item.title)"
                    >
                      <NotebookPen :size="22" :stroke-width="2" />
                    </button>
                  </div>
                </article>
              </div>
            </section>
          </nav>

          <footer ref="userMenuRef" class="sidebar-user">
            <img :src="displayUserAvatar" :alt="displayUserName" />
            <div>
              <strong>{{ displayUserName }}</strong>
              <span>{{ displayUserAccount }}</span>
            </div>
            <div class="sidebar-user__menu">
              <button
                type="button"
                aria-label="打开账号菜单"
                aria-haspopup="menu"
                :aria-expanded="userMenuOpen"
                @click.stop="userMenuOpen = !userMenuOpen"
              >
                <MoreHorizontal :size="18" :stroke-width="2.35" />
              </button>
              <Transition name="user-menu">
                <div v-if="userMenuOpen" class="user-menu" role="menu">
                  <button type="button" class="user-menu__item" role="menuitem" @click="userMenuOpen = false; newConversation()">
                    <Plus :size="14" :stroke-width="2" />
                    新的对话
                  </button>
                  <button
                    v-if="isLoggedIn"
                    type="button"
                    class="user-menu__item user-menu__item--danger"
                    role="menuitem"
                    @click="handleLogoutFromMenu"
                  >
                    <LogOut :size="14" :stroke-width="2" />
                    退出登录
                  </button>
                  <button
                    v-else
                    type="button"
                    class="user-menu__item"
                    role="menuitem"
                    @click="handleLoginFromMenu"
                  >
                    <LogIn :size="14" :stroke-width="2" />
                    登录
                  </button>
                </div>
              </Transition>
            </div>
          </footer>
        </aside>

        <main
          class="chat-workspace"
          :class="{
            'chat-workspace--empty': activeMenu !== 'skills' && !conversationStarted,
            'chat-workspace--active': activeMenu !== 'skills' && conversationStarted,
            'chat-workspace--skills': activeMenu === 'skills',
          }"
          :aria-label="activeMenu === 'skills' ? 'Agent 技能管理' : 'AI 对话内容'"
        >
          <button
            class="workspace-menu-toggle"
            type="button"
            :aria-label="sidebarCollapsed ? '展开菜单' : '收起菜单'"
            :aria-pressed="sidebarCollapsed"
            @click="toggleSidebar"
          >
            <PanelLeftOpen v-if="sidebarCollapsed" :size="27" :stroke-width="1.9" />
            <PanelLeftClose v-else :size="27" :stroke-width="1.9" />
          </button>

          <nav class="agent-quick-nav" aria-label="快捷入口">
            <RouterLink
              v-for="item in agentQuickNavItems"
              :key="item.key"
              class="agent-quick-nav__link"
              :to="item.to"
              :aria-label="item.label"
            >
              <component :is="item.icon" :size="16" :stroke-width="2" aria-hidden="true" />
              <span>{{ item.label }}</span>
            </RouterLink>
          </nav>

          <SkillManager v-if="activeMenu === 'skills'" class="desktop-skill-manager" :initial-skills="payload.skills" @use="useSkillFromManager" />

          <section v-if="activeMenu !== 'skills' && !conversationStarted" class="empty-guide" aria-label="数字人助手介绍">
            <div class="empty-guide__copy">
              <span class="empty-guide__eyebrow">NOFRAME AI 助手 · 站内知识</span>
              <h1>从一个问题开始</h1>
              <p>检索站内文章与笔记，梳理知识要点，交流实践经验</p>
            </div>

            <div class="empty-guide__visual" aria-hidden="true">
              <img :src="payload.persona.portrait || humanGifSrc" alt="" />
            </div>
          </section>

          <section v-if="activeMenu !== 'skills' && conversationStarted" ref="messagesRef" class="chat-scroll" aria-label="会话列表" @scroll="handleMessagesScroll">
            <article
              v-for="message in visibleMessages"
              :key="message.id"
              class="chat-message"
              :class="`chat-message--${message.role}`"
            >
              <img
                v-if="message.role === 'assistant'"
                class="chat-message__avatar chat-message__avatar--assistant"
                :src="aiAgentAvatar"
                :alt="payload.persona.name"
              />
              <div class="chat-message__body" :class="{ 'chat-message__body--user': message.role === 'user' }">
                <div
                  v-if="message.role === 'user' && messageSkillName(message)"
                  class="chat-message__skill"
                  :title="`本轮已启用技能：${messageSkillName(message)}`"
                >
                  <Wrench :size="12" :stroke-width="2.2" />
                  <span>{{ messageSkillName(message) }}</span>
                </div>
                <div v-if="message.role === 'user' && message.imageUrls?.length" class="chat-message__images" aria-label="消息图片">
                  <button
                    v-for="imageUrl in message.imageUrls"
                    :key="imageUrl"
                    class="chat-message__image-preview"
                    type="button"
                    aria-label="放大查看图片"
                    title="放大查看图片"
                    @click="openImagePreview(imageUrl)"
                  >
                    <img :src="imageUrl" alt="用户上传的图片" />
                  </button>
                </div>
                <details
                  v-if="message.role === 'assistant' && message.process?.length"
                  class="agent-trace"
                  :open="isTraceOpen(message)"
                >
                  <summary @click="rememberTraceIntent(message.id, $event)">
                    <span><Lightbulb class="agent-trace__summary-icon" :size="17" :stroke-width="1.8" />思考过程</span>
                    <small>{{ message.process.length }} 步 <ChevronDown :size="16" /></small>
                  </summary>
                  <div class="agent-trace__list agent-trace__timeline" role="list">
                    <div
                      v-for="step in message.process"
                      :key="step.id"
                      class="agent-trace__item"
                      :class="`agent-trace__item--${step.status}`"
                      role="listitem"
                    >
                      <span class="agent-trace__node" aria-hidden="true">
                        <CheckCircle2 v-if="step.status === 'complete'" :size="16" class="agent-trace__icon agent-trace__icon--done" />
                        <CircleAlert v-else-if="step.status === 'error'" :size="16" class="agent-trace__icon agent-trace__icon--error" />
                        <span v-else class="agent-trace__spinner" />
                      </span>
                      <div>
                        <strong>{{ processLabel(step.kind) }} · {{ step.title }}</strong>
                        <span>{{ processStatusLabel(step.status) }}<template v-if="step.detail"> · {{ step.detail }}</template></span>
                      </div>
                    </div>
                  </div>
                </details>
                <div
                  v-if="message.content || message.blocks?.length"
                  class="chat-message__content"
                  :class="{ 'chat-message__content--streaming': message.role === 'assistant' && message.status === 'streaming' }"
                >
                  <AiMessageRenderer
                    :message="message"
                    :streaming="message.role === 'assistant' && message.status === 'streaming'"
                  />
                </div>
                <div v-if="message.role === 'assistant' && (message.status === 'streaming' || message.status === 'pending') && !message.content && !message.blocks?.length" class="chat-message__status">
                  <CircleDot :size="16" />
                  {{ message.status === 'pending' ? queueMessageLabel(message) : '正在组织回复' }}
                </div>
                <div v-if="message.role === 'assistant' && message.citations?.length" class="agent-citations" aria-label="参考资料">
                  <span class="agent-citations__label">参考资料</span>
                  <a v-for="citation in message.citations" :key="citation.id ?? citation.title" :href="citation.url || undefined" target="_blank" rel="noreferrer">
                    {{ citation.title }} <ExternalLink v-if="citation.url" :size="14" />
                  </a>
                </div>
                <div v-if="message.role === 'assistant' && message.recommendations?.length" class="agent-recommendations" aria-label="推荐话术">
                  <span class="agent-recommendations__label"><Sparkles :size="15" /> {{ recommendationHeading(message) }}</span>
                  <button v-for="recommendation in message.recommendations" :key="recommendation.id ?? recommendation.prompt" type="button" @click="usePrompt(recommendation.prompt)">
                    {{ recommendation.label }}
                  </button>
                </div>
                <template v-for="interaction in message.interactions || []" :key="interaction.id">
                  <AgentInteractionCard
                    v-if="!interaction.status || interaction.status === 'pending'"
                    :request="interaction"
                    surface="desktop"
                    :surface-left="sidebarCollapsed ? '0px' : '238px'"
                    :teleport="false"
                    :disabled="Boolean(interaction.status && interaction.status !== 'pending')"
                    @submit="submitInteraction(message, interaction, $event)"
                    @cancel="cancelInteraction(message, interaction)"
                  />
                </template>
                <div v-if="message.role === 'assistant' && (message.taskId || message.logId)" class="chat-message__trace-id">
                  <span v-if="message.taskId">任务 {{ message.taskId.slice(-12) }}</span>
                  <span v-if="message.logId">日志 {{ message.logId.slice(-12) }}</span>
                </div>
                <div v-if="message.error" class="chat-message__error" role="alert">
                  <CircleAlert :size="16" /> {{ message.error }}
                </div>
                <div v-if="message.role === 'assistant' && message.status !== 'streaming' && message.status !== 'waiting' && message.status !== 'pending'" class="chat-message__actions" aria-label="消息操作">
                  <button type="button" aria-label="复制回答" title="复制回答" @click="copyMessage(message.content)">
                    <Copy :size="15" />
                  </button>
                  <button type="button" aria-label="重新生成" title="重新生成" @click="retryMessage(message.id)">
                    <RefreshCw :size="15" />
                  </button>
                  <button type="button" aria-label="把对话沉淀为草稿" title="沉淀为草稿" @click="openDistill()">
                    <NotebookPen :size="15" />
                  </button>
                </div>
              </div>
              <time class="chat-message__time">{{ message.time }}</time>
              <img
                v-if="message.role === 'user'"
                class="chat-message__avatar chat-message__avatar--user"
                :src="displayUserAvatar"
                :alt="displayUserName"
              />
            </article>

            <article v-if="sending && !hasStreamingAssistant && !hasPendingInteraction" class="chat-message chat-message--assistant">
              <img class="chat-message__avatar chat-message__avatar--assistant" :src="aiAgentAvatar" :alt="payload.persona.name" />
              <div class="chat-message__body chat-message__body--typing">
                <span />
                <span />
                <span />
              </div>
            </article>
          </section>

          <section v-if="activeMenu !== 'skills'" class="composer-stack" aria-label="对话输入">
            <button v-if="showJumpToLatest" class="jump-to-latest" type="button" aria-label="回到底部" title="回到底部" @click="scrollToBottom">
              <ArrowDown :size="18" />
            </button>
            <form class="chat-composer" @submit.prevent="submit">
              <input ref="imageInput" class="visually-hidden" type="file" accept="image/*" multiple @change="uploadImages" />
              <div v-if="imageUrls.length" class="composer-attachments" aria-label="待发送图片">
                <div v-for="(imageUrl, imageIndex) in imageUrls" :key="imageUrl" class="composer-attachment">
                  <button
                    class="composer-attachment__preview"
                    type="button"
                    aria-label="放大查看图片"
                    title="放大查看图片"
                    @click="openImagePreview(imageUrl)"
                  >
                    <img :src="imageUrl" alt="待发送图片" />
                  </button>
                  <button
                    class="composer-attachment__remove"
                    type="button"
                    aria-label="删除图片"
                    title="删除图片"
                    @click="removeImage(imageIndex)"
                  >
                    <X :size="12" :stroke-width="2.2" />
                  </button>
                </div>
              </div>
              <p v-if="uploadError" class="composer-upload-error">{{ uploadError }}</p>
              <p v-if="composerNotice" class="composer-notice">{{ composerNotice }}</p>
              <div v-if="selectedSkillShortcut" class="composer-skill-selection" aria-label="已选技能">
                <span class="composer-skill-selection__label">已选技能</span>
                <span class="composer-skill-selection__chip">
                  <Wrench :size="15" :stroke-width="2" />
                  {{ selectedSkillShortcut.name }}
                </span>
                <span class="composer-skill-selection__meta">{{ selectedSkillShortcut.description || selectedSkillShortcut.source }}</span>
                <button type="button" class="composer-skill-selection__clear" aria-label="移除已选技能" @click="clearSelectedSkillShortcut">
                  <X :size="13" :stroke-width="2.2" />
                </button>
              </div>
              <p v-if="skillShortcutHint" class="composer-skill-hint">{{ skillShortcutHint }}</p>
              <div v-if="skillShortcutPanelOpen" class="composer-skill-panel" role="listbox" aria-label="技能快捷选择">
                <div class="composer-skill-panel__head">
                  <strong>选择技能</strong>
                  <span>{{ skillShortcutQuery || '全部' }}</span>
                </div>
                <p v-if="skillShortcutLoading" class="composer-skill-panel__empty">正在联想技能…</p>
                <template v-else>
                  <button
                    v-for="(skill, index) in skillShortcutSuggestions"
                    :key="skill.id"
                    type="button"
                    class="composer-skill-panel__item"
                    :class="{ 'composer-skill-panel__item--active': index === skillShortcutActiveIndex }"
                    @mousedown.prevent
                    @click="pickSkillShortcut(skill)"
                  >
                    <span class="composer-skill-panel__item-main">
                      <strong>{{ skill.name }}</strong>
                      <small>{{ skill.description || skill.command }}</small>
                    </span>
                    <em>{{ skill.installed ? '用户安装' : '系统技能' }}</em>
                  </button>
                  <p v-if="!skillShortcutSuggestions.length" class="composer-skill-panel__empty">没有匹配的技能</p>
                </template>
              </div>
                <textarea
                ref="composerInput"
                v-model="draft"
                rows="1"
                placeholder="向 NOFRAME AI 助手提问..."
                @input="autoSizeComposer"
                @compositionstart="handleComposerCompositionStart"
                @compositionend="handleComposerCompositionEnd"
                @keydown="handleComposerKeydown"
                @paste="handleComposerPaste"
              />

              <div class="composer-toolbar">
                <div class="composer-chips" aria-label="AI 能力选项">
                  <button
                    class="composer-chip"
                    :class="{ 'composer-chip--active': thinkingEnabled }"
                    type="button"
                    :aria-pressed="thinkingEnabled"
                    :title="thinkingEnabled ? '深度思考已开启：使用推理模型，回答更慢更深入' : '深度思考已关闭：使用快速模型'"
                    @click="thinkingEnabled = !thinkingEnabled"
                  >
                    <BrainCircuit :size="25" :stroke-width="2" />
                    深度思考
                  </button>
                  <button class="composer-chip composer-chip--model" type="button" @click="showNotice(`${thinkingEnabled ? '深度思考' : '快速'}模型 ${chatModelLabel} · OCR ${visionModelLabel} · 图片理解 ${multimodalModelLabel}`)">
                    <Box :size="24" :stroke-width="2.1" />
                    {{ chatModelLabel }}
                    <i />
                    <SlidersHorizontal :size="23" :stroke-width="2" />
                  </button>
                </div>

                <div class="composer-tools" aria-label="输入工具">
                  <button type="button" aria-label="上传图片" :disabled="uploadingImages" @click="openImagePicker">
                    <Image :size="31" :stroke-width="2.1" />
                  </button>
                  <button type="button" aria-label="上传附件" title="上传图片附件" @click="openImagePicker">
                    <Paperclip :size="31" :stroke-width="2.1" />
                  </button>
                  <button type="button" aria-label="语音输入" title="语音输入" @click="showNotice('语音输入即将支持')">
                    <Mic :size="31" :stroke-width="2.1" />
                  </button>
                  <button v-if="sending" class="composer-send composer-stop" type="button" aria-label="停止生成" title="停止生成" @click="emit('stop')">
                    <Square :size="18" fill="currentColor" />
                  </button>
                  <button v-else class="composer-send" type="submit" :disabled="!draft.trim() && !imageUrls.length && !selectedSkillShortcut" aria-label="发送" title="发送">
                    <ArrowUp :size="32" :stroke-width="2.35" />
                  </button>
                </div>
              </div>
            </form>

            <div v-if="contextualSuggestions.length" class="composer-prompts" aria-label="基于当前对话的推荐问题">
              <button
                v-for="item in contextualSuggestions"
                :key="item.id"
                type="button"
                @click="usePrompt(item.prompt)"
              >
                <Sparkles :size="22" :stroke-width="2" />
                {{ item.label }}
              </button>
            </div>
          </section>
        </main>
      </article>
    </div>
  </section>

  <Teleport to="body">
    <div
      v-if="previewImageUrl"
      class="ai-image-preview"
      role="dialog"
      aria-modal="true"
      aria-label="图片预览"
      @keydown.esc.window="closeImagePreview"
      @click.self="closeImagePreview"
    >
      <button class="ai-image-preview__close" type="button" aria-label="关闭图片预览" title="关闭" @click="closeImagePreview">
        <X :size="22" :stroke-width="2" />
      </button>
      <img class="ai-image-preview__image" :src="previewImageUrl" alt="图片预览" />
    </div>
  </Teleport>

  <AiConversationDialog
    :open="conversationDialogOpen"
    :mode="conversationDialogMode"
    :title="conversationDialogTitle"
    :loading="conversationDialogLoading"
    :error="conversationDialogError"
    @close="closeConversationDialog"
    @confirm="confirmConversationDialog"
  />
</template>

<style scoped>
.ai-desktop-page {
  height: 100vh;
  overflow: hidden;
  background: #fcfcfc;
  color: #24262b;
}

.desktop-scale-stage {
  width: 200vw;
  height: 200vh;
  overflow: hidden;
  transform: scale(0.5);
  transform-origin: left top;
}

.desktop-shell {
  display: grid;
  height: 200vh;
  grid-template-columns: clamp(468px, 28vw, 560px) minmax(0, 1fr);
  overflow: hidden;
  background: #fcfcfc;
  transition: grid-template-columns 500ms cubic-bezier(0.22, 1, 0.36, 1);
}

.desktop-shell--collapsed {
  grid-template-columns: 0 minmax(0, 1fr);
}

.ai-sidebar {
  display: flex;
  min-height: 0;
  flex-direction: column;
  padding: clamp(52px, 4.7vw, 72px) 32px 32px;
  overflow: hidden;
  border-right: 1px solid #eceef2;
  background: #f7f7f8;
  opacity: 1;
  transform: translateX(0);
  transition:
    opacity 500ms cubic-bezier(0.22, 1, 0.36, 1),
    padding 500ms cubic-bezier(0.22, 1, 0.36, 1),
    transform 500ms cubic-bezier(0.22, 1, 0.36, 1);
}

.ai-sidebar--collapsed {
  padding-right: 0;
  padding-left: 0;
  border-right-color: transparent;
  opacity: 0;
  pointer-events: none;
  transform: translateX(-22px);
}

.sidebar-head,
.new-chat-button,
.nav-item,
.sidebar-user,
.composer-toolbar,
.composer-chips,
.composer-tools,
.chat-message {
  display: flex;
}

.sidebar-head {
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  min-height: 78px;
}

.desktop-brand-logo {
  display: block;
  width: min(255px, 72%);
  height: auto;
  object-fit: contain;
}

.desktop-brand-lockup {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.desktop-brand-tag {
  flex: 0 0 auto;
  padding: 4px 8px;
  border-radius: 5px;
  background: #202124;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  line-height: 1.2;
  white-space: nowrap;
}

.sidebar-nav {
  min-height: 0;
  flex: 1 1 auto;
  margin-top: clamp(34px, 4.2vh, 58px);
  overflow-y: auto;
  padding-right: 2px;
  scrollbar-width: none;
}

.sidebar-user {
  align-items: center;
  gap: 18px;
  min-height: 76px;
  margin-top: 30px;
  padding: 10px 4px 2px;
}

.sidebar-user img {
  width: 64px;
  height: 64px;
  flex: 0 0 auto;
  border: 0;
  border-radius: 50%;
  background: transparent;
  box-shadow: none;
  object-fit: cover;
}

.sidebar-user div {
  min-width: 0;
  flex: 1;
}

.sidebar-user strong,
.sidebar-user span {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sidebar-user strong {
  color: #24262b;
  font-size: 25px;
  font-weight: 900;
}

.sidebar-user span {
  margin-top: 7px;
  color: #777c88;
  font-size: 21px;
  font-weight: 650;
}

.sidebar-user button {
  display: grid;
  width: 44px;
  height: 44px;
  flex: 0 0 auto;
  place-items: center;
  border: 0;
  border-radius: 50%;
  background: transparent;
  color: #24262b;
  cursor: pointer;
}

.sidebar-nav::-webkit-scrollbar {
  display: none;
}

.nav-section {
  display: grid;
  gap: 18px;
  margin-top: 18px;
}

.nav-section:first-child {
  margin-top: 0;
}

.new-chat-button {
  align-items: center;
  gap: 26px;
  width: 100%;
  min-height: 88px;
  padding: 0 33px;
  border: 0;
  border-radius: 22px;
  background: #eeeeef;
  color: #22252b;
  cursor: pointer;
  font-size: 31px;
  font-weight: 720;
  letter-spacing: 0;
  text-align: left;
  transition:
    background 180ms ease,
    color 180ms ease,
    transform 180ms ease;
}

.new-chat-button:hover {
  background: #e8e8ea;
  color: #111318;
  transform: translateY(-1px);
}

.new-chat-button svg {
  flex: 0 0 auto;
  color: #4c4f55;
}

.nav-section--menu {
  gap: 18px;
}

.nav-item {
  align-items: center;
  gap: 27px;
  width: 100%;
  min-height: 76px;
  border: 0;
  border-radius: 19px;
  background: transparent;
  color: #53575f;
  cursor: pointer;
  font-size: 29px;
  font-weight: 680;
  letter-spacing: 0;
  text-align: left;
  transition:
    background 160ms ease,
    color 160ms ease,
    transform 160ms ease;
}

.nav-item {
  padding: 0 34px;
}

.nav-item:hover {
  background: rgba(17, 24, 39, 0.045);
  color: #25282f;
}

.nav-item:hover {
  transform: translateX(2px);
}

.nav-item--active,
.nav-item--active:hover {
  background: #dcf5d5;
  color: #15191e;
  font-weight: 900;
  transform: none;
}

.nav-item svg {
  flex: 0 0 auto;
  color: currentColor;
}

.sidebar-divider {
  display: block;
  height: 1px;
  margin: 28px 18px 26px;
  background: rgba(17, 24, 39, 0.08);
}

.history-section {
  display: grid;
  gap: 16px;
}

.history-section__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  color: #7e8490;
  font-size: 24px;
  font-weight: 850;
}

.history-section__head em {
  font-size: 22px;
  font-style: normal;
}

.history-section__summary {
  display: flex;
  gap: 8px;
  margin: -8px 20px 0;
  color: #6b7280;
  font-size: 12px;
  font-weight: 650;
}

.history-section__summary span {
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(17, 24, 39, 0.06);
}

.history-list {
  display: grid;
  gap: 10px;
}

.history-item {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 8px;
  min-height: 78px;
  padding: 8px 10px 8px 20px;
  border-radius: 22px;
  transition: background 160ms ease;
}

.history-item:hover,
.history-item--active {
  background: #eeeeef;
}

.history-item__main {
  display: grid;
  min-width: 0;
  gap: 7px;
  border: 0;
  background: transparent;
  color: #2b2e34;
  cursor: pointer;
  text-align: left;
}

.history-item__main:disabled {
  cursor: wait;
  opacity: 0.55;
}

.history-item__main strong,
.history-item__main span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.history-item__main strong {
  color: #262a31;
  font-size: 24px;
  font-weight: 850;
}

.history-item__main span {
  color: #777c88;
  font-size: 20px;
  font-weight: 650;
}

.history-item__main .history-item__meta {
  display: flex;
  align-items: center;
  gap: 8px;
}

.history-item__main .history-item__run {
  flex: none;
  padding: 1px 7px;
  border-radius: 999px;
  background: rgba(37, 99, 235, 0.1);
  color: #2563eb;
  font-size: 11px;
  font-style: normal;
  font-weight: 700;
  line-height: 1.6;
}

.history-item__main .history-item__run--queued {
  background: rgba(217, 119, 6, 0.12);
  color: #b45309;
}

.history-item__actions {
  display: flex;
  gap: 2px;
  opacity: 0;
  transition: opacity 160ms ease;
}

.history-item:hover .history-item__actions,
.history-item--active .history-item__actions {
  opacity: 1;
}

.history-item__actions button {
  display: grid;
  width: 38px;
  height: 38px;
  place-items: center;
  border: 0;
  border-radius: 50%;
  background: transparent;
  color: #6b7280;
  cursor: pointer;
  transition:
    background 160ms ease,
    color 160ms ease;
}

.history-item__actions button:hover {
  background: #ffffff;
  color: #111318;
}

.chat-workspace {
  position: relative;
  min-width: 0;
  height: 200vh;
  overflow: hidden;
  background: #fcfcfc;
}

.chat-workspace--empty {
  --empty-shell-width: 60%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 0;
  padding: 120px clamp(80px, 7vw, 136px) 96px;
}

.chat-workspace--active {
  display: flex;
  flex-direction: column;
}

.chat-workspace--skills {
  padding: 104px clamp(76px, 7vw, 132px) 58px;
  overflow: hidden;
}

.desktop-skill-manager {
  width: min(1500px, 100%);
  margin: 0 auto;
}

.workspace-menu-toggle {
  position: absolute;
  z-index: 5;
  top: 34px;
  left: 34px;
  display: grid;
  width: 54px;
  height: 54px;
  place-items: center;
  border: 0;
  border-radius: 17px;
  background: transparent;
  color: #585d66;
  cursor: pointer;
  transition:
    background 160ms ease,
    color 160ms ease;
}

.workspace-menu-toggle:hover {
  background: #eeeeef;
  color: #111318;
}

.chat-scroll {
  display: flex;
  min-height: 0;
  flex: 1 1 auto;
  flex-direction: column;
  gap: 34px;
  overflow-y: auto;
  width: 65%;
  max-width: 1320px;
  min-width: 900px;
  margin: 0 auto;
  padding: clamp(88px, 7vw, 126px) 0 330px;
  scrollbar-color: rgba(17, 24, 39, 0.2) transparent;
  scrollbar-width: thin;
}

.empty-guide {
  display: grid;
  width: var(--empty-shell-width);
  align-items: end;
  grid-template-columns: minmax(520px, 1fr) clamp(260px, 22%, 340px);
  column-gap: clamp(28px, 3vw, 56px);
  margin: 0 auto -2px;
  transform: translateY(-56px);
}

.empty-guide__copy {
  min-width: 0;
  max-width: none;
  padding-bottom: 44px;
  text-align: left;
}

.empty-guide__copy h1,
.empty-guide__copy p {
  display: block;
  margin: 0;
  white-space: nowrap;
}

.empty-guide__copy h1 {
  color: #111318;
  font-size: clamp(46px, 4vw, 70px);
  font-weight: 900;
  letter-spacing: 0;
  line-height: 1.08;
}

.empty-guide__copy p {
  max-width: none;
  margin-top: 22px;
  color: #343844;
  font-size: clamp(33px, 2.65vw, 46px);
  font-weight: 850;
  line-height: 1.76;
}

.empty-guide__visual {
  position: relative;
  height: clamp(330px, 30vw, 480px);
  overflow: hidden;
  align-self: end;
  background:
    radial-gradient(circle at 52% 50%, #ffffff 0 48%, rgba(255, 255, 255, 0.74) 49% 68%, transparent 69%),
    linear-gradient(180deg, rgba(247, 250, 255, 0) 0%, rgba(247, 250, 255, 0.68) 100%);
}

.empty-guide__visual::after {
  position: absolute;
  right: 12%;
  bottom: 0;
  left: 12%;
  height: 34px;
  border-radius: 50%;
  background: rgba(111, 123, 255, 0.08);
  filter: blur(13px);
  content: '';
}

.empty-guide__visual img {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  object-fit: contain;
  object-position: center bottom;
}

.chat-scroll::-webkit-scrollbar {
  width: 9px;
}

.chat-scroll::-webkit-scrollbar-thumb {
  border-radius: 999px;
  background: rgba(17, 24, 39, 0.2);
}

.chat-message {
  align-items: flex-start;
  gap: 22px;
}

.chat-message--user {
  justify-content: flex-end;
}

.chat-message img {
  width: 58px;
  height: 58px;
  flex: 0 0 auto;
  border-radius: 50%;
  object-fit: cover;
}

.chat-message__bubble {
  max-width: min(780px, 73%);
  padding: 24px 30px;
  border-radius: 26px;
  background: #ffffff;
  color: #343844;
}

.chat-message--assistant .chat-message__bubble {
  border-top-left-radius: 8px;
}

.chat-message--user .chat-message__bubble {
  border-top-right-radius: 8px;
  background: #5e6aff;
  color: #ffffff;
}

.chat-message__bubble p {
  margin: 0;
  font-size: 28px;
  line-height: 1.72;
  white-space: pre-wrap;
}

.chat-message__images,
.composer-attachments {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 13px;
}

.chat-message__image-preview,
.composer-attachment__preview {
  display: block;
  padding: 0;
  overflow: hidden;
  border: 1px solid #d9d9d9;
  border-radius: 8px;
  background: #ffffff;
  cursor: zoom-in;
}

.chat-message__image-preview img,
.composer-attachment__preview img {
  display: block;
  width: 72px !important;
  height: 72px !important;
  object-fit: cover;
}

.composer-attachments {
  align-items: flex-start;
  margin: 0;
}

.composer-attachment {
  position: relative;
}

.composer-attachment__remove {
  position: absolute;
  top: -6px;
  right: -6px;
  display: grid;
  width: 20px;
  height: 20px;
  place-items: center;
  padding: 0;
  border: 1px solid #ffffff;
  border-radius: 50%;
  background: #697178;
  color: #ffffff;
  cursor: pointer;
}

.composer-attachment__remove:hover {
  background: #4f575e;
}

.composer-upload-error {
  margin: -14px 0 0;
  color: #c2415d;
  font-size: 16px;
  font-weight: 700;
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

.chat-message__status {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-top: 13px;
  color: #7b84ff;
  font-size: 20px;
  font-weight: 700;
}

.agent-trace {
  margin-top: 18px;
  border-top: 0;
  color: #5f6673;
}

.agent-trace summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding-top: 14px;
  cursor: pointer;
  list-style: none;
  font-size: 19px;
  font-weight: 800;
}

.agent-trace summary::-webkit-details-marker {
  display: none;
}

.agent-trace summary span,
.agent-trace summary small {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}

.agent-trace summary small {
  color: #8c94a4;
  font-size: 17px;
  font-weight: 650;
}

.agent-trace__list {
  display: grid;
  gap: 12px;
  padding: 14px 0 2px;
}

.agent-trace__item {
  display: grid;
  grid-template-columns: 18px minmax(0, 1fr);
  gap: 9px;
  align-items: start;
}

.agent-trace__item strong,
.agent-trace__item span {
  display: block;
}

.agent-trace__item strong {
  color: #404755;
  font-size: 18px;
  font-weight: 800;
}

.agent-trace__item span {
  margin-top: 3px;
  overflow: hidden;
  color: #8a92a1;
  font-size: 17px;
  line-height: 1.45;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.agent-trace__icon--done {
  color: #58b97f;
}

.agent-trace__icon--error {
  color: #ec6a79;
}

.agent-trace__spinner {
  width: 13px;
  height: 13px;
  margin: 2px;
  border: 2px solid #d9dcff;
  border-top-color: #6875ff;
  border-radius: 50%;
  animation: typing 900ms linear infinite;
}

.agent-citations,
.agent-recommendations {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 17px;
}

.agent-citations__label,
.agent-recommendations__label {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: #818a9b;
  font-size: 17px;
  font-weight: 750;
}

.agent-citations a,
.agent-recommendations button {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  min-height: 34px;
  padding: 0 11px;
  border: 1px solid rgba(104, 117, 255, 0.19);
  border-radius: 9px;
  background: #f6f7ff;
  color: #5a65da;
  cursor: pointer;
  font-family: inherit;
  font-size: 17px;
  font-weight: 700;
  text-decoration: none;
}

.agent-citations a:hover,
.agent-recommendations button:hover {
  border-color: rgba(104, 117, 255, 0.4);
  background: #eef0ff;
}

.chat-message__trace-id {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 12px;
  color: #a0a6b2;
  font-size: 15px;
  font-weight: 600;
}

.chat-message__bubble time {
  display: block;
  margin-top: 14px;
  color: #8e96a6;
  font-size: 20px;
  font-weight: 650;
}

.chat-message--user time {
  color: rgba(255, 255, 255, 0.74);
}

.chat-message__bubble--typing {
  display: inline-flex;
  gap: 9px;
  width: max-content;
  padding: 25px 28px;
}

.chat-message__bubble--typing span {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #7b84ff;
  animation: typing 920ms ease-in-out infinite;
}

.chat-message__bubble--typing span:nth-child(2) {
  animation-delay: 120ms;
}

.chat-message__bubble--typing span:nth-child(3) {
  animation-delay: 240ms;
}

.chat-composer {
  display: grid;
  width: 100%;
  box-sizing: border-box;
  gap: 34px;
  min-height: 226px;
  padding: 32px 34px 27px;
  border: 2px solid #666666;
  border-radius: 42px;
  background: rgba(255, 255, 255, 0.98);
  transition: border-color 160ms ease;
}

.chat-composer:focus-within {
  border-color: #000000;
}

.composer-stack {
  display: grid;
  box-sizing: border-box;
  gap: 18px;
}

.chat-workspace--empty .composer-stack {
  position: relative;
  z-index: 2;
  width: var(--empty-shell-width);
  margin: 0 auto;
  transform: translateY(-56px);
}

.chat-workspace--active .composer-stack {
  position: absolute;
  bottom: 70px;
  left: 50%;
  width: 55%;
  max-width: 1320px;
  min-width: 900px;
  transform: translateX(-50%);
}

.composer-prompts {
  display: flex;
  width: 100%;
  box-sizing: border-box;
  flex-wrap: wrap;
  gap: 12px;
  padding-left: 6px;
}

.composer-prompts button {
  display: inline-flex;
  width: auto;
  min-height: 48px;
  align-items: center;
  gap: 10px;
  padding: 0 18px;
  border: 1px solid rgba(17, 24, 39, 0.11);
  border-radius: 999px;
  background: #ffffff;
  color: #2f3238;
  cursor: pointer;
  font-size: 21px;
  font-weight: 850;
  transition:
    border-color 160ms ease,
    background 160ms ease,
    color 160ms ease;
}

.composer-prompts button:hover {
  border-color: rgba(94, 106, 255, 0.24);
  background: #f7f8ff;
  color: #5e6aff;
}

.chat-composer textarea {
  width: 100%;
  min-height: 58px;
  max-height: 160px;
  resize: none;
  border: 0;
  outline: 0;
  background: transparent;
  color: #101828;
  font-family: inherit;
  font-size: 31px;
  font-weight: 650;
  line-height: 1.5;
}

.chat-composer textarea::placeholder {
  color: #8e96a6;
}

.composer-toolbar {
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
}

.composer-chips,
.composer-tools {
  align-items: center;
}

.composer-chips {
  flex-wrap: wrap;
  gap: 13px;
}

.composer-chip {
  display: inline-flex;
  width: auto;
  height: 56px;
  align-items: center;
  gap: 11px;
  padding: 0 20px;
  border: 1px solid rgba(17, 24, 39, 0.11);
  border-radius: 18px;
  background: #ffffff;
  color: #2f3238;
  cursor: pointer;
  font-size: 23px;
  font-weight: 850;
  transition:
    border-color 160ms ease,
    background 160ms ease,
    color 160ms ease;
}

.composer-chip:hover {
  border-color: rgba(94, 106, 255, 0.24);
  background: #f7f8ff;
  color: #5e6aff;
}

.composer-chip--active {
  border-color: #cfe2d2;
  background: #f1faf1;
  color: #4d815d;
}

.composer-chip--model i {
  width: 1px;
  height: 24px;
  background: rgba(17, 24, 39, 0.16);
}

.composer-tools {
  gap: 16px;
  margin-left: auto;
}

.composer-tools button,
.composer-send {
  display: grid;
  width: 58px;
  height: 58px;
  flex: 0 0 auto;
  place-items: center;
  border: 0;
  border-radius: 50%;
  background: transparent;
  color: #2f3238;
  cursor: pointer;
  transition:
    background 160ms ease,
    color 160ms ease,
    transform 160ms ease;
}

.composer-tools button:hover {
  background: #f0f2f7;
  color: #5e6aff;
}

.composer-send {
  background: #5e6aff !important;
  color: #ffffff !important;
}

.composer-send:hover {
  transform: translateY(-1px);
}

.composer-send:disabled {
  cursor: not-allowed;
  opacity: 0.42;
  transform: none;
}

button {
  font-family: inherit;
}

@keyframes typing {
  0%,
  80%,
  100% {
    opacity: 0.35;
    transform: translateY(0);
  }

  40% {
    opacity: 1;
    transform: translateY(-5px);
  }
}

@media (max-width: 1320px) {
  .desktop-shell {
    grid-template-columns: 430px minmax(0, 1fr);
  }

  .desktop-shell--collapsed {
    grid-template-columns: 0 minmax(0, 1fr);
  }

  .nav-item {
    font-size: 27px;
  }

  .chat-scroll {
    width: 68%;
    min-width: 760px;
    padding-inline: 0;
  }

  .chat-workspace--active .composer-stack {
    width: 55%;
    min-width: 760px;
  }
}

/* Agent conversation surface: keep the canvas calm and let the answer carry
   the hierarchy, like the reference chat pattern. */
.ai-desktop-page,
.desktop-scale-stage,
.desktop-shell,
.chat-workspace {
  width: 100%;
  height: 100%;
  min-height: 100%;
}

.desktop-scale-stage {
  transform: none;
}

.desktop-shell {
  grid-template-columns: 238px minmax(0, 1fr);
}

.desktop-shell.desktop-shell--collapsed {
  grid-template-columns: 0 minmax(0, 1fr);
}

.ai-sidebar {
  padding: 24px 14px 18px;
  background: #fafafa;
  border-right-color: #edf0f2;
}

.ai-sidebar.ai-sidebar--collapsed {
  padding-right: 0;
  padding-left: 0;
  border-right-color: transparent;
}

.desktop-brand-logo {
  width: 116px;
}

.sidebar-head {
  min-height: 42px;
  padding: 0 10px;
}

.sidebar-nav {
  margin-top: 24px;
}

.new-chat-button {
  min-height: 46px;
  gap: 12px;
  padding: 0 14px;
  border-radius: 12px;
  font-size: 15px;
  font-weight: 720;
}

.new-chat-button svg,
.nav-item svg {
  width: 18px;
  height: 18px;
}

.nav-section,
.nav-section--menu {
  gap: 4px;
  margin-top: 14px;
}

.nav-item {
  min-height: 40px;
  gap: 12px;
  padding: 0 14px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 620;
}

.sidebar-divider {
  margin: 18px 10px;
}

.history-section {
  gap: 8px;
}

.history-section__head {
  padding: 0 10px;
  font-size: 12px;
  font-weight: 700;
}

.history-section__head em {
  font-size: 12px;
}

.history-list {
  gap: 2px;
}

.history-item {
  min-height: 52px;
  padding: 6px 6px 6px 10px;
  border-radius: 10px;
}

.history-item__main {
  gap: 3px;
}

.history-item__main strong {
  font-size: 13px;
  font-weight: 680;
}

.history-item__main span {
  font-size: 11px;
}

.history-item__actions button {
  width: 26px;
  height: 26px;
}

.history-item__actions button svg {
  width: 14px;
  height: 14px;
}

.sidebar-user {
  gap: 10px;
  min-height: 48px;
  margin-top: 16px;
  padding: 8px 6px 0;
}

.sidebar-user img {
  width: 32px;
  height: 32px;
}

.sidebar-user strong {
  font-size: 12px;
  font-weight: 700;
}

.sidebar-user span {
  margin-top: 2px;
  font-size: 10px;
  font-weight: 500;
}

.sidebar-user button {
  width: 28px;
  height: 28px;
}

.sidebar-user button svg {
  width: 16px;
  height: 16px;
}

.chat-workspace {
  background: #ffffff;
}

.workspace-menu-toggle {
  top: 18px;
  left: 18px;
  width: 34px;
  height: 34px;
  border-radius: 9px;
}

.workspace-menu-toggle svg {
  width: 17px;
  height: 17px;
}

.chat-scroll {
  width: min(900px, calc(100% - 48px));
  min-width: 0;
  max-width: 900px;
  gap: 30px;
  padding: 72px 0 190px;
  scrollbar-width: none;
}

.chat-scroll::-webkit-scrollbar {
  display: none;
}

.chat-message {
  display: grid;
  width: 100%;
  grid-template-columns: 40px minmax(0, 1fr);
  column-gap: 14px;
  align-items: start;
}

.chat-message--user {
  grid-template-columns: minmax(0, 1fr) 40px;
}

.chat-message__avatar {
  display: block;
  width: 40px !important;
  height: 40px !important;
  grid-row: 1;
  flex: none;
  align-self: start;
  border: 0;
  border-radius: 50%;
  background: transparent;
  box-shadow: none;
  object-fit: cover;
  object-position: center;
}

.chat-message__avatar--assistant {
  grid-column: 1;
}

.chat-message__avatar--user {
  grid-column: 2;
  justify-self: end;
}

.chat-message__body {
  display: flex;
  flex-direction: column;
  width: 100%;
  max-width: none;
  min-width: 0;
  grid-column: 2;
  grid-row: 1;
  padding: 0;
  border-radius: 0;
  background: transparent;
  color: #343a40;
}

/* Assistant replies are content-first, without a surrounding message card. */
.chat-message--assistant .chat-message__body {
  padding: 0;
  border: 0;
  border-radius: 0;
  background: transparent;
  box-shadow: none;
}

.chat-message__body--user {
  grid-column: 1;
  justify-self: end;
  width: auto;
  max-width: min(560px, 78%);
}

.chat-message__images { order: 0; }
.agent-trace { order: 1; }
.chat-message__content,
.chat-message__status { order: 2; }
.agent-citations,
.agent-recommendations,
.chat-message__trace-id,
.chat-message__error,
.chat-message__actions,
.chat-message__body time { order: 3; }

.chat-message__body--user {
  padding: 12px 16px;
  border-radius: 5px;
  background: #f7f7f7;
  color: #343a40;
}

.chat-message__skill {
  display: inline-flex;
  align-self: flex-end;
  align-items: center;
  gap: 5px;
  max-width: 100%;
  margin-bottom: 7px;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(24 24 27 / 0.07);
  color: #52525b;
  font-size: 11px;
  font-weight: 650;
  line-height: 1.6;
  order: 0;
}

.chat-message__skill span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-message__content {
  color: inherit;
  font-size: 15px;
  font-weight: 420;
  line-height: 1.78;
  white-space: normal;
  overflow-wrap: anywhere;
}

:deep(.chat-message__content p) {
  margin: 0 0 14px;
}

:deep(.chat-message__content p:last-child) {
  margin-bottom: 0;
}

:deep(.chat-message__content h1),
:deep(.chat-message__content h2),
:deep(.chat-message__content h3) {
  margin: 20px 0 8px;
  color: #20262d;
  font-weight: 720;
  line-height: 1.35;
}

:deep(.chat-message__content h1) { font-size: 20px; }
:deep(.chat-message__content h2) { font-size: 18px; }
:deep(.chat-message__content h3) { font-size: 16px; }

:deep(.chat-message__content ul),
:deep(.chat-message__content ol) {
  margin: 8px 0 16px;
  padding-left: 24px;
}

:deep(.chat-message__content li) {
  margin: 6px 0;
  padding-left: 4px;
}

:deep(.chat-message__content code) {
  padding: 2px 5px;
  border-radius: 5px;
  background: #f1f3f5;
  color: #48505a;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 0.9em;
}

:deep(.chat-message__content pre) {
  margin: 12px 0;
  padding: 12px 14px;
  overflow-x: auto;
  border-radius: 10px;
  background: #f6f7f8;
}

:deep(.chat-message__content pre code) {
  padding: 0;
  background: transparent;
}

:deep(.chat-message__content a) {
  color: #40765b;
  text-decoration: underline;
  text-underline-offset: 2px;
}

:deep(.chat-message__content blockquote) {
  margin: 12px 0;
  padding: 8px 14px;
  border-left: 3px solid #cfe4d4;
  color: #68747c;
  background: #f8faf9;
}

:deep(.chat-message__content hr) {
  margin: 18px 0;
  border: 0;
  border-top: 1px solid #e5e9e7;
}

:deep(.agent-markdown-table-wrap) {
  max-width: 100%;
  margin: 14px 0;
  overflow-x: auto;
  border: 1px solid #e2e9e4;
  border-radius: 8px;
}

:deep(.chat-message__content table) {
  width: 100%;
  min-width: 460px;
  border-collapse: collapse;
  font-size: 14px;
  line-height: 1.5;
}

:deep(.chat-message__content th),
:deep(.chat-message__content td) {
  padding: 9px 12px;
  border-bottom: 1px solid #e7ece8;
  text-align: left;
  vertical-align: top;
}

:deep(.chat-message__content th) {
  color: #4f6256;
  font-weight: 680;
  background: #f6faf7;
}

:deep(.chat-message__content tr:last-child td) {
  border-bottom: 0;
}

.chat-message__body--user .chat-message__content {
  font-size: 14px;
  line-height: 1.6;
}

.chat-message__body time {
  display: block;
  margin-top: 9px;
  color: #9aa1aa;
  font-size: 11px;
  font-weight: 500;
}

.chat-message__body--user time {
  color: #7d9884;
}

.chat-message__status {
  margin-top: 9px;
  color: #6d8f78;
  font-size: 13px;
}

.agent-trace {
  margin-top: 16px;
  padding-top: 0;
  border-top: 0;
  border-bottom: 0;
  color: #69727c;
}

.agent-trace summary {
  justify-content: flex-start;
  gap: 10px;
  padding: 9px 0;
  color: #7f8983;
  font-size: 12px;
  font-weight: 400;
}

.agent-trace summary small {
  margin-left: auto;
  color: #a3aba6;
  font-size: 11px;
  font-weight: 400;
}

.agent-trace summary svg:last-child {
  transition: transform 160ms ease;
}

.agent-trace[open] summary svg:last-child {
  transform: rotate(180deg);
}

.agent-trace__list {
  gap: 8px;
  padding: 3px 0 11px 3px;
}

.agent-trace__item {
  grid-template-columns: 16px minmax(0, 1fr);
  gap: 8px;
}

.agent-trace__item strong {
  color: #4e5964;
  font-size: 12px;
  font-weight: 650;
}

.agent-trace__item span {
  font-size: 11px;
  line-height: 1.4;
}

.agent-citations,
.agent-recommendations {
  gap: 6px;
  margin-top: 13px;
}

.agent-citations__label,
.agent-recommendations__label {
  font-size: 12px;
}

.agent-citations a,
.agent-recommendations button {
  min-height: 28px;
  padding: 0 9px;
  border-color: #dfe9e1;
  border-radius: 999px;
  background: #f6fbf6;
  color: #4d815d;
  font-size: 12px;
}

.chat-message__trace-id {
  gap: 8px;
  margin-top: 10px;
  color: #adb3ba;
  font-size: 10px;
}

.chat-message__error {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
  color: #bd5a63;
  font-size: 12px;
}

.chat-message__actions {
  display: flex;
  gap: 2px;
  margin-top: 8px;
}

.chat-message__actions button {
  display: grid;
  width: 26px;
  height: 26px;
  place-items: center;
  border: 0;
  border-radius: 7px;
  background: transparent;
  color: #9aa1aa;
  cursor: pointer;
}

.chat-message__actions button:hover {
  background: #f2f4f5;
  color: #4f5963;
}

.chat-message__body--typing {
  display: inline-flex;
  gap: 5px;
  padding: 8px 0;
}

.chat-message__body--typing span {
  width: 6px;
  height: 6px;
  background: #7ca588;
}

.jump-to-latest {
  position: absolute;
  right: 50%;
  bottom: 156px;
  z-index: 3;
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  border: 1px solid #dfe5e1;
  border-radius: 50%;
  background: #ffffff;
  color: #5f7867;
  box-shadow: 0 5px 18px rgba(44, 63, 51, 0.12);
  cursor: pointer;
  transform: translateX(50%);
}

.chat-workspace--empty {
  padding: 0 24px;
}

.empty-guide {
  width: min(700px, 100%);
  grid-template-columns: minmax(0, 1fr) 180px;
  column-gap: 28px;
  transform: none;
}

.empty-guide__copy {
  padding-bottom: 24px;
}

.empty-guide__copy h1 {
  font-size: clamp(32px, 3vw, 44px);
}

.empty-guide__copy p {
  margin-top: 10px;
  font-size: clamp(17px, 1.5vw, 22px);
  line-height: 1.45;
}

.empty-guide__visual {
  height: 190px;
}

.composer-stack,
.chat-workspace--empty .composer-stack,
.chat-workspace--active .composer-stack {
  width: min(900px, calc(100% - 48px));
  min-width: 0;
  max-width: 900px;
  transform: none;
}

.chat-workspace--empty .composer-stack {
  position: relative;
  margin: 0 auto;
}

.chat-workspace--active .composer-stack {
  bottom: 20px;
}

.chat-composer {
  gap: 10px;
  min-height: 116px;
  padding: 14px 16px 12px;
  border: 1px solid #d8dee2;
  border-radius: 20px;
}

.chat-composer:focus-within {
  border-color: #9ab7a1;
}

.chat-composer textarea {
  min-height: 38px;
  max-height: 120px;
  font-size: 15px;
  font-weight: 450;
  line-height: 1.5;
}

.chat-composer textarea::placeholder {
  color: #a1a9ae;
}

.composer-toolbar {
  gap: 12px;
}

.composer-chips {
  gap: 7px;
}

.composer-chip {
  height: 30px;
  gap: 6px;
  padding: 0 9px;
  border-color: #e1e6e8;
  border-radius: 999px;
  color: #5b656d;
  font-size: 12px;
  font-weight: 620;
}

.composer-chip svg {
  width: 14px;
  height: 14px;
}

.composer-chip--model i {
  height: 14px;
}

.composer-tools {
  gap: 2px;
}

.composer-tools button,
.composer-send {
  width: 32px;
  height: 32px;
}

.composer-tools button svg {
  width: 17px;
  height: 17px;
}

.composer-send {
  background: #587b63 !important;
}

.composer-stop {
  background: #6c7770 !important;
}

.composer-prompts {
  gap: 7px;
  padding-left: 2px;
}

.composer-prompts button {
  min-height: 30px;
  gap: 6px;
  padding: 0 11px;
  border-color: #e1e7e3;
  color: #63716a;
  font-size: 12px;
  font-weight: 620;
}

.composer-notice {
  margin: -2px 0 0;
  color: #718178;
  font-size: 11px;
}

.composer-prompts button svg {
  width: 14px;
  height: 14px;
}

@media (max-width: 900px) {
  .desktop-shell {
    grid-template-columns: 210px minmax(0, 1fr);
  }

  .chat-scroll,
  .composer-stack,
  .chat-workspace--empty .composer-stack,
  .chat-workspace--active .composer-stack {
    width: min(760px, calc(100% - 32px));
  }

  .chat-message__content {
    font-size: 15px;
  }
}

/* The active view reserves real space for the composer. Its height can grow
   with attachments or Shift+Enter without hiding the newest answer token. */
.chat-workspace--active {
  display: flex;
  min-height: 0;
  flex-direction: column;
}

.chat-workspace--active .chat-scroll {
  flex: 1 1 auto;
  min-height: 0;
  padding-bottom: 28px;
}

.chat-workspace--active .composer-stack {
  position: relative;
  right: auto;
  bottom: auto;
  left: auto;
  flex: 0 0 auto;
  margin: 0 auto 18px;
  transform: none;
}

.chat-workspace--empty {
  justify-content: flex-start;
  padding-top: 0;
}

.chat-workspace--empty .empty-guide {
  margin-top: clamp(120px, 24vh, 220px);
}

.chat-workspace--empty .composer-stack {
  margin-top: auto;
  margin-bottom: 18px;
}

/* Empty state keeps the welcome pair centered while the composer stays docked. */
.chat-workspace--empty {
  justify-content: center;
  padding: 0 24px 150px;
}

.chat-workspace--empty .empty-guide {
  margin: 0 auto;
  transform: none;
}

.chat-workspace--empty .composer-stack {
  position: absolute;
  right: 24px;
  bottom: 18px;
  left: 24px;
  width: min(900px, calc(100% - 48px));
  margin: 0 auto;
  transform: none;
}

.composer-stack .jump-to-latest {
  top: -44px;
  right: 50%;
  bottom: auto;
}

.history-empty {
  margin: 8px 6px 0;
  color: #a0aaa3;
  font-size: 12px;
}

/* Keep the process header on the same baseline as the assistant avatar and
   render each safe, user-facing step as a connected execution timeline. */
.agent-trace {
  margin-top: 0;
  padding-bottom: 1px;
  border: 0;
}

.agent-trace summary {
  min-height: 40px;
  padding: 0;
}

.agent-trace summary > span {
  min-height: 40px;
}

.agent-trace summary:focus {
  outline: none;
}

.agent-trace summary:focus-visible {
  outline: 2px solid #a8d5b3;
  outline-offset: 3px;
  border-radius: 6px;
}

.agent-trace__timeline {
  position: relative;
  display: grid;
  gap: 0;
  padding: 4px 0 8px;
}

.agent-trace__timeline::before {
  display: none;
}

.agent-trace__item:not(:last-child)::after {
  position: absolute;
  top: 15px;
  bottom: -15px;
  left: 8px;
  width: 2px;
  background: linear-gradient(180deg, #d4e8da 0%, #c8dfd0 100%);
  content: '';
}

.agent-trace__item {
  position: relative;
  display: grid;
  grid-template-columns: 18px minmax(0, 1fr);
  gap: 10px;
  align-items: start;
  min-height: 44px;
  padding: 6px 0;
}

.agent-trace__node {
  position: relative;
  z-index: 1;
  display: grid !important;
  width: 18px;
  height: 18px;
  min-height: 18px;
  margin: 0 !important;
  place-items: center;
  overflow: visible !important;
  border-radius: 50%;
  background: #ffffff;
  color: #9ba5ad;
}

.agent-trace__node svg {
  display: block;
  width: 16px;
  height: 16px;
}

.agent-trace__item > div {
  min-width: 0;
  padding-top: 0;
}

.agent-trace__item > div > strong {
  display: block;
  color: #89928d;
  font-size: 12px;
  font-weight: 400;
  line-height: 1.4;
}

.agent-trace__item > div > span {
  display: -webkit-box;
  margin-top: 2px;
  overflow: hidden;
  color: #a9b0ac;
  font-size: 10px;
  font-weight: 400;
  line-height: 1.4;
  overflow-wrap: anywhere;
  white-space: normal;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.chat-message__content--streaming::after {
  display: inline-block;
  width: 2px;
  height: 1.05em;
  margin-left: 3px;
  vertical-align: -0.15em;
  border-radius: 2px;
  background: #5d8b69;
  content: '';
  animation: desktop-stream-caret 860ms steps(1, end) infinite;
}

.agent-trace__item--running > div > strong {
  color: #82978a;
}

.agent-trace__item--error > div > strong {
  color: #ab8589;
}

.agent-trace__icon--done {
  color: #58b97f;
}

.agent-trace__icon--error {
  color: #e46c78;
}

.agent-trace__spinner {
  display: block !important;
  width: 11px;
  height: 11px;
  margin: 0 !important;
  border: 2px solid #d8e9dc;
  border-top-color: #5b9b6d;
  border-radius: 50%;
  animation: typing 900ms linear infinite;
}

@media (prefers-reduced-motion: reduce) {
  .agent-trace__spinner {
    animation: none;
  }

  .chat-message__content--streaming::after {
    animation: none;
  }
}

@keyframes desktop-stream-caret {
  0%,
  45% { opacity: 1; }

  46%,
  100% { opacity: 0; }
}

/* Keep the first-load welcome and composer together in the workspace. Once a
   conversation has messages, the active flex layout keeps the composer docked
   at the bottom of the conversation area. */
.chat-workspace--empty {
  display: flex;
  align-items: center;
  flex-direction: column;
  justify-content: center;
  gap: 24px;
  padding: 24px;
}

.chat-workspace--empty .empty-guide {
  flex: 0 0 auto;
  width: min(700px, 100%);
  margin: 0;
  transform: none;
}

.chat-workspace--empty .composer-stack {
  position: relative;
  inset: auto;
  z-index: 2;
  width: min(900px, 100%);
  margin: 0;
  transform: none;
}

.chat-composer {
  box-shadow: none;
}

.chat-composer:focus-within {
  border-color: #111111;
  box-shadow: none;
}

/* Agent palette: a warm blush surface with the existing green brand as a
   supporting tone. Keep the canvas and sidebar neutral so the selected states
   remain intentional rather than tinting the whole navigation rail. */
.ai-desktop-page {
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

.ai-sidebar {
  background: #FAFAFA;
  border-right-color: #EEE8E5;
}

.nav-item {
  color: #5C625F;
}

.nav-item:hover {
  background: var(--agent-neutral-hover);
  color: var(--agent-warm-ink);
}

.nav-item--active,
.nav-item--active:hover {
  background: var(--agent-warm-surface);
  color: var(--agent-warm-ink-strong);
  box-shadow: none;
}

.nav-item--active svg {
  color: var(--agent-accent);
}

.history-item:hover {
  background: var(--agent-neutral-hover);
}

.history-item--active,
.history-item--active:hover {
  background: var(--agent-warm-surface);
  box-shadow: none;
}

.new-chat-button:hover,
.workspace-menu-toggle:hover {
  background: var(--agent-neutral-hover);
  color: var(--agent-warm-ink-strong);
}

/* Assistant replies stay prose-first; user replies get the warm visual cue. */
.chat-message--assistant > .chat-message__body {
  background: transparent;
  border: 0;
  box-shadow: none;
}

.chat-message--user > .chat-message__body,
.chat-message__body--user {
  background: #f7f7f7 !important;
  border: 0 !important;
  border-radius: 5px !important;
  color: #343a40 !important;
  box-shadow: none !important;
}

.chat-message__body--user time {
  color: #A86C62;
}

/* The composer uses a quiet hairline and a clear focus border, without a
   drop shadow competing with the conversation. */
.chat-composer {
  border-color: var(--agent-neutral-border);
  background: #FFFFFF;
  box-shadow: none;
}

.chat-composer:hover {
  border-color: #D9C8C3;
}

.chat-composer:focus-within {
  border-color: var(--agent-accent);
  outline: 2px solid rgba(201, 110, 97, 0.16);
  outline-offset: 1px;
  box-shadow: none;
}

.composer-chip {
  border-color: var(--agent-neutral-border);
  background: #FFFFFF;
  color: #56615C;
}

.composer-chip:hover,
.composer-chip--active {
  border-color: var(--agent-warm-border-strong);
  background: var(--agent-warm-surface);
  color: var(--agent-warm-ink-strong);
}

.composer-tools button:hover {
  background: var(--agent-neutral-hover);
  color: var(--agent-warm-ink-strong);
}

.composer-send {
  background: var(--agent-accent) !important;
  color: #FFFFFF !important;
  box-shadow: none;
}

.composer-send:hover {
  background: var(--agent-accent-hover) !important;
}

.composer-send:disabled {
  background: var(--agent-accent-muted) !important;
  color: #FFFFFF !important;
  box-shadow: none;
}

.composer-stop {
  background: #8D776F !important;
}

/* Warm prompts are actionable chips, distinct from the stronger send CTA. */
.agent-recommendations__label {
  color: #A36B61;
}

.agent-recommendations__label svg {
  color: var(--agent-accent);
}

.agent-recommendations button,
.composer-prompts button {
  border-color: var(--agent-warm-border);
  background: var(--agent-warm-surface);
  color: var(--agent-warm-ink);
  box-shadow: none;
}

.agent-recommendations button:hover,
.composer-prompts button:hover {
  border-color: var(--agent-warm-border-strong);
  background: var(--agent-warm-surface-hover);
  color: var(--agent-warm-ink-strong);
  box-shadow: none;
}

/* Image attachments stay compact, remain individually actionable, and use a
   neutral hairline instead of the message bubble treatment. */
.chat-message__image-preview,
.composer-attachment__preview {
  appearance: none;
  border-color: #d9d9d9;
}

.chat-message__image-preview:hover,
.composer-attachment__preview:hover {
  border-color: #bfc3c6;
}

.ai-image-preview {
  position: fixed;
  z-index: 1000;
  inset: 0;
  display: grid;
  place-items: center;
  padding: 32px;
  background: rgba(20, 24, 27, 0.72);
}

.ai-image-preview__image {
  display: block;
  max-width: min(92vw, 1200px);
  max-height: 88vh;
  border: 1px solid #d9d9d9;
  object-fit: contain;
}

.ai-image-preview__close {
  position: absolute;
  top: 20px;
  right: 24px;
  display: grid;
  width: 36px;
  height: 36px;
  place-items: center;
  padding: 0;
  border: 1px solid rgba(255, 255, 255, 0.65);
  border-radius: 50%;
  background: rgba(20, 24, 27, 0.52);
  color: #ffffff;
  cursor: pointer;
}

@media (max-width: 640px) {
  .ai-image-preview {
    padding: 18px;
  }

  .ai-image-preview__close {
    top: 14px;
    right: 14px;
  }
}

/* Keep the cross-product destinations visible without taking over the chat
   canvas. The rail can scroll on compact desktop widths while the sidebar
   toggle keeps its own left-side hit area. */
.agent-quick-nav {
  position: absolute;
  top: 18px;
  right: 20px;
  z-index: 6;
  display: flex;
  width: max-content;
  max-width: calc(100% - 72px);
  align-items: center;
  gap: 4px;
  overflow-x: auto;
  padding: 2px;
  scrollbar-width: none;
}

.agent-quick-nav::-webkit-scrollbar {
  display: none;
}

.agent-quick-nav__link {
  display: inline-flex;
  min-height: 34px;
  flex: 0 0 auto;
  align-items: center;
  gap: 6px;
  padding: 0 10px;
  border: 1px solid #e5e8eb;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.96);
  color: #59616b;
  cursor: pointer;
  font-size: 12px;
  font-weight: 650;
  line-height: 1;
  text-decoration: none;
  white-space: nowrap;
  transition:
    border-color 160ms ease,
    background 160ms ease,
    color 160ms ease;
}

.agent-quick-nav__link:hover {
  border-color: #cfd5d9;
  background: #f8f9fa;
  color: #252b31;
}

.agent-quick-nav__link svg {
  flex: 0 0 auto;
}

@media (max-width: 900px) {
  .agent-quick-nav {
    right: 12px;
    max-width: calc(100% - 58px);
    gap: 2px;
  }

  .agent-quick-nav__link {
    min-height: 32px;
    gap: 5px;
    padding: 0 8px;
    font-size: 11px;
  }

  .agent-quick-nav__link svg {
    width: 14px;
    height: 14px;
  }
}

/* shadcn-inspired agent surface: Zinc neutrals, hairline borders and compact
   controls keep the conversation content as the visual priority. */
.ai-desktop-page {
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

.desktop-shell,
.chat-workspace {
  background: #ffffff;
}

.ai-sidebar {
  background: var(--agent-muted);
  border-right-color: var(--agent-border);
}

.new-chat-button {
  min-height: 42px;
  gap: 10px;
  padding: 0 13px;
  border: 1px solid var(--agent-primary);
  border-radius: 6px;
  background: var(--agent-primary);
  color: var(--agent-primary-foreground);
  font-size: 14px;
  font-weight: 650;
  transition: background 160ms ease, border-color 160ms ease;
}

.new-chat-button:hover {
  border-color: #27272a;
  background: #27272a;
  color: var(--agent-primary-foreground);
  transform: none;
}

.new-chat-button svg {
  width: 16px;
  height: 16px;
  color: currentColor;
}

.nav-item {
  min-height: 38px;
  gap: 10px;
  padding: 0 12px;
  border-radius: 6px;
  color: var(--agent-muted-foreground);
  font-size: 13px;
  font-weight: 550;
  transition: background 160ms ease, color 160ms ease;
}

.nav-item:hover {
  background: var(--agent-muted);
  color: var(--agent-foreground);
  transform: none;
}

.nav-item--active,
.nav-item--active:hover {
  background: var(--agent-muted);
  color: var(--agent-foreground);
  font-weight: 650;
}

.nav-item--active svg {
  color: var(--agent-foreground);
}

.sidebar-divider {
  margin: 16px 10px;
  background: var(--agent-border);
}

.history-section__head {
  color: var(--agent-muted-foreground);
  font-size: 11px;
  font-weight: 650;
  letter-spacing: 0.02em;
  text-transform: uppercase;
}

.history-item {
  min-height: 48px;
  border: 1px solid transparent;
  border-radius: 6px;
}

.history-item:hover,
.history-item--active,
.history-item--active:hover {
  border-color: var(--agent-border);
  background: var(--agent-muted);
}

.history-item__main strong {
  color: var(--agent-foreground);
  font-size: 12px;
  font-weight: 600;
}

.history-item__main span {
  color: var(--agent-muted-foreground);
  font-size: 10px;
}

.history-item__actions button:hover {
  background: var(--agent-card);
  color: var(--agent-foreground);
}

.sidebar-user {
  margin-top: 14px;
  border-top: 1px solid var(--agent-border);
}

.sidebar-user strong {
  color: var(--agent-foreground);
  font-size: 12px;
  font-weight: 650;
}

.sidebar-user span {
  color: var(--agent-muted-foreground);
  font-size: 10px;
  font-weight: 500;
}

.sidebar-user button,
.workspace-menu-toggle {
  border: 1px solid transparent;
  border-radius: 6px;
}

.sidebar-user button:hover,
.workspace-menu-toggle:hover {
  border-color: var(--agent-border);
  background: var(--agent-muted);
  color: var(--agent-foreground);
}

.workspace-menu-toggle {
  width: 32px;
  height: 32px;
  border-color: var(--agent-border);
  background: var(--agent-card);
  color: var(--agent-muted-foreground);
}

.agent-quick-nav__link {
  min-height: 32px;
  gap: 6px;
  padding: 0 9px;
  border-color: var(--agent-border);
  border-radius: 6px;
  background: var(--agent-card);
  color: var(--agent-muted-foreground);
  font-size: 11px;
  font-weight: 550;
}

.agent-quick-nav__link:hover {
  border-color: var(--agent-ring);
  background: var(--agent-muted);
  color: var(--agent-foreground);
}

.empty-guide__copy h1 {
  color: var(--agent-foreground);
  font-size: clamp(32px, 3vw, 42px);
  font-weight: 700;
}

.empty-guide__eyebrow {
  display: block;
  margin-bottom: 10px;
  color: var(--agent-muted-foreground);
  font-size: 11px;
  font-weight: 650;
  letter-spacing: 0.08em;
}

.empty-guide__copy p {
  margin-top: 8px;
  max-width: 430px;
  color: var(--agent-muted-foreground);
  font-size: clamp(16px, 1.5vw, 20px);
  font-weight: 500;
  line-height: 1.55;
  white-space: normal;
}

.empty-guide__visual {
  background: transparent;
}

.empty-guide__visual::after {
  display: none;
}

@media (min-width: 1440px) {
  .empty-guide__visual img {
    transform: translateY(90px);
  }
}

.chat-scroll {
  width: min(820px, calc(100% - 48px));
  max-width: 820px;
  gap: 28px;
}

.chat-workspace--empty .composer-stack,
.chat-workspace--active .composer-stack {
  width: min(820px, calc(100% - 48px));
  max-width: 820px;
}

.chat-message {
  grid-template-columns: 34px minmax(0, 1fr);
  column-gap: 12px;
}

.chat-message--user {
  grid-template-columns: minmax(0, 1fr) 34px;
}

.chat-message__avatar {
  width: 34px !important;
  height: 34px !important;
  border: 1px solid var(--agent-border);
}

.chat-message--user > .chat-message__body,
.chat-message__body--user {
  width: fit-content;
  max-width: min(540px, 74%);
  padding: 12px 16px 10px !important;
  border: 1px solid rgba(148, 163, 184, 0.18) !important;
  border-radius: 18px 10px 18px 18px !important;
  background: #f8f9fb !important;
  box-shadow: none !important;
  color: #2f343b !important;
}

.chat-message--user .chat-message__content {
  color: inherit;
  font-weight: 500;
}

.chat-message__content {
  color: var(--agent-foreground);
  font-size: 14px;
  line-height: 1.7;
}

.chat-message__body time,
.chat-message__trace-id {
  color: var(--agent-muted-foreground);
}

.chat-message__body--user time {
  align-self: flex-end;
  margin-top: 4px;
  color: var(--agent-muted-foreground);
}

.agent-trace {
  margin-top: 0;
  padding-top: 10px;
  border-top: 0 !important;
  border-bottom: 0;
}

.chat-message--assistant > .chat-message__body {
  padding-top: 0;
}

.chat-message--assistant > .chat-message__avatar {
  margin-top: 0;
}

.chat-message--assistant > .chat-message__body > .agent-trace {
  margin-top: 0;
  padding-top: 0;
}

.chat-message--assistant > .chat-message__body > .agent-trace summary {
  min-height: 58px;
  padding-top: 0;
  padding-bottom: 0;
}

.agent-trace__summary-icon {
  flex: 0 0 auto;
}

.agent-trace summary {
  color: var(--agent-muted-foreground);
  font-size: 12px;
  font-weight: 600;
}

.agent-trace summary small {
  color: var(--agent-muted-foreground);
}

.agent-trace__item:not(:last-child)::after {
  background: var(--agent-border);
}

.agent-trace__node {
  background: var(--agent-background);
}

.agent-trace__item > div > strong {
  color: var(--agent-muted-foreground);
}

.agent-trace__item > div > span {
  color: #a1a1aa;
}

.agent-trace__icon--done {
  color: #16a34a;
}

.agent-trace__icon--error {
  color: #dc2626;
}

.agent-trace__spinner {
  border-color: var(--agent-border);
  border-top-color: var(--agent-primary);
}

.agent-citations,
.agent-recommendations {
  margin-top: 12px;
}

.agent-citations__label,
.agent-recommendations__label {
  color: var(--agent-muted-foreground);
  font-size: 11px;
}

.agent-recommendations__label svg {
  color: var(--agent-muted-foreground);
}

.agent-citations a,
.agent-recommendations button,
.composer-prompts button {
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

.agent-citations a:hover,
.agent-recommendations button:hover,
.composer-prompts button:hover {
  border-color: var(--agent-ring);
  background: var(--agent-muted);
  color: var(--agent-foreground);
  box-shadow: none;
}

.chat-message__actions button {
  border-radius: 6px;
  color: var(--agent-muted-foreground);
}

.chat-message__actions button:hover {
  background: var(--agent-muted);
  color: var(--agent-foreground);
}

.chat-composer {
  width: min(820px, 100%);
  min-height: 122px;
  gap: 10px;
  padding: 11px 14px 9px;
  border: 1px solid var(--agent-border);
  border-radius: 8px;
  background: var(--agent-card);
  box-shadow: 0 1px 2px rgba(24, 24, 27, 0.04);
}

.chat-composer:hover {
  border-color: var(--agent-ring);
}

.chat-composer:focus-within {
  border-color: var(--agent-ring);
  outline: 2px solid rgba(161, 161, 170, 0.22);
  outline-offset: 1px;
  box-shadow: 0 1px 2px rgba(24, 24, 27, 0.04);
}

.chat-composer textarea {
  min-height: 34px;
  max-height: 120px;
  color: var(--agent-foreground);
  font-size: 14px;
  font-weight: 450;
}

.chat-composer textarea::placeholder {
  color: #a1a1aa;
}

.composer-chip {
  height: 30px;
  gap: 6px;
  padding: 0 9px;
  border: 1px solid var(--agent-border);
  border-radius: 6px;
  background: var(--agent-card);
  color: var(--agent-muted-foreground);
  font-size: 11px;
  font-weight: 550;
}

.composer-chip:hover,
.composer-chip--active {
  border-color: var(--agent-primary);
  background: var(--agent-primary);
  color: var(--agent-primary-foreground);
}

.composer-chip--model:hover {
  border-color: var(--agent-ring);
  background: var(--agent-muted);
  color: var(--agent-foreground);
}

.composer-tools button,
.composer-send {
  width: 32px;
  height: 32px;
  border-radius: 6px;
}

.composer-tools {
  gap: 4px;
}

.composer-tools button {
  color: var(--agent-muted-foreground);
}

.composer-tools button:hover {
  background: var(--agent-muted);
  color: var(--agent-foreground);
}

.composer-send {
  border-radius: 50%;
  background: var(--agent-primary) !important;
  color: var(--agent-primary-foreground) !important;
}

.composer-tools button.composer-send {
  border-radius: 50%;
}

.composer-send:hover {
  background: #27272a !important;
  transform: none;
}

.composer-send:disabled {
  background: #d4d4d8 !important;
  color: #fafafa !important;
}

.composer-stop {
  background: #52525b !important;
}

.jump-to-latest {
  width: 32px;
  height: 32px;
  border: 1px solid var(--agent-border);
  border-radius: 6px;
  background: var(--agent-card);
  color: var(--agent-muted-foreground);
  box-shadow: 0 1px 2px rgba(24, 24, 27, 0.08);
}

.jump-to-latest:hover {
  background: var(--agent-muted);
  color: var(--agent-foreground);
}

.ai-image-preview__close {
  border-color: rgba(255, 255, 255, 0.5);
  border-radius: 6px;
}

button:focus-visible,
a:focus-visible,
summary:focus-visible {
  outline: 2px solid var(--agent-ring);
  outline-offset: 2px;
}

@media (max-width: 1320px) {
  .chat-message--assistant > .chat-message__body > .agent-trace summary {
    min-height: 40px;
  }
}

.chat-composer {
  position: relative;
  overflow: visible;
}

.composer-skill-selection {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  padding: 2px 0 0;
}

.composer-skill-selection__label,
.composer-skill-selection__meta,
.composer-skill-hint {
  color: var(--agent-muted-foreground);
  font-size: 12px;
}

.composer-skill-selection__chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border: 1px solid rgba(94, 106, 255, 0.24);
  border-radius: 999px;
  background: rgba(94, 106, 255, 0.09);
  color: #4250d6;
  font-size: 13px;
  font-weight: 700;
}

.composer-skill-selection__clear {
  display: inline-grid;
  width: 22px;
  height: 22px;
  place-items: center;
  border: 0;
  border-radius: 999px;
  background: transparent;
  color: var(--agent-muted-foreground);
}

.composer-skill-selection__clear:hover {
  background: rgba(24, 24, 27, 0.08);
  color: var(--agent-foreground);
}

.composer-skill-hint {
  margin: -8px 0 0;
}

.composer-skill-panel {
  position: absolute;
  right: 22px;
  bottom: calc(100% + 14px);
  left: 22px;
  z-index: 30;
  display: grid;
  gap: 8px;
  max-height: 280px;
  overflow: auto;
  padding: 14px;
  border: 1px solid rgba(148, 163, 184, 0.3);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.98);
  box-shadow: 0 18px 42px rgba(15, 23, 42, 0.14);
  backdrop-filter: blur(14px);
}

.composer-skill-panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  color: var(--agent-muted-foreground);
  font-size: 12px;
}

.composer-skill-panel__head strong {
  color: var(--agent-foreground);
  font-size: 14px;
}

.composer-skill-panel__item {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 10px;
  align-items: center;
  padding: 12px 14px;
  border: 1px solid rgba(226, 232, 240, 0.95);
  border-radius: 14px;
  background: #ffffff;
  color: var(--agent-foreground);
  text-align: left;
}

.composer-skill-panel__item:hover,
.composer-skill-panel__item--active {
  border-color: rgba(94, 106, 255, 0.24);
  background: rgba(94, 106, 255, 0.06);
}

.composer-skill-panel__item-main {
  display: grid;
  gap: 4px;
}

.composer-skill-panel__item-main strong {
  font-size: 14px;
}

.composer-skill-panel__item-main small,
.composer-skill-panel__item em {
  color: var(--agent-muted-foreground);
  font-size: 12px;
  font-style: normal;
}

.composer-skill-panel__empty {
  margin: 0;
  padding: 10px 2px 4px;
  color: var(--agent-muted-foreground);
  font-size: 12px;
}

/* 时间放在气泡外部，避免出现在消息卡片内 */
.chat-message {
  row-gap: 8px;
}

.chat-message > .chat-message__time {
  display: block;
  grid-row: 2;
  margin-top: 0;
  color: var(--agent-muted-foreground, #9aa1aa);
  font-size: 11px;
  font-weight: 500;
  line-height: 1;
}

.chat-message--assistant > .chat-message__time {
  grid-column: 2;
  justify-self: start;
}

.chat-message--user > .chat-message__time {
  grid-column: 1;
  justify-self: end;
  color: var(--agent-muted-foreground, #9aa1aa);
}

/* 账号菜单：只提供 AI 页面内的操作，不跳转个人主页 */
.sidebar-user .sidebar-user__menu {
  position: relative;
  flex: 0 0 auto;
}

.user-menu {
  position: absolute;
  right: 0;
  bottom: calc(100% + 8px);
  z-index: 20;
  width: 168px;
  padding: 6px;
  border: 1px solid var(--agent-border);
  border-radius: 8px;
  background: var(--agent-card);
  box-shadow: 0 12px 32px rgb(0 0 0 / 0.12);
}

.sidebar-user .user-menu__item {
  display: flex;
  align-items: center;
  justify-content: flex-start;
  gap: 8px;
  width: 100%;
  height: auto;
  min-height: 30px;
  padding: 8px 10px;
  border: 0;
  border-radius: 6px;
  background: transparent;
  color: var(--agent-foreground);
  cursor: pointer;
  font-family: inherit;
  font-size: 12px;
  font-weight: 550;
  text-align: left;
}

.sidebar-user .user-menu__item svg {
  width: 14px;
  height: 14px;
}

.user-menu__item:hover {
  background: var(--agent-muted);
}

.user-menu__item--danger {
  color: #b5655d;
}

.user-menu__item--danger:hover {
  background: rgb(181 101 93 / 0.08);
}

.user-menu-enter-active,
.user-menu-leave-active {
  transition: opacity 160ms ease, transform 160ms ease;
}

.user-menu-enter-from,
.user-menu-leave-to {
  opacity: 0;
  transform: translateY(4px);
}
</style>
