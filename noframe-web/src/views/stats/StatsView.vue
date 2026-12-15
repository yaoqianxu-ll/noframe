<template>
  <div>
    <section v-reveal class="container-nf stats-hero">
      <LightRays />
      <p class="eyebrow mb-6">DATA / WRITING / TIME</p>
      <div class="hero-row">
        <div>
          <h1 class="display-title text-[clamp(52px,9vw,128px)]">STATS<span class="text-acid">.</span></h1>
          <p class="hero-sub">{{ year ? `${year} 年度写作报告` : '公开、克制地记录这个数字实验室的生长。' }}</p>
        </div>
        <div class="year-switch">
          <button type="button" :class="{ active: !year }" @click="selectYear(null)">ALL TIME</button>
          <button
            v-for="item in stats?.years || []"
            :key="item"
            type="button"
            :class="{ active: year === item }"
            @click="selectYear(item)"
          >
            {{ item }}
          </button>
        </div>
      </div>
    </section>

    <div v-if="loading" class="container-nf placeholder">
      <div class="skeleton skeleton-title" />
      <div v-for="i in 4" :key="i" class="skeleton skeleton-line" />
    </div>
    <div v-else-if="error" class="container-nf placeholder">
      <p class="eyebrow mb-4">STATS UNAVAILABLE</p>
      <p>{{ error }}</p>
    </div>
    <template v-else-if="stats">
      <section v-reveal class="container-nf metric-grid">
        <div v-for="card in cards" :key="card.label" class="metric-card">
          <span class="metric-label">{{ card.label }}</span>
          <div class="metric-value">
            <strong>{{ card.value }}</strong>
            <span class="metric-suffix">{{ card.suffix }}</span>
          </div>
        </div>
      </section>

      <section v-reveal class="container-nf panel">
        <div class="panel-head">
          <div>
            <p class="panel-eyebrow">RHYTHM</p>
            <h2>{{ year ? `${year} 年写作节奏` : '近一年写作节奏' }}</h2>
          </div>
          <div class="streak">
            <span>当前连续 <strong>{{ stats.streak.current }}</strong> 天</span>
            <span>最长连续 <strong>{{ stats.streak.longest }}</strong> 天</span>
          </div>
        </div>
        <div class="heatmap-wrap">
          <div class="heatmap">
            <div v-for="(week, weekIndex) in heatmap.weeks" :key="weekIndex" class="heat-week">
              <span
                v-for="cell in week"
                :key="cell.date"
                class="heat-cell"
                :class="[`level-${cell.level}`, { muted: !cell.inRange }]"
                :title="cell.title"
              />
            </div>
          </div>
          <div class="heat-legend">
            <span>{{ heatmap.startLabel }}</span>
            <span class="legend-scale">少 <i class="heat-cell level-0" /><i class="heat-cell level-1" /><i class="heat-cell level-2" /><i class="heat-cell level-3" /><i class="heat-cell level-4" /> 多</span>
            <span>{{ heatmap.endLabel }}</span>
          </div>
        </div>
      </section>

      <div class="container-nf two-col">
        <section v-reveal class="panel">
          <div class="panel-head">
            <div>
              <p class="panel-eyebrow">MONTHLY</p>
              <h2>月度产出</h2>
            </div>
            <span class="panel-note">篇 / 月</span>
          </div>
          <div class="bar-chart">
            <div
              v-for="month in stats.months"
              :key="month.month"
              class="bar-item"
              :title="`${month.month} · ${month.count} 篇 · ${formatNumber(month.words)} 字词`"
            >
              <span class="bar-count">{{ month.count || '' }}</span>
              <div class="bar-track">
                <div class="bar-fill" :style="{ height: `${monthBarHeight(month.count)}%` }" />
              </div>
              <span class="bar-label">{{ month.month.slice(5) }}</span>
            </div>
          </div>
          <p v-if="!stats.months.length" class="empty-line">暂无月度数据</p>
        </section>

        <section v-reveal class="panel">
          <div class="panel-head">
            <div>
              <p class="panel-eyebrow">TOPICS</p>
              <h2>主题分布</h2>
            </div>
            <span class="panel-note">TOP {{ Math.min(stats.tags.length, 8) }}</span>
          </div>
          <div v-if="stats.tags.length" class="tag-bars">
            <div v-for="tag in stats.tags.slice(0, 8)" :key="tag.name" class="tag-row">
              <span class="tag-name"># {{ tag.name }}</span>
              <span class="tag-track"><i :style="{ width: `${tagWidth(tag.count)}%` }" /></span>
              <span class="tag-count">{{ tag.count }}</span>
            </div>
          </div>
          <p v-else class="empty-line">还没有足够的标签数据</p>
          <div v-if="stats.categories.length" class="category-row">
            <span v-for="category in stats.categories" :key="category.name" class="category-chip">
              {{ category.name }} · {{ category.count }}
            </span>
          </div>
        </section>
      </div>

      <div class="container-nf two-col">
        <section v-reveal class="panel">
          <div class="panel-head">
            <div>
              <p class="panel-eyebrow">READING</p>
              <h2>最受阅读</h2>
            </div>
            <span class="panel-note">TOP 5</span>
          </div>
          <ol v-if="stats.topArticles.length" class="rank-list">
            <li v-for="(item, index) in stats.topArticles" :key="item.id">
              <span class="rank-index">{{ String(index + 1).padStart(2, '0') }}</span>
              <RouterLink :to="contentLink(item)" class="rank-title">{{ item.title }}</RouterLink>
              <span class="rank-meta">{{ formatNumber(item.views) }}</span>
            </li>
          </ol>
          <p v-else class="empty-line">暂无文章阅读数据</p>
        </section>

        <section v-reveal class="panel">
          <div class="panel-head">
            <div>
              <p class="panel-eyebrow">MILESTONES</p>
              <h2>{{ year ? '年度切片' : '时间切片' }}</h2>
            </div>
          </div>
          <div v-if="stats.firstContent" class="milestone">
            <span class="milestone-label">FIRST</span>
            <RouterLink :to="contentLink(stats.firstContent)" class="milestone-title">{{ stats.firstContent.title }}</RouterLink>
            <span class="milestone-date">{{ stats.firstContent.date }}</span>
          </div>
          <div v-if="stats.lastContent" class="milestone">
            <span class="milestone-label">LATEST</span>
            <RouterLink :to="contentLink(stats.lastContent)" class="milestone-title">{{ stats.lastContent.title }}</RouterLink>
            <span class="milestone-date">{{ stats.lastContent.date }}</span>
          </div>
          <div v-if="stats.reading" class="reading-stats">
            <div>
              <span>平均阅读时长</span>
              <strong>{{ formatSeconds(stats.reading.averageSeconds) }}</strong>
            </div>
            <div>
              <span>完读率</span>
              <strong>{{ stats.reading.completionRate.toFixed(0) }}%</strong>
            </div>
          </div>
          <RouterLink to="/now" class="panel-link">现在正在做什么 <span>→</span></RouterLink>
        </section>
      </div>

      <p class="container-nf generated">
        数据更新于 {{ stats.generatedAt }} · 仅统计已发布内容 · 字词不含代码块
      </p>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import LightRays from '@/components/bits/LightRays.vue'
