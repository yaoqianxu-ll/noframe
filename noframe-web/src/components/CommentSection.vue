<template>
  <section class="comments" id="comments">
    <div class="comments-head">
      <div>
        <p class="eyebrow mb-3">DISCUSSION</p>
        <h2 class="display-title text-3xl md:text-5xl">
          评论
          <span class="count">({{ totalCount }})</span>
        </h2>
      </div>
      <p class="eyebrow">BE KIND · STAY CURIOUS</p>
    </div>

    <div v-if="auth.isLoggedIn" class="comment-form">
      <div ref="commentEditor" class="editor">
        <div class="mention-input">
          <!-- 背景镜像层：文本透明，仅渲染 @提及 高亮；真实文字由上层 textarea 显示 -->
          <div ref="commentMirror" class="mention-mirror" aria-hidden="true" v-html="commentMirrorHtml"></div>
          <textarea
            ref="commentTextarea"
            v-model="content"
            maxlength="2000"
            placeholder="写下你的想法…（提交后需要审核）"
            rows="4"
            @input="updateMention('comment')"
            @click="updateMention('comment')"
            @scroll="handleEditorScroll('comment')"
            @keydown="handleMentionKeydown($event, 'comment')"
            @blur="closeMention()"
          />
        </div>
        <div
          v-if="mentionTarget === 'comment'"
          class="mention-panel"
          :style="mentionPanelStyle"
        >
          <p v-if="friendsLoading" class="mention-status">好友加载中…</p>
          <p v-else-if="friendsFailed" class="mention-status">好友加载失败</p>
          <p v-else-if="!mentionCandidates.length" class="mention-status">{{ mentionEmptyText }}</p>
          <template v-else>
            <button
              v-for="(friend, index) in mentionCandidates"
              :key="friend.userId"
              type="button"
              class="mention-item"
              :class="{ active: index === activeMentionIndex }"
              @mousedown.prevent="selectMention(friend, 'comment')"
              @mouseenter="mentionActiveIndex = index"
            >
              <img v-if="friend.avatar" :src="friend.avatar" class="mention-avatar" alt="" />
              <span v-else class="mention-avatar">{{ friendInitial(friend) }}</span>
              <span class="mention-name">{{ friend.nickname || friend.username }}</span>
              <span class="mention-username">@{{ friend.username }}</span>
            </button>
          </template>
        </div>
        <div class="editor-toolbar">
          <button type="button" class="emoji-btn" aria-label="插入表情" @click="toggleEmoji('comment')">
            😊
          </button>
          <div v-if="emojiTarget === 'comment'" class="emoji-panel">
            <button
              v-for="emoji in EMOJIS"
              :key="emoji"
              type="button"
              @click="insertEmoji(emoji)"
            >{{ emoji }}</button>
          </div>
        </div>
      </div>
      <div class="form-actions">
        <span class="form-hint">{{ content.length }} / 2000 · 支持 Markdown · 输入 @ 可提醒好友 · 审核后展示</span>
        <button :disabled="submitting || !content.trim()" @click="submitComment">
          {{ submitting ? '提交中…' : '发表评论' }}
        </button>
      </div>
      <p v-if="feedback" class="feedback" :class="{ error: feedbackError }">{{ feedback }}</p>
    </div>

    <div v-else class="login-prompt">
      <p>登录后参与讨论，留下你的想法。</p>
      <RouterLink :to="{ name: 'login', query: { redirect: route.fullPath } }" class="login-btn">
        登录 / 注册
        <ArrowUpRight :size="15" />
      </RouterLink>
    </div>

    <div v-if="loading" class="comments-loading">评论加载中…</div>

    <div v-else-if="comments.length" class="comment-list">
      <div v-for="comment in comments" :key="comment.id" class="comment-item">
        <div class="comment-avatar">
          <img
            v-if="comment.avatar"
            :src="comment.avatar"
            :alt="comment.nickname || '头像'"
            loading="lazy"
          />
          <template v-else>{{ (comment.nickname || 'N').slice(0, 1).toUpperCase() }}</template>
        </div>
        <div class="comment-body">
          <div class="comment-meta">
            <span class="comment-name">{{ comment.nickname || '匿名用户' }}</span>
            <span>{{ formatDateTime(comment.createTime) }}</span>
          </div>
          <div class="comment-content markdown-body" v-html="renderContent(comment.content)"></div>
          <button v-if="auth.isLoggedIn" class="reply-toggle" @click="toggleReply(comment.id)">
            {{ replyTo === comment.id ? '取消回复' : '回复' }}
          </button>

          <div v-if="replyTo === comment.id" class="reply-form">
            <div :ref="setReplyEditor" class="editor">
              <div class="mention-input">
                <!-- 背景镜像层：文本透明，仅渲染 @提及 高亮；真实文字由上层 textarea 显示 -->
                <div :ref="setReplyMirror" class="mention-mirror" aria-hidden="true" v-html="replyMirrorHtml"></div>
                <textarea
                  :ref="setReplyTextarea"
                  v-model="replyContent"
                  maxlength="2000"
                  rows="3"
                  placeholder="回复这条评论…"
                  @input="updateMention('reply')"
                  @click="updateMention('reply')"
                  @scroll="handleEditorScroll('reply')"
                  @keydown="handleMentionKeydown($event, 'reply')"
                  @blur="closeMention()"
                />
              </div>
              <div
                v-if="mentionTarget === 'reply'"
                class="mention-panel"
                :style="mentionPanelStyle"
              >
                <p v-if="friendsLoading" class="mention-status">好友加载中…</p>
                <p v-else-if="friendsFailed" class="mention-status">好友加载失败</p>
                <p v-else-if="!mentionCandidates.length" class="mention-status">{{ mentionEmptyText }}</p>
                <template v-else>
                  <button
                    v-for="(friend, index) in mentionCandidates"
                    :key="friend.userId"
                    type="button"
                    class="mention-item"
                    :class="{ active: index === activeMentionIndex }"
                    @mousedown.prevent="selectMention(friend, 'reply')"
                    @mouseenter="mentionActiveIndex = index"
                  >
                    <img v-if="friend.avatar" :src="friend.avatar" class="mention-avatar" alt="" />
                    <span v-else class="mention-avatar">{{ friendInitial(friend) }}</span>
                    <span class="mention-name">{{ friend.nickname || friend.username }}</span>
                    <span class="mention-username">@{{ friend.username }}</span>
                  </button>
                </template>
              </div>
              <div class="editor-toolbar">
                <button type="button" class="emoji-btn" aria-label="插入表情" @click="toggleEmoji('reply')">
                  😊
                </button>
                <div v-if="emojiTarget === 'reply'" class="emoji-panel">
                  <button
                    v-for="emoji in EMOJIS"
                    :key="emoji"
                    type="button"
                    @click="insertEmoji(emoji)"
                  >{{ emoji }}</button>
                </div>
              </div>
            </div>
            <div class="form-actions">
              <span class="form-hint">支持 Markdown · 输入 @ 可提醒好友 · 提交后需要审核</span>
              <button :disabled="replying || !replyContent.trim()" @click="submitReply(comment.id)">
                {{ replying ? '提交中…' : '提交回复' }}
              </button>
            </div>
            <p v-if="replyFeedback" class="feedback" :class="{ error: replyFeedbackError }">{{ replyFeedback }}</p>
          </div>

          <div v-if="comment.replies?.length" class="replies">
            <div v-for="reply in comment.replies" :key="reply.id" class="reply-item">
              <div class="comment-avatar small">
                <img
                  v-if="reply.avatar"
                  :src="reply.avatar"
                  :alt="reply.nickname || '头像'"
                  loading="lazy"
                />
                <template v-else>{{ (reply.nickname || 'N').slice(0, 1).toUpperCase() }}</template>
              </div>
              <div class="comment-body">
                <div class="comment-meta">
                  <span class="comment-name">{{ reply.nickname || '匿名用户' }}</span>
                  <span>{{ formatDateTime(reply.createTime) }}</span>
                </div>
                <div class="comment-content markdown-body" v-html="renderContent(reply.content)"></div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div v-else class="comments-empty">
      <p>还没有评论。成为第一个留下想法的人。</p>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch, type ComponentPublicInstance } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ArrowUpRight } from 'lucide-vue-next'
