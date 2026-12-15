<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">数据备份</h1>
        <p class="page-desc">管理数据库快照、下载备份文件，并把业务数据导出为 CSV / JSON。</p>
      </div>
      <div class="head-actions">
        <n-button quaternary :loading="loading" @click="load">刷新</n-button>
        <n-button type="primary" :loading="creating" :disabled="!overview?.toolAvailable" @click="handleCreate">
          立即备份
        </n-button>
      </div>
    </div>

    <n-alert v-if="overview && !overview.toolAvailable" type="warning" :bordered="false" class="notice">
      服务端未检测到可用的 <code>mysqldump</code> / <code>mysql</code> 命令。生产镜像已内置 mysql-client；
      本地开发可在 <code>noframe-server/.env</code> 中设置 <code>BACKUP_DOCKER_CONTAINER=noframe-mysql</code>。
    </n-alert>

    <n-spin :show="loading">
      <div class="stat-grid">
        <div class="stat-card">
          <div class="stat-top">
            <span class="stat-label">备份数量</span>
            <Icon icon="carbon:data-base" class="stat-icon" />
          </div>
          <strong class="stat-value">{{ overview?.items.length ?? 0 }}</strong>
          <span class="stat-sub">数据库快照</span>
          <span class="stat-line" style="background: #6ee7b7" />
        </div>
        <div class="stat-card">
          <div class="stat-top">
            <span class="stat-label">占用空间</span>
            <Icon icon="carbon:save" class="stat-icon" />
          </div>
          <strong class="stat-value">{{ totalSizeText }}</strong>
          <span class="stat-sub">备份目录总大小</span>
          <span class="stat-line" style="background: #93c5fd" />
        </div>
        <div class="stat-card">
          <div class="stat-top">
            <span class="stat-label">最近备份</span>
            <Icon icon="carbon:time" class="stat-icon" />
          </div>
          <strong class="stat-value small">{{ latestTimeText }}</strong>
          <span class="stat-sub ellipsis" :title="latestBackup?.name">{{ latestBackup?.name || '暂无备份' }}</span>
          <span class="stat-line" style="background: #fbbf24" />
        </div>
        <div class="stat-card">
          <div class="stat-top">
            <span class="stat-label">保留策略</span>
            <Icon icon="carbon:calendar" class="stat-icon" />
          </div>
          <strong class="stat-value">{{ overview?.retentionDays ?? 0 }}<small> 天</small></strong>
          <span class="stat-sub">过期备份自动清理</span>
          <span class="stat-line" style="background: var(--a-primary)" />
        </div>
      </div>

      <div class="chart-grid">
        <n-card class="chart-card">
          <template #header>
            <div class="card-head">
              <span>近 14 天备份体积</span>
              <span class="card-meta">MB / DAY</span>
            </div>
          </template>
          <EChart v-if="hasBackups" :option="chartOption" :height="220" />
          <n-empty v-else description="暂无备份记录，点击右上角「立即备份」创建第一份快照" style="padding: 38px 0" />
        </n-card>
        <n-card class="chart-card">
          <template #header>
            <div class="card-head">
              <span>备份目录</span>
              <span class="card-meta">SERVER PATH</span>
            </div>
          </template>
          <div class="path-block">
            <code>{{ overview?.directory || '—' }}</code>
            <p>备份与恢复由服务端调用 mysql 客户端执行；恢复前会自动生成一份当前数据快照。</p>
            <p>备份文件包含完整数据库内容（含密码哈希与站点密钥），请仅下载到可信设备。</p>
            <p>请把该目录放在与应用不同的磁盘，并定期同步到对象存储或其他机器。</p>
          </div>
        </n-card>
      </div>

      <n-card class="schedule-card">
        <template #header>
          <div class="card-head">
            <span>定时备份</span>
            <n-button size="small" type="primary" ghost @click="openCreateTask">＋ 新建任务</n-button>
          </div>
        </template>
        <n-data-table
          :columns="taskColumns"
          :data="tasks"
          :bordered="false"
          :pagination="false"
          :row-key="(row: ScheduledTaskVO) => row.id"
        />
        <p class="schedule-hint">任务在服务端每 30 秒检查一次；执行结果会记录在上次执行状态中。</p>
      </n-card>

      <n-card class="drill-card">
        <template #header>
          <div class="card-head">
            <span>还原演练</span>
            <n-button
              size="small"
              type="primary"
              ghost
              :loading="drillingLatest"
              :disabled="!hasBackups || Boolean(drilling)"
              @click="handleDrillLatest"
            >
              演练最新备份
            </n-button>
          </div>
        </template>
        <n-alert v-if="!overview?.lastDrill" type="info" :bordered="false">
          还没有演练记录。演练会把备份恢复到临时数据库，校验表数量与核心表行数后自动删除临时库，不影响生产数据。
        </n-alert>
        <div v-else class="drill-result">
          <div class="drill-head">
            <n-tag
              :type="overview.lastDrill.status === 'SUCCESS' ? 'success' : 'error'"
              size="small"
              :bordered="false"
            >
              {{ overview.lastDrill.status === 'SUCCESS' ? '演练通过' : '演练失败' }}
            </n-tag>
            <code>{{ overview.lastDrill.backupName }}</code>
            <span class="drill-meta">
              {{ overview.lastDrill.createTime }} · 耗时 {{ formatDuration(overview.lastDrill.durationMs) }}
            </span>
          </div>
          <p class="drill-message">{{ overview.lastDrill.message }}</p>
          <p v-if="overview.lastDrill.status === 'SUCCESS'" class="drill-meta">
            {{ overview.lastDrill.tableCount }} 张表 · 核心表 {{ overview.lastDrill.totalRows }} 行
          </p>
        </div>
        <n-data-table
          v-if="overview?.recentDrills?.length"
          class="drill-table"
          :columns="drillColumns"
          :data="overview.recentDrills"
          :bordered="false"
          :pagination="false"
          :row-key="(row: BackupDrillVO) => row.id"
        />
      </n-card>

      <n-card>
        <template #header>
          <div class="card-head">
            <span>备份文件</span>
            <span class="card-meta">{{ overview?.items.length ?? 0 }} FILES</span>
          </div>
        </template>
        <n-data-table
          :columns="columns"
          :data="overview?.items || []"
          :bordered="false"
          :pagination="false"
          :row-key="(row: BackupVO) => row.name"
        />
      </n-card>

      <n-card class="export-card">
        <template #header>
          <div class="card-head">
            <span>业务数据导出</span>
            <span class="card-meta">CSV / JSON</span>
          </div>
        </template>
        <p class="export-hint">适合迁移、存档与离线分析，用户数据不包含密码哈希；整库灾备请使用上方备份文件。</p>
        <div class="export-grid">
          <div v-for="dataset in datasets" :key="dataset.key" class="export-item">
            <div class="export-info">
              <strong>{{ dataset.label }}</strong>
              <span>{{ dataset.description }}</span>
            </div>
            <div class="export-actions">
              <n-button
                size="small"
                :loading="exporting === `${dataset.key}:csv`"
                :disabled="Boolean(exporting)"
                @click="handleExport(dataset.key, 'csv')"
              >
                CSV
              </n-button>
              <n-button
                size="small"
                quaternary
                :loading="exporting === `${dataset.key}:json`"
                :disabled="Boolean(exporting)"
                @click="handleExport(dataset.key, 'json')"
              >
                JSON
              </n-button>
            </div>
          </div>
        </div>
      </n-card>
    </n-spin>

    <n-modal v-model:show="restoreVisible" preset="card" title="恢复数据库" style="width: 560px">
      <n-alert type="error" :bordered="false">
        恢复会用所选备份覆盖当前数据库。操作前会自动创建一份当前数据快照，但恢复期间的写入仍可能丢失。
      </n-alert>
      <p class="restore-tip">
        请输入文件名 <code>{{ restoreName }}</code> 以确认：
      </p>
      <n-input v-model:value="restoreConfirm" placeholder="输入完整备份文件名" @keyup.enter="handleRestore" />
      <template #footer>
        <div class="modal-footer">
          <n-button @click="restoreVisible = false">取消</n-button>
          <n-button
            type="error"
            :loading="restoring"
            :disabled="restoreConfirm !== restoreName"
            @click="handleRestore"
          >
            确认恢复
          </n-button>
        </div>
      </template>
    </n-modal>

    <n-modal
      v-model:show="taskModalVisible"
      preset="card"
      :title="taskForm.id ? '编辑定时任务' : '新建定时任务'"
      style="width: 520px"
    >
      <n-form label-placement="top">
        <n-form-item label="任务名称">
          <n-input v-model:value="taskForm.name" maxlength="64" placeholder="每日数据库备份" />
        </n-form-item>
        <n-form-item label="每天执行时间">
          <n-time-picker
            v-model:formatted-value="taskForm.dailyTime"
            format="HH:mm"
            style="width: 160px"
          />
        </n-form-item>
        <n-form-item label="备份保留天数">
          <n-input-number v-model:value="taskForm.retentionDays" :min="1" :max="365" style="width: 160px" />
        </n-form-item>
        <n-form-item label="启用任务">
          <n-switch v-model:value="taskForm.enabled" />
        </n-form-item>
      </n-form>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="taskModalVisible = false">取消</n-button>
          <n-button type="primary" :loading="savingTask" @click="handleSaveTask">保存</n-button>
        </div>
      </template>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, h, onMounted, reactive, ref } from 'vue'
