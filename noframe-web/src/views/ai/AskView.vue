<template>
  <div>
    <section v-reveal class="container-nf ask-hero">
      <LightRays />
      <p class="eyebrow mb-6">RAG / SITE MEMORY</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(52px,10vw,132px)]">ASK<span class="text-acid">.</span></h1>
        <div class="hero-side">
          <p>基于站内文章与笔记回答问题。答案会标注参考资料，资料不足时会明确说明。</p>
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

      <form class="ask-form" @submit.prevent="submit">
        <textarea
          v-model="question"
          rows="3"
          maxlength="500"
          :disabled="!ready || streaming"
          placeholder="问点什么，例如：NOFRAME 的权限设计是怎么做的？"
          @keydown.meta.enter.prevent="submit"
          @keydown.ctrl.enter.prevent="submit"
        />
        <div class="ask-actions">
          <span class="counter">{{ question.length }} / 500 · ⌘/Ctrl + Enter 提问</span>
          <button v-if="streaming" type="button" class="stop" @click="stop">
            <Square :size="12" />
            停止
          </button>
          <button v-else type="submit" class="send" :disabled="!ready || !question.trim()">
            <Send :size="14" />
            提问
          </button>
        </div>
      </form>

      <div v-if="!answer && !streaming && !error" class="suggestions">
        <span class="suggestion-label">TRY ASKING</span>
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

      <p v-if="error" class="ask-error">{{ error }}</p>

      <article v-if="answer || streaming || sources.length" class="answer-panel">
        <div class="answer-head">
          <span class="panel-eyebrow">ANSWER</span>
          <span v-if="streaming" class="streaming">生成中…</span>
          <span v-else class="source-count">{{ sources.length }} 条参考资料</span>
        </div>
        <div v-if="answer" class="answer prose-noframe" v-html="html" />
        <p v-else-if="streaming" class="thinking">
          <Sparkles :size="15" class="spin" />
          正在检索站内资料并生成回答…
        </p>

        <div v-if="sources.length" class="sources">
          <p class="sources-title">参考来源</p>
          <RouterLink
            v-for="source in sources"
            :key="`${source.index}-${source.url}-${source.heading}`"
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
        </div>
      </article>

      <p class="disclaimer">
        回答由 AI 基于站内已发布内容生成，可能存在偏差；重要信息请以原文为准。
      </p>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ArrowUpRight, Send, Sparkles, Square } from 'lucide-vue-next'
import LightRays from '@/components/bits/LightRays.vue'
import { getAiStatus, streamAsk, type AiAskSource, type AiStatusVO } from '@/api/ai'
import { useMarkdown } from '@/composables/useMarkdown'
import { useSeo } from '@/composables/useSeo'

const route = useRoute()
const aiStatus = ref<AiStatusVO | null>(null)
const statusFailed = ref(false)
const question = ref('')
const answer = ref('')
const sources = ref<AiAskSource[]>([])
const error = ref('')
const streaming = ref(false)
let controller: AbortController | null = null

const answerRef = computed(() => answer.value)
const { html } = useMarkdown(answerRef)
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
  'NOFRAME 的权限设计是怎么做的？',
  '这个站点用了哪些前端技术？',
  '最近有哪些学习笔记？',
  '如何配置 OSS 上传？',
]

useSeo(() => ({
  title: 'Ask · 站内 AI 问答',
  description: '基于 NOFRAME 站内文章与笔记的 AI 问答，附参考来源。',
  keywords: '站内问答,AI,RAG,NOFRAME',
  canonical: '/ask',
}))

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

async function submit() {
  if (!ready.value || streaming.value) return
  const value = question.value.trim()
  if (!value) return
  answer.value = ''
  sources.value = []
  error.value = ''
  streaming.value = true
  controller = new AbortController()
  try {
    await streamAsk(value, {
      onSources: (items) => {
        sources.value = items
      },
      onToken: (token) => {
        answer.value += token
      },
    }, controller.signal)
  } catch (e) {
    if ((e as Error).name !== 'AbortError') {
      error.value = (e as Error).message
    }
  } finally {
    streaming.value = false
    controller = null
  }
}

function stop() {
  controller?.abort()
  controller = null
  streaming.value = false
}

onMounted(async () => {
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
})
</script>

<style scoped>
.ask-hero {
  position: relative;
  isolation: isolate;
  padding-top: 80px;
  padding-bottom: 48px;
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
  max-width: 330px;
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
  max-width: 920px;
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
.ask-form {
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  background: rgb(var(--surface-rgb) / 0.45);
  transition: border-color 0.2s;
}
.ask-form:focus-within {
  border-color: rgb(var(--acid-rgb) / 0.45);
}
.ask-form textarea {
  width: 100%;
  min-height: 126px;
  padding: 22px;
  border: 0;
  background: transparent;
  outline: none;
  resize: vertical;
  color: rgb(var(--paper-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 17px;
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
  padding: 12px 16px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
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
.suggestions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 9px;
  margin-top: 18px;
}
.suggestion-label {
  margin-right: 4px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.18em;
  color: rgb(var(--paper-rgb) / 0.28);
}
.suggestions button {
  padding: 7px 12px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.48);
  transition: all 0.2s;
}
.suggestions button:hover:not(:disabled) {
  border-color: rgb(var(--acid-rgb) / 0.45);
  color: rgb(var(--acid-rgb));
}
.ask-error {
  margin: 22px 0 0;
  padding: 14px 18px;
  border: 1px solid rgb(var(--ember-rgb) / 0.4);
  color: rgb(var(--ember-rgb));
  font-size: 13px;
}
.answer-panel {
  margin-top: 34px;
  padding: 28px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--surface-rgb) / 0.35);
}
.answer-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 22px;
  padding-bottom: 14px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.panel-eyebrow {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.24em;
  color: rgb(var(--acid-rgb));
}
.streaming,
.source-count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.streaming {
  color: rgb(var(--acid-rgb));
  animation: blink 1.4s ease-in-out infinite;
}
@keyframes blink {
  50% { opacity: 0.35; }
}
.answer {
  max-width: 780px;
}
.thinking {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 0;
  padding: 12px 0 22px;
  font-size: 13px;
  color: rgb(var(--paper-rgb) / 0.45);
}
.thinking .spin {
  animation: spin 1.4s linear infinite;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}
.sources {
  margin-top: 34px;
  padding-top: 22px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.sources-title {
  margin: 0 0 12px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.18em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.source-card {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 13px 0;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.07);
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
  gap: 6px;
}
.source-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  flex-wrap: wrap;
}
.source-head strong {
  font-size: 13px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.78);
  transition: color 0.2s;
}
.source-card:hover .source-head strong {
  color: rgb(var(--acid-rgb));
}
.source-heading {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.32);
}
.source-snippet {
  overflow: hidden;
  font-size: 11px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.4);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.source-arrow {
  flex-shrink: 0;
  margin-top: 3px;
  color: rgb(var(--paper-rgb) / 0.3);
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
  .answer-panel {
    padding: 20px;
  }
  .ask-actions {
    flex-wrap: wrap;
  }
}
</style>
