<template>
  <div>
    <ReadingProgress />
    <div v-if="loading" class="container-nf loading">
      <div class="skeleton skeleton-title" />
      <div class="skeleton skeleton-line" v-for="i in 6" :key="i" />
    </div>

    <div v-else-if="error" class="container-nf error-state">
      <p class="eyebrow mb-5">NOTE NOT FOUND</p>
      <h1 class="display-title text-5xl">笔记不存在</h1>
      <p class="mt-5 text-fog">{{ error }}</p>
      <RouterLink to="/notes" class="mt-10 inline-block border border-paper/20 px-6 py-3 font-mono text-[10px] uppercase tracking-[0.2em] hover:border-acid hover:text-acid">
        返回 Notes
      </RouterLink>
    </div>

    <article v-else-if="note" class="note-article">
      <header class="container-nf note-hero">
        <div class="breadcrumb">
          <RouterLink to="/notes">Notes</RouterLink>
          <span>/</span>
          <span>{{ note.categoryName || '笔记' }}</span>
        </div>
        <h1>{{ note.title }}</h1>
        <p v-if="note.summary" class="summary">{{ note.summary }}</p>
        <div class="meta">
          <span>{{ formatDate(note.publishTime || note.createTime) }}</span>
          <span class="divider" />
          <span>{{ note.viewCount }} 阅读</span>
          <span v-if="note.categoryName" class="divider" />
          <span v-if="note.categoryName">{{ note.categoryName }}</span>
          <template v-if="offlineMode">
            <span class="divider" />
            <RouterLink to="/offline" class="offline-badge">离线阅读</RouterLink>
          </template>
          <OfflineSaveButton
            v-if="note"
            type="NOTE"
            :id="note.id"
            :slug="note.slug"
            :title="note.title"
            :summary="note.summary"
            :content="note.content"
            :publish-time="note.publishTime"
            :payload="note"
          />
        </div>
        <div v-if="note.tags?.length" class="tags">
          <span v-for="tag in note.tags" :key="tag.id"># {{ tag.name }}</span>
        </div>
      </header>

      <div class="container-nf note-layout">
        <div class="note-main">
          <div ref="contentEl" class="note-content prose-noframe" v-html="html" @click="onContentClick" />
          <section v-if="backlinks.length" class="note-backlinks">
            <p class="backlinks-title">BACKLINKS · 被引用</p>
            <RouterLink
              v-for="(item, index) in backlinks"
              :key="`${item.sourceId}-${index}`"
              :to="`/notes/${item.sourceSlug}`"
              class="backlink-card"
            >
              <div class="backlink-head">
                <span class="backlink-title">{{ item.sourceTitle }}</span>
                <span v-if="item.heading" class="backlink-heading"># {{ item.heading }}</span>
              </div>
              <p v-if="item.context" class="backlink-context">{{ item.context }}</p>
            </RouterLink>
          </section>
        </div>
        <aside v-if="toc.length" class="note-toc">
          <p class="toc-title">ON THIS PAGE</p>
          <a v-for="item in toc" :key="item.id" :href="`#${item.id}`" :class="{ sub: item.level === 3 }">{{ item.text }}</a>
          <RouterLink to="/notes" class="back-link"><ArrowLeft :size="13" /> 所有笔记</RouterLink>
        </aside>
      </div>
    </article>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ArrowLeft } from 'lucide-vue-next'
import ReadingProgress from '@/components/ReadingProgress.vue'
import OfflineSaveButton from '@/components/OfflineSaveButton.vue'
import {
  getNoteBySlug,
  getNoteLinks,
  type NoteLinkVO,
  type NoteLinksVO,
  type NoteVO,
} from '@/api/content'
import { useMarkdown } from '@/composables/useMarkdown'
import { useLabEmbeds } from '@/composables/useLabEmbeds'
import { useSeo } from '@/composables/useSeo'
import { formatDate } from '@/lib/utils'
import { getOfflineItem } from '@/utils/offline'

const route = useRoute()
const router = useRouter()
const note = ref<NoteVO | null>(null)
const links = ref<NoteLinksVO | null>(null)
const loading = ref(true)
const error = ref('')
const offlineMode = ref(false)

const contentRef = computed(() => note.value?.content)
const wikiLinks = computed<NoteLinkVO[] | undefined>(() => links.value?.outgoing ?? note.value?.wikiLinks)
const backlinks = computed(() => links.value?.backlinks ?? [])
const { html, toc } = useMarkdown(contentRef, { wikiLinks })
const contentEl = ref<HTMLElement | null>(null)
useLabEmbeds(contentEl, html)

useSeo(() => {
  const data = note.value
  return {
    title: data ? (data.seoTitle || data.title) : '笔记',
    description: data?.seoDescription || data?.summary,
    keywords: data?.seoKeywords || data?.tags?.map((tag) => tag.name).join(',') || '',
    type: 'article',
    canonical: data ? `/notes/${data.slug}` : undefined,
    publishedTime: data?.publishTime,
    modifiedTime: data?.updateTime,
    author: 'NOFRAME',
    jsonLd: data
      ? {
          '@context': 'https://schema.org',
          '@type': 'TechArticle',
          headline: data.title,
          description: data.summary,
          datePublished: data.publishTime,
          dateModified: data.updateTime,
          author: { '@type': 'Person', name: 'NOFRAME' },
        }
      : undefined,
  }
})

