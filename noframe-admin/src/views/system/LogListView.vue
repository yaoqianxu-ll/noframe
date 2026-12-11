<template>
  <div>
    <h1 class="page-title">系统日志</h1>
    <p class="page-desc">查看登录日志与系统操作记录。</p>

    <n-card>
      <n-tabs v-model:value="activeTab" type="line">
        <n-tab-pane name="login" tab="登录日志">
          <div class="toolbar">
            <n-input
              v-model:value="loginFilters.email"
              placeholder="按邮箱筛选"
              clearable
              style="width: 220px"
              @keyup.enter="loadLoginLogs(1)"
              @clear="loadLoginLogs(1)"
            />
            <n-select
              v-model:value="loginFilters.success"
              :options="[
                { label: '成功', value: 1 },
                { label: '失败', value: 0 },
              ]"
              placeholder="全部结果"
              clearable
              style="width: 140px"
              @update:value="loadLoginLogs(1)"
            />
            <n-button type="primary" ghost @click="loadLoginLogs(1)">查询</n-button>
          </div>

          <n-data-table
            remote
            :columns="loginColumns"
            :data="loginLogs"
            :loading="loginLoading"
            :pagination="loginPagination"
            :bordered="false"
            style="margin-top: 16px"
          />
        </n-tab-pane>
        <n-tab-pane name="operation" tab="操作日志">
          <div class="toolbar">
            <n-input
              v-model:value="operationFilters.keyword"
              placeholder="操作 / 路径关键词"
              clearable
              style="width: 220px"
              @keyup.enter="loadOperationLogs(1)"
              @clear="loadOperationLogs(1)"
            />
            <n-input
              v-model:value="operationFilters.username"
              placeholder="按操作人筛选"
              clearable
              style="width: 180px"
              @keyup.enter="loadOperationLogs(1)"
              @clear="loadOperationLogs(1)"
            />
            <n-button type="primary" ghost @click="loadOperationLogs(1)">查询</n-button>
          </div>

          <n-data-table
            remote
            :columns="operationColumns"
            :data="operationLogs"
            :loading="operationLoading"
            :pagination="operationPagination"
            :bordered="false"
            style="margin-top: 16px"
          />
        </n-tab-pane>
      </n-tabs>
    </n-card>

    <n-modal v-model:show="detailVisible" preset="card" title="操作日志详情" style="width: 720px">
      <n-descriptions v-if="detailLog" :column="2" label-placement="left" bordered size="small">
        <n-descriptions-item label="操作人">{{ detailLog.username || '—' }}</n-descriptions-item>
        <n-descriptions-item label="时间">{{ detailLog.createTime }}</n-descriptions-item>
        <n-descriptions-item label="方法">{{ detailLog.method }}</n-descriptions-item>
        <n-descriptions-item label="IP">{{ detailLog.ip }}</n-descriptions-item>
        <n-descriptions-item label="操作" :span="2">{{ detailLog.operation }}</n-descriptions-item>
        <n-descriptions-item label="路径" :span="2">
          <code>{{ detailLog.path }}</code>
        </n-descriptions-item>
      </n-descriptions>
      <div class="params-block">
        <p class="params-title">请求参数</p>
        <pre class="params-pre">{{ prettyParams }}</pre>
      </div>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="detailVisible = false">关闭</n-button>
        </div>
      </template>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, h, onMounted, reactive, ref } from 'vue'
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
import { pageLoginLogs, type LoginLogVO } from '@/api/auth'
import { pageOperationLogs, type OperationLogVO } from '@/api/statistics'

const message = useMessage()
const activeTab = ref('login')
const loginLoading = ref(false)
const loginLogs = ref<LoginLogVO[]>([])
const loginFilters = reactive<{ email: string; success: number | null }>({ email: '', success: null })

const loginPagination = reactive<PaginationProps>({
  page: 1,
  pageSize: 10,
  itemCount: 0,
  showSizePicker: true,
  pageSizes: [10, 20, 50],
  onChange: (page: number) => {
    loginPagination.page = page
    loadLoginLogs()
  },
  onUpdatePageSize: (pageSize: number) => {
    loginPagination.pageSize = pageSize
    loginPagination.page = 1
    loadLoginLogs()
  },
})

