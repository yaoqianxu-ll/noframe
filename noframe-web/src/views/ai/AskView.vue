<template>
  <div>
    <section v-reveal class="container-nf ask-hero">
      <LightRays />
      <p class="eyebrow mb-6">CHAT / SITE MEMORY</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(52px,10vw,132px)]">ASK<span class="text-acid">.</span></h1>
        <div class="hero-side">
          <p>可以连续对话的站内 AI 助手。记得上下文；问到站内内容时，会检索文章与笔记并标注来源。</p>
          <span class="status-line">
            <i class="status-dot" :class="{ ready: aiStatus?.chatEnabled, indexing: aiStatus?.indexing }" />
            {{ statusLabel }}
          </span>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf ask-body">
      <div v-if="aiStatus && !aiStatus.chatEnabled" class="status-card">
        <p class="eyebrow mb-3">AI NOT READY</p>
        <p v-if="!aiStatus.enabled">站内 AI 问答尚未启用，管理员可在后台「系统设置 → AI / 语义检索」中开启。</p>
        <p v-else-if="!aiStatus.searchEnabled">语义检索配置不完整，请先在后台填写 Base URL、Embedding 模型与维度。</p>
        <p v-else>语义检索已就绪，但尚未配置 Chat 模型，暂时无法生成回答。可以先使用
          <RouterLink to="/search">关键词 / 语义搜索</RouterLink>。
        </p>
      </div>

      <div class="chat-panel">
        <div class="chat-head">
          <span class="panel-eyebrow">CONVERSATION</span>
          <span class="memory-note">对话记忆保存在当前浏览器</span>
          <button v-if="messages.length" type="button" class="clear-btn" :disabled="streaming" @click="clearConversation">
            清空对话
          </button>
        </div>

        <div ref="messagesEl" class="chat-messages">
          <div v-if="!messages.length" class="chat-empty">
            <p class="eyebrow mb-3">START A CONVERSATION</p>
            <p class="empty-tip">可以正常聊天，也可以问站内文章、笔记、作品和项目相关的问题。</p>
            <div class="suggestions">
              <button
                v-for="item in suggestions"
                :key="item"
                type="button"
                :disabled="!ready"
                @click="askSuggestion(item)"
              >
                {{ item }}
              </button>
            </div>
          </div>

          <div
            v-for="message in messages"
            :key="message.id"
            class="chat-row"
            :class="message.role"
          >
            <div class="chat-bubble">
              <div class="bubble-meta">
                <span>{{ message.role === 'user' ? 'YOU' : 'NOFRAME AI' }}</span>
              </div>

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
          <div ref="endEl" />
        </div>

        <form class="ask-form" @submit.prevent="submit">
          <textarea
            v-model="question"
            rows="2"
            maxlength="1000"
            :disabled="!ready || streaming"
            placeholder="输入问题，继续对话…"
            @keydown.meta.enter.prevent="submit"
            @keydown.ctrl.enter.prevent="submit"
          />
          <div class="ask-actions">
            <span class="counter">{{ question.length }} / 1000 · ⌘/Ctrl + Enter 发送</span>
            <button v-if="streaming" type="button" class="stop" @click="stop">
              <Square :size="12" />
              停止
            </button>
            <button v-else type="submit" class="send" :disabled="!ready || !question.trim()">
              <Send :size="14" />
              发送
            </button>
          </div>
        </form>
      </div>

      <p class="disclaimer">
        助手会结合对话上下文回答；涉及站内内容时优先引用已发布文章与笔记，仍可能存在偏差，重要信息请以原文为准。
      </p>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ArrowUpRight, Send, Sparkles, Square } from 'lucide-vue-next'
import LightRays from '@/components/bits/LightRays.vue'
import AskAnswerContent from '@/components/AskAnswerContent.vue'
import {
  getAiStatus,
  streamAsk,
  type AiAskSource,
  type AiHistoryMessage,
  type AiStatusVO,
} from '@/api/ai'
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

const STORAGE_KEY = 'noframe_ask_conversation_v1'
const MAX_STORED_MESSAGES = 60

const route = useRoute()
const aiStatus = ref<AiStatusVO | null>(null)
const statusFailed = ref(false)
const messages = ref<ChatMessage[]>([])
const question = ref('')
const streaming = ref(false)
const messagesEl = ref<HTMLElement | null>(null)
const endEl = ref<HTMLElement | null>(null)
let controller: AbortController | null = null
let scrollTimer: number | null = null