import { createComment, getComments, type CommentVO } from '@/api/interaction'
import { listFriends, type FriendVO } from '@/api/chat'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/lib/utils'
import { renderCommentMarkdown } from '@/lib/commentMarkdown'
import { buildMentionMirrorHtml, findMentionMatches } from '@/lib/mentionText'

const props = defineProps<{ articleId: number; initialCount?: number }>()

const auth = useAuthStore()
const route = useRoute()
const comments = ref<CommentVO[]>([])
const loading = ref(true)
const content = ref('')
const replyContent = ref('')
const replyTo = ref<number | null>(null)
const submitting = ref(false)
const replying = ref(false)
const feedback = ref('')
const feedbackError = ref(false)
const replyFeedback = ref('')
const replyFeedbackError = ref(false)

// 表情面板：内置 ~30 个常用 emoji，不引入任何依赖
const EMOJIS = [
  '😀', '😄', '😁', '😂', '🤣', '😊', '😍', '🥰', '😘', '😎',
  '🤔', '😅', '😭', '😡', '👍', '👎', '👏', '🙏', '💪', '🎉',
  '🔥', '✨', '❤️', '💯', '👌', '🤝', '🌹', '☕', '🚀', '⭐',
]
const emojiTarget = ref<'comment' | 'reply' | null>(null)
const commentTextarea = ref<HTMLTextAreaElement | null>(null)
const replyTextarea = ref<HTMLTextAreaElement | null>(null)
const commentEditor = ref<HTMLElement | null>(null)
const replyEditor = ref<HTMLElement | null>(null)
const commentMirror = ref<HTMLElement | null>(null)
const replyMirror = ref<HTMLElement | null>(null)

