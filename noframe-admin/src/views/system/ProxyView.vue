<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">代理节点</h1>
        <p class="page-desc">
          管理 Google OAuth 等流量的代理出口：默认自动选择最快节点，也可以手动指定节点并测速。
        </p>
      </div>
      <div class="head-actions">
        <n-button quaternary :loading="loading" @click="loadStatus()">刷新状态</n-button>
        <n-button :loading="testing" @click="testAll">全部测速</n-button>
        <n-button v-if="status && status.current !== 'AUTO'" type="primary" ghost @click="selectNode('AUTO')">
          切换回自动选择
        </n-button>
      </div>
    </div>

    <n-alert v-if="error" type="warning" :title="error" style="margin-bottom: 16px" />

    <n-spin :show="loading">
      <div class="stat-grid">
        <n-card size="small">
          <span class="stat-label">当前出口</span>
          <strong class="stat-value small">
            {{ status?.current === 'AUTO' ? '自动选择（最快）' : (status?.current || '—') }}
          </strong>
          <span class="stat-sub">
            {{ status?.current === 'AUTO' && status?.autoNode ? `当前最快：${status.autoNode}` : '手动指定节点' }}
          </span>
        </n-card>
        <n-card size="small">
          <span class="stat-label">自动最优节点</span>
          <strong class="stat-value small">{{ status?.autoNode || '—' }}</strong>
          <span class="stat-sub">延迟 {{ status?.autoDelay ? `${status.autoDelay} ms` : '未测速' }}</span>
        </n-card>
        <n-card size="small">
          <span class="stat-label">下载流量 / 速度</span>
          <strong class="stat-value small">{{ formatBytes(traffic?.downloadTotal) }}</strong>
          <span class="stat-sub">实时 {{ formatSpeed(traffic?.downloadRate) }}</span>
        </n-card>
        <n-card size="small">
          <span class="stat-label">上传流量 / 速度</span>
          <strong class="stat-value small">{{ formatBytes(traffic?.uploadTotal) }}</strong>
          <span class="stat-sub">实时 {{ formatSpeed(traffic?.uploadRate) }}</span>
        </n-card>
        <n-card size="small">
          <span class="stat-label">活跃连接</span>
          <strong class="stat-value">{{ traffic?.activeConnections ?? 0 }}</strong>
          <span class="stat-sub">代理控制器 {{ status?.controllerUrl || '—' }}</span>
        </n-card>
      </div>

      <n-card style="margin-top: 16px">
        <template #header>
          <div class="card-head">
            <span>节点列表（{{ filteredNodes.length }} / {{ status?.nodes?.length ?? 0 }}）</span>
            <n-input
              v-model:value="keyword"
              placeholder="搜索节点名称或地区"
              clearable
              size="small"
              style="width: 240px"
            />
          </div>
        </template>
        <n-data-table
          :columns="columns"
          :data="filteredNodes"
          :loading="loading"
          :bordered="false"
          :row-key="(row: ProxyNodeVO) => row.name"
          :max-height="540"
          :pagination="false"
          size="small"
        />
      </n-card>

      <n-card v-if="traffic?.connections?.length" title="活跃连接" style="margin-top: 16px">
        <n-data-table
          :columns="connectionColumns"
          :data="traffic.connections"
          :bordered="false"
          :pagination="false"
          size="small"
          :max-height="260"
        />
      </n-card>
    </n-spin>
  </div>
</template>

