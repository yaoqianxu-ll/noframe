<template>
  <div>
    <ReadingProgress />

    <div v-if="loading" class="detail-loading container-nf">
      <div class="skeleton skeleton-title" />
      <div class="skeleton skeleton-meta" />
      <div class="skeleton skeleton-cover" />
      <div class="skeleton skeleton-line" v-for="i in 6" :key="i" />
    </div>

    <div v-else-if="error" class="detail-error container-nf">
      <p class="eyebrow mb-5">NOT FOUND / 404</p>
      <h1 class="display-title text-5xl">文章不存在</h1>
      <p class="mt-5 text-fog">{{ error }}</p>
      <RouterLink to="/journal" class="mt-10 inline-block border border-paper/20 px-6 py-3 font-mono text-[10px] uppercase tracking-[0.2em] hover:border-acid hover:text-acid">
        返回 Journal
      </RouterLink>
    </div>

    <article v-else-if="article">
      <header class="article-hero container-nf">
        <div class="breadcrumb">
          <RouterLink to="/journal">Journal</RouterLink>
          <span>/</span>
          <span v-if="article.categoryName">{{ article.categoryName }}</span>
        </div>

        <h1 class="article-title">{{ article.title }}</h1>
        <p v-if="article.subtitle" class="article-subtitle">{{ article.subtitle }}</p>

        <div class="article-meta">
          <button
            class="author"
            type="button"
            :disabled="!article.authorId"
            title="查看作者信息"
            @click="openAuthorProfile"
          >
            <span class="author-avatar">
              <img v-if="article.authorAvatar" :src="article.authorAvatar" alt="" />
              <template v-else>{{ (article.authorNickname || 'N').slice(0, 1) }}</template>
            </span>
            <span>{{ article.authorNickname || 'NOFRAME' }}</span>
          </button>
          <span class="divider" />
          <time>{{ formatDate(article.publishTime || article.createTime) }}</time>
          <span class="divider" />
          <span>{{ formatNumber(article.viewCount) }} 阅读</span>
          <span class="divider" />
          <span>{{ readingTime }} 分钟</span>
          <template v-if="offlineMode">
            <span class="divider" />
            <RouterLink to="/offline" class="offline-badge">离线阅读</RouterLink>
          </template>
          <template v-if="article.avgReadSeconds && article.avgReadSeconds >= 1">
            <span class="divider" />
            <span>平均阅读 {{ formatDuration(article.avgReadSeconds) }}</span>
          </template>
          <template v-if="article.location">
            <span class="divider" />
            <span class="meta-location">
              <MapPin :size="12" /> 发布地址 {{ article.location }}
            </span>
          </template>
          <button
            v-if="editorCollaborators.length"
            class="collab-badge"
            type="button"
            title="查看全部共创者"
            @click="collaboratorsOpen = true"
          >
            <span class="avatar-stack">
              <span
                v-for="person in editorCollaborators.slice(0, 3)"
                :key="person.userId"
                class="stack-avatar"
              >
                <img v-if="person.avatar" :src="person.avatar" alt="" />
                <template v-else>{{ (person.nickname || person.username || 'U').slice(0, 1) }}</template>
              </span>
            </span>
            <Users :size="13" />
            共创 · {{ editorCollaborators.length }} 人
          </button>
        </div>

        <div v-if="article.tags?.length" class="article-tags">
          <span v-for="tag in article.tags" :key="tag.id"># {{ tag.name }}</span>
        </div>
      </header>

      <div v-if="article.cover" class="article-cover container-nf">
        <img ref="coverEl" :src="article.cover" :alt="article.title" />
      </div>

      <section v-if="article.seriesId && article.seriesTitle" class="series-block container-nf">
        <div class="series-block-head">
          <span class="eyebrow">SERIES</span>
          <RouterLink :to="`/series/${article.seriesSlug}`" class="series-name">
            本文属于专栏《{{ article.seriesTitle }}》
            <ArrowUpRight :size="14" />
          </RouterLink>
          <p v-if="seriesDetail?.series.description" class="series-block-desc">
            {{ seriesDetail.series.description }}
          </p>
        </div>
        <ol v-if="seriesDetail?.articles?.length" class="series-nav">
          <li v-for="(item, index) in seriesDetail.articles" :key="item.id">
            <RouterLink
              v-if="item.id !== article.id"
              :to="`/journal/${item.slug}`"
              class="series-nav-link"
            >
              <span class="series-nav-index">{{ String(index + 1).padStart(2, '0') }}</span>
              <span class="series-nav-title">{{ item.title }}</span>
            </RouterLink>
            <span v-else class="series-nav-link current">
              <span class="series-nav-index">{{ String(index + 1).padStart(2, '0') }}</span>
              <span class="series-nav-title">{{ item.title }}</span>
              <span class="series-current">阅读中</span>
            </span>
          </li>
        </ol>
      </section>

      <div class="article-layout container-nf">
        <div ref="contentEl" class="article-content prose-noframe" v-html="html" @click="handleContentClick" />

        <aside v-if="toc.length" class="article-toc">
          <p class="toc-title">CONTENTS</p>
          <nav>
            <a
              v-for="item in toc"
              :key="item.id"
              :href="`#${item.id}`"
              :class="{ sub: item.level === 3 }"
            >
              {{ item.text }}
            </a>
          </nav>
          <div class="toc-footer">
            <span>{{ article.viewCount }} VIEWS</span>
            <span>{{ formatDate(article.updateTime) }}</span>
          </div>
        </aside>
      </div>

      <ArticleAskAi
        :container="contentEl"
        :article-title="article.title"
        @annotate="handleAnnotateRequest"
      />

      <footer class="article-footer container-nf">
        <div class="interaction-bar">
          <button class="interaction-btn" :class="{ active: interaction?.liked }" :disabled="likeLoading" @click="toggleLike">
            <Loader2 v-if="likeLoading" :size="18" class="spin" />
            <Heart v-else :size="18" :fill="interaction?.liked ? 'currentColor' : 'none'" />
            <span>点赞</span>
            <strong>{{ formatNumber(interaction?.likeCount ?? article.likeCount) }}</strong>
          </button>
          <button class="interaction-btn" :class="{ active: interaction?.favorited }" :disabled="favoriteLoading" @click="toggleFavorite">
            <Loader2 v-if="favoriteLoading" :size="18" class="spin" />
            <Bookmark v-else :size="18" :fill="interaction?.favorited ? 'currentColor' : 'none'" />
            <span>收藏</span>
            <strong>{{ formatNumber(interaction?.favoriteCount ?? article.favoriteCount) }}</strong>
          </button>
          <a href="#comments" class="interaction-btn">
            <MessageCircle :size="18" />
            <span>评论</span>
            <strong>{{ formatNumber(interaction?.commentCount ?? article.commentCount) }}</strong>
          </a>
          <ArticleListen :article-id="article.id" :content-el="contentEl" :content-key="html" />
        </div>
        <div class="article-actions">
          <OfflineSaveButton
            v-if="article"
            type="ARTICLE"
            :id="article.id"
            :slug="article.slug"
            :title="article.title"
            :summary="article.summary"
            :content="article.content"
            :publish-time="article.publishTime"
            :payload="article"
          />
          <button class="action-btn" @click="openShare">
            <Share2 :size="15" />
            分享到聊天
          </button>
          <button class="action-btn" :disabled="copying" @click="copyLink">
            <Loader2 v-if="copying" :size="15" class="spin" />
            <Link2 v-else :size="15" />
            {{ copying ? '复制中…' : copied ? '已复制链接' : '复制链接' }}
          </button>
          <RouterLink to="/journal" class="action-btn">
            <ArrowLeft :size="15" />
            返回列表
          </RouterLink>
        </div>
      </footer>
      <p v-if="interactionFeedback" class="interaction-feedback container-nf">{{ interactionFeedback }}</p>

      <ArticleAnnotations
        ref="annotationsRef"
        :article-id="article.id"
        :content-el="contentEl"
        :content-key="html"
      />

      <ArticleWebmentions :article-id="article.id" />

      <CommentSection :article-id="article.id" :initial-count="article.commentCount" class="container-nf" />

      <nav v-if="adjacent && (adjacent.prev || adjacent.next)" class="adjacent container-nf">
        <RouterLink
          v-if="adjacent.prev"
          :to="`/journal/${adjacent.prev.slug}`"
          class="adjacent-card prev"
        >
          <span class="adjacent-label">← 上一篇</span>
          <strong>{{ adjacent.prev.title }}</strong>
        </RouterLink>
        <span v-else class="adjacent-placeholder" />
        <RouterLink
          v-if="adjacent.next"
          :to="`/journal/${adjacent.next.slug}`"
          class="adjacent-card next"
        >
          <span class="adjacent-label">下一篇 →</span>
          <strong>{{ adjacent.next.title }}</strong>
        </RouterLink>
        <span v-else class="adjacent-placeholder" />
      </nav>

      <ShareArticleDialog
        :open="shareOpen"
        :article="article"
        @close="shareOpen = false"
      />
      <ArticleCollaboratorsDialog
        :open="collaboratorsOpen"
        :collaborators="collaborators"
        @close="collaboratorsOpen = false"
      />
      <UserProfileDialog
        :open="profileOpen"
        :user-id="profileUserId"
        @close="profileOpen = false"
      />
      <LoginRequiredDialog
        :open="loginPromptOpen"
        title="登录后继续"
        description="登录后即可查看作者主页、点赞收藏、划线批注并参与讨论。"
        :redirect="route.fullPath"
        @close="loginPromptOpen = false"
      />

      <section v-if="related.length" class="related container-nf">
        <div class="related-head">
          <span class="eyebrow">KEEP READING</span>
          <h2 class="display-title text-3xl md:text-5xl">继续阅读</h2>
        </div>
        <div class="related-grid">
          <RouterLink v-for="item in related" :key="item.id" :to="`/journal/${item.slug}`" class="related-card group">
            <span class="related-meta">{{ item.categoryName || 'JOURNAL' }} · {{ formatDate(item.publishTime || item.createTime) }}</span>
            <span v-if="item.location" class="related-location">
              <MapPin :size="10" /> 发布地址 {{ item.location }}
            </span>
            <h3>{{ item.title }}</h3>
            <span class="related-link">阅读 <ArrowUpRight :size="14" /></span>
          </RouterLink>
        </div>
      </section>
    </article>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ArrowLeft, ArrowUpRight, Bookmark, Heart, Link2, Loader2, MapPin, MessageCircle, Share2, Users } from 'lucide-vue-next'
