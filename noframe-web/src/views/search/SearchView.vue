<template>
  <div>
    <section v-reveal class="container-nf search-hero">
      <LightRays />
      <p class="eyebrow mb-6">SEARCH THE ARCHIVE</p>
      <h1 class="display-title text-[clamp(56px,9vw,130px)]">SEARCH<span class="text-acid">.</span></h1>
      <form class="search-form" @submit.prevent="runSearch(keyword)">
        <Search :size="20" />
        <input
          v-model="keyword"
          placeholder="搜索文章、想法与关键词…"
          autofocus
          aria-label="搜索"
        />
        <button type="submit">搜索</button>
      </form>
      <div class="suggestions">
        <span class="suggestion-label">POPULAR</span>
        <button v-for="tag in tags.slice(0, 8)" :key="tag.id" @click="runSearch(tag.name)">
          # {{ tag.name }}
        </button>
      </div>
    </section>

    <section v-reveal class="container-nf result-area">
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
          <ArticleRow v-for="(article, index) in results" :key="article.id" :article="article" :index="index" />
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
        <p>输入关键词开始搜索，支持标题与摘要匹配。</p>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { Search } from 'lucide-vue-next'
import ArticleRow from '@/components/ArticleRow.vue'
import { listTags, searchArticles, type ArticleVO, type TagVO } from '@/api/content'
import LightRays from '@/components/bits/LightRays.vue'
import { useSeo } from '@/composables/useSeo'

const route = useRoute()
const router = useRouter()
const keyword = ref('')
const currentKeyword = ref('')
const results = ref<ArticleVO[]>([])
const total = ref(0)
const loading = ref(false)
const searched = ref(false)
const tags = ref<TagVO[]>([])

useSeo(() => ({
  title: 'Search · 搜索',
  description: '搜索 NOFRAME 的文章、思考与关键词。',
  canonical: '/search',
}))

async function runSearch(value: string) {
  if (loading.value) return
  const query = value.trim()
  keyword.value = query
  if (!query) return
  currentKeyword.value = query
  loading.value = true
  searched.value = true
  await router.replace({ query: { keyword: query } })
  try {
    const data = await searchArticles(query, 1, 20)
    results.value = data.records
    total.value = data.total
  } catch {
    results.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  tags.value = await listTags().catch(() => [] as TagVO[])
  const initial = typeof route.query.keyword === 'string' ? route.query.keyword : ''
  if (initial) {
    keyword.value = initial
    await runSearch(initial)
  }
})
</script>

<style scoped>
.search-hero {
  position: relative;
  isolation: isolate;
  padding-top: 72px;
  padding-bottom: 40px;
}
.search-form {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 44px;
  padding: 16px 22px;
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
  font-family: 'Space Grotesk', 'PingFang SC', sans-serif;
  font-size: clamp(20px, 2.6vw, 32px);
  color: rgb(var(--paper-rgb));
}
.search-form input::placeholder {
  color: rgb(var(--paper-rgb) / 0.25);
}
.search-form button {
  padding: 10px 24px;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  font-family: 'JetBrains Mono', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  transition: background 0.2s;
}
.search-form button:hover {
  background: rgb(var(--paper-rgb));
  color: rgb(var(--ink-rgb));
}
.suggestions {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  margin-top: 24px;
}
.suggestion-label {
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  letter-spacing: 0.24em;
  color: rgb(var(--paper-rgb) / 0.25);
}
.suggestions button {
  font-family: 'JetBrains Mono', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.4);
  transition: color 0.2s;
}
.suggestions button:hover {
  color: rgb(var(--acid-rgb));
}
.result-area {
  margin-top: 40px;
  min-height: 320px;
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
    padding-top: 40px;
  }
}
</style>
