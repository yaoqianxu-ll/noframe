<template>
  <div class="editor-page">
    <header class="editor-bar">
      <div class="bar-left">
        <button class="back" @click="router.push({ name: 'studio' })">← 创作中心</button>
        <span class="bar-divider" />
        <span class="bar-status" :class="statusTone">{{ statusLabel }}</span>
        <span v-if="savedAt" class="bar-saved">已保存 {{ savedAt }}</span>
        <span v-if="autoSaveStatus" class="bar-saved auto-save">{{ autoSaveStatus }}</span>
      </div>
      <div class="bar-actions">
        <BaseButton variant="ghost" size="sm" @click="save(0)" :loading="saving === 'draft'">保存草稿</BaseButton>
        <BaseButton size="sm" @click="save(1)" :loading="saving === 'review'">{{ scheduleInput ? '预约提交' : '提交审核' }}</BaseButton>
      </div>
    </header>

    <div v-if="loading" class="loading">加载中…</div>
    <div v-else-if="loadError" class="load-error">
      <p class="eyebrow">CANNOT OPEN</p>
      <h1 class="display-title mt-4 text-4xl">无法打开这篇文章</h1>
      <p class="mt-4 text-sm text-fog">{{ loadError }}</p>
      <BaseButton class="mt-8" @click="router.push({ name: 'studio' })">返回创作中心</BaseButton>
    </div>

    <div v-else class="editor-grid container-nf">
      <section class="main-col">
        <div class="doc-head">
          <input v-model="form.title" class="title-input" maxlength="200" placeholder="文章标题" />
          <input v-model="form.subtitle" class="subtitle-input" maxlength="255" placeholder="副标题（可选）" />
          <textarea
            v-model="form.summary"
            class="summary-input"
            maxlength="500"
            rows="2"
            placeholder="摘要：会出现在文章列表、分享卡片与 SEO 描述中"
          />
        </div>

        <div v-if="reviewStatus === 3 && reviewRemark" class="review-banner rejected">
          <strong>审核未通过</strong>
          <p>{{ reviewRemark }}</p>
          <span>修改后可重新提交审核。</span>
        </div>
        <div v-else-if="reviewStatus === 1" class="review-banner pending">
          <strong>审核中</strong>
          <p>管理员正在审核这篇文章，通过后会出现在 Journal。审核期间文章不会公开展示。</p>
        </div>
        <div v-else-if="reviewStatus === 2 && articleId" class="review-banner approved">
          <strong>已通过审核</strong>
          <p>文章已发布。再次修改并提交会重新进入审核队列。</p>
        </div>

        <StudioMarkdownEditor v-model="form.content" :height="640" />

        <div class="doc-foot">
          <div class="foot-field">
            <label>Slug</label>
            <BaseInput v-model="form.slug" placeholder="留空自动生成" />
          </div>
          <div class="foot-field">
            <label>SEO 标题</label>
            <BaseInput v-model="form.seoTitle" maxlength="200" placeholder="默认使用文章标题" />
          </div>
          <div class="foot-field">
            <label>SEO 描述</label>
            <BaseInput v-model="form.seoDescription" maxlength="500" placeholder="默认使用摘要" />
          </div>
          <div class="foot-field">
            <label>SEO 关键词</label>
            <BaseInput v-model="form.seoKeywords" maxlength="255" placeholder="用英文逗号分隔" />
          </div>
        </div>
      </section>

      <aside class="side-col">
        <div class="panel">
          <p class="panel-label">PUBLISHING</p>
          <div class="status-card" :class="statusTone">
            <strong>{{ statusLabel }}</strong>
            <span>{{ statusHint }}</span>
          </div>
          <div class="field">
            <label>封面</label>
            <ImageUploadField v-model="form.cover" category="article" business="article-cover" />
          </div>
          <div class="field">
            <label>分类</label>
            <select v-model="form.categoryId" class="select">
              <option :value="null">未分类</option>
              <option v-for="category in categories" :key="category.id" :value="category.id">{{ category.name }}</option>
            </select>
          </div>
          <div class="field">
            <label>专栏</label>
            <select v-model="form.seriesId" class="select">
              <option :value="null">不加入专栏</option>
              <option v-for="series in seriesList" :key="series.id" :value="series.id">{{ series.title }}</option>
            </select>
          </div>
          <div class="field">
            <label>专栏内排序</label>
            <input v-model.number="form.seriesSort" type="number" min="0" class="select" placeholder="数字越小越靠前" />
          </div>
          <div class="field">
            <label>标签</label>
            <div class="tag-picker">
              <button
                v-for="tag in tags"
                :key="tag.id"
                type="button"
                :class="{ active: form.tagIds?.includes(tag.id) }"
                @click="toggleTag(tag.id)"
              >
                # {{ tag.name }}
              </button>
            </div>
          </div>
          <div class="field">
            <label>预约发布（可选）</label>
            <input v-model="scheduleInput" type="datetime-local" class="select" />
            <small class="field-hint">
              {{ scheduleInput ? '提交审核通过后，将在预约时间自动发布' : '留空则审核通过后立即发布' }}
            </small>
          </div>
          <div class="field-row">
            <label class="switch">
              <input v-model="topFlag" type="checkbox" />
              <span>置顶</span>
            </label>
            <label class="switch">
              <input v-model="recommendFlag" type="checkbox" />
              <span>推荐</span>
            </label>
          </div>
        </div>

        <div v-if="articleId" class="panel">
          <div class="panel-head">
            <div>
              <p class="panel-label">COLLABORATORS</p>
              <h3>{{ collaborators.length + 1 }} 人共同创作</h3>
            </div>
            <span v-if="myRole === 'OWNER'" class="owner-tag">OWNER</span>
          </div>

          <div v-if="myRole === 'OWNER'" class="invite-box">
            <p>生成 6 位邀请码，其他注册用户可在创作中心加入协作。</p>
            <BaseButton v-if="!invite" variant="outline" size="sm" :loading="inviting" @click="generateInvite">
              生成邀请码
            </BaseButton>
            <div v-else class="invite-code">
              <span>{{ invite.code }}</span>
              <button type="button" @click="copyInvite">复制</button>
            </div>
            <small v-if="invite">有效期至 {{ formatDateTime(invite.expiresTime) }} · 已使用 {{ invite.usedCount }}/{{ invite.maxUses }}</small>
          </div>

          <div class="people">
            <div class="person">
              <span class="person-avatar owner">{{ (auth.user?.nickname || 'O').slice(0, 1) }}</span>
              <div>
                <strong>{{ auth.user?.nickname || '我' }}</strong>
                <small>所有者</small>
              </div>
            </div>
            <div v-for="person in collaborators" :key="person.userId" class="person">
              <span class="person-avatar">
                <img v-if="person.avatar" :src="person.avatar" alt="" />
                <template v-else>{{ (person.nickname || person.username || 'U').slice(0, 1) }}</template>
              </span>
              <div>
                <strong>{{ person.nickname || person.username }}</strong>
                <small>协作者</small>
              </div>
              <button
                v-if="myRole === 'OWNER'"
                class="remove"
                :disabled="removingId === person.userId"
                @click="removeCollaborator(person.userId)"
              >
                {{ removingId === person.userId ? '移除中…' : '移除' }}
              </button>
            </div>
          </div>
        </div>

        <div v-if="articleId" class="panel share-panel">
          <p class="panel-label">SHARE</p>
          <h3>{{ shareTitle }}</h3>
          <p>{{ shareHint }}</p>
          <button class="copy-link" type="button" @click="copyArticleLink">复制文章链接</button>
          <button class="copy-link" type="button" @click="openVersions">版本历史</button>
        </div>

        <InspirationWritingPanel @apply="applyInspiration" />

        <ArticleReviewPanel
          :title="form.title"
          :content="form.content"
          :summary="form.summary"
          :seo-title="form.seoTitle"
          :seo-description="form.seoDescription"
        />
      </aside>
    </div>

    <div v-if="versionsOpen" class="version-mask" @click.self="versionsOpen = false">
      <div class="version-dialog">
        <header class="version-head">
          <div>
            <p class="panel-label">VERSIONS</p>
            <h3>版本历史</h3>
          </div>
          <button type="button" class="version-close" @click="versionsOpen = false">关闭</button>
        </header>
        <div class="version-body">
          <div class="version-list">
            <div v-if="versionsLoading" class="version-empty">加载中…</div>
            <div v-else-if="versions.length === 0" class="version-empty">暂无版本记录</div>
            <button
              v-for="item in versions"
              :key="item.id"
              type="button"
              class="version-item"
              :class="{ active: selectedVersion?.id === item.id }"
              @click="selectVersion(item)"
            >
              <strong>v{{ item.versionNo }} · {{ item.changeSummary || '保存' }}</strong>
              <span>{{ formatDateTime(item.createTime) }}<template v-if="item.editorName"> · {{ item.editorName }}</template></span>
              <small>{{ item.title }}</small>
            </button>
          </div>
          <div class="version-diff">
            <template v-if="selectedVersion">
              <div class="version-meta">
                <span>v{{ selectedVersion.versionNo }} · {{ selectedVersion.title }}</span>
                <button type="button" class="rollback-btn" :disabled="rollingBack" @click="rollbackSelected">
                  {{ rollingBack ? '回滚中…' : '回滚到此版本' }}
                </button>
              </div>
              <p class="version-diff-tip">以下对比：所选版本（-）→ 当前编辑内容（+）</p>
              <div class="diff-box">
                <div
                  v-for="(line, index) in versionDiff"
                  :key="index"
                  class="diff-line"
                  :class="line.type"
                >
                  <span class="diff-no">{{ line.oldLine ?? '' }} {{ line.newLine ?? '' }}</span>
                  <span class="diff-sign">{{ line.type === 'add' ? '+' : line.type === 'remove' ? '-' : ' ' }}</span>
                  <code>{{ line.text || ' ' }}</code>
                </div>
              </div>
            </template>
            <div v-else class="version-empty">选择左侧版本查看与当前内容的差异</div>
          </div>
        </div>
      </div>
    </div>

    <Transition name="toast">
      <div v-if="message" class="toast" :class="{ error: messageError }">{{ message }}</div>
    </Transition>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BaseButton from '@/components/ui/BaseButton.vue'
