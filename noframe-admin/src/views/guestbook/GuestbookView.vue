<template>
  <div>
    <h1 class="page-title">留言板</h1>
    <p class="page-desc">审核访客留言，以站长身份回复，或删除违规留言。</p>

    <n-card>
      <div class="toolbar">
        <n-input
          v-model:value="filters.keyword"
          placeholder="搜索留言内容"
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
        <span class="total">共 {{ pagination.itemCount }} 条留言</span>
      </div>

      <n-data-table
        remote
        :columns="columns"
        :data="rows"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        :scroll-x="1240"
        :row-key="(row: AdminGuestbookVO) => row.id"
        style="margin-top: 16px"
      />
    </n-card>

    <n-modal
      v-model:show="replyOpen"
      preset="card"
      :title="replyTarget?.replyContent ? '编辑站长回复' : '回复留言'"
      style="width: 560px"
    >
      <div v-if="replyTarget" class="reply-quote">
        <strong>{{ replyTarget.nickname || '匿名用户' }}</strong>
        <p>{{ replyTarget.content }}</p>
      </div>
      <n-input
        v-model:value="replyContent"
        type="textarea"
        :maxlength="1000"
        show-count
        :rows="4"
        placeholder="写下站长回复…"
      />
      <template #footer>
        <div class="modal-footer">
          <n-button
            v-if="replyTarget?.replyContent"
            quaternary
            type="warning"
            :loading="replying"
            @click="handleClearReply"
          >
            清除回复
          </n-button>
          <div class="modal-footer-right">
            <n-button @click="replyOpen = false">取消</n-button>
            <n-button
              type="primary"
              :loading="replying"
              :disabled="!replyContent.trim()"
              @click="submitReply"
            >
              保存回复
            </n-button>
          </div>
        </div>
      </template>
    </n-modal>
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
  NModal,
  NPopconfirm,
  NSelect,
  NTag,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import {
  clearGuestbookReply,
  deleteGuestbook,
  pageGuestbook,
  replyGuestbook,
  updateGuestbookStatus,
  type AdminGuestbookVO,
} from '@/api/guestbook'

const route = useRoute()
const message = useMessage()
const loading = ref(false)
const rows = ref<AdminGuestbookVO[]>([])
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

const replyOpen = ref(false)
const replying = ref(false)
const replyTarget = ref<AdminGuestbookVO | null>(null)
const replyContent = ref('')

async function load(page?: number) {
  if (page) pagination.page = page
  loading.value = true
  try {
    const data = await pageGuestbook({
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

async function changeStatus(row: AdminGuestbookVO, status: number) {
  try {
    await updateGuestbookStatus(row.id, status)
    message.success(status === 1 ? '留言已通过' : '留言已拒绝')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

function openReply(row: AdminGuestbookVO) {
  replyTarget.value = row
  replyContent.value = row.replyContent || ''
  replyOpen.value = true
}

async function submitReply() {
  if (!replyTarget.value || !replyContent.value.trim()) return
  replying.value = true
  try {
    await replyGuestbook(replyTarget.value.id, replyContent.value.trim())
    message.success('站长回复已保存')
    replyOpen.value = false
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    replying.value = false
  }
}

async function handleClearReply() {
  if (!replyTarget.value) return
  replying.value = true
  try {
    await clearGuestbookReply(replyTarget.value.id)
    message.success('站长回复已清除')
    replyOpen.value = false
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    replying.value = false
  }
}

async function remove(row: AdminGuestbookVO) {
  try {
    await deleteGuestbook(row.id)
    message.success('留言已删除')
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

const columns: DataTableColumns<AdminGuestbookVO> = [
  { title: 'ID', key: 'id', width: 64 },
  {
    title: '用户',
    key: 'user',
    width: 170,
    render: (row) =>
      h('div', { style: 'display:flex;flex-direction:column;gap:2px;min-width:0' }, [
        h('span', { style: 'font-size:13px;color:var(--a-text-2);overflow:hidden;text-overflow:ellipsis;white-space:nowrap' },
          row.nickname || '匿名用户'),
        h('span', { style: 'font-size:11px;color:var(--a-muted);overflow:hidden;text-overflow:ellipsis;white-space:nowrap' },
          row.email || `#${row.userId}`),
      ]),
  },
  {
    title: '留言内容',
    key: 'content',
    minWidth: 240,
    render: (row) =>
      h('div', { style: 'font-size:12px;line-height:1.7;color:var(--a-text-2);white-space:pre-wrap;word-break:break-word' },
        row.content),
  },
  {
    title: '站长回复',
    key: 'replyContent',
    minWidth: 220,
    render: (row) =>
      row.replyContent
        ? h('div', { style: 'display:flex;flex-direction:column;gap:4px' }, [
            h('div', { style: 'font-size:12px;line-height:1.7;color:var(--a-text-2);white-space:pre-wrap;word-break:break-word' },
              row.replyContent),
            row.replyTime
              ? h('span', { style: 'font-size:11px;color:var(--a-muted-2)' }, row.replyTime)
              : null,
          ])
        : h('span', { style: 'font-size:12px;color:var(--a-muted-3)' }, '—'),
  },
  { title: '状态', key: 'status', width: 90, render: (row) => statusTag(row.status) },
  { title: '时间', key: 'createTime', width: 170 },
  {
    title: '操作',
    key: 'actions',
    width: 250,
    render: (row) =>
      h('div', { style: 'display:flex;gap:4px;align-items:center;flex-wrap:wrap' }, [
        row.status !== 1
          ? h(NButton, { size: 'tiny', quaternary: true, type: 'success', onClick: () => changeStatus(row, 1) }, { default: () => '通过' })
          : null,
        row.status !== 2
          ? h(NButton, { size: 'tiny', quaternary: true, type: 'warning', onClick: () => changeStatus(row, 2) }, { default: () => '拒绝' })
          : null,
        h(NButton, { size: 'tiny', quaternary: true, type: 'info', onClick: () => openReply(row) },
          { default: () => (row.replyContent ? '编辑回复' : '回复') }),
        h(NPopconfirm, { onPositiveClick: () => remove(row) }, {
          trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'error' }, { default: () => '删除' }),
          default: () => '删除后不可恢复，确定删除这条留言？',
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
.reply-quote {
  margin-bottom: 14px;
  padding: 10px 12px;
  border-left: 2px solid var(--a-primary);
  background: var(--a-panel-2);
  font-size: 12px;
}
.reply-quote strong {
  display: block;
  margin-bottom: 4px;
  color: var(--a-text);
}
.reply-quote p {
  margin: 0;
  line-height: 1.7;
  color: var(--a-text-2);
  white-space: pre-wrap;
  word-break: break-word;
}
.modal-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.modal-footer-right {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
}
</style>
