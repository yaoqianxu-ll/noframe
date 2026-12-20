<template>
  <div class="studio container-nf py-14">
    <header class="studio-head">
      <div>
        <p class="eyebrow">CREATOR STUDIO / 创作中心</p>
        <h1 class="display-title mt-4 text-5xl md:text-7xl">Write<span class="text-acid">.</span></h1>
        <p class="mt-5 max-w-xl text-sm leading-relaxed text-fog">
          在这里写作、邀请协作者，并把文章提交给管理员审核。审核通过后才会出现在 Journal。
        </p>
      </div>
      <div class="head-actions">
        <BaseButton variant="outline" size="md" @click="router.push({ name: 'inspiration' })">灵感箱</BaseButton>
        <BaseButton variant="outline" size="md" @click="router.push({ name: 'studio-transfer' })">内容迁移</BaseButton>
        <BaseButton variant="outline" size="md" @click="router.push({ name: 'studio-agent' })">Agent 助手</BaseButton>
        <BaseButton variant="outline" size="md" @click="joinOpen = !joinOpen">邀请码加入</BaseButton>
        <BaseButton size="md" @click="router.push({ name: 'studio-edit' })">＋ 写文章</BaseButton>
      </div>
    </header>

    <section class="stats">
      <div class="stat">
        <span>ALL WORKS</span>
        <strong>{{ stats.total }}</strong>
        <small>全部创作</small>
      </div>
      <div class="stat pending">
        <span>IN REVIEW</span>
        <strong>{{ stats.pending }}</strong>
        <small>等待审核</small>
      </div>
      <div class="stat published">
        <span>PUBLISHED</span>
        <strong>{{ stats.published }}</strong>
        <small>已发布</small>
      </div>
      <div class="stat collab">
        <span>COLLABS</span>
        <strong>{{ stats.collab }}</strong>
        <small>协作文章</small>
      </div>
    </section>

    <Transition name="slide">
      <form v-if="joinOpen" class="join-strip" @submit.prevent="join">
        <div>
          <p class="eyebrow">JOIN A COLLABORATION</p>
          <p class="join-tip">输入文章所有者分享的 6 位邀请码，即可加入共同编辑。</p>
        </div>
        <div class="join-form">
          <BaseInput v-model="joinCode" inputmode="numeric" maxlength="6" placeholder="6 位数字邀请码" />
          <BaseButton type="submit" :loading="joining">加入协作</BaseButton>
        </div>
        <p v-if="joinMessage" class="join-message" :class="{ error: joinError }">{{ joinMessage }}</p>
      </form>
    </Transition>

    <div class="list-head">
      <div class="tabs">
        <button
          v-for="tab in tabs"
          :key="tab.label"
          :class="{ active: filterStatus === tab.value }"
          @click="setFilter(tab.value)"
        >
          {{ tab.label }}
        </button>
      </div>
      <div class="list-tools">
        <BaseInput v-model="keyword" placeholder="搜索标题…" @keyup.enter="load(1)" />
        <BaseButton variant="outline" size="sm" @click="load(1)">搜索</BaseButton>
      </div>
    </div>

    <div v-if="loading" class="empty">正在加载你的创作…</div>
    <div v-else-if="articles.length === 0" class="empty">
      <p class="eyebrow">NO CONTENT YET</p>
      <h2 class="display-title mt-4 text-3xl">还没有文章</h2>
      <p class="mt-3 text-sm text-fog">从第一篇文章开始，或者用邀请码加入别人的协作。</p>
      <BaseButton class="mt-8" @click="router.push({ name: 'studio-edit' })">开始写作</BaseButton>
    </div>

    <div v-else class="article-list">
      <article v-for="article in articles" :key="article.id" class="article-row" @click="edit(article)">
        <div class="cover">
          <img v-if="article.cover" :src="article.cover" :alt="article.title" loading="lazy" decoding="async" />
          <span v-else>{{ article.title.slice(0, 1) }}</span>
        </div>
        <div class="row-main">
          <div class="row-title">
            <h3>{{ article.title }}</h3>
            <span class="status" :class="reviewClass(article)">{{ reviewLabel(article) }}</span>
            <span v-if="article.myRole === 'EDITOR'" class="role-tag">协作</span>
          </div>
          <p class="row-summary">{{ article.summary || article.subtitle || '暂无摘要' }}</p>
          <p v-if="article.reviewStatus === 3 && article.reviewRemark" class="review-remark">
            审核意见：{{ article.reviewRemark }}
          </p>
          <div class="row-meta">
            <span>{{ formatDateTime(article.updateTime) }}</span>
            <span>{{ article.viewCount || 0 }} 阅读</span>
            <span v-if="article.collaboratorCount">{{ article.collaboratorCount }} 位协作者</span>
          </div>
        </div>
        <div class="row-actions" @click.stop>
          <button @click="edit(article)">编辑</button>
          <a v-if="article.status === 1 && article.reviewStatus === 2" :href="`/journal/${article.slug}`" target="_blank" rel="noopener">查看</a>
          <button
            v-if="article.myRole === 'OWNER'"
            class="danger"
            :disabled="removingId === article.id"
            @click="remove(article)"
          >
            {{ removingId === article.id ? '删除中…' : '删除' }}
          </button>
        </div>
      </article>
    </div>

    <div v-if="total > pageSize" class="pager">
      <BaseButton variant="ghost" size="sm" :disabled="page <= 1" @click="load(page - 1)">上一页</BaseButton>
      <span>{{ page }} / {{ Math.ceil(total / pageSize) }}</span>
      <BaseButton variant="ghost" size="sm" :disabled="page >= Math.ceil(total / pageSize)" @click="load(page + 1)">下一页</BaseButton>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import BaseButton from '@/components/ui/BaseButton.vue'