import BaseInput from '@/components/ui/BaseInput.vue'
import StudioMarkdownEditor from '@/components/studio/StudioMarkdownEditor.vue'
import ImageUploadField from '@/components/studio/ImageUploadField.vue'
import InspirationWritingPanel from '@/components/studio/InspirationWritingPanel.vue'
import ArticleReviewPanel from '@/components/studio/ArticleReviewPanel.vue'
import { readInspirationDraft, clearInspirationDraft } from '@/api/inspirations'
import {
  createStudioArticle,
  generateArticleInvite,
  getArticleInvite,
  getStudioArticle,
  getStudioArticleVersion,
  listArticleCollaborators,
  listStudioArticleVersions,
  listStudioCategories,
  listStudioTags,
  removeArticleCollaborator,
  rollbackStudioArticleVersion,
  updateStudioArticle,
  type ArticleCollaboratorVO,
  type ArticleInviteVO,
  type ArticleVersionVO,
  type CategoryVO,
  type StudioArticlePayload,
  type TagVO,
} from '@/api/studio'
import type { ArticleVO } from '@/api/content'
import { getSeriesList, type SeriesVO } from '@/api/series'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime, fromDateTimeLocalInput, toDateTimeLocalInput } from '@/lib/utils'
import { diffLines } from '@/utils/diff'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const articleId = computed(() => {
  const id = route.params.id
  if (!id) return null
  const value = Array.isArray(id) ? id[0] : id
  return value ? Number(value) : null
})