import {
  getAnnualStats,
  getStatsOverview,
  type PublicStatsVO,
  type StatsContentBrief,
} from '@/api/stats'
import { useSeo } from '@/composables/useSeo'

interface HeatCell {
  date: string
  count: number
  level: number
  inRange: boolean
  title: string
}

const route = useRoute()
const router = useRouter()
const stats = ref<PublicStatsVO | null>(null)
const loading = ref(true)
const error = ref('')

const year = computed<number | null>(() => {
  const raw = route.params.year
  if (!raw) {
    return null
  }
  const value = Number(raw)
  return Number.isInteger(value) && value >= 2000 && value <= 2100 ? value : null
})

useSeo(() => ({
  title: year.value ? `${year.value} 年度写作报告 · Stats` : 'Stats · 公开数据面板',
  description: 'NOFRAME 的公开创作数据：文章、笔记、作品与写作节奏。',
  keywords: '写作报告,数据面板,年度总结,NOFRAME',
  canonical: year.value ? `/stats/${year.value}` : '/stats',
}))

const cards = computed(() => {
  const totals = stats.value?.totals
  return [
    { label: '文章', value: formatNumber(totals?.articles), suffix: '篇' },
    { label: '笔记', value: formatNumber(totals?.notes), suffix: '条' },
    { label: '作品', value: formatNumber(totals?.projects), suffix: '个' },
    { label: '实验', value: formatNumber(totals?.labs), suffix: '项' },
    { label: '字词', value: formatNumber(totals?.words), suffix: '字' },
    { label: '阅读', value: formatNumber(totals?.views), suffix: '次' },
  ]
})

