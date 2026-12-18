<template>
  <Teleport to="body">
    <Transition name="cp-fade">
      <div v-if="open" class="cp-overlay" @click.self="close">
        <div
          class="cp-panel"
          role="dialog"
          aria-modal="true"
          aria-label="命令面板"
        >
          <div class="cp-search">
            <Search :size="18" class="cp-search-icon" aria-hidden="true" />
            <input
              ref="inputEl"
              v-model="query"
              type="text"
              class="cp-input"
              aria-label="搜索页面、动作或内容"
              placeholder="搜索页面、动作或内容…"
              autocomplete="off"
              spellcheck="false"
              @keydown.down.prevent="move(1)"
              @keydown.up.prevent="move(-1)"
              @keydown.enter.prevent="executeActive"
              @keydown.esc.prevent="close"
            />
            <kbd class="cp-kbd">ESC</kbd>
          </div>

          <div ref="bodyEl" class="cp-body">
            <template v-if="sections.length">
              <div v-for="section in sections" :key="section.id" class="cp-section">
                <p class="cp-section-label">{{ section.label }}</p>
                <button
                  v-for="item in section.items"
                  :key="item.key"
                  type="button"
                  class="cp-row"
                  :class="{ active: item.index === activeIndex }"
                  @mousemove="setActive(item.index)"
                  @click="execute(item)"
                >
                  <component :is="item.icon" :size="16" class="cp-row-icon" aria-hidden="true" />
                  <span class="cp-row-main">
                    <span class="cp-row-title">{{ item.title }}</span>
                    <span v-if="item.subtitle" class="cp-row-sub">{{ item.subtitle }}</span>
                  </span>
                  <span v-if="item.badge" class="cp-row-badge">{{ item.badge }}</span>
                  <ArrowRight :size="14" class="cp-row-arrow" aria-hidden="true" />
                </button>
              </div>
            </template>

            <p v-if="query.trim() && !resultItems.length" class="cp-status">
              {{ searching ? '搜索中…' : '没有找到相关内容' }}
            </p>
            <p v-else-if="!query.trim() && !sections.length" class="cp-status">没有可用命令</p>
          </div>

          <div class="cp-foot">
            <span class="cp-hint"><kbd>↑</kbd><kbd>↓</kbd> 选择</span>
            <span class="cp-hint"><kbd>↵</kbd> 执行</span>
            <span class="cp-hint"><kbd>Esc</kbd> 关闭</span>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch, type Component } from 'vue'
import { useRouter } from 'vue-router'
import {
  Archive,
  ArrowRight,
  BarChart3,
  Bell,
  Clock,
  Dices,
  FileText,
  FlaskConical,
  Home,
  Images,
  Layers,
  Library,
  Link,
  MessageCircle,
  MessageSquare,
  Moon,
  Network,
  Notebook,
  PenLine,
  Search,
  Sparkles,
  Sun,
  Users,
  Wrench,
} from 'lucide-vue-next'
import { pageArticles, searchSite, type SearchResultVO } from '@/api/content'
import { useThemeStore } from '@/stores/theme'

interface RowItem {
  key: string
  icon: Component
  title: string
  subtitle?: string
  badge?: string
  keywords?: string
  run: () => void
}

interface PageDef {
  name: string
  title: string
  icon: Component
  keywords: string
}

interface ActionDef {
  key: string
  icon: Component
  title: string
  subtitle: string
  keywords: string
  run: () => void
}