import ReadingProgress from '@/components/ReadingProgress.vue'
import ArticleAskAi from '@/components/ArticleAskAi.vue'
import ArticleAnnotations from '@/components/ArticleAnnotations.vue'
import ArticleListen from '@/components/ArticleListen.vue'
import ArticleWebmentions from '@/components/ArticleWebmentions.vue'
import CommentSection from '@/components/CommentSection.vue'
import OfflineSaveButton from '@/components/OfflineSaveButton.vue'
import ShareArticleDialog from '@/components/chat/ShareArticleDialog.vue'
import ArticleCollaboratorsDialog from '@/components/journal/ArticleCollaboratorsDialog.vue'
import UserProfileDialog from '@/components/user/UserProfileDialog.vue'
import LoginRequiredDialog from '@/components/LoginRequiredDialog.vue'
import {
  getAdjacentArticles,
  getArticleBySlug,
  getArticleCollaborators,
  getRelatedArticles,
  type AdjacentArticlesVO,
  type ArticleCollaboratorVO,
  type ArticleVO,
} from '@/api/content'
import { getSeriesDetail, type SeriesDetailVO } from '@/api/series'
import type { AnnotationSelection } from '@/api/annotation'
import {
  favoriteArticle,
  getInteraction,
  likeArticle,
  unfavoriteArticle,
  unlikeArticle,
  type InteractionVO,
} from '@/api/interaction'
import { useAuthStore } from '@/stores/auth'
import { useMarkdown } from '@/composables/useMarkdown'
import { useLabEmbeds } from '@/composables/useLabEmbeds'
import { clearCodeRuns, disposeCodeRuns, handleRunButton } from '@/lib/codeRunner'
import { useSeo } from '@/composables/useSeo'
import { formatDate, formatDuration, formatNumber } from '@/lib/utils'
import { renderMermaidBlocks } from '@/utils/mermaid'
import { getOfflineItem } from '@/utils/offline'
import { applyResponsiveImage, enhanceResponsiveImages } from '@/lib/imageOptimization'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const article = ref<ArticleVO | null>(null)
const related = ref<ArticleVO[]>([])
const adjacent = ref<AdjacentArticlesVO | null>(null)
const seriesDetail = ref<SeriesDetailVO | null>(null)
const loading = ref(true)
const error = ref('')
const offlineMode = ref(false)
const copied = ref(false)
const shareOpen = ref(false)
const interaction = ref<InteractionVO | null>(null)
const interactionFeedback = ref('')
const likeLoading = ref(false)
const favoriteLoading = ref(false)
const copying = ref(false)
const collaborators = ref<ArticleCollaboratorVO[]>([])
const collaboratorsOpen = ref(false)
const profileOpen = ref(false)
const profileUserId = ref<number | null>(null)
const loginPromptOpen = ref(false)

