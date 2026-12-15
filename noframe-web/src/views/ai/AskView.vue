<template>
  <div
    class="ask-app"
    :class="{ 'sidebar-collapsed': sidebarCollapsed, 'mobile-sidebar-open': mobileSidebarOpen }"
  >
    <button
      v-if="mobileSidebarOpen"
      type="button"
      class="sidebar-backdrop"
      aria-label="关闭侧边栏"
      @click="mobileSidebarOpen = false"
    />

    <aside class="ask-sidebar">
      <div class="sidebar-head">
        <RouterLink to="/" class="brand">
          <img src="/ai-mascot.gif" alt="" class="brand-logo" />
          <span class="brand-text">
            <strong>NOFRAME AI</strong>
            <small>SITE ASSISTANT</small>
          </span>
        </RouterLink>
        <button type="button" class="icon-btn desktop-only" title="收起侧边栏" @click="sidebarCollapsed = true">
          <PanelLeftClose :size="16" />
        </button>
        <button type="button" class="icon-btn mobile-only" title="关闭侧边栏" @click="mobileSidebarOpen = false">
          <X :size="16" />
        </button>
      </div>

      <div class="sidebar-actions">
        <button type="button" class="new-chat" @click="newChat">
          <Plus :size="16" />
          <span>新聊天</span>
        </button>
      </div>

      <div class="conv-section">
        <p class="conv-label">最近对话</p>
        <div class="conv-list">
          <div
            v-for="conversation in sortedConversations"
            :key="conversation.id"
            class="conv-item"
            :class="{ active: conversation.id === activeId }"
          >
            <button type="button" class="conv-select" @click="selectConversation(conversation.id)">
              <span class="conv-title">{{ conversation.title || '新聊天' }}</span>
              <span class="conv-time">{{ formatTime(conversation.updatedAt) }}</span>
            </button>
            <button type="button" class="conv-delete" title="删除对话" @click.stop="deleteConversation(conversation.id)">
              <Trash2 :size="13" />
            </button>
          </div>
          <p v-if="!sortedConversations.length" class="conv-empty">还没有对话</p>
        </div>
      </div>

      <div class="sidebar-foot">
        <div class="side-status">
          <i class="status-dot" :class="{ ready: aiStatus?.chatEnabled, indexing: aiStatus?.indexing }" />
          <span>{{ shortStatus }}</span>
        </div>
        <div class="side-actions">
          <ThemeToggle />
          <RouterLink to="/" class="back-home">
            <ArrowLeft :size="13" />
            返回 NOFRAME
          </RouterLink>
        </div>
      </div>
    </aside>

    <main class="ask-main">
      <header class="main-head">
        <button type="button" class="icon-btn mobile-only" title="打开侧边栏" @click="mobileSidebarOpen = true">
          <Menu :size="17" />
        </button>
        <button
          v-if="sidebarCollapsed"
          type="button"
          class="icon-btn desktop-only"
          title="展开侧边栏"
          @click="sidebarCollapsed = false"
        >
          <PanelLeftOpen :size="17" />
        </button>
        <span class="main-title">{{ activeTitle }}</span>
        <span class="head-meta">{{ statusLabel }}</span>
      </header>

      <div v-if="aiStatus && !aiStatus.chatEnabled" class="status-banner">
        <template v-if="!aiStatus.enabled">站内 AI 尚未启用，管理员可在后台「系统设置 → AI / 语义检索」中开启。</template>
        <template v-else-if="!aiStatus.searchEnabled">语义检索配置不完整，请先在后台填写 Base URL、Embedding 模型与维度。</template>
        <template v-else>语义检索已就绪，但尚未配置 Chat 模型，暂时无法生成回答。</template>
      </div>

      <div ref="messagesEl" class="chat-scroll" @scroll="onChatScroll">
        <div v-if="!activeMessages.length" class="welcome">
          <img src="/ai-mascot.gif" alt="" class="welcome-logo" />
          <p class="welcome-eyebrow">NOFRAME AI ASSISTANT</p>
          <h1>有什么可以帮你？</h1>
          <p class="welcome-desc">可以正常连续对话，也可以问我站内文章、笔记、作品和项目相关的问题。</p>
          <div class="welcome-grid">
            <button
              v-for="item in suggestions"
              :key="item"
              type="button"
              :disabled="!ready"
              @click="askSuggestion(item)"
            >
              <span>{{ item }}</span>
              <ArrowUpRight :size="14" />
            </button>
          </div>
        </div>

        <div v-else class="chat-thread">
          <div v-for="message in activeMessages" :key="message.id" class="chat-row" :class="message.role">
            <div class="chat-avatar" :class="message.role" aria-hidden="true">
              <img v-if="message.role === 'assistant'" src="/ai-mascot.gif" alt="" />
              <img v-else-if="userAvatar && !avatarFailed" :src="userAvatar" alt="" @error="avatarFailed = true" />
              <span v-else class="avatar-fallback">{{ userInitial }}</span>
            </div>
            <div class="chat-bubble">
              <template v-if="message.role === 'user'">
                <p class="user-text">{{ message.content }}</p>
              </template>

              <template v-else>
                <AskAnswerContent v-if="message.content" :content="message.content" />
                <div v-else-if="message.streaming" class="thinking">
                  <Sparkles :size="15" class="spin" />
                  正在思考并检索站内资料…
                </div>
                <span v-if="message.streaming && message.content" class="stream-cursor" />
                <p v-if="message.error" class="msg-error">{{ message.error }}</p>

                <details v-if="displaySources(message).length" class="sources-box">
                  <summary>参考来源 · {{ displaySources(message).length }}</summary>
                  <RouterLink
                    v-for="source in displaySources(message)"
                    :key="`${message.id}-${source.index}-${source.url}`"
                    :to="source.url"
                    class="source-card"
                  >
                    <span class="source-index">[{{ source.index }}]</span>
                    <span class="source-main">
                      <span class="source-head">
                        <strong>{{ source.title }}</strong>
                        <span v-if="source.heading" class="source-heading"># {{ source.heading }}</span>
                      </span>
                      <span class="source-snippet">{{ source.snippet }}</span>
                    </span>
                    <ArrowUpRight :size="14" class="source-arrow" />
                  </RouterLink>
                </details>
              </template>
            </div>
          </div>
        </div>
      </div>

      <div class="composer-wrap">
        <form class="composer" @submit.prevent="submit">
          <textarea
            v-model="question"
            rows="2"
            maxlength="1000"
            :disabled="!ready || streaming"
            placeholder="输入消息，和 NOFRAME AI 聊聊…"
            @keydown="onKeydown"
          />
          <div class="composer-foot">
            <span class="composer-hint">Enter 发送 · Shift + Enter 换行</span>
            <span class="counter">{{ question.length }} / 1000</span>
            <button v-if="streaming" type="button" class="send-btn stop" title="停止生成" @click="stop">
              <Square :size="13" />
            </button>
            <button v-else type="submit" class="send-btn" title="发送" :disabled="!ready || !question.trim()">
              <ArrowUp :size="17" />
            </button>
          </div>
        </form>
        <p class="composer-note">回答由 AI 生成，站内引用请以原文为准。</p>
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import {
  ArrowLeft,
  ArrowUp,
  ArrowUpRight,
  Menu,
  PanelLeftClose,
  PanelLeftOpen,
  Plus,
  Sparkles,
  Square,
  Trash2,
  X,
} from 'lucide-vue-next'
import ThemeToggle from '@/components/ThemeToggle.vue'
import AskAnswerContent from '@/components/AskAnswerContent.vue'
import {
  getAiStatus,
  streamAsk,
  type AiAskSource,
  type AiHistoryMessage,
  type AiStatusVO,
} from '@/api/ai'
import { useAuthStore } from '@/stores/auth'
import { useSeo } from '@/composables/useSeo'

