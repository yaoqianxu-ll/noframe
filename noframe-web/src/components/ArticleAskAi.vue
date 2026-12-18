<template>
  <Teleport to="body">
    <!-- 划词工具条：问 AI / 划线批注 -->
    <div
      v-if="pillVisible"
      ref="pillRef"
      class="askai-pill"
      role="toolbar"
      aria-label="选区操作"
      :style="pillStyle"
      @mousedown.prevent
    >
      <template v-if="aiEnabled">
        <button class="askai-pill-btn" type="button" @click="openFromSelection">
          <Sparkles :size="13" aria-hidden="true" />
          <span>问 AI</span>
        </button>
        <span class="askai-pill-divider" aria-hidden="true" />
      </template>
      <button class="askai-pill-btn" type="button" @click="annotateFromSelection">
        <Highlighter :size="13" aria-hidden="true" />
        <span>划线批注</span>
      </button>
    </div>

    <!-- AI 伴读面板 -->
    <Transition name="askai-fade">
      <section
        v-if="open"
        class="askai-panel"
        role="dialog"
        aria-label="AI 伴读"
      >
        <header class="askai-head">
          <span class="askai-title">
            <Sparkles :size="15" aria-hidden="true" />
            AI 伴读
          </span>
          <button class="askai-close" type="button" aria-label="关闭" @click="close">
            <X :size="16" />
          </button>
        </header>

        <div class="askai-quote">
          <p class="askai-quote-label">原文片段</p>
          <p class="askai-quote-text">{{ quote }}</p>
          <p v-if="articleTitle" class="askai-quote-context">上下文：文章《{{ articleTitle }}》</p>
        </div>

        <div v-if="!aiEnabled" class="askai-disabled">AI 暂未启用</div>

        <template v-else>
          <div ref="messagesEl" class="askai-messages">
            <p v-if="!messages.length" class="askai-empty">
              就这段文字随便问我，或点下方快捷提问。
            </p>
            <div
              v-for="(msg, index) in messages"
              :key="index"
              class="askai-msg"
              :class="msg.role"
            >
              <span class="askai-msg-role">{{ msg.role === 'user' ? '我' : 'AI' }}</span>
              <div v-if="msg.role === 'user'" class="askai-bubble user">{{ msg.content }}</div>
              <div
                v-else
                class="askai-bubble assistant"
                v-html="renderBody(msg.content)"
              />
            </div>
            <div v-if="streaming" class="askai-msg assistant">
              <span class="askai-msg-role">AI</span>
              <div class="askai-bubble assistant">
                <template v-if="currentAnswer">
                  <span class="askai-stream-body" v-html="renderBody(currentAnswer)" />
                  <span class="askai-cursor" aria-hidden="true">▍</span>
                </template>
                <span v-else class="askai-thinking">思考中…</span>
              </div>
            </div>
            <p v-if="errorMsg" class="askai-error">{{ errorMsg }}</p>
          </div>

          <div class="askai-quick">
            <button
              v-for="action in quickActions"
              :key="action.label"
              type="button"
              class="askai-quick-btn"
              :disabled="streaming"
              @click="sendPrompt(action.prompt)"
            >
              {{ action.label }}
            </button>
          </div>

          <div class="askai-compose">
            <textarea
              ref="inputEl"
              v-model="input"
              class="askai-input"
              rows="1"
              placeholder="就选中内容提问…（Enter 发送，Shift+Enter 换行）"
              :disabled="!aiEnabled"
              @keydown="onInputKeydown"
            />
            <button
              v-if="streaming"
              class="askai-stop"
              type="button"
              @click="stop"
            >
              停止
            </button>
            <button
              v-else
              class="askai-send"
              type="button"
              :disabled="!input.trim()"
              @click="sendInput"
            >
              <Send :size="15" />
            </button>
          </div>
        </template>
      </section>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { Marked } from 'marked'
import DOMPurify from 'dompurify'
import { Highlighter, Send, Sparkles, X } from 'lucide-vue-next'
import { getAiStatus, streamAsk, type AiHistoryMessage } from '@/api/ai'
import type { AnnotationSelection } from '@/api/annotation'

interface ChatMessage {
  role: 'user' | 'assistant'
  content: string
}

const props = defineProps<{
  container: HTMLElement | null
  articleTitle: string
}>()

const emit = defineEmits<{
  (e: 'annotate', selection: AnnotationSelection): void
}>()

const MAX_QUOTE = 600
const MIN_QUOTE = 2
// 后端 blog_article_annotation.quote 上限
const MAX_ANNOTATION_QUOTE = 500
// 工具条最大半宽，用于贴边夹取（未测量到宽度时兜底）
const PILL_HALF_WIDTH = 104

