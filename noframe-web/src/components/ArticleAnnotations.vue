<template>
  <section class="annotations container-nf">
    <header class="annotations-head">
      <div>
        <p class="eyebrow mb-3">HIGHLIGHTS</p>
        <h2 class="display-title text-3xl md:text-4xl">
          我的批注
          <span class="annotations-count">({{ annotations.length }})</span>
        </h2>
      </div>
      <p class="annotations-hint">选中正文文字即可划线批注 · 仅自己可见</p>
    </header>

    <!-- 未登录：一行低调提示，不占位 -->
    <p v-if="!auth.isLoggedIn" class="annotations-tip">
      <button type="button" class="annotations-login-btn" @click="goLogin">登录后可划线批注</button>
    </p>

    <p v-else-if="loading" class="annotations-tip">批注加载中…</p>
    <p v-else-if="loadError" class="annotations-tip error">{{ loadError }}</p>
    <p v-else-if="!annotations.length" class="annotations-tip">
      还没有批注 —— 在正文中选中一段文字，点浮出的「划线批注」。
    </p>

    <ul v-else class="annotations-list">
      <li
        v-for="item in annotations"
        :key="item.id"
        class="annotation-item"
        :class="{ active: activeId === item.id }"
      >
        <div class="annotation-item-head">
          <button type="button" class="annotation-quote" :title="item.quote" @click="focusAnnotation(item.id)">
            <span>{{ item.quote }}</span>
          </button>
          <time class="annotation-time">{{ formatDateTime(item.createTime) }}</time>
        </div>

        <template v-if="editingId === item.id">
          <textarea
            v-model="editNote"
            class="annotation-input"
            rows="2"
            maxlength="1000"
            placeholder="写点想法（可选）"
          />
          <div class="annotation-item-actions">
            <button
              type="button"
              class="annotation-action primary"
              :disabled="savingId === item.id"
              @click="saveEdit(item.id)"
            >
              {{ savingId === item.id ? '保存中…' : '保存' }}
            </button>
            <button
              type="button"
              class="annotation-action"
              :disabled="savingId === item.id"
              @click="cancelEdit"
            >
              取消
            </button>
          </div>
        </template>
        <template v-else>
          <p v-if="item.note" class="annotation-note">{{ item.note }}</p>
          <div class="annotation-item-actions">
            <button type="button" class="annotation-action" @click="startEdit(item)">编辑</button>
            <button
              type="button"
              class="annotation-action danger"
              :disabled="deletingId === item.id"
              @click="remove(item.id)"
            >
              {{ deletingId === item.id ? '删除中…' : '删除' }}
            </button>
          </div>
        </template>
      </li>
    </ul>

    <p v-if="feedback" class="annotations-feedback" :class="{ error: feedbackError }">{{ feedback }}</p>

    <!-- 新建批注：选区内的小输入浮层 -->
    <Teleport to="body">
      <div v-if="draft" ref="draftEl" class="annotation-draft" :style="draftStyle">
        <p class="annotation-draft-quote">{{ draft.quote }}</p>
        <textarea
          ref="draftInput"
          v-model="draftNote"
          class="annotation-input"
          rows="2"
          maxlength="1000"
          placeholder="写点想法（可选）"
          @keydown="onDraftKeydown"
        />
        <div class="annotation-draft-actions">
          <span class="annotation-draft-hint">{{ draftNote.length }} / 1000</span>
          <button type="button" class="annotation-action" :disabled="draftSaving" @click="cancelDraft">取消</button>
          <button
            type="button"
            class="annotation-action primary"
            :disabled="draftSaving"
            @click="saveDraft"
          >
            {{ draftSaving ? '保存中…' : '保存划线' }}
          </button>
        </div>
        <p v-if="draftError" class="annotation-draft-error">{{ draftError }}</p>
      </div>
    </Teleport>
  </section>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch, type CSSProperties } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  createAnnotation,
  deleteAnnotation,
  listArticleAnnotations,
  updateAnnotation,
  type AnnotationSelection,
  type AnnotationVO,
} from '@/api/annotation'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/lib/utils'

const props = defineProps<{
  articleId: number | null
  contentEl: HTMLElement | null
  /** 正文 HTML：重新渲染（换文章 / 内容变化）后需要重新应用高亮 */
  contentKey?: string
}>()

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const annotations = ref<AnnotationVO[]>([])
const loading = ref(false)
const loadError = ref('')
const feedback = ref('')
const feedbackError = ref(false)
const activeId = ref<number | null>(null)