const ready = computed(() => aiStatus.value?.chatEnabled === true)
const statusLabel = computed(() => {
  if (statusFailed.value) return 'AI STATUS UNAVAILABLE'
  if (!aiStatus.value) return '正在检查 AI 状态…'
  if (!aiStatus.value.enabled) return 'AI NOT ENABLED'
  if (aiStatus.value.indexing) return '索引重建中'
  if (!aiStatus.value.searchEnabled) return 'EMBEDDING NOT CONFIGURED'
  if (!aiStatus.value.chatEnabled) return 'CHAT MODEL NOT CONFIGURED'
  return `READY · ${aiStatus.value.chunkCount} CHUNKS`
})

const suggestions = [
  '你是什么模型？',
  'NOFRAME 的权限设计是怎么做的？',
  '这个站点用了哪些前端技术？',
  '最近有哪些学习笔记？',
]

useSeo(() => ({
  title: 'Ask · 站内 AI 助手',
  description: '可以连续对话的 NOFRAME 站内 AI 助手，支持检索站内文章与笔记并标注来源。',
  keywords: '站内问答,AI,对话,RAG,NOFRAME',
  canonical: '/ask',
}))

function nextId() {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID()
  }
  return `msg-${Date.now()}-${Math.random().toString(16).slice(2)}`
}

function restoreMessages() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) return
    const data = JSON.parse(raw) as unknown
    if (!Array.isArray(data)) return
    messages.value = data
      .filter((item): item is Record<string, unknown> => !!item && typeof item === 'object')
      .map((item): ChatMessage => ({
        id: typeof item.id === 'string' ? item.id : nextId(),
        role: item.role === 'user' ? 'user' : 'assistant',
        content: typeof item.content === 'string' ? item.content : '',
        sources: Array.isArray(item.sources) ? (item.sources as AiAskSource[]) : [],
        createdAt: typeof item.createdAt === 'number' ? item.createdAt : Date.now(),
        streaming: false,
      }))
      .filter((item) => item.content.trim() || item.sources.length)
      .slice(-MAX_STORED_MESSAGES)
  } catch {
    messages.value = []
  }
}

function persistMessages() {
  try {
    const data = messages.value
      .filter((item) => item.content.trim() || item.sources.length)
      .slice(-MAX_STORED_MESSAGES)
      .map((item) => ({
        id: item.id,
        role: item.role,
        content: item.content,
        sources: item.sources,
        createdAt: item.createdAt,
      }))
    localStorage.setItem(STORAGE_KEY, JSON.stringify(data))
  } catch {
    // 存储空间不足时忽略
  }
}

function findMessage(id: string) {
  return messages.value.find((item) => item.id === id)
}

/**
 * 只在回答正文实际引用了 [编号] 时展示对应来源，避免普通闲聊也展示无关资料。
 */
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