const loading = ref(false)
const loadError = ref('')
const saving = ref<'' | 'draft' | 'review'>('')
const inviting = ref(false)
const removingId = ref<number | null>(null)
const categories = ref<CategoryVO[]>([])
const tags = ref<TagVO[]>([])
const seriesList = ref<SeriesVO[]>([])
const collaborators = ref<ArticleCollaboratorVO[]>([])
const invite = ref<ArticleInviteVO | null>(null)
const myRole = ref<'OWNER' | 'EDITOR' | null>(null)
const reviewStatus = ref(2)
const reviewRemark = ref('')
const currentStatus = ref(0)
const wasPublished = ref(false)
const savedAt = ref('')
const scheduleInput = ref('')
const autoSaving = ref(false)
const autoSaveStatus = ref('')
const message = ref('')
const messageError = ref(false)
const versionsOpen = ref(false)
const versionsLoading = ref(false)
const versions = ref<ArticleVersionVO[]>([])
const selectedVersion = ref<ArticleVersionVO | null>(null)
const rollingBack = ref(false)
let messageTimer: number | undefined
let autoSaveTimer: number | undefined
let lastSavedSnapshot = ''

/** 创作表单：在原有字段基础上补充专栏信息 */
type StudioFormPayload = StudioArticlePayload & {
  seriesId: number | null
  seriesSort: number
}

const form = reactive<StudioFormPayload>({
  title: '',
  subtitle: '',
  slug: '',
  cover: '',
  summary: '',
  content: '',
  categoryId: null,
  seriesId: null,
  seriesSort: 0,
  tagIds: [],
  isTop: 0,
  isRecommend: 0,
  seoTitle: '',
  seoDescription: '',
  seoKeywords: '',
})

