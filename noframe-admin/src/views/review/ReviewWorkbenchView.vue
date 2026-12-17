<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">审核工作台</h1>
        <p class="page-desc">文章、头像、评论、留言、友链的待审内容集中处理</p>
      </div>
      <n-tag v-if="totalPending" type="warning" :bordered="false">待审 {{ totalPending }}</n-tag>
    </div>

    <n-card>
      <div class="toolbar">
        <span class="sel-count">已选 <strong>{{ currentChecked.length }}</strong> 项</span>
        <n-button
          type="primary"
          size="small"
          :disabled="currentChecked.length === 0"
          :loading="batching"
          @click="runBatch(true)"
        >
          批量通过
        </n-button>
        <n-button
          type="error"
          ghost
          size="small"
          :disabled="currentChecked.length === 0"
          :loading="batching"
          @click="runBatch(false)"
        >
          批量拒绝
        </n-button>
        <div class="toolbar-right">
          <n-button quaternary size="small" :loading="loading" @click="refresh">刷新</n-button>
        </div>
      </div>

      <n-tabs v-model:value="activeTab" type="line" animated>
        <n-tab-pane name="article">
          <template #tab>
            <span class="tab-item">文章审核<span class="tab-badge">{{ counts.article }}</span></span>
          </template>
          <n-data-table
            :columns="articleColumns"
            :data="articleRows"
            :loading="loading"
            :bordered="false"
            :pagination="false"
            :row-key="(row: ArticleVO) => row.id"
            v-model:checked-row-keys="checkedMap.article"
          />
        </n-tab-pane>

        <n-tab-pane name="avatar">
          <template #tab>
            <span class="tab-item">头像审核<span class="tab-badge">{{ counts.avatar }}</span></span>
          </template>
          <n-data-table
            :columns="avatarColumns"
            :data="avatarRows"
            :loading="loading"
            :bordered="false"
            :pagination="false"
            :row-key="(row: AvatarReviewVO) => row.userId"
            v-model:checked-row-keys="checkedMap.avatar"
          />
        </n-tab-pane>

        <n-tab-pane name="comment">
          <template #tab>
            <span class="tab-item">评论审核<span class="tab-badge">{{ counts.comment }}</span></span>
          </template>
          <n-data-table
            :columns="commentColumns"
            :data="commentRows"
            :loading="loading"
            :bordered="false"
            :pagination="false"
            :row-key="(row: AdminCommentVO) => row.id"
            v-model:checked-row-keys="checkedMap.comment"
          />
        </n-tab-pane>

        <n-tab-pane name="guestbook">
          <template #tab>
            <span class="tab-item">留言审核<span class="tab-badge">{{ counts.guestbook }}</span></span>
          </template>
          <n-data-table
            :columns="guestbookColumns"
            :data="guestbookRows"
            :loading="loading"
            :bordered="false"
            :pagination="false"
            :row-key="(row: AdminGuestbookVO) => row.id"
            v-model:checked-row-keys="checkedMap.guestbook"
          />
        </n-tab-pane>

        <n-tab-pane name="friendlink">
          <template #tab>
            <span class="tab-item">友链审核<span class="tab-badge">{{ counts.friendlink }}</span></span>
          </template>
          <n-data-table
            :columns="friendlinkColumns"
            :data="friendlinkRows"
            :loading="loading"
            :bordered="false"
            :pagination="false"
            :row-key="(row: AdminFriendLinkVO) => row.id"
            v-model:checked-row-keys="checkedMap.friendlink"
          />
        </n-tab-pane>
      </n-tabs>
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { computed, h, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NDataTable,
  NImage,
  NTabPane,
  NTabs,
  NTag,
  useMessage,
  type DataTableColumns,
  type DataTableRowKey,
} from 'naive-ui'
import { pageReviewArticles, reviewArticle } from '@/api/reviews'
import { pageAvatarReviews, reviewAvatar, type AvatarReviewVO } from '@/api/avatar'
import { pageComments, updateCommentStatus, type AdminCommentVO } from '@/api/comments'
import { pageGuestbook, updateGuestbookStatus, type AdminGuestbookVO } from '@/api/guestbook'
import { pageFriendLinks, updateFriendLinkStatus, type AdminFriendLinkVO } from '@/api/friendlinks'
import type { ArticleVO } from '@/api/content'
import { getReviewCounts, type ReviewCounts } from '@/api/reviewWorkbench'

