<template>
  <div class="panel review-panel">
    <div class="panel-head">
      <p class="panel-label">AI REVIEW / 审稿</p>
      <button
        v-if="result"
        type="button"
        class="panel-link"
        :disabled="loading"
        @click="review"
      >重新审稿</button>
    </div>

    <p class="panel-intro">发布前检查错别字、标题、SEO 与可读性，给出可执行的修改建议。</p>

    <BaseButton v-if="!result" size="sm" class="review-btn" :loading="loading" @click="review">
      {{ loading ? '审稿中…' : 'AI 审稿' }}
    </BaseButton>

    <div v-if="loading" class="review-loading">
      <span class="dot-spin" aria-hidden="true" />
      <span>AI 正在通读全文，大约需要 10-30 秒…</span>
    </div>

    <p v-else-if="error" class="review-error">{{ error }}</p>

    <template v-else-if="result">
      <div class="score-row">
        <div class="score-ring" :class="scoreTone">
          <svg viewBox="0 0 84 84" width="84" height="84" aria-hidden="true">
            <circle class="ring-bg" cx="42" cy="42" r="34" />
            <circle
              class="ring-fg"
              cx="42"
              cy="42"
              r="34"
              :stroke-dasharray="ringLength"
              :stroke-dashoffset="ringOffset"
            />
          </svg>
          <div class="score-num">
            <strong>{{ result.score }}</strong>
            <span>SCORE</span>
          </div>
        </div>
        <p class="score-summary">{{ result.summary || '暂无整体评价' }}</p>
      </div>

      <div class="dims">
        <div v-for="dim in dimensions" :key="dim.key" class="dim">
          <div class="dim-head">
            <span>{{ dim.label }}</span>
            <strong>{{ dim.value }}</strong>
          </div>
          <div class="dim-track">
            <span class="dim-bar" :class="toneOf(dim.value)" :style="{ width: `${clampScore(dim.value)}%` }" />
          </div>
        </div>
      </div>

      <div class="issues">
        <p class="issues-title">
          发现 {{ issues.length }} 个可优化点
        </p>
        <p v-if="issues.length === 0" class="issues-empty">没有发现明显问题，可以放心发布。</p>
        <ul v-else class="issue-list">
          <li v-for="(issue, index) in issues" :key="index" class="issue" :class="`sev-${(issue.severity || 'LOW').toLowerCase()}`">
            <div class="issue-head">
              <span class="issue-type">{{ typeText(issue.type) }}</span>
              <span class="issue-sev">{{ severityText(issue.severity) }}</span>
            </div>
            <p v-if="issue.quote" class="issue-quote">“{{ issue.quote }}”</p>
            <p v-if="issue.message" class="issue-message">{{ issue.message }}</p>
            <div v-if="issue.suggestion" class="issue-suggestion">
              <p>{{ issue.suggestion }}</p>
              <button type="button" class="copy-sug" @click="copySuggestion(index, issue.suggestion)">
                {{ copiedIndex === index ? '已复制' : '复制建议' }}
              </button>
            </div>
          </li>
        </ul>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from 'vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import { request } from '@/api/http'

interface ReviewIssue {
  type: string
  severity: string
  quote?: string
  message?: string
  suggestion?: string
}

interface ReviewDimensions {
  title: number
  seo: number
  readability: number
  typos: number
}

interface ArticleReviewResult {
  score: number
  dimensions: ReviewDimensions
  issues: ReviewIssue[]
  summary: string
}

const props = withDefaults(defineProps<{
  title?: string
  content?: string
  summary?: string
  seoTitle?: string
  seoDescription?: string
}>(), {
  title: '',
  content: '',
  summary: '',
  seoTitle: '',
  seoDescription: '',
})

const TYPE_TEXT: Record<string, string> = {
  TYPO: '错别字',
  TITLE: '标题',
  SEO: 'SEO',
  READABILITY: '可读性',
}