// 回复框在 v-for 内，用函数 ref 取到当前唯一渲染的 textarea / 容器（避免 v-for 把 ref 收集成数组）
function setReplyTextarea(el: Element | ComponentPublicInstance | null) {
  replyTextarea.value = el instanceof HTMLTextAreaElement ? el : null
}
function setReplyEditor(el: Element | ComponentPublicInstance | null) {
  replyEditor.value = el instanceof HTMLElement ? el : null
}
function setReplyMirror(el: Element | ComponentPublicInstance | null) {
  replyMirror.value = el instanceof HTMLElement ? el : null
}

/* ------------------------- 输入框 @ 实时高亮（镜像层） ------------------------- */

// 镜像层镜像 textarea 的文本：普通文字透明，提及片段用 .mention-token 画高亮背景
const commentMirrorHtml = computed(() => buildMentionMirrorHtml(content.value))
const replyMirrorHtml = computed(() => buildMentionMirrorHtml(replyContent.value))

// 与 textarea 的 padding 保持一致（CSS 里同为 16px）
const EDITOR_PADDING = 16

/** 同步镜像层的滚动位置与右侧滚动条占位，保证换行、滚动与 textarea 完全一致 */
function syncMirror(el: HTMLTextAreaElement | null, mirror: HTMLElement | null) {
  if (!el || !mirror) return
  const scrollbar = Math.max(0, el.offsetWidth - el.clientWidth)
  mirror.style.paddingRight = `${EDITOR_PADDING + scrollbar}px`
  mirror.scrollTop = el.scrollTop
}

function syncMirrors() {
  syncMirror(commentTextarea.value, commentMirror.value)
  syncMirror(replyTextarea.value, replyMirror.value)
}

/** 输入框滚动时同步镜像层（高亮跟着文字走） */
function handleEditorScroll(target: 'comment' | 'reply') {
  if (target === 'comment') {
    syncMirror(commentTextarea.value, commentMirror.value)
  } else {
    syncMirror(replyTextarea.value, replyMirror.value)
  }
  if (mentionTarget.value === target) updateMentionPanelPosition()
}

function renderContent(text: string) {
  return renderCommentMarkdown(text)
}

/* ------------------------- @ 好友选择面板 ------------------------- */

// 光标前是否形如 @xxx（@ 后面跟 0~20 个非空白非 @ 字符）
const MENTION_TRIGGER = /@([^\s@]{0,20})$/
// 可直接裸写的昵称（对应后端普通的 @昵称 规则）；否则用 @"昵称" 带引号写法
const PLAIN_MENTION_NAME = /^[\p{L}\p{N}_-]{1,32}$/u

const friends = ref<FriendVO[]>([])
const friendsLoaded = ref(false)
const friendsLoading = ref(false)
const friendsFailed = ref(false)
const mentionTarget = ref<'comment' | 'reply' | null>(null)
const mentionQuery = ref('')
const mentionActiveIndex = ref(0)
// 触发面板的 @ 在文本中的下标（用于把面板定位到 @ 所在行）
const mentionAnchor = ref(0)
const mentionPanelPos = ref({ top: 0, left: 0 })
const mentionPanelStyle = computed(() => ({
  top: `${mentionPanelPos.value.top}px`,
  left: `${mentionPanelPos.value.left}px`,
}))

function friendMentionKeys(friend: FriendVO): string[] {
  const keys: string[] = []
  const nickname = (friend.nickname || '').trim().toLowerCase()
  const username = (friend.username || '').trim().toLowerCase()
  if (nickname) keys.push(nickname)
  if (username && username !== nickname) keys.push(username)
  return keys
}

// 当前输入框里已经 @ 过的好友（排除正在编辑的这段 @ 触发词本身）
const mentionedFriendKeys = computed(() => {
  const target = mentionTarget.value
  const keys = new Set<string>()
  if (!target) return keys
  const text = mentionModel(target).value
  const anchor = mentionAnchor.value
  const activeLength = 1 + mentionQuery.value.length
  const withoutActive = anchor >= 0
    ? text.slice(0, anchor) + text.slice(anchor + activeLength)
    : text
  for (const match of findMentionMatches(withoutActive)) {
    keys.add(match.name.trim().toLowerCase())
  }
  return keys
})

function isFriendMentioned(friend: FriendVO, keys: Set<string>) {
  return friendMentionKeys(friend).some((key) => keys.has(key))
}

// 按昵称 / 用户名模糊过滤，已 @ 过的好友不再出现，最多展示 8 条
function friendMatchesQuery(friend: FriendVO, query: string) {
  if (!query) return true
  const nickname = (friend.nickname || '').toLowerCase()
  const username = (friend.username || '').toLowerCase()
  return nickname.includes(query) || username.includes(query)
}

const mentionCandidates = computed(() => {
  const query = mentionQuery.value.toLowerCase()
  const mentionedKeys = mentionedFriendKeys.value
  return friends.value
    .filter((friend) => !isFriendMentioned(friend, mentionedKeys) && friendMatchesQuery(friend, query))
    .slice(0, 8)
})

