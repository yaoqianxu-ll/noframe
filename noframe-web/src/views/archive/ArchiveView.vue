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
            <span class="count">{{ years.length }} YEARS</span>
          </div>
        </div>
      </div>
    </section>

    <section class="container-nf archive-body">
      <div v-if="loading" class="state-text">归档加载中…</div>
      <template v-else-if="years.length">
        <div v-for="year in years" :key="year.year" v-reveal class="year-block">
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
import { getArticleArchive, type ArchiveYearVO } from '@/api/archive'
import { useSiteStore } from '@/stores/site'
import { useSeo } from '@/composables/useSeo'

const site = useSiteStore()
const years = ref<ArchiveYearVO[]>([])
const loading = ref(false)

const totalArticles = computed(() => years.value.reduce((sum, year) => sum + year.count, 0))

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
}
</style>
