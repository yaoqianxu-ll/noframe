<template>
  <div>
    <h1 class="page-title">友链管理</h1>
    <p class="page-desc">审核访客提交的友链申请，编辑站点信息或删除友链。</p>

    <n-card>
      <div class="toolbar">
        <n-input
          v-model:value="filters.keyword"
          placeholder="搜索站点名称 / 地址"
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
        <span class="total">共 {{ pagination.itemCount }} 条友链</span>
      </div>

      <n-data-table
        remote
        :columns="columns"
        :data="rows"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        :row-key="(row: AdminFriendLinkVO) => row.id"
        style="margin-top: 16px"
      />
    </n-card>

    <n-modal
      v-model:show="editOpen"
      preset="card"
      title="编辑友链"
      style="width: 560px"
    >
      <n-form :model="form" label-placement="top">
        <n-form-item label="站点名称">
          <n-input v-model:value="form.name" :maxlength="64" placeholder="站点名称" />
        </n-form-item>
        <n-form-item label="站点地址">
          <n-input v-model:value="form.url" :maxlength="500" placeholder="https://example.com" />
        </n-form-item>
        <n-form-item label="头像 / Logo 地址">
          <n-input v-model:value="form.avatar" :maxlength="500" placeholder="https://example.com/logo.png" />
        </n-form-item>
        <n-form-item label="站点简介">
          <n-input
            v-model:value="form.description"
            type="textarea"
            :maxlength="255"
            :rows="3"
            show-count
            placeholder="一句话介绍这个站点…"
          />
        </n-form-item>
        <div class="form-row">
          <n-form-item label="排序值" style="flex: 1">
            <n-input-number v-model:value="form.sort" :min="0" style="width: 100%" />
          </n-form-item>
          <n-form-item label="状态" style="flex: 1">
            <n-select v-model:value="form.status" :options="statusOptions" placeholder="选择状态" />
          </n-form-item>
        </div>
      </n-form>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="editOpen = false">取消</n-button>
          <n-button type="primary" :loading="saving" @click="submitEdit">保存</n-button>
        </div>
      </template>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  NAvatar,
  NButton,
  NCard,
  NDataTable,
  NForm,
  NFormItem,
  NInput,
  NInputNumber,
  NModal,
  NPopconfirm,
  NSelect,
  NTag,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import {
  deleteFriendLink,
  pageFriendLinks,
  updateFriendLink,
  updateFriendLinkStatus,
  type AdminFriendLinkVO,
} from '@/api/friendlinks'

const route = useRoute()
const message = useMessage()
const loading = ref(false)
const rows = ref<AdminFriendLinkVO[]>([])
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

const editOpen = ref(false)
const saving = ref(false)
const editTarget = ref<AdminFriendLinkVO | null>(null)
const form = reactive({
  name: '',
  url: '',
  avatar: '',
  description: '',
  sort: 0,
  status: 0,
})

async function load(page?: number) {
  if (page) pagination.page = page
  loading.value = true
  try {
    const data = await pageFriendLinks({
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

async function changeStatus(row: AdminFriendLinkVO, status: number) {
  try {
    await updateFriendLinkStatus(row.id, status)
    message.success(status === 1 ? '友链已通过' : '友链已拒绝')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

function openEdit(row: AdminFriendLinkVO) {
  editTarget.value = row
  form.name = row.name
  form.url = row.url
  form.avatar = row.avatar || ''
  form.description = row.description || ''
  form.sort = row.sort ?? 0
  form.status = row.status
  editOpen.value = true
}

async function submitEdit() {
  if (!editTarget.value) return
  if (!form.name.trim() || !form.url.trim()) {
    message.error('站点名称与地址不能为空')
    return
  }
  saving.value = true
  try {
    await updateFriendLink(editTarget.value.id, {
      name: form.name.trim(),
      url: form.url.trim(),
      avatar: form.avatar.trim(),
      description: form.description.trim(),
      sort: form.sort,
      status: form.status,
    })
    message.success('友链已保存')
    editOpen.value = false
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

async function remove(row: AdminFriendLinkVO) {
  try {
    await deleteFriendLink(row.id)
    message.success('友链已删除')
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

function avatarCell(row: AdminFriendLinkVO) {
  if (row.avatar) {
    return h(NAvatar, { src: row.avatar, round: true, size: 'small' })
  }
  const letter = (row.name || '#').slice(0, 1).toUpperCase()
  return h(NAvatar, { round: true, size: 'small', style: 'font-size:12px' }, { default: () => letter })
}

const columns: DataTableColumns<AdminFriendLinkVO> = [
  { title: 'ID', key: 'id', width: 64 },
  {
    title: '站点',
    key: 'name',
    minWidth: 200,
    render: (row) =>
      h('div', { style: 'display:flex;flex-direction:column;gap:2px;min-width:0' }, [
        h('span', { style: 'font-size:13px;color:var(--a-text);overflow:hidden;text-overflow:ellipsis;white-space:nowrap' },
          row.name),
        h('a', {
          href: row.url,
          target: '_blank',
          rel: 'noopener',
          style: 'font-size:11px;color:var(--a-primary);overflow:hidden;text-overflow:ellipsis;white-space:nowrap',
        }, row.url),
      ]),
  },
  { title: '头像', key: 'avatar', width: 72, render: (row) => avatarCell(row) },
  {
    title: '简介',
    key: 'description',
    minWidth: 200,
    render: (row) =>
      row.description
        ? h('div', { style: 'font-size:12px;line-height:1.7;color:var(--a-text-2);white-space:pre-wrap;word-break:break-word' },
            row.description)
        : h('span', { style: 'font-size:12px;color:var(--a-muted-3)' }, '—'),
  },
  { title: '申请人', key: 'applicantNickname', width: 130, render: (row) => row.applicantNickname || '匿名用户' },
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
        h(NButton, { size: 'tiny', quaternary: true, type: 'info', onClick: () => openEdit(row) },
          { default: () => '编辑' }),
        h(NPopconfirm, { onPositiveClick: () => remove(row) }, {
          trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'error' }, { default: () => '删除' }),
          default: () => '删除后不可恢复，确定删除这条友链？',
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
.form-row {
  display: flex;
  gap: 16px;
}
.modal-footer {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
}
</style>
