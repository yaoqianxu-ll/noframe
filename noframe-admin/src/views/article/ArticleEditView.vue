<template>
  <div>
    <div class="head-row">
      <div>
        <n-button text style="color: var(--a-muted); font-size: 12px" @click="router.push({ name: 'articles' })">← 返回文章列表</n-button>
        <h1 class="page-title" style="margin-top: 8px">{{ isEdit ? '编辑文章' : '写文章' }}</h1>
        <p class="page-desc">{{ isEdit ? `正在编辑：${form.title || '未命名'}` : 'Markdown 写作，支持代码高亮与实时预览。' }}</p>
      </div>
      <div class="head-actions">
        <span v-if="autoSaving" class="auto-saved">自动保存中…</span>
        <span v-else-if="autoSavedAt" class="auto-saved">已自动保存 {{ autoSavedAt }}</span>
        <n-button :loading="saving" @click="save(0)">存为草稿</n-button>
        <n-button type="primary" :loading="saving" @click="save(form.status === 3 ? 3 : 1)">
          {{ form.status === 3 ? '预约发布' : '发布文章' }}
        </n-button>
      </div>
    </div>

    <n-spin :show="loading">
      <div class="edit-grid">
        <n-card class="main-card">
          <n-input v-model:value="form.title" placeholder="输入文章标题…" class="title-input" maxlength="200" />
          <n-input v-model:value="form.subtitle" placeholder="副标题（可选）" class="sub-input" maxlength="255" />
          <n-input
            v-model:value="form.summary"
            type="textarea"
            placeholder="文章摘要，用于列表与 SEO 描述"
            :autosize="{ minRows: 2, maxRows: 4 }"
            maxlength="500"
            show-count
            class="summary-input"
          />
          <div class="ai-assist-row">
            <ArticleAiAssist :title="form.title" :content="form.content" @apply="handleAiApply" />
          </div>
          <MarkdownEditor v-model="form.content" :height="600" />
        </n-card>

        <div class="side">
          <n-card title="发布设置" size="small">
            <n-form label-placement="top">
              <n-form-item label="状态">
                <n-radio-group v-model:value="form.status">
                  <n-radio-button :value="0">草稿</n-radio-button>
                  <n-radio-button :value="1">已发布</n-radio-button>
                  <n-radio-button :value="2">已下线</n-radio-button>
                  <n-radio-button :value="3">定时发布</n-radio-button>
                </n-radio-group>
              </n-form-item>
              <n-form-item v-if="form.status === 3" label="预约发布时间">
                <n-date-picker v-model:value="scheduledTs" type="datetime" clearable style="width: 100%" />
              </n-form-item>
              <n-form-item label="封面">
                <ImageUploader v-model="form.cover" category="article" business="article-cover" />
              </n-form-item>
              <n-form-item label="分类">
                <n-select v-model:value="form.categoryId" :options="categoryOptions" placeholder="选择文章分类" clearable />
              </n-form-item>
              <n-form-item label="标签">
                <n-select v-model:value="form.tagIds" :options="tagOptions" multiple filterable placeholder="选择标签" />
              </n-form-item>
              <n-form-item label="所属专栏">
                <n-select
                  v-model:value="form.seriesId"
                  :options="seriesOptions"
                  placeholder="不加入专栏"
                  clearable
                />
              </n-form-item>
              <n-form-item label="专栏内排序">
                <n-input-number v-model:value="form.seriesSort" :min="0" style="width: 100%" placeholder="数字越小越靠前" />
              </n-form-item>
              <n-form-item label="Slug">
                <div class="slug-field">
                  <n-input v-model:value="form.slug" placeholder="留空自动生成" />
                  <n-button size="small" @click="generateSlug">生成</n-button>
                </div>
              </n-form-item>
              <div class="switch-row">
                <div>
                  <span>置顶</span>
                  <n-switch :value="form.isTop === 1" size="small" @update:value="(v: boolean) => (form.isTop = v ? 1 : 0)" />
                </div>
                <div>
                  <span>推荐</span>
                  <n-switch :value="form.isRecommend === 1" size="small" @update:value="(v: boolean) => (form.isRecommend = v ? 1 : 0)" />
                </div>
              </div>
            </n-form>
          </n-card>

          <n-card title="SEO 设置" size="small" style="margin-top: 16px">
            <n-form label-placement="top">
              <n-form-item label="SEO 标题">
                <n-input v-model:value="form.seoTitle" placeholder="默认使用文章标题" maxlength="200" />
              </n-form-item>
              <n-form-item label="SEO 描述">
                <n-input v-model:value="form.seoDescription" type="textarea" :autosize="{ minRows: 2, maxRows: 4 }" maxlength="500" />
              </n-form-item>
              <n-form-item label="SEO 关键词">
                <n-input v-model:value="form.seoKeywords" placeholder="使用英文逗号分隔" maxlength="255" />
              </n-form-item>
            </n-form>
          </n-card>

          <n-card v-if="isEdit" title="版本历史" size="small" style="margin-top: 16px">
            <p class="version-hint">每次保存都会记录快照，可对比差异并回滚。</p>
            <n-button size="small" block @click="openVersions">查看版本历史</n-button>
          </n-card>
        </div>
      </div>
    </n-spin>

    <div v-if="versionsOpen" class="version-mask" @click.self="versionsOpen = false">
      <div class="version-dialog">
        <div class="version-head">
          <div>
            <span class="version-eyebrow">VERSIONS</span>
            <h3>版本历史</h3>
          </div>
          <n-button size="small" quaternary @click="versionsOpen = false">关闭</n-button>
        </div>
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
              <span>{{ formatTime(item.createTime) }}<template v-if="item.editorName"> · {{ item.editorName }}</template></span>
              <small>{{ item.title }}</small>
            </button>
          </div>
          <div class="version-diff">
            <template v-if="selectedVersion">
              <div class="version-meta">
                <span>v{{ selectedVersion.versionNo }} · {{ selectedVersion.title }}</span>
                <n-button size="small" type="warning" :loading="rollingBack" @click="rollbackSelected">回滚到此版本</n-button>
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
            <div v-else class="version-empty">选择左侧版本查看与当前编辑内容的差异</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NDatePicker,
  NForm,
  NFormItem,
  NInput,
  NInputNumber,
  NRadioButton,
  NRadioGroup,
  NSelect,
  NSpin,
  NSwitch,
  useMessage,
} from 'naive-ui'
import MarkdownEditor from '@/components/MarkdownEditor.vue'
import ImageUploader from '@/components/ImageUploader.vue'
import ArticleAiAssist from '@/components/ArticleAiAssist.vue'
import {
  createArticle,
  getArticle,
  getArticleVersion,
  listArticleVersions,
  listCategories,
  listTags,
  rollbackArticleVersion,
  updateArticle,
  type ArticlePayload,
  type ArticleVersionVO,
  type ArticleVO,
  type CategoryVO,
  type TagVO,
} from '@/api/content'
import { listAdminSeries, type AdminSeriesVO } from '@/api/series'
import { diffLines } from '@/utils/diff'