const SEVERITY_TEXT: Record<string, string> = {
  HIGH: '高',
  MEDIUM: '中',
  LOW: '低',
}

const RING_RADIUS = 34
const ringLength = 2 * Math.PI * RING_RADIUS

const loading = ref(false)
const error = ref('')
const result = ref<ArticleReviewResult | null>(null)
const copiedIndex = ref<number | null>(null)
let copiedTimer: number | undefined

const issues = computed<ReviewIssue[]>(() => result.value?.issues ?? [])

const dimensions = computed(() => {
  const dims = result.value?.dimensions
  return [
    { key: 'title', label: '标题', value: dims?.title ?? 0 },
    { key: 'seo', label: 'SEO', value: dims?.seo ?? 0 },
    { key: 'readability', label: '可读性', value: dims?.readability ?? 0 },
    { key: 'typos', label: '错别字', value: dims?.typos ?? 0 },
  ]
})

const ringOffset = computed(() => {
  const score = clampScore(result.value?.score ?? 0)
  return ringLength * (1 - score / 100)
})

const scoreTone = computed(() => toneOf(result.value?.score ?? 0))

function clampScore(value: number): number {
  if (!Number.isFinite(value)) return 0
  return Math.min(100, Math.max(0, Math.round(value)))
}

function toneOf(value: number): 'good' | 'mid' | 'low' {
  const score = clampScore(value)
  if (score >= 85) return 'good'
  if (score >= 70) return 'mid'
  return 'low'
}

function typeText(type?: string): string {
  return (type && TYPE_TEXT[type]) || '其他'
}

function severityText(severity?: string): string {
  return (severity && SEVERITY_TEXT[severity]) || '低'
}

async function review() {
  if (loading.value) return
  if (!props.title.trim() || !props.content.trim()) {
    error.value = '请先填写标题与正文，再进行 AI 审稿'
    result.value = null
    return
  }
  loading.value = true
  error.value = ''
  try {
    result.value = await request<ArticleReviewResult>({
      url: '/studio/ai/article-review',
      method: 'POST',
      timeout: 90000,
      data: {
        title: props.title,
        content: props.content,
        summary: props.summary || undefined,
        seoTitle: props.seoTitle || undefined,
        seoDescription: props.seoDescription || undefined,
      },
    })
  } catch (err) {
    result.value = null
    const message = (err as Error).message || '审稿失败，请稍后重试'
    error.value = /AI/.test(message) ? `${message}（请确认站点已配置可用的 AI 模型）` : message
  } finally {
    loading.value = false
  }
}

async function copySuggestion(index: number, text: string) {
  try {
    await navigator.clipboard.writeText(text)
    copiedIndex.value = index
    if (copiedTimer) window.clearTimeout(copiedTimer)
    copiedTimer = window.setTimeout(() => { copiedIndex.value = null }, 2000)
  } catch {
    error.value = '复制失败，请手动选择文本复制'
  }
}

onBeforeUnmount(() => {
  if (copiedTimer) window.clearTimeout(copiedTimer)
})
</script>

<style scoped>
.panel {
  padding: 20px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.02);
}
.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 12px;
}
.panel-label {
  margin: 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.22em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.panel-link {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.45);
  transition: color 0.2s;
}
.panel-link:hover:not(:disabled) {
  color: rgb(var(--acid-rgb));
}
.panel-link:disabled {
  opacity: 0.5;
}
.panel-intro {
  margin: 0 0 14px;
  font-size: 11px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.4);
}
.review-btn {
  width: 100%;
}
.review-loading {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 14px;
  font-size: 11px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.5);
}
.review-error {
  margin: 14px 0 0;
  padding: 10px 12px;
  border: 1px solid rgb(var(--ember-rgb) / 0.5);
  font-size: 11px;
  line-height: 1.6;
  color: rgb(var(--ember-rgb));
}

