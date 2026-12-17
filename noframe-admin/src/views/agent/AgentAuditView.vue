<template>
  <div>
    <h1 class="page-title">Agent 审计</h1>
    <p class="page-desc">查看写作 / 整理 Agent 的运行记录与每次确认落库的写操作审计。</p>

    <n-card>
      <n-tabs v-model:value="activeTab" type="line">
        <n-tab-pane name="runs" tab="运行记录">
          <div class="toolbar">
            <n-input
              v-model:value="runFilters.userId"
              placeholder="按用户 ID 筛选"
              clearable
              style="width: 170px"
              @keyup.enter="loadRuns(1)"
              @clear="loadRuns(1)"
            />
            <n-select
              v-model:value="runFilters.status"
              :options="statusOptions"
              placeholder="全部状态"
              clearable
              style="width: 160px"
              @update:value="loadRuns(1)"
            />
            <n-button type="primary" ghost @click="loadRuns(1)">查询</n-button>
          </div>

          <n-data-table
            remote
            :columns="runColumns"
            :data="runs"
            :loading="runLoading"
            :pagination="runPagination"
            :bordered="false"
            style="margin-top: 16px"
          />
        </n-tab-pane>

        <n-tab-pane name="audits" tab="写操作审计">
          <div class="toolbar">
            <n-input
              v-model:value="auditFilters.userId"
              placeholder="按用户 ID 筛选"
              clearable
              style="width: 170px"
              @keyup.enter="loadAudits(1)"
              @clear="loadAudits(1)"
            />
            <n-select
              v-model:value="auditFilters.success"
              :options="[
                { label: '成功', value: 1 },
                { label: '失败', value: 0 },
              ]"
              placeholder="全部结果"
              clearable
              style="width: 140px"
              @update:value="loadAudits(1)"
            />
            <n-button type="primary" ghost @click="loadAudits(1)">查询</n-button>
          </div>

          <n-data-table
            remote
            :columns="auditColumns"
            :data="audits"
            :loading="auditLoading"
            :pagination="auditPagination"
            :bordered="false"
            style="margin-top: 16px"
          />
        </n-tab-pane>
      </n-tabs>
    </n-card>

    <n-modal v-model:show="runVisible" preset="card" title="Agent 运行详情" style="width: 920px">
      <div v-if="activeRun" class="detail-stack">
        <n-descriptions :column="2" label-placement="left" bordered size="small">
          <n-descriptions-item label="运行 ID">{{ activeRun.id }}</n-descriptions-item>
          <n-descriptions-item label="用户 ID">{{ activeRun.userId }}</n-descriptions-item>
          <n-descriptions-item label="动作">{{ activeRun.action }}</n-descriptions-item>
          <n-descriptions-item label="状态">
            <n-tag size="small" :type="runTagType(activeRun.status)">{{ activeRun.status }}</n-tag>
          </n-descriptions-item>
          <n-descriptions-item label="目标">
            {{ activeRun.targetType || '—' }} {{ activeRun.targetIds || '' }}
          </n-descriptions-item>
          <n-descriptions-item label="模型">{{ activeRun.model || '—' }}</n-descriptions-item>
          <n-descriptions-item label="目标描述" :span="2">{{ activeRun.goal }}</n-descriptions-item>
          <n-descriptions-item label="变更说明" :span="2">{{ activeRun.summary || '—' }}</n-descriptions-item>
          <n-descriptions-item label="创建时间">{{ activeRun.createTime }}</n-descriptions-item>
          <n-descriptions-item label="确认时间">{{ activeRun.confirmTime || '—' }}</n-descriptions-item>
          <n-descriptions-item v-if="activeRun.error" label="错误" :span="2">
            <span class="error-text">{{ activeRun.error }}</span>
          </n-descriptions-item>
        </n-descriptions>

        <div v-if="activeRun.steps?.length" class="json-block">
          <p class="json-title">执行步骤</p>
          <n-data-table
            :columns="stepColumns"
            :data="activeRun.steps"
            :bordered="false"
            size="small"
            :max-height="260"
          />
        </div>

        <div v-if="activeRun.result" class="json-block">
          <p class="json-title">落库结果</p>
          <pre class="json-pre">{{ pretty(activeRun.result) }}</pre>
        </div>

        <div v-if="activeRun.preview" class="json-block">
          <p class="json-title">变更预览</p>
          <pre class="json-pre">{{ pretty(activeRun.preview) }}</pre>
        </div>
      </div>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="runVisible = false">关闭</n-button>
        </div>
      </template>
    </n-modal>

    <n-modal v-model:show="auditVisible" preset="card" title="写操作审计详情" style="width: 920px">
      <div v-if="activeAudit" class="detail-stack">
        <n-descriptions :column="2" label-placement="left" bordered size="small">
          <n-descriptions-item label="审计 ID">{{ activeAudit.id }}</n-descriptions-item>
          <n-descriptions-item label="运行 ID">{{ activeAudit.runId }}</n-descriptions-item>
          <n-descriptions-item label="用户 ID">{{ activeAudit.userId }}</n-descriptions-item>
          <n-descriptions-item label="动作">{{ activeAudit.action }}</n-descriptions-item>
          <n-descriptions-item label="目标">
            {{ activeAudit.targetType || '—' }} {{ activeAudit.targetId || '' }}
          </n-descriptions-item>
          <n-descriptions-item label="结果">
            <n-tag size="small" :type="activeAudit.success ? 'success' : 'error'">
              {{ activeAudit.success ? '成功' : '失败' }}
            </n-tag>
          </n-descriptions-item>
          <n-descriptions-item label="IP">{{ activeAudit.clientIp || '—' }}</n-descriptions-item>
          <n-descriptions-item label="时间">{{ activeAudit.createTime }}</n-descriptions-item>
          <n-descriptions-item v-if="activeAudit.error" label="错误" :span="2">
            <span class="error-text">{{ activeAudit.error }}</span>
          </n-descriptions-item>
        </n-descriptions>

        <div class="json-block">
          <p class="json-title">变更前</p>
          <pre class="json-pre">{{ prettyJson(activeAudit.beforeJson) }}</pre>
        </div>
        <div class="json-block">
          <p class="json-title">变更后</p>
          <pre class="json-pre">{{ prettyJson(activeAudit.afterJson) }}</pre>
        </div>
      </div>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="auditVisible = false">关闭</n-button>
        </div>
      </template>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NDescriptions,
  NDescriptionsItem,
  NInput,
  NModal,
  NSelect,
  NTabPane,
  NTabs,
  NTag,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import {
  getAdminAgentRun,
  getAgentAudit,
  pageAdminAgentRuns,
  pageAgentAudits,
  type AdminAgentRunVO,
  type AgentAuditDetailVO,
  type AgentAuditVO,
} from '@/api/agent'