const heatmap = computed(() => {
  const data = stats.value
  if (!data) {
    return { weeks: [] as HeatCell[][], startLabel: '', endLabel: '' }
  }
  const selectedYear = year.value
  const end = selectedYear ? new Date(selectedYear, 11, 31) : new Date()
  const start = selectedYear
    ? new Date(selectedYear, 0, 1)
    : new Date(end.getFullYear(), end.getMonth(), end.getDate() - 364)
  start.setHours(0, 0, 0, 0)
  end.setHours(0, 0, 0, 0)
  const aligned = new Date(start)
  const offset = (aligned.getDay() + 6) % 7
  aligned.setDate(aligned.getDate() - offset)

  const dayMap = new Map(data.days.map((day) => [day.date, day]))
  const weeks: HeatCell[][] = []
  const cursor = new Date(aligned)
  while (cursor <= end) {
    const week: HeatCell[] = []
    for (let i = 0; i < 7; i++) {
      const inRange = cursor >= start && cursor <= end
      const date = isoDate(cursor)
      const count = dayMap.get(date)?.count ?? 0
      week.push({
        date,
        count,
        level: count === 0 ? 0 : count === 1 ? 1 : count === 2 ? 2 : count <= 4 ? 3 : 4,
        inRange,
        title: inRange ? `${date} · ${count} 篇` : '',
      })
      cursor.setDate(cursor.getDate() + 1)
    }
    weeks.push(week)
  }
  return { weeks, startLabel: isoDate(start), endLabel: isoDate(end) }
})

const maxMonthCount = computed(() => Math.max(1, ...(stats.value?.months || []).map((month) => month.count)))
const maxTagCount = computed(() => Math.max(1, ...(stats.value?.tags || []).map((tag) => tag.count)))

function monthBarHeight(count: number) {
  if (!count) {
    return 2
  }
  return Math.max(6, Math.round((count / maxMonthCount.value) * 100))
}

function tagWidth(count: number) {
  return Math.max(4, Math.round((count / maxTagCount.value) * 100))
}

function isoDate(date: Date) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function formatNumber(value?: number | null) {
  return new Intl.NumberFormat('zh-CN').format(value || 0)
}

function formatSeconds(seconds?: number | null) {
  if (!seconds) {
    return '—'
  }
  if (seconds < 60) {
    return `${Math.round(seconds)} 秒`
  }
  return `${Math.floor(seconds / 60)} 分 ${Math.round(seconds % 60)} 秒`
}

function contentLink(item: StatsContentBrief) {
  switch (item.type) {
    case 'NOTE':
      return `/notes/${item.slug}`
    case 'PROJECT':
      return `/works/${item.slug}`
    case 'LAB':
      return `/lab/${item.slug}`
    default:
      return `/journal/${item.slug}`
  }
}

function selectYear(value: number | null) {
  if (value === year.value) {
    return
  }
  router.push(value ? `/stats/${value}` : '/stats')
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    stats.value = year.value ? await getAnnualStats(year.value) : await getStatsOverview()
  } catch (e) {
    error.value = (e as Error).message
    stats.value = null
  } finally {
    loading.value = false
  }
}

watch(year, load, { immediate: true })
</script>

