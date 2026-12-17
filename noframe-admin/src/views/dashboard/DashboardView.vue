<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">仪表盘</h1>
        <p class="page-desc">{{ today }} · 欢迎回来，{{ auth.displayName }}</p>
      </div>
      <n-button quaternary :loading="loading" @click="load">刷新数据</n-button>
    </div>

    <n-spin :show="loading">
      <div class="stat-grid">
        <div v-for="card in statCards" :key="card.label" class="stat-card">
          <div class="stat-top">
            <span class="stat-label">{{ card.label }}</span>
            <Icon :icon="card.icon" class="stat-icon" />
          </div>
          <strong class="stat-value">{{ card.value }}</strong>
          <span class="stat-sub">{{ card.sub }}</span>
          <span class="stat-line" :style="{ background: card.color }" />
        </div>
      </div>

      <n-card class="review-card">
        <template #header>
          <div class="card-head">
            <span>审核待办</span>
            <span class="review-head-total">待审 <strong>{{ reviewTotal }}</strong></span>
          </div>
        </template>
        <div class="review-grid">
          <button
            v-for="item in reviewItems"
            :key="item.tab"
            type="button"
            class="review-block"
            @click="goReview(item.tab)"
          >
            <div class="review-top">
              <span class="review-label">{{ item.label }}</span>
              <Icon :icon="item.icon" class="review-icon" :style="{ color: item.color }" />
            </div>
            <strong class="review-value">{{ item.count }}</strong>
          </button>
        </div>
      </n-card>

      <div class="chart-grid">
        <n-card class="chart-card wide">
          <template #header>
            <div class="card-head">
              <span>近 14 天访问趋势</span>
              <span class="card-meta">VISITS / DAY</span>
            </div>
          </template>
          <EChart :option="trendOption" :height="280" />
        </n-card>

        <n-card class="chart-card">
          <template #header>
            <div class="card-head">
              <span>内容分布</span>
              <span class="card-meta">PUBLISHED</span>
            </div>
          </template>
          <EChart :option="pieOption" :height="280" />
        </n-card>
      </div>

      <div class="lower-grid">
        <n-card class="chart-card">
          <template #header>
            <div class="card-head">
              <span>文章访问排行</span>
              <span class="card-meta">TOP 5</span>
            </div>
          </template>
          <EChart :option="rankingOption" :height="260" />
        </n-card>

        <n-card>
          <template #header>
            <div class="card-head">
              <span>最近评论</span>
              <a class="card-link" @click="router.push('/operations/comments')">查看全部 →</a>
            </div>
          </template>
          <div v-if="dashboard?.recentComments?.length" class="mini-list">
            <div v-for="item in dashboard.recentComments" :key="item.id" class="mini-item">
              <div class="mini-head">
                <span class="mini-name">{{ item.nickname || '匿名用户' }}</span>
                <n-tag size="tiny" :bordered="false" :type="item.status === 1 ? 'success' : item.status === 2 ? 'error' : 'warning'">
                  {{ item.status === 1 ? '已通过' : item.status === 2 ? '已拒绝' : '待审核' }}
                </n-tag>
              </div>
              <p class="mini-content">{{ item.content }}</p>
              <span class="mini-time">{{ item.articleTitle }} · {{ formatTime(item.createTime) }}</span>
            </div>
          </div>
          <n-empty v-else description="暂无评论" style="padding: 30px 0" />
        </n-card>
      </div>

      <div class="lower-grid">
        <n-card>
          <template #header>
            <div class="card-head">
              <span>最近注册用户</span>
              <a class="card-link" @click="router.push('/users')">查看全部 →</a>
            </div>
          </template>
          <div v-if="dashboard?.recentUsers?.length" class="mini-list">
            <div v-for="user in dashboard.recentUsers" :key="user.id" class="mini-item user-item">
              <span class="user-avatar">{{ (user.nickname || 'U').slice(0, 1).toUpperCase() }}</span>
              <div class="user-info">
                <span class="mini-name">{{ user.nickname }}</span>
                <span class="mini-time">{{ user.email }}</span>
              </div>
              <span class="mini-time">{{ formatTime(user.createTime) }}</span>
            </div>
          </div>
          <n-empty v-else description="暂无用户" style="padding: 30px 0" />
        </n-card>

        <n-card>
          <template #header>
            <div class="card-head">
              <span>最近系统操作</span>
              <a class="card-link" @click="router.push('/system/logs')">查看全部 →</a>
            </div>
          </template>
          <div v-if="dashboard?.recentOperations?.length" class="mini-list">
            <div v-for="log in dashboard.recentOperations" :key="log.id" class="mini-item operation-item">
              <div>
                <span class="mini-name">{{ log.username || '系统' }}</span>
                <p class="mini-content">{{ log.operation }}</p>
              </div>
              <span class="mini-time">{{ formatTime(log.createTime) }}</span>
            </div>
          </div>
          <n-empty v-else description="暂无操作记录" style="padding: 30px 0" />
        </n-card>
      </div>
    </n-spin>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { NButton, NCard, NEmpty, NSpin, NTag, useMessage } from 'naive-ui'
