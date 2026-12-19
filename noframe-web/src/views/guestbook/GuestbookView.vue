<template>
  <div>
    <section v-reveal class="container-nf page-hero">
      <LightRays />
      <p class="eyebrow mb-6">SAY HELLO / LEAVE A TRACE</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(56px,10vw,140px)]">
          GUESTBOOK<span class="text-acid">.</span>
        </h1>
        <div class="hero-side">
          <p>路过就留句话吧。留言经站长审核后公开展示，也欢迎在这里交换想法。</p>
          <span class="count">{{ total }} MESSAGES</span>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf guestbook-body">
      <div class="compose">
        <div class="compose-head">
          <span class="eyebrow">WRITE A MESSAGE</span>
          <span class="compose-rule" />
        </div>
        <template v-if="auth.isLoggedIn">
          <textarea
            v-model="content"
            maxlength="1000"
            rows="4"
            placeholder="写下你想说的话…（提交后需要审核）"
          />
          <div class="form-actions">
            <span class="form-hint">{{ content.length }} / 1000 · 留言将在审核后公开展示</span>
            <button :disabled="submitting || !content.trim()" @click="submit">
              {{ submitting ? '提交中…' : '发表留言' }}
            </button>
          </div>
          <p v-if="feedback" class="feedback" :class="{ error: feedbackError }">{{ feedback }}</p>
        </template>
        <div v-else class="login-prompt">
          <p>登录后即可在留言板留下你的话。</p>
          <RouterLink :to="{ name: 'login', query: { redirect: route.fullPath } }" class="login-btn">
            登录 / 注册
            <ArrowUpRight :size="15" />
          </RouterLink>
        </div>
      </div>

      <div class="message-head">
        <span class="eyebrow">MESSAGES</span>
        <span class="message-count">{{ total }} 条公开留言</span>
      </div>

      <div v-if="loading && messages.length === 0" class="state-text">留言加载中…</div>
      <div v-else-if="messages.length" class="message-list">
        <article v-for="message in messages" :key="message.id" class="message-item">
          <div class="message-avatar">
            <img
              v-if="message.avatar"
              :src="message.avatar"
              :alt="message.nickname || '头像'"
              loading="lazy"
            />
            <template v-else>{{ (message.nickname || 'N').slice(0, 1).toUpperCase() }}</template>
          </div>
          <div class="message-body">
            <div class="message-meta">
              <span class="message-name">{{ message.nickname || '匿名用户' }}</span>
              <span>{{ formatDateTime(message.createTime) }}</span>
            </div>
            <p class="message-content">{{ message.content }}</p>
            <div v-if="message.replyContent" class="owner-reply">
              <div class="owner-reply-head">
                <span class="owner-badge">站长回复</span>
                <span v-if="message.replyTime">{{ formatDateTime(message.replyTime) }}</span>
              </div>
              <p class="owner-reply-content">{{ message.replyContent }}</p>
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
      <div v-else class="state-text">还没有留言。来做第一个留下话的人吧。</div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ArrowDown, ArrowUpRight } from 'lucide-vue-next'
import LightRays from '@/components/bits/LightRays.vue'
import { createGuestbookMessage, getGuestbookMessages, type GuestbookVO } from '@/api/interaction'
import { useAuthStore } from '@/stores/auth'
import { useSiteStore } from '@/stores/site'
import { useSeo } from '@/composables/useSeo'
import { formatDateTime } from '@/lib/utils'

const PAGE_SIZE = 10

const auth = useAuthStore()
const route = useRoute()
const site = useSiteStore()
const messages = ref<GuestbookVO[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const content = ref('')
const submitting = ref(false)
const feedback = ref('')
const feedbackError = ref(false)

const hasMore = computed(() => messages.value.length < total.value)

useSeo(() => ({
  title: 'Guestbook · 留言板',
  description: 'NOFRAME 留言板：访客留言与站长回复。',
  keywords: site.siteKeywords,
  canonical: '/guestbook',
}))

async function loadFirst() {
  loading.value = true
  try {
    const data = await getGuestbookMessages(1, PAGE_SIZE)
    messages.value = data.records
    total.value = data.total
    page.value = 1
  } catch {
    messages.value = []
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
    const data = await getGuestbookMessages(next, PAGE_SIZE)
    messages.value = [...messages.value, ...data.records]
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
    await createGuestbookMessage({ content: text })
    content.value = ''
    feedbackError.value = false
    feedback.value = '留言已提交，审核通过后将展示。'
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
.guestbook-body {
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
.login-prompt {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
  padding: 8px 2px;
  color: rgb(var(--paper-rgb) / 0.45);
  font-size: 13px;
}
.login-btn {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 10px 20px;
  border: 1px solid rgb(var(--acid-rgb) / 0.4);
  color: rgb(var(--acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
  transition: background 0.2s;
}
.login-btn:hover {
  background: rgb(var(--acid-rgb) / 0.08);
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
  .login-prompt {
    flex-direction: column;
    align-items: flex-start;
  }
  .form-actions {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