import {
  NAlert,
  NButton,
  NCard,
  NDataTable,
  NEmpty,
  NForm,
  NFormItem,
  NInput,
  NInputNumber,
  NModal,
  NSpace,
  NSwitch,
  NTag,
  NTimePicker,
  NTooltip,
  useDialog,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import { Icon } from '@iconify/vue'
import EChart from '@/components/EChart.vue'
import {
  createBackup,
  createScheduledTask,
  deleteBackup,
  deleteScheduledTask,
  downloadBackup,
  downloadExport,
  drillBackup,
  drillLatestBackup,
  getBackupOverview,
  listExportDatasets,
  listScheduledTasks,
  restoreBackup,
  runScheduledTaskNow,
  updateScheduledTask,
  updateScheduledTaskStatus,
  type BackupDrillVO,
  type BackupOverviewVO,
  type BackupVO,
  type ExportDatasetVO,
  type ScheduledTaskVO,
} from '@/api/backup'

const message = useMessage()
const dialog = useDialog()

const loading = ref(false)
const creating = ref(false)
const restoring = ref(false)
const exporting = ref('')
const drilling = ref('')
const drillingLatest = ref(false)
const overview = ref<BackupOverviewVO | null>(null)
const datasets = ref<ExportDatasetVO[]>([])
const restoreVisible = ref(false)
const restoreName = ref('')
const restoreConfirm = ref('')
const tasks = ref<ScheduledTaskVO[]>([])
const taskModalVisible = ref(false)
const savingTask = ref(false)
const togglingTaskId = ref(0)
const runningTaskId = ref(0)
const taskForm = reactive<{
  id?: number
  name: string
  dailyTime: string | null
  retentionDays: number
  enabled: boolean
}>({
  name: '每日数据库备份',
  dailyTime: '03:00',
  retentionDays: 7,
  enabled: true,
})

const totalSize = computed(() => (overview.value?.items || []).reduce((sum, item) => sum + item.size, 0))
const totalSizeText = computed(() => formatSize(totalSize.value))
const hasBackups = computed(() => Boolean(overview.value?.items.length))
const latestBackup = computed(() => overview.value?.items[0])
const latestTimeText = computed(() => {
  const time = latestBackup.value?.createTime
  return time ? time.slice(5, 16) : '—'
})

const typeMeta = (type: string): { label: string; tagType: 'default' | 'success' | 'warning' | 'info' } => {
  if (type === 'manual') return { label: '面板手动', tagType: 'success' }
  if (type === 'scheduled') return { label: '定时任务', tagType: 'default' }
  if (type === 'snapshot') return { label: '恢复前快照', tagType: 'warning' }
  return { label: '定时脚本', tagType: 'info' }
}

const columns = computed<DataTableColumns<BackupVO>>(() => [
  {
    title: '文件名',
    key: 'name',
    render: (row) => h('code', { class: 'file-name' }, row.name),
  },
  {
    title: '来源',
    key: 'type',
    width: 130,
    render: (row) => {
      const meta = typeMeta(row.type)
      return h(NTag, { size: 'small', bordered: false, type: meta.tagType }, { default: () => meta.label })
    },
  },
  {
    title: '大小',
    key: 'size',
    width: 110,
    render: (row) => formatSize(row.size),
  },
  {
    title: '创建时间',
    key: 'createTime',
    width: 180,
  },
  {
    title: '操作',
    key: 'actions',
    width: 240,
    render: (row) =>
      h(
        NSpace,
        { size: 4 },
        {
          default: () => [
            h(NButton, { size: 'tiny', quaternary: true, onClick: () => handleDownload(row.name) }, { default: () => '下载' }),
            h(
              NButton,
              {
                size: 'tiny',
                quaternary: true,
                loading: drilling.value === row.name,
                disabled: Boolean(drilling) || drillingLatest.value,
                onClick: () => handleDrill(row.name),
              },
              { default: () => '演练' },
            ),
            h(
              NButton,
              { size: 'tiny', quaternary: true, type: 'warning' as const, onClick: () => openRestore(row.name) },
              { default: () => '恢复' },
            ),
            h(
              NButton,
              { size: 'tiny', quaternary: true, type: 'error' as const, onClick: () => handleDelete(row.name) },
              { default: () => '删除' },
            ),
          ],
        },
      ),
  },
])

const drillColumns = computed<DataTableColumns<BackupDrillVO>>(() => [
  {
    title: '演练时间',
    key: 'createTime',
    width: 170,
  },
  {
    title: '备份文件',
    key: 'backupName',
    render: (row) => h('code', { class: 'file-name' }, row.backupName),
  },
  {
    title: '结果',
    key: 'status',
    width: 90,
    render: (row) =>
      h(
        NTag,
        { size: 'small', bordered: false, type: row.status === 'SUCCESS' ? 'success' : 'error' },
        { default: () => (row.status === 'SUCCESS' ? '通过' : '失败') },
      ),
  },
  {
    title: '表 / 行',
    key: 'tableCount',
    width: 140,
    render: (row) => (row.status === 'SUCCESS' ? `${row.tableCount} 表 / ${row.totalRows} 行` : '—'),
  },
  {
    title: '耗时',
    key: 'durationMs',
    width: 90,
    render: (row) => formatDuration(row.durationMs),
  },
  {
    title: '说明',
    key: 'message',
    ellipsis: { tooltip: true },
  },
])

const taskColumns = computed<DataTableColumns<ScheduledTaskVO>>(() => [
  {
    title: '任务名称',
    key: 'name',
    width: 180,
    render: (row) => h('span', { class: 'task-name' }, row.name),
  },
  {
    title: '执行时间',
    key: 'dailyTime',
    width: 110,
    render: (row) => `每天 ${row.dailyTime}`,
  },
  {
    title: '保留',
    key: 'retentionDays',
    width: 80,
    render: (row) => `${row.retentionDays} 天`,
  },
  {
    title: '状态',
    key: 'status',
    width: 80,
    render: (row) =>
      h(NSwitch, {
        value: row.status === 1,
        loading: togglingTaskId.value === row.id,
        onUpdateValue: (value: boolean) => handleTaskStatus(row, value),
      }),
  },
  {
    title: '上次执行',
    key: 'lastRunTime',
    width: 190,
    render: (row) => renderLastRun(row),
  },
  {
    title: '下次执行',
    key: 'nextRunTime',
    width: 170,
    render: (row) => row.nextRunTime || '—',
  },
  {
    title: '操作',
    key: 'actions',
    width: 190,
    render: (row) =>
      h(
        NSpace,
        { size: 4 },
        {
          default: () => [
            h(NButton, { size: 'tiny', quaternary: true, onClick: () => openEditTask(row) }, { default: () => '编辑' }),
            h(
              NButton,
              { size: 'tiny', quaternary: true, loading: runningTaskId.value === row.id, onClick: () => handleRunTask(row) },
              { default: () => '执行' },
            ),
            h(
              NButton,
              { size: 'tiny', quaternary: true, type: 'error' as const, onClick: () => handleDeleteTask(row) },
              { default: () => '删除' },
            ),
          ],
        },
      ),
  },
])

function renderLastRun(row: ScheduledTaskVO) {
  if (!row.lastRunTime) return '—'
  const statusTag =
    row.lastStatus === 'SUCCESS'
      ? h(NTag, { size: 'tiny', bordered: false, type: 'success' }, { default: () => '成功' })
      : row.lastStatus === 'FAILED'
        ? h(NTag, { size: 'tiny', bordered: false, type: 'error' }, { default: () => '失败' })
        : null
  const content = h('div', { class: 'last-run' }, [h('span', row.lastRunTime), statusTag])
  return row.lastMessage ? h(NTooltip, null, { trigger: () => content, default: () => row.lastMessage }) : content
}

const chartOption = computed(() => {
  const labels: string[] = []
  const values: number[] = []
  const now = new Date()
  for (let offset = 13; offset >= 0; offset--) {
    const date = new Date(now)
    date.setDate(now.getDate() - offset)
    const key = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
    labels.push(`${date.getMonth() + 1}/${date.getDate()}`)
    const total = (overview.value?.items || [])
      .filter((item) => item.createTime.startsWith(key))
      .reduce((sum, item) => sum + item.size, 0)
    values.push(Number((total / 1024 / 1024).toFixed(2)))
  }
  return {
    grid: { left: 12, right: 16, top: 24, bottom: 8, containLabel: true },
    tooltip: { trigger: 'axis', valueFormatter: (value: number) => `${value} MB` },
    xAxis: {
      type: 'category',
      data: labels,
      axisLine: { lineStyle: { color: 'rgba(127, 127, 127, 0.25)' } },
      axisLabel: { color: '#8b8b8b', fontSize: 10 },
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: 'rgba(127, 127, 127, 0.15)' } },
      axisLabel: { color: '#8b8b8b', fontSize: 10 },
    },
    series: [
      {
        type: 'bar',
        data: values,
        barMaxWidth: 18,
        itemStyle: { borderRadius: [4, 4, 0, 0], color: '#6ee7b7' },
      },
    ],
  }
})

