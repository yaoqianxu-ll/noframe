<template>
  <div>
    <h1 class="page-title">Webmention</h1>
    <p class="page-desc">外部站点通过 IndieWeb Webmention 对文章发来的提及 / 回复。验证通过的提及会展示在文章页。</p>

    <n-card>
      <div class="toolbar">
        <n-input
          v-model:value="filters.keyword"
          placeholder="搜索来源 URL"
          clearable
          style="width: 240px"
          @keyup.enter="load(1)"
          @clear="load(1)"
        />
        <n-select
          v-model:value="filters.status"
          :options="statusOptions"
          placeholder="全部状态"
          clearable
          style="width: 140px"
          @update:value="load(1)"
        />
        <n-button type="primary" ghost @click="load(1)">查询</n-button>
        <span class="total">共 {{ pagination.itemCount }} 条提及</span>
      </div>

      <n-data-table
        remote
        :columns="columns"
        :data="rows"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        :scroll-x="1280"
        :row-key="(row: AdminWebmentionVO) => row.id"
        style="margin-top: 16px"
      />
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  NButton,
  NCard,
  NDataTable,
  NInput,
  NPopconfirm,
  NSelect,
  NTag,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import {
  deleteWebmention,
  pageWebmentions,
  updateWebmentionStatus,
  type AdminWebmentionVO,
} from '@/api/webmentions'

const route = useRoute()
const message = useMessage()
const loading = ref(false)
const rows = ref<AdminWebmentionVO[]>([])
const queryStatus = Number(route.query.status)
const filters = reactive<{ status: number | null; keyword: string }>({
  status: route.query.status !== undefined && route.query.status !== '' && !Number.isNaN(queryStatus)
    ? queryStatus
    : null,
  keyword: '',
})

const statusOptions = [
  { label: '待验证', value: 0 },
  { label: '已验证', value: 1 },
  { label: '已拒绝', value: 2 },
]

const TYPE_LABELS: Record<string, string> = {
  reply: '回复',
  like: '点赞',
  repost: '转发',
  mention: '提及',
}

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

async function load(page?: number) {
  if (page) pagination.page = page
  loading.value = true
  try {
    const data = await pageWebmentions({
      page: pagination.page,
      pageSize: pagination.pageSize,
      status: filters.status,
      keyword: filters.keyword || undefined,
    })
    rows.value = data.records
    pagination.itemCount = data.total
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

async function changeStatus(row: AdminWebmentionVO, status: number) {
  try {
    await updateWebmentionStatus(row.id, status)
    message.success(status === 1 ? '提及已通过' : '提及已拒绝')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function remove(row: AdminWebmentionVO) {
  try {
    await deleteWebmention(row.id)
    message.success('提及已删除')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

function statusTag(status: number) {
  if (status === 1) return h(NTag, { size: 'small', bordered: false, type: 'success' }, { default: () => '已验证' })
  if (status === 2) return h(NTag, { size: 'small', bordered: false, type: 'error' }, { default: () => '已拒绝' })
  return h(NTag, { size: 'small', bordered: false, type: 'warning' }, { default: () => '待验证' })
}

function typeLabel(type?: string | null) {
  return TYPE_LABELS[(type || 'mention').toLowerCase()] || TYPE_LABELS.mention
}

const columns: DataTableColumns<AdminWebmentionVO> = [
  { title: 'ID', key: 'id', width: 64 },
  {
    title: '文章标题',
    key: 'articleTitle',
    width: 200,
    render: (row) =>
      h('div', { style: 'display:flex;flex-direction:column;gap:2px;min-width:0' }, [
        h('span', { style: 'font-size:13px;color:var(--a-text-2);overflow:hidden;text-overflow:ellipsis;white-space:nowrap' },
          row.articleTitle || `文章 #${row.articleId}`),
        h('span', { style: 'font-size:11px;color:var(--a-muted);overflow:hidden;text-overflow:ellipsis;white-space:nowrap' },
          row.targetUrl),
      ]),
  },
  {
    title: '来源 URL',
    key: 'sourceUrl',
    minWidth: 240,
    render: (row) =>
      h('a', {
        href: row.sourceUrl,
        target: '_blank',
        rel: 'noopener noreferrer',
        style: 'font-size:12px;line-height:1.7;color:var(--a-primary);word-break:break-all;text-decoration:none',
      }, row.sourceUrl),
  },
  {
    title: '类型',
    key: 'mentionType',
    width: 80,
    render: (row) => typeLabel(row.mentionType),
  },
  {
    title: '作者',
    key: 'authorName',
    width: 160,
    render: (row) =>
      h('div', { style: 'display:flex;flex-direction:column;gap:2px;min-width:0' }, [
        h('span', { style: 'font-size:13px;color:var(--a-text-2);overflow:hidden;text-overflow:ellipsis;white-space:nowrap' },
          row.authorName || '—'),
        row.authorUrl
          ? h('span', { style: 'font-size:11px;color:var(--a-muted);overflow:hidden;text-overflow:ellipsis;white-space:nowrap' },
              row.authorUrl)
          : null,
      ]),
  },
  {
    title: '摘要',
    key: 'contentExcerpt',
    minWidth: 220,
    render: (row) =>
      row.contentExcerpt
        ? h('div', { style: 'font-size:12px;line-height:1.7;color:var(--a-text-2);white-space:pre-wrap;word-break:break-word' },
            row.contentExcerpt)
        : h('span', { style: 'font-size:12px;color:var(--a-muted-3)' }, '—'),
  },
  { title: '状态', key: 'status', width: 90, render: (row) => statusTag(row.status) },
  { title: '时间', key: 'createTime', width: 170 },
  {
    title: '操作',
    key: 'actions',
    width: 190,
    render: (row) =>
      h('div', { style: 'display:flex;gap:4px;align-items:center;flex-wrap:wrap' }, [
        row.status !== 1
          ? h(NButton, { size: 'tiny', quaternary: true, type: 'success', onClick: () => changeStatus(row, 1) }, { default: () => '通过' })
          : null,
        row.status !== 2
          ? h(NButton, { size: 'tiny', quaternary: true, type: 'warning', onClick: () => changeStatus(row, 2) }, { default: () => '拒绝' })
          : null,
        h(NPopconfirm, { onPositiveClick: () => remove(row) }, {
          trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'error' }, { default: () => '删除' }),
          default: () => '删除后不可恢复，确定删除这条提及？',
        }),
      ].filter(Boolean)),
  },
]

onMounted(() => load())
</script>

<style scoped>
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
</style>