async function loadNote(slug: string) {
  loading.value = true
  error.value = ''
  links.value = null
  offlineMode.value = false
  let loaded = false
  try {
    note.value = await getNoteBySlug(slug)
    links.value = await getNoteLinks(slug).catch(() => null)
    loaded = true
  } catch (e) {
    const cached = await getOfflineItem('NOTE', slug).catch(() => null)
    if (cached) {
      note.value = cached.payload as NoteVO
      offlineMode.value = true
      loaded = true
    } else {
      error.value = (e as Error).message
    }
  } finally {
    loading.value = false
  }
  if (loaded && route.hash) {
    await nextTick()
    const el = document.getElementById(decodeURIComponent(route.hash.slice(1)))
    if (el) {
      el.scrollIntoView({ behavior: 'smooth' })
    }
  }
}

function onContentClick(event: MouseEvent) {
  const anchor = (event.target as HTMLElement | null)?.closest('a.wiki-link') as HTMLAnchorElement | null
  if (!anchor) {
    return
  }
  const href = anchor.getAttribute('href')
  if (!href || !href.startsWith('/notes/')) {
    return
  }
  event.preventDefault()
  const hashIndex = href.indexOf('#')
  const path = hashIndex >= 0 ? href.slice(0, hashIndex) : href
  const hash = hashIndex >= 0 ? href.slice(hashIndex) : ''
  router.push({ path, hash })
}

onMounted(() => loadNote(String(route.params.slug)))
watch(() => route.params.slug, (slug) => {
  if (slug && String(slug) !== note.value?.slug) {
    loadNote(String(slug))
  }
})
</script>

<style scoped>
.loading {
  padding-top: 80px;
}
.skeleton {
  background: linear-gradient(90deg, rgb(var(--paper-rgb) / 0.04), rgb(var(--paper-rgb) / 0.08), rgb(var(--paper-rgb) / 0.04));
  background-size: 200% 100%;
  animation: shimmer 1.6s infinite;
}
.skeleton-title {
  height: 100px;
  width: 60%;
  margin-bottom: 24px;
}
.skeleton-line {
  height: 15px;
  margin-bottom: 14px;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
.error-state {
  padding: 120px 20px;
  min-height: 60vh;
}
.note-hero {
  padding-top: 64px;
  padding-bottom: 40px;
  max-width: 1000px;
}
.breadcrumb {
  display: flex;
  gap: 10px;
  margin-bottom: 32px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.3);
}
.breadcrumb a {
  color: rgb(var(--paper-rgb) / 0.5);
}
.breadcrumb a:hover {
  color: rgb(var(--acid-rgb));
}
.note-hero h1 {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(36px, 5vw, 68px);
  font-weight: 600;
  line-height: 1.08;
  letter-spacing: -0.04em;
}
.summary {
  margin: 22px 0 0;
  max-width: 680px;
  font-size: 16px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.45);
}
.meta {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  margin-top: 30px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.divider {
  width: 1px;
  height: 11px;
  background: rgb(var(--paper-rgb) / 0.15);
}
.offline-badge {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  color: rgb(var(--acid-rgb));
}
.tags {
  display: flex;
  gap: 16px;
  margin-top: 22px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--acid-rgb) / 0.55);
}
.note-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 220px;
  gap: 72px;
  align-items: start;
  padding-top: 32px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.note-content {
  max-width: 760px;
  padding-bottom: 48px;
}
.note-content :deep(.wiki-link) {
  color: rgb(var(--acid-rgb));
  text-decoration: none;
  border-bottom: 1px dashed rgb(var(--acid-rgb) / 0.45);
  transition: border-color 0.2s, background 0.2s;
}
.note-content :deep(.wiki-link:hover) {
  border-bottom-style: solid;
  background: rgb(var(--acid-rgb) / 0.08);
}
.note-content :deep(.wiki-link.is-unresolved) {
  color: rgb(var(--paper-rgb) / 0.45);
  border-bottom-color: rgb(var(--paper-rgb) / 0.25);
  cursor: help;
}
.note-content :deep(.wiki-link.is-unresolved:hover) {
  background: transparent;
}
.note-backlinks {
  max-width: 760px;
  padding: 32px 0 80px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.backlinks-title {
  margin: 0 0 18px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.24em;
  color: rgb(var(--acid-rgb));
}
.backlink-card {
  display: block;
  padding: 16px 0;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.backlink-head {
  display: flex;
  align-items: baseline;
  gap: 12px;
  flex-wrap: wrap;
}
.backlink-title {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 15px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.85);
  transition: color 0.2s;
}
.backlink-card:hover .backlink-title {
  color: rgb(var(--acid-rgb));
}
.backlink-heading {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.backlink-context {
  margin: 8px 0 0;
  font-size: 12px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.42);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.note-toc {
  position: sticky;
  top: 108px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.toc-title {
  margin: 0 0 16px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.24em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.note-toc a {
  padding: 6px 0;
  font-size: 12px;
  line-height: 1.5;
  color: rgb(var(--paper-rgb) / 0.4);
  transition: color 0.2s;
}
.note-toc a.sub {
  padding-left: 14px;
  font-size: 11px;
}
.note-toc a:hover {
  color: rgb(var(--acid-rgb));
}
.back-link {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  margin-top: 26px;
  padding-top: 20px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.back-link:hover {
  color: rgb(var(--acid-rgb));
}
@media (max-width: 960px) {
  .note-layout {
    grid-template-columns: 1fr;
  }
  .note-toc {
    display: none;
  }
}
</style>