type TabKey = 'article' | 'avatar' | 'comment' | 'guestbook' | 'friendlink'

const route = useRoute()
const router = useRouter()
const message = useMessage()

const VALID_TABS: TabKey[] = ['article', 'avatar', 'comment', 'guestbook', 'friendlink']

function resolveInitialTab(): TabKey {
  const raw = route.query.tab
  const value = Array.isArray(raw) ? raw[0] : raw
  return VALID_TABS.includes(value as TabKey) ? (value as TabKey) : 'article'
}

const activeTab = ref<TabKey>(resolveInitialTab())

const counts = reactive<ReviewCounts>({
  article: 0,
  avatar: 0,
  comment: 0,
  guestbook: 0,
  friendlink: 0,
})

const articleRows = ref<ArticleVO[]>([])
const avatarRows = ref<AvatarReviewVO[]>([])
const commentRows = ref<AdminCommentVO[]>([])
const guestbookRows = ref<AdminGuestbookVO[]>([])
const friendlinkRows = ref<AdminFriendLinkVO[]>([])

const loading = ref(false)
const batching = ref(false)

const checkedMap = reactive<Record<TabKey, DataTableRowKey[]>>({
  article: [],
  avatar: [],
  comment: [],
  guestbook: [],
  friendlink: [],
})

const currentChecked = computed(() => checkedMap[activeTab.value] ?? [])
const totalPending = computed(
  () => counts.article + counts.avatar + counts.comment + counts.guestbook + counts.friendlink,
)

function formatTime(value?: string) {
  if (!value) return '—'
  const date = new Date(value.includes('T') ? value : value.replace(' ', 'T'))
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString('zh-CN', { hour12: false })
}

function renderActions(tab: TabKey, id: number) {
  return h('div', { style: 'display:flex;gap:4px;align-items:center' }, [
    h(
      NButton,
      { size: 'tiny', quaternary: true, type: 'success', onClick: () => handleReview(tab, id, true) },
      { default: () => '通过' },
    ),
    h(
      NButton,
      { size: 'tiny', quaternary: true, type: 'error', onClick: () => handleReview(tab, id, false) },
      { default: () => '拒绝' },
    ),
  ])
}

const articleColumns: DataTableColumns<ArticleVO> = [
  { type: 'selection' },
  { title: '标题', key: 'title', minWidth: 200, ellipsis: { tooltip: true }, render: (row) => row.title || '（无标题）' },
  {
    title: '摘要',
    key: 'summary',
    minWidth: 220,
    render: (row) =>
      row.summary
        ? h(
            'div',
            {
              style:
                'font-size:12px;color:var(--a-muted);display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden',
            },
            row.summary,
          )
        : h('span', { style: 'font-size:12px;color:var(--a-muted-3)' }, '—'),
  },
  { title: '作者', key: 'authorNickname', width: 130, render: (row) => row.authorNickname || '未知作者' },
  { title: '提交时间', key: 'createTime', width: 180, render: (row) => formatTime(row.createTime) },
  { title: '操作', key: 'actions', width: 150, render: (row) => renderActions('article', row.id) },
]

const avatarColumns: DataTableColumns<AvatarReviewVO> = [
  { type: 'selection' },
  {
    title: '昵称 / 邮箱',
    key: 'nickname',
    minWidth: 200,
    render: (row) =>
      h('div', {}, [
        h('div', { style: 'font-size:13px;color:var(--a-text);font-weight:600' }, row.nickname || '未命名'),
        h('div', { style: 'font-size:11px;color:var(--a-muted)' }, row.email || ''),
      ]),
  },
  {
    title: '待审头像',
    key: 'pendingAvatar',
    width: 120,
    render: (row) =>
      row.pendingAvatar
        ? h(NImage, {
            src: row.pendingAvatar,
            width: 44,
            height: 44,
            objectFit: 'cover',
            style: 'border-radius:50%;overflow:hidden;border:1px solid var(--a-border-soft)',
          })
        : h('span', { style: 'font-size:12px;color:var(--a-muted-3)' }, '—'),
  },
  { title: '提交时间', key: 'avatarSubmitTime', width: 180, render: (row) => formatTime(row.avatarSubmitTime) },
  { title: '操作', key: 'actions', width: 150, render: (row) => renderActions('avatar', row.userId) },
]