import BaseInput from '@/components/ui/BaseInput.vue'
import {
  deleteStudioArticle,
  getStudioStats,
  joinArticleCollaboration,
  pageStudioArticles,
  type StudioArticleVO,
} from '@/api/studio'
import { formatDateTime } from '@/lib/utils'

const router = useRouter()
const articles = ref<StudioArticleVO[]>([])
const loading = ref(true)
const page = ref(1)
const pageSize = 12
const total = ref(0)
const filterStatus = ref<number | null>(null)
const keyword = ref('')
const joinOpen = ref(false)
const joinCode = ref('')
const joining = ref(false)
const joinMessage = ref('')
const joinError = ref(false)
const removingId = ref<number | null>(null)

const tabs = [
  { label: '全部', value: null },
  { label: '草稿', value: 0 },
  { label: '待审核', value: 1 },
  { label: '已发布', value: 2 },
  { label: '已拒绝', value: 3 },
] as const

const stats = reactive({ total: 0, pending: 0, published: 0, collab: 0 })

async function loadStats() {
  try {
    Object.assign(stats, await getStudioStats())
  } catch {
    // 统计失败不阻塞列表
  }
}

async function load(nextPage = page.value) {
  loading.value = true
  page.value = nextPage
  try {
    const data = await pageStudioArticles({
      page: page.value,
      pageSize,
      reviewStatus: filterStatus.value,
      keyword: keyword.value || undefined,
    })
    articles.value = data.records
    total.value = data.total
    await loadStats()
  } finally {
    loading.value = false
  }
}

function setFilter(value: number | null) {
  filterStatus.value = value
  void load(1)
}

function reviewLabel(article: StudioArticleVO) {
  if (article.reviewStatus === 1) return '待审核'
  if (article.reviewStatus === 3) return '已拒绝'
  if (article.status === 3) return '预约发布'
  if (article.status === 1 && article.reviewStatus === 2) return '已发布'
  if (article.status === 2) return '已下线'
  return '草稿'
}

function reviewClass(article: StudioArticleVO) {
  if (article.reviewStatus === 1) return 'pending'
  if (article.reviewStatus === 3) return 'rejected'
  if (article.status === 3) return 'pending'
  if (article.status === 1 && article.reviewStatus === 2) return 'published'
  return 'draft'
}

function edit(article: StudioArticleVO) {
  void router.push({ name: 'studio-edit', params: { id: article.id } })
}

async function remove(article: StudioArticleVO) {
  if (removingId.value !== null) return
  if (!window.confirm(`删除《${article.title}》后不可恢复，确定继续？`)) return
  removingId.value = article.id
  try {
    await deleteStudioArticle(article.id)
    await load()
  } finally {
    removingId.value = null
  }
}

async function join() {
  if (joining.value) return
  joinMessage.value = ''
  if (!/^\d{6}$/.test(joinCode.value.trim())) {
    joinMessage.value = '请输入 6 位数字邀请码'
    joinError.value = true
    return
  }
  joining.value = true
  joinError.value = false
  try {
    const article = await joinArticleCollaboration(joinCode.value.trim())
    joinMessage.value = `已加入《${article.title}》的协作`
    joinOpen.value = false
    await router.push({ name: 'studio-edit', params: { id: article.id } })
  } catch (error) {
    joinMessage.value = (error as Error).message
    joinError.value = true
  } finally {
    joining.value = false
  }
}

onMounted(() => load(1))
</script>

