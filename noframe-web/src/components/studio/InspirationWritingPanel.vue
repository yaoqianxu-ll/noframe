<template>
  <div class="panel inspiration-panel">
    <div class="panel-head">
      <p class="panel-label">INSPIRATION / 灵感箱</p>
      <RouterLink :to="{ name: 'inspiration' }" class="panel-link">打开</RouterLink>
    </div>

    <div v-if="loading" class="panel-hint">正在读取最近的灵感…</div>

    <div v-else-if="error" class="panel-hint error">
      <span>{{ error }}</span>
      <button type="button" class="retry" @click="load">重试</button>
    </div>

    <div v-else-if="items.length === 0" class="panel-hint">
      收件箱还是空的。
      <RouterLink :to="{ name: 'inspiration' }" class="inline-link">去记一条灵感</RouterLink>
    </div>

    <ul v-else class="insp-list">
      <li v-for="item in items" :key="item.id" class="insp-item">
        <p class="insp-content">{{ item.content }}</p>
        <div class="insp-row">
          <span class="insp-meta">
            <span class="type-tag" :class="item.type.toLowerCase()">{{ typeLabel(item.type) }}</span>
            {{ formatDateTime(item.createTime) }}
          </span>
          <button
            type="button"
            class="insp-gen"
            :disabled="busyId === item.id"
            @click="generate(item)"
          >
            {{ busyId === item.id ? '生成中…' : '生成提纲' }}
          </button>
        </div>
        <p v-if="item.outline" class="insp-outline-tag">已有提纲，可再次生成</p>
      </li>
    </ul>

    <p v-if="message" class="panel-message" :class="{ error: messageError }">{{ message }}</p>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import {
  generateInspirationOutline,
  inspirationTypeLabel,
  listInspirations,
  type InspirationVO,
} from '@/api/inspirations'
import { formatDateTime } from '@/lib/utils'

const emit = defineEmits<{
  (e: 'apply', payload: { title?: string; outline: string }): void
}>()

const items = ref<InspirationVO[]>([])
const loading = ref(true)
const error = ref('')
const busyId = ref<number | null>(null)
const message = ref('')
const messageError = ref(false)
let messageTimer: number | undefined

function typeLabel(type?: string | null) {
  return inspirationTypeLabel(type)
}

function flash(text: string, isError = false) {
  message.value = text
  messageError.value = isError
  if (messageTimer) window.clearTimeout(messageTimer)
  messageTimer = window.setTimeout(() => { message.value = '' }, 4000)
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const data = await listInspirations({ status: 0, pageSize: 5, page: 1 })
    items.value = data.records || []
  } catch (err) {
    error.value = (err as Error).message || '读取灵感失败'
    items.value = []
  } finally {
    loading.value = false
  }
}

async function generate(item: InspirationVO) {
  if (busyId.value !== null) return
  busyId.value = item.id
  flash('AI 正在扩写提纲，大约需要 10-30 秒…')
  try {
    const result = await generateInspirationOutline(item.id)
    const outline = (result.outline || '').trim()
    if (!outline) {
      flash('AI 没有返回可用的提纲，请稍后重试', true)
      return
    }
    item.outline = outline
    emit('apply', { title: (result.title || '').trim(), outline })
    flash('已把提纲带入正文')
  } catch (err) {
    flash((err as Error).message || '生成提纲失败，请稍后重试', true)
  } finally {
    busyId.value = null
  }
}

onMounted(() => {
  void load()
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
  margin-bottom: 14px;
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
  color: rgb(var(--paper-rgb) / 0.4);
  transition: color 0.2s;
}
.panel-link:hover {
  color: rgb(var(--acid-rgb));
}
.panel-hint {
  font-size: 11px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.4);
}
.panel-hint.error {
  color: rgb(var(--ember-rgb));
}
.retry {
  margin-left: 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgb(var(--acid-rgb));
}
.inline-link {
  color: rgb(var(--acid-rgb));
  text-decoration: underline;
  text-underline-offset: 3px;
}
.insp-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.insp-item {
  padding: 10px 12px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.02);
}
.insp-content {
  display: -webkit-box;
  margin: 0 0 8px;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 3;
  font-size: 12px;
  line-height: 1.65;
  color: rgb(var(--paper-rgb) / 0.75);
  white-space: pre-wrap;
  word-break: break-word;
}
.insp-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.insp-meta {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.06em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.type-tag {
  padding: 1px 5px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  font-size: 8px;
  color: rgb(var(--paper-rgb) / 0.5);
}
.type-tag.link {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.4);
}
.type-tag.image {
  color: rgb(var(--ember-rgb));
  border-color: rgb(var(--ember-rgb) / 0.4);
}
.insp-gen {
  flex: none;
  padding: 4px 9px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.55);
  transition: all 0.2s;
}
.insp-gen:hover:not(:disabled) {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.45);
}
.insp-gen:disabled {
  opacity: 0.5;
}
.insp-outline-tag {
  margin: 6px 0 0;
  font-size: 9px;
  color: rgb(var(--acid-rgb) / 0.7);
}
.panel-message {
  margin: 12px 0 0;
  font-size: 10px;
  line-height: 1.6;
  color: rgb(var(--acid-rgb));
}
.panel-message.error {
  color: rgb(var(--ember-rgb));
}
</style>