function scrollToBottom() {
  nextTick(() => {
    const el = messagesEl.value
    if (el) {
      el.scrollTo({ top: el.scrollHeight, behavior: 'smooth' })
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

function askSuggestion(value: string) {
  if (!ready.value || streaming.value) return
  question.value = value
  void submit()
}

function buildHistory(): AiHistoryMessage[] {
  return messages.value
    .filter((item) => !item.streaming && item.content.trim() && (item.role === 'user' || item.role === 'assistant'))
    .slice(-20)
    .map((item) => ({ role: item.role, content: item.content }))
}

async function submit() {
  if (!ready.value || streaming.value) return
  const value = question.value.trim()
  if (!value) return

  const history = buildHistory()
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
  messages.value.push(userMessage, assistantMessage)
  question.value = ''
  persistMessages()
  scrollToBottom()

  const assistantId = assistantMessage.id
  streaming.value = true
  controller = new AbortController()
  try {
    await streamAsk(value, history, {
      onSources: (items) => {
        const message = findMessage(assistantId)
        if (message) {
          message.sources = items
          persistMessages()
        }
      },
      onToken: (token) => {
        const message = findMessage(assistantId)
        if (message) {
          message.content += token
          scheduleScroll()
        }
      },
    }, controller.signal)
  } catch (e) {
    const message = findMessage(assistantId)
    if ((e as Error).name === 'AbortError') {
      if (message && !message.content) {
        message.content = '（已停止生成）'
      }
    } else if (message) {
      message.error = (e as Error).message
      if (!message.content) {
        message.content = ''
      }
    }
  } finally {
    const message = findMessage(assistantId)
    if (message) {
      message.streaming = false
    }
    streaming.value = false
    controller = null
    persistMessages()
    scrollToBottom()
  }
}

function stop() {
  controller?.abort()
}

function clearConversation() {
  if (streaming.value) {
    controller?.abort()
  }
  messages.value = []
  persistMessages()
  scrollToBottom()
}

onMounted(async () => {
  restoreMessages()
  await nextTick()
  scrollToBottom()
  await loadStatus()
  const query = typeof route.query.q === 'string' ? route.query.q.trim() : ''
  if (query && ready.value) {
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
.ask-hero {
  position: relative;
  isolation: isolate;
  padding-top: 80px;
  padding-bottom: 44px;
}
.hero-row {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 32px;
  flex-wrap: wrap;
}
.hero-row h1 {
  margin: 0;
}
.hero-side {
  max-width: 340px;
  padding-bottom: 14px;
}
.hero-side p {
  margin: 0 0 16px;
  font-size: 13px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.45);
}
.status-line {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.14em;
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
  box-shadow: 0 0 10px rgb(var(--acid-rgb) / 0.7);
}
.status-dot.indexing {
  background: rgb(var(--fx-amber-rgb, 255 190 40));
}
.ask-body {
  max-width: 980px;
  padding-bottom: 100px;
}
.status-card {
  margin-bottom: 22px;
  padding: 20px 22px;
  border: 1px solid rgb(var(--fx-amber-rgb, 255 190 40) / 0.25);
  background: rgb(var(--fx-amber-rgb, 255 190 40) / 0.05);
  font-size: 13px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.55);
}
.status-card a {
  color: rgb(var(--acid-rgb));
}
.chat-panel {
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--surface-rgb) / 0.4);
}
.chat-head {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px 20px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.panel-eyebrow {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.24em;
  color: rgb(var(--acid-rgb));
}
.memory-note {
  flex: 1;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.06em;
  color: rgb(var(--paper-rgb) / 0.28);
}
.clear-btn {
  padding: 5px 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.45);
  transition: all 0.2s;
}
.clear-btn:hover:not(:disabled) {
  border-color: rgb(var(--ember-rgb) / 0.5);
  color: rgb(var(--ember-rgb));
}
.chat-messages {
  display: flex;
  flex-direction: column;
  gap: 22px;
  max-height: min(62vh, 680px);
  min-height: 260px;
  padding: 24px;
  overflow-y: auto;
}
.chat-empty {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 210px;
  text-align: center;
}
.empty-tip {
  margin: 0;
  font-size: 13px;
  color: rgb(var(--paper-rgb) / 0.42);
}
.suggestions {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 9px;
  margin-top: 22px;
}
.suggestions button {
  padding: 8px 14px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.5);
  transition: all 0.2s;
}
.suggestions button:hover:not(:disabled) {
  border-color: rgb(var(--acid-rgb) / 0.45);
  color: rgb(var(--acid-rgb));
}
.chat-row {
  display: flex;
  width: 100%;
}
.chat-row.user {
  justify-content: flex-end;
}
.chat-row.assistant {
  justify-content: flex-start;
}
.chat-bubble {
  min-width: 0;
  max-width: 100%;
}
.chat-row.user .chat-bubble {
  max-width: min(78%, 660px);
  padding: 12px 16px;
  border: 1px solid rgb(var(--acid-rgb) / 0.22);
  background: rgb(var(--acid-rgb) / 0.09);
}
.chat-row.assistant .chat-bubble {
  flex: 1;
}
.bubble-meta {
  margin-bottom: 7px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.18em;
  color: rgb(var(--paper-rgb) / 0.28);
}
.user-text {
  margin: 0;
  font-size: 15px;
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
  padding: 8px 0 14px;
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
  color: rgb(var(--ember-rgb));
  font-size: 12px;
  line-height: 1.7;
}
.sources-box {
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.sources-box summary {
  cursor: pointer;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.source-card {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px 0 0;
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
.ask-form {
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--surface-rgb) / 0.5);
  transition: border-color 0.2s;
}
.ask-form:focus-within {
  border-color: rgb(var(--acid-rgb) / 0.35);
}
.ask-form textarea {
  width: 100%;
  min-height: 82px;
  padding: 18px 20px 8px;
  border: 0;
  background: transparent;
  outline: none;
  resize: vertical;
  color: rgb(var(--paper-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 15px;
  line-height: 1.7;
}
.ask-form textarea::placeholder {
  color: rgb(var(--paper-rgb) / 0.28);
}
.ask-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 10px 16px 14px;
}
.counter {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.28);
}
.ask-actions button {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 9px 18px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  transition: all 0.2s;
}
.ask-actions .send {
  border: 1px solid rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  background: rgb(var(--acid-rgb));
}
.ask-actions .send:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}
.ask-actions .stop {
  border: 1px solid rgb(var(--ember-rgb) / 0.5);
  color: rgb(var(--ember-rgb));
}
.disclaimer {
  margin: 26px 0 0;
  font-size: 11px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.28);
}
@media (max-width: 768px) {
  .ask-hero {
    padding-top: 44px;
  }
  .chat-messages {
    max-height: 58vh;
    padding: 16px;
  }
  .chat-row.user .chat-bubble {
    max-width: 90%;
  }
  .chat-head {
    flex-wrap: wrap;
    gap: 8px;
  }
  .ask-actions {
    flex-wrap: wrap;
  }
}
</style>