const editingId = ref<number | null>(null)
const editNote = ref('')
const savingId = ref<number | null>(null)
const deletingId = ref<number | null>(null)

const draft = ref<AnnotationSelection | null>(null)
const draftNote = ref('')
const draftSaving = ref(false)
const draftError = ref('')
const draftEl = ref<HTMLElement | null>(null)
const draftInput = ref<HTMLTextAreaElement | null>(null)

/* ---------------- 正文高亮 ---------------- */

const MARK_CLASS = 'annotation-mark'
// 这些子树里的文本不包裹 mark（SVG / MathML 里 <mark> 非法），但偏移量仍按全部文本节点计算
const SKIP_ANCESTOR_SELECTOR = 'svg, math, annotation, script, style, noscript, textarea'

interface TextSegment {
  node: Text
  start: number
  end: number
}

let applying = false
let applyTimer: number | undefined
let flashTimer: number | undefined
let pendingFlashId: number | null = null
let observer: MutationObserver | null = null

/** 正文容器内所有文本节点按文档顺序拼接（与 Range#toString 的文本口径一致） */
function collectSegments(container: HTMLElement): { segments: TextSegment[]; text: string } {
  const segments: TextSegment[] = []
  let total = 0
  const walker = document.createTreeWalker(container, NodeFilter.SHOW_TEXT)
  let current = walker.nextNode()
  while (current) {
    const node = current as Text
    const length = node.data.length
    if (length > 0) {
      segments.push({ node, start: total, end: total + length })
      total += length
    }
    current = walker.nextNode()
  }
  return { segments, text: segments.map((segment) => segment.node.data).join('') }
}

function isSkipped(container: HTMLElement, node: Text): boolean {
  const ancestor = node.parentElement?.closest(SKIP_ANCESTOR_SELECTOR)
  return !!ancestor && container.contains(ancestor)
}

/** 拆掉全部旧高亮并合并文本节点，保证 textContent 不变 */
function clearHighlights(container: HTMLElement) {
  const marks = Array.from(container.querySelectorAll<HTMLElement>(`mark.${MARK_CLASS}`))
  for (const mark of marks) {
    const parent = mark.parentNode
    if (!parent) continue
    while (mark.firstChild) parent.insertBefore(mark.firstChild, mark)
    parent.removeChild(mark)
  }
  if (marks.length) container.normalize()
}

function resolveRange(
  annotation: AnnotationVO,
  text: string,
): { start: number; end: number } | null {
  const total = text.length
  const quote = annotation.quote ?? ''
  const start = Math.max(0, Math.min(annotation.startOffset, total))
  const end = Math.max(0, Math.min(annotation.endOffset, total))
  if (end > start && (!quote || text.slice(start, end) === quote)) {
    return { start, end }
  }
  // 偏移已过期（正文改动过）：退化为按 quote 在正文里重新定位
  if (!quote) return null
  const fromStale = text.indexOf(quote, start)
  const index = fromStale >= 0 ? fromStale : text.indexOf(quote)
  if (index < 0) return null
  return { start: index, end: index + quote.length }
}

/** 给 [start, end) 文本包裹 mark，支持跨节点与重叠区间 */
function wrapRange(container: HTMLElement, start: number, end: number, annotationId: number): boolean {
  if (end <= start) return false
  const { segments } = collectSegments(container)
  const targets: Array<{ node: Text; from: number; to: number }> = []
  for (const segment of segments) {
    if (segment.end <= start || segment.start >= end) continue
    if (isSkipped(container, segment.node)) continue
    const from = Math.max(0, start - segment.start)
    const to = Math.min(segment.end - segment.start, end - segment.start)
    if (to > from) targets.push({ node: segment.node, from, to })
  }
  if (!targets.length) return false
  for (const target of targets) {
    let node = target.node
    let to = target.to
    if (target.from > 0) {
      node = node.splitText(target.from)
      to -= target.from
    }
    if (to < node.data.length) node.splitText(to)
    const mark = document.createElement('mark')
    mark.className = MARK_CLASS
    mark.dataset.annotationId = String(annotationId)
    node.parentNode?.insertBefore(mark, node)
    mark.appendChild(node)
  }
  return true
}

