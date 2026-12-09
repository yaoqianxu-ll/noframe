<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">标签管理</h1>
        <p class="page-desc">管理文章、作品与笔记共用的标签体系。</p>
      </div>
      <n-button type="primary" @click="openCreate">新增标签</n-button>
    </div>

    <n-card>
      <n-data-table :columns="columns" :data="rows" :loading="loading" :bordered="false" :row-key="(row: TagVO) => row.id" />
    </n-card>

    <n-modal v-model:show="modalVisible" preset="card" :title="editingId ? '编辑标签' : '新增标签'" style="width: 420px">
      <n-form label-placement="top">
        <n-form-item label="标签名称">
          <n-input v-model:value="form.name" placeholder="例如：Vue" />
        </n-form-item>
        <n-form-item label="Slug">
          <n-input v-model:value="form.slug" placeholder="留空自动生成，例如 vue" />
        </n-form-item>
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
  NModal,
  NPopconfirm,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import { createTag, deleteTag, listTags, updateTag, type TagVO } from '@/api/content'

const message = useMessage()
const loading = ref(false)
const saving = ref(false)
const rows = ref<TagVO[]>([])
const modalVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({ name: '', slug: '' })

async function load() {
  loading.value = true
  try {
    rows.value = await listTags()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { name: '', slug: '' })
  modalVisible.value = true
}

function openEdit(row: TagVO) {
  editingId.value = row.id
  Object.assign(form, { name: row.name, slug: row.slug })
  modalVisible.value = true
}

async function save() {
  if (!form.name.trim()) {
    message.error('请填写标签名称')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateTag(editingId.value, { ...form })
    } else {
      await createTag({ ...form })
    }
    message.success('标签已保存')
    modalVisible.value = false
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

async function remove(row: TagVO) {
  try {
    await deleteTag(row.id)
    message.success('标签已删除')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

const columns: DataTableColumns<TagVO> = [
  { title: 'ID', key: 'id', width: 80 },
  { title: '名称', key: 'name' },
  { title: 'Slug', key: 'slug' },
  {
    title: '操作',
    key: 'actions',
    width: 140,
    render: (row) =>
      h('div', { style: 'display:flex;gap:4px' }, [
        h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => openEdit(row) }, { default: () => '编辑' }),
        h(NPopconfirm, { onPositiveClick: () => remove(row) }, {
          trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'error' }, { default: () => '删除' }),
          default: () => '确定删除该标签？',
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
.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
