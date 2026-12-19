<template>
  <div>
    <h1 class="page-title">代码片段</h1>
    <p class="page-desc">维护站内代码片段库：标题、语言、标签、代码与公开状态，前台 /snippets 按语言筛选浏览。</p>

    <n-card>
      <div class="toolbar">
        <n-input
          v-model:value="filters.keyword"
          placeholder="搜索标题 / 描述 / 标签"
          clearable
          style="width: 220px"
          @keyup.enter="load(1)"
          @clear="load(1)"
        />
        <n-input
          v-model:value="filters.language"
          placeholder="按语言筛选"
          clearable
          style="width: 160px"
          @keyup.enter="load(1)"
          @clear="load(1)"
        />
        <n-button type="primary" ghost @click="load(1)">查询</n-button>
        <n-button type="primary" @click="openCreate">新增代码片段</n-button>
        <span class="total">共 {{ pagination.itemCount }} 条</span>
      </div>

      <n-data-table
        remote
        :columns="columns"
        :data="rows"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        :scroll-x="1040"
        :row-key="(row: SnippetVO) => row.id"
        style="margin-top: 16px"
      />
    </n-card>

    <n-modal
      v-model:show="modalVisible"
      preset="card"
      :title="editingId ? '编辑代码片段' : '新增代码片段'"
      style="width: 760px"
      :style="{ top: '5vh' }"
    >
      <n-form label-placement="top">
        <div class="form-grid">
          <n-form-item label="标题" class="span-2">
            <n-input v-model:value="form.title" placeholder="代码片段标题" maxlength="120" show-count />
          </n-form-item>
          <n-form-item label="语言">
            <n-select
              v-model:value="form.language"
              :options="languageOptions"
              placeholder="选择或输入语言"
              filterable
              tag
            />
          </n-form-item>
          <n-form-item label="标签（逗号分隔）">
            <n-input v-model:value="form.tags" placeholder="如：vue, http, util" maxlength="200" />
          </n-form-item>
          <n-form-item label="描述" class="span-2">
            <n-input
              v-model:value="form.description"
              type="textarea"
              :autosize="{ minRows: 2, maxRows: 3 }"
              maxlength="500"
              show-count
              placeholder="简短说明这个片段的用途"
            />
          </n-form-item>
          <n-form-item label="公开" class="span-2">
            <n-switch v-model:value="form.isPublic" />
            <span class="switch-hint">{{ form.isPublic ? '前台 /snippets 可见' : '仅后台可见' }}</span>
          </n-form-item>
          <n-form-item label="代码" class="span-2">
            <n-input
              v-model:value="form.code"
              class="code-field"
              type="textarea"
              :rows="12"
              placeholder="粘贴代码内容…"
            />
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
import {
  createSnippet,
  deleteSnippet,
  pageSnippets,
  updateSnippet,
  type SnippetPayload,
  type SnippetVO,
} from '@/api/snippets'

const message = useMessage()
const loading = ref(false)
const saving = ref(false)
const rows = ref<SnippetVO[]>([])
const filters = reactive<{ keyword: string; language: string }>({
  keyword: '',
  language: '',
})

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

const modalVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive<{
  title: string
  description: string
  language: string
  tags: string
  code: string
  isPublic: boolean
}>({
  title: '',
  description: '',
  language: 'text',
  tags: '',
  code: '',
  isPublic: true,
})

const baseLanguages = [
  'text', 'javascript', 'typescript', 'java', 'python', 'go', 'rust', 'c', 'cpp', 'csharp',
  'php', 'ruby', 'bash', 'shell', 'sql', 'json', 'yaml', 'xml', 'html', 'css', 'scss',
  'vue', 'markdown', 'dockerfile',
]

const languageOptions = computed(() => {
  const values = new Set(baseLanguages)
  if (form.language && !values.has(form.language)) {
    values.add(form.language)
  }
  return Array.from(values).map((value) => ({ label: value, value }))
})

function resetForm() {
  Object.assign(form, {
    title: '',
    description: '',
    language: 'text',
    tags: '',
    code: '',
    isPublic: true,
  })
}

function openCreate() {
  editingId.value = null
  resetForm()
  modalVisible.value = true
}