.score-row {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 4px;
}
.score-ring {
  position: relative;
  flex: none;
  width: 84px;
  height: 84px;
}
.score-ring svg {
  transform: rotate(-90deg);
}
.ring-bg {
  fill: none;
  stroke: rgb(var(--paper-rgb) / 0.1);
  stroke-width: 6;
}
.ring-fg {
  fill: none;
  stroke-width: 6;
  stroke-linecap: round;
  transition: stroke-dashoffset 0.6s cubic-bezier(0.16, 1, 0.3, 1);
}
.score-ring.good .ring-fg {
  stroke: rgb(var(--acid-rgb));
}
.score-ring.mid .ring-fg {
  stroke: #f2b544;
}
.score-ring.low .ring-fg {
  stroke: rgb(var(--ember-rgb));
}
.score-num {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 1px;
}
.score-num strong {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 28px;
  font-weight: 600;
  line-height: 1;
  letter-spacing: -0.03em;
  color: rgb(var(--paper-rgb));
}
.score-num span {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 7px;
  letter-spacing: 0.18em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.score-summary {
  margin: 0;
  font-size: 11px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.6);
}

.dims {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 18px;
}
.dim-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.5);
}
.dim-head strong {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.7);
}
.dim-track {
  height: 4px;
  margin-top: 5px;
  background: rgb(var(--paper-rgb) / 0.08);
  overflow: hidden;
}
.dim-bar {
  display: block;
  height: 100%;
  transition: width 0.5s ease;
}
.dim-bar.good {
  background: rgb(var(--acid-rgb));
}
.dim-bar.mid {
  background: #f2b544;
}
.dim-bar.low {
  background: rgb(var(--ember-rgb));
}

.issues {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.issues-title {
  margin: 0 0 12px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.issues-empty {
  margin: 0;
  font-size: 11px;
  color: rgb(var(--acid-rgb) / 0.8);
}
.issue-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.issue {
  padding: 10px 12px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  border-left-width: 2px;
  background: rgb(var(--paper-rgb) / 0.02);
}
.issue.sev-high {
  border-left-color: rgb(var(--ember-rgb));
}
.issue.sev-medium {
  border-left-color: #f2b544;
}
.issue.sev-low {
  border-left-color: rgb(var(--paper-rgb) / 0.3);
}
.issue-head {
  display: flex;
  align-items: center;
  gap: 8px;
}
.issue-type {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.55);
}
.issue-sev {
  padding: 1px 5px;
  font-size: 8px;
  border: 1px solid currentColor;
}
.issue.sev-high .issue-sev {
  color: rgb(var(--ember-rgb));
}
.issue.sev-medium .issue-sev {
  color: #f2b544;
}
.issue.sev-low .issue-sev {
  color: rgb(var(--paper-rgb) / 0.35);
}
.issue-quote {
  margin: 8px 0 0;
  font-size: 11px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.45);
  word-break: break-word;
}
.issue-message {
  margin: 6px 0 0;
  font-size: 11px;
  line-height: 1.65;
  color: rgb(var(--paper-rgb) / 0.7);
}
.issue-suggestion {
  margin-top: 8px;
  padding: 8px 10px;
  background: rgb(var(--paper-rgb) / 0.04);
}
.issue-suggestion p {
  margin: 0;
  font-size: 11px;
  line-height: 1.65;
  color: rgb(var(--acid-rgb) / 0.9);
  word-break: break-word;
}
.copy-sug {
  margin-top: 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.4);
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  padding: 2px 7px;
  transition: color 0.2s, border-color 0.2s;
}
.copy-sug:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.45);
}

.dot-spin {
  display: inline-block;
  width: 12px;
  height: 12px;
  flex: none;
  border-radius: 999px;
  border: 2px solid currentColor;
  border-top-color: transparent;
  animation: spin 0.8s linear infinite;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
@media (prefers-reduced-motion: reduce) {
  .dot-spin {
    animation: none;
  }
  .ring-fg,
  .dim-bar {
    transition: none;
  }
}
</style>
