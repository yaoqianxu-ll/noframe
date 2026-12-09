<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">分类管理</h1>
        <p class="page-desc">管理文章分类与笔记分类。</p>
      </div>
      <n-button type="primary" @click="openCreate">新增分类</n-button>
    </div>

    <n-card>
      <n-data-table :columns="columns" :data="rows" :loading="loading" :bordered="false" :row-key="(row: CategoryVO) => row.id" />
    </n-card>

    <n-modal v-model:show="modalVisible" preset="card" :title="editingId ? '编辑分类' : '新增分类'" style="width: 480px">
      <n-form label-placement="top">
        <n-form-item label="分类名称">
          <n-input v-model:value="form.name" placeholder="例如：技术" />
        </n-form-item>
        <n-form-item label="Slug">
          <n-input v-model:value="form.slug" placeholder="留空自动生成，如 tech" />
        </n-form-item>
        <n-form-item label="类型">
          <n-radio-group v-model:value="form.type">
            <n-radio-button value="ARTICLE">文章分类</n-radio-button>
            <n-radio-button value="NOTE">笔记分类</n-radio-button>
          </n-radio-group>
        </n-form-item>
        <n-form-item label="描述">
          <n-input v-model:value="form.description" type="textarea" :autosize="{ minRows: 2, maxRows: 4 }" />
        </n-form-item>
        <div class="row-2">
          <n-form-item label="排序">
            <n-input-number v-model:value="form.sort" :min="0" style="width: 100%" />
          </n-form-item>
          <n-form-item label="状态">
            <n-switch :value="form.status === 1" @update:value="(v: boolean) => (form.status = v ? 1 : 0)" />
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
  NForm,
  NFormItem,
  NInput,
  NInputNumber,
  NModal,
  NPopconfirm,
  NRadioButton,
  NRadioGroup,
  NSwitch,
  NTag,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import {
  createCategory,
  deleteCategory,
  listCategories,
  updateCategory,
  type CategoryVO,
} from '@/api/content'

const message = useMessage()
const loading = ref(false)
const saving = ref(false)
const rows = ref<CategoryVO[]>([])
const modalVisible = ref(false)
const editingId = ref<number | null>(null)

const form = reactive({
  name: '',
  slug: '',
  type: 'ARTICLE' as 'ARTICLE' | 'NOTE',
  description: '',
  sort: 0,
  status: 1,
})

async function load() {
  loading.value = true
  try {
    rows.value = await listCategories()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { name: '', slug: '', type: 'ARTICLE', description: '', sort: 0, status: 1 })
  modalVisible.value = true
}

function openEdit(row: CategoryVO) {
  editingId.value = row.id
  Object.assign(form, {
    name: row.name,
    slug: row.slug,
    type: row.type,
    description: row.description,
    sort: row.sort,
    status: row.status,
  })
  modalVisible.value = true
}

async function save() {
  if (!form.name.trim()) {
    message.error('请填写分类名称')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateCategory(editingId.value, { ...form })
    } else {
      await createCategory({ ...form })
    }
    message.success('分类已保存')
    modalVisible.value = false
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

async function remove(row: CategoryVO) {
  try {
    await deleteCategory(row.id)
    message.success('分类已删除')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

const columns: DataTableColumns<CategoryVO> = [
  { title: 'ID', key: 'id', width: 70 },
  { title: '名称', key: 'name', width: 160 },
  { title: 'Slug', key: 'slug', width: 180 },
  {
    title: '类型',
    key: 'type',
    width: 110,
    render: (row) => h(NTag, { size: 'small', bordered: false, type: row.type === 'ARTICLE' ? 'info' : 'success' },
      { default: () => (row.type === 'ARTICLE' ? '文章' : '笔记') }),
  },
  { title: '排序', key: 'sort', width: 80 },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render: (row) => h(NTag, { size: 'small', bordered: false, type: row.status === 1 ? 'success' : 'default' },
      { default: () => (row.status === 1 ? '启用' : '停用') }),
  },
  { title: '描述', key: 'description', ellipsis: { tooltip: true } },
  {
    title: '操作',
    key: 'actions',
    width: 140,
    render: (row) =>
      h('div', { style: 'display:flex;gap:4px' }, [
        h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => openEdit(row) }, { default: () => '编辑' }),
        h(NPopconfirm, { onPositiveClick: () => remove(row) }, {
          trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'error' }, { default: () => '删除' }),
          default: () => '确定删除该分类？',
        }),
      ]),
  },
]

onMounted(load)
</script>

<style scoped>
.head-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}
.row-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}
.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
