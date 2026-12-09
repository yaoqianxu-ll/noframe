<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">作品管理</h1>
        <p class="page-desc">管理个人项目、技术栈与精选展示。</p>
      </div>
      <n-button type="primary" @click="openCreate">新增作品</n-button>
    </div>

    <n-card>
      <div class="toolbar">
        <n-input
          v-model:value="filters.keyword"
          placeholder="搜索项目名称"
          clearable
          style="width: 220px"
          @keyup.enter="load(1)"
          @clear="load(1)"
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
      </div>

      <n-data-table
        remote
        :columns="columns"
        :data="rows"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        :row-key="(row: ProjectVO) => row.id"
        style="margin-top: 16px"
      />
    </n-card>

    <n-modal v-model:show="modalVisible" preset="card" :title="editingId ? '编辑作品' : '新增作品'" style="width: 780px">
      <n-form label-placement="top">
        <div class="form-grid">
          <n-form-item label="项目名称" class="span-2">
            <n-input v-model:value="form.title" placeholder="项目名称" />
          </n-form-item>
          <n-form-item label="Slug">
            <n-input v-model:value="form.slug" placeholder="留空自动生成" />
          </n-form-item>
          <n-form-item label="排序">
            <n-input-number v-model:value="form.sort" :min="0" style="width: 100%" />
          </n-form-item>
          <n-form-item label="简介" class="span-2">
            <n-input v-model:value="form.summary" type="textarea" :autosize="{ minRows: 2, maxRows: 3 }" maxlength="500" />
          </n-form-item>
          <n-form-item label="封面" class="span-2">
            <ImageUploader v-model="form.cover" category="project" business="project-cover" />
          </n-form-item>
          <n-form-item label="技术栈" class="span-2">
            <n-dynamic-tags v-model:value="form.techStack" />
          </n-form-item>
          <n-form-item label="标签">
            <n-select v-model:value="form.tagIds" :options="tagOptions" multiple filterable placeholder="选择标签" />
          </n-form-item>
          <n-form-item label="状态 / 精选">
            <div class="inline-switches">
              <n-switch :value="form.status === 1" @update:value="(v: boolean) => (form.status = v ? 1 : 0)" />
              <span>发布</span>
              <n-switch :value="form.isFeatured === 1" @update:value="(v: boolean) => (form.isFeatured = v ? 1 : 0)" />
              <span>精选</span>
            </div>
          </n-form-item>
          <n-form-item label="GitHub 地址">
            <n-input v-model:value="form.githubUrl" placeholder="https://github.com/..." />
          </n-form-item>
          <n-form-item label="演示地址">
            <n-input v-model:value="form.demoUrl" placeholder="https://..." />
          </n-form-item>
          <n-form-item label="项目介绍（Markdown）" class="span-2">
            <n-input v-model:value="form.content" type="textarea" :autosize="{ minRows: 8, maxRows: 16 }" placeholder="支持 Markdown" />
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
  NDynamicTags,
  NForm,
  NFormItem,
  NImage,
  NInput,
  NInputNumber,
  NModal,
  NPopconfirm,
  NSelect,
  NSwitch,
  NTag,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import ImageUploader from '@/components/ImageUploader.vue'
import {
  createProject,
  deleteProject,
  getProject,
  listTags,
  pageProjects,
  updateProject,
  updateProjectStatus,
  type ProjectPayload,
  type ProjectVO,
  type TagVO,
} from '@/api/content'

const message = useMessage()
const loading = ref(false)
const saving = ref(false)
const rows = ref<ProjectVO[]>([])
const tags = ref<TagVO[]>([])
const filters = reactive<{ keyword: string; status: number | null }>({ keyword: '', status: null })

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
    const data = await pageProjects({
      page: pagination.page,
      pageSize: pagination.pageSize,
      keyword: filters.keyword || undefined,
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

const form = reactive<ProjectPayload>({
  title: '',
  slug: '',
  summary: '',
  cover: '',
  content: '',
  techStack: [],
  githubUrl: '',
  demoUrl: '',
  status: 0,
  isFeatured: 0,
  sort: 0,
  tagIds: [],
})

function resetForm() {
  Object.assign(form, {
    title: '',
    slug: '',
    summary: '',
    cover: '',
    content: '',
    techStack: [],
    githubUrl: '',
    demoUrl: '',
    status: 0,
    isFeatured: 0,
    sort: 0,
    tagIds: [],
  })
}

function openCreate() {
  editingId.value = null
  resetForm()
  modalVisible.value = true
}

async function openEdit(row: ProjectVO) {
  editingId.value = row.id
  resetForm()
  Object.assign(form, {
    title: row.title,
    slug: row.slug,
    summary: row.summary,
    cover: row.cover,
    content: row.content || '',
    techStack: row.techStack || [],
    githubUrl: row.githubUrl,
    demoUrl: row.demoUrl,
    status: row.status,
    isFeatured: row.isFeatured,
    sort: row.sort,
    tagIds: (row.tags || []).map((tag) => tag.id),
  })
  // 列表接口不含正文，单独获取详情
  try {
    const detail = await getProject(row.id)
    form.content = detail.content || ''
  } catch {
    // 保持列表数据
  }
  modalVisible.value = true
}

async function save() {
  if (!form.title.trim()) {
    message.error('请填写项目名称')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateProject(editingId.value, { ...form })
    } else {
      await createProject({ ...form })
    }
    message.success('作品已保存')
    modalVisible.value = false
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: ProjectVO, value: boolean) {
  try {
    await updateProjectStatus(row.id, value ? 1 : 0)
    row.status = value ? 1 : 0
    message.success('状态已更新')
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function remove(row: ProjectVO) {
  try {
    await deleteProject(row.id)
    message.success('作品已删除')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

const columns: DataTableColumns<ProjectVO> = [
  { title: 'ID', key: 'id', width: 64 },
  {
    title: '封面',
    key: 'cover',
    width: 90,
    render: (row) =>
      row.cover
        ? h(NImage, { src: row.cover, width: 60, height: 40, objectFit: 'cover', style: 'border-radius:6px' })
        : h('div', { style: 'width:60px;height:40px;border-radius:6px;background:var(--a-border-soft)' }),
  },
  {
    title: '项目',
    key: 'title',
    minWidth: 200,
    render: (row) =>
      h('div', {}, [
        h('div', { style: 'font-size:13px;color:var(--a-text);display:flex;gap:6px;align-items:center' }, [
          row.title,
          row.isFeatured ? h(NTag, { size: 'tiny', bordered: false, type: 'warning' }, { default: () => '精选' }) : null,
        ].filter(Boolean)),
        h('div', { style: 'font-size:11px;color:var(--a-muted-2)' }, `/${row.slug}`),
      ]),
  },
  {
    title: '技术栈',
    key: 'techStack',
    width: 200,
    render: (row) => h('div', { style: 'display:flex;gap:4px;flex-wrap:wrap' },
      (row.techStack || []).slice(0, 4).map((tech) => h(NTag, { size: 'tiny', bordered: false }, { default: () => tech }))),
  },
  { title: '排序', key: 'sort', width: 70 },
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
          default: () => '确定删除该作品？',
        }),
      ]),
  },
]

onMounted(async () => {
  try {
    tags.value = await listTags()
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
.inline-switches {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: var(--a-text-2);
}
.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
