<template>
  <div>
    <section v-reveal class="container-nf search-hero">
      <LightRays />
      <div class="search-heading">
        <div>
          <p class="eyebrow">SEARCH THE ARCHIVE</p>
          <h1 class="search-title">SEARCH<span class="text-acid">.</span></h1>
        </div>
        <p class="search-intro">
          全文检索文章、笔记与作品<br />
          输入关键词，从档案中找到你需要的片段。
        </p>
      </div>
      <form class="search-form" @submit.prevent="runSearch(keyword, 1, activeType)">
        <Search :size="20" />
        <input
          v-model="keyword"
          placeholder="搜索文章、笔记与作品…"
          autofocus
          aria-label="搜索"
        />
        <button type="submit">搜索</button>
      </form>
      <div class="type-filter">
        <button
          v-for="item in typeFilters"
          :key="item.value"
          type="button"
          :class="{ active: activeType === item.value }"
          @click="changeType(item.value)"
        >
          {{ item.label }}
        </button>
      </div>
      <div class="suggestions">
        <span class="suggestion-label">POPULAR</span>
        <button v-for="tag in tags.slice(0, 8)" :key="tag.id" @click="runSearch(tag.name, 1, 'ALL')">
          # {{ tag.name }}
        </button>
      </div>
    </section>

    <section ref="resultArea" v-reveal class="container-nf result-area">
      <div v-if="loading" class="loading-list">
        <div v-for="i in 3" :key="i" class="skeleton-row" />
      </div>

      <template v-else-if="searched">
        <div class="result-head">
          <p class="eyebrow">
            搜索 “{{ currentKeyword }}” · {{ total }} 个结果
          </p>
        </div>
        <div v-if="results.length">
          <SearchResultRow v-for="(result, index) in results" :key="`${result.type}-${result.id}`" :result="result" :index="index" />
          <nav v-if="totalPages > 1" class="pager">
            <button type="button" :disabled="page <= 1" @click="goPage(page - 1)">PREV</button>
            <span>{{ page }} / {{ totalPages }}</span>
            <button type="button" :disabled="page >= totalPages" @click="goPage(page + 1)">NEXT</button>
          </nav>
        </div>
        <div v-else class="empty">
          <p class="eyebrow mb-4">NO RESULTS</p>
          <h2 class="display-title text-4xl">没有找到相关内容</h2>
          <p class="mt-4 text-sm text-fog">换个关键词，或者去 Journal 逛逛。</p>
          <RouterLink to="/journal" class="mt-8 inline-block border border-paper/20 px-6 py-3 font-mono text-[10px] uppercase tracking-[0.2em] hover:border-acid hover:text-acid">
            浏览全部文章
          </RouterLink>
        </div>
      </template>

      <div v-else class="hint">
        <p class="eyebrow mb-4">START TYPING</p>
        <p>输入关键词，搜索全站文章、笔记与作品。</p>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { Search } from 'lucide-vue-next'
import SearchResultRow from '@/components/SearchResultRow.vue'
import {
  listTags,
  searchSite,
  type SearchContentType,
  type SearchResultVO,
  type TagVO,
} from '@/api/content'
import LightRays from '@/components/bits/LightRays.vue'
import { useSeo } from '@/composables/useSeo'

const route = useRoute()
const router = useRouter()
const keyword = ref('')
const currentKeyword = ref('')
const activeType = ref<SearchContentType>('ALL')
const results = ref<SearchResultVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = 10
const loading = ref(false)
const searched = ref(false)
const tags = ref<TagVO[]>([])
const resultArea = ref<HTMLElement | null>(null)

const typeFilters: { value: SearchContentType; label: string }[] = [
  { value: 'ALL', label: '全部' },
  { value: 'ARTICLE', label: '文章' },
  { value: 'NOTE', label: '笔记' },
  { value: 'PROJECT', label: '作品' },
]

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize)))

useSeo(() => ({
  title: 'Search · 搜索',
  description: '全文检索 NOFRAME 的文章、笔记与作品。',
  canonical: '/search',
}))