<script setup lang="ts">
import { computed, h, onBeforeUnmount, onMounted, ref } from 'vue'
import {
  NAlert,
  NButton,
  NCard,
  NDataTable,
  NInput,
  NSpin,
  NTag,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import {
  getProxyStatus,
  getProxyTraffic,
  selectProxyNode,
  testProxyNodes,
  type ProxyConnectionVO,
  type ProxyNodeVO,
  type ProxyStatusVO,
  type ProxyTrafficVO,
} from '@/api/proxy'

const message = useMessage()
const loading = ref(false)
const testing = ref(false)
const error = ref('')
const keyword = ref('')
const status = ref<ProxyStatusVO | null>(null)
const traffic = ref<ProxyTrafficVO | null>(null)
const selectingName = ref('')
let trafficTimer: number | undefined
let statusTimer: number | undefined

const filteredNodes = computed(() => {
  const list = status.value?.nodes || []
  const key = keyword.value.trim().toLowerCase()
  if (!key) return list
  return list.filter((node) => node.name.toLowerCase().includes(key) || node.type.toLowerCase().includes(key))
})

function formatBytes(bytes?: number | null) {
  const value = Math.max(0, Number(bytes || 0))
  if (value < 1024) return `${value} B`
  const units = ['KB', 'MB', 'GB', 'TB']
  let num = value / 1024
  let idx = 0
  while (num >= 1024 && idx < units.length - 1) {
    num /= 1024
    idx += 1
  }
  return `${num.toFixed(num >= 100 ? 0 : 1)} ${units[idx]}`
}

function formatSpeed(bytes?: number | null) {
  if (!bytes || bytes <= 0) return '0 B/s'
  return `${formatBytes(bytes)}/s`
}

function delayTag(delay: number) {
  if (!delay || delay <= 0) return h(NTag, { size: 'small', bordered: false }, { default: () => '未测速' })
  const type = delay <= 200 ? 'success' : delay <= 500 ? 'warning' : 'error'
  return h(NTag, { size: 'small', bordered: false, type }, { default: () => `${delay} ms` })
}

const columns: DataTableColumns<ProxyNodeVO> = [
  {
    title: '节点',
    key: 'name',
    minWidth: 220,
    render: (row) =>
      h('div', { style: 'display:flex;align-items:center;gap:8px;flex-wrap:wrap' }, [
        h('span', {}, row.name),
        row.autoBest
          ? h(NTag, { size: 'tiny', bordered: false, type: 'success' }, { default: () => '自动最快' })
          : null,
        status.value?.current === row.name
          ? h(NTag, { size: 'tiny', bordered: false, type: 'info' }, { default: () => '当前出口' })
          : null,
      ]),
  },
  { title: '类型', key: 'type', width: 100 },
  { title: '延迟', key: 'delay', width: 120, render: (row) => delayTag(row.delay) },
  {
    title: '状态',
    key: 'alive',
    width: 100,
    render: (row) =>
      h(NTag, { size: 'small', bordered: false, type: row.alive ? 'success' : 'default' },
        { default: () => (row.alive ? '可用' : '不可用') }),
  },
  {
    title: '操作',
    key: 'actions',
    width: 120,
    render: (row) => {
      const isCurrent = status.value?.current === row.name
      return h(NButton, {
        size: 'tiny',
        type: isCurrent ? 'default' : 'primary',
        ghost: !isCurrent,
        disabled: isCurrent || !!selectingName.value,
        loading: selectingName.value === row.name,
        onClick: () => selectNode(row.name),
      }, { default: () => (isCurrent ? '使用中' : '使用此节点') })
    },
  },
]

const connectionColumns: DataTableColumns<ProxyConnectionVO> = [
  { title: '目标', key: 'host', minWidth: 200, render: (row) => row.host || row.destinationIP || '—' },
  { title: '规则', key: 'rule', width: 140 },
  { title: '链路', key: 'chains', minWidth: 180 },
  { title: '上传', key: 'upload', width: 100, render: (row) => formatBytes(row.upload) },
  { title: '下载', key: 'download', width: 100, render: (row) => formatBytes(row.download) },
]

async function loadStatus(silent = false) {
  if (!silent) loading.value = true
  try {
    status.value = await getProxyStatus()
    error.value = ''
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    if (!silent) loading.value = false
  }
}

async function loadTraffic() {
  try {
    traffic.value = await getProxyTraffic()
  } catch {
    // 流量轮询失败时不打断页面
  }
}

async function selectNode(name: string) {
  if (selectingName.value) return
  selectingName.value = name
  try {
    await selectProxyNode(name)
    message.success(name === 'AUTO' ? '已切换为自动选择最快节点' : `已切换到节点：${name}`)
    await loadStatus(true)
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    selectingName.value = ''
  }
}

async function testAll() {
  if (testing.value) return
  testing.value = true
  try {
    const delays = await testProxyNodes()
    if (status.value) {
      status.value.nodes.forEach((node) => {
        const delay = delays[node.name]
        node.delay = delay && delay > 0 ? delay : 0
      })
      if (status.value.autoNode) {
        status.value.autoDelay = delays[status.value.autoNode] || delays.AUTO || 0
      }
    }
    message.success('节点测速完成')
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    testing.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadStatus(), loadTraffic()])
  trafficTimer = window.setInterval(() => { void loadTraffic() }, 5000)
  statusTimer = window.setInterval(() => { void loadStatus(true) }, 60000)
})

onBeforeUnmount(() => {
  if (trafficTimer) window.clearInterval(trafficTimer)
  if (statusTimer) window.clearInterval(statusTimer)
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
  gap: 10px;
  flex-wrap: wrap;
}
.stat-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 14px;
}
.stat-label {
  font-size: 12px;
  color: var(--a-muted);
}
.stat-value {
  display: block;
  margin-top: 8px;
  font-size: 24px;
  font-weight: 700;
}
.stat-value.small {
  font-size: 15px;
  line-height: 1.6;
  word-break: break-all;
}
.stat-sub {
  display: block;
  margin-top: 4px;
  font-size: 11px;
  color: var(--a-muted);
  word-break: break-all;
}
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}
@media (max-width: 1300px) {
  .stat-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 800px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