const mentionEmptyText = computed(() => {
  if (!friends.value.length) return '暂无好友'
  const mentionedKeys = mentionedFriendKeys.value
  const unmentioned = friends.value.filter((friend) => !isFriendMentioned(friend, mentionedKeys))
  if (!unmentioned.length) return '好友都已 @ 过啦'
  const query = mentionQuery.value.toLowerCase()
  if (query && !unmentioned.some((friend) => friendMatchesQuery(friend, query))
    && friends.value.some((friend) => isFriendMentioned(friend, mentionedKeys) && friendMatchesQuery(friend, query))) {
    return '这位好友已经 @ 过啦'
  }
  return '没有匹配的好友'
})

// 列表变化（过滤后变短）时把高亮收敛到有效范围
const activeMentionIndex = computed(() => {
  const size = mentionCandidates.value.length
  if (size === 0) return -1
  return Math.min(mentionActiveIndex.value, size - 1)
})

function friendInitial(friend: FriendVO) {
  return (friend.nickname || friend.username || '?').slice(0, 1).toUpperCase()
}

function mentionTextarea(target: 'comment' | 'reply') {
  return target === 'comment' ? commentTextarea.value : replyTextarea.value
}

function mentionModel(target: 'comment' | 'reply') {
  return target === 'comment' ? content : replyContent
}

function closeMention() {
  mentionTarget.value = null
  mentionQuery.value = ''
  mentionActiveIndex.value = 0
}

/** 首次需要时拉取好友列表并缓存；失败静默，面板内提示「好友加载失败」 */
async function ensureFriendsLoaded() {
  if (friendsLoaded.value || friendsLoading.value || !auth.isLoggedIn) return
  friendsLoading.value = true
  friendsFailed.value = false
  try {
    const list = await listFriends()
    friends.value = Array.isArray(list) ? list : []
  } catch {
    friendsFailed.value = true
    friends.value = []
  } finally {
    friendsLoaded.value = true
    friendsLoading.value = false
  }
}

/** 依据光标位置判断是否正在输入 @，维护面板开关与过滤词 */
function updateMention(target: 'comment' | 'reply') {
  const el = mentionTextarea(target)
  if (!el) {
    closeMention()
    return
  }
  const caret = el.selectionStart ?? el.value.length
  const match = MENTION_TRIGGER.exec(el.value.slice(0, caret))
  if (!match) {
    if (mentionTarget.value === target) closeMention()
    return
  }
  const query = match[1]
  if (mentionTarget.value !== target || mentionQuery.value !== query) {
    mentionActiveIndex.value = 0
  }
  mentionTarget.value = target
  mentionQuery.value = query
  mentionAnchor.value = caret - match[0].length
  void ensureFriendsLoaded()
}

/* ------------------------- @ 面板定位（贴着 @ 所在行） ------------------------- */

let measureEl: HTMLDivElement | null = null

/** 离屏测量容器：复制 textarea 的字体与换行宽度，用来量出某个字符的坐标 */
function getMeasureEl(): HTMLDivElement {
  if (!measureEl) {
    measureEl = document.createElement('div')
    measureEl.setAttribute('aria-hidden', 'true')
    Object.assign(measureEl.style, {
      position: 'absolute',
      top: '0',
      left: '-9999px',
      zIndex: '-1',
      visibility: 'hidden',
      pointerEvents: 'none',
      overflow: 'hidden',
      whiteSpace: 'pre-wrap',
      overflowWrap: 'break-word',
      wordBreak: 'break-word',
      boxSizing: 'border-box',
      border: '0',
      padding: '0',
    })
    document.body.appendChild(measureEl)
  }
  return measureEl
}

interface CaretMetrics {
  /** 字符相对文本内容左上角的水平偏移 */
  x: number
  /** 字符所在行相对文本内容顶部的垂直偏移 */
  y: number
  lineHeight: number
  paddingLeft: number
  paddingTop: number
}

/** 量出 textarea.value[index] 处的坐标与行高（考虑自动换行） */
function measureCaret(el: HTMLTextAreaElement, index: number): CaretMetrics {
  const style = getComputedStyle(el)
  const paddingLeft = parseFloat(style.paddingLeft) || 0
  const paddingTop = parseFloat(style.paddingTop) || 0
  const paddingRight = parseFloat(style.paddingRight) || 0
  const fontSize = parseFloat(style.fontSize) || 14
  const lineHeight = parseFloat(style.lineHeight) || fontSize * 1.4
  const mirror = getMeasureEl()
  mirror.style.fontFamily = style.fontFamily
  mirror.style.fontSize = style.fontSize
  mirror.style.fontWeight = style.fontWeight
  mirror.style.fontStyle = style.fontStyle
  mirror.style.letterSpacing = style.letterSpacing
  mirror.style.lineHeight = style.lineHeight
  mirror.style.wordSpacing = style.wordSpacing
  mirror.style.textIndent = style.textIndent
  mirror.style.width = `${Math.max(0, el.clientWidth - paddingLeft - paddingRight)}px`
  const value = el.value
  mirror.textContent = value.slice(0, Math.max(0, Math.min(index, value.length)))
  const marker = document.createElement('span')
  marker.textContent = '\u200b'
  mirror.appendChild(marker)
  const x = marker.offsetLeft
  const y = marker.offsetTop
  mirror.textContent = ''
  return { x, y, lineHeight, paddingLeft, paddingTop }
}

