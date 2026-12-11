<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">通知管理</h1>
        <p class="page-desc">发布系统通知与公告，所有正常用户会在通知中心收到，并在在线时实时推送。</p>
      </div>
      <n-button type="primary" @click="openCreate">发布通知 / 公告</n-button>
    </div>

    <n-card>
      <div class="toolbar">
        <n-input
          v-model:value="keyword"
          placeholder="搜索标题"
          clearable
          style="width: 240px"
          @keyup.enter="load(1)"
          @clear="load(1)"
        />
        <n-select
          v-model:value="status"
          :options="statusOptions"
          placeholder="全部状态"
          clearable
          style="width: 150px"
          @update:value="load(1)"
        />
        <n-button type="primary" ghost @click="load(1)">查询</n-button>
        <span class="total">共 {{ pagination.itemCount }} 条</span>
      </div>

      <n-data-table
        remote
        :columns="columns"
        :data="rows"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        :row-key="(row: NoticeVO) => row.id"
        style="margin-top: 16px"
      />
    </n-card>

    <n-modal
      v-model:show="editOpen"
      preset="card"
      :title="editingId ? '编辑通知' : '新建通知'"
      style="width: 620px"
    >
      <n-form label-placement="top">
        <n-form-item label="标题">
          <n-input v-model:value="form.title" maxlength="200" show-count placeholder="例如：NOFRAME 新增协作创作功能" />
        </n-form-item>
        <n-form-item label="类型">
          <n-select v-model:value="form.type" :options="typeOptions" />
        </n-form-item>
        <n-form-item label="正文（支持 Markdown）">
          <n-input
            v-model:value="form.content"
            type="textarea"
            :autosize="{ minRows: 6, maxRows: 14 }"
            placeholder="通知内容…"
          />
        </n-form-item>
      </n-form>
      <template #footer>
        <div class="modal-actions">
          <n-button @click="editOpen = false">取消</n-button>
          <n-button type="primary" :loading="saving" @click="save(false)">保存草稿</n-button>
          <n-button type="primary" ghost :loading="saving" @click="save(true)">保存并发布</n-button>
        </div>
      </template>
    </n-modal>

    <n-drawer v-model:show="previewOpen" :width="560" placement="right">
      <n-drawer-content v-if="previewNotice" closable :title="previewNotice.title">
        <div class="preview-meta">
          <n-tag size="tiny" :type="typeTag(previewNotice.type)" :bordered="false">{{ typeLabel(previewNotice.type) }}</n-tag>
          <n-tag size="tiny" :type="statusTag(previewNotice.status)" :bordered="false">{{ statusLabel(previewNotice.status) }}</n-tag>
          <span>{{ previewNotice.publishTime || previewNotice.createTime }}</span>
        </div>
        <div class="preview-content">
          <MdPreview :model-value="previewNotice.content || ''" preview-theme="github" :theme="theme.isDark ? 'dark' : 'light'" />
        </div>
      </n-drawer-content>
    </n-drawer>
  </div>
</template>

<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NDrawer,
  NDrawerContent,
  NForm,
  NFormItem,
  NInput,
  NModal,
  NPopconfirm,
  NSelect,
  NTag,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import { MdPreview } from 'md-editor-v3'
import 'md-editor-v3/lib/preview.css'
import {
  createNotice,
  deleteNotice,
  pageNotices,
  publishNotice,
  updateNotice,
  withdrawNotice,
  type NoticePayload,
  type NoticeVO,
} from '@/api/reviews'
import { useAdminThemeStore } from '@/stores/theme'

const message = useMessage()
const theme = useAdminThemeStore()

const rows = ref<NoticeVO[]>([])
const loading = ref(false)
const keyword = ref('')
const status = ref<number | null>(null)