const commentColumns: DataTableColumns<AdminCommentVO> = [
  { type: 'selection' },
  { title: '文章标题', key: 'articleTitle', width: 180, ellipsis: { tooltip: true }, render: (row) => row.articleTitle || '—' },
  {
    title: '昵称',
    key: 'nickname',
    width: 150,
    render: (row) =>
      h('div', {}, [
        h('div', { style: 'font-size:12px;color:var(--a-text)' }, row.nickname || '匿名用户'),
        h('div', { style: 'font-size:10px;color:var(--a-muted)' }, row.email || ''),
      ]),
  },
  {
    title: '内容',
    key: 'content',
    minWidth: 240,
    render: (row) =>
      h(
        'div',
        {
          style:
            'font-size:12px;line-height:1.7;color:var(--a-text-2);white-space:pre-wrap;word-break:break-word;display:-webkit-box;-webkit-line-clamp:3;-webkit-box-orient:vertical;overflow:hidden',
        },
        row.content,
      ),
  },
  { title: '时间', key: 'createTime', width: 170, render: (row) => formatTime(row.createTime) },
  { title: '操作', key: 'actions', width: 150, render: (row) => renderActions('comment', row.id) },
]

const guestbookColumns: DataTableColumns<AdminGuestbookVO> = [
  { type: 'selection' },
  {
    title: '昵称',
    key: 'nickname',
    width: 160,
    render: (row) =>
      h('div', {}, [
        h('div', { style: 'font-size:12px;color:var(--a-text)' }, row.nickname || '匿名用户'),
        h('div', { style: 'font-size:10px;color:var(--a-muted)' }, row.email || `#${row.userId}`),
      ]),
  },
  {
    title: '内容',
    key: 'content',
    minWidth: 260,
    render: (row) =>
      h(
        'div',
        {
          style:
            'font-size:12px;line-height:1.7;color:var(--a-text-2);white-space:pre-wrap;word-break:break-word;display:-webkit-box;-webkit-line-clamp:3;-webkit-box-orient:vertical;overflow:hidden',
        },
        row.content,
      ),
  },
  { title: '时间', key: 'createTime', width: 170, render: (row) => formatTime(row.createTime) },
  { title: '操作', key: 'actions', width: 150, render: (row) => renderActions('guestbook', row.id) },
]

const friendlinkColumns: DataTableColumns<AdminFriendLinkVO> = [
  { type: 'selection' },
  {
    title: '站点名 / URL',
    key: 'name',
    minWidth: 200,
    render: (row) =>
      h('div', {}, [
        h('div', { style: 'font-size:13px;color:var(--a-text);font-weight:600' }, row.name || '—'),
        h(
          'a',
          { href: row.url, target: '_blank', rel: 'noopener', style: 'font-size:11px;color:var(--a-primary)' },
          row.url || '',
        ),
      ]),
  },
  { title: '申请人', key: 'applicantNickname', width: 130, render: (row) => row.applicantNickname || '匿名用户' },
  {
    title: '简介',
    key: 'description',
    minWidth: 200,
    render: (row) =>
      row.description
        ? h(
            'div',
            {
              style:
                'font-size:12px;line-height:1.7;color:var(--a-text-2);white-space:pre-wrap;word-break:break-word;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden',
            },
            row.description,
          )
        : h('span', { style: 'font-size:12px;color:var(--a-muted-3)' }, '—'),
  },
  { title: '时间', key: 'createTime', width: 170, render: (row) => formatTime(row.createTime) },
  { title: '操作', key: 'actions', width: 150, render: (row) => renderActions('friendlink', row.id) },
]