function formatSize(bytes: number) {
  if (!bytes) return '0 B'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 ** 2) return `${(bytes / 1024).toFixed(1)} KB`
  if (bytes < 1024 ** 3) return `${(bytes / 1024 ** 2).toFixed(1)} MB`
  return `${(bytes / 1024 ** 3).toFixed(2)} GB`
}

function formatDuration(ms: number) {
  if (!ms) return '0 秒'
  if (ms < 1000) return `${ms} 毫秒`
  if (ms < 60000) return `${(ms / 1000).toFixed(1)} 秒`
  return `${Math.floor(ms / 60000)} 分 ${Math.round((ms % 60000) / 1000)} 秒`
}

async function load() {
  loading.value = true
  try {
    const [data, exportList, taskList] = await Promise.all([
      getBackupOverview(),
      listExportDatasets(),
      listScheduledTasks(),
    ])
    overview.value = data
    datasets.value = exportList
    tasks.value = taskList
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

async function handleCreate() {
  creating.value = true
  try {
    const backup = await createBackup()
    message.success(`备份完成：${backup.name}`)
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    creating.value = false
  }
}

async function handleDownload(name: string) {
  try {
    await downloadBackup(name)
    message.success('已开始下载')
  } catch (e) {
    message.error((e as Error).message)
  }
}

function handleDelete(name: string) {
  dialog.warning({
    title: '删除备份',
    content: `确定删除 ${name}？删除后无法恢复。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteBackup(name)
        message.success('备份已删除')
        await load()
      } catch (e) {
        message.error((e as Error).message)
      }
    },
  })
}

function openRestore(name: string) {
  restoreName.value = name
  restoreConfirm.value = ''
  restoreVisible.value = true
}

async function handleRestore() {
  if (restoreConfirm.value !== restoreName.value) return
  restoring.value = true
  try {
    const result = await restoreBackup(restoreName.value)
    restoreVisible.value = false
    message.success(`恢复完成，恢复前快照：${result.snapshot}`)
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    restoring.value = false
  }
}

async function handleDrill(name: string) {
  drilling.value = name
  try {
    const result = await drillBackup(name)
    message.success(`演练通过：${result.tableCount} 张表，核心表 ${result.totalRows} 行`)
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    drilling.value = ''
    await load()
  }
}
async function handleDrillLatest() {
  drillingLatest.value = true
  try {
    const result = await drillLatestBackup()
    message.success(`演练通过：${result.tableCount} 张表，核心表 ${result.totalRows} 行`)
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    drillingLatest.value = false
    await load()
  }
}
async function handleExport(dataset: string, format: 'csv' | 'json') {
  exporting.value = `${dataset}:${format}`
  try {
    await downloadExport(dataset, format)
    message.success('导出文件已开始下载')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    exporting.value = ''
  }
}

function openCreateTask() {
  taskForm.id = undefined
  taskForm.name = '每日数据库备份'
  taskForm.dailyTime = '03:00'
  taskForm.retentionDays = 7
  taskForm.enabled = true
  taskModalVisible.value = true
}

function openEditTask(row: ScheduledTaskVO) {
  taskForm.id = row.id
  taskForm.name = row.name
  taskForm.dailyTime = row.dailyTime
  taskForm.retentionDays = row.retentionDays
  taskForm.enabled = row.status === 1
  taskModalVisible.value = true
}

async function handleSaveTask() {
  const name = taskForm.name.trim()
  if (!name) {
    message.warning('请输入任务名称')
    return
  }
  if (!taskForm.dailyTime) {
    message.warning('请选择每天执行时间')
    return
  }
  savingTask.value = true
  const payload = {
    name,
    dailyTime: taskForm.dailyTime,
    retentionDays: taskForm.retentionDays || 7,
    status: taskForm.enabled ? 1 : 0,
  }
  try {
    if (taskForm.id) {
      await updateScheduledTask(taskForm.id, payload)
    } else {
      await createScheduledTask(payload)
    }
    message.success('定时任务已保存')
    taskModalVisible.value = false
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    savingTask.value = false
  }
}

async function handleTaskStatus(row: ScheduledTaskVO, enabled: boolean) {
  togglingTaskId.value = row.id
  try {
    await updateScheduledTaskStatus(row.id, enabled ? 1 : 0)
    message.success(enabled ? '任务已启用' : '任务已停用')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    togglingTaskId.value = 0
  }
}

async function handleRunTask(row: ScheduledTaskVO) {
  runningTaskId.value = row.id
  try {
    const updated = await runScheduledTaskNow(row.id)
    if (updated.lastStatus === 'SUCCESS') {
      message.success(updated.lastMessage || '执行成功')
    } else {
      message.error(updated.lastMessage || '执行失败')
    }
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    runningTaskId.value = 0
  }
}

function handleDeleteTask(row: ScheduledTaskVO) {
  dialog.warning({
    title: '删除定时任务',
    content: `确定删除「${row.name}」？已生成的备份文件不会被删除。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteScheduledTask(row.id)
        message.success('定时任务已删除')
        await load()
      } catch (e) {
        message.error((e as Error).message)
      }
    },
  })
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
.head-actions {
  display: flex;
  gap: 8px;
  flex: none;
}
.notice {
  margin-bottom: 16px;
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
.stat-value.small {
  font-size: 25px;
  line-height: 1.35;
}
.stat-value small {
  font-size: 14px;
  font-weight: 500;
  color: var(--a-muted);
}
.stat-sub {
  display: block;
  font-size: 11px;
  color: var(--a-muted-2);
}
.ellipsis {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.stat-line {
  position: absolute;
  left: 0;
  bottom: 0;
  width: 100%;
  height: 2px;
  opacity: 0.7;
}
.chart-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.7fr) minmax(0, 1fr);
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
.path-block code {
  display: block;
  padding: 10px 12px;
  border: 1px solid var(--a-border-soft);
  border-radius: 8px;
  background: var(--a-panel-2);
  font-size: 12px;
  word-break: break-all;
  color: var(--a-text);
}
.path-block p {
  margin: 12px 0 0;
  font-size: 12px;
  line-height: 1.7;
  color: var(--a-muted);
}
.file-name {
  font-size: 12px;
  word-break: break-all;
}
.schedule-card {
  margin-bottom: 16px;
}
.drill-card {
  margin-bottom: 16px;
}
.drill-result {
  padding: 12px 14px;
  border: 1px solid var(--a-border-soft);
  border-radius: 10px;
  background: var(--a-panel-2);
}
.drill-head {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
.drill-head code {
  font-size: 12px;
  word-break: break-all;
  color: var(--a-text);
}
.drill-meta {
  font-size: 11px;
  color: var(--a-muted-2);
}
.drill-message {
  margin: 10px 0 4px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--a-muted);
  word-break: break-all;
}
.drill-table {
  margin-top: 12px;
}
.schedule-hint {
  margin: 12px 0 0;
  font-size: 11px;
  color: var(--a-muted-2);
}
.task-name {
  font-size: 13px;
  font-weight: 500;
}
.last-run {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
}
.export-card {
  margin-top: 16px;
}
.export-hint {
  margin: 0 0 16px;
  font-size: 12px;
  color: var(--a-muted);
}
.export-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 12px;
}
.export-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 14px;
  border: 1px solid var(--a-border-soft);
  border-radius: 10px;
  background: var(--a-panel-2);
}
.export-info {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}
.export-info strong {
  font-size: 13px;
  color: var(--a-text);
}
.export-info span {
  font-size: 11px;
  line-height: 1.5;
  color: var(--a-muted);
}
.export-actions {
  display: flex;
  gap: 6px;
  flex: none;
}
.restore-tip {
  margin: 16px 0 10px;
  font-size: 13px;
  color: var(--a-muted);
}
.restore-tip code {
  color: var(--a-text);
}
.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
@media (max-width: 1180px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .chart-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
@media (max-width: 640px) {
  .head-row {
    flex-direction: column;
  }
  .stat-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