const route = useRoute()
const router = useRouter()
const message = useMessage()

const articleId = computed(() => {
  const id = route.params.id
  if (!id) return null
  const value = Array.isArray(id) ? id[0] : id
  return value ? Number(value) : null
})
const isEdit = computed(() => articleId.value !== null)
const loading = ref(false)
const saving = ref(false)
const categories = ref<CategoryVO[]>([])
const tags = ref<TagVO[]>([])
const seriesList = ref<AdminSeriesVO[]>([])
const autoSavedAt = ref('')
const autoSaving = ref(false)
const versionsOpen = ref(false)
const versionsLoading = ref(false)
const versions = ref<ArticleVersionVO[]>([])
const selectedVersion = ref<ArticleVersionVO | null>(null)
const rollingBack = ref(false)
let autoSaveTimer: number | undefined
let lastSavedSnapshot = ''

const scheduledTs = computed<number | null>({
  get() {
    if (!form.scheduledPublishTime) return null
    const time = new Date(form.scheduledPublishTime.replace(' ', 'T')).getTime()
    return Number.isNaN(time) ? null : time
  },
  set(value: number | null) {
    form.scheduledPublishTime = value ? toBackendTime(value) : null
  },
})

const versionDiff = computed(() => diffLines(selectedVersion.value?.content || '', form.content || ''))