interface ChatMessage {
  id: string
  role: 'user' | 'assistant'
  content: string
  sources: AiAskSource[]
  streaming?: boolean
  error?: string
  createdAt: number
}

interface Conversation {
  id: string
  title: string
  messages: ChatMessage[]
  createdAt: number
  updatedAt: number
}

const STORAGE_KEY = 'noframe_ai_conversations_v1'
const LEGACY_KEY = 'noframe_ask_conversation_v1'
const MAX_CONVERSATIONS = 30
const MAX_MESSAGES_PER_CONVERSATION = 100

const route = useRoute()
const auth = useAuthStore()
const aiStatus = ref<AiStatusVO | null>(null)
const avatarFailed = ref(false)
const statusFailed = ref(false)
const conversations = ref<Conversation[]>([])
const activeId = ref('')
const question = ref('')
const streaming = ref(false)
const sidebarCollapsed = ref(false)
const mobileSidebarOpen = ref(false)
const messagesEl = ref<HTMLElement | null>(null)
let controller: AbortController | null = null
let scrollTimer: number | null = null
let autoScroll = true

const ready = computed(() => aiStatus.value?.chatEnabled === true)
const userAvatar = computed(() => auth.user?.avatar || '')
const userInitial = computed(() => (auth.displayName || '访客').trim().slice(0, 1).toUpperCase() || '访')
const activeConversation = computed(() => conversations.value.find((item) => item.id === activeId.value) ?? null)
const activeMessages = computed(() => activeConversation.value?.messages ?? [])
const activeTitle = computed(() => activeConversation.value?.title || '新聊天')
const sortedConversations = computed(() => [...conversations.value].sort((a, b) => b.updatedAt - a.updatedAt))