const message = useMessage()
const activeTab = ref('runs')

const statusOptions = [
  { label: '执行中', value: 'RUNNING' },
  { label: '落库中', value: 'APPLYING' },
  { label: '待确认', value: 'PREVIEW' },
  { label: '已落库', value: 'CONFIRMED' },
  { label: '已取消', value: 'CANCELLED' },
  { label: '失败', value: 'FAILED' },
]

// ------------------------------------------------------------------
// 运行记录
// ------------------------------------------------------------------

const runLoading = ref(false)
const runs = ref<AdminAgentRunVO[]>([])
const runFilters = reactive<{ userId: string; status: string | null }>({ userId: '', status: null })
const runVisible = ref(false)
const activeRun = ref<AdminAgentRunVO | null>(null)

const runPagination = reactive<PaginationProps>({
  page: 1,
  pageSize: 10,
  itemCount: 0,
  showSizePicker: true,
  pageSizes: [10, 20, 50],
  onChange: (page: number) => {
    runPagination.page = page
    loadRuns()
  },
  onUpdatePageSize: (pageSize: number) => {
    runPagination.pageSize = pageSize
    runPagination.page = 1
    loadRuns()
  },
})

async function loadRuns(page?: number) {
  if (page) runPagination.page = page
  runLoading.value = true
  try {
    const data = await pageAdminAgentRuns({
      page: runPagination.page,
      pageSize: runPagination.pageSize,
      userId: runFilters.userId ? Number(runFilters.userId) : undefined,
      status: runFilters.status || undefined,
    })
    runs.value = data.records
    runPagination.itemCount = data.total
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    runLoading.value = false
  }
}

async function openRun(row: AdminAgentRunVO) {
  try {
    activeRun.value = await getAdminAgentRun(row.id)
    runVisible.value = true
  } catch (e) {
    message.error((e as Error).message)
  }
}

const runColumns: DataTableColumns<AdminAgentRunVO> = [
  { title: 'ID', key: 'id', width: 64 },
  { title: '用户', key: 'userId', width: 76 },
  { title: '动作', key: 'action', width: 150 },
  {
    title: '状态',
    key: 'status',
    width: 100,
    render: (row) => h(NTag, {
      size: 'small',
      bordered: false,
      type: runTagType(row.status),
    }, { default: () => row.status }),
  },
  { title: '目标描述', key: 'goal', ellipsis: { tooltip: true } },
  { title: '变更说明', key: 'summary', ellipsis: { tooltip: true } },
  { title: '模型', key: 'model', width: 130, ellipsis: { tooltip: true } },
  { title: '创建时间', key: 'createTime', width: 170 },
  {
    title: '操作',
    key: 'actions',
    width: 80,
    render: (row) => h(NButton, {
      size: 'tiny',
      quaternary: true,
      type: 'primary',
      onClick: () => openRun(row),
    }, { default: () => '详情' }),
  },
]