// 安全 markdown 渲染：marked 解析 + DOMPurify 净化，禁止未净化 HTML 直出
const aiMarked = new Marked({ gfm: true, breaks: true })
function renderMarkdown(src: string): string {
  if (!src) return ''
  const raw = aiMarked.parse(src, { async: false }) as string
  return DOMPurify.sanitize(raw, { ADD_ATTR: ['target', 'rel'] })
}

const aiEnabled = ref(false)

const pillVisible = ref(false)
const pillRef = ref<HTMLElement | null>(null)
const pillStyle = reactive<{ left: string; top: string }>({ left: '0px', top: '0px' })

const open = ref(false)
const quote = ref('')
const input = ref('')
const messages = ref<ChatMessage[]>([])
const streaming = ref(false)
const currentAnswer = ref('')
const errorMsg = ref('')
const messagesEl = ref<HTMLElement | null>(null)
const inputEl = ref<HTMLTextAreaElement | null>(null)

const quickActions = [
  { label: '解释这段', prompt: '请解释这段话的含义，尽量通俗易懂。' },
  { label: '翻译成英文', prompt: '请把这段文字翻译成英文。' },
  { label: '总结要点', prompt: '请总结这段内容的要点。' },
  { label: '举个例子', prompt: '请针对这段内容举一个具体的例子帮助理解。' },
]

let abortController: AbortController | null = null
let selectionTimer: number | undefined
let suppressUntil = 0
let requestSeq = 0

const renderBody = (value: string) => renderMarkdown(value)

/* ---------------- 划词浮层 ---------------- */

function selectionInContainer(): { text: string; range: Range } | null {
  if (!props.container) return null
  const sel = window.getSelection()
  if (!sel || sel.rangeCount === 0 || sel.isCollapsed) return null
  const anchorNode = sel.anchorNode
  const focusNode = sel.focusNode
  if (!anchorNode || !focusNode) return null
  if (!props.container.contains(anchorNode) || !props.container.contains(focusNode)) return null
  const text = sel.toString().trim()
  if (text.length < MIN_QUOTE || text.length > MAX_QUOTE) return null
  return { text, range: sel.getRangeAt(0) }
}

function positionPill(range: Range) {
  let rect: DOMRect | undefined
  const rects = range.getClientRects()
  if (rects.length) {
    rect = rects[rects.length - 1]
  } else {
    const bounds = range.getBoundingClientRect()
    if (bounds.width || bounds.height) rect = bounds
  }
  if (!rect) {
    hidePill()
    return
  }
  const pillHeight = 34
  const gap = 8
  let top = rect.bottom + gap
  if (top + pillHeight > window.innerHeight - 8) {
    top = rect.top - pillHeight - gap
  }
  if (top < 8) top = 8
  const centerX = rect.left + rect.width / 2
  const halfWidth = pillRef.value?.offsetWidth ? pillRef.value.offsetWidth / 2 : PILL_HALF_WIDTH
  const clampedX = Math.min(Math.max(centerX, halfWidth + 8), window.innerWidth - halfWidth - 8)
  pillStyle.left = `${clampedX}px`
  pillStyle.top = `${top}px`
  pillVisible.value = true
}

function hidePill() {
  pillVisible.value = false
}

function evaluateSelection() {
  if (open.value) {
    hidePill()
    return
  }
  // AI 未启用时仍要提供「划线批注」，所以这里不再按 aiEnabled 拦截
  if (Date.now() < suppressUntil) return
  const found = selectionInContainer()
  if (!found) {
    hidePill()
    return
  }
  positionPill(found.range)
}

function scheduleEvaluate() {
  window.clearTimeout(selectionTimer)
  selectionTimer = window.setTimeout(evaluateSelection, 120)
}

function onDocumentMouseDown(event: MouseEvent) {
  if (!pillVisible.value) return
  const target = event.target as Node | null
  if (pillRef.value && target && pillRef.value.contains(target)) return
  hidePill()
}

function onScrollHide() {
  hidePill()
}

/* ---------------- 打开 / 关闭面板 ---------------- */

function openFromSelection() {
  const found = selectionInContainer()
  if (!found) {
    hidePill()
    return
  }
  quote.value = found.text
  suppressUntil = Date.now() + 400
  hidePill()
  openPanel()
}

/* ---------------- 划线批注：把选区换算成正文容器文本偏移 ---------------- */