const statusLabel = computed(() => {
  if (statusFailed.value) return 'AI 状态不可用'
  if (!aiStatus.value) return '正在连接…'
  if (!aiStatus.value.enabled) return 'AI 未启用'
  if (aiStatus.value.indexing) return '索引重建中'
  if (!aiStatus.value.searchEnabled) return 'Embedding 未配置'
  if (!aiStatus.value.chatEnabled) return 'Chat 未配置'
  return `在线 · ${aiStatus.value.chunkCount} 片段`
})

const shortStatus = computed(() => {
  if (statusFailed.value) return 'CONNECTION FAILED'
  if (!aiStatus.value) return 'CONNECTING…'
  if (!aiStatus.value.enabled) return 'AI DISABLED'
  if (aiStatus.value.indexing) return 'INDEXING…'
  if (!aiStatus.value.chatEnabled) return 'AI NOT READY'
  return `READY · ${aiStatus.value.chunkCount} CHUNKS`
})

const suggestions = [
  '你是什么模型？',
  'NOFRAME 的权限设计是怎么做的？',
  '这个站点用了哪些前端技术？',
  '最近有哪些学习笔记？',
]

useSeo(() => ({
  title: 'NOFRAME AI · 站内助手',
  description: '可以连续对话的 NOFRAME 站内 AI 助手，支持检索站内文章与笔记并标注来源。',
  keywords: '站内问答,AI,对话,RAG,NOFRAME',
  canonical: '/ask',
}))

function nextId() {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID()
  }
  return `id-${Date.now()}-${Math.random().toString(16).slice(2)}`
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return !!value && typeof value === 'object'
}

function sanitizeMessages(value: unknown): ChatMessage[] {
  if (!Array.isArray(value)) {
    return []
  }
  return value
    .filter(isRecord)
    .map((item): ChatMessage => ({
      id: typeof item.id === 'string' ? item.id : nextId(),
      role: item.role === 'user' ? 'user' : 'assistant',
      content: typeof item.content === 'string' ? item.content : '',
      sources: Array.isArray(item.sources) ? (item.sources as AiAskSource[]) : [],
      createdAt: typeof item.createdAt === 'number' ? item.createdAt : Date.now(),
      streaming: false,
    }))
    .filter((item) => item.content.trim() || item.sources.length)
    .slice(-MAX_MESSAGES_PER_CONVERSATION)
}

function titleFromMessages(messages: ChatMessage[]) {
  const first = messages.find((item) => item.role === 'user' && item.content.trim())
  if (!first) {
    return '新聊天'
  }
  const text = first.content.replace(/\s+/g, ' ').trim()
  return text.length > 30 ? `${text.slice(0, 30)}…` : text
}

function sanitizeConversations(value: unknown): Conversation[] {
  if (!Array.isArray(value)) {
    return []
  }
  return value
    .filter(isRecord)
    .map((item): Conversation => {
      const messages = sanitizeMessages(item.messages)
      return {
        id: typeof item.id === 'string' ? item.id : nextId(),
        title: typeof item.title === 'string' && item.title.trim() ? item.title : titleFromMessages(messages),
        messages,
        createdAt: typeof item.createdAt === 'number' ? item.createdAt : Date.now(),
        updatedAt: typeof item.updatedAt === 'number' ? item.updatedAt : Date.now(),
      }
    })
    .filter((item) => item.messages.length > 0)
}