import { Icon } from '@iconify/vue'
import EChart from '@/components/EChart.vue'
import { getDashboard, type DashboardVO } from '@/api/statistics'
import { getReviewCounts, type ReviewCounts } from '@/api/reviewWorkbench'
import { useAdminAuthStore } from '@/stores/auth'
import { useAdminThemeStore } from '@/stores/theme'

const router = useRouter()
const message = useMessage()
const auth = useAdminAuthStore()
const theme = useAdminThemeStore()

const chartTheme = computed(() => theme.isDark
  ? {
      primary: '#c8ff2e',
      ember: '#ff5c28',
      info: '#5c9dff',
      purple: '#a78bfa',
      tooltipBg: '#17171a',
      border: '#2a2a2f',
      text: '#f2efe9',
      text2: '#c9c6c0',
      muted: '#8d8d93',
      split: 'rgba(242, 239, 233, 0.06)',
      area: 'rgba(200, 255, 46, 0.12)',
      pie: ['#c8ff2e', '#ff5c28', '#5c9dff', '#a78bfa'],
    }
  : {
      primary: '#5f7a00',
      ember: '#b8431f',
      info: '#2f6fd0',
      purple: '#7c5cd6',
      tooltipBg: '#fffdf8',
      border: '#ded8cb',
      text: '#171614',
      text2: '#4a4741',
      muted: '#767268',
      split: 'rgba(23, 22, 20, 0.08)',
      area: 'rgba(95, 122, 0, 0.12)',
      pie: ['#5f7a00', '#b8431f', '#2f6fd0', '#7c5cd6'],
    })
const loading = ref(true)
const dashboard = ref<DashboardVO | null>(null)
const reviewCounts = ref<ReviewCounts>({ article: 0, avatar: 0, comment: 0, guestbook: 0, friendlink: 0 })

const reviewItems = computed(() => [
  { tab: 'article', label: '文章', count: reviewCounts.value.article, icon: 'carbon:document-text', color: 'var(--a-primary)' },
  { tab: 'avatar', label: '头像', count: reviewCounts.value.avatar, icon: 'carbon:user-avatar', color: 'var(--a-info)' },
  { tab: 'comment', label: '评论', count: reviewCounts.value.comment, icon: 'carbon:chat', color: 'var(--a-ember)' },
  { tab: 'guestbook', label: '留言', count: reviewCounts.value.guestbook, icon: 'carbon:forum', color: 'var(--a-purple)' },
  { tab: 'friendlink', label: '友链', count: reviewCounts.value.friendlink, icon: 'carbon:link', color: 'var(--a-warning)' },
])
const reviewTotal = computed(() => reviewItems.value.reduce((sum, item) => sum + item.count, 0))

function goReview(tab: string) {
  router.push({ name: 'review-workbench', query: { tab } })
}

const today = new Intl.DateTimeFormat('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' }).format(new Date())

