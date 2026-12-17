<template>
  <div>
    <section v-reveal class="container-nf page-hero">
      <LightRays />
      <p class="eyebrow mb-6">ARCHIVE / TIMELINE / MEMORY</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(64px,11vw,160px)]">
          ARCHIVE<span class="text-acid">.</span>
        </h1>
        <div class="hero-side">
          <p>{{ site.siteDescription || '按时间回望，所有写下的字句都沉淀成一条河。' }}</p>
          <div class="hero-stats">
            <span class="count">{{ totalArticles }} ARTICLES</span>
            <span class="count">{{ filteredYears.length }} YEARS</span>
          </div>
        </div>
      </div>
    </section>

    <section class="container-nf archive-body">
      <div v-if="loading" class="state-text">归档加载中…</div>
      <template v-else-if="years.length">
        <div v-if="categories.length || tags.length" class="filter-bar">
          <div class="filter-head">
            <span class="filter-title">FILTER / 筛选</span>
            <span class="filter-stat">筛选后 {{ totalArticles }} / 全部 {{ allArticles }} 篇</span>
            <button v-if="hasActiveFilter" type="button" class="filter-reset" @click="resetFilters">
              重置筛选
            </button>
          </div>
          <div v-if="categories.length" class="filter-row">
            <span class="filter-label">分类</span>
            <div class="chip-scroll">
              <button
                type="button"
                class="chip"
                :class="{ active: selectedCategory === null }"
                @click="selectedCategory = null"
              >
                全部
              </button>
              <button
                v-for="name in categories"
                :key="name"
                type="button"
                class="chip"
                :class="{ active: selectedCategory === name }"
                @click="pickCategory(name)"
              >
                {{ name }}
              </button>
            </div>
          </div>
          <div v-if="tags.length" class="filter-row">
            <span class="filter-label">标签</span>
            <div class="chip-scroll">
              <button
                type="button"
                class="chip"
                :class="{ active: selectedTagId === null }"
                @click="selectedTagId = null"
              >
                全部
              </button>
              <button
                v-for="tag in tags"
                :key="tag.id"
                type="button"
                class="chip"
                :class="{ active: selectedTagId === tag.id }"
                @click="pickTag(tag.id)"
              >
                {{ tag.name }}
              </button>
            </div>
          </div>
        </div>

        <template v-if="filteredYears.length">
          <div v-for="year in filteredYears" :key="year.year" v-reveal class="year-block">
            <div class="year-head">
              <span class="year-num">{{ year.year }}</span>
              <span class="year-count">{{ year.count }} 篇</span>
              <span class="year-rule" />
            </div>
            <div class="month-list">
              <div v-for="month in year.months" :key="month.month" class="month-block">
                <div class="month-label">
                  <span class="month-num">{{ pad(month.month) }}</span>
                  <span class="month-cn">月</span>
                </div>
                <ul class="items">
                  <li v-for="item in month.articles" :key="item.id" class="archive-item">
                    <RouterLink :to="`/journal/${item.slug}`" class="item-link">
                      <span class="item-date">{{ dayLabel(item.publishTime) }}</span>
                      <span class="item-title">{{ item.title }}</span>
                      <span v-if="item.categoryName" class="item-cat">{{ item.categoryName }}</span>
                    </RouterLink>
                  </li>
                </ul>
              </div>
            </div>
          </div>
        </template>
        <p v-else class="filter-empty">没有符合筛选条件的文章。</p>
      </template>
      <div v-else class="empty">
        <p class="eyebrow mb-4">NO ENTRIES YET</p>
        <h2 class="display-title text-4xl">还没有可归档的文章</h2>
        <p class="empty-hint">等第一篇文章发布后，时间线会在这里展开。</p>
        <RouterLink to="/journal" class="empty-link">去逛文章</RouterLink>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import LightRays from '@/components/bits/LightRays.vue'
import {
  getArticleArchive,
  type ArchiveItemVO,
  type ArchiveMonthVO,
  type ArchiveTagVO,
  type ArchiveYearVO,
} from '@/api/archive'
import { useSiteStore } from '@/stores/site'
import { useSeo } from '@/composables/useSeo'