function applyHighlights() {
  const container = props.contentEl
  if (!container) return
  applying = true
  try {
    clearHighlights(container)
    const list = annotations.value
    if (list.length) {
      const { text } = collectSegments(container)
      const resolved = list
        .map((item) => ({ id: item.id, range: resolveRange(item, text) }))
        .filter((item): item is { id: number; range: { start: number; end: number } } => item.range !== null)
        // 短区间先包，长区间后包，重叠时形成嵌套高亮而不是割裂的碎片
        .sort((a, b) => (a.range.end - a.range.start) - (b.range.end - b.range.start))
      for (const item of resolved) {
        wrapRange(container, item.range.start, item.range.end, item.id)
      }
    }
    // 刚新建的批注：高亮落地后闪一下提示位置
    if (pendingFlashId != null) {
      const mark = findMark(container, pendingFlashId)
      pendingFlashId = null
      if (mark) flashMark(mark)
    }
  } finally {
    // MutationObserver 回调是微任务，晚于本任务；用宏任务复位标记避免自己触发自己
    window.setTimeout(() => {
      applying = false
    }, 0)
  }
}

function scheduleApply(delay = 120) {
  window.clearTimeout(applyTimer)
  applyTimer = window.setTimeout(applyHighlights, delay)
}

function observeContainer(container: HTMLElement | null) {
  observer?.disconnect()
  observer = null
  if (!container) return
  observer = new MutationObserver(() => {
    if (applying) return
    // 正文被外部改写（mermaid 渲染、代码运行面板插入等）后重新应用高亮
    scheduleApply(180)
  })
  observer.observe(container, { childList: true, subtree: true, characterData: true })
}

function findMark(container: HTMLElement, id: number): HTMLElement | null {
  return container.querySelector<HTMLElement>(`mark.${MARK_CLASS}[data-annotation-id="${id}"]`)
}

function flashMark(mark: HTMLElement) {
  mark.classList.add('is-flash')
  window.clearTimeout(flashTimer)
  flashTimer = window.setTimeout(() => mark.classList.remove('is-flash'), 1500)
}

function focusAnnotation(id: number) {
  const container = props.contentEl
  if (!container) return
  applyHighlights()
  const mark = findMark(container, id)
  if (!mark) {
    setFeedback('正文已更新，这条批注的高亮未能定位', true)
    return
  }
  setFeedback('')
  activeId.value = id
  mark.scrollIntoView({ behavior: 'smooth', block: 'center' })
  flashMark(mark)
}

/* ---------------- 列表加载 ---------------- */

function setFeedback(message: string, isError = false) {
  feedback.value = message
  feedbackError.value = isError
}

function goLogin() {
  void router.push({ name: 'login', query: { redirect: route.fullPath } })
}

async function loadAnnotations() {
  const articleId = props.articleId
  // 换文章 / 换登录态时先清空，避免旧批注高亮挂在新正文上
  annotations.value = []
  loadError.value = ''
  if (!articleId || !auth.isLoggedIn) {
    return
  }
  loading.value = true
  try {
    annotations.value = await listArticleAnnotations(articleId)
  } catch (e) {
    annotations.value = []
    loadError.value = (e as Error).message || '批注加载失败'
  } finally {
    loading.value = false
  }
}

/* ---------------- 新建 / 编辑 / 删除 ---------------- */

function sortAnnotations(list: AnnotationVO[]): AnnotationVO[] {
  return [...list].sort((a, b) => a.startOffset - b.startOffset || a.id - b.id)
}

function beginAnnotate(selection: AnnotationSelection) {
  draftNote.value = ''
  draftError.value = ''
  draft.value = selection
  void nextTick(() => draftInput.value?.focus())
}

function closeDraft() {
  draft.value = null
  draftNote.value = ''
  draftError.value = ''
  detachDraftListeners()
}

function cancelDraft() {
  if (draftSaving.value) return
  closeDraft()
}

function onDraftKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape') {
    event.preventDefault()
    cancelDraft()
    return
  }
  if (event.key === 'Enter' && (event.metaKey || event.ctrlKey)) {
    event.preventDefault()
    void saveDraft()
  }
}

async function saveDraft() {
  const selection = draft.value
  const articleId = props.articleId
  if (!selection || !articleId || draftSaving.value) return
  draftSaving.value = true
  draftError.value = ''
  try {
    const created = await createAnnotation(articleId, {
      quote: selection.quote,
      startOffset: selection.startOffset,
      endOffset: selection.endOffset,
      note: draftNote.value.trim() || null,
    })
    annotations.value = sortAnnotations([...annotations.value, created])
    closeDraft()
    setFeedback('')
    activeId.value = created.id
    // 列表变化会触发重新应用高亮，落地时闪一下新批注
    pendingFlashId = created.id
  } catch (e) {
    draftError.value = (e as Error).message || '保存失败'
  } finally {
    draftSaving.value = false
  }
}