const statCards = computed(() => [
  {
    label: '文章总数',
    value: dashboard.value?.articleCount ?? 0,
    sub: `已发布 ${dashboard.value?.publishedArticleCount ?? 0} 篇`,
    icon: 'carbon:document-text',
    color: 'var(--a-primary)',
  },
  {
    label: '注册用户',
    value: dashboard.value?.userCount ?? 0,
    sub: '数字世界的居民',
    icon: 'carbon:user-multiple',
    color: 'var(--a-info)',
  },
  {
    label: '评论总数',
    value: dashboard.value?.commentCount ?? 0,
    sub: `待审核 ${dashboard.value?.pendingCommentCount ?? 0} 条`,
    icon: 'carbon:chat',
    color: 'var(--a-ember)',
  },
  {
    label: '今日访问',
    value: dashboard.value?.todayVisits ?? 0,
    sub: `总访问 ${dashboard.value?.totalVisits ?? 0} 次`,
    icon: 'carbon:view',
    color: 'var(--a-purple)',
  },
  {
    label: '文章阅读体验',
    value: `${(dashboard.value?.completionRate ?? 0).toFixed(0)}%`,
    sub: `平均阅读 ${formatDuration(dashboard.value?.averageReadSeconds ?? 0)} · 统计 ${dashboard.value?.readingCount ?? 0} 次`,
    icon: 'carbon:book',
    color: 'var(--a-info)',
  },
])

function formatDuration(seconds: number) {
  const total = Math.max(0, Math.round(seconds))
  if (total < 60) return `${total} 秒`
  const minutes = Math.floor(total / 60)
  const rest = total % 60
  return rest ? `${minutes} 分 ${rest} 秒` : `${minutes} 分钟`
}

const trendOption = computed(() => {
  const c = chartTheme.value
  const data = dashboard.value?.visitTrend ?? []
  return {
    backgroundColor: 'transparent',
    grid: { left: 8, right: 16, top: 20, bottom: 8, containLabel: true },
    tooltip: {
      trigger: 'axis',
      backgroundColor: c.tooltipBg,
      borderColor: c.border,
      textStyle: { color: c.text, fontSize: 12 },
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: data.map((item) => item.day.slice(5)),
      axisLine: { lineStyle: { color: c.border } },
      axisTick: { show: false },
      axisLabel: { color: c.muted, fontSize: 10 },
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: c.split } },
      axisLabel: { color: c.muted, fontSize: 10 },
    },
    series: [
      {
        name: '访问量',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 4,
        showSymbol: false,
        data: data.map((item) => item.count),
        lineStyle: { color: c.primary, width: 2 },
        itemStyle: { color: c.primary },
        areaStyle: { color: c.area },
      },
    ],
  }
})

const pieOption = computed(() => {
  const c = chartTheme.value
  const data = dashboard.value?.contentDistribution ?? []
  return {
    backgroundColor: 'transparent',
    tooltip: {
      trigger: 'item',
      backgroundColor: c.tooltipBg,
      borderColor: c.border,
      textStyle: { color: c.text, fontSize: 12 },
    },
    legend: {
      bottom: 0,
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      textStyle: { color: c.muted, fontSize: 11 },
    },
    color: c.pie,
    series: [
      {
        type: 'pie',
        radius: ['48%', '72%'],
        center: ['50%', '44%'],
        padAngle: 3,
        itemStyle: { borderRadius: 4 },
        label: { show: false },
        data,
      },
    ],
  }
})

const rankingOption = computed(() => {
  const c = chartTheme.value
  const data = dashboard.value?.articleRanking ?? []
  return {
    backgroundColor: 'transparent',
    grid: { left: 8, right: 30, top: 10, bottom: 8, containLabel: true },
    tooltip: {
      trigger: 'axis',
      backgroundColor: c.tooltipBg,
      borderColor: c.border,
      textStyle: { color: c.text, fontSize: 12 },
    },
    xAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: c.split } },
      axisLabel: { color: c.muted, fontSize: 10 },
    },
    yAxis: {
      type: 'category',
      inverse: true,
      data: data.map((item) => (item.title.length > 14 ? `${item.title.slice(0, 14)}…` : item.title)),
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: c.text2, fontSize: 11 },
    },
    series: [
      {
        type: 'bar',
        data: data.map((item) => item.viewCount),
        barWidth: 12,
        itemStyle: { color: c.primary, borderRadius: [0, 4, 4, 0] },
        label: { show: true, position: 'right', color: c.muted, fontSize: 10 },
      },
    ],
  }
})

