<template>
  <div>
    <section v-reveal class="container-nf page-hero">
      <LightRays />
      <p class="eyebrow mb-6">LEARNING / SNIPPETS / MEMORY</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(64px,11vw,160px)]">NOTES<span class="text-acid">.</span></h1>
        <div class="hero-side">
          <p>开发过程中的知识碎片。写下来，才算真正理解。</p>
          <span class="count">{{ total }} NOTES</span>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf toolbar">
      <div class="filter-group">
        <button class="chip" :class="{ active: categoryId === null }" @click="setCategory(null)">全部</button>
        <button
          v-for="category in categories"
          :key="category.id"
          class="chip"
          :class="{ active: categoryId === category.id }"
          @click="setCategory(category.id)"
        >
          {{ category.name }}
        </button>
      </div>
      <div class="toolbar-actions">
        <RouterLink to="/notes/graph" class="graph-link">
          <Share2 :size="14" />
          知识图谱
        </RouterLink>
        <div class="filter-search">
          <Search :size="15" />
          <input v-model="keyword" placeholder="搜索笔记" @keyup.enter="load(true)" />
          <button v-if="keyword" aria-label="清除" @click="clearKeyword"><X :size="14" /></button>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf notes-list">
      <div v-if="loading && notes.length === 0" class="loading-list">
        <div v-for="i in 4" :key="i" class="skeleton-row" />
      </div>
      <template v-else-if="notes.length">
        <NoteRow v-for="note in notes" :key="note.id" :note="note" />
        <div v-if="hasMore" class="load-more">
          <button :disabled="loading" @click="loadMore">{{ loading ? '加载中…' : '加载更多' }}</button>
        </div>
      </template>
      <div v-else class="empty">
        <p class="eyebrow mb-4">EMPTY NOTEBOOK</p>
        <h2 class="display-title text-4xl">还没有笔记</h2>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { Search, Share2, X } from 'lucide-vue-next'
import NoteRow from '@/components/NoteRow.vue'
import { listCategories, pageNotes, type CategoryVO, type NoteVO } from '@/api/content'
import LightRays from '@/components/bits/LightRays.vue'
import { useSeo } from '@/composables/useSeo'

const categoryId = ref<number | null>(null)
const keyword = ref('')
const categories = ref<CategoryVO[]>([])
const notes = ref<NoteVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = 12
const loading = ref(false)

const hasMore = computed(() => notes.value.length < total.value)

useSeo(() => ({
  title: 'Notes · 笔记',
  description: 'NOFRAME 的开发知识笔记与技术沉淀。',
  keywords: '笔记,学习笔记,技术笔记,知识管理',
  canonical: '/notes',
}))

async function load(reset = false) {
  if (loading.value) return
  if (reset) {
    page.value = 1
    notes.value = []
  }
  loading.value = true
  try {
    const data = await pageNotes({
      page: page.value,
      pageSize,
      categoryId: categoryId.value ?? undefined,
      keyword: keyword.value.trim() || undefined,
    })
    notes.value = reset ? data.records : [...notes.value, ...data.records]
    total.value = data.total
  } catch {
    // 保持现有数据
  } finally {
    loading.value = false
  }
}

function setCategory(id: number | null) {
  categoryId.value = id
  load(true)
}

function clearKeyword() {
  keyword.value = ''
  load(true)
}

function loadMore() {
  page.value += 1
  load()
}

onMounted(async () => {
  categories.value = await listCategories('NOTE').catch(() => [] as CategoryVO[])
  await load(true)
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
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
  padding: 20px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.filter-group {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.chip {
  padding: 8px 16px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.55);
  transition: all 0.2s;
}
.chip:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  color: rgb(var(--acid-rgb));
}
.chip.active {
  background: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
}
.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
}
.graph-link {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.55);
  transition: all 0.2s;
}
.graph-link:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  color: rgb(var(--acid-rgb));
}
.filter-search {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 240px;
  padding: 10px 14px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  color: rgb(var(--paper-rgb) / 0.35);
  transition: border-color 0.2s;
}
.filter-search:focus-within {
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.filter-search input {
  flex: 1;
  background: transparent;
  border: 0;
  outline: none;
  color: rgb(var(--paper-rgb));
  font-size: 12px;
}
.filter-search input::placeholder {
  color: rgb(var(--paper-rgb) / 0.3);
}
.filter-search button:hover {
  color: rgb(var(--acid-rgb));
}
.notes-list {
  margin-top: 16px;
  min-height: 320px;
}
.loading-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding-top: 24px;
}
.skeleton-row {
  height: 80px;
  background: linear-gradient(90deg, rgb(var(--paper-rgb) / 0.04), rgb(var(--paper-rgb) / 0.08), rgb(var(--paper-rgb) / 0.04));
  background-size: 200% 100%;
  animation: shimmer 1.6s infinite;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
.load-more {
  display: flex;
  justify-content: center;
  margin-top: 44px;
}
.load-more button {
  padding: 13px 34px;
  border: 1px solid rgb(var(--paper-rgb) / 0.18);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.22em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.7);
  transition: all 0.2s;
}
.load-more button:hover:not(:disabled) {
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--acid-rgb));
}
.empty {
  padding: 90px 0;
  text-align: center;
}
@media (max-width: 768px) {
  .hero-row {
    flex-direction: column;
    align-items: flex-start;
  }
  .page-hero {
    padding-top: 40px;
  }
  .filter-search {
    width: 100%;
  }
  .toolbar-actions {
    width: 100%;
  }
}
</style>
