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
          <n-empty description="操作日志将在后续阶段接入" style="padding: 60px 0" />
        </n-tab-pane>
      </n-tabs>
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NEmpty,
  NInput,
  NSelect,
  NTabPane,
  NTabs,
  NTag,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import { pageLoginLogs, type LoginLogVO } from '@/api/auth'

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

const loginColumns: DataTableColumns<LoginLogVO> = [
  { title: 'ID', key: 'id', width: 70 },
  { title: '邮箱', key: 'email', width: 200 },
  { title: 'IP', key: 'ip', width: 140 },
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

onMounted(() => loadLoginLogs())
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}
</style>
