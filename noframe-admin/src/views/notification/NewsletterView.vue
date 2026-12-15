<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">Newsletter 订阅</h1>
        <p class="page-desc">管理周报订阅者、查看发送记录，并支持测试或立即发送本期周报。</p>
      </div>
      <div class="head-actions">
        <n-input v-model:value="testEmail" placeholder="测试接收邮箱" style="width: 220px" />
        <n-button :loading="testing" @click="sendTest">发送测试周报</n-button>
        <n-button type="primary" :loading="sending" @click="sendNow">立即发送本期</n-button>
      </div>
    </div>

    <div class="stat-grid">
      <n-card size="small">
        <span class="stat-label">订阅中</span>
        <strong class="stat-value">{{ stats?.subscriberCount ?? 0 }}</strong>
      </n-card>
      <n-card size="small">
        <span class="stat-label">已退订</span>
        <strong class="stat-value">{{ stats?.unsubscribedCount ?? 0 }}</strong>
      </n-card>
      <n-card size="small">
        <span class="stat-label">发送计划</span>
        <strong class="stat-value small">
          {{ scheduleLabel }}
        </strong>
      </n-card>
      <n-card size="small">
        <span class="stat-label">最近发送</span>
        <strong class="stat-value small">
          {{ stats?.lastLog ? `${stats.lastLog.status} · ${stats.lastLog.successCount}/${stats.lastLog.recipientCount}` : '暂无' }}
        </strong>
      </n-card>
    </div>

    <n-card style="margin-top: 16px">
      <n-tabs v-model:value="tab" type="line">
        <n-tab-pane name="subscribers" tab="订阅者">
          <div class="toolbar">
            <n-input v-model:value="keyword" placeholder="搜索邮箱" clearable style="width: 240px" @keyup.enter="loadSubscribers(1)" @clear="loadSubscribers(1)" />
            <n-select v-model:value="statusFilter" :options="statusOptions" placeholder="全部状态" clearable style="width: 140px" @update:value="loadSubscribers(1)" />
            <n-button type="primary" ghost @click="loadSubscribers(1)">查询</n-button>
          </div>
          <n-data-table
            remote
            :columns="subscriberColumns"
            :data="subscribers"
            :loading="loadingSubscribers"
            :pagination="subscriberPagination"
            :bordered="false"
            :row-key="(row: NewsletterSubscriberVO) => row.id"
            style="margin-top: 16px"
          />
        </n-tab-pane>
        <n-tab-pane name="logs" tab="发送记录">
          <n-data-table
            remote
            :columns="logColumns"
            :data="logs"
            :loading="loadingLogs"
            :pagination="logPagination"
            :bordered="false"
            :row-key="(row: NewsletterSendLogVO) => row.id"
          />
        </n-tab-pane>
      </n-tabs>
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { computed, h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NInput,
  NPopconfirm,
  NSelect,
  NTabPane,
  NTabs,
  NTag,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import {
  deleteNewsletterSubscriber,
  getNewsletterStats,
  pageNewsletterLogs,
  pageNewsletterSubscribers,
  sendNewsletterNow,
  sendNewsletterTest,
  type NewsletterSendLogVO,
  type NewsletterStatsVO,
  type NewsletterSubscriberVO,
} from '@/api/newsletter'

const message = useMessage()
const tab = ref<'subscribers' | 'logs'>('subscribers')
const stats = ref<NewsletterStatsVO | null>(null)
const testEmail = ref('')
const testing = ref(false)
const sending = ref(false)
const keyword = ref('')
const statusFilter = ref<number | null>(null)
const subscribers = ref<NewsletterSubscriberVO[]>([])
const logs = ref<NewsletterSendLogVO[]>([])
const loadingSubscribers = ref(false)
const loadingLogs = ref(false)

const statusOptions = [
  { label: '订阅中', value: 1 },
  { label: '已退订', value: 0 },
]

const weekdayLabels = ['', '周一', '周二', '周三', '周四', '周五', '周六', '周日']
const scheduleLabel = computed(() => {
  const s = stats.value?.settings
  if (!s) return '—'
  if (!s.enabled) return '未启用'
  return `每${weekdayLabels[s.weekday]} ${String(s.hour).padStart(2, '0')}:${String(s.minute).padStart(2, '0')}`
})

const subscriberPagination = reactive<PaginationProps>({
  page: 1,
  pageSize: 10,
  itemCount: 0,
  showSizePicker: true,
  pageSizes: [10, 20, 50],
  onChange: (page: number) => { subscriberPagination.page = page; void loadSubscribers() },
  onUpdatePageSize: (size: number) => { subscriberPagination.pageSize = size; subscriberPagination.page = 1; void loadSubscribers() },
})

const logPagination = reactive<PaginationProps>({
  page: 1,
  pageSize: 10,
  itemCount: 0,
  showSizePicker: true,
  pageSizes: [10, 20, 50],
  onChange: (page: number) => { logPagination.page = page; void loadLogs() },
  onUpdatePageSize: (size: number) => { logPagination.pageSize = size; logPagination.page = 1; void loadLogs() },
})

function formatTime(value?: string | null) {
  return value ? value.replace('T', ' ').slice(0, 19) : '—'
}

function statusTag(status: string) {
  const map: Record<string, { label: string; type: 'default' | 'info' | 'success' | 'warning' | 'error' }> = {
    PENDING: { label: '排队中', type: 'info' },
    RUNNING: { label: '发送中', type: 'info' },
    SUCCESS: { label: '成功', type: 'success' },
    PARTIAL: { label: '部分成功', type: 'warning' },
    FAILED: { label: '失败', type: 'error' },
    SKIPPED: { label: '已跳过', type: 'default' },
  }
  const item = map[status] || { label: status, type: 'default' as const }
  return h(NTag, { size: 'small', bordered: false, type: item.type }, { default: () => item.label })
}

const subscriberColumns: DataTableColumns<NewsletterSubscriberVO> = [
  { title: '邮箱', key: 'email', minWidth: 220 },
  {
    title: '状态',
    key: 'status',
    width: 100,
    render: (row) => h(NTag, { size: 'small', bordered: false, type: row.status === 1 ? 'success' : 'default' },
      { default: () => (row.status === 1 ? '订阅中' : '已退订') }),
  },
  { title: '订阅时间', key: 'subscribeTime', width: 180, render: (row) => formatTime(row.subscribeTime) },
  { title: '退订时间', key: 'unsubscribeTime', width: 180, render: (row) => formatTime(row.unsubscribeTime) },
  {
    title: '操作',
    key: 'actions',
    width: 90,
    render: (row) => h(NPopconfirm, { onPositiveClick: () => removeSubscriber(row) }, {
      trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'error' }, { default: () => '删除' }),
      default: () => `确定删除订阅者 ${row.email}？`,
    }),
  },
]