function startEdit(item: AnnotationVO) {
  editingId.value = item.id
  editNote.value = item.note ?? ''
  activeId.value = item.id
}

function cancelEdit() {
  editingId.value = null
  editNote.value = ''
}

async function saveEdit(id: number) {
  if (savingId.value === id) return
  savingId.value = id
  setFeedback('')
  try {
    const updated = await updateAnnotation(id, editNote.value.trim())
    annotations.value = annotations.value.map((item) => (item.id === id ? updated : item))
    cancelEdit()
    await nextTick()
    applyHighlights()
  } catch (e) {
    setFeedback((e as Error).message || '保存失败', true)
  } finally {
    savingId.value = null
  }
}

async function remove(id: number) {
  if (deletingId.value === id) return
  if (!window.confirm('删除这条批注？')) return
  deletingId.value = id
  setFeedback('')
  try {
    await deleteAnnotation(id)
    annotations.value = annotations.value.filter((item) => item.id !== id)
    if (editingId.value === id) cancelEdit()
    if (activeId.value === id) activeId.value = null
    await nextTick()
    applyHighlights()
  } catch (e) {
    setFeedback((e as Error).message || '删除失败', true)
  } finally {
    deletingId.value = null
  }
}

/* ---------------- 新建浮层定位与关闭 ---------------- */

const DRAFT_WIDTH = 288
const DRAFT_HEIGHT = 172

const draftStyle = computed<CSSProperties>(() => {
  const rect = draft.value?.rect
  if (!rect) return { left: '0px', top: '0px' }
  const width = Math.min(DRAFT_WIDTH, window.innerWidth - 16)
  const left = Math.min(Math.max(rect.left, 8), Math.max(8, window.innerWidth - width - 8))
  let top = rect.bottom + 10
  if (top + DRAFT_HEIGHT > window.innerHeight - 8) {
    top = rect.top - DRAFT_HEIGHT - 10
  }
  if (top < 8) top = 8
  return { left: `${left}px`, top: `${top}px`, width: `${width}px` }
})

function onDocumentMouseDown(event: MouseEvent) {
  const target = event.target as Node | null
  if (target && draftEl.value?.contains(target)) return
  cancelDraft()
}

function attachDraftListeners() {
  document.addEventListener('mousedown', onDocumentMouseDown, true)
}

function detachDraftListeners() {
  document.removeEventListener('mousedown', onDocumentMouseDown, true)
}

/* ---------------- 生命周期 ---------------- */

watch(
  () => [props.articleId, auth.isLoggedIn] as const,
  () => {
    void loadAnnotations()
  },
  { immediate: true },
)

watch(
  () => props.contentEl,
  (el) => {
    observeContainer(el)
    scheduleApply(0)
  },
  { immediate: true, flush: 'post' },
)

watch(
  () => props.contentKey,
  async () => {
    await nextTick()
    scheduleApply(60)
  },
)

watch(annotations, () => {
  scheduleApply(0)
})

watch(draft, (value) => {
  if (value) {
    attachDraftListeners()
  } else {
    detachDraftListeners()
  }
})

onBeforeUnmount(() => {
  observer?.disconnect()
  observer = null
  window.clearTimeout(applyTimer)
  window.clearTimeout(flashTimer)
  detachDraftListeners()
  if (props.contentEl) clearHighlights(props.contentEl)
})

defineExpose({ beginAnnotate })
</script>