const STATIC_PAGES: PageDef[] = [
  { name: 'home', title: 'Home 首页', icon: Home, keywords: 'home 首页 start 起始页' },
  { name: 'journal', title: 'Journal 文章', icon: FileText, keywords: 'journal 文章 posts article 博客' },
  { name: 'works', title: 'Works 作品', icon: Layers, keywords: 'works 作品 projects project 项目' },
  { name: 'lab', title: 'Lab 实验室', icon: FlaskConical, keywords: 'lab 实验室 experiment 实验' },
  { name: 'notes', title: 'Notes 笔记', icon: Notebook, keywords: 'notes 笔记 note' },
  { name: 'note-graph', title: '知识图谱 · Graph', icon: Network, keywords: '知识图谱 graph 图谱 notes 笔记' },
  { name: 'series', title: 'Series 专栏', icon: Library, keywords: 'series 专栏 column 合集' },
  { name: 'gallery', title: 'Gallery 相册', icon: Images, keywords: 'gallery 相册 photos 图片 album' },
  { name: 'guestbook', title: 'Guestbook 留言板', icon: MessageSquare, keywords: 'guestbook 留言板 留言 message' },
  { name: 'links', title: 'Links 友链', icon: Link, keywords: 'links 友链 friends 链接' },
  { name: 'archive', title: 'Archive 归档', icon: Archive, keywords: 'archive 归档 时间线' },
  { name: 'stats', title: 'Stats 数据面板', icon: BarChart3, keywords: 'stats 数据面板 数据 statistics dashboard' },
  { name: 'now', title: 'Now', icon: Clock, keywords: 'now 现在 近况' },
  { name: 'tools', title: 'Tools 小工具', icon: Wrench, keywords: 'tools 小工具 utilities 工具' },
  { name: 'ask', title: 'Ask · 站内 AI 问答', icon: Sparkles, keywords: 'ask ai 问答 站内 智能' },
  { name: 'search', title: 'Search 搜索', icon: Search, keywords: 'search 搜索 检索' },
  { name: 'studio', title: 'Studio 创作中心', icon: PenLine, keywords: 'studio 创作中心 写作 editor' },
  { name: 'chat', title: 'Chat 消息', icon: MessageCircle, keywords: 'chat 消息 messages 私信' },
  { name: 'notifications', title: '通知中心', icon: Bell, keywords: 'notifications 通知 message 消息' },
  { name: 'friends', title: '好友', icon: Users, keywords: 'friends 好友 关注' },
]

const router = useRouter()
const theme = useThemeStore()

const open = ref(false)
const query = ref('')
const activeIndex = ref(0)
const results = ref<SearchResultVO[]>([])
const searching = ref(false)

const inputEl = ref<HTMLInputElement | null>(null)
const bodyEl = ref<HTMLElement | null>(null)

let searchTimer: number | undefined
let searchSeq = 0
let randomBusy = false
let previousOverflow = ''

const normalizedQuery = computed(() => query.value.trim().toLowerCase())

function matchesText(title: string, keywords: string, q: string) {
  return `${title} ${keywords}`.toLowerCase().includes(q)
}

const pageItems = computed<RowItem[]>(() => {
  const q = normalizedQuery.value
  return STATIC_PAGES.filter((page) => !q || matchesText(page.title, page.keywords, q)).map((page) => ({
    key: `page-${page.name}`,
    icon: page.icon,
    title: page.title,
    keywords: page.keywords,
    run: () => goToPage(page.name),
  }))
})

const actionDefs = computed<ActionDef[]>(() => [
  {
    key: 'action-theme',
    icon: theme.isDark ? Sun : Moon,
    title: theme.isDark ? '切换到亮色模式' : '切换到暗色模式',
    subtitle: '主题外观',
    keywords: 'theme 主题 暗色 亮色 切换 toggle dark light 配色',
    // 动作执行后保持面板打开，方便继续操作
    run: () => theme.toggle(),
  },
  {
    key: 'action-random',
    icon: Dices,
    title: '随机读一篇文章',
    subtitle: '从文章库中抽取一篇',
    keywords: 'random 随机 阅读 article 文章 抽一篇',
    run: () => void openRandomArticle(),
  },
])

const actionItems = computed<RowItem[]>(() => {
  const q = normalizedQuery.value
  return actionDefs.value
    .filter((action) => !q || matchesText(action.title, action.keywords, q))
    .map((action) => ({
      key: action.key,
      icon: action.icon,
      title: action.title,
      subtitle: action.subtitle,
      keywords: action.keywords,
      run: action.run,
    }))
})

function typeLabel(type: string) {
  if (type === 'NOTE') return '笔记'
  if (type === 'PROJECT') return '作品'
  return '文章'
}

function iconForType(type: string): Component {
  if (type === 'NOTE') return Notebook
  if (type === 'PROJECT') return Layers
  return FileText
}

function cleanText(value?: string) {
  if (!value) return ''
  return value
    .replace(/\[\[H\]\]|\[\[\/H\]\]/g, '')
    .replace(/<[^>]+>/g, '')
    .replace(/\s+/g, ' ')
    .trim()
}

const resultItems = computed<RowItem[]>(() =>
  results.value.map((item) => ({
    key: `result-${item.type}-${item.id}`,
    icon: iconForType(item.type),
    title: item.title || item.highlightTitle || '未命名',
    subtitle: cleanText(item.summary) || cleanText(item.highlightSummary) || cleanText(item.highlightContent),
    badge: typeLabel(item.type),
    run: () => void goToResult(item),
  })),
)