/**
 * 把 (node, offset) 边界换算成字符偏移。
 *
 * 口径 = 正文容器内所有文本节点按文档顺序拼接后的长度，
 * 与批注高亮（TreeWalker 遍历文本节点）保持一致。
 */
function offsetWithinContainer(container: HTMLElement, node: Node, offset: number): number {
  try {
    const pre = document.createRange()
    pre.selectNodeContents(container)
    pre.setEnd(node, offset)
    return pre.toString().length
  } catch {
    return -1
  }
}

function annotateFromSelection() {
  const container = props.container
  const found = selectionInContainer()
  if (!container || !found) {
    hidePill()
    return
  }
  const { range } = found
  let start = offsetWithinContainer(container, range.startContainer, range.startOffset)
  let end = offsetWithinContainer(container, range.endContainer, range.endOffset)
  if (start < 0 || end < 0) {
    hidePill()
    return
  }
  // 去掉选区首尾空白，保证 quote 与 [start, end) 完全对应
  let text = range.toString()
  const leading = text.length - text.trimStart().length
  const trailing = text.length - text.trimEnd().length
  text = text.slice(leading, Math.max(leading, text.length - trailing))
  start += leading
  end -= trailing
  if (text.length > MAX_ANNOTATION_QUOTE) {
    text = text.slice(0, MAX_ANNOTATION_QUOTE)
    end = start + text.length
  }
  if (!text || end <= start) {
    hidePill()
    return
  }
  const rects = range.getClientRects()
  const bounds = rects.length ? rects[rects.length - 1] : range.getBoundingClientRect()
  suppressUntil = Date.now() + 600
  hidePill()
  emit('annotate', {
    quote: text,
    startOffset: start,
    endOffset: end,
    rect: { top: bounds.top, bottom: bounds.bottom, left: bounds.left, right: bounds.right },
  })
}

function openPanel() {
  if (!aiEnabled.value) return
  open.value = true
  messages.value = []
  currentAnswer.value = ''
  input.value = ''
  errorMsg.value = ''
  void nextTick(() => {
    inputEl.value?.focus()
    scrollToBottom()
  })
}

function close() {
  requestSeq++
  stop()
  open.value = false
  messages.value = []
  currentAnswer.value = ''
  input.value = ''
  errorMsg.value = ''
  quote.value = ''
}

/* ---------------- 发送 / 流式 ---------------- */

// 服务端 question 上限 1000 字符，这里保证拼接后不超限
function buildQuestion(userQuestion: string): string {
  const head = `我在读文章《${props.articleTitle}》。\n\n原文片段：\n"""`
  const tail = '"""\n\n'
  let q = userQuestion
  const maxQ = 1000 - head.length - tail.length - MIN_QUOTE
  if (q.length > maxQ) q = q.slice(0, Math.max(0, maxQ))
  let piece = quote.value
  const room = 1000 - head.length - tail.length - q.length
  if (piece.length > room) piece = piece.slice(0, Math.max(0, room))
  return `${head}${piece}${tail}${q}`
}

async function sendPrompt(userQuestion: string) {
  const text = userQuestion.trim()
  if (!text || streaming.value || !aiEnabled.value) return
  sendQuestion(text)
}

function sendInput() {
  const text = input.value.trim()
  if (!text || streaming.value || !aiEnabled.value) return
  input.value = ''
  sendQuestion(text)
}

function onInputKeydown(event: KeyboardEvent) {
  if (event.key === 'Enter' && !event.shiftKey && !event.isComposing) {
    event.preventDefault()
    sendInput()
  }
}

async function sendQuestion(userQuestion: string) {
  const seq = ++requestSeq
  errorMsg.value = ''
  streaming.value = true
  currentAnswer.value = ''

  // 历史为本轮之前的对话，最多带最近若干条
  const history: AiHistoryMessage[] = messages.value
    .slice(-8)
    .map((m) => ({ role: m.role, content: m.content }))

  messages.value.push({ role: 'user', content: userQuestion })

  const controller = new AbortController()
  abortController = controller
  scrollToBottom()

  let acc = ''
  try {
    await streamAsk(
      buildQuestion(userQuestion),
      history,
      {
        onToken(token: string) {
          if (seq !== requestSeq) return
          acc += token
          currentAnswer.value = acc
          scrollToBottom()
        },
      },
      controller.signal,
    )
  } catch (e) {
    if (controller.signal.aborted || seq !== requestSeq) {
      // 用户主动停止或已被新一轮取代：保留已生成内容
    } else {
      errorMsg.value = e instanceof Error ? e.message : 'AI 请求失败'
    }
  } finally {
    if (seq === requestSeq) {
      streaming.value = false
      if (abortController === controller) abortController = null
      if (acc.trim()) {
        messages.value.push({ role: 'assistant', content: acc })
      }
      currentAnswer.value = ''
      scrollToBottom()
    }
  }
}

