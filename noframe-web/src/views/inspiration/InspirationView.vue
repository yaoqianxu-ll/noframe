<template>
  <div class="inspiration container-nf py-14">
    <header class="insp-head">
      <div>
        <p class="eyebrow">INSPIRATION INBOX / 灵感箱</p>
        <h1 class="display-title mt-4 text-5xl md:text-7xl">Inspiration<span class="text-acid">.</span></h1>
        <p class="mt-5 max-w-xl text-sm leading-relaxed text-fog">
          一句话、一个链接、一张图，先收进来。写作时再让 AI 把它扩成提纲，直接带进编辑器。
        </p>
      </div>
      <div class="head-actions">
        <BaseButton variant="outline" size="md" @click="router.push({ name: 'studio' })">← 返回创作中心</BaseButton>
      </div>
    </header>

    <section class="capture">
      <div class="capture-head">
        <p class="eyebrow">QUICK CAPTURE</p>
        <span class="capture-count" :class="{ full: capture.content.length >= INSPIRATION_CONTENT_LIMIT }">
          {{ capture.content.length }} / {{ INSPIRATION_CONTENT_LIMIT }}
        </span>
      </div>

      <BaseTextarea
        v-model="capture.content"
        class="capture-text"
        rows="4"
        :maxlength="INSPIRATION_CONTENT_LIMIT"
        placeholder="此刻想到的一句话、一个标题、一段碎片…"
      />

      <div class="capture-grid">
        <div class="capture-field">
          <label>链接（可选）</label>
          <BaseInput v-model="capture.url" maxlength="1000" placeholder="https://" />
        </div>
        <div class="capture-field">
          <label>图片（可选，上传或粘贴地址）</label>
          <ImageUploadField v-model="capture.imageUrl" category="notes" business="inspiration" />
        </div>
      </div>

      <p v-if="shareNotice" class="share-notice">
        <span v-if="shareLoading" class="dot-spin" aria-hidden="true" />
        {{ shareNotice }}
      </p>

      <div class="capture-foot">
        <span class="capture-type">将保存为：<strong>{{ typeLabel(detectedType) }}</strong></span>
        <BaseButton :loading="saving" @click="submitCapture">收进灵感箱</BaseButton>
      </div>
    </section>

    <div class="list-head">
      <div class="tabs">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          type="button"
          :class="{ active: filterStatus === tab.value }"
          @click="switchTab(tab.value)"
        >
          {{ tab.label }}
        </button>
      </div>
      <div class="list-tools">
        <BaseInput v-model="keyword" placeholder="搜索内容或链接…" @keyup.enter="load(1)" />
        <BaseButton variant="outline" size="sm" @click="load(1)">搜索</BaseButton>
      </div>
    </div>

    <div v-if="loading" class="empty">正在读取灵感箱…</div>
    <div v-else-if="items.length === 0" class="empty">
      <p class="eyebrow">EMPTY INBOX</p>
      <h2 class="display-title mt-4 text-3xl">这里还没有灵感</h2>
      <p class="mt-3 text-sm text-fog">{{ emptyHint }}</p>
    </div>

    <div v-else class="card-list">
      <article v-for="item in items" :key="item.id" class="card">
        <div class="card-top">
          <span class="badge type" :class="item.type.toLowerCase()">{{ typeLabel(item.type) }}</span>
          <span class="badge source">{{ sourceLabel(item.source) }}</span>
          <span v-if="item.outline" class="badge outline">已生成提纲</span>
          <span class="card-time">{{ formatDateTime(item.createTime) }}</span>
        </div>

        <p class="card-content">{{ item.content }}</p>

        <a
          v-if="item.url"
          class="card-link"
          :href="item.url"
          target="_blank"
          rel="noopener noreferrer"
        >{{ item.url }}</a>

        <a
          v-if="item.imageUrl"
          class="card-thumb"
          :href="item.imageUrl"
          target="_blank"
          rel="noopener noreferrer"
        >
          <img :src="item.imageUrl" alt="灵感配图" loading="lazy" />
        </a>

        <div class="card-actions">
          <button type="button" :disabled="outlineGeneratingId === item.id" @click="openOutline(item)">
            {{ outlineGeneratingId === item.id ? 'AI 思考中…' : 'AI 生成提纲' }}
          </button>
          <button type="button" @click="goWrite(item)">去写作</button>
          <button v-if="item.status === 0" type="button" :disabled="updatingId === item.id" @click="changeStatus(item, 1)">
            标记已整理
          </button>
          <button v-if="item.status !== 2" type="button" :disabled="updatingId === item.id" @click="changeStatus(item, 2)">
            归档
          </button>
          <button type="button" class="danger" :disabled="removingId === item.id" @click="remove(item)">
            {{ removingId === item.id ? '删除中…' : '删除' }}
          </button>
        </div>
      </article>
    </div>

    <div v-if="total > pageSize" class="pager">
      <BaseButton variant="ghost" size="sm" :disabled="page <= 1" @click="load(page - 1)">上一页</BaseButton>
      <span>{{ page }} / {{ Math.max(1, Math.ceil(total / pageSize)) }}</span>
      <BaseButton
        variant="ghost"
        size="sm"
        :disabled="page >= Math.ceil(total / pageSize)"
        @click="load(page + 1)"
      >下一页</BaseButton>
    </div>

    <Teleport to="body">
      <Transition name="fade">
        <div v-if="outlineOpen" class="modal-mask" role="dialog" aria-modal="true" aria-label="AI 写作提纲" @click.self="closeOutline">
          <div class="modal-card">
            <header class="modal-head">
              <div>
                <p class="eyebrow">AI OUTLINE</p>
                <h2>写作提纲</h2>
              </div>
              <button type="button" class="modal-close" aria-label="关闭提纲" @click="closeOutline">
                <X :size="18" />
              </button>
            </header>

            <p v-if="outlineTarget" class="modal-source">{{ outlineTarget.content }}</p>

            <div v-if="outlineLoading" class="modal-loading">
              <span class="dot-spin" aria-hidden="true" />
              <p>AI 正在把这条灵感扩写成提纲，大约需要 10-30 秒…</p>
            </div>

            <template v-else>
              <p v-if="outlineError" class="modal-error">{{ outlineError }}</p>

              <div class="modal-field">
                <label>文章标题</label>
                <BaseInput v-model="outlineTitle" maxlength="200" placeholder="拟定标题（可修改）" />
              </div>
              <div class="modal-field">
                <label>提纲内容（Markdown，可修改）</label>
                <BaseTextarea
                  v-model="outlineText"
                  class="modal-textarea"
                  rows="12"
                  placeholder="提纲会出现在这里，先点“重新生成”让 AI 扩写"
                />
              </div>

              <div class="modal-foot">
                <button type="button" class="link-btn" :disabled="outlineLoading" @click="regenerateOutline">
                  重新生成
                </button>
                <button type="button" class="link-btn" :disabled="!outlineText.trim()" @click="copyOutline">
                  {{ copied ? '已复制' : '复制提纲' }}
                </button>
                <BaseButton size="sm" :disabled="!outlineText.trim()" @click="applyOutlineToWriting">带入写作</BaseButton>
              </div>
            </template>
          </div>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { X } from 'lucide-vue-next'