<style scoped>
.stats-hero {
  position: relative;
  isolation: isolate;
  padding-top: 72px;
  padding-bottom: 44px;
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
.hero-sub {
  margin: 18px 0 0;
  max-width: 520px;
  font-size: 13px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.45);
}
.year-switch {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  padding-bottom: 10px;
}
.year-switch button {
  padding: 8px 14px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.55);
  transition: all 0.2s;
}
.year-switch button:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  color: rgb(var(--acid-rgb));
}
.year-switch button.active {
  background: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
}
.metric-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.metric-card {
  padding: 26px 18px;
  border-right: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.metric-card:last-child {
  border-right: 0;
}
.metric-label {
  display: block;
  margin-bottom: 12px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.2em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.metric-value {
  display: flex;
  align-items: baseline;
  gap: 6px;
}
.metric-value strong {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(24px, 2.8vw, 40px);
  font-weight: 600;
  letter-spacing: -0.04em;
  line-height: 1;
}
.metric-suffix {
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.panel {
  margin-top: 28px;
  padding: 28px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--surface-rgb) / 0.35);
}
.two-col {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(0, 0.75fr);
  gap: 28px;
}
.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 26px;
}
.panel-eyebrow {
  margin: 0 0 8px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.24em;
  color: rgb(var(--acid-rgb));
}
.panel-head h2 {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 20px;
  font-weight: 600;
  letter-spacing: -0.02em;
}
.panel-note {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.streak {
  display: flex;
  gap: 18px;
  flex-wrap: wrap;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.4);
}
.streak strong {
  color: rgb(var(--acid-rgb));
  font-weight: 600;
}
.heatmap-wrap {
  overflow-x: auto;
  padding-bottom: 4px;
}
.heatmap {
  display: flex;
  gap: 3px;
  min-width: max-content;
}
.heat-week {
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.heat-cell {
  display: inline-block;
  width: 11px;
  height: 11px;
  background: rgb(var(--paper-rgb) / 0.06);
}
.heat-cell.level-1 {
  background: rgb(var(--acid-rgb) / 0.28);
}
.heat-cell.level-2 {
  background: rgb(var(--acid-rgb) / 0.46);
}
.heat-cell.level-3 {
  background: rgb(var(--acid-rgb) / 0.7);
}
.heat-cell.level-4 {
  background: rgb(var(--acid-rgb));
}
.heat-cell.muted {
  visibility: hidden;
}
.heat-legend {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 16px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.legend-scale {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.bar-chart {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  height: 190px;
  padding-top: 18px;
}
.bar-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 7px;
  height: 100%;
  min-width: 0;
}
.bar-count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.bar-track {
  position: relative;
  flex: 1;
  width: 100%;
  max-width: 34px;
  background: rgb(var(--paper-rgb) / 0.05);
}
.bar-fill {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  background: linear-gradient(180deg, rgb(var(--acid-rgb)), rgb(var(--acid-rgb) / 0.35));
  transition: height 0.5s cubic-bezier(0.22, 1, 0.36, 1);
}
.bar-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.tag-bars {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.tag-row {
  display: grid;
  grid-template-columns: 90px minmax(0, 1fr) 34px;
  align-items: center;
  gap: 10px;
}
.tag-name {
  overflow: hidden;
  font-size: 11px;
  white-space: nowrap;
  text-overflow: ellipsis;
  color: rgb(var(--paper-rgb) / 0.6);
}
.tag-track {
  height: 4px;
  background: rgb(var(--paper-rgb) / 0.07);
}
.tag-track i {
  display: block;
  height: 100%;
  background: rgb(var(--acid-rgb) / 0.7);
}
.tag-count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  text-align: right;
  color: rgb(var(--paper-rgb) / 0.35);
}
.category-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.category-chip {
  padding: 5px 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.45);
}
.rank-list {
  margin: 0;
  padding: 0;
  list-style: none;
}
.rank-list li {
  display: flex;
  align-items: baseline;
  gap: 14px;
  padding: 13px 0;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.rank-list li:first-child {
  padding-top: 0;
}
.rank-index {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--acid-rgb) / 0.6);
}
.rank-title {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  font-size: 13px;
  white-space: nowrap;
  text-overflow: ellipsis;
  color: rgb(var(--paper-rgb) / 0.75);
  transition: color 0.2s;
}
.rank-title:hover {
  color: rgb(var(--acid-rgb));
}
.rank-meta {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.milestone {
  display: grid;
  grid-template-columns: 52px minmax(0, 1fr) auto;
  align-items: baseline;
  gap: 12px;
  padding: 13px 0;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.milestone-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  color: rgb(var(--acid-rgb) / 0.6);
}
.milestone-title {
  overflow: hidden;
  font-size: 13px;
  white-space: nowrap;
  text-overflow: ellipsis;
  color: rgb(var(--paper-rgb) / 0.75);
}
.milestone-title:hover {
  color: rgb(var(--acid-rgb));
}
.milestone-date {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.reading-stats {
  display: flex;
  gap: 32px;
  margin-top: 22px;
  padding-top: 20px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.reading-stats div {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.reading-stats span {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.reading-stats strong {
  font-size: 16px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.75);
}
.panel-link {
  display: inline-flex;
  gap: 8px;
  margin-top: 26px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.45);
  transition: color 0.2s;
}
.panel-link:hover {
  color: rgb(var(--acid-rgb));
}
.generated {
  margin-top: 34px;
  padding-bottom: 60px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.25);
}
.empty-line {
  margin: 20px 0 0;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.placeholder {
  min-height: 320px;
  padding-top: 40px;
}
.skeleton {
  background: linear-gradient(90deg, rgb(var(--paper-rgb) / 0.04), rgb(var(--paper-rgb) / 0.08), rgb(var(--paper-rgb) / 0.04));
  background-size: 200% 100%;
  animation: shimmer 1.6s infinite;
}
.skeleton-title {
  width: 40%;
  height: 64px;
  margin-bottom: 24px;
}
.skeleton-line {
  height: 14px;
  margin-bottom: 12px;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
@media (max-width: 1100px) {
  .metric-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .metric-card:nth-child(3n) {
    border-right: 0;
  }
}
@media (max-width: 900px) {
  .two-col {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 640px) {
  .stats-hero {
    padding-top: 40px;
  }
  .metric-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .metric-card:nth-child(3n) {
    border-right: 1px solid rgb(var(--paper-rgb) / 0.08);
  }
  .metric-card:nth-child(2n) {
    border-right: 0;
  }
  .panel {
    padding: 20px;
  }
  .panel-head {
    flex-direction: column;
    gap: 12px;
  }
  .heat-legend {
    flex-wrap: wrap;
  }
}
</style>