const sections = computed(() => {
  const raw = [
    { id: 'pages', label: '跳转', items: pageItems.value },
    { id: 'actions', label: '动作', items: actionItems.value },
    { id: 'results', label: '搜索', items: resultItems.value },
  ].filter((section) => section.items.length > 0)

  let cursor = 0
  return raw.map((section) => ({
    ...section,
    items: section.items.map((item) => ({ ...item, index: cursor++ })),
  }))
})

const flatRows = computed(() => sections.value.flatMap((section) => section.items))

watch(query, (value) => {
  activeIndex.value = 0
  window.clearTimeout(searchTimer)

  const keyword = value.trim()
  if (!keyword) {
    searchSeq++
    results.value = []
    searching.value = false
    return
  }

  searching.value = true
  const seq = ++searchSeq
  searchTimer = window.setTimeout(() => {
    void performSearch(keyword, seq)
  }, 200)
})

watch(
  () => flatRows.value.length,
  (length) => {
    if (activeIndex.value >= length) activeIndex.value = 0
  },
)

async function performSearch(keyword: string, seq: number) {
  try {
    const data = await searchSite(keyword, 'ALL', 1, 8)
    if (seq !== searchSeq) return
    results.value = data.records ?? []
  } catch {
    // 失败静默：保留空结果，不影响本地过滤与其他交互
    if (seq !== searchSeq) return
    results.value = []
  } finally {
    if (seq === searchSeq) searching.value = false
  }
}

function setActive(index: number) {
  activeIndex.value = index
}

function move(delta: number) {
  const total = flatRows.value.length
  if (!total) return
  activeIndex.value = (activeIndex.value + delta + total) % total
  void nextTick(() => {
    bodyEl.value?.querySelector<HTMLElement>('.cp-row.active')?.scrollIntoView({ block: 'nearest' })
  })
}

function execute(item: RowItem) {
  item.run()
}

function executeActive() {
  const item = flatRows.value[activeIndex.value]
  if (item) execute(item)
}

function goToPage(name: string) {
  close()
  void router.push({ name }).catch(() => undefined)
}

async function goToResult(item: SearchResultVO) {
  let route: { name: string; params: { slug: string } }
  if (item.type === 'NOTE') route = { name: 'note', params: { slug: item.slug } }
  else if (item.type === 'PROJECT') route = { name: 'work', params: { slug: item.slug } }
  else route = { name: 'article', params: { slug: item.slug } }
  close()
  await router.push(route).catch(() => undefined)
}

async function openRandomArticle() {
  if (randomBusy) return
  randomBusy = true
  try {
    const data = await pageArticles({ page: 1, pageSize: 30 })
    const list = data.records ?? []
    if (!list.length) {
      close()
      await router.push({ name: 'journal' }).catch(() => undefined)
      return
    }
    const pick = list[Math.floor(Math.random() * list.length)]
    close()
    await router.push({ name: 'article', params: { slug: pick.slug } }).catch(() => undefined)
  } catch {
    close()
    await router.push({ name: 'journal' }).catch(() => undefined)
  } finally {
    randomBusy = false
  }
}

function openPalette() {
  if (open.value) {
    void nextTick(() => inputEl.value?.focus())
    return
  }
  open.value = true
  query.value = ''
  results.value = []
  searching.value = false
  activeIndex.value = 0
  searchSeq++
  window.clearTimeout(searchTimer)
  previousOverflow = document.body.style.overflow
  document.body.style.overflow = 'hidden'
  void nextTick(() => inputEl.value?.focus())
}

function close() {
  if (!open.value) return
  open.value = false
  window.clearTimeout(searchTimer)
  searchSeq++
  document.body.style.overflow = previousOverflow
}

function toggle() {
  if (open.value) close()
  else openPalette()
}

function onGlobalKeydown(event: KeyboardEvent) {
  if ((event.metaKey || event.ctrlKey) && !event.altKey && (event.key === 'k' || event.key === 'K')) {
    event.preventDefault()
    toggle()
    return
  }
  if (event.key === 'Escape' && open.value) {
    event.preventDefault()
    close()
  }
}

onMounted(() => {
  window.addEventListener('keydown', onGlobalKeydown)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onGlobalKeydown)
  window.clearTimeout(searchTimer)
  searchSeq++
  if (open.value) document.body.style.overflow = previousOverflow
})
</script>

