<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">实验室管理</h1>
        <p class="page-desc">管理技术实验与创意 Demo。</p>
      </div>
      <n-button type="primary" @click="openCreate">新增实验</n-button>
    </div>

    <n-card>
      <div class="toolbar">
        <n-input
          v-model:value="filters.keyword"
          placeholder="搜索实验名称"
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
        :row-key="(row: LabVO) => row.id"
        style="margin-top: 16px"
      />
    </n-card>

    <n-modal v-model:show="modalVisible" preset="card" :title="editingId ? '编辑实验' : '新增实验'" style="width: 760px">
      <n-form label-placement="top">
        <div class="form-grid">
          <n-form-item label="实验名称" class="span-2">
            <n-input v-model:value="form.title" placeholder="实验名称" />
          </n-form-item>
          <n-form-item label="Slug">
            <n-input v-model:value="form.slug" placeholder="留空自动生成" />
          </n-form-item>
          <n-form-item label="实验分类">
            <n-input v-model:value="form.category" placeholder="例如：Canvas 动画" />
          </n-form-item>
          <n-form-item label="简介" class="span-2">
            <n-input v-model:value="form.summary" type="textarea" :autosize="{ minRows: 2, maxRows: 3 }" maxlength="500" />
          </n-form-item>
          <n-form-item label="预览图" class="span-2">
            <ImageUploader v-model="form.cover" category="laboratory" business="lab-cover" />
          </n-form-item>
          <n-form-item label="技术栈" class="span-2">
            <n-dynamic-tags v-model:value="form.techStack" />
          </n-form-item>
          <n-form-item label="演示地址">
            <n-input v-model:value="form.demoUrl" placeholder="https://..." />
          </n-form-item>
          <n-form-item label="排序">
            <n-input-number v-model:value="form.sort" :min="0" style="width: 100%" />
          </n-form-item>
          <n-form-item label="状态">
            <n-switch :value="form.status === 1" @update:value="(v: boolean) => (form.status = v ? 1 : 0)" />
          </n-form-item>
          <n-form-item label="技术说明（Markdown）" class="span-2">
            <n-input v-model:value="form.content" type="textarea" :autosize="{ minRows: 8, maxRows: 16 }" />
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
import { h, onMounted, reactive, ref } from 'vue'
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
  NSwitch,
  NTag,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import ImageUploader from '@/components/ImageUploader.vue'
import {
  createLab,
  deleteLab,
  getLab,
  pageLabs,
  updateLab,
  updateLabStatus,
  type LabPayload,
  type LabVO,
} from '@/api/content'

const message = useMessage()
const loading = ref(false)
const saving = ref(false)
const rows = ref<LabVO[]>([])
const filters = reactive<{ keyword: string; status: number | null }>({ keyword: '', status: null })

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
    const data = await pageLabs({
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
const form = reactive<LabPayload>({
  title: '',
  slug: '',
  summary: '',
  cover: '',
  content: '',
  category: '',
  techStack: [],
  demoUrl: '',
  status: 0,
  sort: 0,
})

function resetForm() {
  Object.assign(form, {
    title: '',
    slug: '',
    summary: '',
    cover: '',
    content: '',
    category: '',
    techStack: [],
    demoUrl: '',
    status: 0,
    sort: 0,
  })
}

function openCreate() {
  editingId.value = null
  resetForm()
  modalVisible.value = true
}

async function openEdit(row: LabVO) {
  editingId.value = row.id
  resetForm()
  Object.assign(form, {
    title: row.title,
    slug: row.slug,
    summary: row.summary,
    cover: row.cover,
    content: row.content || '',
    category: row.category,
    techStack: row.techStack || [],
    demoUrl: row.demoUrl,
    status: row.status,
    sort: row.sort,
  })
  try {
    const detail = await getLab(row.id)
    form.content = detail.content || ''
  } catch {
    // 保持列表数据
  }
  modalVisible.value = true
}

async function save() {
  if (!form.title.trim()) {
    message.error('请填写实验名称')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateLab(editingId.value, { ...form })
    } else {
      await createLab({ ...form })
    }
    message.success('实验已保存')
    modalVisible.value = false
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: LabVO, value: boolean) {
  try {
    await updateLabStatus(row.id, value ? 1 : 0)
    row.status = value ? 1 : 0
    message.success('状态已更新')
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function remove(row: LabVO) {
  try {
    await deleteLab(row.id)
    message.success('实验已删除')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

const columns: DataTableColumns<LabVO> = [
  { title: 'ID', key: 'id', width: 64 },
  {
    title: '预览',
    key: 'cover',
    width: 90,
    render: (row) =>
      row.cover
        ? h(NImage, { src: row.cover, width: 60, height: 40, objectFit: 'cover', style: 'border-radius:6px' })
        : h('div', { style: 'width:60px;height:40px;border-radius:6px;background:var(--a-border-soft)' }),
  },
  {
    title: '实验',
    key: 'title',
    minWidth: 200,
    render: (row) =>
      h('div', {}, [
        h('div', { style: 'font-size:13px;color:var(--a-text)' }, row.title),
        h('div', { style: 'font-size:11px;color:var(--a-muted-2)' }, `/${row.slug}`),
      ]),
  },
  {
    title: '分类',
    key: 'category',
    width: 130,
    render: (row) =>
      row.category ? h(NTag, { size: 'small', bordered: false }, { default: () => row.category }) : '—',
  },
  {
    title: '技术栈',
    key: 'techStack',
    width: 180,
    render: (row) => h('div', { style: 'display:flex;gap:4px;flex-wrap:wrap' },
      (row.techStack || []).map((tech) => h(NTag, { size: 'tiny', bordered: false }, { default: () => tech }))),
  },
  {
    title: '发布',
    key: 'status',
    width: 80,
    render: (row) =>
      h(NSwitch, { value: row.status === 1, size: 'small', 'onUpdate:value': (v: boolean) => toggleStatus(row, v) }),
  },
  { title: '排序', key: 'sort', width: 70 },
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
          default: () => '确定删除该实验？',
        }),
      ]),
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