function restoreState() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (raw) {
      const parsed = JSON.parse(raw) as unknown
      if (isRecord(parsed)) {
        conversations.value = sanitizeConversations(parsed.conversations)
        const storedActive = typeof parsed.activeId === 'string' ? parsed.activeId : ''
        activeId.value = conversations.value.some((item) => item.id === storedActive) ? storedActive : (conversations.value[0]?.id ?? '')
      }
    }
    if (!conversations.value.length) {
      const legacyRaw = localStorage.getItem(LEGACY_KEY)
      if (legacyRaw) {
        const messages = sanitizeMessages(JSON.parse(legacyRaw) as unknown)
        if (messages.length) {
          const now = Date.now()
          const conversation: Conversation = {
            id: nextId(),
            title: titleFromMessages(messages),
            messages,
            createdAt: now,
            updatedAt: now,
          }
          conversations.value = [conversation]
          activeId.value = conversation.id
        }
      }
    }
  } catch {
    conversations.value = []
    activeId.value = ''
  }
}

function persistState() {
  try {
    const data = {
      activeId: activeId.value,
      conversations: [...conversations.value]
        .sort((a, b) => b.updatedAt - a.updatedAt)
        .slice(0, MAX_CONVERSATIONS)
        .map((conversation) => ({
          id: conversation.id,
          title: conversation.title,
          createdAt: conversation.createdAt,
          updatedAt: conversation.updatedAt,
          messages: conversation.messages
            .filter((item) => item.content.trim() || item.sources.length)
            .slice(-MAX_MESSAGES_PER_CONVERSATION)
            .map((item) => ({
              id: item.id,
              role: item.role,
              content: item.content,
              sources: item.sources,
              createdAt: item.createdAt,
            })),
        })),
    }
    localStorage.setItem(STORAGE_KEY, JSON.stringify(data))
    localStorage.removeItem(LEGACY_KEY)
  } catch {
    // 存储空间不足时忽略
  }
}

function findConversation(id: string) {
  return conversations.value.find((item) => item.id === id)
}

function findMessage(conversationId: string, messageId: string) {
  return findConversation(conversationId)?.messages.find((item) => item.id === messageId)
}

function displaySources(message: ChatMessage) {
  if (!message.sources.length) {
    return []
  }
  const cited = new Set<number>()
  for (const match of message.content.matchAll(/\[(\d+)]/g)) {
    cited.add(Number(match[1]))
  }
  if (!cited.size) {
    return []
  }
  const matched = message.sources.filter((source) => cited.has(source.index))
  return matched.length ? matched : message.sources
}

