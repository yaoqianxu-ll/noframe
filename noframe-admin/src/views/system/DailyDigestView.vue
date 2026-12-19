<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">站长日报</h1>
        <p class="page-desc">
          每天一份站点日报：访问量、热门文章、待审内容与近 24 小时异常；生成后向管理员发送站内通知，并在邮件服务可用时发送 HTML 邮件。
        </p>
      </div>
      <div class="head-actions">
        <n-date-picker
          v-model:formatted-value="generateDate"
          type="date"
          value-format="yyyy-MM-dd"
          clearable
          placeholder="日报日期（默认今天）"
          style="width: 200px"
        />
        <n-button type="primary" :loading="generating" @click="handleGenerate">立即生成</n-button>
      </div>
    </div>

    <n-card class="settings-card">
      <template #header>
        <div class="card-head">
          <span>定时生成</span>
          <span class="card-meta">DAILY SCHEDULE</span>
        </div>
      </template>
      <div class="settings-row">
        <div class="setting-item">
          <span class="setting-label">启用每日自动生成</span>
          <n-switch v-model:value="settings.enabled" />
        </div>
        <div class="setting-item">
          <span class="setting-label">生成时间</span>
          <n-time-picker
            v-model:formatted-value="settings.time"
            format="HH:mm"
            value-format="HH:mm"
            :clearable="false"
            style="width: 130px"
          />
        </div>
        <n-button type="primary" ghost :loading="savingSettings" @click="saveSettings">保存设置</n-button>
        <span class="setting-hint">服务端每分钟检查一次；同一日期已存在日报时不会重复触发。</span>
      </div>
    </n-card>

    <n-card style="margin-top: 16px">
      <div class="toolbar">
        <n-button quaternary :loading="loading" @click="load()">刷新</n-button>
        <span class="total">共 {{ pagination.itemCount }} 份日报</span>
      </div>
      <n-data-table
        remote
        :columns="columns"
        :data="rows"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        :row-key="(row: DailyDigestVO) => row.id"
        style="margin-top: 16px"
      />
    </n-card>

    <n-drawer v-model:show="previewOpen" :width="780" placement="right">
      <n-drawer-content :title="previewTitle" closable>
        <n-spin :show="loadingPreview">
          <iframe v-if="previewHtml" class="preview-frame" :srcdoc="previewHtml" sandbox="" />
          <n-empty v-else description="暂无日报正文" style="padding: 40px 0" />
        </n-spin>
      </n-drawer-content>
    </n-drawer>
  </div>
</template>

<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NDatePicker,
  NDrawer,
  NDrawerContent,
  NEmpty,
  NSpace,
  NSpin,
  NSwitch,
  NTag,
  NTimePicker,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import {
  generateDigest,
  getDigest,
  getDigestSettings,
  pageDigests,
  updateDigestSettings,
  type DailyDigestVO,
} from '@/api/digest'

const message = useMessage()

const loading = ref(false)
const generating = ref(false)
const savingSettings = ref(false)
const loadingPreview = ref(false)
const rows = ref<DailyDigestVO[]>([])
const generateDate = ref<string | null>(todayString())
const settings = reactive<{ enabled: boolean; time: string | null }>({
  enabled: true,
  time: '09:00',
})

const previewOpen = ref(false)
const previewHtml = ref('')
const previewTitle = ref('日报预览')

const pagination = reactive<PaginationProps>({
  page: 1,
  pageSize: 10,
  itemCount: 0,
  showSizePicker: true,
  pageSizes: [10, 20, 50],
  onChange: (page: number) => {
    pagination.page = page
    load()
  },
  onUpdatePageSize: (pageSize: number) => {
    pagination.pageSize = pageSize
    pagination.page = 1
    load()
  },
})

function todayString() {
  const now = new Date()
  const month = `${now.getMonth() + 1}`.padStart(2, '0')
  const day = `${now.getDate()}`.padStart(2, '0')
  return `${now.getFullYear()}-${month}-${day}`
}

function pendingTotal(row: DailyDigestVO) {
  return (
    (row.pendingArticles || 0) +
    (row.pendingComments || 0) +
    (row.pendingGuestbook || 0) +
    (row.pendingQuestions || 0) +
    (row.pendingWebmentions || 0)
  )
}

