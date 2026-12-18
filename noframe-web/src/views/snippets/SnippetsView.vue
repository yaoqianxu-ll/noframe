<template>
  <div>
    <section v-reveal class="container-nf page-hero">
      <LightRays />
      <p class="eyebrow mb-6">REUSABLE BITS / CODE NOTES</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(56px,10vw,140px)]">
          SNIPPETS<span class="text-acid">.</span>
        </h1>
        <div class="hero-side">
          <p>随手可复用的代码片段与配置备忘。按语言筛选，一键复制，直接带走。</p>
          <span class="count">{{ total }} SNIPPETS</span>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf snippets-body">
      <div class="filters">
        <div class="chips">
          <button
            type="button"
            class="chip"
            :class="{ active: activeLanguage === '' }"
            @click="selectLanguage('')"
          >
            全部
          </button>
          <button
            v-for="language in languages"
            :key="language"
            type="button"
            class="chip"
            :class="{ active: activeLanguage === language }"
            @click="selectLanguage(language)"
          >
            {{ language }}
          </button>
        </div>
        <label class="search">
          <Search :size="15" />
          <input
            v-model="keyword"
            type="search"
            placeholder="搜索标题 / 描述 / 标签…"
            @input="onKeywordInput"
            @keyup.enter="searchNow"
          />
        </label>
      </div>

      <div v-if="loading && snippets.length === 0" class="state-text">代码片段加载中…</div>
      <div v-else-if="snippets.length" class="snippet-list">
        <article v-for="snippet in snippets" :key="snippet.id" class="snippet-card">
          <header class="snippet-head">
            <div class="snippet-title-row">
              <h2 class="snippet-title">{{ snippet.title }}</h2>
              <span class="lang-badge">{{ snippet.language || 'text' }}</span>
            </div>
            <p v-if="snippet.description" class="snippet-desc">{{ snippet.description }}</p>
            <div v-if="tagsOf(snippet).length" class="snippet-tags">
              <span v-for="tag in tagsOf(snippet)" :key="tag" class="tag">{{ tag }}</span>
            </div>
          </header>

          <div class="code-shell">
            <div class="code-bar">
              <span class="code-lang">{{ snippet.language || 'text' }}</span>
              <button
                type="button"
                class="copy-btn"
                :class="{ copied: copiedId === snippet.id }"
                @click="copy(snippet)"
              >
                <Check v-if="copiedId === snippet.id" :size="14" />
                <Copy v-else :size="14" />
                {{ copiedId === snippet.id ? '已复制' : '复制' }}
              </button>
            </div>
            <div
              class="code-wrap"
              :class="{ collapsed: isCollapsible(snippet) && !isExpanded(snippet.id) }"
            >
              <pre class="code-block"><code class="hljs" v-html="highlighted.get(snippet.id) ?? ''"></code></pre>
            </div>
          </div>
          <div v-if="isCollapsible(snippet)" class="collapse-row">
            <button type="button" class="collapse-btn" @click="toggleExpand(snippet.id)">
              {{ isExpanded(snippet.id) ? '收起' : '展开全部' }}
              <ChevronUp v-if="isExpanded(snippet.id)" :size="14" />
              <ChevronDown v-else :size="14" />
            </button>
          </div>

          <footer class="snippet-foot">
            <span>{{ formatDateTime(snippet.updateTime) }}</span>
          </footer>
        </article>

        <div v-if="hasMore" class="load-more">
          <button type="button" :disabled="loading" @click="loadMore">
            {{ loading ? '加载中…' : '加载更多' }}
            <ArrowDown :size="15" />
          </button>
        </div>
      </div>
      <div v-else class="state-text">没有找到符合条件的代码片段。</div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import hljs from 'highlight.js'
import { ArrowDown, Check, ChevronDown, ChevronUp, Copy, Search } from 'lucide-vue-next'
import LightRays from '@/components/bits/LightRays.vue'
import { getSnippetLanguages, pageSnippets, type SnippetVO } from '@/api/snippets'
import { useSiteStore } from '@/stores/site'
import { useSeo } from '@/composables/useSeo'
import { formatDateTime } from '@/lib/utils'

const PAGE_SIZE = 12
const COLLAPSE_LINES = 14