function formatTime(value?: string) {
  if (!value) return ''
  return value.slice(5, 16)
}

async function loadReviewCounts() {
  reviewCounts.value = await getReviewCounts()
}

async function load() {
  loading.value = true
  try {
    const [dashboardData] = await Promise.all([getDashboard(), loadReviewCounts()])
    dashboard.value = dashboardData
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.head-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}
.stat-card {
  position: relative;
  overflow: hidden;
  padding: 22px;
  border: 1px solid var(--a-border);
  border-radius: 12px;
  background: var(--a-panel);
}
.stat-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.stat-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
  color: var(--a-muted);
}
.stat-icon {
  font-size: 18px;
  color: var(--a-muted-2);
}
.stat-value {
  display: block;
  margin: 16px 0 4px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 38px;
  font-weight: 650;
  letter-spacing: -0.03em;
  color: var(--a-text);
}
.stat-sub {
  font-size: 11px;
  color: var(--a-muted-2);
}
.stat-line {
  position: absolute;
  left: 0;
  bottom: 0;
  width: 100%;
  height: 2px;
  opacity: 0.7;
}
.review-card {
  margin-bottom: 16px;
}
.review-head-total {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.12em;
  color: var(--a-muted);
}
.review-head-total strong {
  margin-left: 2px;
  font-size: 14px;
  color: var(--a-primary);
}
.review-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 12px;
}
.review-block {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 14px 16px;
  border: 1px solid var(--a-border);
  border-radius: 10px;
  background: var(--a-panel-2);
  text-align: left;
  cursor: pointer;
  font-family: inherit;
  transition: border-color 0.2s, background 0.2s, transform 0.2s;
}
.review-block:hover {
  border-color: var(--a-border-3);
  background: var(--a-panel);
  transform: translateY(-1px);
}
.review-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.review-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
  color: var(--a-muted);
}
.review-icon {
  font-size: 18px;
}
.review-value {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 26px;
  font-weight: 650;
  letter-spacing: -0.03em;
  color: var(--a-text);
}
.chart-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.7fr) minmax(0, 1fr);
  gap: 16px;
  margin-bottom: 16px;
}
.lower-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.4fr) minmax(0, 1fr);
  gap: 16px;
  margin-bottom: 16px;
}
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 13px;
  font-weight: 600;
}
.card-meta {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: var(--a-muted-2);
}
.card-link {
  font-size: 11px;
  font-weight: 400;
  color: var(--a-muted);
  cursor: pointer;
  transition: color 0.2s;
}
.card-link:hover {
  color: var(--a-primary);
}
.mini-list {
  display: flex;
  flex-direction: column;
}
.mini-item {
  padding: 12px 0;
  border-top: 1px solid var(--a-border-soft);
}
.mini-item:first-child {
  border-top: 0;
  padding-top: 0;
}
.mini-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}
.mini-name {
  font-size: 12px;
  font-weight: 600;
  color: var(--a-text-2);
}
.mini-content {
  margin: 6px 0 4px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--a-muted);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.mini-time {
  font-size: 10px;
  color: var(--a-muted-3);
}
.user-item {
  display: flex;
  align-items: center;
  gap: 12px;
}
.user-avatar {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border-radius: 999px;
  background: rgb(var(--a-primary-rgb) / 0.1);
  color: var(--a-primary);
  font-size: 12px;
  font-weight: 700;
  flex: none;
}
.user-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.operation-item {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}
.operation-item .mini-content {
  margin-bottom: 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
}
@media (max-width: 1200px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .review-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .chart-grid,
  .lower-grid {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 720px) {
  .review-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
