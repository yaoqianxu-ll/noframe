<template>
  <div>
    <section v-reveal class="container-nf offline-hero">
      <p class="eyebrow mb-6">OFFLINE / READING</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(52px,9vw,120px)]">OFFLINE<span class="text-acid">.</span></h1>
        <div class="hero-side">
          <p>保存在本地的文章与笔记。没有网络时，也能继续阅读。</p>
          <span class="usage">{{ items.length }} ITEMS<template v-if="usage"> · {{ usageLabel }}</template></span>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf offline-body">
      <div class="offline-toolbar">
        <span class="toolbar-note">离线副本只保存在当前浏览器</span>
        <button v-if="items.length" type="button" :disabled="clearing" @click="clearAll">
          {{ clearing ? '清理中…' : '清空全部' }}
        </button>
      </div>

      <div v-if="loading" class="offline-loading">
        <div v-for="i in 3" :key="i" class="skeleton" />
      </div>

      <div v-else-if="!items.length" class="empty-state">
        <p class="eyebrow mb-4">NOTHING SAVED</p>
        <h2 class="display-title text-4xl">离线库还是空的</h2>
        <p>在文章或笔记详情页点击「离线保存」，内容会出现在这里。</p>
        <div class="empty-actions">
          <RouterLink to="/journal">去读文章</RouterLink>
          <RouterLink to="/notes">去读笔记</RouterLink>
        </div>
      </div>

      <div v-else class="offline-list">
        <div v-for="item in items" :key="item.key" class="offline-row">
          <span class="type">{{ typeLabel(item.type) }}</span>
          <RouterLink :to="itemLink(item)" class="title">{{ item.title }}</RouterLink>
          <span class="saved-at">{{ formatSavedAt(item.savedAt) }}</span>
          <button type="button" class="remove" title="移除离线副本" @click="remove(item)">移除</button>
        </div>
      </div>

      <p class="hint">
        提示：离线阅读依赖浏览器存储。清理浏览器数据、切换无痕窗口或存储空间不足时，离线副本可能被清除。
      </p>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import {
  clearOfflineItems,
  listOfflineItems,
  offlineStorageUsage,
  removeOfflineItem,
  type OfflineItem,
} from '@/utils/offline'
import { useSeo } from '@/composables/useSeo'

const items = ref<OfflineItem[]>([])
const loading = ref(true)
const clearing = ref(false)
const usage = ref(0)

useSeo(() => ({
  title: 'Offline · 离线阅读',
  description: 'NOFRAME 离线阅读库，保存文章与笔记供无网络时阅读。',
  keywords: '离线阅读,PWA,NOFRAME',
  canonical: '/offline',
}))

function typeLabel(type: OfflineItem['type']) {
  return type === 'ARTICLE' ? 'JOURNAL' : 'NOTES'
}

function itemLink(item: OfflineItem) {
  return item.type === 'ARTICLE' ? `/journal/${item.slug}` : `/notes/${item.slug}`
}

function formatSavedAt(value: string) {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return ''
  }
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function usageLabel() {
  const bytes = usage.value
  if (bytes < 1024 * 1024) {
    return `${Math.max(1, Math.round(bytes / 1024))} KB`
  }
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

async function load() {
  loading.value = true
  try {
    items.value = await listOfflineItems()
    usage.value = await offlineStorageUsage().catch(() => 0)
  } catch {
    items.value = []
  } finally {
    loading.value = false
  }
}

async function remove(item: OfflineItem) {
  try {
    await removeOfflineItem(item.key)
    items.value = items.value.filter((entry) => entry.key !== item.key)
    usage.value = await offlineStorageUsage().catch(() => usage.value)
  } catch {
    // 忽略移除失败
  }
}

async function clearAll() {
  clearing.value = true
  try {
    await clearOfflineItems()
    items.value = []
    usage.value = await offlineStorageUsage().catch(() => 0)
  } catch {
    // 忽略清空失败
  } finally {
    clearing.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.offline-hero {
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
  max-width: 300px;
  padding-bottom: 14px;
}
.hero-side p {
  margin: 0 0 16px;
  font-size: 14px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.55);
}
.usage {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.18em;
  color: rgb(var(--acid-rgb));
}
.offline-body {
  padding-bottom: 100px;
}
.offline-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 18px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.toolbar-note {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.offline-toolbar button {
  padding: 7px 14px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.5);
  transition: all 0.2s;
}
.offline-toolbar button:hover:not(:disabled) {
  border-color: rgb(var(--ember-rgb) / 0.6);
  color: rgb(var(--ember-rgb));
}
.offline-list {
  margin-top: 8px;
}
.offline-row {
  display: grid;
  grid-template-columns: 74px minmax(0, 1fr) 100px 52px;
  align-items: center;
  gap: 18px;
  padding: 18px 0;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.type {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.14em;
  color: rgb(var(--acid-rgb) / 0.6);
}
.title {
  overflow: hidden;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 16px;
  font-weight: 600;
  white-space: nowrap;
  text-overflow: ellipsis;
  color: rgb(var(--paper-rgb) / 0.8);
  transition: color 0.2s;
}
.title:hover {
  color: rgb(var(--acid-rgb));
}
.saved-at {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.remove {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.35);
  text-align: right;
  transition: color 0.2s;
}
.remove:hover {
  color: rgb(var(--ember-rgb));
}
.hint {
  margin: 28px 0 0;
  max-width: 640px;
  font-size: 11px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.3);
}
.empty-state {
  padding: 80px 0;
  text-align: center;
}
.empty-state p:not(.eyebrow) {
  margin: 16px auto 0;
  max-width: 420px;
  font-size: 13px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.4);
}
.empty-actions {
  display: flex;
  justify-content: center;
  gap: 14px;
  margin-top: 28px;
}
.empty-actions a {
  padding: 10px 20px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.55);
  transition: all 0.2s;
}
.empty-actions a:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  color: rgb(var(--acid-rgb));
}
.offline-loading {
  padding-top: 20px;
}
.skeleton {
  height: 58px;
  margin-bottom: 10px;
  background: linear-gradient(90deg, rgb(var(--paper-rgb) / 0.04), rgb(var(--paper-rgb) / 0.08), rgb(var(--paper-rgb) / 0.04));
  background-size: 200% 100%;
  animation: shimmer 1.6s infinite;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
@media (max-width: 640px) {
  .offline-hero {
    padding-top: 44px;
  }
  .offline-row {
    grid-template-columns: 62px minmax(0, 1fr) 52px;
    gap: 12px;
  }
  .saved-at {
    display: none;
  }
}
</style>