const topFlag = computed({
  get: () => form.isTop === 1,
  set: (value: boolean) => { form.isTop = value ? 1 : 0 },
})
const recommendFlag = computed({
  get: () => form.isRecommend === 1,
  set: (value: boolean) => { form.isRecommend = value ? 1 : 0 },
})

const statusTone = computed(() => {
  if (reviewStatus.value === 1) return 'pending'
  if (reviewStatus.value === 3) return 'rejected'
  if (reviewStatus.value === 2) return 'approved'
  return 'draft'
})

const statusLabel = computed(() => {
  if (reviewStatus.value === 1) return '待审核'
  if (reviewStatus.value === 3) return '审核未通过'
  if (reviewStatus.value === 2 && currentStatus.value === 3) return '预约发布'
  if (reviewStatus.value === 2) return '已通过审核'
  return '草稿'
})

const statusHint = computed(() => {
  if (reviewStatus.value === 1) return '管理员审核通过后自动发布'
  if (reviewStatus.value === 3) return '根据意见修改后可重新提交'
  if (reviewStatus.value === 2 && currentStatus.value === 3) return '到达预约时间后自动发布'
  if (reviewStatus.value === 2) return '修改并提交后将重新审核'
  return '尚未提交审核'
})

const shareTitle = computed(() => {
  if (reviewStatus.value === 2) return '文章已公开'
  return '审核通过后可公开分享'
})

const shareHint = computed(() => {
  if (reviewStatus.value === 2) return '读者可以通过链接直接访问。'
  return '也可以先把邀请码发给朋友，一起完成这篇文章。'
})

const versionDiff = computed(() => diffLines(selectedVersion.value?.content || '', form.content || ''))

function currentSnapshot() {
  return JSON.stringify({
    ...form,
    tagIds: form.tagIds ?? [],
  })
}

function buildPayload(targetStatus: number): StudioFormPayload {
  return {
    ...form,
    categoryId: form.categoryId ?? null,
    // 专栏信息随文章一起提交（seriesId 为空表示不加入专栏）
    seriesId: form.seriesId ?? null,
    seriesSort: form.seriesSort ?? 0,
    tagIds: form.tagIds ?? [],
    status: targetStatus,
    scheduledPublishTime: targetStatus === 1 ? fromDateTimeLocalInput(scheduleInput.value) : null,
  }
}

function applyArticleToForm(article: ArticleVO & { reviewStatus?: number; reviewRemark?: string; myRole?: string | null }) {
  Object.assign(form, {
    title: article.title,
    subtitle: article.subtitle || '',
    slug: article.slug,
    cover: article.cover || '',
    summary: article.summary || '',
    content: article.content || '',
    categoryId: article.categoryId ?? null,
    seriesId: article.seriesId ?? null,
    seriesSort: article.seriesSort ?? 0,
    tagIds: (article.tags || []).map((tag) => tag.id),
    isTop: article.isTop || 0,
    isRecommend: article.isRecommend || 0,
    seoTitle: article.seoTitle || '',
    seoDescription: article.seoDescription || '',
    seoKeywords: article.seoKeywords || '',
  })
  scheduleInput.value = toDateTimeLocalInput(article.scheduledPublishTime)
  reviewStatus.value = article.reviewStatus ?? 0
  currentStatus.value = article.status ?? 0
  reviewRemark.value = article.reviewRemark || ''
  wasPublished.value = article.status === 1 && article.reviewStatus === 2
  savedAt.value = formatDateTime(article.updateTime)
  lastSavedSnapshot = currentSnapshot()
}

async function loadVersions() {
  if (!articleId.value) return
  versionsLoading.value = true
  try {
    versions.value = await listStudioArticleVersions(articleId.value)
  } catch (error) {
    flash((error as Error).message, true)
  } finally {
    versionsLoading.value = false
  }
}

async function openVersions() {
  versionsOpen.value = true
  selectedVersion.value = null
  await loadVersions()
}

async function selectVersion(version: ArticleVersionVO) {
  if (!articleId.value) return
  try {
    selectedVersion.value = await getStudioArticleVersion(articleId.value, version.id)
  } catch (error) {
    flash((error as Error).message, true)
  }
}