<style scoped>
.studio-head {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 28px;
  padding-bottom: 36px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.head-actions {
  display: flex;
  gap: 12px;
}
.stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.stat {
  padding: 24px 20px;
  border-right: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.stat:last-child {
  border-right: 0;
}
.stat span {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.2em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.stat strong {
  display: block;
  margin-top: 8px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 42px;
  font-weight: 600;
  line-height: 1;
}
.stat small {
  display: block;
  margin-top: 4px;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.4);
}
.stat.pending strong,
.stat.pending span {
  color: rgb(var(--ember-rgb));
}
.stat.published strong,
.stat.published span {
  color: rgb(var(--acid-rgb));
}
.stat.collab strong {
  color: #8fb4ff;
}
.join-strip {
  display: grid;
  grid-template-columns: 1fr 1.2fr;
  gap: 20px;
  margin-top: 28px;
  padding: 22px;
  border: 1px solid rgb(var(--acid-rgb) / 0.35);
  background: rgb(var(--acid-rgb) / 0.04);
}
.join-tip {
  margin: 8px 0 0;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.5);
}
.join-form {
  display: flex;
  gap: 10px;
}
.join-message {
  grid-column: 1 / -1;
  margin: 0;
  font-size: 12px;
  color: rgb(var(--acid-rgb));
}
.join-message.error {
  color: rgb(var(--ember-rgb));
}
.list-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 34px;
}
.tabs {
  display: flex;
  gap: 4px;
}
.tabs button {
  padding: 9px 16px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.45);
  border: 1px solid transparent;
  transition: all 0.2s;
}
.tabs button:hover {
  color: rgb(var(--paper-rgb));
}
.tabs button.active {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.35);
  background: rgb(var(--acid-rgb) / 0.06);
}
.list-tools {
  display: flex;
  align-items: center;
  gap: 8px;
}
.list-tools :deep(input) {
  width: 200px;
  height: 36px;
}
.article-list {
  margin-top: 18px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.article-row {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 20px 4px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
  cursor: pointer;
  transition: background 0.2s, padding 0.2s;
}
.article-row:hover {
  background: rgb(var(--paper-rgb) / 0.025);
  padding-left: 12px;
  padding-right: 12px;
}
.cover {
  display: grid;
  place-items: center;
  width: 92px;
  height: 64px;
  flex: none;
  overflow: hidden;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.04);
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 24px;
  color: rgb(var(--acid-rgb));
}
.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.row-main {
  min-width: 0;
  flex: 1;
}
.row-title {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
.row-title h3 {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 18px;
  font-weight: 600;
  letter-spacing: -0.02em;
}
.status,
.role-tag {
  padding: 2px 7px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  border: 1px solid currentColor;
}
.status.draft {
  color: rgb(var(--paper-rgb) / 0.45);
}
.status.pending {
  color: rgb(var(--ember-rgb));
}
.status.published {
  color: rgb(var(--acid-rgb));
}
.status.rejected {
  color: #ff7a7a;
}
.role-tag {
  color: #8fb4ff;
}
.row-summary {
  margin: 6px 0 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.45);
}
.review-remark {
  margin: 6px 0 0;
  font-size: 11px;
  color: #ff9a9a;
}
.row-meta {
  display: flex;
  gap: 18px;
  margin-top: 9px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.28);
}
.row-actions {
  display: flex;
  flex: none;
  gap: 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.08em;
}
.row-actions button,
.row-actions a {
  color: rgb(var(--paper-rgb) / 0.55);
  transition: color 0.2s;
}
.row-actions button:hover,
.row-actions a:hover {
  color: rgb(var(--acid-rgb));
}
.row-actions .danger:hover {
  color: rgb(var(--ember-rgb));
}
.row-actions button:disabled {
  opacity: 0.45;
  cursor: wait;
}
.empty {
  margin-top: 40px;
  padding: 70px 20px;
  text-align: center;
  border: 1px dashed rgb(var(--paper-rgb) / 0.15);
  color: rgb(var(--paper-rgb) / 0.5);
}
.pager {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 20px;
  margin-top: 30px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.slide-enter-active,
.slide-leave-active {
  transition: opacity 0.2s, transform 0.2s;
}
.slide-enter-from,
.slide-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}
@media (max-width: 860px) {
  .stats {
    grid-template-columns: repeat(2, 1fr);
  }
  .stat:nth-child(2) {
    border-right: 0;
  }
  .join-strip {
    grid-template-columns: 1fr;
  }
  .article-row {
    align-items: flex-start;
  }
  .cover {
    display: none;
  }
  .row-actions {
    flex-direction: column;
    align-items: flex-end;
  }
}
</style>