function stop() {
  abortController?.abort()
  abortController = null
  streaming.value = false
}

function scrollToBottom() {
  void nextTick(() => {
    const el = messagesEl.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

/* ---------------- 全局事件 ---------------- */

function onGlobalKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape' && open.value) {
    event.preventDefault()
    close()
  }
}

onMounted(async () => {
  document.addEventListener('mouseup', scheduleEvaluate)
  document.addEventListener('keyup', scheduleEvaluate)
  document.addEventListener('selectionchange', scheduleEvaluate)
  document.addEventListener('mousedown', onDocumentMouseDown)
  window.addEventListener('scroll', onScrollHide, { passive: true })
  document.addEventListener('keydown', onGlobalKeydown)

  try {
    const status = await getAiStatus()
    aiEnabled.value = !!status?.enabled && !!status?.chatEnabled
  } catch {
    aiEnabled.value = false
  }
})

watch(
  () => props.container,
  () => hidePill(),
)

onBeforeUnmount(() => {
  stop()
  window.clearTimeout(selectionTimer)
  document.removeEventListener('mouseup', scheduleEvaluate)
  document.removeEventListener('keyup', scheduleEvaluate)
  document.removeEventListener('selectionchange', scheduleEvaluate)
  document.removeEventListener('mousedown', onDocumentMouseDown)
  window.removeEventListener('scroll', onScrollHide)
  document.removeEventListener('keydown', onGlobalKeydown)
})
</script>

<style scoped>
/* 划词工具条（问 AI / 划线批注） */
.askai-pill {
  position: fixed;
  z-index: 950;
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 3px;
  transform: translateX(-50%);
  border: 1px solid rgb(var(--acid-rgb) / 0.6);
  border-radius: 999px;
  background: rgb(var(--ink-rgb) / 0.96);
  color: rgb(var(--acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.06em;
  white-space: nowrap;
  cursor: default;
  box-shadow: 0 10px 30px rgb(0 0 0 / 0.4);
}
.askai-pill-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 11px;
  border: 0;
  border-radius: 999px;
  background: transparent;
  color: inherit;
  font: inherit;
  letter-spacing: inherit;
  white-space: nowrap;
  cursor: pointer;
  transition: background 0.15s;
}
.askai-pill-btn:hover {
  background: rgb(var(--acid-rgb) / 0.16);
}
.askai-pill-divider {
  width: 1px;
  height: 14px;
  background: rgb(var(--acid-rgb) / 0.28);
}

/* 面板 */
.askai-panel {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 900;
  display: flex;
  flex-direction: column;
  width: 400px;
  max-width: calc(100vw - 32px);
  max-height: 70vh;
  background: rgb(var(--ink-rgb) / 0.98);
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  box-shadow: 0 30px 90px rgb(0 0 0 / 0.5);
  color: rgb(var(--paper-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  overflow: hidden;
}

.askai-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.askai-title {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.9);
}
.askai-title svg {
  color: rgb(var(--acid-rgb));
}
.askai-close {
  display: grid;
  place-items: center;
  width: 26px;
  height: 26px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  color: rgb(var(--paper-rgb) / 0.55);
  background: transparent;
  cursor: pointer;
  transition: color 0.15s, border-color 0.15s;
}
.askai-close:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
}

.askai-quote {
  padding: 10px 14px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.03);
}
.askai-quote-label {
  margin: 0 0 6px;
  font-size: 9px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.32);
}
.askai-quote-text {
  margin: 0;
  font-size: 12px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.7);
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.askai-quote-context {
  margin: 8px 0 0;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.4);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.askai-disabled {
  padding: 28px 16px;
  text-align: center;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.45);
}