async function rollbackSelected() {
  if (!articleId.value || !selectedVersion.value || rollingBack.value) return
  if (!window.confirm(`确定回滚到 v${selectedVersion.value.versionNo}？回滚后文章将回到草稿状态。`)) return
  rollingBack.value = true
  try {
    const article = await rollbackStudioArticleVersion(articleId.value, selectedVersion.value.id)
    applyArticleToForm(article)
    myRole.value = ((article as ArticleVO & { myRole?: 'OWNER' | 'EDITOR' }).myRole) || myRole.value
    const versionNo = selectedVersion.value.versionNo
    selectedVersion.value = null
    await loadVersions()
    flash(`已回滚到 v${versionNo}，当前内容已恢复为草稿`)
  } catch (error) {
    flash((error as Error).message, true)
  } finally {
    rollingBack.value = false
  }
}

async function autoSaveDraft() {
  if (loading.value || saving.value || autoSaving.value || !form.title.trim()) return
  if (articleId.value && !(reviewStatus.value === 0 || reviewStatus.value === 3)) return
  if (currentSnapshot() === lastSavedSnapshot) return
  autoSaving.value = true
  autoSaveStatus.value = '自动保存中…'
  try {
    const payload = buildPayload(0)
    const article = articleId.value
      ? await updateStudioArticle(articleId.value, payload)
      : await createStudioArticle(payload)
    if (!articleId.value) {
      await router.replace({ name: 'studio-edit', params: { id: article.id } })
      myRole.value = 'OWNER'
    }
    if (!form.slug && article.slug) form.slug = article.slug
    reviewStatus.value = article.reviewStatus ?? 0
    currentStatus.value = article.status ?? 0
    wasPublished.value = article.status === 1 && article.reviewStatus === 2
    savedAt.value = formatDateTime(article.updateTime)
    lastSavedSnapshot = currentSnapshot()
    autoSaveStatus.value = '草稿已自动保存'
    if (versionsOpen.value) void loadVersions()
  } catch {
    autoSaveStatus.value = '自动保存失败，请手动保存'
  } finally {
    autoSaving.value = false
  }
}

function flash(text: string, error = false) {
  message.value = text
  messageError.value = error
  if (messageTimer) window.clearTimeout(messageTimer)
  messageTimer = window.setTimeout(() => { message.value = '' }, 3200)
}

function toggleTag(id: number) {
  const list = form.tagIds ? [...form.tagIds] : []
  const index = list.indexOf(id)
  if (index >= 0) list.splice(index, 1)
  else list.push(id)
  form.tagIds = list
}

/** 写作页侧栏灵感面板：把 AI 提纲按需填进标题 / 正文 */
function applyInspiration(payload: { title?: string; outline: string }) {
  const outline = (payload.outline || '').trim()
  const nextTitle = (payload.title || '').trim()
  if (!outline && !nextTitle) {
    flash('没有可带入的内容', true)
    return
  }
  if (!form.title.trim() && nextTitle) form.title = nextTitle
  if (outline) {
    const current = form.content || ''
    form.content = current.trim() ? `${current.replace(/\s+$/, '')}\n\n${outline}` : outline
  }
  flash('已把灵感提纲带入正文')
}

/** 从灵感箱跳转过来时，把 sessionStorage 里的草稿填进空白的写作页 */
function restoreInspirationDraft() {
  const draft = readInspirationDraft()
  if (!draft) return
  clearInspirationDraft()
  if (form.title.trim() || (form.content || '').trim()) return
  const outline = (draft.outline || '').trim()
  const body = (draft.content || '').trim()
  if (!form.title.trim()) {
    form.title = (draft.title || '').trim() || body.slice(0, 60)
  }
  if (!(form.content || '').trim()) {
    form.content = outline || body
  }
  if (outline || body) {
    flash('已带入灵感内容，继续补充细节吧')
  }
}

async function loadOptions() {
  try {
    const [categoryList, tagList] = await Promise.all([listStudioCategories(), listStudioTags()])
    categories.value = categoryList
    tags.value = tagList
  } catch {
    // 分类/标签失败不阻塞写作
  }
  try {
    seriesList.value = await getSeriesList()
  } catch {
    // 专栏加载失败不阻塞写作
  }
}