function prune(tab: TabKey, validKeys: DataTableRowKey[]) {
  const set = new Set(validKeys)
  checkedMap[tab] = checkedMap[tab].filter((key) => set.has(key))
}

async function loadTab(tab: TabKey) {
  loading.value = true
  try {
    if (tab === 'article') {
      const data = await pageReviewArticles({ page: 1, pageSize: 100, reviewStatus: 1 })
      articleRows.value = data.records
      counts.article = data.total
      prune('article', data.records.map((row) => row.id))
    } else if (tab === 'avatar') {
      const data = await pageAvatarReviews({ page: 1, pageSize: 100 })
      avatarRows.value = data.records
      counts.avatar = data.total
      prune('avatar', data.records.map((row) => row.userId))
    } else if (tab === 'comment') {
      const data = await pageComments({ page: 1, pageSize: 100, status: 0 })
      commentRows.value = data.records
      counts.comment = data.total
      prune('comment', data.records.map((row) => row.id))
    } else if (tab === 'guestbook') {
      const data = await pageGuestbook({ page: 1, pageSize: 100, status: 0 })
      guestbookRows.value = data.records
      counts.guestbook = data.total
      prune('guestbook', data.records.map((row) => row.id))
    } else {
      const data = await pageFriendLinks({ page: 1, pageSize: 100, status: 0 })
      friendlinkRows.value = data.records
      counts.friendlink = data.total
      prune('friendlink', data.records.map((row) => row.id))
    }
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

async function loadCounts() {
  const data = await getReviewCounts()
  Object.assign(counts, data)
}

async function reviewByTab(tab: TabKey, id: number, pass: boolean): Promise<void> {
  if (tab === 'article') {
    await reviewArticle(id, { pass, remark: pass ? '' : '审核拒绝' })
  } else if (tab === 'avatar') {
    await reviewAvatar(id, pass ? 1 : 2)
  } else if (tab === 'comment') {
    await updateCommentStatus(id, pass ? 1 : 2)
  } else if (tab === 'guestbook') {
    await updateGuestbookStatus(id, pass ? 1 : 2)
  } else {
    await updateFriendLinkStatus(id, pass ? 1 : 2)
  }
}

async function handleReview(tab: TabKey, id: number, pass: boolean) {
  try {
    await reviewByTab(tab, id, pass)
    message.success(pass ? '已通过' : '已拒绝')
    await Promise.all([loadTab(tab), loadCounts()])
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function runBatch(pass: boolean) {
  const tab = activeTab.value
  const keys = [...checkedMap[tab]]
  if (keys.length === 0) return

  batching.value = true
  try {
    const results = await Promise.allSettled(keys.map((key) => reviewByTab(tab, Number(key), pass)))
    const success = results.filter((item) => item.status === 'fulfilled').length
    const failed = results.length - success

    if (failed === 0) {
      message.success(`${pass ? '批量通过' : '批量拒绝'}完成，共 ${success} 条`)
    } else if (success === 0) {
      message.error(`${pass ? '批量通过' : '批量拒绝'}失败，共 ${failed} 条`)
    } else {
      message.warning(`成功 ${success} 条，失败 ${failed} 条`)
    }

    checkedMap[tab] = []
    await Promise.all([loadTab(tab), loadCounts()])
  } finally {
    batching.value = false
  }
}

function refresh() {
  void Promise.all([loadTab(activeTab.value), loadCounts()])
}

watch(activeTab, (tab) => {
  void loadTab(tab)
  void router.replace({ query: { ...route.query, tab } }).catch(() => {})
})

onMounted(() => {
  void Promise.all([loadTab(activeTab.value), loadCounts()])
})
</script>

<style scoped>
.head-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}
.toolbar-right {
  margin-left: auto;
}
.sel-count {
  font-size: 12px;
  color: var(--a-muted);
}
.sel-count strong {
  color: var(--a-primary);
  font-weight: 700;
}
.tab-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.tab-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 999px;
  background: rgb(var(--a-primary-rgb) / 0.12);
  color: var(--a-primary);
  font-size: 11px;
  font-weight: 700;
  line-height: 1;
}
</style>