const editorCollaborators = computed(() => collaborators.value.filter((person) => person.role !== 'OWNER'))

const contentRef = computed(() => article.value?.content)
const contentEl = ref<HTMLElement | null>(null)
const coverEl = ref<HTMLImageElement | null>(null)
const annotationsRef = ref<InstanceType<typeof ArticleAnnotations> | null>(null)
const { html, toc } = useMarkdown(contentRef, { runnableCode: true })
useLabEmbeds(contentEl, html)

watch(html, async () => {
  // 正文重新渲染后，旧的运行面板已被 v-html 清除，这里同步清理计时器与注册表
  clearCodeRuns()
  await nextTick()
  await renderMermaidBlocks(contentEl.value)
  // 为正文图片补上懒加载与 OSS 响应式 srcset
  void enhanceResponsiveImages(contentEl.value)
}, { flush: 'post' })

// 文章渲染完成（loading 结束、正文与封面 DOM 已挂载）后再统一优化图片：
// 正文补懒加载 / OSS 响应式 srcset，封面单图补响应式属性（封面通常是首屏 LCP，不加 lazy）。
// 用 loading 作为就绪信号，避免在骨架屏阶段拿到空的 coverEl / contentEl。
watch(() => (loading.value ? null : article.value), async (current) => {
  if (!current) return
  await nextTick()
  void enhanceResponsiveImages(contentEl.value)
  await applyResponsiveImage(coverEl.value)
}, { flush: 'post' })