/** 把面板定位到 @ 所在行的下一行、水平对齐 @（同样考虑滚动与视口翻转） */
function updateMentionPanelPosition() {
  const target = mentionTarget.value
  if (!target) return
  const el = mentionTextarea(target)
  const editor = target === 'comment' ? commentEditor.value : replyEditor.value
  if (!el || !editor) return
  const metrics = measureCaret(el, mentionAnchor.value)
  const elRect = el.getBoundingClientRect()
  const editorRect = editor.getBoundingClientRect()
  const editorWidth = editor.clientWidth || editorRect.width
  const panelWidth = Math.min(300, editorWidth)
  // @ 所在行（相对 textarea 左上角，已扣掉内部滚动偏移）
  const anchorX = metrics.paddingLeft + metrics.x - el.scrollLeft
  const lineTop = metrics.paddingTop + metrics.y - el.scrollTop
  const lineBottom = lineTop + metrics.lineHeight
  const baseLeft = elRect.left - editorRect.left
  const baseTop = elRect.top - editorRect.top
  let left = baseLeft + anchorX
  left = Math.max(0, Math.min(left, Math.max(0, editorWidth - panelWidth)))
  let top = baseTop + lineBottom + 6
  const panelEl = editor.querySelector<HTMLElement>('.mention-panel')
  const panelHeight = panelEl?.offsetHeight ?? 0
  if (panelHeight > 0 && editorRect.top + top + panelHeight > window.innerHeight - 8) {
    // 下方空间不足时翻到 @ 所在行上方；上下都放不下时贴着视口底部（允许越过编辑器顶部，至少不被裁掉）
    const above = baseTop + lineTop - panelHeight - 6
    top = above >= 0 ? above : window.innerHeight - 8 - panelHeight - editorRect.top
  }
  mentionPanelPos.value = { top: Math.round(top), left: Math.round(left) }
}

function handleWindowResize() {
  syncMirrors()
  updateMentionPanelPosition()
}

/** 页面滚动（例如懒加载图片撑开布局）时重新判断面板是否超出视口 */
function handleWindowScroll() {
  if (mentionTarget.value) updateMentionPanelPosition()
}

/** 生成插入文本：普通昵称用 @昵称，含空格/符号或超长时用 @"昵称"（昵称自带双引号则退回 username） */
function buildMentionText(friend: FriendVO): string {
  const nickname = (friend.nickname || '').trim()
  const username = (friend.username || '').trim()
  let name = nickname || username
  if (!name) return ''
  if (PLAIN_MENTION_NAME.test(name)) return `@${name}`
  if (name.includes('"')) {
    // 昵称自带双引号会破坏 @"..." 语法，退回 username
    name = username
    if (!name || name.includes('"')) return ''
    if (PLAIN_MENTION_NAME.test(name)) return `@${name}`
  }
  return `@"${name}"`
}

/** 选中好友：把「@ + 已输入过滤词」替换为规范提及串，并补一个空格 */
function selectMention(friend: FriendVO, target: 'comment' | 'reply') {
  const el = mentionTextarea(target)
  if (!el) {
    closeMention()
    return
  }
  const mention = buildMentionText(friend)
  if (!mention) {
    closeMention()
    return
  }
  const value = el.value
  const caret = el.selectionStart ?? value.length
  const match = MENTION_TRIGGER.exec(value.slice(0, caret))
  if (!match) {
    closeMention()
    return
  }
  const start = caret - match[0].length
  // 同一好友在本次输入里只允许 @ 一次：已在其它位置 @ 过则不再重复插入
  const rest = value.slice(0, start) + value.slice(caret)
  const usedKeys = new Set(findMentionMatches(rest).map((item) => item.name.trim().toLowerCase()))
  if (isFriendMentioned(friend, usedKeys)) {
    closeMention()
    return
  }
  // 补两个空格，和下一个 @ 保持明显间距（渲染 Markdown 时会合并为单个空格）
  const inserted = `${mention}  `
  mentionModel(target).value = value.slice(0, start) + inserted + value.slice(caret)
  closeMention()
  nextTick(() => {
    const pos = start + inserted.length
    el.focus()
    el.setSelectionRange(pos, pos)
  })
}

/** 面板打开时的键盘交互：↑↓ 循环高亮，Enter / Tab 选中，Esc 关闭 */
function handleMentionKeydown(event: KeyboardEvent, target: 'comment' | 'reply') {
  // 输入法组字期间不拦截（Enter 用于上屏）
  if (event.isComposing || event.keyCode === 229) return
  if (mentionTarget.value !== target) return
  if (event.key === 'Escape') {
    event.preventDefault()
    closeMention()
    return
  }
  const list = mentionCandidates.value
  if (!list.length) return
  if (event.key === 'ArrowDown') {
    event.preventDefault()
    mentionActiveIndex.value = (activeMentionIndex.value + 1) % list.length
  } else if (event.key === 'ArrowUp') {
    event.preventDefault()
    mentionActiveIndex.value = (activeMentionIndex.value - 1 + list.length) % list.length
  } else if (event.key === 'Enter' || event.key === 'Tab') {
    event.preventDefault()
    selectMention(list[activeMentionIndex.value] ?? list[0], target)
  }
}

