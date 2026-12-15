<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">笔记管理</h1>
        <p class="page-desc">沉淀开发过程中的知识笔记。</p>
      </div>
      <n-button type="primary" @click="openCreate">新增笔记</n-button>
    </div>

    <n-card>
      <div class="toolbar">
        <n-input
          v-model:value="filters.keyword"
          placeholder="搜索标题"
          clearable
          style="width: 220px"
          @keyup.enter="load(1)"
          @clear="load(1)"
        />
        <n-select
          v-model:value="filters.categoryId"
          :options="categoryOptions"
          placeholder="全部分类"
          clearable
          style="width: 160px"
          @update:value="load(1)"
        />
        <n-select
          v-model:value="filters.status"
          :options="[{ label: '草稿', value: 0 }, { label: '已发布', value: 1 }]"
          placeholder="全部状态"
          clearable
          style="width: 140px"
          @update:value="load(1)"
        />
        <n-button type="primary" ghost @click="load(1)">查询</n-button>
        <n-button :loading="rebuilding" @click="rebuildLinks">重建双链</n-button>
      </div>

      <n-data-table
        remote
        :columns="columns"
        :data="rows"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        :row-key="(row: NoteVO) => row.id"
        style="margin-top: 16px"
      />
    </n-card>

    <n-modal v-model:show="modalVisible" preset="card" :title="editingId ? '编辑笔记' : '新增笔记'" style="width: 1020px" :style="{ top: '4vh' }">
      <n-form label-placement="top">
        <div class="form-grid">
          <n-form-item label="标题" class="span-2">
            <n-input v-model:value="form.title" placeholder="笔记标题" />
          </n-form-item>
          <n-form-item label="Slug">
            <n-input v-model:value="form.slug" placeholder="留空自动生成" />
          </n-form-item>
          <n-form-item label="分类">
            <n-select v-model:value="form.categoryId" :options="categoryOptions" placeholder="选择笔记分类" clearable />
          </n-form-item>
          <n-form-item label="标签">
            <n-select v-model:value="form.tagIds" :options="tagOptions" multiple filterable placeholder="选择标签" />
          </n-form-item>
          <n-form-item label="发布">
            <n-switch :value="form.status === 1" @update:value="(v: boolean) => (form.status = v ? 1 : 0)" />
          </n-form-item>
          <n-form-item label="摘要" class="span-2">
            <n-input v-model:value="form.summary" type="textarea" :autosize="{ minRows: 2, maxRows: 3 }" maxlength="500" />
          </n-form-item>
          <n-form-item label="正文（Markdown）" class="span-2">
            <MarkdownEditor v-model="form.content" :height="380" />
            <template #feedback>
              支持双向链接：[[笔记 Slug]]、[[笔记 Slug#小节|显示文本]] 或 [[笔记标题]]
            </template>
          </n-form-item>
          <n-form-item label="SEO 标题">
            <n-input v-model:value="form.seoTitle" maxlength="200" />
          </n-form-item>
          <n-form-item label="SEO 关键词">
            <n-input v-model:value="form.seoKeywords" maxlength="255" />
          </n-form-item>
          <n-form-item label="SEO 描述" class="span-2">
            <n-input v-model:value="form.seoDescription" type="textarea" :autosize="{ minRows: 2, maxRows: 3 }" maxlength="500" />
          </n-form-item>
        </div>
      </n-form>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="modalVisible = false">取消</n-button>
          <n-button type="primary" :loading="saving" @click="save">保存</n-button>
        </div>
      </template>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NForm,
  NFormItem,
  NInput,
  NModal,
  NPopconfirm,
  NSelect,
  NSwitch,
  NTag,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import MarkdownEditor from '@/components/MarkdownEditor.vue'
import {
  createNote,
  deleteNote,
  getNote,
  listCategories,
  listTags,
  pageNotes,
  rebuildNoteLinks,
  updateNote,
  updateNoteStatus,
  type CategoryVO,
  type NotePayload,
  type NoteVO,
  type TagVO,
} from '@/api/content'

const message = useMessage()
const loading = ref(false)
const saving = ref(false)
const rebuilding = ref(false)
const rows = ref<NoteVO[]>([])
const categories = ref<CategoryVO[]>([])
const tags = ref<TagVO[]>([])
const filters = reactive<{ keyword: string; categoryId: number | null; status: number | null }>({
  keyword: '',
  categoryId: null,
  status: null,
})

const categoryOptions = computed(() => categories.value.map((category) => ({ label: category.name, value: category.id })))
const tagOptions = computed(() => tags.value.map((tag) => ({ label: tag.name, value: tag.id })))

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
    const data = await pageNotes({
      page: pagination.page,
      pageSize: pagination.pageSize,
      keyword: filters.keyword || undefined,
      categoryId: filters.categoryId,
      status: filters.status,
    })
    rows.value = data.records
    pagination.itemCount = data.total
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

const modalVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive<NotePayload>({
  title: '',
  slug: '',
  summary: '',
  content: '',
  categoryId: null,
  tagIds: [],
  status: 0,
  seoTitle: '',
  seoDescription: '',
  seoKeywords: '',
})

function resetForm() {
  Object.assign(form, {
    title: '',
    slug: '',
    summary: '',
    content: '',
    categoryId: null,
    tagIds: [],
    status: 0,
    seoTitle: '',
    seoDescription: '',
    seoKeywords: '',
  })
}

function openCreate() {
  editingId.value = null
  resetForm()
  modalVisible.value = true
}

async function openEdit(row: NoteVO) {
  editingId.value = row.id
  resetForm()
  Object.assign(form, {
    title: row.title,
    slug: row.slug,
    summary: row.summary,
    content: row.content || '',
    categoryId: row.categoryId ?? null,
    tagIds: (row.tags || []).map((tag) => tag.id),
    status: row.status,
    seoTitle: row.seoTitle,
    seoDescription: row.seoDescription,
    seoKeywords: row.seoKeywords,
  })
  try {
    const detail = await getNote(row.id)
    form.content = detail.content || ''
  } catch {
    // 保持列表数据
  }
  modalVisible.value = true
}

async function save() {
  if (!form.title.trim()) {
    message.error('请填写标题')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateNote(editingId.value, { ...form })
    } else {
      await createNote({ ...form })
    }
    message.success('笔记已保存')
    modalVisible.value = false
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: NoteVO, value: boolean) {
  try {
    await updateNoteStatus(row.id, value ? 1 : 0)
    row.status = value ? 1 : 0
    message.success('状态已更新')
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function remove(row: NoteVO) {
  try {
    await deleteNote(row.id)
    message.success('笔记已删除')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function rebuildLinks() {
  rebuilding.value = true
  try {
    const count = await rebuildNoteLinks()
    message.success(`已重建 ${count} 条双向链接`)
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    rebuilding.value = false
  }
}

const columns: DataTableColumns<NoteVO> = [
  { title: 'ID', key: 'id', width: 64 },
  {
    title: '笔记',
    key: 'title',
    minWidth: 220,
    render: (row) =>
      h('div', {}, [
        h('div', { style: 'font-size:13px;color:var(--a-text)' }, row.title),
        h('div', { style: 'font-size:11px;color:var(--a-muted-2)' }, `/${row.slug}`),
      ]),
  },
  { title: '分类', key: 'categoryName', width: 120, render: (row) => row.categoryName || '—' },
  {
    title: '标签',
    key: 'tags',
    width: 160,
    render: (row) =>
      h('div', { style: 'display:flex;gap:4px;flex-wrap:wrap' },
        (row.tags || []).map((tag) => h(NTag, { size: 'tiny', bordered: false }, { default: () => tag.name }))),
  },
  {
    title: '发布',
    key: 'status',
    width: 80,
    render: (row) =>
      h(NSwitch, { value: row.status === 1, size: 'small', 'onUpdate:value': (v: boolean) => toggleStatus(row, v) }),
  },
  { title: '浏览', key: 'viewCount', width: 80 },
  { title: '更新时间', key: 'updateTime', width: 170 },
  {
    title: '操作',
    key: 'actions',
    width: 140,
    render: (row) =>
      h('div', { style: 'display:flex;gap:4px' }, [
        h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => openEdit(row) }, { default: () => '编辑' }),
        h(NPopconfirm, { onPositiveClick: () => remove(row) }, {
          trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'error' }, { default: () => '删除' }),
          default: () => '确定删除该笔记？',
        }),
      ]),
  },
]

onMounted(async () => {
  try {
    const [categoryList, tagList] = await Promise.all([listCategories('NOTE'), listTags()])
    categories.value = categoryList
    tags.value = tagList
  } catch {
    // 忽略
  }
  await load()
})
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
}
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 18px;
}
.span-2 {
  grid-column: span 2;
}
.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