function toBackendTime(timestamp: number) {
  const date = new Date(timestamp)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function formatTime(value?: string | null) {
  return value ? value.replace('T', ' ').slice(0, 16) : ''
}

function currentSnapshot() {
  return JSON.stringify({ ...form, tagIds: form.tagIds ?? [] })
}

/** 应用 AI 摘要 / SEO / 标签建议（标签按名称匹配已有标签库） */
function handleAiApply(payload: {
  summary: string
  seoDescription: string
  seoKeywords: string
  tags: string[]
}) {
  if (payload.summary) form.summary = payload.summary
  if (payload.seoDescription) form.seoDescription = payload.seoDescription
  if (payload.seoKeywords) form.seoKeywords = payload.seoKeywords
  if (payload.tags?.length) {
    const normalized = payload.tags.map((name) => name.trim()).filter(Boolean)
    const matched = normalized
      .map((name) => tags.value.find((tag) => tag.name.toLowerCase() === name.toLowerCase()))
      .filter((tag): tag is TagVO => !!tag)
      .map((tag) => tag.id)
    if (matched.length) {
      form.tagIds = Array.from(new Set([...(form.tagIds ?? []), ...matched]))
    }
    const missing = normalized.filter(
      (name) => !tags.value.some((tag) => tag.name.toLowerCase() === name.toLowerCase()),
    )
    if (missing.length) {
      message.info(`以下建议标签尚未创建：${missing.join('、')}`)
    }
  }
  message.success('AI 建议已应用，可继续调整后保存')
}

const categoryOptions = computed(() => categories.value.map((c) => ({ label: c.name, value: c.id })))
const tagOptions = computed(() => tags.value.map((t) => ({ label: t.name, value: t.id })))
const seriesOptions = computed(() => seriesList.value.map((s) => ({ label: s.title, value: s.id })))

/** 文章表单：在原有文章字段基础上补充专栏信息 */
type ArticleFormPayload = ArticlePayload & {
  seriesId: number | null
  seriesSort: number
}

/** 后台文章详情可能携带专栏字段，这里用本地类型读取，避免改动公共 API 类型 */
type ArticleWithSeries = ArticleVO & { seriesId?: number | null; seriesSort?: number | null }

const form = reactive<ArticleFormPayload>({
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
  status: 0,
  isTop: 0,
  isRecommend: 0,
  seoTitle: '',
  seoDescription: '',
  seoKeywords: '',
})

async function loadOptions() {
  try {
    const [categoryList, tagList] = await Promise.all([listCategories('ARTICLE'), listTags()])
    categories.value = categoryList
    tags.value = tagList
  } catch (e) {
    message.error((e as Error).message)
  }
  try {
    seriesList.value = await listAdminSeries()
  } catch {
    // 专栏加载失败不影响文章编辑
  }
}

function applyArticleToForm(article: ArticleVO) {
  const withSeries = article as ArticleWithSeries
  Object.assign(form, {
    title: article.title,
    subtitle: article.subtitle,
    slug: article.slug,
    cover: article.cover,
    summary: article.summary,
    content: article.content || '',
    categoryId: article.categoryId ?? null,
    seriesId: withSeries.seriesId ?? null,
    seriesSort: withSeries.seriesSort ?? 0,
    tagIds: (article.tags || []).map((tag) => tag.id),
    status: article.status,
    isTop: article.isTop,
    isRecommend: article.isRecommend,
    seoTitle: article.seoTitle,
    seoDescription: article.seoDescription,
    seoKeywords: article.seoKeywords,
    scheduledPublishTime: article.scheduledPublishTime ?? null,
  })
  lastSavedSnapshot = currentSnapshot()
}

async function loadArticle() {
  if (!articleId.value) {
    lastSavedSnapshot = currentSnapshot()
    return
  }
  loading.value = true
  try {
    const article = await getArticle(articleId.value)
    applyArticleToForm(article)
  } catch (e) {
    message.error((e as Error).message)
    await router.push({ name: 'articles' })
  } finally {
    loading.value = false
  }
}

function generateSlug() {
  const base = form.title
    .toLowerCase()
    .replace(/[^a-z0-9\s-]/g, '')
    .trim()
    .replace(/\s+/g, '-')
    .replace(/-+/g, '-')
  if (!base) {
    message.warning('标题中没有可用的英文字符，请手动填写 Slug 或留空由系统生成')
    return
  }
  form.slug = base
}

async function save(status: number) {
  if (!form.title.trim()) {
    message.error('请填写文章标题')
    return
  }
  if (status === 3 && !form.scheduledPublishTime) {
    message.error('请选择预约发布时间')
    return
  }
  saving.value = true
  try {
    // 带上专栏信息，create 与 update 都保持一致（seriesId 为空表示不属于任何专栏）
    const payload: ArticleFormPayload = {
      ...form,
      status,
      categoryId: form.categoryId ?? null,
      seriesId: form.seriesId ?? null,
      seriesSort: form.seriesSort ?? 0,
      tagIds: form.tagIds ?? [],
      scheduledPublishTime: status === 3 ? form.scheduledPublishTime : null,
    }
    if (articleId.value) {
      await updateArticle(articleId.value, payload)
    } else {
      await createArticle(payload)
    }
    message.success(status === 3 ? '已设置预约发布' : status === 1 ? '文章已发布' : '文章已保存')
    await router.push({ name: 'articles' })
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

async function autoSaveDraft() {
  if (!articleId.value || loading.value || saving.value || autoSaving.value) return
  if (form.status !== 0 || !form.title.trim()) return
  if (currentSnapshot() === lastSavedSnapshot) return
  autoSaving.value = true
  try {
    const payload: ArticleFormPayload = {
      ...form,
      status: 0,
      categoryId: form.categoryId ?? null,
      seriesId: form.seriesId ?? null,
      seriesSort: form.seriesSort ?? 0,
      tagIds: form.tagIds ?? [],
      scheduledPublishTime: null,
    }
    const article = await updateArticle(articleId.value, payload)
    if (!form.slug && article.slug) form.slug = article.slug
    lastSavedSnapshot = currentSnapshot()
    const now = new Date()
    autoSavedAt.value = formatTime(`${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')} ${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}:${String(now.getSeconds()).padStart(2, '0')}`)
  } catch {
    autoSavedAt.value = ''
  } finally {
    autoSaving.value = false
  }
}

async function loadVersions() {
  if (!articleId.value) return
  versionsLoading.value = true
  try {
    versions.value = await listArticleVersions(articleId.value)
  } catch (e) {
    message.error((e as Error).message)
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
    selectedVersion.value = await getArticleVersion(articleId.value, version.id)
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function rollbackSelected() {
  if (!articleId.value || !selectedVersion.value || rollingBack.value) return
  const versionNo = selectedVersion.value.versionNo
  if (!window.confirm(`确定回滚到 v${versionNo}？当前正文与元数据将被替换为历史版本。`)) return
  rollingBack.value = true
  try {
    const article = await rollbackArticleVersion(articleId.value, selectedVersion.value.id)
    applyArticleToForm(article)
    selectedVersion.value = null
    await loadVersions()
    message.success(`已回滚到 v${versionNo}`)
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    rollingBack.value = false
  }
}

onMounted(async () => {
  await loadOptions()
  await loadArticle()
  autoSaveTimer = window.setInterval(() => { void autoSaveDraft() }, 20000)
})

onBeforeUnmount(() => {
  if (autoSaveTimer) window.clearInterval(autoSaveTimer)
})
</script>

<style scoped>
.head-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}
.head-actions {
  display: flex;
  gap: 12px;
}
.edit-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 18px;
}
.title-input :deep(input) {
  font-size: 24px;
  font-weight: 600;
  height: 52px;
}
.sub-input {
  margin-top: 12px;
}
.summary-input {
  margin: 12px 0 18px;
}
.side {
  min-width: 0;
}
.slug-field {
  display: flex;
  gap: 8px;
  width: 100%;
}
.switch-row {
  display: flex;
  gap: 28px;
  font-size: 13px;
  color: var(--a-text-2);
}
.switch-row > div {
  display: flex;
  align-items: center;
  gap: 10px;
}
.auto-saved {
  align-self: center;
  font-size: 11px;
  color: var(--a-muted);
}
.version-hint {
  margin: 0 0 12px;
  font-size: 12px;
  color: var(--a-text-3);
  line-height: 1.6;
}
.version-mask {
  position: fixed;
  inset: 0;
  z-index: 2000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: rgb(0 0 0 / 0.5);
}
.version-dialog {
  display: flex;
  flex-direction: column;
  width: min(1080px, 100%);
  max-height: 82vh;
  border: 1px solid var(--a-border);
  border-radius: 10px;
  background: var(--a-card);
  box-shadow: 0 24px 80px rgb(0 0 0 / 0.35);
  overflow: hidden;
}
.version-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid var(--a-border-soft);
}
.version-eyebrow {
  font-size: 10px;
  letter-spacing: 0.18em;
  color: var(--a-muted-2);
}
.version-head h3 {
  margin: 4px 0 0;
  font-size: 18px;
}
.version-body {
  display: grid;
  grid-template-columns: 240px minmax(0, 1fr);
  min-height: 0;
  flex: 1;
}
.version-list {
  overflow-y: auto;
  border-right: 1px solid var(--a-border-soft);
  padding: 8px;
}
.version-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  width: 100%;
  padding: 10px;
  border: 1px solid transparent;
  border-radius: 6px;
  background: transparent;
  color: var(--a-text-2);
  text-align: left;
  cursor: pointer;
}
.version-item:hover,
.version-item.active {
  border-color: var(--a-primary);
  background: rgb(var(--a-primary-rgb) / 0.06);
}
.version-item strong {
  font-size: 12px;
}
.version-item span,
.version-item small {
  font-size: 10px;
  color: var(--a-muted);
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
  color: var(--a-muted-2);
}
.diff-box {
  flex: 1;
  overflow: auto;
  border: 1px solid var(--a-border-soft);
  border-radius: 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', ui-monospace, monospace;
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
  background: rgb(0 180 90 / 0.14);
  color: var(--a-primary);
}
.diff-line.remove {
  background: rgb(220 60 30 / 0.14);
  color: #e46b4a;
}
.diff-no {
  flex: none;
  width: 44px;
  color: var(--a-muted-2);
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
  color: var(--a-muted);
}
.ai-assist-row {
  margin-top: 10px;
}
@media (max-width: 1200px) {
  .edit-grid {
    grid-template-columns: 1fr;
  }
}
</style>