async function loadArticle() {
  if (!articleId.value) {
    reviewStatus.value = 0
    lastSavedSnapshot = currentSnapshot()
    return
  }
  loading.value = true
  try {
    const article = await getStudioArticle(articleId.value)
    applyArticleToForm(article)
    myRole.value = article.myRole || null
    if (article.myRole === 'OWNER' || article.myRole === 'EDITOR') {
      const list = await listArticleCollaborators(article.id)
      collaborators.value = list.filter((person) => person.role !== 'OWNER')
    }
    if (article.myRole === 'OWNER') {
      // 刷新页面后恢复仍在有效期内的邀请码，过期后由后端返回 null
      invite.value = await getArticleInvite(article.id).catch(() => null)
    }
  } catch (error) {
    loadError.value = (error as Error).message
  } finally {
    loading.value = false
  }
}

async function save(targetStatus: number) {
  if (saving.value || autoSaving.value) return
  if (!form.title.trim()) {
    flash('请先填写文章标题', true)
    return
  }
  if (targetStatus === 0 && wasPublished.value) {
    if (!window.confirm('保存草稿会暂时下线这篇已发布文章，直到重新提交并通过审核。确定继续？')) return
  }
  saving.value = targetStatus === 1 ? 'review' : 'draft'
  try {
    const payload = buildPayload(targetStatus)
    const article = articleId.value
      ? await updateStudioArticle(articleId.value, payload)
      : await createStudioArticle(payload)
    if (!articleId.value) {
      await router.replace({ name: 'studio-edit', params: { id: article.id } })
    }
    if (!form.slug && article.slug) form.slug = article.slug
    reviewStatus.value = article.reviewStatus ?? 0
    currentStatus.value = article.status ?? 0
    reviewRemark.value = article.reviewRemark || ''
    wasPublished.value = article.status === 1 && article.reviewStatus === 2
    myRole.value = article.myRole || 'OWNER'
    savedAt.value = formatDateTime(article.updateTime)
    autoSaveStatus.value = ''
    if (targetStatus === 0) scheduleInput.value = ''
    lastSavedSnapshot = currentSnapshot()
    const hasSchedule = targetStatus === 1 && payload.scheduledPublishTime
    flash(targetStatus === 1
      ? (hasSchedule ? '已提交预约发布申请，审核通过后按预约时间发布' : '已提交审核，请等待管理员处理')
      : '草稿已保存')
    if (versionsOpen.value) void loadVersions()
  } catch (error) {
    flash((error as Error).message, true)
  } finally {
    saving.value = ''
  }
}

async function generateInvite() {
  if (!articleId.value || inviting.value) return
  inviting.value = true
  try {
    invite.value = await generateArticleInvite(articleId.value)
    flash('邀请码已生成')
  } catch (error) {
    flash((error as Error).message, true)
  } finally {
    inviting.value = false
  }
}

async function copyInvite() {
  if (!invite.value) return
  await navigator.clipboard.writeText(invite.value.code)
  flash('邀请码已复制')
}

async function copyArticleLink() {
  if (!form.slug) {
    flash('请先保存文章以生成链接', true)
    return
  }
  await navigator.clipboard.writeText(`${location.origin}/journal/${form.slug}`)
  flash('文章链接已复制')
}

async function removeCollaborator(userId: number) {
  if (!articleId.value || removingId.value !== null) return
  if (!window.confirm('移除后对方将无法继续编辑这篇文章，确定？')) return
  removingId.value = userId
  try {
    await removeArticleCollaborator(articleId.value, userId)
    const list = await listArticleCollaborators(articleId.value)
    collaborators.value = list.filter((person) => person.role !== 'OWNER')
    // 移除协作者会使旧邀请码失效，重新读取当前有效码
    invite.value = await getArticleInvite(articleId.value).catch(() => null)
    flash('已移除协作者')
  } finally {
    removingId.value = null
  }
}

onMounted(async () => {
  await loadOptions()
  await loadArticle()
  restoreInspirationDraft()
  autoSaveTimer = window.setInterval(() => { void autoSaveDraft() }, 20000)
})

onBeforeUnmount(() => {
  if (autoSaveTimer) window.clearInterval(autoSaveTimer)
  if (messageTimer) window.clearTimeout(messageTimer)
})
</script>

