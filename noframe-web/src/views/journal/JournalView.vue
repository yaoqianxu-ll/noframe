<template>
  <div>
    <section v-reveal class="container-nf page-hero">
      <LightRays />
      <p class="eyebrow mb-6">WRITING / THINKING / RECORDING</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(64px,11vw,160px)]">
          JOURNAL<span class="text-acid">.</span>
        </h1>
        <div class="hero-side">
          <p>{{ site.siteDescription || '记录代码、设计与创造力的交汇处。' }}</p>
          <span class="count">{{ total }} ARTICLES</span>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf filters">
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
      <div class="filter-search">
        <Search :size="15" class="search-icon" />
        <input
          v-model="keyword"
          placeholder="搜索文章标题或摘要"
          @keyup.enter="applyKeyword"
        />
        <button v-if="keyword" class="clear-btn" aria-label="清除搜索" @click="clearKeyword">
          <X :size="14" />
        </button>
      </div>
    </section>

    <section v-if="tags.length" v-reveal class="container-nf tag-strip">
      <span class="tag-label">TAGS</span>
      <button
        v-for="tag in tags"
        :key="tag.id"
        class="tag-chip"
        :class="{ active: tagId === tag.id }"
        @click="setTag(tag.id)"
      >
        # {{ tag.name }}
      </button>
    </section>

    <section v-if="hotArticles.length" v-reveal class="container-nf hot-section">
      <div class="hot-head">
        <span class="eyebrow">TRENDING NOW</span>
        <h2 class="display-title text-2xl md:text-3xl">热门排行</h2>
      </div>
      <div class="hot-grid">
        <RouterLink
          v-for="(item, index) in hotArticles"
          :key="item.id"
          :to="`/journal/${item.slug}`"
          class="hot-item"
        >
          <span class="hot-rank" :class="{ top: index < 3 }">{{ String(index + 1).padStart(2, '0') }}</span>
          <span class="hot-main">
            <strong>{{ item.title }}</strong>
            <small>{{ item.viewCount }} 阅读 · {{ item.likeCount }} 赞 · {{ item.commentCount }} 评论</small>
          </span>
        </RouterLink>
      </div>
    </section>

    <section v-reveal class="container-nf article-list">
      <div v-if="loading && articles.length === 0" class="loading-list">
        <div v-for="i in 4" :key="i" class="skeleton-row" />
      </div>
      <template v-else-if="articles.length">
        <ArticleRow v-for="(article, index) in articles" :key="article.id" :article="article" :index="index" />
        <div v-if="hasMore" class="load-more">
          <button :disabled="loading" @click="loadMore">
            {{ loading ? '加载中…' : '加载更多' }}
            <ArrowDown :size="15" />
          </button>
        </div>
      </template>
      <div v-else class="empty">
        <p class="eyebrow mb-4">NOTHING FOUND</p>
        <h2 class="display-title text-4xl">没有找到文章</h2>
        <p class="mt-4 text-sm text-fog">试试切换分类或更换关键词。</p>
        <button class="mt-8 border border-paper/20 px-6 py-3 font-mono text-[10px] uppercase tracking-[0.2em] hover:border-acid hover:text-acid" @click="resetAll">
          重置筛选
        </button>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ArrowDown, Search, X } from 'lucide-vue-next'
import ArticleRow from '@/components/ArticleRow.vue'
import { getHotArticles, listCategories, listTags, pageArticles, type ArticleVO, type CategoryVO, type TagVO } from '@/api/content'
import LightRays from '@/components/bits/LightRays.vue'
import { useSiteStore } from '@/stores/site'
import { useSeo } from '@/composables/useSeo'

const site = useSiteStore()
const categories = ref<CategoryVO[]>([])
const tags = ref<TagVO[]>([])
const articles = ref<ArticleVO[]>([])
const hotArticles = ref<ArticleVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = 10
const loading = ref(false)
const categoryId = ref<number | null>(null)
const tagId = ref<number | null>(null)
const keyword = ref('')

const hasMore = computed(() => articles.value.length < total.value)