async function runSearch(value: string, targetPage = 1, type: SearchContentType = activeType.value) {
  if (loading.value) return
  const query = value.trim()
  keyword.value = query
  if (!query) return
  activeType.value = type
  currentKeyword.value = query
  page.value = targetPage
  loading.value = true
  searched.value = true
  await router.replace({
    query: { keyword: query, ...(type === 'ALL' ? {} : { type }) },
  })
  try {
    const data = await searchSite(query, type, targetPage, pageSize)
    results.value = data.records
    total.value = data.total
  } catch {
    results.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
  await revealResults()
}

async function revealResults() {
  await nextTick()
  const element = resultArea.value
  if (!element) return
  // 小屏或长页面下自动把结果带到视口，避免搜索后还要手动向下滚动
  if (element.getBoundingClientRect().top > window.innerHeight - 140) {
    element.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}

function changeType(type: SearchContentType) {
  if (activeType.value === type) return
  if (currentKeyword.value) {
    runSearch(currentKeyword.value, 1, type)
  } else {
    activeType.value = type
  }
}

function goPage(target: number) {
  if (loading.value || target < 1 || target > totalPages.value) return
  runSearch(currentKeyword.value, target, activeType.value)
}

onMounted(async () => {
  tags.value = await listTags().catch(() => [] as TagVO[])
  const initial = typeof route.query.keyword === 'string' ? route.query.keyword : ''
  const rawType = typeof route.query.type === 'string' ? route.query.type.toUpperCase() : 'ALL'
  const initialType = typeFilters.some((item) => item.value === rawType)
    ? (rawType as SearchContentType)
    : 'ALL'
  if (initial) {
    keyword.value = initial
    await runSearch(initial, 1, initialType)
  } else {
    activeType.value = initialType
  }
})
</script>

<style scoped>
.search-hero {
  position: relative;
  isolation: isolate;
  padding-top: 32px;
  padding-bottom: 20px;
}
.search-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 32px;
}
.search-title {
  margin: 10px 0 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(32px, 4.2vw, 56px);
  font-weight: 600;
  line-height: 1;
  letter-spacing: -0.04em;
  color: rgb(var(--paper-rgb));
}
.search-intro {
  max-width: 320px;
  margin: 0 0 6px;
  text-align: right;
  font-size: 12px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.35);
}
.search-form {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 20px;
  padding: 12px 18px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.25);
  color: rgb(var(--paper-rgb) / 0.4);
  transition: border-color 0.2s;
}
.search-form:focus-within {
  border-color: rgb(var(--acid-rgb));
}
.search-form input {
  flex: 1;
  background: transparent;
  border: 0;
  outline: none;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(18px, 2.2vw, 26px);
  color: rgb(var(--paper-rgb));
}
.search-form input::placeholder {
  color: rgb(var(--paper-rgb) / 0.25);
}
.search-form button {
  padding: 8px 20px;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  transition: background 0.2s;
}
.search-form button:hover {
  background: rgb(var(--paper-rgb));
  color: rgb(var(--ink-rgb));
}
.type-filter {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 14px;
}
.type-filter button {
  padding: 7px 16px;
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.45);
  transition: color 0.2s, border-color 0.2s, background 0.2s;
}
.type-filter button:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.type-filter button.active {
  background: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
}
.suggestions {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  margin-top: 14px;
}
.suggestion-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.24em;
  color: rgb(var(--paper-rgb) / 0.25);
}
.suggestions button {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.4);
  transition: color 0.2s;
}
.suggestions button:hover {
  color: rgb(var(--acid-rgb));
}
.result-area {
  margin-top: 20px;
  min-height: 320px;
  scroll-margin-top: 96px;
}
.result-head {
  padding-bottom: 16px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.loading-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.skeleton-row {
  height: 110px;
  background: linear-gradient(90deg, rgb(var(--paper-rgb) / 0.04), rgb(var(--paper-rgb) / 0.08), rgb(var(--paper-rgb) / 0.04));
  background-size: 200% 100%;
  animation: shimmer 1.6s infinite;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
.pager {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 24px;
  padding: 40px 0 8px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.pager button {
  padding: 10px 18px;
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
  color: rgb(var(--paper-rgb) / 0.55);
  transition: color 0.2s, border-color 0.2s;
}
.pager button:hover:not(:disabled) {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.pager button:disabled {
  opacity: 0.3;
  cursor: not-allowed;
}
.empty {
  padding: 80px 0;
  text-align: center;
}
.hint {
  padding: 80px 0;
  text-align: center;
  color: rgb(var(--paper-rgb) / 0.35);
  font-size: 13px;
}
@media (max-width: 768px) {
  .search-hero {
    padding-top: 24px;
  }
  .search-heading {
    display: block;
  }
  .search-intro {
    margin-top: 10px;
    text-align: left;
  }
  .search-title {
    font-size: 34px;
  }
}
</style>