import BaseButton from '@/components/ui/BaseButton.vue'
import BaseInput from '@/components/ui/BaseInput.vue'
import BaseTextarea from '@/components/ui/BaseTextarea.vue'
import ImageUploadField from '@/components/studio/ImageUploadField.vue'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'
import { useToast } from '@/composables/useToast'
import { uploadFile } from '@/api/studio'
import {
  INSPIRATION_CONTENT_LIMIT,
  createInspiration,
  deleteInspiration,
  detectInspirationType,
  generateInspirationOutline,
  inspirationSourceLabel,
  inspirationTypeLabel,
  listInspirations,
  resolveInspirationContent,
  saveInspirationDraft,
  updateInspiration,
  type InspirationDraft,
  type InspirationStatus,
  type InspirationVO,
} from '@/api/inspirations'
import { formatDateTime } from '@/lib/utils'

const SHARE_CACHE_NAME = 'noframe-share-v1'
const SHARE_PAYLOAD_PATH = '/__share_payload__'
const SHARE_IMAGE_PATH = '/__share_image__'

interface SharePayload {
  title?: string
  text?: string
  url?: string
}

const route = useRoute()
const router = useRouter()
const toast = useToast()

const tabs: { label: string; value: InspirationStatus }[] = [
  { label: '收件箱', value: 0 },
  { label: '已整理', value: 1 },
  { label: '已归档', value: 2 },
]