const logColumns: DataTableColumns<NewsletterSendLogVO> = [
  { title: '时间', key: 'createTime', width: 180, render: (row) => formatTime(row.createTime) },
  { title: '触发', key: 'triggerType', width: 90, render: (row) => (row.triggerType === 'MANUAL' ? '手动' : '计划') },
  { title: '主题', key: 'subject', minWidth: 180 },
  { title: '文章数', key: 'articleCount', width: 80 },
  { title: '收件人', key: 'recipientCount', width: 90, render: (row) => `${row.successCount}/${row.recipientCount}${row.failCount ? `（失败 ${row.failCount}）` : ''}` },
  { title: '状态', key: 'status', width: 100, render: (row) => statusTag(row.status) },
  { title: '说明', key: 'message', minWidth: 220 },
]

async function loadStats() {
  try {
    stats.value = await getNewsletterStats()
  } catch {
    // 忽略概览加载失败
  }
}

async function loadSubscribers(page?: number) {
  if (page) subscriberPagination.page = page
  loadingSubscribers.value = true
  try {
    const data = await pageNewsletterSubscribers({
      page: subscriberPagination.page,
      pageSize: subscriberPagination.pageSize,
      keyword: keyword.value.trim() || undefined,
      status: statusFilter.value,
    })
    subscribers.value = data.records
    subscriberPagination.itemCount = data.total
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loadingSubscribers.value = false
  }
}

async function loadLogs(page?: number) {
  if (page) logPagination.page = page
  loadingLogs.value = true
  try {
    const data = await pageNewsletterLogs({
      page: logPagination.page,
      pageSize: logPagination.pageSize,
    })
    logs.value = data.records
    logPagination.itemCount = data.total
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loadingLogs.value = false
  }
}

async function removeSubscriber(row: NewsletterSubscriberVO) {
  try {
    await deleteNewsletterSubscriber(row.id)
    message.success('订阅者已删除')
    await Promise.all([loadSubscribers(), loadStats()])
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function sendTest() {
  if (!testEmail.value.trim()) {
    message.error('请输入测试接收邮箱')
    return
  }
  testing.value = true
  try {
    await sendNewsletterTest(testEmail.value.trim())
    message.success('测试周报已发送，请检查收件箱')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    testing.value = false
  }
}

async function sendNow() {
  sending.value = true
  try {
    const result = await sendNewsletterNow()
    message.success(result?.status === 'SKIPPED' ? `已跳过：${result.message}` : '本期周报已提交异步发送')
    await Promise.all([loadLogs(1), loadStats()])
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    sending.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadStats(), loadSubscribers(1), loadLogs(1)])
})
</script>

<style scoped>
.head-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}
.head-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}
.stat-label {
  font-size: 12px;
  color: var(--a-muted);
}
.stat-value {
  display: block;
  margin-top: 8px;
  font-size: 26px;
  font-weight: 700;
}
.stat-value.small {
  font-size: 15px;
  line-height: 1.6;
}
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
@media (max-width: 1100px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
