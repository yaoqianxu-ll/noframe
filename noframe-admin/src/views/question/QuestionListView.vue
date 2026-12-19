<template>
  <div>
    <h1 class="page-title">提问箱</h1>
    <p class="page-desc">回答访客提问（回答即公开），或通过 / 拒绝、删除提问。</p>

    <n-card>
      <div class="toolbar">
        <n-input
          v-model:value="filters.keyword"
          placeholder="搜索提问内容 / 昵称"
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
        <span class="total">共 {{ pagination.itemCount }} 条提问</span>
      </div>

      <n-data-table
        remote
        :columns="columns"
        :data="rows"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        :scroll-x="1240"
        :row-key="(row: AdminQuestionVO) => row.id"
        style="margin-top: 16px"
      />
    </n-card>

    <n-modal
      v-model:show="answerOpen"
      preset="card"
      :title="answerTarget?.answerContent ? '编辑回答' : '回答问题'"
      style="width: 560px"
    >
      <div v-if="answerTarget" class="answer-quote">
        <strong>{{ answerTarget.nickname || '匿名访客' }}</strong>
        <p>{{ answerTarget.content }}</p>
      </div>
      <n-input
        v-model:value="answerContent"
        type="textarea"
        :maxlength="1000"
        show-count
        :rows="4"
        placeholder="写下站长回答…"
      />
      <template #footer>
        <div class="modal-footer">
          <n-button @click="answerOpen = false">取消</n-button>
          <n-button
            type="primary"
            :loading="answering"
            :disabled="!answerContent.trim()"
            @click="submitAnswer"
          >
            保存并公开
          </n-button>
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
  answerQuestion,
  deleteQuestion,
  pageQuestions,
  updateQuestionStatus,
  type AdminQuestionVO,
} from '@/api/questions'

const route = useRoute()
const message = useMessage()
const loading = ref(false)
const rows = ref<AdminQuestionVO[]>([])
const queryStatus = Number(route.query.status)
const filters = reactive<{ status: number | null; keyword: string }>({
  status: route.query.status !== undefined && route.query.status !== '' && !Number.isNaN(queryStatus)
    ? queryStatus
    : null,
  keyword: '',
})

const statusOptions = [
  { label: '待回答', value: 0 },
  { label: '已公开', value: 1 },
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

const answerOpen = ref(false)
const answering = ref(false)
const answerTarget = ref<AdminQuestionVO | null>(null)
const answerContent = ref('')

async function load(page?: number) {
  if (page) pagination.page = page
  loading.value = true
  try {
    const data = await pageQuestions({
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

async function changeStatus(row: AdminQuestionVO, status: number) {
  try {
    await updateQuestionStatus(row.id, status)
    message.success(status === 1 ? '提问已通过' : '提问已拒绝')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

function openAnswer(row: AdminQuestionVO) {
  answerTarget.value = row
  answerContent.value = row.answerContent || ''
  answerOpen.value = true
}

async function submitAnswer() {
  if (!answerTarget.value || !answerContent.value.trim()) return
  answering.value = true
  try {
    await answerQuestion(answerTarget.value.id, answerContent.value.trim())
    message.success('回答已保存并公开')
    answerOpen.value = false
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    answering.value = false
  }
}

async function remove(row: AdminQuestionVO) {
  try {
    await deleteQuestion(row.id)
    message.success('提问已删除')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

function statusTag(status: number) {
  if (status === 1) return h(NTag, { size: 'small', bordered: false, type: 'success' }, { default: () => '已公开' })
  if (status === 2) return h(NTag, { size: 'small', bordered: false, type: 'error' }, { default: () => '已拒绝' })
  return h(NTag, { size: 'small', bordered: false, type: 'warning' }, { default: () => '待回答' })
}

const columns: DataTableColumns<AdminQuestionVO> = [
  { title: 'ID', key: 'id', width: 64 },
  {
    title: '提问者',
    key: 'user',
    width: 170,
    render: (row) =>
      h('div', { style: 'display:flex;flex-direction:column;gap:2px;min-width:0' }, [
        h('span', { style: 'font-size:13px;color:var(--a-text-2);overflow:hidden;text-overflow:ellipsis;white-space:nowrap' },
          row.nickname || '匿名访客'),
        h('span', { style: 'font-size:11px;color:var(--a-muted);overflow:hidden;text-overflow:ellipsis;white-space:nowrap' },
          row.email || (row.userId ? `#${row.userId}` : '匿名')),
      ]),
  },
  {
    title: '提问内容',
    key: 'content',
    minWidth: 240,
    render: (row) =>
      h('div', { style: 'font-size:12px;line-height:1.7;color:var(--a-text-2);white-space:pre-wrap;word-break:break-word' },
        row.content),
  },
  {
    title: '站长回答',
    key: 'answerContent',
    minWidth: 220,
    render: (row) =>
      row.answerContent
        ? h('div', { style: 'display:flex;flex-direction:column;gap:4px' }, [
            h('div', { style: 'font-size:12px;line-height:1.7;color:var(--a-text-2);white-space:pre-wrap;word-break:break-word' },
              row.answerContent),
            row.answerTime
              ? h('span', { style: 'font-size:11px;color:var(--a-muted-2)' }, row.answerTime)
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
        h(NButton, { size: 'tiny', quaternary: true, type: 'info', onClick: () => openAnswer(row) },
          { default: () => (row.answerContent ? '编辑回答' : '回答') }),
        row.status !== 1
          ? h(NButton, { size: 'tiny', quaternary: true, type: 'success', onClick: () => changeStatus(row, 1) }, { default: () => '通过' })
          : null,
        row.status !== 2
          ? h(NButton, { size: 'tiny', quaternary: true, type: 'warning', onClick: () => changeStatus(row, 2) }, { default: () => '拒绝' })
          : null,
        h(NPopconfirm, { onPositiveClick: () => remove(row) }, {
          trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'error' }, { default: () => '删除' }),
          default: () => '删除后不可恢复，确定删除这条提问？',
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
.answer-quote {
  margin-bottom: 14px;
  padding: 10px 12px;
  border-left: 2px solid var(--a-primary);
  background: var(--a-panel-2);
  font-size: 12px;
}
.answer-quote strong {
  display: block;
  margin-bottom: 4px;
  color: var(--a-text);
}
.answer-quote p {
  margin: 0;
  line-height: 1.7;
  color: var(--a-text-2);
  white-space: pre-wrap;
  word-break: break-word;
}
.modal-footer {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
}
</style>