const capture = reactive({
  content: '',
  url: '',
  imageUrl: '',
})

const items = ref<InspirationVO[]>([])
const loading = ref(true)
const saving = ref(false)
const filterStatus = ref<InspirationStatus>(0)
const keyword = ref('')
const page = ref(1)
const pageSize = 12
const total = ref(0)
const updatingId = ref<number | null>(null)
const removingId = ref<number | null>(null)

const shareLoading = ref(false)
const shareNotice = ref('')
const fromShare = ref(false)

const outlineOpen = ref(false)
const outlineTarget = ref<InspirationVO | null>(null)
const outlineTitle = ref('')
const outlineText = ref('')
const outlineLoading = ref(false)
const outlineError = ref('')
const outlineGeneratingId = ref<number | null>(null)
const copied = ref(false)

const detectedType = computed(() => detectInspirationType(capture.content, capture.url, capture.imageUrl))

const emptyHint = computed(() => {
  if (keyword.value.trim()) return '没有匹配的灵感，换个关键词试试。'
  if (filterStatus.value === 0) return '收件箱是空的，先在上面记一条。'
  if (filterStatus.value === 1) return '还没有标记为已整理的灵感。'
  return '归档区还是空的。'
})

useBodyScrollLock(() => outlineOpen.value)

function typeLabel(type?: string | null) {
  return inspirationTypeLabel(type)
}

function sourceLabel(source?: string | null) {
  return inspirationSourceLabel(source)
}

async function load(nextPage = page.value) {
  loading.value = true
  page.value = nextPage
  try {
    const data = await listInspirations({
      page: page.value,
      pageSize,
      status: filterStatus.value,
      keyword: keyword.value,
    })
    items.value = data.records || []
    total.value = data.total || 0
  } catch (error) {
    items.value = []
    total.value = 0
    toast.error((error as Error).message)
  } finally {
    loading.value = false
  }
}

function switchTab(value: InspirationStatus) {
  if (filterStatus.value === value) return
  filterStatus.value = value
  void load(1)
}

async function submitCapture() {
  if (saving.value) return
  const content = resolveInspirationContent(capture.content, capture.url, capture.imageUrl)
  if (!content) {
    toast.error('写点什么，或者贴一个链接 / 图片')
    return
  }
  saving.value = true
  try {
    const created = await createInspiration({
      content,
      type: detectedType.value,
      url: capture.url.trim() || undefined,
      imageUrl: capture.imageUrl.trim() || undefined,
      source: fromShare.value ? 'SHARE' : 'WEB',
    })
    capture.content = ''
    capture.url = ''
    capture.imageUrl = ''
    shareNotice.value = ''
    fromShare.value = false
    if (filterStatus.value === 0 && page.value === 1) {
      items.value = [created, ...items.value].slice(0, pageSize)
      total.value += 1
    } else {
      filterStatus.value = 0
      await load(1)
    }
    toast.success('已收进灵感箱')
  } catch (error) {
    toast.error((error as Error).message)
  } finally {
    saving.value = false
  }
}

async function changeStatus(item: InspirationVO, status: InspirationStatus) {
  if (updatingId.value !== null) return
  updatingId.value = item.id
  try {
    await updateInspiration(item.id, {
      content: item.content,
      type: item.type,
      url: item.url || undefined,
      imageUrl: item.imageUrl || undefined,
      status,
    })
    items.value = items.value.filter((row) => row.id !== item.id)
    total.value = Math.max(0, total.value - 1)
    toast.success(status === 1 ? '已标记为已整理' : '已归档')
  } catch (error) {
    toast.error((error as Error).message)
  } finally {
    updatingId.value = null
  }
}

