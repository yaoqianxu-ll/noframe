<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">文章审核</h1>
        <p class="page-desc">审核用户提交的文章。通过后文章才会出现在前台 Journal。</p>
      </div>
      <n-tag v-if="pendingTotal" type="warning" :bordered="false">待审核 {{ pendingTotal }}</n-tag>
    </div>

    <n-card>
      <div class="toolbar">
        <n-input
          v-model:value="keyword"
          placeholder="搜索标题 / 作者"
          clearable
          style="width: 240px"
          @keyup.enter="load(1)"
          @clear="load(1)"
        />
        <n-select
          v-model:value="reviewStatus"
          :options="statusOptions"
          style="width: 150px"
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

    <n-drawer v-model:show="previewOpen" :width="720" placement="right">
      <n-drawer-content v-if="previewArticle" closable :title="previewArticle.title">
        <div class="preview-meta">
          <span>{{ previewArticle.authorNickname || '未知作者' }}</span>
          <span>{{ previewArticle.categoryName || '未分类' }}</span>
          <span>{{ previewArticle.updateTime }}</span>
          <n-tag size="tiny" :type="reviewTagType(previewArticle.reviewStatus)" :bordered="false">
            {{ reviewLabel(previewArticle.reviewStatus) }}
          </n-tag>
        </div>
        <p v-if="previewArticle.reviewRemark" class="preview-remark">审核意见：{{ previewArticle.reviewRemark }}</p>
        <div class="preview-content">
          <MdPreview :model-value="previewArticle.content || ''" preview-theme="github" :theme="theme.isDark ? 'dark' : 'light'" />
        </div>
        <template v-if="previewArticle.reviewStatus === 1" #footer>
          <div class="drawer-actions">
            <n-button @click="openReview(previewArticle, false)">拒绝</n-button>
            <n-button type="primary" @click="openReview(previewArticle, true)">通过并发布</n-button>
          </div>
        </template>
      </n-drawer-content>
    </n-drawer>

    <n-modal
      v-model:show="reviewOpen"
      preset="card"
      :title="reviewPass ? '通过审核' : '拒绝文章'"
      style="width: 480px"
    >
      <p class="modal-tip">
        {{ reviewPass ? '通过后文章会立即发布到前台 Journal，并通知作者。' : '拒绝后文章不会公开展示，作者会收到审核意见。' }}
      </p>
      <n-input
        v-model:value="reviewRemark"
        type="textarea"
        :autosize="{ minRows: 3, maxRows: 6 }"
        maxlength="500"
        show-count
        :placeholder="reviewPass ? '审核意见（可选）' : '请填写拒绝原因'"
      />
      <template #footer>
        <div class="modal-actions">
          <n-button @click="reviewOpen = false">取消</n-button>
          <n-button
            :type="reviewPass ? 'primary' : 'error'"
            :loading="reviewing"
            @click="submitReview"
          >
            {{ reviewPass ? '确认通过' : '确认拒绝' }}
          </n-button>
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
  NDrawer,
  NDrawerContent,
  NImage,
  NInput,
  NModal,
  NSelect,
  NTag,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import { MdPreview } from 'md-editor-v3'
import 'md-editor-v3/lib/preview.css'
import { pageReviewArticles, reviewArticle } from '@/api/reviews'
import type { ArticleVO } from '@/api/content'
import { useAdminThemeStore } from '@/stores/theme'

const message = useMessage()
const theme = useAdminThemeStore()

const rows = ref<ArticleVO[]>([])
const loading = ref(false)
const keyword = ref('')
const reviewStatus = ref(1)
const pendingTotal = ref(0)