<style scoped>
.cp-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  display: flex;
  justify-content: center;
  align-items: flex-start;
  padding: clamp(48px, 10vh, 120px) 16px 16px;
  background: rgb(0 0 0 / 0.55);
  -webkit-backdrop-filter: blur(6px);
  backdrop-filter: blur(6px);
}

.cp-panel {
  display: flex;
  flex-direction: column;
  width: 100%;
  max-width: 640px;
  max-height: min(640px, calc(100vh - 140px));
  overflow: hidden;
  background: rgb(var(--ink-rgb) / 0.97);
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  box-shadow: 0 40px 120px rgb(0 0 0 / 0.55);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  color: rgb(var(--paper-rgb));
}

.cp-search {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 18px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
  color: rgb(var(--paper-rgb) / 0.45);
}

.cp-search-icon {
  flex: none;
}

.cp-input {
  flex: 1;
  min-width: 0;
  background: transparent;
  border: 0;
  outline: none;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 16px;
  color: rgb(var(--paper-rgb));
}

.cp-input::placeholder {
  color: rgb(var(--paper-rgb) / 0.3);
}

.cp-kbd {
  flex: none;
  padding: 3px 7px;
  border: 1px solid rgb(var(--paper-rgb) / 0.18);
  font-family: inherit;
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.4);
}

.cp-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 8px 8px 12px;
  scrollbar-width: thin;
  scrollbar-color: rgb(var(--fog-rgb) / 0.4) transparent;
}

.cp-section {
  padding-top: 8px;
}

.cp-section + .cp-section {
  margin-top: 4px;
}

.cp-section-label {
  margin: 4px 10px 6px;
  font-size: 9px;
  letter-spacing: 0.22em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.3);
}

.cp-row {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding: 10px 12px;
  text-align: left;
  border-left: 2px solid transparent;
  color: rgb(var(--paper-rgb) / 0.78);
  transition: background 0.15s, color 0.15s, border-color 0.15s;
}

.cp-row.active {
  background: rgb(var(--acid-rgb) / 0.12);
  border-left-color: rgb(var(--acid-rgb));
  color: rgb(var(--paper-rgb));
}

.cp-row.active .cp-row-icon,
.cp-row.active .cp-row-arrow {
  color: rgb(var(--acid-rgb));
}

.cp-row-icon {
  flex: none;
  color: rgb(var(--paper-rgb) / 0.5);
}

.cp-row-main {
  display: flex;
  flex-direction: column;
  min-width: 0;
  flex: 1;
  gap: 2px;
}

.cp-row-title {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
  font-weight: 500;
  color: inherit;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cp-row-sub {
  font-size: 11px;
  line-height: 1.4;
  color: rgb(var(--paper-rgb) / 0.42);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cp-row-badge {
  flex: none;
  padding: 2px 8px;
  border: 1px solid rgb(var(--acid-rgb) / 0.5);
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--acid-rgb));
  white-space: nowrap;
}

.cp-row-arrow {
  flex: none;
  color: rgb(var(--paper-rgb) / 0.25);
  opacity: 0;
  transition: opacity 0.15s;
}

.cp-row.active .cp-row-arrow {
  opacity: 1;
}

.cp-status {
  margin: 16px 10px;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.38);
}

.cp-foot {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 10px 18px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.12);
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.35);
}

.cp-hint {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.cp-hint kbd {
  padding: 2px 6px;
  border: 1px solid rgb(var(--paper-rgb) / 0.18);
  font-family: inherit;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.5);
}

.cp-fade-enter-active,
.cp-fade-leave-active {
  transition: opacity 0.16s ease;
}

.cp-fade-enter-active .cp-panel,
.cp-fade-leave-active .cp-panel {
  transition: transform 0.18s ease, opacity 0.18s ease;
}

.cp-fade-enter-from,
.cp-fade-leave-to {
  opacity: 0;
}

.cp-fade-enter-from .cp-panel,
.cp-fade-leave-to .cp-panel {
  transform: translateY(-8px) scale(0.98);
  opacity: 0;
}

@media (max-width: 640px) {
  .cp-overlay {
    padding: 0;
    align-items: stretch;
  }
  .cp-panel {
    max-width: 100%;
    max-height: 100vh;
    border-radius: 0;
    border-left: 0;
    border-right: 0;
  }
  .cp-foot {
    padding-bottom: calc(10px + env(safe-area-inset-bottom));
  }
}
</style>