const site = useSiteStore()
const snippets = ref<SnippetVO[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const languages = ref<string[]>([])
const activeLanguage = ref('')
const keyword = ref('')
const copiedId = ref<number | null>(null)
const expanded = ref<Record<number, boolean>>({})

let requestSeq = 0
let searchTimer: ReturnType<typeof setTimeout> | undefined
let copyTimer: ReturnType<typeof setTimeout> | undefined

const hasMore = computed(() => snippets.value.length < total.value)

const highlighted = computed(() => {
  const map = new Map<number, string>()
  for (const snippet of snippets.value) {
    map.set(snippet.id, highlightCode(snippet.code, snippet.language))
  }
  return map
})

useSeo(() => ({
  title: 'Snippets · 代码片段',
  description: 'NOFRAME 代码片段库：可复用的代码片段与配置备忘，按语言筛选并一键复制。',
  keywords: site.siteKeywords,
  canonical: '/snippets',
}))

function escapeHtml(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
}

function highlightCode(code: string, language: string): string {
  const lang = (language || '').trim().toLowerCase()
  try {
    const target = lang && hljs.getLanguage(lang) ? lang : 'plaintext'
    return hljs.highlight(code, { language: target, ignoreIllegals: true }).value
  } catch {
    return escapeHtml(code)
  }
}

function tagsOf(snippet: SnippetVO): string[] {
  return (snippet.tags || '')
    .split(/[,，]/)
    .map((tag) => tag.trim())
    .filter(Boolean)
}

function isCollapsible(snippet: SnippetVO): boolean {
  return snippet.code.split('\n').length > COLLAPSE_LINES
}

function isExpanded(id: number): boolean {
  return Boolean(expanded.value[id])
}

function toggleExpand(id: number) {
  expanded.value = { ...expanded.value, [id]: !expanded.value[id] }
}

async function copy(snippet: SnippetVO) {
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(snippet.code)
    } else {
      const textarea = document.createElement('textarea')
      textarea.value = snippet.code
      textarea.style.position = 'fixed'
      textarea.style.opacity = '0'
      document.body.appendChild(textarea)
      textarea.select()
      document.execCommand('copy')
      document.body.removeChild(textarea)
    }
    copiedId.value = snippet.id
    if (copyTimer) clearTimeout(copyTimer)
    copyTimer = setTimeout(() => {
      if (copiedId.value === snippet.id) copiedId.value = null
    }, 1800)
  } catch {
    copiedId.value = null
  }
}

async function loadLanguages() {
  try {
    languages.value = await getSnippetLanguages()
  } catch {
    languages.value = []
  }
}

async function reload() {
  const seq = ++requestSeq
  loading.value = true
  try {
    const data = await pageSnippets({
      page: 1,
      pageSize: PAGE_SIZE,
      language: activeLanguage.value || undefined,
      keyword: keyword.value.trim() || undefined,
    })
    if (seq !== requestSeq) return
    snippets.value = data.records
    total.value = data.total
    page.value = 1
    expanded.value = {}
  } catch {
    if (seq !== requestSeq) return
    snippets.value = []
    total.value = 0
  } finally {
    if (seq === requestSeq) loading.value = false
  }
}

async function loadMore() {
  if (loading.value || snippets.value.length >= total.value) return
  const seq = ++requestSeq
  loading.value = true
  try {
    const next = page.value + 1
    const data = await pageSnippets({
      page: next,
      pageSize: PAGE_SIZE,
      language: activeLanguage.value || undefined,
      keyword: keyword.value.trim() || undefined,
    })
    if (seq !== requestSeq) return
    snippets.value = [...snippets.value, ...data.records]
    total.value = data.total
    page.value = next
  } catch {
    // 加载更多失败时保持当前列表
  } finally {
    if (seq === requestSeq) loading.value = false
  }
}

function selectLanguage(language: string) {
  if (activeLanguage.value === language) return
  activeLanguage.value = language
  void reload()
}

function onKeywordInput() {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    void reload()
  }, 350)
}

function searchNow() {
  if (searchTimer) clearTimeout(searchTimer)
  void reload()
}

onMounted(() => {
  void loadLanguages()
  void reload()
})

onBeforeUnmount(() => {
  if (searchTimer) clearTimeout(searchTimer)
  if (copyTimer) clearTimeout(copyTimer)
})
</script>