const site = useSiteStore()
const years = ref<ArchiveYearVO[]>([])
const loading = ref(false)

// 筛选状态：分类按名称匹配，标签按 id 匹配；null 表示「全部」
const selectedCategory = ref<string | null>(null)
const selectedTagId = ref<number | null>(null)

// 将所有文章的扁平平铺，供提取筛选项与统计使用
const allItems = computed<ArchiveItemVO[]>(() =>
  years.value.flatMap((year) => year.months.flatMap((month) => month.articles)),
)

const allArticles = computed(() => allItems.value.length)

// 分类：按名称去重（忽略未分类的空名称），保持首次出现顺序
const categories = computed<string[]>(() => {
  const seen = new Set<string>()
  const result: string[] = []
  for (const item of allItems.value) {
    const name = (item.categoryName || '').trim()
    if (!name || seen.has(name)) continue
    seen.add(name)
    result.push(name)
  }
  return result
})

// 标签：按 id 去重，保持首次出现顺序
const tags = computed<ArchiveTagVO[]>(() => {
  const seen = new Set<number>()
  const result: ArchiveTagVO[] = []
  for (const item of allItems.value) {
    for (const tag of item.tags) {
      if (seen.has(tag.id)) continue
      seen.add(tag.id)
      result.push(tag)
    }
  }
  return result
})

const hasActiveFilter = computed(
  () => selectedCategory.value !== null || selectedTagId.value !== null,
)

// 分类与标签同时生效（AND）
function matchesFilter(item: ArchiveItemVO): boolean {
  if (selectedCategory.value !== null && (item.categoryName || '').trim() !== selectedCategory.value) {
    return false
  }
  if (selectedTagId.value !== null) {
    if (!item.tags.some((tag) => tag.id === selectedTagId.value)) return false
  }
  return true
}

// 过滤后的时间线：隐藏空月份、空年份，并重算各层级计数
const filteredYears = computed<ArchiveYearVO[]>(() => {
  const result: ArchiveYearVO[] = []
  for (const year of years.value) {
    const months: ArchiveMonthVO[] = []
    let yearCount = 0
    for (const month of year.months) {
      const articles = month.articles.filter(matchesFilter)
      if (!articles.length) continue
      months.push({ month: month.month, count: articles.length, articles })
      yearCount += articles.length
    }
    if (!months.length) continue
    result.push({ year: year.year, count: yearCount, months })
  }
  return result
})

// 顶部统计改为过滤后的文章数量
const totalArticles = computed(() => filteredYears.value.reduce((sum, year) => sum + year.count, 0))

function pickCategory(name: string) {
  selectedCategory.value = selectedCategory.value === name ? null : name
}

function pickTag(id: number) {
  selectedTagId.value = selectedTagId.value === id ? null : id
}

function resetFilters() {
  selectedCategory.value = null
  selectedTagId.value = null
}

useSeo(() => ({
  title: 'Archive · 归档',
  description: site.siteDescription || 'NOFRAME 文章归档：按年份与月份浏览所有文章。',
  keywords: site.siteKeywords,
  canonical: '/archive',
}))

function pad(value: number) {
  return String(value).padStart(2, '0')
}

/** 归档中只展示“月.日”，年份已由年份标题承载。 */
function dayLabel(value: string) {
  if (!value) return ''
  const date = new Date(value.replace(' ', 'T'))
  if (Number.isNaN(date.getTime())) return value
  return `${pad(date.getMonth() + 1)}.${pad(date.getDate())}`
}

