<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">专栏管理</h1>
        <p class="page-desc">维护文章专栏（系列），前台「专栏」页按排序展示。</p>
      </div>
      <n-button type="primary" @click="openCreate">新建专栏</n-button>
    </div>

    <n-card>
      <n-data-table
        :columns="columns"
        :data="rows"
        :loading="loading"
        :bordered="false"
        :row-key="(row: AdminSeriesVO) => row.id"
      />
    </n-card>

    <n-modal
      v-model:show="modalVisible"
      preset="card"
      :title="editingId ? '编辑专栏' : '新建专栏'"
      style="width: 520px"
    >
      <n-form label-placement="top">
        <n-form-item label="专栏名称">
          <n-input v-model:value="form.title" placeholder="例如：Spring Boot 实战笔记" />
        </n-form-item>
        <n-form-item label="Slug">
          <n-input v-model:value="form.slug" placeholder="留空自动生成，如 spring-boot-notes" />
        </n-form-item>
        <n-form-item label="专栏简介">
          <n-input
            v-model:value="form.description"
            type="textarea"
            :autosize="{ minRows: 3, maxRows: 5 }"
            placeholder="一句话介绍这个专栏"
          />
        </n-form-item>
        <n-form-item label="封面">
          <ImageUploader v-model="form.cover" category="article" business="series-cover" />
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
  NImage,
  NInput,
  NInputNumber,
  NModal,
  NPopconfirm,
  NSwitch,
  NTag,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import ImageUploader from '@/components/ImageUploader.vue'
import { createSeries, deleteSeries, listAdminSeries, updateSeries, type AdminSeriesVO } from '@/api/series'

const message = useMessage()
const loading = ref(false)
const saving = ref(false)
const rows = ref<AdminSeriesVO[]>([])
const modalVisible = ref(false)
const editingId = ref<number | null>(null)

const form = reactive({
  title: '',
  slug: '',
  description: '',
  cover: '',
  sort: 0,
  status: 1,
})

async function load() {
  loading.value = true
  try {
    rows.value = await listAdminSeries()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { title: '', slug: '', description: '', cover: '', sort: 0, status: 1 })
  modalVisible.value = true
}

function openEdit(row: AdminSeriesVO) {
  editingId.value = row.id
  Object.assign(form, {
    title: row.title,
    slug: row.slug,
    description: row.description || '',
    cover: row.cover || '',
    sort: row.sort ?? 0,
    status: row.status ?? 1,
  })
  modalVisible.value = true
}

async function save() {
  if (!form.title.trim()) {
    message.error('请填写专栏名称')
    return
  }
  saving.value = true
  try {
    const payload = {
      title: form.title.trim(),
      slug: form.slug.trim(),
      description: form.description,
      cover: form.cover,
      sort: form.sort ?? 0,
      status: form.status,
    }
    if (editingId.value) {
      await updateSeries(editingId.value, payload)
    } else {
      await createSeries(payload)
    }
    message.success('专栏已保存')
    modalVisible.value = false
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

async function remove(row: AdminSeriesVO) {
  try {
    await deleteSeries(row.id)
    message.success('专栏已删除')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

const columns: DataTableColumns<AdminSeriesVO> = [
  { title: 'ID', key: 'id', width: 64 },
  {
    title: '名称',
    key: 'title',
    minWidth: 200,
    render: (row) =>
      h('div', {}, [
        h('div', { style: 'font-size:13px;color:var(--a-text)' }, row.title),
        h('div', { style: 'font-size:11px;color:var(--a-muted-2);margin-top:2px' }, `/${row.slug}`),
      ]),
  },
  {
    title: '封面',
    key: 'cover',
    width: 90,
    render: (row) =>
      row.cover
        ? h(NImage, { src: row.cover, width: 60, height: 40, objectFit: 'cover', style: 'border-radius:6px' })
        : h('div', { style: 'width:60px;height:40px;border-radius:6px;background:var(--a-border-soft)' }),
  },
  { title: '简介', key: 'description', ellipsis: { tooltip: true }, minWidth: 200 },
  { title: '文章数', key: 'articleCount', width: 90 },
  { title: '排序', key: 'sort', width: 80 },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render: (row) =>
      h(
        NTag,
        { size: 'small', bordered: false, type: row.status === 1 ? 'success' : 'default' },
        { default: () => (row.status === 1 ? '展示' : '隐藏') },
      ),
  },
  { title: '创建时间', key: 'createTime', width: 170 },
  {
    title: '操作',
    key: 'actions',
    width: 140,
    render: (row) =>
      h('div', { style: 'display:flex;gap:4px' }, [
        h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => openEdit(row) }, { default: () => '编辑' }),
        h(NPopconfirm, { onPositiveClick: () => remove(row) }, {
          trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'error' }, { default: () => '删除' }),
          default: () => '删除后专栏内文章会移出专栏，确定删除？',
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
  gap: 12px;
}
.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