const columns: DataTableColumns<DailyDigestVO> = [
  {
    title: '日期',
    key: 'digestDate',
    width: 120,
    render: (row) => h('span', { class: 'date-cell' }, row.digestDate),
  },
  { title: '访问量', key: 'visitCount', width: 96 },
  { title: '独立访客', key: 'uniqueVisitorCount', width: 100 },
  {
    title: '待审',
    key: 'pending',
    width: 88,
    render: (row) => {
      const total = pendingTotal(row)
      return total > 0
        ? h(NTag, { size: 'small', bordered: false, type: 'warning' }, { default: () => `${total} 条` })
        : h('span', { class: 'muted' }, '0')
    },
  },
  {
    title: '异常',
    key: 'errorCount',
    width: 88,
    render: (row) =>
      (row.errorCount || 0) > 0
        ? h(NTag, { size: 'small', bordered: false, type: 'error' }, { default: () => `${row.errorCount}` })
        : h('span', { class: 'muted' }, '0'),
  },
  {
    title: '邮件',
    key: 'sentEmail',
    width: 96,
    render: (row) =>
      row.sentEmail === 1
        ? h(NTag, { size: 'small', bordered: false, type: 'success' }, { default: () => '已发送' })
        : h(NTag, { size: 'small', bordered: false }, { default: () => '未发送' }),
  },
  {
    title: '摘要',
    key: 'summary',
    minWidth: 260,
    render: (row) => h('div', { class: 'summary-cell' }, row.summary || '—'),
  },
  {
    title: '操作',
    key: 'actions',
    width: 96,
    render: (row) =>
      h(
        NSpace,
        { size: 4 },
        {
          default: () => [
            h(
              NButton,
              { size: 'tiny', quaternary: true, type: 'info', onClick: () => openPreview(row.id) },
              { default: () => '预览' },
            ),
          ],
        },
      ),
  },
]

async function load() {
  loading.value = true
  try {
    const data = await pageDigests({ page: pagination.page, pageSize: pagination.pageSize })
    rows.value = data.records
    pagination.itemCount = data.total
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

async function loadSettings() {
  try {
    const data = await getDigestSettings()
    settings.enabled = Boolean(data.enabled)
    settings.time = data.time || '09:00'
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function saveSettings() {
  if (!settings.time) {
    message.error('请选择每日生成时间')
    return
  }
  savingSettings.value = true
  try {
    const data = await updateDigestSettings({ enabled: settings.enabled, time: settings.time })
    settings.enabled = Boolean(data.enabled)
    settings.time = data.time
    message.success('日报调度设置已保存')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    savingSettings.value = false
  }
}

async function handleGenerate() {
  generating.value = true
  try {
    const detail = await generateDigest(generateDate.value || undefined)
    message.success(`${detail.digestDate} 的站长日报已生成`)
    pagination.page = 1
    await load()
    showPreview(detail.contentHtml, `站长日报 · ${detail.digestDate}`)
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    generating.value = false
  }
}

async function openPreview(id: number) {
  loadingPreview.value = true
  previewOpen.value = true
  previewHtml.value = ''
  try {
    const detail = await getDigest(id)
    showPreview(detail.contentHtml, `站长日报 · ${detail.digestDate}`)
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loadingPreview.value = false
  }
}

function showPreview(html: string, title: string) {
  previewHtml.value = html || ''
  previewTitle.value = title
  previewOpen.value = true
}

onMounted(async () => {
  await Promise.all([load(), loadSettings()])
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
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.card-meta {
  font-size: 11px;
  letter-spacing: 0.16em;
  color: var(--a-muted-2);
}
.settings-row {
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}
.setting-item {
  display: flex;
  align-items: center;
  gap: 10px;
}
.setting-label {
  font-size: 13px;
  color: var(--a-text-2);
}
.setting-hint {
  font-size: 12px;
  color: var(--a-muted);
}
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
}
.total {
  margin-left: auto;
  font-size: 12px;
  color: var(--a-muted);
}
.date-cell {
  font-variant-numeric: tabular-nums;
  font-size: 13px;
  color: var(--a-text);
}
.summary-cell {
  font-size: 12px;
  line-height: 1.7;
  color: var(--a-text-2);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.muted {
  font-size: 12px;
  color: var(--a-muted-3);
}
.preview-frame {
  width: 100%;
  height: calc(100vh - 180px);
  min-height: 460px;
  border: 1px solid var(--a-border);
  border-radius: 4px;
  background: #f2ede3;
}
</style>