async function remove(item: InspirationVO) {
  if (removingId.value !== null) return
  if (!window.confirm('删除后不可恢复，确定删除这条灵感？')) return
  removingId.value = item.id
  try {
    await deleteInspiration(item.id)
    items.value = items.value.filter((row) => row.id !== item.id)
    total.value = Math.max(0, total.value - 1)
    toast.success('灵感已删除')
  } catch (error) {
    toast.error((error as Error).message)
  } finally {
    removingId.value = null
  }
}

async function openOutline(item: InspirationVO) {
  outlineTarget.value = item
  outlineTitle.value = (item.outlineTitle || '').trim()
  outlineText.value = (item.outline || '').trim()
  outlineError.value = ''
  copied.value = false
  outlineOpen.value = true
  window.addEventListener('keydown', onKeydown)
  // 已经生成并保存过提纲时直接展示，避免重复消耗 AI 调用
  if (!outlineText.value) {
    await requestOutline(item)
  }
}

function closeOutline() {
  outlineOpen.value = false
  outlineLoading.value = false
  window.removeEventListener('keydown', onKeydown)
}

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape') closeOutline()
}

async function requestOutline(item: InspirationVO) {
  outlineLoading.value = true
  outlineGeneratingId.value = item.id
  outlineError.value = ''
  try {
    const result = await generateInspirationOutline(item.id)
    outlineTitle.value = (result.title || '').slice(0, 200)
    outlineText.value = (result.outline || '').trim()
    item.outline = outlineText.value
    item.outlineTitle = outlineTitle.value
    if (!outlineText.value) outlineError.value = 'AI 没有返回可用的提纲，请稍后重试'
  } catch (error) {
    outlineError.value = (error as Error).message || '生成提纲失败，请稍后重试'
  } finally {
    outlineLoading.value = false
    outlineGeneratingId.value = null
  }
}

async function regenerateOutline() {
  if (!outlineTarget.value || outlineLoading.value) return
  await requestOutline(outlineTarget.value)
}

async function copyOutline() {
  if (!outlineText.value.trim()) return
  try {
    await navigator.clipboard.writeText(outlineText.value)
    copied.value = true
    window.setTimeout(() => { copied.value = false }, 2000)
  } catch {
    toast.error('复制失败，请手动选择文本复制')
  }
}

function applyOutlineToWriting() {
  if (!outlineTarget.value) return
  goWrite(outlineTarget.value, outlineTitle.value, outlineText.value)
}

function goWrite(item: InspirationVO, title = '', outline = '') {
  const draft: InspirationDraft = {
    inspirationId: item.id,
    title: title.trim() || (item.outlineTitle || '').trim() || item.content.trim().slice(0, 60),
    outline: outline.trim() || (item.outline || '').trim(),
    content: item.content || '',
    url: item.url || '',
  }
  saveInspirationDraft(draft)
  closeOutline()
  void router.push({ name: 'studio-edit' })
}

/**
 * 读取 Service Worker 在 /share-target 暂存的分享内容：文本进表单，图片上传后回填地址。
 */
async function consumeShareTarget() {
  if (!('caches' in window)) return
  shareLoading.value = true
  shareNotice.value = '正在读取分享内容…'
  let filled = false
  try {
    const cache = await caches.open(SHARE_CACHE_NAME)
    const [payloadResponse, imageResponse] = await Promise.all([
      cache.match(SHARE_PAYLOAD_PATH),
      cache.match(SHARE_IMAGE_PATH),
    ])

    let payload: SharePayload = {}
    if (payloadResponse) {
      payload = await payloadResponse.json().catch(() => ({} as SharePayload))
      await cache.delete(SHARE_PAYLOAD_PATH)
    }

    const parts = [payload.title, payload.text]
      .filter((part): part is string => typeof part === 'string' && part.trim().length > 0)
    if (parts.length) {
      capture.content = parts.join('\n').slice(0, INSPIRATION_CONTENT_LIMIT)
      filled = true
    }
    if (payload.url) {
      capture.url = payload.url.slice(0, 1000)
      filled = true
    }

    if (imageResponse) {
      const blob = await imageResponse.blob()
      const rawName = imageResponse.headers.get('x-file-name') || 'shared-image.jpg'
      await cache.delete(SHARE_IMAGE_PATH)
      if (blob.size > 0) {
        try {
          const fileName = decodeURIComponent(rawName)
          const file = new File([blob], fileName, { type: blob.type || 'image/jpeg' })
          const uploaded = await uploadFile(file, 'notes', 'inspiration')
          capture.imageUrl = uploaded.url
          filled = true
        } catch (error) {
          shareNotice.value = `分享的图片上传失败：${(error as Error).message}`
          filled = true
        }
      }
    }

    if (filled) {
      fromShare.value = true
      shareNotice.value = '已从系统分享带入内容，确认后点“收进灵感箱”保存'
    }
  } catch (error) {
    shareNotice.value = `读取分享内容失败：${(error as Error).message}`
  } finally {
    shareLoading.value = false
  }
}