<style scoped>
.editor-page {
  padding-bottom: 80px;
}
.editor-bar {
  position: sticky;
  top: 76px;
  z-index: 20;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  height: 54px;
  padding: 0 clamp(20px, 4vw, 64px);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--ink-rgb) / 0.9);
  backdrop-filter: blur(16px);
}
.bar-left,
.bar-actions {
  display: flex;
  align-items: center;
  gap: 14px;
}
.back {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.5);
}
.back:hover {
  color: rgb(var(--acid-rgb));
}
.bar-divider {
  width: 1px;
  height: 16px;
  background: rgb(var(--paper-rgb) / 0.15);
}
.bar-status {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
}
.bar-status.draft {
  color: rgb(var(--paper-rgb) / 0.45);
}
.bar-status.pending {
  color: rgb(var(--ember-rgb));
}
.bar-status.approved {
  color: rgb(var(--acid-rgb));
}
.bar-status.rejected {
  color: #ff7a7a;
}
.bar-saved {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.25);
}
.editor-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 32px;
  padding-top: 34px;
}
.doc-head {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 24px;
}
.title-input {
  width: 100%;
  background: transparent;
  border: 0;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.15);
  padding: 10px 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(30px, 4vw, 48px);
  font-weight: 600;
  letter-spacing: -0.04em;
  color: rgb(var(--paper-rgb));
  outline: none;
}
.title-input:focus {
  border-color: rgb(var(--acid-rgb));
}
.subtitle-input {
  background: transparent;
  border: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 18px;
  color: rgb(var(--paper-rgb) / 0.6);
  outline: none;
}
.summary-input {
  resize: vertical;
  background: rgb(var(--paper-rgb) / 0.03);
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  padding: 12px 14px;
  font-size: 13px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.75);
  outline: none;
}
.summary-input:focus {
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.review-banner {
  margin-bottom: 18px;
  padding: 14px 18px;
  border-left: 2px solid currentColor;
  background: rgb(var(--paper-rgb) / 0.03);
}
.review-banner strong {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
}
.review-banner p {
  margin: 4px 0;
  font-size: 12px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.55);
}
.review-banner span {
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.review-banner.pending {
  color: rgb(var(--ember-rgb));
}
.review-banner.rejected {
  color: #ff7a7a;
}
.review-banner.approved {
  color: rgb(var(--acid-rgb));
}
.doc-foot {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin-top: 26px;
  padding-top: 22px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.foot-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.foot-field label,
.field label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.35);
}
.foot-field :deep(input) {
  height: 40px;
}
.side-col {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
.panel {
  padding: 20px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.02);
}
.panel-label {
  margin: 0 0 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.22em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.status-card {
  display: flex;
  flex-direction: column;
  gap: 3px;
  margin-bottom: 18px;
  padding: 12px 14px;
  border: 1px solid currentColor;
}
.status-card strong {
  font-size: 13px;
}
.status-card span {
  font-size: 11px;
  opacity: 0.65;
}
.status-card.draft {
  color: rgb(var(--paper-rgb) / 0.5);
}
.status-card.pending {
  color: rgb(var(--ember-rgb));
}
.status-card.approved {
  color: rgb(var(--acid-rgb));
}
.status-card.rejected {
  color: #ff7a7a;
}
.field {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-top: 16px;
}
.select {
  height: 40px;
  padding: 0 10px;
  background: rgb(var(--paper-rgb) / 0.04);
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  color: rgb(var(--paper-rgb));
  font-size: 13px;
  outline: none;
}
.select option {
  background: rgb(var(--surface-rgb));
  color: rgb(var(--paper-rgb));
}
.tag-picker {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.tag-picker button {
  padding: 4px 8px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.05em;
  color: rgb(var(--paper-rgb) / 0.45);
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  transition: all 0.2s;
}
.tag-picker button.active {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.45);
  background: rgb(var(--acid-rgb) / 0.06);
}
.field-row {
  display: flex;
  gap: 20px;
  margin-top: 18px;
}
.switch {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.55);
}
.switch input {
  accent-color: rgb(var(--acid-rgb));
}
.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 8px;
}
.panel-head h3 {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 16px;
}
.owner-tag {
  padding: 2px 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.1em;
  color: rgb(var(--acid-rgb));
  border: 1px solid rgb(var(--acid-rgb) / 0.4);
}
.invite-box {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.invite-box p {
  margin: 0 0 10px;
  font-size: 11px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.4);
}
.invite-box small {
  display: block;
  margin-top: 8px;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.invite-code {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border: 1px dashed rgb(var(--acid-rgb) / 0.45);
  padding: 10px 14px;
}
.invite-code span {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 26px;
  letter-spacing: 0.25em;
  color: rgb(var(--acid-rgb));
}
.invite-code button {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.5);
}
.invite-code button:hover {
  color: rgb(var(--acid-rgb));
}
.people {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 16px;
}
.person {
  display: flex;
  align-items: center;
  gap: 10px;
}
.person-avatar {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  flex: none;
  overflow: hidden;
  border-radius: 999px;
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.6);
}
.person-avatar.owner {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.4);
}
.person-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.person div {
  display: flex;
  flex-direction: column;
  min-width: 0;
  flex: 1;
}
.person strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
  font-weight: 500;
}
.person small {
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.32);
}
.person .remove {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.person .remove:hover {
  color: rgb(var(--ember-rgb));
}
.person .remove:disabled {
  opacity: 0.45;
  cursor: wait;
}
.share-panel h3 {
  margin: 0 0 6px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 16px;
}
.share-panel p {
  margin: 0 0 14px;
  font-size: 11px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.4);
}
.copy-link {
  width: 100%;
  padding: 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.6);
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
}
.copy-link:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.45);
}
.loading,
.load-error {
  padding: 120px 20px;
  text-align: center;
  color: rgb(var(--paper-rgb) / 0.5);
}
.toast {
  position: fixed;
  left: 50%;
  bottom: 34px;
  z-index: 100;
  transform: translateX(-50%);
  padding: 12px 22px;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.06em;
  box-shadow: 0 12px 40px rgb(0 0 0 / 0.35);
}
.toast.error {
  background: rgb(var(--ember-rgb));
  color: #fff;
}
.toast-enter-active,
.toast-leave-active {
  transition: opacity 0.2s, transform 0.2s;
}
.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translate(-50%, 8px);
}
.auto-save {
  color: rgb(var(--acid-rgb) / 0.7);
}
.field-hint {
  display: block;
  margin-top: 6px;
  font-size: 11px;
  line-height: 1.5;
  color: rgb(var(--paper-rgb) / 0.35);
}
.share-panel .copy-link + .copy-link {
  margin-top: 8px;
}
.version-mask {
  position: fixed;
  inset: 0;
  z-index: 90;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: rgb(0 0 0 / 0.55);
  backdrop-filter: blur(4px);
}
.version-dialog {
  display: flex;
  flex-direction: column;
  width: min(1080px, 100%);
  max-height: 82vh;
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
  background: rgb(var(--ink-rgb));
  box-shadow: 0 24px 80px rgb(0 0 0 / 0.45);
}
.version-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 22px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.version-head h3 {
  margin: 4px 0 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 20px;
}
.version-close,
.rollback-btn {
  border: 1px solid rgb(var(--paper-rgb) / 0.2);
  padding: 7px 12px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.7);
}
.version-close:hover,
.rollback-btn:hover {
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--acid-rgb));
}
.version-body {
  display: grid;
  grid-template-columns: 240px minmax(0, 1fr);
  min-height: 0;
  flex: 1;
}
.version-list {
  overflow-y: auto;
  border-right: 1px solid rgb(var(--paper-rgb) / 0.1);
  padding: 10px;
}
.version-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  width: 100%;
  padding: 10px;
  text-align: left;
  color: rgb(var(--paper-rgb) / 0.75);
  border: 1px solid transparent;
}
.version-item:hover,
.version-item.active {
  border-color: rgb(var(--acid-rgb) / 0.45);
  background: rgb(var(--acid-rgb) / 0.06);
}
.version-item strong {
  font-size: 12px;
}
.version-item span,
.version-item small {
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.4);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.version-diff {
  display: flex;
  flex-direction: column;
  min-height: 0;
  padding: 14px 18px;
}
.version-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 12px;
}
.version-diff-tip {
  margin: 8px 0;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.4);
}
.diff-box {
  flex: 1;
  overflow: auto;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  line-height: 1.65;
}
.diff-line {
  display: flex;
  gap: 8px;
  padding: 0 8px;
  white-space: pre-wrap;
  word-break: break-all;
}
.diff-line.add {
  background: rgb(var(--acid-rgb) / 0.1);
  color: rgb(var(--acid-rgb));
}
.diff-line.remove {
  background: rgb(var(--ember-rgb) / 0.12);
  color: #ff9b7a;
}
.diff-no {
  flex: none;
  width: 44px;
  color: rgb(var(--paper-rgb) / 0.25);
  text-align: right;
  user-select: none;
}
.diff-sign {
  flex: none;
  width: 12px;
  user-select: none;
}
.version-empty {
  padding: 30px 10px;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.35);
}
@media (max-width: 1024px) {
  .editor-grid {
    grid-template-columns: 1fr;
  }
  .side-col {
    order: -1;
  }
}
@media (max-width: 640px) {
  .doc-foot {
    grid-template-columns: 1fr;
  }
  .bar-saved {
    display: none;
  }
}
</style>