useSeo(() => ({
  title: 'Journal · 文章',
  description: site.siteDescription || 'NOFRAME 的文章与思考。',
  keywords: site.siteKeywords,
  canonical: '/journal',
}))

async function load(reset = false) {
  if (loading.value) return
  if (reset) {
    page.value = 1
    articles.value = []
  }
  loading.value = true
  try {
    const data = await pageArticles({
      page: page.value,
      pageSize,
      categoryId: categoryId.value ?? undefined,
      tagId: tagId.value ?? undefined,
      keyword: keyword.value.trim() || undefined,
    })
    articles.value = reset ? data.records : [...articles.value, ...data.records]
    total.value = data.total
  } catch {
    // 保持现有列表
  } finally {
    loading.value = false
  }
}

function setCategory(id: number | null) {
  categoryId.value = id
  load(true)
}

function setTag(id: number) {
  tagId.value = tagId.value === id ? null : id
  load(true)
}

function applyKeyword() {
  load(true)
}

function clearKeyword() {
  keyword.value = ''
  load(true)
}

function resetAll() {
  categoryId.value = null
  tagId.value = null
  keyword.value = ''
  load(true)
}

function loadMore() {
  page.value += 1
  load()
}

onMounted(async () => {
  const [categoryList, tagList, hot] = await Promise.all([
    listCategories('ARTICLE').catch(() => [] as CategoryVO[]),
    listTags().catch(() => [] as TagVO[]),
    getHotArticles(8).catch(() => [] as ArticleVO[]),
  ])
  categories.value = categoryList
  tags.value = tagList
  hotArticles.value = hot
  await load(true)
})
</script>

<style scoped>
.hot-section {
  padding-top: 32px;
  padding-bottom: 8px;
}
.hot-head {
  display: flex;
  align-items: baseline;
  gap: 16px;
  margin-bottom: 18px;
}
.hot-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 10px 28px;
}
.hot-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 14px;
  border: 1px solid rgb(var(--paper-rgb) / 0.08);
  transition: border-color 0.2s, background 0.2s;
}
.hot-item:hover {
  border-color: rgb(var(--acid-rgb) / 0.45);
  background: rgb(var(--acid-rgb) / 0.04);
}
.hot-rank {
  flex: none;
  width: 34px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 16px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.28);
}
.hot-rank.top {
  color: rgb(var(--acid-rgb));
}
.hot-main {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}
.hot-main strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
  font-weight: 500;
  color: rgb(var(--paper-rgb) / 0.85);
}
.hot-main small {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.35);
}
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
  font-size: 13px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.45);
}
.count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.24em;
  color: rgb(var(--acid-rgb));
}
.filters {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
  padding: 24px 0;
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
.filter-search {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 280px;
  padding: 10px 14px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  transition: border-color 0.2s;
}
.filter-search:focus-within {
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.search-icon {
  color: rgb(var(--paper-rgb) / 0.35);
  flex: none;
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
.clear-btn {
  color: rgb(var(--paper-rgb) / 0.4);
}
.clear-btn:hover {
  color: rgb(var(--acid-rgb));
}
.tag-strip {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  padding: 16px 0 0;
}
.tag-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.24em;
  color: rgb(var(--paper-rgb) / 0.25);
}
.tag-chip {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.35);
  transition: color 0.2s;
}
.tag-chip:hover,
.tag-chip.active {
  color: rgb(var(--acid-rgb));
}
.article-list {
  margin-top: 16px;
  min-height: 400px;
}
.loading-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding-top: 24px;
}
.skeleton-row {
  height: 120px;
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
  margin-top: 48px;
}
.load-more button {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 14px 36px;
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
.load-more button:disabled {
  opacity: 0.4;
}
.empty {
  padding: 90px 0;
  text-align: center;
}
@media (max-width: 768px) {
  .page-hero {
    padding-top: 40px;
  }
  .hero-row {
    flex-direction: column;
    align-items: flex-start;
  }
  .filter-search {
    width: 100%;
  }
}
</style>