async function loadLoginLogs(page?: number) {
  if (page) loginPagination.page = page
  loginLoading.value = true
  try {
    const data = await pageLoginLogs({
      page: loginPagination.page,
      pageSize: loginPagination.pageSize,
      email: loginFilters.email || undefined,
      success: loginFilters.success,
    })
    loginLogs.value = data.records
    loginPagination.itemCount = data.total
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loginLoading.value = false
  }
}

const operationLoading = ref(false)
const operationLogs = ref<OperationLogVO[]>([])
const operationFilters = reactive<{ keyword: string; username: string }>({ keyword: '', username: '' })

const operationPagination = reactive<PaginationProps>({
  page: 1,
  pageSize: 10,
  itemCount: 0,
  showSizePicker: true,
  pageSizes: [10, 20, 50],
  onChange: (page: number) => {
    operationPagination.page = page
    loadOperationLogs()
  },
  onUpdatePageSize: (pageSize: number) => {
    operationPagination.pageSize = pageSize
    operationPagination.page = 1
    loadOperationLogs()
  },
})

async function loadOperationLogs(page?: number) {
  if (page) operationPagination.page = page
  operationLoading.value = true
  try {
    const data = await pageOperationLogs({
      page: operationPagination.page,
      pageSize: operationPagination.pageSize,
      keyword: operationFilters.keyword || undefined,
      username: operationFilters.username || undefined,
    })
    operationLogs.value = data.records
    operationPagination.itemCount = data.total
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    operationLoading.value = false
  }
}

const operationColumns: DataTableColumns<OperationLogVO> = [
  { title: 'ID', key: 'id', width: 70 },
  { title: '操作人', key: 'username', width: 130, render: (row) => row.username || '—' },
  { title: '操作', key: 'operation', width: 240, ellipsis: { tooltip: true } },
  {
    title: '方法',
    key: 'method',
    width: 90,
    render: (row) =>
      h(NTag, {
        size: 'small',
        bordered: false,
        type: row.method === 'DELETE' ? 'error' : row.method === 'POST' ? 'success' : 'warning',
      }, { default: () => row.method }),
  },
  { title: '路径', key: 'path', ellipsis: { tooltip: true } },
  { title: 'IP', key: 'ip', width: 130 },
  { title: '时间', key: 'createTime', width: 170 },
  {
    title: '参数',
    key: 'params',
    width: 90,
    render: (row) =>
      row.params
        ? h(NButton, { size: 'tiny', quaternary: true, onClick: () => openDetail(row) }, { default: () => '查看' })
        : '—',
  },
]

const detailVisible = ref(false)
const detailLog = ref<OperationLogVO | null>(null)

const prettyParams = computed(() => {
  const params = detailLog.value?.params
  if (!params) return '无参数'
  try {
    return JSON.stringify(JSON.parse(params), null, 2)
  } catch {
    return params
  }
})

function openDetail(row: OperationLogVO) {
  detailLog.value = row
  detailVisible.value = true
}

const loginColumns: DataTableColumns<LoginLogVO> = [
  { title: 'ID', key: 'id', width: 70 },
  { title: '邮箱', key: 'email', width: 200 },
  { title: 'IP', key: 'ip', width: 140 },
  {
    title: '设备',
    key: 'deviceType',
    width: 260,
    ellipsis: { tooltip: true },
    render: (row) => {
      const device = [row.deviceType, row.osName && `${row.osName} ${row.osVersion || ''}`.trim()]
        .filter(Boolean)
        .join(' · ')
      return [device, row.browserName].filter(Boolean).join(' · ') || '—'
    },
  },
  { title: '方式', key: 'loginType', width: 110 },
  {
    title: '结果',
    key: 'success',
    width: 90,
    render: (row) =>
      h(NTag, { size: 'small', bordered: false, type: row.success ? 'success' : 'error' },
        { default: () => (row.success ? '成功' : '失败') }),
  },
  { title: '说明', key: 'message', ellipsis: { tooltip: true } },
  { title: '时间', key: 'createTime', width: 170 },
]

onMounted(() => {
  loadLoginLogs()
  loadOperationLogs()
})
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}
.params-block {
  margin-top: 16px;
}
.params-title {
  margin: 0 0 8px;
  font-size: 12px;
  color: var(--a-muted);
}
.params-pre {
  margin: 0;
  max-height: 320px;
  overflow: auto;
  padding: 12px 14px;
  border: 1px solid var(--a-border-soft);
  border-radius: 8px;
  background: var(--a-panel-2);
  font-size: 12px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-all;
}
.modal-footer {
  display: flex;
  justify-content: flex-end;
}
</style>