async function handleContentClick(event: MouseEvent) {
  const target = event.target as HTMLElement | null
  const runButton = target?.closest<HTMLButtonElement>('.code-run')
  if (runButton) {
    handleRunButton(runButton)
    return
  }
  const button = target?.closest<HTMLButtonElement>('.code-copy')
  if (!button) return
  const code = button.closest('.code-block')?.querySelector('pre code')?.textContent ?? ''
  try {
    await navigator.clipboard.writeText(code)
    button.textContent = '已复制'
    button.classList.add('copied')
    window.setTimeout(() => {
      if (button.isConnected) {
        button.textContent = '复制'
        button.classList.remove('copied')
      }
    }, 1600)
  } catch {
    button.textContent = '复制失败'
  }
}

function openShare() {
  if (!auth.isLoggedIn) {
    void router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  shareOpen.value = true
}

const readingTime = computed(() => {
  const length = article.value?.content?.length ?? 0
  return Math.max(1, Math.ceil(length / 420))
})

useSeo(() => {
  const data = article.value
  return {
    title: data ? (data.seoTitle || data.title) : '文章',
    description: data?.seoDescription || data?.summary,
    keywords: data?.seoKeywords || data?.tags?.map((tag) => tag.name).join(',') || '',
    image: data?.cover,
    type: 'article',
    canonical: data ? `/journal/${data.slug}` : undefined,
    publishedTime: data?.publishTime,
    modifiedTime: data?.updateTime,
    author: data?.authorNickname,
    jsonLd: data
      ? {
          '@context': 'https://schema.org',
          '@type': 'BlogPosting',
          headline: data.title,
          description: data.summary,
          image: data.cover,
          datePublished: data.publishTime,
          dateModified: data.updateTime,
          author: { '@type': 'Person', name: data.authorNickname || 'NOFRAME' },
          publisher: { '@type': 'Organization', name: 'NOFRAME' },
          mainEntityOfPage: { '@type': 'WebPage', '@id': `${window.location.origin}/journal/${data.slug}` },
        }
      : undefined,
  }
})

let readingSessionId = ''
let readingStart = 0
let maxReadingProgress = 0
let readingSent = false

function currentReadingProgress(): number {
  const height = document.documentElement.scrollHeight - window.innerHeight
  if (height <= 0) return 100
  return Math.min(100, Math.max(0, (window.scrollY / height) * 100))
}

function onReadingScroll() {
  maxReadingProgress = Math.max(maxReadingProgress, currentReadingProgress())
}

function onReadingVisibilityChange() {
  if (document.visibilityState === 'hidden') {
    sendReadingReport()
  }
}

function onReadingPageHide() {
  sendReadingReport()
}

function startReadingTracking(articleId: number) {
  cleanupReadingTracking()
  readingSessionId = typeof crypto !== 'undefined' && 'randomUUID' in crypto
    ? crypto.randomUUID().replace(/-/g, '')
    : `${Date.now()}${Math.random().toString(36).slice(2, 10)}`
  readingStart = Date.now()
  maxReadingProgress = currentReadingProgress()
  readingSent = false
  window.addEventListener('scroll', onReadingScroll, { passive: true })
  window.addEventListener('pagehide', onReadingPageHide)
  document.addEventListener('visibilitychange', onReadingVisibilityChange)
  // 供 sendReadingReport 使用
  readingArticleId = articleId
}

let readingArticleId: number | null = null

function cleanupReadingTracking() {
  window.removeEventListener('scroll', onReadingScroll)
  window.removeEventListener('pagehide', onReadingPageHide)
  document.removeEventListener('visibilitychange', onReadingVisibilityChange)
}

function sendReadingReport() {
  if (readingSent || !readingArticleId || !readingSessionId || !readingStart) return
  const seconds = Math.max(1, Math.round((Date.now() - readingStart) / 1000))
  readingSent = true
  const token = localStorage.getItem('noframe_token')
  const body = JSON.stringify({
    sessionId: readingSessionId,
    durationSeconds: Math.min(seconds, 86400),
    progress: Math.round(maxReadingProgress),
  })
  void fetch(`/api/v1/articles/${readingArticleId}/reading`, {
    method: 'POST',
    keepalive: true,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body,
  }).catch(() => undefined)
}

async function load() {
  loading.value = true
  error.value = ''
  offlineMode.value = false
  adjacent.value = null
  seriesDetail.value = null
  const slug = String(route.params.slug)
  try {
    const data = await getArticleBySlug(slug)
    article.value = data
    interaction.value = await getInteraction(data.id).catch(() => null)
    if (data.collaboratorCount) {
      collaborators.value = await getArticleCollaborators(data.id).catch(() => [])
    }
    related.value = await getRelatedArticles(data.id, 4).catch(() => [])
    // 上一篇 / 下一篇导航，失败时静默隐藏
    adjacent.value = await getAdjacentArticles(data.id).catch(() => null)
    // 所属专栏信息与本专栏文章列表，失败时静默
    if (data.seriesId && data.seriesSlug) {
      seriesDetail.value = await getSeriesDetail(data.seriesSlug).catch(() => null)
    }
    startReadingTracking(data.id)
  } catch (e) {
    const cached = await getOfflineItem('ARTICLE', slug).catch(() => null)
    if (cached) {
      article.value = cached.payload as ArticleVO
      offlineMode.value = true
    } else {
      error.value = (e as Error).message
    }
  } finally {
    loading.value = false
  }
}

function requireLogin(): boolean {
  if (auth.isLoggedIn) return true
  loginPromptOpen.value = true
  return false
}

/** 划词工具条点了「划线批注」：未登录先弹登录提示，登录后回到文章页再划线 */
function handleAnnotateRequest(selection: AnnotationSelection) {
  if (!requireLogin()) return
  annotationsRef.value?.beginAnnotate(selection)
}

async function toggleLike() {
  if (!article.value || likeLoading.value || !requireLogin()) return
  interactionFeedback.value = ''
  likeLoading.value = true
  try {
    if (interaction.value?.liked) {
      await unlikeArticle(article.value.id)
    } else {
      await likeArticle(article.value.id)
    }
    interaction.value = await getInteraction(article.value.id)
  } catch (e) {
    interactionFeedback.value = (e as Error).message
  } finally {
    likeLoading.value = false
  }
}

async function toggleFavorite() {
  if (!article.value || favoriteLoading.value || !requireLogin()) return
  interactionFeedback.value = ''
  favoriteLoading.value = true
  try {
    if (interaction.value?.favorited) {
      await unfavoriteArticle(article.value.id)
    } else {
      await favoriteArticle(article.value.id)
    }
    interaction.value = await getInteraction(article.value.id)
  } catch (e) {
    interactionFeedback.value = (e as Error).message
  } finally {
    favoriteLoading.value = false
  }
}

function openAuthorProfile() {
  if (!article.value?.authorId) return
  if (!auth.isLoggedIn) {
    loginPromptOpen.value = true
    return
  }
  profileUserId.value = article.value.authorId
  profileOpen.value = true
}

async function copyLink() {
  if (copying.value) return
  copying.value = true
  try {
    await navigator.clipboard.writeText(window.location.href)
    copied.value = true
    setTimeout(() => (copied.value = false), 1800)
  } catch {
    // 忽略复制失败
  } finally {
    copying.value = false
  }
}

onMounted(load)

onBeforeUnmount(() => {
  sendReadingReport()
  cleanupReadingTracking()
  disposeCodeRuns()
})
</script>

<style scoped>
.detail-loading {
  padding-top: 80px;
}
.skeleton {
  background: linear-gradient(90deg, rgb(var(--paper-rgb) / 0.04), rgb(var(--paper-rgb) / 0.08), rgb(var(--paper-rgb) / 0.04));
  background-size: 200% 100%;
  animation: shimmer 1.6s infinite;
  border-radius: 2px;
}
.skeleton-title {
  height: 120px;
  width: 70%;
}
.skeleton-meta {
  height: 20px;
  width: 40%;
  margin-top: 24px;
}
.skeleton-cover {
  height: 380px;
  margin: 48px 0;
}
.skeleton-line {
  height: 16px;
  margin-bottom: 14px;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
.detail-error {
  padding: 120px 20px;
  min-height: 60vh;
}
.article-hero {
  padding-top: 64px;
  padding-bottom: 48px;
  max-width: 1100px;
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
  transition: color 0.2s;
}
.breadcrumb a:hover {
  color: rgb(var(--acid-rgb));
}
.article-title {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(38px, 5.8vw, 82px);
  font-weight: 600;
  line-height: 1.05;
  letter-spacing: -0.045em;
}
.article-subtitle {
  margin: 24px 0 0;
  max-width: 720px;
  font-size: clamp(16px, 1.8vw, 21px);
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.45);
}
.article-meta {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  margin-top: 40px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.offline-badge {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  color: rgb(var(--acid-rgb));
}
.meta-location {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}
.author {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0;
  color: rgb(var(--paper-rgb) / 0.65);
  background: none;
  border: 0;
  cursor: pointer;
  transition: color 0.2s;
}
.author:hover:not(:disabled) {
  color: rgb(var(--acid-rgb));
}
.author:disabled {
  cursor: default;
}
.collab-badge {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  margin-left: 4px;
  padding: 5px 10px 5px 7px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--acid-rgb) / 0.85);
  border: 1px solid rgb(var(--acid-rgb) / 0.3);
  background: rgb(var(--acid-rgb) / 0.05);
  transition: border-color 0.2s, background 0.2s;
}
.collab-badge:hover {
  border-color: rgb(var(--acid-rgb) / 0.65);
  background: rgb(var(--acid-rgb) / 0.1);
}
.avatar-stack {
  display: inline-flex;
  align-items: center;
}
.stack-avatar {
  display: grid;
  place-items: center;
  width: 20px;
  height: 20px;
  overflow: hidden;
  margin-left: -6px;
  border-radius: 999px;
  border: 1px solid rgb(var(--ink-rgb));
  background: rgb(var(--acid-rgb) / 0.15);
  color: rgb(var(--acid-rgb));
  font-size: 8px;
  font-weight: 700;
}
.stack-avatar:first-child {
  margin-left: 0;
}
.stack-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.author-avatar {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  overflow: hidden;
  border-radius: 999px;
  background: rgb(var(--acid-rgb) / 0.12);
  border: 1px solid rgb(var(--acid-rgb) / 0.3);
  color: rgb(var(--acid-rgb));
  font-size: 12px;
  font-weight: 700;
}
.author-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.divider {
  width: 1px;
  height: 12px;
  background: rgb(var(--paper-rgb) / 0.15);
}
.article-tags {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  margin-top: 28px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  color: rgb(var(--acid-rgb) / 0.6);
}
.article-cover {
  margin-bottom: 64px;
}
.article-cover img {
  width: 100%;
  max-height: 620px;
  object-fit: cover;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.article-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 240px;
  gap: 72px;
  align-items: start;
}
.article-content {
  max-width: 760px;
  font-size: 16.5px;
}
/* 代码块「运行」按钮：工具区容器 + 按钮。
   .code-block 背景在明暗两套主题下都是深色，因此这里用「深色表面安全」的 token：
   --accent-on-dark-rgb 两套主题下都是亮酸绿，--code-text-rgb 两套下都是浅色。 */