const statusOptions = [
  { label: '草稿', value: 0 },
  { label: '已发布', value: 1 },
  { label: '已撤回', value: 2 },
]
const typeOptions = [
  { label: '通知', value: 'NOTICE' },
  { label: '公告', value: 'ANNOUNCEMENT' },
  { label: '活动', value: 'ACTIVITY' },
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

const editOpen = ref(false)
const editingId = ref<number | null>(null)
const saving = ref(false)
const form = reactive<NoticePayload>({ title: '', content: '', type: 'NOTICE' })
const previewOpen = ref(false)
const previewNotice = ref<NoticeVO | null>(null)

function typeLabel(type: string) {
  if (type === 'ANNOUNCEMENT') return '公告'
  if (type === 'ACTIVITY') return '活动'
  return '通知'
}

function typeTag(type: string) {
  if (type === 'ANNOUNCEMENT') return 'success'
  if (type === 'ACTIVITY') return 'warning'
  return 'info'
}

function statusLabel(value: number) {
  if (value === 1) return '已发布'
  if (value === 2) return '已撤回'
  return '草稿'
}

function statusTag(value: number) {
  if (value === 1) return 'success'
  if (value === 2) return 'warning'
  return 'default'
}

async function load(page?: number) {
  if (page) pagination.page = page
  loading.value = true
  try {
    const data = await pageNotices({
      page: pagination.page,
      pageSize: pagination.pageSize,
      status: status.value,
      keyword: keyword.value || undefined,
    })
    rows.value = data.records
    pagination.itemCount = data.total
  } catch (error) {
    message.error((error as Error).message)
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  form.title = ''
  form.content = ''
  form.type = 'NOTICE'
  editOpen.value = true
}

function openEdit(row: NoticeVO) {
  editingId.value = row.id
  form.title = row.title
  form.content = row.content || ''
  form.type = row.type
  editOpen.value = true
}

async function save(publish: boolean) {
  if (!form.title.trim()) {
    message.warning('请填写标题')
    return
  }
  saving.value = true
  try {
    const payload = { ...form, title: form.title.trim(), status: 0 }
    const notice = editingId.value
      ? await updateNotice(editingId.value, payload)
      : await createNotice(payload)
    if (publish) {
      await publishNotice(notice.id)
    }
    message.success(publish ? '已发布并通知全部用户' : '草稿已保存')
    editOpen.value = false
    await load()
  } catch (error) {
    message.error((error as Error).message)
  } finally {
    saving.value = false
  }
}

async function doPublish(row: NoticeVO) {
  try {
    await publishNotice(row.id)
    message.success('已发布并通知全部用户')
    await load()
  } catch (error) {
    message.error((error as Error).message)
  }
}

async function doWithdraw(row: NoticeVO) {
  try {
    await withdrawNotice(row.id)
    message.success('已撤回')
    await load()
  } catch (error) {
    message.error((error as Error).message)
  }
}

async function remove(row: NoticeVO) {
  try {
    await deleteNotice(row.id)
    message.success('已删除')
    await load()
  } catch (error) {
    message.error((error as Error).message)
  }
}

const columns: DataTableColumns<NoticeVO> = [
  { title: 'ID', key: 'id', width: 64 },
  {
    title: '标题',
    key: 'title',
    minWidth: 260,
    render: (row) =>
      h('div', {}, [
        h('div', { style: 'font-size:13px;color:var(--a-text)' }, row.title),
        h('div', { style: 'font-size:11px;color:var(--a-muted-2);margin-top:2px' },
          (row.content || '').replace(/[#*`>\-]/g, '').slice(0, 60) || '暂无正文'),
      ]),
  },
  {
    title: '类型',
    key: 'type',
    width: 90,
    render: (row) => h(NTag, { size: 'tiny', bordered: false, type: typeTag(row.type) }, { default: () => typeLabel(row.type) }),
  },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render: (row) => h(NTag, { size: 'tiny', bordered: false, type: statusTag(row.status) }, { default: () => statusLabel(row.status) }),
  },
  { title: '发布时间', key: 'publishTime', width: 170, render: (row) => row.publishTime || '—' },
  { title: '创建时间', key: 'createTime', width: 170 },
  {
    title: '操作',
    key: 'actions',
    width: 240,
    render: (row) =>
      h('div', { style: 'display:flex;gap:4px;align-items:center;flex-wrap:wrap' }, [
        h(NButton, { size: 'tiny', quaternary: true, onClick: () => { previewNotice.value = row; previewOpen.value = true } }, { default: () => '预览' }),
        row.status === 0
          ? h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => openEdit(row) }, { default: () => '编辑' })
          : null,
        row.status === 0
          ? h(NPopconfirm, { onPositiveClick: () => doPublish(row) }, {
              trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'success' }, { default: () => '发布' }),
              default: () => '发布后会立即通知全部用户，确定？',
            })
          : row.status === 1
            ? h(NPopconfirm, { onPositiveClick: () => doWithdraw(row) }, {
                trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'warning' }, { default: () => '撤回' }),
                default: () => '撤回后已送达的通知仍会保留，确定？',
              })
            : null,
        row.status === 0
          ? h(NPopconfirm, { onPositiveClick: () => remove(row) }, {
              trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'error' }, { default: () => '删除' }),
              default: () => '删除后不可恢复，确定？',
            })
          : null,
      ].filter(Boolean)),
  },
]

onMounted(() => load())
</script>

<style scoped>
.head-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.total {
  margin-left: auto;
  font-size: 12px;
  color: var(--a-muted);
}
.preview-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--a-border-soft);
  font-size: 12px;
  color: var(--a-muted);
}
.preview-content {
  padding-top: 12px;
}
.preview-content :deep(.md-editor-preview-wrapper) {
  padding: 0;
}
.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