<style scoped>
.annotations {
  margin-top: 56px;
}
.annotations-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
  padding-bottom: 20px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.annotations-count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 12px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.annotations-hint {
  margin: 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.annotations-tip {
  margin: 18px 0 0;
  font-size: 12.5px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.4);
}
.annotations-tip.error {
  color: rgb(var(--ember-rgb));
}
.annotations-login-btn {
  padding: 0;
  background: none;
  border: 0;
  color: rgb(var(--acid-rgb) / 0.75);
  font-family: inherit;
  font-size: 12.5px;
  text-decoration: underline;
  text-underline-offset: 4px;
  cursor: pointer;
  transition: color 0.2s;
}
.annotations-login-btn:hover {
  color: rgb(var(--acid-rgb));
}
.annotations-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin: 20px 0 0;
  padding: 0;
  list-style: none;
}
.annotation-item {
  padding: 16px 18px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.015);
  transition: border-color 0.2s, background 0.2s;
}
.annotation-item.active {
  border-color: rgb(var(--acid-rgb) / 0.45);
  background: rgb(var(--acid-rgb) / 0.05);
}
.annotation-item-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}
.annotation-quote {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  padding: 0;
  border: 0;
  background: none;
  text-align: left;
  font-family: inherit;
  font-size: 13.5px;
  line-height: 1.65;
  color: rgb(var(--paper-rgb) / 0.62);
  border-left: 2px solid rgb(var(--acid-rgb) / 0.5);
  padding-left: 10px;
  cursor: pointer;
  transition: color 0.2s;
}
.annotation-quote:hover {
  color: rgb(var(--paper-rgb) / 0.85);
}
.annotation-time {
  flex: none;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.28);
  white-space: nowrap;
  padding-top: 2px;
}
.annotation-note {
  margin: 10px 0 0;
  font-size: 13px;
  line-height: 1.75;
  color: rgb(var(--paper-rgb) / 0.78);
  white-space: pre-wrap;
  word-break: break-word;
}
.annotation-input {
  display: block;
  width: 100%;
  margin-top: 10px;
  padding: 8px 10px;
  resize: vertical;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  border-radius: 6px;
  background: rgb(var(--paper-rgb) / 0.03);
  color: rgb(var(--paper-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 13px;
  line-height: 1.6;
  outline: none;
}
.annotation-input::placeholder {
  color: rgb(var(--paper-rgb) / 0.3);
}
.annotation-input:focus {
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.annotation-item-actions {
  display: flex;
  gap: 8px;
  margin-top: 12px;
}
.annotation-action {
  padding: 4px 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  background: transparent;
  color: rgb(var(--paper-rgb) / 0.5);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  cursor: pointer;
  transition: color 0.2s, border-color 0.2s, background 0.2s;
}
.annotation-action:hover:not(:disabled) {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.annotation-action.primary {
  color: rgb(var(--on-acid-rgb));
  border-color: rgb(var(--acid-rgb));
  background: rgb(var(--acid-rgb));
}
.annotation-action.primary:hover:not(:disabled) {
  color: rgb(var(--on-acid-rgb));
  background: rgb(var(--acid-rgb) / 0.88);
}
.annotation-action.danger:hover:not(:disabled) {
  color: rgb(var(--ember-rgb));
  border-color: rgb(var(--ember-rgb) / 0.6);
}
.annotation-action:disabled {
  opacity: 0.5;
  cursor: default;
}
.annotations-feedback {
  margin: 14px 0 0;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.45);
}
.annotations-feedback.error {
  color: rgb(var(--ember-rgb));
}

/* 新建批注浮层 */
.annotation-draft {
  position: fixed;
  z-index: 960;
  padding: 10px 12px 12px;
  border: 1px solid rgb(var(--acid-rgb) / 0.45);
  border-radius: 8px;
  background: rgb(var(--ink-rgb) / 0.98);
  box-shadow: 0 20px 60px rgb(0 0 0 / 0.45);
}
.annotation-draft-quote {
  margin: 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  font-size: 12px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.55);
}
.annotation-draft-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 10px;
}
.annotation-draft-hint {
  margin-right: auto;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.28);
}
.annotation-draft-error {
  margin: 8px 0 0;
  font-size: 11px;
  line-height: 1.5;
  color: rgb(var(--ember-rgb));
}

@media (max-width: 640px) {
  .annotation-item-head {
    flex-direction: column;
    gap: 8px;
  }
}
</style>

<style>
/* 高亮 mark 由脚本直接插入正文容器（不带 scoped 属性），只能写全局样式 */
mark.annotation-mark {
  padding: 0;
  border-radius: 2px;
  background: rgb(var(--acid-rgb) / 0.22);
  color: inherit;
  box-shadow: inset 0 -1px 0 rgb(var(--acid-rgb) / 0.55);
  transition: background 0.25s;
}
mark.annotation-mark.is-flash {
  animation: annotation-flash 1.4s ease-out;
}
@keyframes annotation-flash {
  0%,
  25% {
    background: rgb(var(--acid-rgb) / 0.62);
  }
  100% {
    background: rgb(var(--acid-rgb) / 0.22);
  }
}
</style>
