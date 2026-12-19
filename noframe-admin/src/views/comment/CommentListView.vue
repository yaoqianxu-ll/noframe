<template>
  <div>
    <h1 class="page-title">评论管理</h1>
    <p class="page-desc">审核用户评论与回复，删除违规内容。</p>

    <n-card>
      <div class="toolbar">
        <n-input
          v-model:value="filters.keyword"
          placeholder="搜索评论内容"
          clearable
          style="width: 220px"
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
        <span class="total">共 {{ pagination.itemCount }} 条评论</span>
      </div>

      <n-data-table
        remote
        :columns="columns"
        :data="rows"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        :scroll-x="1200"
        :row-key="(row: AdminCommentVO) => row.id"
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
  deleteComment,
  pageComments,
  updateCommentStatus,
  type AdminCommentVO,
} from '@/api/comments'

const route = useRoute()
const message = useMessage()
const loading = ref(false)
const rows = ref<AdminCommentVO[]>([])
const queryStatus = Number(route.query.status)
const filters = reactive<{ status: number | null; keyword: string }>({
  status: route.query.status !== undefined && route.query.status !== '' && !Number.isNaN(queryStatus)
    ? queryStatus
    : null,
  keyword: '',
})

const statusOptions = [
  { label: '待审核', value: 0 },
  { label: '已通过', value: 1 },
  { label: '已拒绝', value: 2 },
]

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
    const data = await pageComments({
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

async function changeStatus(row: AdminCommentVO, status: number) {
  try {
    await updateCommentStatus(row.id, status)
    message.success(status === 1 ? '评论已通过' : '评论已拒绝')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function remove(row: AdminCommentVO) {
  try {
    await deleteComment(row.id)
    message.success('评论已删除')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

function statusTag(status: number) {
  if (status === 1) return h(NTag, { size: 'small', bordered: false, type: 'success' }, { default: () => '已通过' })
  if (status === 2) return h(NTag, { size: 'small', bordered: false, type: 'error' }, { default: () => '已拒绝' })
  return h(NTag, { size: 'small', bordered: false, type: 'warning' }, { default: () => '待审核' })
}

const columns: DataTableColumns<AdminCommentVO> = [
  { title: 'ID', key: 'id', width: 64 },
  { title: '文章', key: 'articleTitle', width: 200, ellipsis: { tooltip: true } },
  {
    title: '用户',
    key: 'nickname',
    width: 170,
    render: (row) =>
      h('div', {}, [
        h('div', { style: 'font-size:12px;color:var(--a-text)' }, row.nickname || '匿名用户'),
        h('div', { style: 'font-size:10px;color:var(--a-muted)' }, row.email || ''),
      ]),
  },
  {
    title: '内容',
    key: 'content',
    minWidth: 260,
    render: (row) =>
      h('div', { style: 'font-size:12px;line-height:1.7;color:var(--a-text-2);white-space:pre-wrap;word-break:break-word' },
        row.parentId ? `回复 #${row.parentId}：${row.content}` : row.content),
  },
  { title: '状态', key: 'status', width: 90, render: (row) => statusTag(row.status) },
  { title: '时间', key: 'createTime', width: 170 },
  {
    title: '操作',
    key: 'actions',
    width: 200,
    render: (row) =>
      h('div', { style: 'display:flex;gap:4px;align-items:center' }, [
        row.status !== 1
          ? h(NButton, { size: 'tiny', quaternary: true, type: 'success', onClick: () => changeStatus(row, 1) }, { default: () => '通过' })
          : null,
        row.status !== 2
          ? h(NButton, { size: 'tiny', quaternary: true, type: 'warning', onClick: () => changeStatus(row, 2) }, { default: () => '拒绝' })
          : null,
        h(NPopconfirm, { onPositiveClick: () => remove(row) }, {
          trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'error' }, { default: () => '删除' }),
          default: () => '删除后不可恢复，根评论会连带删除回复。',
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