const stepColumns: DataTableColumns<NonNullable<AdminAgentRunVO['steps']>[number]> = [
  { title: '#', key: 'seq', width: 48 },
  { title: '类型', key: 'stepType', width: 90 },
  { title: '工具', key: 'toolName', width: 150 },
  {
    title: '状态',
    key: 'status',
    width: 80,
    render: (row) => h(NTag, {
      size: 'tiny',
      bordered: false,
      type: row.status === 'OK' ? 'success' : 'error',
    }, { default: () => row.status }),
  },
  { title: '说明', key: 'message', ellipsis: { tooltip: true } },
]

function runTagType(status: string) {
  if (status === 'CONFIRMED') return 'success'
  if (status === 'PREVIEW') return 'warning'
  if (status === 'FAILED') return 'error'
  if (status === 'RUNNING' || status === 'APPLYING') return 'info'
  return 'default'
}

// ------------------------------------------------------------------
// 写操作审计
// ------------------------------------------------------------------

const auditLoading = ref(false)
const audits = ref<AgentAuditVO[]>([])
const auditFilters = reactive<{ userId: string; success: number | null }>({ userId: '', success: null })
const auditVisible = ref(false)
const activeAudit = ref<AgentAuditDetailVO | null>(null)

const auditPagination = reactive<PaginationProps>({
  page: 1,
  pageSize: 10,
  itemCount: 0,
  showSizePicker: true,
  pageSizes: [10, 20, 50],
  onChange: (page: number) => {
    auditPagination.page = page
    loadAudits()
  },
  onUpdatePageSize: (pageSize: number) => {
    auditPagination.pageSize = pageSize
    auditPagination.page = 1
    loadAudits()
  },
})

async function loadAudits(page?: number) {
  if (page) auditPagination.page = page
  auditLoading.value = true
  try {
    const data = await pageAgentAudits({
      page: auditPagination.page,
      pageSize: auditPagination.pageSize,
      userId: auditFilters.userId ? Number(auditFilters.userId) : undefined,
      success: auditFilters.success,
    })
    audits.value = data.records
    auditPagination.itemCount = data.total
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    auditLoading.value = false
  }
}

async function openAudit(row: AgentAuditVO) {
  try {
    activeAudit.value = await getAgentAudit(row.id)
    auditVisible.value = true
  } catch (e) {
    message.error((e as Error).message)
  }
}

const auditColumns: DataTableColumns<AgentAuditVO> = [
  { title: 'ID', key: 'id', width: 64 },
  { title: '运行', key: 'runId', width: 80 },
  { title: '用户', key: 'userId', width: 76 },
  { title: '动作', key: 'action', width: 170 },
  { title: '目标', key: 'targetType', width: 100, render: (row) => `${row.targetType || '—'} ${row.targetId || ''}` },
  {
    title: '结果',
    key: 'success',
    width: 80,
    render: (row) => h(NTag, {
      size: 'small',
      bordered: false,
      type: row.success ? 'success' : 'error',
    }, { default: () => (row.success ? '成功' : '失败') }),
  },
  { title: '错误', key: 'error', ellipsis: { tooltip: true } },
  { title: 'IP', key: 'clientIp', width: 130 },
  { title: '时间', key: 'createTime', width: 170 },
  {
    title: '操作',
    key: 'actions',
    width: 80,
    render: (row) => h(NButton, {
      size: 'tiny',
      quaternary: true,
      type: 'primary',
      onClick: () => openAudit(row),
    }, { default: () => '详情' }),
  },
]

// ------------------------------------------------------------------
// 格式化
// ------------------------------------------------------------------

function pretty(value: unknown) {
  try {
    return JSON.stringify(value, null, 2)
  } catch {
    return String(value)
  }
}

function prettyJson(raw?: string | null) {
  if (!raw) return '—'
  try {
    return JSON.stringify(JSON.parse(raw), null, 2)
  } catch {
    return raw
  }
}

onMounted(() => {
  void loadRuns(1)
  void loadAudits(1)
})
</script>

<style scoped>
.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.detail-stack {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.json-block {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.json-title {
  margin: 0;
  font-weight: 600;
}
.json-pre {
  margin: 0;
  padding: 12px;
  max-height: 320px;
  overflow: auto;
  font-size: 12px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
  background: rgba(128, 128, 128, 0.08);
  border-radius: 6px;
}
.error-text {
  color: #d03050;
}
.modal-footer {
  display: flex;
  justify-content: flex-end;
}
</style>