.askai-messages {
  flex: 1;
  min-height: 120px;
  overflow-y: auto;
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  scrollbar-width: thin;
  scrollbar-color: rgb(var(--fog-rgb) / 0.4) transparent;
}
.askai-empty {
  margin: 8px 0;
  font-size: 11px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.35);
}
.askai-msg {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.askai-msg.user {
  align-items: flex-end;
}
.askai-msg-role {
  font-size: 9px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.askai-bubble {
  max-width: 92%;
  padding: 8px 11px;
  font-size: 12.5px;
  line-height: 1.6;
  border-radius: 6px;
  word-break: break-word;
}
.askai-bubble.user {
  background: rgb(var(--acid-rgb) / 0.12);
  border: 1px solid rgb(var(--acid-rgb) / 0.3);
  color: rgb(var(--paper-rgb) / 0.92);
}
.askai-bubble.assistant {
  background: rgb(var(--paper-rgb) / 0.05);
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  color: rgb(var(--paper-rgb) / 0.85);
}
/* 回复内 markdown 排版 */
.askai-bubble.assistant :deep(p) {
  margin: 0 0 8px;
}
.askai-bubble.assistant :deep(p:last-child) {
  margin-bottom: 0;
}
.askai-bubble.assistant :deep(ul),
.askai-bubble.assistant :deep(ol) {
  margin: 0 0 8px;
  padding-left: 20px;
}
.askai-bubble.assistant :deep(code) {
  padding: 1px 5px;
  font-family: 'JetBrains Mono', 'SFMono-Regular', Menlo, Consolas, monospace;
  font-size: 11.5px;
  background: rgb(var(--code-bg-rgb));
  color: rgb(var(--code-text-rgb));
  border-radius: 3px;
}
.askai-bubble.assistant :deep(pre) {
  margin: 0 0 8px;
  padding: 10px 12px;
  overflow-x: auto;
  background: rgb(var(--code-bg-rgb));
  border-radius: 6px;
}
.askai-bubble.assistant :deep(pre code) {
  padding: 0;
  background: transparent;
}
.askai-bubble.assistant :deep(a) {
  color: rgb(var(--acid-rgb));
  text-decoration: underline;
}
.askai-stream-body {
  display: contents;
}
.askai-thinking {
  color: rgb(var(--paper-rgb) / 0.4);
}
.askai-cursor {
  color: rgb(var(--acid-rgb));
  animation: askai-blink 1s step-start infinite;
}
@keyframes askai-blink {
  50% { opacity: 0; }
}
.askai-error {
  margin: 4px 0 0;
  font-size: 11px;
  line-height: 1.5;
  color: rgb(var(--ember-rgb));
}

.askai-quick {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  padding: 8px 14px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.askai-quick-btn {
  padding: 5px 10px;
  font-family: inherit;
  font-size: 10px;
  letter-spacing: 0.04em;
  color: rgb(var(--paper-rgb) / 0.62);
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  background: transparent;
  cursor: pointer;
  transition: color 0.15s, border-color 0.15s, background 0.15s;
}
.askai-quick-btn:hover:not(:disabled) {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
  background: rgb(var(--acid-rgb) / 0.06);
}
.askai-quick-btn:disabled {
  opacity: 0.45;
  cursor: default;
}

.askai-compose {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  padding: 10px 14px calc(10px + env(safe-area-inset-bottom));
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.askai-input {
  flex: 1;
  min-width: 0;
  max-height: 120px;
  padding: 8px 10px;
  resize: none;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  border-radius: 6px;
  background: rgb(var(--paper-rgb) / 0.03);
  color: rgb(var(--paper-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 13px;
  line-height: 1.5;
  outline: none;
}
.askai-input::placeholder {
  color: rgb(var(--paper-rgb) / 0.3);
}
.askai-input:focus {
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.askai-send,
.askai-stop {
  flex: none;
  display: grid;
  place-items: center;
  height: 34px;
  padding: 0 12px;
  border-radius: 6px;
  font-family: inherit;
  font-size: 11px;
  cursor: pointer;
  transition: opacity 0.15s, background 0.15s;
}
.askai-send {
  width: 38px;
  padding: 0;
  border: 1px solid rgb(var(--acid-rgb));
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
}
.askai-send:disabled {
  opacity: 0.4;
  cursor: default;
}
.askai-stop {
  border: 1px solid rgb(var(--ember-rgb) / 0.6);
  background: rgb(var(--ember-rgb) / 0.12);
  color: rgb(var(--ember-rgb));
}
.askai-stop:hover {
  background: rgb(var(--ember-rgb) / 0.2);
}

.askai-fade-enter-active,
.askai-fade-leave-active {
  transition: opacity 0.16s ease, transform 0.16s ease;
}
.askai-fade-enter-from,
.askai-fade-leave-to {
  opacity: 0;
  transform: translateY(8px);
}

@media (max-width: 640px) {
  .askai-panel {
    right: 0;
    left: 0;
    bottom: 0;
    width: 100%;
    max-width: 100%;
    max-height: 82vh;
    border-radius: 14px 14px 0 0;
    border-left: 0;
    border-right: 0;
    border-bottom: 0;
  }
}
</style>