:deep(.code-block-tools) {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}
:deep(.code-run) {
  border: 1px solid rgb(var(--accent-on-dark-rgb) / 0.45);
  border-radius: 4px;
  padding: 3px 8px;
  font-size: 10px;
  line-height: 1.4;
  color: rgb(var(--accent-on-dark-rgb));
  background: rgb(var(--accent-on-dark-rgb) / 0.1);
  transition: color 0.2s, border-color 0.2s, background 0.2s;
}
:deep(.code-run:hover) {
  border-color: rgb(var(--accent-on-dark-rgb) / 0.85);
  background: rgb(var(--accent-on-dark-rgb) / 0.18);
}
:deep(.code-run.is-active) {
  color: rgb(var(--code-bg-rgb));
  background: rgb(var(--accent-on-dark-rgb));
  border-color: rgb(var(--accent-on-dark-rgb));
}
/* 运行面板（终端风格，深色底，两套主题下都清晰） */
:deep(.code-run-panel) {
  display: none;
  margin: -16px 0 28px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  border-radius: 12px;
  overflow: hidden;
  background: rgb(var(--code-bg-rgb));
  color: rgb(var(--code-text-rgb));
}
:deep(.code-run-panel.is-open) {
  display: block;
}
:deep(.code-run-head) {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  border-bottom: 1px solid rgb(var(--code-text-rgb) / 0.12);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: rgb(var(--code-text-rgb) / 0.55);
}
:deep(.code-run-label) {
  color: rgb(var(--accent-on-dark-rgb));
}
:deep(.code-run-status) {
  color: rgb(var(--code-text-rgb) / 0.55);
}
:deep(.code-run-status[data-state='running']) {
  color: rgb(var(--accent-on-dark-rgb));
}
:deep(.code-run-status[data-state='timeout']) {
  color: #ff6f52;
}
:deep(.code-run-tools) {
  margin-left: auto;
  display: inline-flex;
  gap: 8px;
}
:deep(.code-run-rerun),
:deep(.code-run-close) {
  border: 1px solid rgb(var(--code-text-rgb) / 0.25);
  border-radius: 4px;
  padding: 2px 8px;
  font-size: 10px;
  color: rgb(var(--code-text-rgb) / 0.7);
  transition: color 0.2s, border-color 0.2s;
}
:deep(.code-run-rerun:hover),
:deep(.code-run-close:hover) {
  color: rgb(var(--accent-on-dark-rgb));
  border-color: rgb(var(--accent-on-dark-rgb) / 0.6);
}
:deep(.code-run-frame) {
  display: block;
  width: 100%;
  border: 0;
  background: #fff;
}
:deep(.code-run-frame.is-js) {
  display: none;
}
:deep(.code-run-frame.is-html) {
  height: 320px;
  border-bottom: 1px solid rgb(var(--code-text-rgb) / 0.12);
}
:deep(.code-run-output) {
  max-height: 320px;
  overflow: auto;
  padding: 12px 14px;
  font-family: 'JetBrains Mono', 'SFMono-Regular', Menlo, Consolas, monospace;
  font-size: 12.5px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}
