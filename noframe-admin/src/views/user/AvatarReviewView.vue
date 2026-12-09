<template>
  <div>
    <h1 class="page-title">头像审核</h1>
    <p class="page-desc">用户提交的新头像需审核通过后，才会替换其当前头像并在前台展示。</p>

    <n-card>
      <div class="toolbar">
        <n-tag :bordered="false" type="warning" size="small">待审核 {{ total }} 个</n-tag>
        <n-button quaternary size="small" :loading="loading" @click="load()">刷新</n-button>
        <span class="total">审核通过后立即生效，拒绝后用户可重新上传</span>
      </div>

      <n-data-table
        remote
        :columns="columns"
        :data="rows"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        :row-key="(row: AvatarReviewVO) => row.userId"
        style="margin-top: 16px"
      >
        <template #empty>
          <div style="padding: 32px 0; color: var(--a-muted); font-size: 13px">暂无待审核头像</div>
        </template>
      </n-data-table>
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import {
  NAvatar,
  NButton,
  NCard,
  NDataTable,
  NImage,
  NTag,
  useDialog,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import { pageAvatarReviews, reviewAvatar, type AvatarReviewVO } from '@/api/avatar'

const message = useMessage()
const dialog = useDialog()
const loading = ref(false)
const rows = ref<AvatarReviewVO[]>([])
const total = ref(0)
const reviewingId = ref<number | null>(null)

const pagination = reactive<PaginationProps>({
  page: 1,
  pageSize: 10,
  itemCount: 0,
  showSizePicker: true,
  pageSizes: [10, 20, 50],
  prefix: ({ itemCount }) => `共 ${itemCount} 条`,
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

function formatTime(value?: string) {
  if (!value) return '—'
  const date = new Date(value.includes('T') ? value : value.replace(' ', 'T'))
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString('zh-CN', { hour12: false })
}

function avatarCell(src: string, size: number, label: string) {
  if (!src) {
    return h('span', { style: 'color:var(--a-muted-2);font-size:12px' }, `${label}无`)
  }
  return h(NImage, {
    src,
    width: size,
    height: size,
    objectFit: 'cover',
    style: 'border-radius:50%;overflow:hidden;border:1px solid var(--a-border-soft)',
    previewDisabled: false,
  })
}

function renderUserAvatar(row: AvatarReviewVO) {
  const initial = (row.nickname || 'U').slice(0, 1).toUpperCase()
  if (!row.avatar) {
    return h(NAvatar, {
      round: true,
      size: 32,
      color: 'rgba(159, 232, 112, 0.14)',
      style: 'color: var(--a-primary); font-weight: 700',
    }, { default: () => initial })
  }
  return h(NAvatar, {
    round: true,
    size: 32,
    src: row.avatar,
    renderFallback: () => h('span', initial),
    color: 'rgba(159, 232, 112, 0.14)',
    style: 'color: var(--a-primary); font-weight: 700',
  })
}

const columns: DataTableColumns<AvatarReviewVO> = [
  {
    title: '用户',
    key: 'nickname',
    minWidth: 200,
    render: (row) =>
      h('div', { style: 'display:flex;align-items:center;gap:10px' }, [
        renderUserAvatar(row),
        h('div', {}, [
          h('div', { style: 'font-size:13px;color:var(--a-text)' }, row.nickname || '-'),
          h('div', { style: 'font-size:11px;color:var(--a-muted)' }, row.email),
        ]),
      ]),
  },
  {
    title: '当前头像',
    key: 'avatar',
    width: 110,
    render: (row) => avatarCell(row.avatar, 40, '当前'),
  },
  {
    title: '待审核头像',
    key: 'pendingAvatar',
    width: 120,
    render: (row) => avatarCell(row.pendingAvatar, 56, '待审核'),
  },
  {
    title: '提交时间',
    key: 'avatarSubmitTime',
    width: 190,
    render: (row) => formatTime(row.avatarSubmitTime),
  },
  {
    title: '操作',
    key: 'actions',
    width: 170,
    render: (row) =>
      h('div', { style: 'display:flex;gap:8px' }, [
        h(NButton, {
          size: 'small',
          type: 'primary',
          loading: reviewingId.value === row.userId,
          onClick: () => approve(row),
        }, { default: () => '通过' }),
        h(NButton, {
          size: 'small',
          type: 'error',
          ghost: true,
          loading: reviewingId.value === row.userId,
          onClick: () => reject(row),
        }, { default: () => '拒绝' }),
      ]),
  },
]

async function load() {
  loading.value = true
  const currentPage = pagination.page ?? 1
  try {
    const data = await pageAvatarReviews({
      page: currentPage,
      pageSize: pagination.pageSize,
    })
    rows.value = data.records
    total.value = data.total
    pagination.itemCount = data.total
    if (rows.value.length === 0 && data.total > 0 && currentPage > 1) {
      pagination.page = currentPage - 1
      await load()
    }
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

async function submitReview(row: AvatarReviewVO, status: 1 | 2) {
  reviewingId.value = row.userId
  try {
    await reviewAvatar(row.userId, status)
    message.success(status === 1 ? '头像已通过审核' : '头像已拒绝')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    reviewingId.value = null
  }
}

function approve(row: AvatarReviewVO) {
  dialog.success({
    title: '通过头像审核',
    content: `确认通过「${row.nickname || row.email}」的新头像？通过后将立即替换当前头像。`,
    positiveText: '通过',
    negativeText: '取消',
    onPositiveClick: () => {
      void submitReview(row, 1)
    },
  })
}

function reject(row: AvatarReviewVO) {
  dialog.warning({
    title: '拒绝头像审核',
    content: `确认拒绝「${row.nickname || row.email}」的新头像？用户需要重新上传。`,
    positiveText: '拒绝',
    negativeText: '取消',
    onPositiveClick: () => {
      void submitReview(row, 2)
    },
  })
}

onMounted(load)
</script>