<style scoped>
.page-hero {
  position: relative;
  isolation: isolate;
  padding-top: 72px;
  padding-bottom: 40px;
}
.hero-row {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 32px;
}
.hero-row h1 {
  margin: 0;
}
.hero-side {
  max-width: 300px;
  padding-bottom: 14px;
}
.hero-side p {
  margin: 0 0 16px;
  font-size: 14px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.55);
}
.count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.2em;
  color: rgb(var(--acid-rgb));
}
.snippets-body {
  padding-bottom: 96px;
}
.filters {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
  padding-bottom: 28px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.chip {
  padding: 8px 16px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.55);
  transition: border-color 0.2s, color 0.2s, background 0.2s;
}
.chip:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  color: rgb(var(--acid-rgb));
}
.chip.active {
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  background: rgb(var(--acid-rgb));
}
.search {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: 1;
  min-width: 240px;
  max-width: 360px;
  padding: 0 14px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  background: rgb(var(--paper-rgb) / 0.02);
  color: rgb(var(--paper-rgb) / 0.4);
  transition: border-color 0.2s;
}
.search:focus-within {
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.search input {
  flex: 1;
  height: 44px;
  border: none;
  background: transparent;
  outline: none;
  color: rgb(var(--paper-rgb));
  font-size: 13px;
}
.search input::placeholder {
  color: rgb(var(--paper-rgb) / 0.3);
}
.state-text {
  padding: 72px 0;
  color: rgb(var(--paper-rgb) / 0.3);
  font-size: 13px;
  text-align: center;
}
.snippet-list {
  display: flex;
  flex-direction: column;
}
.snippet-card {
  padding: 34px 0;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.snippet-head {
  margin-bottom: 16px;
}
.snippet-title-row {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
}
.snippet-title {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 22px;
  font-weight: 600;
  line-height: 1.3;
  color: rgb(var(--paper-rgb) / 0.92);
}
.lang-badge {
  padding: 4px 10px;
  border: 1px solid rgb(var(--acid-rgb) / 0.4);
  color: rgb(var(--acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
}
.snippet-desc {
  margin: 12px 0 0;
  font-size: 14px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.55);
}
.snippet-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}
.tag {
  padding: 3px 9px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  color: rgb(var(--paper-rgb) / 0.45);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
}
.code-shell {
  margin-top: 16px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: #0d1117;
  overflow: hidden;
}
.code-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 14px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  background: rgba(255, 255, 255, 0.02);
}
.code-lang {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: #9fb0c1;
}
.copy-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border: 1px solid rgba(255, 255, 255, 0.14);
  color: #c9d1d9;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  transition: border-color 0.2s, color 0.2s, background 0.2s;
}
.copy-btn:hover {
  border-color: rgba(200, 255, 46, 0.5);
  color: #c8ff2e;
}
.copy-btn.copied {
  border-color: rgba(200, 255, 46, 0.6);
  color: #c8ff2e;
  background: rgba(200, 255, 46, 0.08);
}
.code-wrap {
  position: relative;
}
.code-wrap.collapsed {
  max-height: 300px;
  overflow: hidden;
}
.code-wrap.collapsed::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 72px;
  background: linear-gradient(to bottom, rgba(13, 17, 23, 0), rgba(13, 17, 23, 0.95));
  pointer-events: none;
}
.code-block {
  margin: 0;
  padding: 16px;
  overflow-x: auto;
}
.code-block code {
  display: block;
  padding: 0;
  background: transparent;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 12.5px;
  line-height: 1.7;
  white-space: pre;
}
.collapse-row {
  display: flex;
  justify-content: center;
  padding-top: 14px;
}
.collapse-btn {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 8px 18px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  color: rgb(var(--paper-rgb) / 0.6);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  transition: border-color 0.2s, color 0.2s;
}
.collapse-btn:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  color: rgb(var(--acid-rgb));
}
.snippet-foot {
  margin-top: 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.load-more {
  display: flex;
  justify-content: center;
  padding: 28px 0 0;
}
.load-more button {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 12px 26px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.6);
  transition: border-color 0.2s, color 0.2s;
}
.load-more button:hover:not(:disabled) {
  border-color: rgb(var(--acid-rgb) / 0.5);
  color: rgb(var(--acid-rgb));
}
.load-more button:disabled {
  opacity: 0.4;
}
@media (max-width: 720px) {
  .hero-row {
    flex-direction: column;
    align-items: flex-start;
  }
  .hero-side {
    max-width: none;
    padding-bottom: 0;
  }
  .filters {
    flex-direction: column;
    align-items: stretch;
  }
  .search {
    max-width: none;
  }
}
</style>
