<template>
  <div>
    <h1 class="page-title">文件管理</h1>
    <p class="page-desc">管理上传到 OSS 的文件资源，删除前会自动检查业务引用。</p>

    <n-card>
      <div class="toolbar">
        <n-select
          v-model:value="filters.category"
          :options="categoryOptions"
          placeholder="全部分类"
          clearable
          style="width: 150px"
          @update:value="load(1)"
        />
        <n-input
          v-model:value="filters.keyword"
          placeholder="搜索文件名"
          clearable
          style="width: 220px"
          @keyup.enter="load(1)"
          @clear="load(1)"
        />
        <n-button type="primary" ghost @click="load(1)">查询</n-button>
        <div class="toolbar-right">
          <n-select v-model:value="uploadCategory" :options="uploadCategoryOptions" style="width: 150px" size="small" />
          <n-button type="primary" :loading="uploading" @click="pickFile">
            {{ uploading ? '上传中…' : '上传文件' }}
          </n-button>
          <input ref="fileInput" type="file" class="hidden-input" @change="handleFileChange" />
        </div>
      </div>

      <n-data-table
        remote
        :columns="columns"
        :data="rows"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        style="margin-top: 16px"
      />
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NImage,
  NInput,
  NPopconfirm,
  NSelect,
  NTag,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import { deleteFile, pageFiles, uploadFile, type FileVO } from '@/api/files'

const message = useMessage()
const loading = ref(false)
const uploading = ref(false)
const rows = ref<FileVO[]>([])
const fileInput = ref<HTMLInputElement | null>(null)
const uploadCategory = ref('attachments')

const filters = reactive<{ category: string | null; keyword: string }>({ category: null, keyword: '' })

const categoryOptions = [
  { label: 'Logo', value: 'logo' },
  { label: '头像', value: 'avatar' },
  { label: 'Banner', value: 'banner' },
  { label: '文章', value: 'article' },
  { label: '作品', value: 'project' },
  { label: '实验室', value: 'laboratory' },
  { label: '笔记', value: 'notes' },
  { label: '附件', value: 'attachments' },
]
const uploadCategoryOptions = categoryOptions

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
    const data = await pageFiles({
      page: pagination.page,
      pageSize: pagination.pageSize,
      category: filters.category || undefined,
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

function pickFile() {
  fileInput.value?.click()
}

async function handleFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (file.size > 20 * 1024 * 1024) {
    message.error('文件大小不能超过 20MB')
    return
  }
  uploading.value = true
  try {
    await uploadFile(file, uploadCategory.value, 'file-manager')
    message.success('上传成功')
    await load(1)
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    uploading.value = false
  }
}

async function removeFile(row: FileVO) {
  try {
    await deleteFile(row.id)
    message.success('文件已删除')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

function formatSize(size: number) {
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(2)} MB`
}

const columns: DataTableColumns<FileVO> = [
  {
    title: '预览',
    key: 'url',
    width: 84,
    render: (row) =>
      row.fileType?.startsWith('image/')
        ? h(NImage, { src: row.url, width: 48, height: 48, objectFit: 'cover', style: 'border-radius:8px' })
        : h('div', { style: 'width:48px;height:48px;border-radius:8px;background:var(--a-border-soft);display:grid;place-items:center;font-size:10px;color:var(--a-muted)' }, 'FILE'),
  },
  { title: '文件名', key: 'fileName', ellipsis: { tooltip: true } },
  {
    title: '分类',
    key: 'category',
    width: 100,
    render: (row) => h(NTag, { size: 'small', bordered: false }, { default: () => row.category }),
  },
  { title: '大小', key: 'fileSize', width: 100, render: (row) => formatSize(row.fileSize) },
  { title: '业务', key: 'business', width: 120, render: (row) => row.business || '—' },
  { title: '上传时间', key: 'createTime', width: 170 },
  { title: '公开地址', key: 'url', width: 90, render: (row) => h('a', { href: row.url, target: '_blank', style: 'color:var(--a-primary);font-size:12px' }, '打开') },
  {
    title: '操作',
    key: 'actions',
    width: 90,
    render: (row) =>
      h(NPopconfirm, { onPositiveClick: () => removeFile(row) }, {
        trigger: () => h(NButton, { size: 'small', quaternary: true, type: 'error' }, { default: () => '删除' }),
        default: () => '确定删除该文件？删除前会检查引用。',
      }),
  },
]

onMounted(() => load())
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.toolbar-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
}
.hidden-input {
  display: none;
}
</style>