/**
 * 清掉地址栏里的 ?shared=1。
 * 这里不能走 router.replace：SiteShell 的 RouterView 以 route.fullPath 为 key，换 query 会整页重建并清空刚填好的表单。
 */
function clearSharedQuery() {
  if (!route.query.shared) return
  try {
    const url = new URL(window.location.href)
    url.searchParams.delete('shared')
    window.history.replaceState(window.history.state, '', `${url.pathname}${url.search}${url.hash}`)
  } catch {
    // 忽略：地址栏清理失败不影响功能
  }
}

onMounted(async () => {
  void load(1)
  if (route.query.shared === '1') {
    await consumeShareTarget()
    clearSharedQuery()
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
})
</script>

<style scoped>
.insp-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
}
.head-actions {
  display: flex;
  gap: 12px;
}

/* 捕获区 */
.capture {
  margin-top: 40px;
  padding: 20px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.02);
}
.capture-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}
.capture-count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.capture-count.full {
  color: rgb(var(--ember-rgb));
}
.capture-text {
  min-height: 110px;
}
.capture-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  margin-top: 16px;
}
.capture-field {
  display: flex;
  flex-direction: column;
  gap: 7px;
}
.capture-field label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.capture-field :deep(input) {
  height: 40px;
}
.share-notice {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 14px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: rgb(var(--acid-rgb));
}
.capture-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 18px;
  flex-wrap: wrap;
}
.capture-type {
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.45);
}
.capture-type strong {
  color: rgb(var(--acid-rgb));
}

/* 列表头 */
.list-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin: 40px 0 20px;
  flex-wrap: wrap;
}
.tabs {
  display: flex;
  gap: 4px;
}
.tabs button {
  padding: 8px 14px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.45);
  transition: all 0.2s;
}
.tabs button:hover {
  color: rgb(var(--paper-rgb) / 0.75);
}
.tabs button.active {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.45);
  background: rgb(var(--acid-rgb) / 0.06);
}
.list-tools {
  display: flex;
  align-items: center;
  gap: 8px;
}
.list-tools :deep(input) {
  height: 36px;
  width: 220px;
}

.empty {
  padding: 56px 0 64px;
}
.empty h2 {
  color: rgb(var(--paper-rgb));
}