onMounted(async () => {
  loading.value = true
  try {
    years.value = await getArticleArchive()
  } catch {
    years.value = []
  } finally {
    loading.value = false
  }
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
.hero-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 20px;
}
.count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.2em;
  color: rgb(var(--acid-rgb));
}
.archive-body {
  padding-top: 16px;
  padding-bottom: 96px;
}
.state-text {
  padding: 60px 0;
  color: rgb(var(--paper-rgb) / 0.3);
  font-size: 13px;
  text-align: center;
}
.year-block {
  padding: 40px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.year-block:first-child {
  border-top: 0;
}
.year-head {
  display: flex;
  align-items: baseline;
  gap: 16px;
  margin-bottom: 20px;
}
.year-num {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(40px, 6vw, 72px);
  font-weight: 700;
  line-height: 1;
  letter-spacing: -0.03em;
  color: rgb(var(--paper-rgb) / 0.9);
}
.year-count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.12em;
  color: rgb(var(--acid-rgb));
}
.year-rule {
  flex: 1;
  height: 1px;
  background: rgb(var(--paper-rgb) / 0.08);
}
.month-list {
  display: flex;
  flex-direction: column;
  gap: 22px;
}
.month-block {
  display: grid;
  grid-template-columns: 88px 1fr;
  gap: 24px;
}
.month-label {
  display: flex;
  align-items: baseline;
  gap: 4px;
  padding-top: 2px;
}
.month-num {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 22px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.28);
}
.month-cn {
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.28);
}
.items {
  list-style: none;
  margin: 0;
  padding: 0;
}
.archive-item {
  border-top: 1px solid rgb(var(--paper-rgb) / 0.06);
}
.archive-item:first-child {
  border-top: 0;
}
.item-link {
  display: flex;
  align-items: baseline;
  gap: 16px;
  padding: 10px 4px;
  transition: background 0.2s, color 0.2s;
}
.item-link:hover {
  background: rgb(var(--acid-rgb) / 0.04);
}
.item-link:hover .item-title {
  color: rgb(var(--acid-rgb));
}
.item-date {
  flex: none;
  width: 52px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.06em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.item-title {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 15px;
  font-weight: 500;
  color: rgb(var(--paper-rgb) / 0.82);
  transition: color 0.2s;
}
.item-cat {
  flex: none;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.empty {
  padding: 90px 0;
  text-align: center;
}
.empty-hint {
  margin-top: 16px;
  font-size: 14px;
  color: rgb(var(--paper-rgb) / 0.4);
}
.empty-link {
  display: inline-block;
  margin-top: 28px;
  padding: 12px 28px;
  border: 1px solid rgb(var(--paper-rgb) / 0.18);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.7);
  transition: border-color 0.2s, color 0.2s;
}
.empty-link:hover {
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--acid-rgb));
}
.filter-bar {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 32px;
  padding: 16px 18px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.filter-head {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px 16px;
}
.filter-title {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.2em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.filter-stat {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.08em;
  color: rgb(var(--acid-rgb));
}
.filter-reset {
  margin-left: auto;
  padding: 5px 12px;
  border: 1px solid rgb(var(--paper-rgb) / 0.18);
  background: transparent;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.7);
  cursor: pointer;
  transition: border-color 0.2s, color 0.2s;
}
.filter-reset:hover {
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--acid-rgb));
}
.filter-row {
  display: flex;
  align-items: center;
  gap: 14px;
}
.filter-label {
  flex: none;
  width: 40px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.chip-scroll {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding-bottom: 2px;
  -webkit-overflow-scrolling: touch;
  scrollbar-width: none;
}
.chip-scroll::-webkit-scrollbar {
  display: none;
}
.chip {
  flex: none;
  padding: 5px 12px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  background: transparent;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.04em;
  color: rgb(var(--paper-rgb) / 0.6);
  white-space: nowrap;
  cursor: pointer;
  transition: border-color 0.2s, color 0.2s, background 0.2s;
}
.chip:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  color: rgb(var(--paper-rgb) / 0.85);
}
.chip.active {
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--acid-rgb));
  background: rgb(var(--acid-rgb) / 0.08);
}
.filter-empty {
  padding: 60px 0;
  text-align: center;
  font-size: 13px;
  color: rgb(var(--paper-rgb) / 0.35);
}
@media (max-width: 768px) {
  .page-hero {
    padding-top: 40px;
  }
  .hero-row {
    flex-direction: column;
    align-items: flex-start;
  }
  .hero-side {
    padding-bottom: 0;
  }
  .month-block {
    grid-template-columns: 56px 1fr;
    gap: 16px;
  }
  .item-cat {
    display: none;
  }
  .filter-bar {
    padding: 14px;
  }
  .filter-head {
    gap: 6px 10px;
  }
  .filter-label {
    width: 32px;
  }
  .filter-row {
    gap: 10px;
  }
}
</style>
