<template>
  <div>
    <section v-reveal class="container-nf page-hero">
      <LightRays />
      <p class="eyebrow mb-6">CURIOUS? ASK.</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(56px,10vw,140px)]">
          ASK ME<span class="text-acid">.</span>
        </h1>
        <div class="hero-side">
          <p>有什么好奇的都可以匿名问我。回答并审核后，问答会在这里公开展示。</p>
          <span class="count">{{ total }} Q&amp;A</span>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf question-body">
      <div class="compose">
        <div class="compose-head">
          <span class="eyebrow">ASK A QUESTION</span>
          <span class="compose-rule" />
        </div>
        <textarea
          v-model="content"
          maxlength="500"
          rows="4"
          placeholder="写下你想问的问题…（提交后等待站长回答）"
        />
        <input
          v-if="!auth.isLoggedIn"
          v-model="nickname"
          class="nickname-input"
          maxlength="30"
          type="text"
          placeholder="怎么称呼你（选填）"
        />
        <div class="form-actions">
          <span class="form-hint">
            {{ content.length }} / 500 · 可匿名提问，回答并审核后公开展示
          </span>
          <button :disabled="submitting || !content.trim()" @click="submit">
            {{ submitting ? '提交中…' : '提交提问' }}
          </button>
        </div>
        <p v-if="feedback" class="feedback" :class="{ error: feedbackError }">{{ feedback }}</p>
      </div>

      <div class="message-head">
        <span class="eyebrow">Q &amp; A</span>
        <span class="message-count">{{ total }} 条公开问答</span>
      </div>

      <div v-if="loading && questions.length === 0" class="state-text">问答加载中…</div>
      <div v-else-if="questions.length" class="message-list">
        <article v-for="question in questions" :key="question.id" class="message-item">
          <div class="message-avatar">
            <img
              v-if="question.avatar"
              :src="question.avatar"
              :alt="question.nickname || '头像'"
              loading="lazy"
            />
            <template v-else>{{ (question.nickname || 'A').slice(0, 1).toUpperCase() }}</template>
          </div>
          <div class="message-body">
            <div class="message-meta">
              <span class="message-name">{{ question.nickname || '匿名访客' }}</span>
              <span>{{ formatDateTime(question.createTime) }}</span>
            </div>
            <p class="message-content">{{ question.content }}</p>
            <div v-if="question.answerContent" class="owner-reply">
              <div class="owner-reply-head">
                <span class="owner-badge">站长回答</span>
                <span v-if="question.answerTime">{{ formatDateTime(question.answerTime) }}</span>
              </div>
              <p class="owner-reply-content">{{ question.answerContent }}</p>
            </div>
          </div>
        </article>
        <div v-if="hasMore" class="load-more">
          <button :disabled="loading" @click="loadMore">
            {{ loading ? '加载中…' : '加载更多' }}
            <ArrowDown :size="15" />
          </button>
        </div>
      </div>
      <div v-else class="state-text">还没有公开的问答。来做第一个提问的人吧。</div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ArrowDown } from 'lucide-vue-next'
import LightRays from '@/components/bits/LightRays.vue'
import { createQuestion, getQuestions, type QuestionVO } from '@/api/interaction'
import { useAuthStore } from '@/stores/auth'
import { useSiteStore } from '@/stores/site'
import { useSeo } from '@/composables/useSeo'
import { formatDateTime } from '@/lib/utils'

const PAGE_SIZE = 10