:deep(.code-run-output:empty) {
  display: none;
}
:deep(.code-run-line) {
  color: rgb(var(--code-text-rgb));
}
:deep(.code-run-line[data-level='warn']) {
  color: #ffbe28;
}
:deep(.code-run-line[data-level='error']) {
  color: #ff6f52;
}
:deep(.code-run-line[data-level='muted']) {
  color: rgb(var(--code-text-rgb) / 0.4);
}
.article-toc {
  position: sticky;
  top: 108px;
  padding-top: 8px;
}
.toc-title {
  margin: 0 0 18px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.26em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.article-toc nav {
  display: flex;
  flex-direction: column;
  gap: 2px;
  border-left: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.article-toc a {
  padding: 7px 0 7px 16px;
  font-size: 12px;
  line-height: 1.5;
  color: rgb(var(--paper-rgb) / 0.4);
  border-left: 1px solid transparent;
  margin-left: -1px;
  transition: color 0.2s, border-color 0.2s;
}
.article-toc a.sub {
  padding-left: 30px;
  font-size: 11px;
}
.article-toc a:hover {
  color: rgb(var(--acid-rgb));
  border-left-color: rgb(var(--acid-rgb));
}
.toc-footer {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-top: 28px;
  padding-top: 18px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.18em;
  color: rgb(var(--paper-rgb) / 0.25);
}
.article-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
  margin-top: 80px;
  padding-top: 32px;
  padding-bottom: 32px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.interaction-bar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}
.interaction-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  color: rgb(var(--paper-rgb) / 0.55);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.1em;
  transition: color 0.2s, border-color 0.2s, background 0.2s;
}
.interaction-btn strong {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 13px;
  font-weight: 600;
}
.interaction-btn:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.interaction-btn.active {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.55);
  background: rgb(var(--acid-rgb) / 0.07);
}
.interaction-feedback {
  margin-top: 14px;
  font-size: 12px;
  color: rgb(var(--ember-rgb));
}
.article-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}
.action-btn {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 10px 16px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.55);
  transition: all 0.2s;
}
.action-btn:hover {
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--acid-rgb));
}
.interaction-btn:disabled,
.action-btn:disabled {
  opacity: 0.6;
  cursor: wait;
}
.spin {
  animation: spin 0.8s linear infinite;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
.series-block {
  margin-bottom: 56px;
  padding: 28px 32px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.015);
}
.series-block-head {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.series-name {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  width: fit-content;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 19px;
  font-weight: 600;
  letter-spacing: -0.01em;
  color: rgb(var(--paper-rgb) / 0.85);
  transition: color 0.2s;
}
.series-name:hover {
  color: rgb(var(--acid-rgb));
}
.series-block-desc {
  margin: 0;
  max-width: 720px;
  font-size: 13px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.4);
}
.series-nav {
  margin: 22px 0 0;
  padding: 18px 0 0;
  list-style: none;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.series-nav-link {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 8px 10px;
  font-size: 13px;
  color: rgb(var(--paper-rgb) / 0.5);
  transition: color 0.2s, background 0.2s;
}
a.series-nav-link:hover {
  color: rgb(var(--acid-rgb));
  background: rgb(var(--acid-rgb) / 0.05);
}
.series-nav-link.current {
  color: rgb(var(--paper-rgb) / 0.85);
  background: rgb(var(--acid-rgb) / 0.06);
  border-left: 2px solid rgb(var(--acid-rgb));
}
.series-nav-index {
  flex: none;
  width: 26px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.series-nav-title {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.series-current {
  flex: none;
  margin-left: auto;
  padding: 2px 8px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.14em;
  color: rgb(var(--acid-rgb));
  border: 1px solid rgb(var(--acid-rgb) / 0.35);
}
.adjacent {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
  margin-top: 56px;
}
.adjacent-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 22px 24px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  transition: border-color 0.25s, background 0.25s;
}
.adjacent-card:hover {
  border-color: rgb(var(--acid-rgb) / 0.42);
  background: rgb(var(--paper-rgb) / 0.02);
}
.adjacent-card.next {
  text-align: right;
  align-items: flex-end;
}
.adjacent-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.35);
}
.adjacent-card strong {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 17px;
  font-weight: 600;
  line-height: 1.35;
  letter-spacing: -0.01em;
  color: rgb(var(--paper-rgb) / 0.85);
  transition: color 0.2s;
}
.adjacent-card:hover strong {
  color: rgb(var(--acid-rgb));
}
.adjacent-placeholder {
  display: block;
}
@media (max-width: 640px) {
  .adjacent {
    grid-template-columns: 1fr;
  }
  .adjacent-card.next {
    text-align: left;
    align-items: flex-start;
  }
}
.related {
  margin-top: 80px;
}
.related-head {
  display: flex;
  align-items: flex-end;
  gap: 24px;
  margin-bottom: 32px;
}
.related-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}
.related-card {
  display: flex;
  flex-direction: column;
  padding: 26px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  transition: border-color 0.25s, background 0.25s;
}
.related-card:hover {
  border-color: rgb(var(--acid-rgb) / 0.4);
  background: rgb(var(--paper-rgb) / 0.02);
}
.related-meta {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.3);
}
.related-location {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-top: 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.related-card h3 {
  margin: 14px 0 22px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 22px;
  font-weight: 600;
  line-height: 1.25;
  letter-spacing: -0.02em;
  transition: color 0.2s;
}
.related-card:hover h3 {
  color: rgb(var(--acid-rgb));
}
.related-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  margin-top: auto;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.18em;
  color: rgb(var(--paper-rgb) / 0.4);
}
@media (max-width: 1024px) {
  .article-layout {
    grid-template-columns: 1fr;
    gap: 48px;
  }
  .article-toc {
    display: none;
  }
}
@media (max-width: 640px) {
  .article-hero {
    padding-top: 36px;
  }
  .article-footer {
    flex-direction: column;
    align-items: flex-start;
  }
  .related-grid {
    grid-template-columns: 1fr;
  }
}
</style>