function formatTime(timestamp: number) {
  const date = new Date(timestamp)
  if (Number.isNaN(date.getTime())) {
    return ''
  }
  const now = new Date()
  const sameDay = date.getFullYear() === now.getFullYear()
    && date.getMonth() === now.getMonth()
    && date.getDate() === now.getDate()
  if (sameDay) {
    return `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
  }
  return `${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function onChatScroll() {
  const el = messagesEl.value
  if (!el) {
    return
  }
  autoScroll = el.scrollHeight - el.scrollTop - el.clientHeight < 140
}

function scrollToBottom(force = false) {
  if (force) {
    autoScroll = true
  }
  nextTick(() => {
    const el = messagesEl.value
    if (el && autoScroll) {
      el.scrollTop = el.scrollHeight
    }
  })
}

function scheduleScroll() {
  if (scrollTimer !== null) {
    return
  }
  scrollTimer = window.setTimeout(() => {
    scrollTimer = null
    scrollToBottom()
  }, 80)
}

async function loadStatus() {
  try {
    aiStatus.value = await getAiStatus()
    statusFailed.value = false
  } catch {
    aiStatus.value = null
    statusFailed.value = true
  }
}

function ensureActiveConversation(): Conversation {
  let conversation = findConversation(activeId.value)
  if (!conversation) {
    const id = nextId()
    const now = Date.now()
    conversations.value.unshift({
      id,
      title: '新聊天',
      messages: [],
      createdAt: now,
      updatedAt: now,
    })
    activeId.value = id
    conversation = findConversation(id) as Conversation
  }
  return conversation
}

function buildHistory(): AiHistoryMessage[] {
  return activeMessages.value
    .filter((item) => !item.streaming && item.content.trim())
    .slice(-20)
    .map((item) => ({ role: item.role, content: item.content }))
}

function askSuggestion(value: string) {
  if (!ready.value || streaming.value) {
    return
  }
  question.value = value
  void submit()
}

async function submit() {
  if (!ready.value || streaming.value) {
    return
  }
  const value = question.value.trim()
  if (!value) {
    return
  }

  const history = buildHistory()
  const conversation = ensureActiveConversation()
  const userMessage: ChatMessage = {
    id: nextId(),
    role: 'user',
    content: value,
    sources: [],
    createdAt: Date.now(),
  }
  const assistantMessage: ChatMessage = {
    id: nextId(),
    role: 'assistant',
    content: '',
    sources: [],
    streaming: true,
    createdAt: Date.now(),
  }
  conversation.messages.push(userMessage, assistantMessage)
  if (conversation.title === '新聊天') {
    conversation.title = titleFromMessages(conversation.messages)
  }
  conversation.updatedAt = Date.now()
  question.value = ''
  persistState()
  scrollToBottom(true)

  const conversationId = conversation.id
  const assistantId = assistantMessage.id
  streaming.value = true
  controller = new AbortController()
  try {
    await streamAsk(value, history, {
      onSources: (items) => {
        const message = findMessage(conversationId, assistantId)
        if (message) {
          message.sources = items
          persistState()
        }
      },
      onToken: (token) => {
        const message = findMessage(conversationId, assistantId)
        if (message) {
          message.content += token
          scheduleScroll()
        }
      },
    }, controller.signal)
  } catch (e) {
    const message = findMessage(conversationId, assistantId)
    if ((e as Error).name === 'AbortError') {
      if (message && !message.content) {
        message.content = '（已停止生成）'
      }
    } else if (message) {
      message.error = (e as Error).message
    }
  } finally {
    const message = findMessage(conversationId, assistantId)
    if (message) {
      message.streaming = false
    }
    const target = findConversation(conversationId)
    if (target) {
      target.updatedAt = Date.now()
    }
    streaming.value = false
    controller = null
    persistState()
    scrollToBottom()
  }
}

function stop() {
  controller?.abort()
}

function newChat() {
  if (streaming.value) {
    stop()
  }
  activeId.value = ''
  question.value = ''
  mobileSidebarOpen.value = false
  persistState()
  nextTick(() => {
    messagesEl.value?.scrollTo({ top: 0 })
  })
}

function selectConversation(id: string) {
  if (id === activeId.value) {
    mobileSidebarOpen.value = false
    return
  }
  if (streaming.value) {
    stop()
  }
  activeId.value = id
  mobileSidebarOpen.value = false
  scrollToBottom(true)
}

function deleteConversation(id: string) {
  if (streaming.value && activeId.value === id) {
    stop()
  }
  conversations.value = conversations.value.filter((item) => item.id !== id)
  if (activeId.value === id) {
    activeId.value = conversations.value[0]?.id ?? ''
  }
  persistState()
  scrollToBottom(true)
}

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Enter' && !event.shiftKey && !event.isComposing) {
    event.preventDefault()
    void submit()
  }
}

onMounted(async () => {
  restoreState()
  if (auth.isLoggedIn) {
    auth.fetchMe()
      .then(() => {
        avatarFailed.value = false
      })
      .catch(() => undefined)
  }
  await nextTick()
  scrollToBottom(true)
  await loadStatus()
  const query = typeof route.query.q === 'string' ? route.query.q.trim() : ''
  if (query && ready.value) {
    if (activeMessages.value.length) {
      newChat()
    }
    question.value = query
    await nextTick()
    void submit()
  }
})

onBeforeUnmount(() => {
  controller?.abort()
  if (scrollTimer !== null) {
    window.clearTimeout(scrollTimer)
  }
})
</script>

<style scoped>
.ask-app {
  display: flex;
  height: 100vh;
  height: 100dvh;
  overflow: hidden;
  background: rgb(var(--ink-rgb));
  color: rgb(var(--paper-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
}
.ask-sidebar {
  display: flex;
  flex: 0 0 280px;
  width: 280px;
  flex-direction: column;
  border-right: 1px solid rgb(var(--paper-rgb) / 0.08);
  background: rgb(var(--surface-2-rgb));
  transition: margin-left 0.22s ease;
}
.ask-app.sidebar-collapsed .ask-sidebar {
  margin-left: -280px;
}
.ask-main {
  display: flex;
  flex: 1;
  min-width: 0;
  min-height: 0;
  flex-direction: column;
  background:
    radial-gradient(58rem 34rem at 72% -12%, rgb(var(--acid-rgb) / 0.06), transparent 65%),
    rgb(var(--ink-rgb));
}
.sidebar-backdrop {
  display: none;
}
.sidebar-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 16px 14px 12px 16px;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  color: inherit;
  text-decoration: none;
}
.brand-logo {
  width: 36px;
  height: 36px;
  flex: none;
  border-radius: 8px;
}
.brand-text {
  display: flex;
  min-width: 0;
  flex-direction: column;
  line-height: 1.2;
}
.brand-text strong {
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.02em;
}
.brand-text small {
  margin-top: 3px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 7px;
  letter-spacing: 0.2em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.icon-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  flex: none;
  border: 1px solid transparent;
  border-radius: 8px;
  color: rgb(var(--paper-rgb) / 0.5);
  transition: all 0.2s;
}
.icon-btn:hover {
  border-color: rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.05);
  color: rgb(var(--paper-rgb));
}
.mobile-only {
  display: none;
}
.sidebar-actions {
  padding: 4px 12px 12px;
}
.new-chat {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 10px 12px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  border-radius: 10px;
  background: rgb(var(--paper-rgb) / 0.04);
  color: rgb(var(--paper-rgb) / 0.82);
  font-size: 13px;
  font-weight: 500;
  text-align: left;
  transition: all 0.2s;
}
.new-chat:hover {
  border-color: rgb(var(--acid-rgb) / 0.4);
  background: rgb(var(--acid-rgb) / 0.07);
  color: rgb(var(--acid-rgb));
}
.conv-section {
  display: flex;
  flex: 1;
  min-height: 0;
  flex-direction: column;
  padding: 4px 8px 8px;
}
.conv-label {
  margin: 6px 8px 8px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.28);
}
.conv-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding-right: 2px;
}
.conv-item {
  display: flex;
  align-items: center;
  gap: 2px;
  border-radius: 8px;
  transition: background 0.15s;
}
.conv-item:hover {
  background: rgb(var(--paper-rgb) / 0.05);
}
.conv-item.active {
  background: rgb(var(--paper-rgb) / 0.08);
  box-shadow: inset 2px 0 0 rgb(var(--acid-rgb));
}
.conv-select {
  display: flex;
  flex: 1;
  min-width: 0;
  flex-direction: column;
  align-items: flex-start;
  gap: 3px;
  padding: 9px 10px;
  text-align: left;
}
.conv-title {
  width: 100%;
  overflow: hidden;
  font-size: 12px;
  white-space: nowrap;
  text-overflow: ellipsis;
  color: rgb(var(--paper-rgb) / 0.72);
}
.conv-item.active .conv-title {
  color: rgb(var(--paper-rgb) / 0.92);
}
.conv-time {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  color: rgb(var(--paper-rgb) / 0.28);
}
.conv-delete {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  flex: none;
  margin-right: 4px;
  border-radius: 6px;
  color: rgb(var(--paper-rgb) / 0.28);
  opacity: 0;
  transition: all 0.15s;
}
.conv-item:hover .conv-delete,
.conv-item.active .conv-delete {
  opacity: 1;
}
.conv-delete:hover {
  background: rgb(var(--ember-rgb) / 0.12);
  color: rgb(var(--ember-rgb));
}
.conv-empty {
  margin: 18px 10px;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.28);
}
.sidebar-foot {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 14px 14px 16px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.side-status {
  display: flex;
  align-items: center;
  gap: 8px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: rgb(var(--paper-rgb) / 0.25);
}
.status-dot.ready {
  background: rgb(var(--acid-rgb));
  box-shadow: 0 0 8px rgb(var(--acid-rgb) / 0.65);
}
.status-dot.indexing {
  background: rgb(var(--fx-amber-rgb, 255 190 40));
}
.side-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}
.back-home {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.06em;
  color: rgb(var(--paper-rgb) / 0.45);
  transition: color 0.2s;
}
.back-home:hover {
  color: rgb(var(--acid-rgb));
}
.main-head {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 54px;
  flex: none;
  padding: 0 20px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.main-title {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
  text-overflow: ellipsis;
  color: rgb(var(--paper-rgb) / 0.85);
}
.head-meta {
  flex: none;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.status-banner {
  flex: none;
  padding: 10px 20px;
  border-bottom: 1px solid rgb(var(--fx-amber-rgb, 255 190 40) / 0.2);
  background: rgb(var(--fx-amber-rgb, 255 190 40) / 0.06);
  font-size: 12px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.58);
}
.chat-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 28px 24px 12px;
  scroll-behavior: smooth;
}
.welcome {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 100%;
  padding: 30px 0 40px;
  text-align: center;
}
.welcome-logo {
  width: 92px;
  height: 92px;
  margin-bottom: 18px;
  filter: drop-shadow(0 16px 30px rgb(0 0 0 / 0.25));
}
.welcome-eyebrow {
  margin: 0 0 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.24em;
  color: rgb(var(--acid-rgb));
}
.welcome h1 {
  margin: 0;
  font-size: clamp(26px, 3.2vw, 38px);
  font-weight: 600;
  letter-spacing: -0.03em;
}
.welcome-desc {
  margin: 14px 0 0;
  max-width: 460px;
  font-size: 13px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.42);
}
.welcome-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  width: 100%;
  max-width: 660px;
  margin-top: 30px;
}
.welcome-grid button {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  border-radius: 10px;
  background: rgb(var(--paper-rgb) / 0.025);
  color: rgb(var(--paper-rgb) / 0.6);
  font-size: 12px;
  text-align: left;
  transition: all 0.2s;
}
.welcome-grid button:hover:not(:disabled) {
  border-color: rgb(var(--acid-rgb) / 0.4);
  background: rgb(var(--acid-rgb) / 0.06);
  color: rgb(var(--acid-rgb));
}
.welcome-grid button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.welcome-grid button svg {
  flex: none;
  opacity: 0.5;
}
.chat-thread {
  display: flex;
  flex-direction: column;
  gap: 26px;
  max-width: 860px;
  margin: 0 auto;
  padding-bottom: 16px;
}
.chat-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  width: 100%;
}
.chat-row.user {
  flex-direction: row-reverse;
}
.chat-row.assistant {
  flex-direction: row;
}
.chat-avatar {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  flex: none;
  margin-top: 2px;
  overflow: hidden;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  border-radius: 8px;
  background: rgb(var(--surface-2-rgb));
}
.chat-avatar.assistant {
  border-color: rgb(var(--acid-rgb) / 0.3);
}
.chat-avatar img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.avatar-fallback {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 12px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.7);
}
.chat-bubble {
  min-width: 0;
  max-width: 100%;
}
.chat-row.user .chat-bubble {
  max-width: min(72%, 600px);
  padding: 11px 15px;
  border: 1px solid rgb(var(--acid-rgb) / 0.2);
  border-radius: 12px;
  background: rgb(var(--acid-rgb) / 0.08);
}
.chat-row.assistant .chat-bubble {
  flex: 1;
  padding-top: 3px;
}
.user-text {
  margin: 0;
  font-size: 14px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.9);
  white-space: pre-wrap;
  word-break: break-word;
}
.thinking {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 0;
  padding: 4px 0 10px;
  font-size: 13px;
  color: rgb(var(--paper-rgb) / 0.45);
}
.thinking .spin {
  animation: spin 1.4s linear infinite;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}