const statusOptions = [
  { label: '待审核', value: 1 },
  { label: '已拒绝', value: 3 },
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

const previewOpen = ref(false)
const previewArticle = ref<ArticleVO | null>(null)
const reviewOpen = ref(false)
const reviewPass = ref(true)
const reviewRemark = ref('')
const reviewTarget = ref<ArticleVO | null>(null)
const reviewing = ref(false)

function reviewLabel(status?: number) {
  if (status === 1) return '待审核'
  if (status === 3) return '已拒绝'
  if (status === 2) return '已通过'
  return '未提交'
}

function reviewTagType(status?: number) {
  if (status === 1) return 'warning'
  if (status === 3) return 'error'
  if (status === 2) return 'success'
  return 'default'
}

async function load(page?: number) {
  if (page) pagination.page = page
  loading.value = true
  try {
    const data = await pageReviewArticles({
      page: pagination.page,
      pageSize: pagination.pageSize,
      reviewStatus: reviewStatus.value,
      keyword: keyword.value || undefined,
    })
    rows.value = data.records
    pagination.itemCount = data.total
    if (reviewStatus.value === 1) pendingTotal.value = data.total
  } catch (error) {
    message.error((error as Error).message)
  } finally {
    loading.value = false
  }
}

function openPreview(row: ArticleVO) {
  previewArticle.value = row
  previewOpen.value = true
}

function openReview(row: ArticleVO, pass: boolean) {
  reviewTarget.value = row
  reviewPass.value = pass
  reviewRemark.value = ''
  reviewOpen.value = true
}

async function submitReview() {
  if (!reviewTarget.value) return
  if (!reviewPass.value && !reviewRemark.value.trim()) {
    message.warning('请填写拒绝原因')
    return
  }
  reviewing.value = true
  try {
    await reviewArticle(reviewTarget.value.id, {
      pass: reviewPass.value,
      remark: reviewRemark.value.trim(),
    })
    message.success(reviewPass.value ? '文章已通过并发布' : '文章已拒绝')
    reviewOpen.value = false
    previewOpen.value = false
    await load()
  } catch (error) {
    message.error((error as Error).message)
  } finally {
    reviewing.value = false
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
    minWidth: 240,
    render: (row) =>
      h('div', {}, [
        h('div', { style: 'font-size:13px;color:var(--a-text)' }, row.title),
        h('div', { style: 'font-size:11px;color:var(--a-muted-2);margin-top:2px' },
          `${row.authorNickname || '未知作者'} · /${row.slug}`),
      ]),
  },
  { title: '分类', key: 'categoryName', width: 110, render: (row) => row.categoryName || '—' },
  {
    title: '审核状态',
    key: 'reviewStatus',
    width: 100,
    render: (row) => h(NTag, { size: 'small', bordered: false, type: reviewTagType(row.reviewStatus) },
      { default: () => reviewLabel(row.reviewStatus) }),
  },
  { title: '更新时间', key: 'updateTime', width: 170 },
  {
    title: '操作',
    key: 'actions',
    width: 210,
    render: (row) =>
      h('div', { style: 'display:flex;gap:4px;align-items:center' }, [
        h(NButton, { size: 'tiny', quaternary: true, onClick: () => openPreview(row) }, { default: () => '预览' }),
        row.reviewStatus === 1
          ? h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => openReview(row, true) }, { default: () => '通过' })
          : null,
        row.reviewStatus === 1
          ? h(NButton, { size: 'tiny', quaternary: true, type: 'error', onClick: () => openReview(row, false) }, { default: () => '拒绝' })
          : null,
      ].filter(Boolean)),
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
  flex-wrap: wrap;
}
.total {
  margin-left: auto;
  font-size: 12px;
  color: var(--a-muted);
}
.preview-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--a-border-soft);
  font-size: 12px;
  color: var(--a-muted);
}
.preview-remark {
  margin: 12px 0;
  padding: 10px 12px;
  border-left: 2px solid var(--a-ember);
  background: var(--a-panel-2);
  font-size: 12px;
  color: var(--a-text-2);
}
.preview-content {
  padding-top: 10px;
}
.preview-content :deep(.md-editor-preview-wrapper) {
  padding: 0;
}
.drawer-actions,
.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
.modal-tip {
  margin: 0 0 14px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--a-muted);
}
</style>