/* ------------------------- 表情面板 ------------------------- */

function toggleEmoji(target: 'comment' | 'reply') {
  emojiTarget.value = emojiTarget.value === target ? null : target
}

/** 在当前 textarea 的光标处插入 emoji，插入后归还焦点并复位光标 */
function insertEmoji(emoji: string) {
  const target = emojiTarget.value
  if (!target) return
  const el = target === 'comment' ? commentTextarea.value : replyTextarea.value
  const model = target === 'comment' ? content : replyContent
  if (!el) return
  const start = el.selectionStart ?? el.value.length
  const end = el.selectionEnd ?? el.value.length
  const current = model.value
  model.value = current.slice(0, start) + emoji + current.slice(end)
  emojiTarget.value = null
  closeMention()
  nextTick(() => {
    el.focus()
    const pos = start + emoji.length
    el.setSelectionRange(pos, pos)
  })
}

function closeEmojiOnOutside(event: MouseEvent) {
  if (!emojiTarget.value) return
  const target = event.target as HTMLElement | null
  if (target && (target.closest('.emoji-panel') || target.closest('.emoji-btn'))) return
  emojiTarget.value = null
}

function closeEmojiOnEsc(event: KeyboardEvent) {
  if (event.key === 'Escape') emojiTarget.value = null
}

const totalCount = computed(() => {
  if (!comments.value.length) return props.initialCount ?? 0
  return comments.value.reduce((sum, item) => sum + 1 + (item.replies?.length ?? 0), 0)
})

async function load() {
  loading.value = true
  try {
    comments.value = await getComments(props.articleId)
  } catch {
    comments.value = []
  } finally {
    loading.value = false
  }
}

async function submitComment() {
  if (!content.value.trim()) return
  feedback.value = ''
  submitting.value = true
  try {
    await createComment({ articleId: props.articleId, content: content.value.trim() })
    content.value = ''
    closeMention()
    feedbackError.value = false
    feedback.value = '评论已提交，审核通过后将展示。'
  } catch (e) {
    feedbackError.value = true
    feedback.value = (e as Error).message
  } finally {
    submitting.value = false
  }
}

function toggleReply(id: number) {
  replyTo.value = replyTo.value === id ? null : id
  replyContent.value = ''
  replyFeedback.value = ''
  // 回复框收起 / 切换目标时关掉 @ 面板（避免面板挂在已销毁的 textarea 上）
  closeMention()
}

async function submitReply(parentId: number) {
  if (!replyContent.value.trim()) return
  replyFeedback.value = ''
  replying.value = true
  try {
    await createComment({
      articleId: props.articleId,
      content: replyContent.value.trim(),
      parentId,
    })
    replyContent.value = ''
    replyFeedbackError.value = false
    replyFeedback.value = '回复已提交，审核通过后将展示。'
  } catch (e) {
    replyFeedbackError.value = true
    replyFeedback.value = (e as Error).message
  } finally {
    replying.value = false
  }
}

let resizeObserver: ResizeObserver | null = null

// 输入内容变化（含手打、选中好友、插入表情、重置）后刷新镜像层滚动与右侧占位
watch(
  [content, replyContent],
  () => {
    syncMirrors()
  },
  { flush: 'post' },
)

// 面板开关、过滤词、@ 位置、好友列表加载完成等都会影响面板尺寸 / 位置
watch(
  [mentionTarget, mentionAnchor, mentionQuery, mentionCandidates, friendsLoading, friendsFailed],
  () => {
    // 等模板 ref（面板本身）在本次刷新里就位后再量高度，便于判断是否需要上下翻转
    void nextTick(updateMentionPanelPosition)
  },
  { flush: 'post' },
)

// 回复框按需挂载 / 卸载：观察它的尺寸变化并同步镜像层
watch(
  replyTextarea,
  (el, prev) => {
    if (resizeObserver) {
      if (prev) resizeObserver.unobserve(prev)
      if (el) resizeObserver.observe(el)
    }
    void nextTick(syncMirrors)
  },
  { flush: 'post' },
)

onMounted(() => {
  load()
  document.addEventListener('click', closeEmojiOnOutside)
  document.addEventListener('keydown', closeEmojiOnEsc)
  window.addEventListener('resize', handleWindowResize)
  window.addEventListener('scroll', handleWindowScroll, { passive: true })
  if (typeof ResizeObserver !== 'undefined') {
    resizeObserver = new ResizeObserver(() => {
      syncMirrors()
      updateMentionPanelPosition()
    })
    if (commentTextarea.value) resizeObserver.observe(commentTextarea.value)
    if (replyTextarea.value) resizeObserver.observe(replyTextarea.value)
  }
  syncMirrors()
})