function openEdit(row: SnippetVO) {
  editingId.value = row.id
  Object.assign(form, {
    title: row.title,
    description: row.description || '',
    language: row.language || 'text',
    tags: row.tags || '',
    code: row.code || '',
    isPublic: row.isPublic !== false,
  })
  modalVisible.value = true
}

async function load(page?: number) {
  if (page) pagination.page = page
  loading.value = true
  try {
    const data = await pageSnippets({
      page: pagination.page,
      pageSize: pagination.pageSize,
      keyword: filters.keyword.trim() || undefined,
      language: filters.language.trim() || undefined,
    })
    rows.value = data.records
    pagination.itemCount = data.total
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

async function save() {
  const title = form.title.trim()
  const language = form.language.trim()
  if (!title) {
    message.error('请填写标题')
    return
  }
  if (!language) {
    message.error('请填写语言')
    return
  }
  if (!form.code.trim()) {
    message.error('请填写代码')
    return
  }
  saving.value = true
  try {
    const payload: SnippetPayload = {
      title,
      description: form.description.trim() || null,
      language,
      tags: form.tags.trim() || null,
      code: form.code,
      isPublic: form.isPublic,
    }
    if (editingId.value) {
      await updateSnippet(editingId.value, payload)
    } else {
      await createSnippet(payload)
    }
    message.success('代码片段已保存')
    modalVisible.value = false
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

async function remove(row: SnippetVO) {
  try {
    await deleteSnippet(row.id)
    message.success('代码片段已删除')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

function splitTags(tags?: string | null): string[] {
  return (tags || '')
    .split(/[,，]/)
    .map((tag) => tag.trim())
    .filter(Boolean)
}

const columns: DataTableColumns<SnippetVO> = [
  { title: 'ID', key: 'id', width: 64 },
  {
    title: '标题',
    key: 'title',
    minWidth: 220,
    render: (row) =>
      h('div', { style: 'display:flex;flex-direction:column;gap:2px;min-width:0' }, [
        h('span', { style: 'font-size:13px;color:var(--a-text);overflow:hidden;text-overflow:ellipsis;white-space:nowrap' },
          row.title),
        row.description
          ? h('span', { style: 'font-size:11px;color:var(--a-muted);overflow:hidden;text-overflow:ellipsis;white-space:nowrap' },
              row.description)
          : null,
      ].filter(Boolean)),
  },
  {
    title: '语言',
    key: 'language',
    width: 120,
    render: (row) =>
      h(NTag, { size: 'small', bordered: false, type: 'info' }, { default: () => row.language || 'text' }),
  },
  {
    title: '标签',
    key: 'tags',
    width: 180,
    render: (row) => {
      const tags = splitTags(row.tags)
      if (tags.length === 0) {
        return h('span', { style: 'font-size:12px;color:var(--a-muted-3)' }, '—')
      }
      return h(
        'div',
        { style: 'display:flex;gap:4px;flex-wrap:wrap' },
        tags.map((tag) => h(NTag, { size: 'tiny', bordered: false }, { default: () => tag })),
      )
    },
  },
  {
    title: '公开',
    key: 'isPublic',
    width: 90,
    render: (row) =>
      row.isPublic
        ? h(NTag, { size: 'small', bordered: false, type: 'success' }, { default: () => '公开' })
        : h(NTag, { size: 'small', bordered: false, type: 'default' }, { default: () => '隐藏' }),
  },
  { title: '更新时间', key: 'updateTime', width: 170 },
  {
    title: '操作',
    key: 'actions',
    width: 140,
    render: (row) =>
      h('div', { style: 'display:flex;gap:4px' }, [
        h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => openEdit(row) },
          { default: () => '编辑' }),
        h(NPopconfirm, { onPositiveClick: () => remove(row) }, {
          trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'error' }, { default: () => '删除' }),
          default: () => '确定删除该代码片段？',
        }),
      ]),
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
.total {
  margin-left: auto;
  font-size: 12px;
  color: var(--a-muted);
}
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 18px;
}
.span-2 {
  grid-column: span 2;
}
.switch-hint {
  margin-left: 10px;
  font-size: 12px;
  color: var(--a-muted);
}
.code-field :deep(.n-input__textarea-el) {
  font-family: 'JetBrains Mono', 'Courier New', monospace;
  font-size: 12.5px;
  line-height: 1.7;
}
.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
