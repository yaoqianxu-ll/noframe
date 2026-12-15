<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">文章管理</h1>
        <p class="page-desc">维护文章内容、分类、标签与发布状态。</p>
      </div>
      <n-button type="primary" @click="router.push({ name: 'article-edit' })">写文章</n-button>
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
          v-model:value="filters.status"
          :options="statusOptions"
          placeholder="全部状态"
          clearable
          style="width: 140px"
          @update:value="load(1)"
        />
        <n-select
          v-model:value="filters.categoryId"
          :options="categoryOptions"
          placeholder="全部分类"
          clearable
          style="width: 160px"
          @update:value="load(1)"
        />
        <n-button type="primary" ghost @click="load(1)">查询</n-button>
        <span class="total">共 {{ pagination.itemCount }} 篇</span>
      </div>

      <n-data-table
        remote
        :columns="columns"
        :data="rows"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        :row-key="(row: ArticleVO) => row.id"
        style="margin-top: 16px"
      />
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NDataTable,
  NDropdown,
  NImage,
  NInput,
  NPopconfirm,
  NSelect,
  NTag,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import {
  deleteArticle,
  listCategories,
  pageArticles,
  updateArticleStatus,
  type ArticleVO,
  type CategoryVO,
} from '@/api/content'

const router = useRouter()
const message = useMessage()
const loading = ref(false)
const rows = ref<ArticleVO[]>([])
const categories = ref<CategoryVO[]>([])
const filters = reactive<{ keyword: string; status: number | null; categoryId: number | null }>({
  keyword: '',
  status: null,
  categoryId: null,
})

const statusOptions = [
  { label: '草稿', value: 0 },
  { label: '已发布', value: 1 },
  { label: '已下线', value: 2 },
  { label: '定时发布', value: 3 },
]

function formatDuration(seconds: number) {
  const total = Math.max(0, Math.round(seconds))
  if (total < 60) return `${total} 秒`
  const minutes = Math.floor(total / 60)
  const rest = total % 60
  return rest ? `${minutes} 分 ${rest} 秒` : `${minutes} 分钟`
}

const categoryOptions = ref<{ label: string; value: number }[]>([])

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
    const data = await pageArticles({
      page: pagination.page,
      pageSize: pagination.pageSize,
      keyword: filters.keyword || undefined,
      status: filters.status,
      categoryId: filters.categoryId,
    })
    rows.value = data.records
    pagination.itemCount = data.total
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  try {
    categories.value = await listCategories('ARTICLE')
    categoryOptions.value = categories.value.map((category) => ({ label: category.name, value: category.id }))
  } catch {
    // 忽略分类加载失败
  }
}

function statusTag(status: number) {
  if (status === 1) return h(NTag, { size: 'small', bordered: false, type: 'success' }, { default: () => '已发布' })
  if (status === 2) return h(NTag, { size: 'small', bordered: false, type: 'warning' }, { default: () => '已下线' })
  if (status === 3) return h(NTag, { size: 'small', bordered: false, type: 'info' }, { default: () => '定时发布' })
  return h(NTag, { size: 'small', bordered: false, type: 'default' }, { default: () => '草稿' })
}

function statusActions(row: ArticleVO) {
  const options = []
  if (row.status !== 1) options.push({ label: '发布', key: 'publish' })
  if (row.status === 1) options.push({ label: '下线', key: 'offline' })
  if (row.status !== 0) options.push({ label: '转为草稿', key: 'draft' })
  return options
}

async function handleStatus(row: ArticleVO, key: string) {
  const status = key === 'publish' ? 1 : key === 'offline' ? 2 : 0
  try {
    await updateArticleStatus(row.id, status)
    message.success('状态已更新')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function remove(row: ArticleVO) {
  try {
    await deleteArticle(row.id)
    message.success('文章已删除')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

const columns: DataTableColumns<ArticleVO> = [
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
    title: '标题',
    key: 'title',
    minWidth: 220,
    render: (row) =>
      h('div', {}, [
        h('div', { style: 'font-size:13px;color:var(--a-text);display:flex;align-items:center;gap:6px' }, [
          row.title,
          row.reviewStatus === 1 ? h(NTag, { size: 'tiny', bordered: false, type: 'warning' }, { default: () => '待审核' }) : null,
          row.reviewStatus === 3 ? h(NTag, { size: 'tiny', bordered: false, type: 'error' }, { default: () => '审核拒绝' }) : null,
          row.isTop ? h(NTag, { size: 'tiny', bordered: false, type: 'error' }, { default: () => '置顶' }) : null,
          row.isRecommend ? h(NTag, { size: 'tiny', bordered: false, type: 'warning' }, { default: () => '推荐' }) : null,
        ].filter(Boolean)),
        h('div', { style: 'font-size:11px;color:var(--a-muted-2);margin-top:2px' },
          `/${row.slug} · 阅读 ${row.viewCount} · 赞 ${row.likeCount}`),
      ]),
  },
  { title: '分类', key: 'categoryName', width: 110, render: (row) => row.categoryName || '—' },
  {
    title: '标签',
    key: 'tags',
    width: 150,
    render: (row) =>
      h('div', { style: 'display:flex;gap:4px;flex-wrap:wrap' },
        (row.tags || []).map((tag) => h(NTag, { size: 'tiny', bordered: false }, { default: () => tag.name }))),
  },
  { title: '状态', key: 'status', width: 90, render: (row) => statusTag(row.status) },
  {
    title: '阅读数据',
    key: 'reading',
    width: 150,
    render: (row) => {
      const avg = row.avgReadSeconds ?? 0
      const rate = row.completionRate ?? 0
      return h('div', { style: 'font-size:11px;color:var(--a-text-2);line-height:1.7' }, [
        h('div', {}, `完读率 ${row.readCount ? `${rate.toFixed(0)}%` : '—'}`),
        h('div', { style: 'color:var(--a-muted)' }, `时长 ${row.readCount ? formatDuration(avg) : '—'}`),
      ])
    },
  },
  { title: '更新时间', key: 'updateTime', width: 170 },
  {
    title: '操作',
    key: 'actions',
    width: 200,
    render: (row) =>
      h('div', { style: 'display:flex;gap:4px;align-items:center' }, [
        h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => router.push({ name: 'article-edit', params: { id: row.id } }) }, { default: () => '编辑' }),
        statusActions(row).length
          ? h(NDropdown, {
              options: statusActions(row),
              trigger: 'click',
              onSelect: (key: string) => handleStatus(row, key),
            }, { default: () => h(NButton, { size: 'tiny', quaternary: true }, { default: () => '状态' }) })
          : null,
        h(NPopconfirm, { onPositiveClick: () => remove(row) }, {
          trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'error' }, { default: () => '删除' }),
          default: () => '删除后不可恢复，确定删除？',
        }),
      ].filter(Boolean)),
  },
]

onMounted(async () => {
  await loadCategories()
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
  flex-wrap: wrap;
}
.total {
  margin-left: auto;
  font-size: 12px;
  color: var(--a-muted);
}
</style>