onBeforeUnmount(() => {
  document.removeEventListener('click', closeEmojiOnOutside)
  document.removeEventListener('keydown', closeEmojiOnEsc)
  window.removeEventListener('resize', handleWindowResize)
  window.removeEventListener('scroll', handleWindowScroll)
  resizeObserver?.disconnect()
  resizeObserver = null
  measureEl?.remove()
  measureEl = null
})
</script>

<style scoped>
.comments {
  margin-top: 80px;
  padding-top: 40px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.comments-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 36px;
}
.count {
  color: rgb(var(--acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 0.4em;
  vertical-align: super;
}
/* 输入框外壳：边框与底色从 textarea 移到外壳上，让镜像层可以垫在 textarea 下方 */
.mention-input {
  position: relative;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  background: rgb(var(--paper-rgb) / 0.02);
  transition: border-color 0.2s;
}
.mention-input:focus-within {
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.comment-form textarea,
.reply-form textarea {
  position: relative;
  z-index: 1;
  display: block;
  width: 100%;
  resize: vertical;
  border: none;
  background: transparent;
  padding: 16px 16px 54px;
  color: rgb(var(--paper-rgb));
  font-family: inherit;
  font-weight: inherit;
  font-size: 14px;
  line-height: 1.7;
  letter-spacing: normal;
  outline: none;
  box-sizing: border-box;
}
/* 背景镜像层：文字透明，仅负责 @提及 的高亮背景；字体 / 换行 / 内边距必须与 textarea 完全一致 */
.mention-mirror {
  position: absolute;
  inset: 0;
  z-index: 0;
  overflow: hidden;
  border: 0;
  padding: 16px 16px 54px;
  box-sizing: border-box;
  font-family: inherit;
  font-weight: inherit;
  font-size: 14px;
  line-height: 1.7;
  letter-spacing: normal;
  color: transparent;
  white-space: pre-wrap;
  overflow-wrap: break-word;
  word-break: break-word;
  pointer-events: none;
  user-select: none;
  -webkit-user-select: none;
}
.mention-mirror :deep(.mention-token) {
  padding: 0 2px;
  margin: 0 -2px;
  border-radius: 3px;
  border-bottom: 1px solid rgb(var(--acid-rgb) / 0.75);
  background: rgb(var(--acid-rgb) / 0.2);
  color: transparent;
  -webkit-box-decoration-break: clone;
  box-decoration-break: clone;
}
.comment-form textarea::placeholder,
.reply-form textarea::placeholder {
  color: rgb(var(--paper-rgb) / 0.25);
}
.form-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12px;
}
.form-hint {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.editor {
  position: relative;
}
/* 表情按钮悬浮在输入框右下角，不额外占一行 */
.editor-toolbar {
  position: absolute;
  right: 10px;
  bottom: 10px;
  z-index: 5;
  display: flex;
  align-items: center;
  gap: 8px;
}
.emoji-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  font-size: 16px;
  line-height: 1;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  background: rgb(var(--ink-rgb));
  color: rgb(var(--paper-rgb) / 0.7);
  transition: border-color 0.2s, background 0.2s;
}
.emoji-btn:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  background: rgb(var(--paper-rgb) / 0.06);
}
.emoji-panel {
  position: absolute;
  right: 0;
  bottom: calc(100% + 8px);
  z-index: 20;
  display: grid;
  grid-template-columns: repeat(8, 1fr);
  gap: 2px;
  width: 272px;
  padding: 8px;
  background: rgb(var(--ink-rgb));
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  box-shadow: 0 10px 28px rgb(0 0 0 / 0.28);
}
.emoji-panel button {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  font-size: 17px;
  line-height: 1;
  border-radius: 4px;
  transition: background 0.15s;
}
.emoji-panel button:hover {
  background: rgb(var(--paper-rgb) / 0.1);
}
/* @ 好友选择面板：挂在 .editor 包裹层下，位置由 JS 计算（贴着 @ 所在行，见 updateMentionPanelPosition） */
.mention-panel {
  position: absolute;
  z-index: 30;
  width: min(300px, 100%);
  max-height: 220px;
  overflow-y: auto;
  padding: 4px;
  background: rgb(var(--ink-rgb));
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  box-shadow: 0 10px 28px rgb(0 0 0 / 0.28);
}
.mention-item {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 6px 8px;
  border-radius: 4px;
  color: rgb(var(--paper-rgb) / 0.7);
  text-align: left;
  transition: background 0.15s;
}
.mention-item:hover,
.mention-item.active {
  background: rgb(var(--paper-rgb) / 0.1);
}
.mention-avatar {
  display: grid;
  place-items: center;
  width: 24px;
  height: 24px;
  flex: none;
  border-radius: 999px;
  object-fit: cover;
  background: rgb(var(--acid-rgb) / 0.1);
  border: 1px solid rgb(var(--acid-rgb) / 0.25);
  color: rgb(var(--acid-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 11px;
  font-weight: 600;
}
img.mention-avatar {
  border: none;
}
.mention-name {
  overflow: hidden;
  font-size: 13px;
  color: rgb(var(--paper-rgb) / 0.85);
  white-space: nowrap;
  text-overflow: ellipsis;
}
.mention-username {
  margin-left: auto;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.35);
  white-space: nowrap;
}
.mention-status {
  padding: 10px 8px;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.4);
  text-align: center;
}
.form-actions button {
  padding: 11px 24px;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  transition: background 0.2s, opacity 0.2s;
}
.form-actions button:hover:not(:disabled) {
  background: rgb(var(--paper-rgb));
  color: rgb(var(--ink-rgb));
}
.form-actions button:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}
.feedback {
  margin: 12px 0 0;
  font-size: 12px;
  color: rgb(var(--acid-rgb));
}
.feedback.error {
  color: rgb(var(--ember-rgb));
}
.login-prompt {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
  padding: 24px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.02);
  color: rgb(var(--paper-rgb) / 0.45);
  font-size: 13px;
}
.login-btn {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 10px 20px;
  border: 1px solid rgb(var(--acid-rgb) / 0.4);
  color: rgb(var(--acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
  transition: background 0.2s;
}
.login-btn:hover {
  background: rgb(var(--acid-rgb) / 0.08);
}
.comments-loading,
.comments-empty {
  padding: 40px 0;
  color: rgb(var(--paper-rgb) / 0.3);
  font-size: 13px;
  text-align: center;
}
.comment-list {
  margin-top: 40px;
}
.comment-item {
  display: flex;
  gap: 16px;
  padding: 26px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.comment-avatar {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  flex: none;
  border-radius: 999px;
  overflow: hidden;
  background: rgb(var(--acid-rgb) / 0.1);
  border: 1px solid rgb(var(--acid-rgb) / 0.25);
  color: rgb(var(--acid-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
  font-weight: 600;
}
.comment-avatar img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.comment-avatar.small {
  width: 30px;
  height: 30px;
  font-size: 12px;
}
.comment-body {
  flex: 1;
  min-width: 0;
}
.comment-meta {
  display: flex;
  align-items: baseline;
  gap: 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.comment-name {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.85);
}
.comment-content {
  margin: 12px 0 10px;
  font-size: 14px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.65);
  word-break: break-word;
}
/* 渲染后的 @提及 高亮（正文与代码块外的文本） */
.comment-content :deep(.comment-mention) {
  padding: 0 3px;
  border-radius: 3px;
  background: rgb(var(--acid-rgb) / 0.12);
  color: rgb(var(--acid-rgb));
  font-weight: 500;
  -webkit-box-decoration-break: clone;
  box-decoration-break: clone;
}
/* Markdown 富文本排版（:deep 穿透 v-html 内容） */
.comment-content :deep(p) {
  margin: 0 0 0.7em;
}
.comment-content :deep(p:last-child) {
  margin-bottom: 0;
}
.comment-content :deep(strong),
.comment-content :deep(b) {
  color: rgb(var(--paper-rgb) / 0.9);
  font-weight: 600;
}
.comment-content :deep(em),
.comment-content :deep(i) {
  font-style: italic;
}
.comment-content :deep(del),
.comment-content :deep(s) {
  color: rgb(var(--paper-rgb) / 0.4);
  text-decoration: line-through;
}
.comment-content :deep(a) {
  color: rgb(var(--acid-rgb));
  text-decoration: underline;
  text-underline-offset: 3px;
  transition: opacity 0.2s;
}
.comment-content :deep(a:hover) {
  opacity: 0.78;
}
.comment-content :deep(code) {
  padding: 1px 5px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 0.88em;
  background: rgb(var(--paper-rgb) / 0.08);
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  border-radius: 3px;
}
.comment-content :deep(pre) {
  margin: 0.7em 0;
  padding: 12px 14px;
  overflow-x: auto;
  background: rgb(var(--paper-rgb) / 0.05);
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  border-radius: 4px;
}
.comment-content :deep(pre code) {
  padding: 0;
  background: none;
  border: none;
  font-size: 12.5px;
  line-height: 1.6;
}
.comment-content :deep(blockquote) {
  margin: 0.7em 0;
  padding: 2px 0 2px 14px;
  border-left: 2px solid rgb(var(--acid-rgb) / 0.5);
  color: rgb(var(--paper-rgb) / 0.5);
}
.comment-content :deep(ul),
.comment-content :deep(ol) {
  margin: 0.5em 0;
  padding-left: 1.4em;
}
.comment-content :deep(ul) {
  list-style: disc;
}
.comment-content :deep(ol) {
  list-style: decimal;
}
.comment-content :deep(li) {
  margin: 0.2em 0;
}
.comment-content :deep(hr) {
  margin: 0.9em 0;
  border: none;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.reply-toggle {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.35);
  transition: color 0.2s;
}
.reply-toggle:hover {
  color: rgb(var(--acid-rgb));
}
.reply-form {
  margin: 16px 0 8px;
}
.replies {
  margin-top: 18px;
  padding-left: 18px;
  border-left: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.reply-item {
  display: flex;
  gap: 12px;
  padding: 14px 0;
}
@media (max-width: 640px) {
  .comments-head {
    flex-direction: column;
    align-items: flex-start;
  }
  .login-prompt {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