/* 卡片 */
.card-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}
.card {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 18px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.02);
  transition: border-color 0.25s;
}
.card:hover {
  border-color: rgb(var(--paper-rgb) / 0.2);
}
.card-top {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.badge {
  padding: 2px 7px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  color: rgb(var(--paper-rgb) / 0.5);
}
.badge.type.text {
  color: rgb(var(--paper-rgb) / 0.6);
}
.badge.type.link {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.4);
}
.badge.type.image {
  color: rgb(var(--ember-rgb));
  border-color: rgb(var(--ember-rgb) / 0.4);
}
.badge.outline {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.4);
  background: rgb(var(--acid-rgb) / 0.06);
}
.card-time {
  margin-left: auto;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.25);
}
.card-content {
  margin: 0;
  font-size: 14px;
  line-height: 1.75;
  color: rgb(var(--paper-rgb) / 0.85);
  white-space: pre-wrap;
  word-break: break-word;
}
.card-link {
  font-size: 12px;
  color: rgb(var(--acid-rgb));
  word-break: break-all;
  text-decoration: underline;
  text-decoration-color: rgb(var(--acid-rgb) / 0.3);
  text-underline-offset: 4px;
}
.card-link:hover {
  text-decoration-color: rgb(var(--acid-rgb));
}
.card-thumb {
  display: block;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  overflow: hidden;
}
.card-thumb img {
  display: block;
  width: 100%;
  max-height: 220px;
  object-fit: cover;
}
.card-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: auto;
  padding-top: 6px;
}
.card-actions button {
  padding: 5px 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.55);
  transition: all 0.2s;
}
.card-actions button:hover:not(:disabled) {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.45);
}
.card-actions button:disabled {
  opacity: 0.5;
}
.card-actions button.danger:hover:not(:disabled) {
  color: rgb(var(--ember-rgb));
  border-color: rgb(var(--ember-rgb) / 0.5);
}

.pager {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  margin-top: 32px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.4);
}

/* 提纲弹窗 */
.modal-mask {
  position: fixed;
  inset: 0;
  z-index: 1200;
  display: grid;
  place-items: center;
  padding: 24px;
  background: rgb(10 10 11 / 0.55);
  backdrop-filter: blur(6px);
  -webkit-backdrop-filter: blur(6px);
}
.modal-card {
  width: min(680px, 100%);
  max-height: min(88vh, 760px);
  overflow-y: auto;
  padding: 24px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  background: rgb(var(--ink-rgb));
  color: rgb(var(--paper-rgb));
  box-shadow: 0 30px 100px rgb(0 0 0 / 0.45);
}
.modal-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
}
.modal-head h2 {
  margin: 6px 0 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 22px;
  font-weight: 600;
  letter-spacing: -0.02em;
}
.modal-close {
  color: rgb(var(--paper-rgb) / 0.4);
  transition: color 0.2s;
}
.modal-close:hover {
  color: rgb(var(--acid-rgb));
}
.modal-source {
  margin: 0 0 16px;
  padding: 12px 14px;
  border-left: 2px solid rgb(var(--acid-rgb) / 0.6);
  font-size: 12px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.55);
  white-space: pre-wrap;
  word-break: break-word;
}
.modal-loading {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 28px 0;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.5);
}
.modal-error {
  margin: 0 0 14px;
  padding: 10px 12px;
  border: 1px solid rgb(var(--ember-rgb) / 0.5);
  font-size: 12px;
  line-height: 1.6;
  color: rgb(var(--ember-rgb));
}
.modal-field {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-bottom: 14px;
}
.modal-field label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.modal-field :deep(input) {
  height: 40px;
}
.modal-textarea {
  min-height: 240px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 12px;
  line-height: 1.8;
}
.modal-foot {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  flex-wrap: wrap;
}
.link-btn {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.5);
  transition: color 0.2s;
}
.link-btn:hover:not(:disabled) {
  color: rgb(var(--acid-rgb));
}
.link-btn:disabled {
  opacity: 0.4;
}

.dot-spin {
  display: inline-block;
  width: 12px;
  height: 12px;
  flex: none;
  border-radius: 999px;
  border: 2px solid currentColor;
  border-top-color: transparent;
  animation: spin 0.8s linear infinite;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
@media (prefers-reduced-motion: reduce) {
  .fade-enter-active,
  .fade-leave-active {
    transition: none;
  }
  .dot-spin {
    animation: none;
  }
}

@media (max-width: 900px) {
  .capture-grid,
  .card-list {
    grid-template-columns: minmax(0, 1fr);
  }
  .list-tools :deep(input) {
    width: 100%;
  }
  .list-tools {
    width: 100%;
  }
  .list-head {
    align-items: stretch;
  }
  .modal-card {
    padding: 18px;
  }
}
@media (max-width: 640px) {
  .insp-head {
    align-items: flex-start;
  }
  .head-actions {
    width: 100%;
  }
  .tabs {
    width: 100%;
  }
  .tabs button {
    flex: 1;
    text-align: center;
  }
}
</style>