const auth = useAuthStore()
const site = useSiteStore()
const questions = ref<QuestionVO[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const content = ref('')
const nickname = ref('')
const submitting = ref(false)
const feedback = ref('')
const feedbackError = ref(false)

const hasMore = computed(() => questions.value.length < total.value)

useSeo(() => ({
  title: 'Questions · 提问箱',
  description: 'NOFRAME 提问箱：匿名或登录向站长提问，回答并审核后公开展示。',
  keywords: site.siteKeywords,
  canonical: '/questions',
}))

async function loadFirst() {
  loading.value = true
  try {
    const data = await getQuestions(1, PAGE_SIZE)
    questions.value = data.records
    total.value = data.total
    page.value = 1
  } catch {
    questions.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function loadMore() {
  if (loading.value || !hasMore.value) return
  loading.value = true
  try {
    const next = page.value + 1
    const data = await getQuestions(next, PAGE_SIZE)
    questions.value = [...questions.value, ...data.records]
    total.value = data.total
    page.value = next
  } catch {
    // 加载更多失败时保持当前列表
  } finally {
    loading.value = false
  }
}

async function submit() {
  const text = content.value.trim()
  if (!text) return
  feedback.value = ''
  submitting.value = true
  try {
    const payload: { content: string; nickname?: string } = { content: text }
    if (!auth.isLoggedIn) {
      const name = nickname.value.trim()
      if (name) payload.nickname = name
    }
    await createQuestion(payload)
    content.value = ''
    feedbackError.value = false
    feedback.value = '提问已提交，等待站长回答'
    await loadFirst()
  } catch (e) {
    feedbackError.value = true
    feedback.value = (e as Error).message
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  void loadFirst()
})
</script>

<style scoped>
.page-hero {
  position: relative;
  isolation: isolate;
  padding-top: 72px;
  padding-bottom: 40px;
}
.hero-row {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 32px;
}
.hero-row h1 {
  margin: 0;
}
.hero-side {
  max-width: 280px;
  padding-bottom: 14px;
}
.hero-side p {
  margin: 0 0 16px;
  font-size: 14px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.55);
}
.count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.2em;
  color: rgb(var(--acid-rgb));
}
.question-body {
  padding-bottom: 96px;
}
.compose {
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.02);
  padding: 22px;
}
.compose-head {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 16px;
}
.compose-rule {
  flex: 1;
  height: 1px;
  background: rgb(var(--paper-rgb) / 0.08);
}
.compose textarea {
  width: 100%;
  resize: vertical;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  background: rgb(var(--paper-rgb) / 0.02);
  padding: 16px;
  color: rgb(var(--paper-rgb));
  font-size: 14px;
  line-height: 1.7;
  outline: none;
  transition: border-color 0.2s;
}
.compose textarea:focus {
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.compose textarea::placeholder {
  color: rgb(var(--paper-rgb) / 0.25);
}
.nickname-input {
  width: 100%;
  margin-top: 12px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  background: rgb(var(--paper-rgb) / 0.02);
  padding: 12px 16px;
  color: rgb(var(--paper-rgb));
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s;
}
.nickname-input:focus {
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.nickname-input::placeholder {
  color: rgb(var(--paper-rgb) / 0.25);
}
.form-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 12px;
}
.form-hint {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.form-actions button {
  padding: 11px 24px;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  transition: background 0.2s, opacity 0.2s;
}
.form-actions button:hover:not(:disabled) {
  background: rgb(var(--paper-rgb));
  color: rgb(var(--ink-rgb));
}
.form-actions button:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}
.feedback {
  margin: 12px 0 0;
  font-size: 12px;
  color: rgb(var(--acid-rgb));
}
.feedback.error {
  color: rgb(var(--ember-rgb));
}
.message-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
  margin: 44px 0 8px;
}
.message-count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.32);
}
.state-text {
  padding: 48px 0;
  color: rgb(var(--paper-rgb) / 0.3);
  font-size: 13px;
  text-align: center;
}
.message-item {
  display: flex;
  gap: 16px;
  padding: 26px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.message-avatar {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  flex: none;
  border-radius: 999px;
  overflow: hidden;
  background: rgb(var(--acid-rgb) / 0.1);
  border: 1px solid rgb(var(--acid-rgb) / 0.25);
  color: rgb(var(--acid-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
  font-weight: 600;
}
.message-avatar img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.message-body {
  flex: 1;
  min-width: 0;
}
.message-meta {
  display: flex;
  align-items: baseline;
  gap: 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.message-name {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.85);
}
.message-content {
  margin: 12px 0 0;
  font-size: 14px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.65);
  white-space: pre-wrap;
  word-break: break-word;
}
.owner-reply {
  margin-top: 16px;
  padding: 14px 16px;
  border-left: 2px solid rgb(var(--acid-rgb) / 0.55);
  background: rgb(var(--acid-rgb) / 0.045);
}
.owner-reply-head {
  display: flex;
  align-items: center;
  gap: 12px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.owner-badge {
  padding: 3px 8px;
  border: 1px solid rgb(var(--acid-rgb) / 0.4);
  color: rgb(var(--acid-rgb));
  letter-spacing: 0.16em;
}
.owner-reply-content {
  margin: 10px 0 0;
  font-size: 13px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.72);
  white-space: pre-wrap;
  word-break: break-word;
}
.load-more {
  display: flex;
  justify-content: center;
  padding: 28px 0 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.load-more button {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 12px 26px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.6);
  transition: border-color 0.2s, color 0.2s;
}
.load-more button:hover:not(:disabled) {
  border-color: rgb(var(--acid-rgb) / 0.5);
  color: rgb(var(--acid-rgb));
}
.load-more button:disabled {
  opacity: 0.4;
}
@media (max-width: 720px) {
  .hero-row {
    flex-direction: column;
    align-items: flex-start;
  }
  .hero-side {
    padding-bottom: 0;
  }
  .form-actions {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
