<template>
  <section class="comments" id="comments">
    <div class="comments-head">
      <div>
        <p class="eyebrow mb-3">DISCUSSION</p>
        <h2 class="display-title text-3xl md:text-5xl">
          评论
          <span class="count">({{ totalCount }})</span>
        </h2>
      </div>
      <p class="eyebrow">BE KIND · STAY CURIOUS</p>
    </div>

    <div v-if="auth.isLoggedIn" class="comment-form">
      <textarea
        v-model="content"
        maxlength="2000"
        placeholder="写下你的想法…（提交后需要审核）"
        rows="4"
      />
      <div class="form-actions">
        <span class="form-hint">{{ content.length }} / 2000 · 评论将在审核后展示</span>
        <button :disabled="submitting || !content.trim()" @click="submitComment">
          {{ submitting ? '提交中…' : '发表评论' }}
        </button>
      </div>
      <p v-if="feedback" class="feedback" :class="{ error: feedbackError }">{{ feedback }}</p>
    </div>

    <div v-else class="login-prompt">
      <p>登录后参与讨论，留下你的想法。</p>
      <RouterLink :to="{ name: 'login', query: { redirect: route.fullPath } }" class="login-btn">
        登录 / 注册
        <ArrowUpRight :size="15" />
      </RouterLink>
    </div>

    <div v-if="loading" class="comments-loading">评论加载中…</div>

    <div v-else-if="comments.length" class="comment-list">
      <div v-for="comment in comments" :key="comment.id" class="comment-item">
        <div class="comment-avatar">{{ (comment.nickname || 'N').slice(0, 1).toUpperCase() }}</div>
        <div class="comment-body">
          <div class="comment-meta">
            <span class="comment-name">{{ comment.nickname || '匿名用户' }}</span>
            <span>{{ formatDateTime(comment.createTime) }}</span>
          </div>
          <p class="comment-content">{{ comment.content }}</p>
          <button v-if="auth.isLoggedIn" class="reply-toggle" @click="toggleReply(comment.id)">
            {{ replyTo === comment.id ? '取消回复' : '回复' }}
          </button>

          <div v-if="replyTo === comment.id" class="reply-form">
            <textarea v-model="replyContent" maxlength="2000" rows="3" placeholder="回复这条评论…" />
            <div class="form-actions">
              <span class="form-hint">提交后需要审核</span>
              <button :disabled="replying || !replyContent.trim()" @click="submitReply(comment.id)">
                {{ replying ? '提交中…' : '提交回复' }}
              </button>
            </div>
            <p v-if="replyFeedback" class="feedback" :class="{ error: replyFeedbackError }">{{ replyFeedback }}</p>
          </div>

          <div v-if="comment.replies?.length" class="replies">
            <div v-for="reply in comment.replies" :key="reply.id" class="reply-item">
              <div class="comment-avatar small">{{ (reply.nickname || 'N').slice(0, 1).toUpperCase() }}</div>
              <div class="comment-body">
                <div class="comment-meta">
                  <span class="comment-name">{{ reply.nickname || '匿名用户' }}</span>
                  <span>{{ formatDateTime(reply.createTime) }}</span>
                </div>
                <p class="comment-content">{{ reply.content }}</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div v-else class="comments-empty">
      <p>还没有评论。成为第一个留下想法的人。</p>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ArrowUpRight } from 'lucide-vue-next'
import { createComment, getComments, type CommentVO } from '@/api/interaction'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/lib/utils'

const props = defineProps<{ articleId: number; initialCount?: number }>()

const auth = useAuthStore()
const route = useRoute()
const comments = ref<CommentVO[]>([])
const loading = ref(true)
const content = ref('')
const replyContent = ref('')
const replyTo = ref<number | null>(null)
const submitting = ref(false)
const replying = ref(false)
const feedback = ref('')
const feedbackError = ref(false)
const replyFeedback = ref('')
const replyFeedbackError = ref(false)

const totalCount = computed(() => {
  if (!comments.value.length) return props.initialCount ?? 0
  return comments.value.reduce((sum, item) => sum + 1 + (item.replies?.length ?? 0), 0)
})

async function load() {
  loading.value = true
  try {
    comments.value = await getComments(props.articleId)
  } catch {
    comments.value = []
  } finally {
    loading.value = false
  }
}

async function submitComment() {
  if (!content.value.trim()) return
  feedback.value = ''
  submitting.value = true
  try {
    await createComment({ articleId: props.articleId, content: content.value.trim() })
    content.value = ''
    feedbackError.value = false
    feedback.value = '评论已提交，审核通过后将展示。'
  } catch (e) {
    feedbackError.value = true
    feedback.value = (e as Error).message
  } finally {
    submitting.value = false
  }
}

function toggleReply(id: number) {
  replyTo.value = replyTo.value === id ? null : id
  replyContent.value = ''
  replyFeedback.value = ''
}

async function submitReply(parentId: number) {
  if (!replyContent.value.trim()) return
  replyFeedback.value = ''
  replying.value = true
  try {
    await createComment({
      articleId: props.articleId,
      content: replyContent.value.trim(),
      parentId,
    })
    replyContent.value = ''
    replyFeedbackError.value = false
    replyFeedback.value = '回复已提交，审核通过后将展示。'
  } catch (e) {
    replyFeedbackError.value = true
    replyFeedback.value = (e as Error).message
  } finally {
    replying.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.comments {
  margin-top: 80px;
  padding-top: 40px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.comments-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 36px;
}
.count {
  color: rgb(var(--acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 0.4em;
  vertical-align: super;
}
.comment-form textarea,
.reply-form textarea {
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
.comment-form textarea:focus,
.reply-form textarea:focus {
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.comment-form textarea::placeholder,
.reply-form textarea::placeholder {
  color: rgb(var(--paper-rgb) / 0.25);
}
.form-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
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
  padding: 24px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.02);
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
.comments-loading,
.comments-empty {
  padding: 40px 0;
  color: rgb(var(--paper-rgb) / 0.3);
  font-size: 13px;
  text-align: center;
}
.comment-list {
  margin-top: 40px;
}
.comment-item {
  display: flex;
  gap: 16px;
  padding: 26px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.comment-avatar {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  flex: none;
  border-radius: 999px;
  background: rgb(var(--acid-rgb) / 0.1);
  border: 1px solid rgb(var(--acid-rgb) / 0.25);
  color: rgb(var(--acid-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
  font-weight: 600;
}
.comment-avatar.small {
  width: 30px;
  height: 30px;
  font-size: 12px;
}
.comment-body {
  flex: 1;
  min-width: 0;
}
.comment-meta {
  display: flex;
  align-items: baseline;
  gap: 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.comment-name {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.85);
}
.comment-content {
  margin: 12px 0 10px;
  font-size: 14px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.65);
  white-space: pre-wrap;
  word-break: break-word;
}
.reply-toggle {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.35);
  transition: color 0.2s;
}
.reply-toggle:hover {
  color: rgb(var(--acid-rgb));
}
.reply-form {
  margin: 16px 0 8px;
}
.replies {
  margin-top: 18px;
  padding-left: 18px;
  border-left: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.reply-item {
  display: flex;
  gap: 12px;
  padding: 14px 0;
}
@media (max-width: 640px) {
  .comments-head {
    flex-direction: column;
    align-items: flex-start;
  }
  .login-prompt {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