.stream-cursor {
  display: inline-block;
  width: 7px;
  height: 14px;
  margin-left: 3px;
  vertical-align: text-bottom;
  background: rgb(var(--acid-rgb) / 0.75);
  animation: blink 1s steps(2, start) infinite;
}
@keyframes blink {
  50% { opacity: 0; }
}
.msg-error {
  margin: 12px 0 0;
  padding: 10px 14px;
  border: 1px solid rgb(var(--ember-rgb) / 0.4);
  border-radius: 8px;
  color: rgb(var(--ember-rgb));
  font-size: 12px;
  line-height: 1.7;
}
.sources-box {
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.sources-box summary {
  cursor: pointer;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.source-card {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px 0 0;
  color: inherit;
  text-decoration: none;
}
.source-index {
  padding-top: 1px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--acid-rgb) / 0.75);
}
.source-main {
  display: flex;
  flex: 1;
  min-width: 0;
  flex-direction: column;
  gap: 5px;
}
.source-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  flex-wrap: wrap;
}
.source-head strong {
  font-size: 12px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.72);
  transition: color 0.2s;
}
.source-card:hover .source-head strong {
  color: rgb(var(--acid-rgb));
}
.source-heading {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.source-snippet {
  overflow: hidden;
  font-size: 11px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.38);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.source-arrow {
  flex-shrink: 0;
  margin-top: 3px;
  color: rgb(var(--paper-rgb) / 0.28);
}
.composer-wrap {
  flex: none;
  padding: 8px 24px 16px;
}
.composer {
  max-width: 860px;
  margin: 0 auto;
  border: 1px solid rgb(var(--paper-rgb) / 0.13);
  border-radius: 14px;
  background: rgb(var(--surface-rgb) / 0.72);
  transition: border-color 0.2s, box-shadow 0.2s;
}
.composer:focus-within {
  border-color: rgb(var(--acid-rgb) / 0.4);
  box-shadow: 0 12px 40px -24px rgb(var(--acid-rgb) / 0.35);
}
.composer textarea {
  display: block;
  width: 100%;
  min-height: 52px;
  max-height: 200px;
  padding: 14px 16px 4px;
  border: 0;
  background: transparent;
  outline: none;
  resize: none;
  color: rgb(var(--paper-rgb));
  font-family: inherit;
  font-size: 14px;
  line-height: 1.7;
}
.composer textarea::placeholder {
  color: rgb(var(--paper-rgb) / 0.28);
}
.composer-foot {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 6px 10px 10px 16px;
}
.composer-hint {
  flex: 1;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.05em;
  color: rgb(var(--paper-rgb) / 0.25);
}
.counter {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  color: rgb(var(--paper-rgb) / 0.25);
}
.send-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  flex: none;
  border-radius: 50%;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  transition: all 0.2s;
}
.send-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 6px 18px -8px rgb(var(--acid-rgb) / 0.7);
}
.send-btn:disabled {
  opacity: 0.3;
  cursor: not-allowed;
}
.send-btn.stop {
  background: rgb(var(--ember-rgb) / 0.15);
  border: 1px solid rgb(var(--ember-rgb) / 0.5);
  color: rgb(var(--ember-rgb));
}
.composer-note {
  max-width: 860px;
  margin: 8px auto 0;
  font-size: 10px;
  text-align: center;
  color: rgb(var(--paper-rgb) / 0.24);
}
@media (max-width: 860px) {
  .desktop-only {
    display: none;
  }
  .mobile-only {
    display: inline-flex;
  }
  .ask-sidebar {
    position: fixed;
    z-index: 40;
    top: 0;
    bottom: 0;
    left: 0;
    width: min(84vw, 300px);
    flex-basis: auto;
    margin-left: 0 !important;
    transform: translateX(-102%);
    transition: transform 0.24s ease;
    box-shadow: 18px 0 50px rgb(0 0 0 / 0.35);
  }
  .ask-app.mobile-sidebar-open .ask-sidebar {
    transform: translateX(0);
  }
  .sidebar-backdrop {
    position: fixed;
    z-index: 35;
    inset: 0;
    display: block;
    border: 0;
    background: rgb(0 0 0 / 0.45);
    backdrop-filter: blur(2px);
  }
  .chat-scroll {
    padding: 20px 14px 10px;
  }
  .welcome-grid {
    grid-template-columns: 1fr;
    max-width: 420px;
  }
  .chat-row.user .chat-bubble {
    max-width: 90%;
  }
  .composer-wrap {
    padding: 6px 12px 12px;
  }
  .composer-hint {
    display: none;
  }
  .composer-foot .counter {
    flex: 1;
  }
  .main-head {
    padding: 0 12px;
  }
}
</style>
